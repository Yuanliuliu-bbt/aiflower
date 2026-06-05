package com.example.aiflower;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.ImageButton;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.aiflower.network.DeepSeekService;

import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FlowerDetailActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {
    private static final String TAG = "FlowerDetailActivity";

    private TextView tvTitle, tvEncyclopedia, tvCulture, tvCare;
    private TextView tvTtsStatus;
    private WebView webviewPoetry;
    private VideoView videoView;
    private String cachedVideoUrl = null;
    private ImageButton btnPlayTts;
    private ProgressBar progressBar;
    private android.widget.ScrollView scrollView;
    private android.widget.MediaController mediaController;
    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean ttsPlaying = false;
    private String cachedTtsStory = null;
    private String flowerName;
    private volatile boolean destroyed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flower_detail);
        UIUtils.setupStatusBar(this, findViewById(R.id.layout_top_bar));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvTitle = findViewById(R.id.tv_title);
        tvEncyclopedia = findViewById(R.id.tv_encyclopedia);
        tvCulture = findViewById(R.id.tv_culture);
        tvCare = findViewById(R.id.tv_care);
        tvTtsStatus = findViewById(R.id.tv_tts_status);
        webviewPoetry = findViewById(R.id.webview_poetry);
        videoView = findViewById(R.id.video_view);
        btnPlayTts = findViewById(R.id.btn_play_tts);
        progressBar = findViewById(R.id.progress_bar);
        scrollView = findViewById(R.id.scroll_view);
        flowerName = getIntent().getStringExtra("flower_name");
        if (flowerName == null) flowerName = "花卉";
        tvTitle.setText(flowerName);

        try {
            tts = new TextToSpeech(this, this);
        } catch (Exception e) {
            Log.e(TAG, "TTS初始化失败", e);
            tts = null;
            ttsReady = false;
        }

        setupPoetryWebView();
        loadContent(flowerName);
        setupVideo();
        setupTts();
    }

    private void loadContent(String flowerName) {
        progressBar.setVisibility(View.VISIBLE);

        executor.execute(() -> {
            DeepSeekService ds = new DeepSeekService();
            String allContent;
            try {
                allContent = ds.generateAll(flowerName);
            } catch (Exception e) {
                allContent = null;
            }

            String finalAll = allContent;
            mainHandler.post(() -> {
                if (destroyed) return;
                if (finalAll != null) {
                    String[] parts = parseAllContent(finalAll);
                    tvCare.setText(parts[0]);           // 养护
                    tvEncyclopedia.setText(parts[1]);   // 百科
                    tvCulture.setText(parts[2]);        // 花语故事
                    String aiStory = parts.length > 2 ? parts[2] : "";
                    String aiPoetry = parts.length > 3 ? parts[3] : "";
                    String aiTags = parts.length > 4 ? parts[4] : "";
                    loadPoetryH5(aiStory, aiPoetry, aiTags);
                } else {
                    tvEncyclopedia.setText("生成失败，请检查网络后重试。");
                }
                progressBar.setVisibility(View.GONE);
            });
        });
    }

    private String[] parseAllContent(String text) {
        String care = "", encyc = "", story = "", poetry = "", tags = "";
        if (text != null) {
            for (String part : text.split("【")) {
                if (part.startsWith("养护指南】")) care = part.substring(5).trim();
                else if (part.startsWith("百科信息】")) encyc = part.substring(5).trim();
                else if (part.startsWith("花语故事】")) story = part.substring(5).trim();
                else if (part.startsWith("诗词】")) poetry = part.substring(3).trim();
                else if (part.startsWith("标签】")) tags = part.substring(3).trim();
                else if (part.startsWith("养护")) care = part.substring(part.indexOf("】") + 1).trim();
                else if (part.startsWith("百科")) encyc = part.substring(part.indexOf("】") + 1).trim();
                else if (part.startsWith("花语")) story = part.substring(part.indexOf("】") + 1).trim();
                else if (part.startsWith("诗词")) poetry = part.substring(part.indexOf("】") + 1).trim();
                else if (part.startsWith("标签")) tags = part.substring(part.indexOf("】") + 1).trim();
            }
        }
        return new String[]{
                care.isEmpty() ? "养护指南暂时无法生成" : care,
                encyc.isEmpty() ? "百科信息暂时无法生成" : encyc,
                story, poetry, tags
        };
    }

    private void setupVideo() {
        mediaController = new android.widget.MediaController(this);
        mediaController.setAnchorView(findViewById(R.id.layout_video));
        videoView.setMediaController(mediaController);
        videoView.setOnPreparedListener(mp -> {
            mp.setLooping(true);
            mp.setVolume(0.5f, 0.5f);
        });

        scrollView.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            if (mediaController.isShowing()) {
                mediaController.hide();
            }
        });

        View btnPlayVideo = findViewById(R.id.btn_play_video);
        btnPlayVideo.setOnClickListener(v -> {
            if (destroyed) return;
            if (cachedVideoUrl != null) {
                playVideo(btnPlayVideo);
                return;
            }
            btnPlayVideo.setEnabled(false);
            try {
                executor.execute(() -> {
                    String url = fetchFlowerVideoUrl(flowerName);
                    mainHandler.post(() -> {
                        if (destroyed) return;
                        btnPlayVideo.setEnabled(true);
                        if (url != null) {
                            cachedVideoUrl = url;
                            playVideo(btnPlayVideo);
                        } else {
                            Toast.makeText(FlowerDetailActivity.this, "暂无相关花卉视频", Toast.LENGTH_SHORT).show();
                        }
                    });
                });
            } catch (java.util.concurrent.RejectedExecutionException e) {
                btnPlayVideo.setEnabled(true);
                Log.w(TAG, "视频搜索任务被拒绝，Activity已关闭");
            }
        });
    }

    private void playVideo(View btnPlayVideo) {
        final int saved = scrollView.getScrollY();
        btnPlayVideo.setVisibility(View.GONE);
        videoView.setVisibility(View.VISIBLE);
        videoView.setVideoURI(Uri.parse(cachedVideoUrl));
        videoView.start();
        scrollView.post(() -> scrollView.setScrollY(saved));
    }

    private String fetchFlowerVideoUrl(String keyword) {
        String apiKey = BuildConfig.PEXELS_API_KEY;
        if (apiKey == null || apiKey.isEmpty()) {
            Log.w(TAG, "Pexels API Key 未配置");
            return null;
        }
        // 多级降级搜索词：中文花名 → 通用花卉 → 玫瑰（兜底）
        String[] queries;
        if (keyword != null && !keyword.isEmpty()) {
            queries = new String[]{
                keyword + " flower blooming",
                "flower blooming time lapse",
                "rose flower blooming"
            };
        } else {
            queries = new String[]{"flower blooming time lapse", "rose flower blooming"};
        }
        return tryPexelsSearch(apiKey, queries);
    }

    private String tryPexelsSearch(String apiKey, String[] queries) {
        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient.Builder()
                .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                .build();

        for (String query : queries) {
            try {
                okhttp3.Request req = new okhttp3.Request.Builder()
                        .url("https://api.pexels.com/videos/search?query="
                                + Uri.encode(query) + "&per_page=5&orientation=landscape")
                        .addHeader("Authorization", apiKey)
                        .get().build();

                okhttp3.Response resp = client.newCall(req).execute();
                if (resp.body() == null) { resp.close(); continue; }
                String json = resp.body().string();
                int code = resp.code();
                resp.close();

                if (code != 200) {
                    Log.w(TAG, "Pexels API error " + code + " for query: " + query);
                    continue;
                }

                com.google.gson.JsonObject obj =
                        com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                com.google.gson.JsonArray videos = obj.getAsJsonArray("videos");
                if (videos == null || videos.size() == 0) {
                    Log.d(TAG, "Pexels 无结果: " + query);
                    continue;
                }

                String url = pickBestVideo(videos);
                if (url != null) {
                    Log.d(TAG, "Pexels 命中: " + query);
                    return url;
                }
            } catch (Exception e) {
                Log.w(TAG, "Pexels搜索失败: " + query + " - " + e.getMessage());
            }
        }
        return null;
    }

    private String pickBestVideo(com.google.gson.JsonArray videos) {
        String bestUrl = null;
        int bestDuration = Integer.MAX_VALUE;
        for (int i = 0; i < videos.size(); i++) {
            try {
                com.google.gson.JsonObject video = videos.get(i).getAsJsonObject();
                int duration = video.get("duration").getAsInt();
                com.google.gson.JsonArray files = video.getAsJsonArray("video_files");
                if (files == null || files.size() == 0) continue;

                String url = null;
                for (int j = 0; j < files.size(); j++) {
                    com.google.gson.JsonObject file = files.get(j).getAsJsonObject();
                    String quality = file.get("quality").isJsonNull() ? null : file.get("quality").getAsString();
                    if ("sd".equals(quality)) {
                        url = file.get("link").getAsString();
                        break;
                    }
                }
                if (url == null) {
                    url = files.get(0).getAsJsonObject().get("link").getAsString();
                }
                if (duration < bestDuration) {
                    bestDuration = duration;
                    bestUrl = url;
                }
            } catch (Exception e) {
                Log.w(TAG, "解析单个视频信息失败: " + e.getMessage());
            }
        }
        return bestUrl;
    }

    // ── 诗词 WebView ──

    private void setupPoetryWebView() {
        WebSettings s = webviewPoetry.getSettings();
        s.setJavaScriptEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setDomStorageEnabled(true);
        webviewPoetry.setBackgroundColor(Color.TRANSPARENT);
        webviewPoetry.addJavascriptInterface(new Object() {
            @android.webkit.JavascriptInterface
            public void setHeight(final float heightDp) {
                webviewPoetry.post(() -> {
                    final int saved = scrollView.getScrollY();
                    float density = getResources().getDisplayMetrics().density;
                    webviewPoetry.getLayoutParams().height = (int) (heightDp * density + 0.5f);
                    webviewPoetry.requestLayout();
                    scrollView.post(() -> scrollView.setScrollY(saved));
                });
            }
        }, "Android");
    }

    private void loadPoetryH5(String aiStory, String aiPoetry, String aiTags) {
        if (destroyed || executor.isShutdown()) return;
        try {
            executor.execute(() -> {
                try {
                    InputStream js = getAssets().open("flower_data.json");
                java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                byte[] b = new byte[4096];
                int n;
                while ((n = js.read(b)) != -1) buf.write(b, 0, n);
                js.close();
                String localJson = buf.toString("UTF-8");

                InputStream is = getAssets().open("flower_template.html");
                java.io.ByteArrayOutputStream buf2 = new java.io.ByteArrayOutputStream();
                byte[] b2 = new byte[4096];
                int n2;
                while ((n2 = is.read(b2)) != -1) buf2.write(b2, 0, n2);
                is.close();
                String template = buf2.toString("UTF-8");

                String name = flowerName != null ? flowerName : "";
                StringBuilder aiScript = new StringBuilder();
                aiScript.append("var AI_DATA = {");
                aiScript.append("story:").append(toJsString(aiStory)).append(",");
                aiScript.append("poetry:").append(toJsString(aiPoetry)).append(",");
                aiScript.append("tags:").append(toJsString(aiTags));
                aiScript.append("};");
                boolean hasAi = (aiStory != null && !aiStory.isEmpty())
                        || (aiPoetry != null && !aiPoetry.isEmpty());

                String escapedName = name.replace("\\", "\\\\")
                        .replace("'", "\\'")
                        .replace("\"", "\\\"");
                String html = template.replace("__DATA_PLACEHOLDER__", localJson)
                        .replace("/* AI_DATA_PLACEHOLDER */", aiScript.toString())
                        .replace("\"__FLOWER_NAME__\"", "\"" + escapedName + "\"")
                        .replace("__HAS_AI__", hasAi ? "true" : "false");

                mainHandler.post(() -> {
                    if (destroyed) return;
                    webviewPoetry.loadDataWithBaseURL(
                            null, html, "text/html", "UTF-8", null);
                });
            } catch (Exception e) {
                Log.e(TAG, "加载诗词模板失败", e);
                mainHandler.post(() -> {
                    if (destroyed) return;
                    webviewPoetry.loadDataWithBaseURL(null,
                            "<html><body><p style='color:#8B7B7B;padding:20px;'>诗词数据加载失败</p></body></html>",
                            "text/html", "UTF-8", null);
                });
            }
        });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            Log.w(TAG, "loadPoetryH5 任务被拒绝，Activity已关闭");
        }
    }

    private String toJsString(String s) {
        if (s == null || s.isEmpty()) return "\"\"";
        String escaped = s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("</", "<\\/");
        return "\"" + escaped + "\"";
    }

    // ── TTS ──

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS && tts != null) {
            int result = tts.setLanguage(Locale.CHINESE);
            if (result == TextToSpeech.LANG_MISSING_DATA
                    || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                ttsReady = false;
                Log.w(TAG, "TTS中文语音数据不可用, result=" + result);
            } else {
                ttsReady = true;
            }
            tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) {}
                @Override
                public void onDone(String utteranceId) {
                    mainHandler.post(() -> {
                        ttsPlaying = false;
                        cachedTtsStory = null;
                        btnPlayTts.setImageResource(R.drawable.ic_play);
                        tvTtsStatus.setVisibility(View.GONE);
                    });
                }
                @Override
                @SuppressWarnings("deprecation")
                public void onError(String utteranceId) {
                    mainHandler.post(() -> {
                        ttsPlaying = false;
                        btnPlayTts.setImageResource(R.drawable.ic_play);
                        tvTtsStatus.setText("播放出错，点击重试");
                    });
                }
            });
        } else {
            Log.w(TAG, "TTS引擎初始化失败, status=" + status);
        }
    }

    private void setupTts() {
        btnPlayTts.setOnClickListener(v -> playTtsStory());
    }

    private void showTtsNotReadyDialog() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("语音引擎未就绪")
                .setMessage("请在系统设置中安装中文语音引擎（如Google文字转语音、讯飞语记等），并下载中文语音数据包后重试。")
                .setPositiveButton("前往设置", (d, w) -> {
                    try {
                        Intent intent = new Intent("com.android.settings.TTS_SETTINGS");
                        startActivity(intent);
                    } catch (Exception e2) {
                        try {
                            Intent intent = new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
                            startActivity(intent);
                        } catch (Exception ignored) {}
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void playTtsStory() {
        if (!ttsReady) {
            showTtsNotReadyDialog();
            return;
        }

        // 正在播放 → 暂停
        if (ttsPlaying) {
            tts.stop();
            ttsPlaying = false;
            btnPlayTts.setImageResource(R.drawable.ic_play);
            tvTtsStatus.setText("已暂停，点击继续播放");
            return;
        }

        // 有缓存故事 → 续播（从头播放）
        if (cachedTtsStory != null) {
            ttsPlaying = true;
            btnPlayTts.setImageResource(R.drawable.ic_pause);
            tvTtsStatus.setText("正在播放花语故事...");
            tts.speak(cachedTtsStory, TextToSpeech.QUEUE_FLUSH, null,
                    "flower_story_" + System.currentTimeMillis());
            return;
        }

        // 首次播放 → 生成故事
        btnPlayTts.setEnabled(false);
        tvTtsStatus.setVisibility(View.VISIBLE);
        tvTtsStatus.setText("正在生成花语故事...");

        try {
            executor.execute(() -> {
                try {
                    DeepSeekService ds = new DeepSeekService();
                    String story = ds.generateFlowerStory(flowerName);
                    cachedTtsStory = story;
                    mainHandler.post(() -> {
                        if (destroyed) return;
                        btnPlayTts.setEnabled(true);
                        ttsPlaying = true;
                        btnPlayTts.setImageResource(R.drawable.ic_pause);
                        tvTtsStatus.setText("正在播放花语故事...");
                        tts.speak(story, TextToSpeech.QUEUE_FLUSH, null,
                                "flower_story_" + System.currentTimeMillis());
                    });
                } catch (Exception e) {
                    Log.e(TAG, "TTS失败", e);
                    mainHandler.post(() -> {
                        if (destroyed) return;
                        btnPlayTts.setEnabled(true);
                        tvTtsStatus.setText("语音合成失败，请重试");
                    });
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            btnPlayTts.setEnabled(true);
            Log.w(TAG, "TTS任务被拒绝，Activity已关闭");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        destroyed = true;
        cachedTtsStory = null;
        ttsPlaying = false;
        executor.shutdown();
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
    }
}
