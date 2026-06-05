package com.example.aiflower;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.aiflower.data.FlowerDatabase;
import com.example.aiflower.model.FlowerData;
import com.example.aiflower.network.BaiduAiService;
import com.example.aiflower.network.BaiduAiService.PlantResult;
import com.example.aiflower.network.DeepSeekService;
import com.example.aiflower.ui.ConfidenceHandler;
import com.example.aiflower.ui.ConfidenceHandler.ResultCallback;
import com.example.aiflower.ui.FlowerCanvas;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ResultActivity extends AppCompatActivity implements ResultCallback, TextToSpeech.OnInitListener {
    private static final String TAG = "ResultActivity";

    private ImageView imgFlower;
    private TextView tvName, tvScientific, tvConfidence, tvFlowerLang;
    private TextView tvEncyclopedia, tvEncycMore, tvCareGuide;
    private WebView webviewPoetry;
    private FlowerCanvas flowerCanvas;
    private VideoView videoView;
    private String cachedVideoUrl = null;
    private ImageButton btnPlayTts, btnFavorite;
    private ProgressBar progressBar;
    private android.widget.ScrollView scrollView;
    private android.widget.MediaController mediaController;

    private String imageBase64;
    private String imagePath;
    private volatile String flowerName;
    private FlowerData currentFlower;

    private final BaiduAiService baiduAi = new BaiduAiService();
    private final DeepSeekService deepSeek = new DeepSeekService();
    private FlowerDatabase database;
    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean ttsPlaying = false;
    private String cachedTtsStory = null;
    private ConfidenceHandler confidenceHandler;
    private boolean isFavorited = false;
    private volatile boolean destroyed = false;
    private volatile int pendingTasks = 0;
    private volatile boolean additionalContentLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);
        UIUtils.setupStatusBar(this, findViewById(R.id.layout_top_bar));

        initViews();
        database = new FlowerDatabase(this);
        try {
            tts = new TextToSpeech(this, this);
        } catch (Exception e) {
            Log.e(TAG, "TTS初始化失败", e);
            tts = null;
            ttsReady = false;
        }

        View layoutConfHint = findViewById(R.id.layout_confidence_hint);
        TextView tvConfHint = findViewById(R.id.tv_confidence_hint);
        confidenceHandler = new ConfidenceHandler(layoutConfHint, tvConfHint, this);

        imagePath = getIntent().getStringExtra("image_path");

        if (imagePath == null || imagePath.isEmpty()) {
            Toast.makeText(this, "图片数据丢失", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        showCapturedImage();
        startRecognition();
    }

    private void initViews() {
        imgFlower = findViewById(R.id.img_flower);
        tvName = findViewById(R.id.tv_flower_name);
        tvScientific = findViewById(R.id.tv_scientific_name);
        tvConfidence = findViewById(R.id.tv_confidence);
        tvFlowerLang = findViewById(R.id.tv_flower_language);
        tvEncyclopedia = findViewById(R.id.tv_encyclopedia);
        tvEncycMore = findViewById(R.id.tv_encyc_more);
        tvCareGuide = findViewById(R.id.tv_care_guide);
        webviewPoetry = findViewById(R.id.webview_poetry);
        flowerCanvas = findViewById(R.id.flower_canvas);
        videoView = findViewById(R.id.video_view);
        btnPlayTts = findViewById(R.id.btn_play_tts);
        btnFavorite = findViewById(R.id.btn_favorite);
        progressBar = findViewById(R.id.progress_bar);
        scrollView = findViewById(R.id.scroll_view);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        setupWebView();
    }

    // ── ResultCallback 实现 ──

    @Override
    public void onHighConfidence(PlantResult top) {
        showLoading(false);
        updateUI(top);
    }

    @Override
    public void onMediumConfidence(List<PlantResult> results) {
        showLoading(false);
        updateUI(results.get(0));
        if (results.size() > 1) {
            StringBuilder alt = new StringBuilder("可能也是: ");
            for (int i = 1; i < results.size(); i++) {
                if (i > 1) alt.append(" / ");
                alt.append(results.get(i).name);
            }
            Toast.makeText(this, alt.toString(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onLowConfidence(List<PlantResult> results) {
        showLoading(false);
        PlantResult top = results.get(0);
        flowerName = top.name;
        currentFlower = new FlowerData(flowerName, "");
        currentFlower.setConfidence(top.score);
        currentFlower.setImagePath(imagePath);
        currentFlower.setImageBase64(imageBase64);
        confidenceHandler.showLowWithAlternatives(results);
        Toast.makeText(this, "识别不确定，请参考拍摄建议", Toast.LENGTH_LONG).show();
    }

    @Override
    public void onLoadAdditionalContent() {
        if (additionalContentLoaded) return;
        additionalContentLoaded = true;
        if (currentFlower != null && flowerName != null) {
            database.insertRecognition(currentFlower);
            database.insertCheckin(flowerName);
        }
        flowerCanvas.setFlowerName(flowerName);
        setupVideo();
        btnPlayTts.setOnClickListener(v -> playTtsStory());
        btnFavorite.setOnClickListener(v -> toggleFavorite());

        tvEncycMore.setOnClickListener(v -> {
            String fullText = (String) tvEncycMore.getTag();
            if (fullText != null) {
                tvEncyclopedia.setText(fullText);
                tvEncycMore.setVisibility(View.GONE);
            }
        });
    }

    // ── 图片 ──

    private void showCapturedImage() {
        if (imagePath != null && !imagePath.isEmpty()) {
            File imgFile = new File(imagePath);
            if (imgFile.exists()) {
                imgFlower.setImageURI(Uri.fromFile(imgFile));
                return;
            }
        }
        imgFlower.setImageResource(R.drawable.placeholder_flower);
    }

    // ── 识别 ──

    private void startRecognition() {
        showLoading(true);
        pendingTasks = 2;
        final CountDownLatch nameReady = new CountDownLatch(1);
        final CountDownLatch fileReady = new CountDownLatch(1);

        // Step 0: 读取图片文件为base64（独立任务，不占用超时预算）
        executor.execute(() -> {
            try {
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                java.io.FileInputStream fis = new java.io.FileInputStream(imagePath);
                byte[] buf = new byte[4096];
                int n;
                while ((n = fis.read(buf)) != -1) baos.write(buf, 0, n);
                fis.close();
                byte[] imgBytes = baos.toByteArray();
                baos.close();
                imageBase64 = android.util.Base64.encodeToString(imgBytes, android.util.Base64.NO_WRAP);
            } catch (Exception e) {
                Log.e(TAG, "读取图片文件失败", e);
                imageBase64 = null;
            }
            fileReady.countDown();
        });

        // 任务1: 百度植物识别 (等文件读完再发起API调用)
        executor.execute(() -> {
            try {
                fileReady.await();
                if (imageBase64 == null) {
                    nameReady.countDown();
                    mainHandler.post(() -> { pendingTasks = 0; showLoading(false); });
                    return;
                }
                List<PlantResult> results = baiduAi.recognizePlant(imageBase64);
                if (results.isEmpty()) {
                    mainHandler.post(() -> {
                        pendingTasks = 0;
                        showLoading(false);
                        confidenceHandler.showLow("未能识别到花卉，请重新拍摄");
                    });
                    nameReady.countDown();
                    return;
                }
                PlantResult top = results.get(0);
                flowerName = top.name;
                nameReady.countDown();
                float confidence = top.score;

                mainHandler.post(() -> {
                    currentFlower = new FlowerData(flowerName, "");
                    currentFlower.setConfidence(confidence);
                    currentFlower.setImagePath(imagePath);
                    currentFlower.setImageBase64(imageBase64);
                    confidenceHandler.handle(results);
                    taskDone();
                });
            } catch (Exception e) {
                Log.e(TAG, "识别请求失败", e);
                nameReady.countDown();
                mainHandler.post(() -> {
                    pendingTasks = 0;
                    showLoading(false);
                    Toast.makeText(this, "网络请求失败，请检查网络", Toast.LENGTH_LONG).show();
                });
            }
        });

        // 任务2: DeepSeek AI内容生成 (等花名就绪, 最多8秒)
        executor.execute(() -> {
            try {
                if (!nameReady.await(8, TimeUnit.SECONDS)) {
                    Log.w(TAG, "等待花名超时，使用默认名称");
                }
                String name = flowerName != null ? flowerName : "花卉";
                Log.d(TAG, "DeepSeek开始生成: " + name);
                String allContent = deepSeek.generateAll(name);
                Log.d(TAG, "DeepSeek返回长度: " + (allContent != null ? allContent.length() : 0));
                String[] parts = parseAllContent(allContent);

                mainHandler.post(() -> {
                    if (currentFlower == null) {
                        currentFlower = new FlowerData(name, "");
                        currentFlower.setImagePath(imagePath);
                    }
                    tvCareGuide.setText(parts[0]);
                    if (currentFlower != null) currentFlower.setCareGuide(parts[0]);

                    String shortText = parts[1].length() > 80
                            ? parts[1].substring(0, 80) + "..."
                            : parts[1];
                    tvEncyclopedia.setText(shortText);
                    tvEncycMore.setVisibility(parts[1].length() > 80 ? View.VISIBLE : View.GONE);
                    tvEncycMore.setTag(parts[1]);
                    if (currentFlower != null) currentFlower.setDescription(parts[1]);

                    String aiStory = parts.length > 2 ? parts[2] : "";
                    String aiLang = parts.length > 3 ? parts[3] : "";
                    String aiPoetry = parts.length > 4 ? parts[4] : "";
                    String aiTags = parts.length > 5 ? parts[5] : "";
                    loadPoetryH5(aiStory, aiLang, aiPoetry, aiTags);

                    // 无论识别是否成功,都设置后续UI
                    onLoadAdditionalContent();
                    taskDone();
                });
            } catch (Exception e) {
                String errMsg = e.getMessage() != null ? e.getMessage() : "未知错误";
                Log.e(TAG, "DeepSeek生成失败: " + errMsg, e);
                logError("DeepSeek", errMsg);
                mainHandler.post(() -> {
                    String tip = "AI内容生成失败: " + errMsg;
                    tvCareGuide.setText(tip);
                    tvEncyclopedia.setText("请检查网络连接后重试");
                    loadPoetryH5("", "", "", "");
                    onLoadAdditionalContent();
                    taskDone();
                });
            }
        });
    }

    private synchronized void taskDone() {
        pendingTasks--;
        if (pendingTasks <= 0) showLoading(false);
    }

    private String[] parseAllContent(String text) {
        String care = "", encyc = "", lang = "", story = "", poetry = "", tags = "";
        if (text != null) {
            for (String part : text.split("【")) {
                if (part.isEmpty()) continue;
                int sep = part.indexOf("】");
                if (sep < 0) continue;
                String content = part.substring(sep + 1).trim();
                if (content.isEmpty()) continue;

                if (part.startsWith("养护")) care = content;
                else if (part.startsWith("百科")) encyc = content;
                else if (part.startsWith("花语故事")) story = content;
                else if (part.startsWith("花语")) lang = content;
                else if (part.startsWith("诗词")) poetry = content;
                else if (part.startsWith("标签")) tags = content;
            }
        }
        // 智能兜底：花语为空时从花语故事提取首句
        if (lang.isEmpty() && !story.isEmpty()) {
            int dot = story.indexOf("。");
            lang = dot > 0 ? story.substring(0, dot) : story;
        }
        // 花语故事为空时用花语代替
        if (story.isEmpty() && !lang.isEmpty()) {
            story = lang;
        }
        return new String[]{
                care.isEmpty() ? "养护指南暂时无法生成" : care,
                encyc.isEmpty() ? "百科信息暂时无法生成" : encyc,
                story, lang, poetry, tags
        };
    }

    private void updateUI(PlantResult result) {
        flowerName = result.name;
        tvName.setText(result.name);
        tvScientific.setText(result.name);
        tvConfidence.setText(String.format("%.0f%% 置信", result.score * 100));

        if (result.description != null && !result.description.isEmpty()) {
            String shortDesc = result.description.length() > 60
                    ? result.description.substring(0, 60) + "..."
                    : result.description;
            tvFlowerLang.setText(shortDesc);
            tvFlowerLang.setTag(result.description);
            if (currentFlower != null) {
                currentFlower.setFlowerLanguage(result.description);
            }
        }

        isFavorited = database.isFavorited(result.name);
        updateFavoriteIcon();
    }

    // ── 诗词 / WebView / 视频 ──

    private void loadPoetryH5(String aiStory, String aiLang, String aiPoetry, String aiTags) {
        if (destroyed || executor.isShutdown()) return;
        try {
            executor.execute(() -> {
            try {
                // 读取本地花卉数据JSON
                InputStream js = getAssets().open("flower_data.json");
                java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                byte[] b = new byte[4096];
                int n;
                while ((n = js.read(b)) != -1) buf.write(b, 0, n);
                js.close();
                String localJson = buf.toString("UTF-8");

                // 读取HTML模板
                InputStream is = getAssets().open("flower_template.html");
                java.io.ByteArrayOutputStream buf2 = new java.io.ByteArrayOutputStream();
                byte[] b2 = new byte[4096];
                int n2;
                while ((n2 = is.read(b2)) != -1) buf2.write(b2, 0, n2);
                is.close();
                String template = buf2.toString("UTF-8");

                String name = flowerName != null ? flowerName : "";

                // 构建AI数据的JS变量
                StringBuilder aiScript = new StringBuilder();
                aiScript.append("var AI_DATA = {");
                aiScript.append("story:").append(toJsString(aiStory)).append(",");
                aiScript.append("language:").append(toJsString(aiLang)).append(",");
                aiScript.append("poetry:").append(toJsString(aiPoetry)).append(",");
                aiScript.append("tags:").append(toJsString(aiTags));
                aiScript.append("};");
                boolean hasAi = (aiStory != null && !aiStory.isEmpty())
                        || (aiLang != null && !aiLang.isEmpty())
                        || (aiPoetry != null && !aiPoetry.isEmpty());

                // 直接注入花名和AI标记到JS变量，不依赖URL解析
                String escapedName = name.replace("\\", "\\\\")
                        .replace("'", "\\'")
                        .replace("\"", "\\\"");
                String html = template.replace("__DATA_PLACEHOLDER__", localJson)
                        .replace("/* AI_DATA_PLACEHOLDER */", aiScript.toString())
                        .replace("\"__FLOWER_NAME__\"", "\"" + escapedName + "\"")
                        .replace("__HAS_AI__", hasAi ? "true" : "false");

                mainHandler.post(() -> {
                    webviewPoetry.loadDataWithBaseURL(
                            null, html, "text/html", "UTF-8", null);
                });
            } catch (Exception e) {
                Log.e(TAG, "加载诗词模板失败", e);
                mainHandler.post(() -> {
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

    private void setupWebView() {
        WebSettings s = webviewPoetry.getSettings();
        s.setJavaScriptEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setDomStorageEnabled(true);
        webviewPoetry.setBackgroundColor(android.graphics.Color.TRANSPARENT);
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
                            Toast.makeText(ResultActivity.this, "暂无相关花卉视频", Toast.LENGTH_SHORT).show();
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

    // ── TTS ──

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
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
                        findViewById(R.id.tv_tts_status).setVisibility(View.GONE);
                    });
                }
                @Override
                @SuppressWarnings("deprecation")
                public void onError(String utteranceId) {
                    mainHandler.post(() -> {
                        ttsPlaying = false;
                        btnPlayTts.setImageResource(R.drawable.ic_play);
                        TextView sv = findViewById(R.id.tv_tts_status);
                        sv.setText("播放出错，点击重试");
                        sv.setTextColor(0xFFC8795C);
                    });
                }
            });
        } else {
            Log.w(TAG, "TTS引擎初始化失败, status=" + status);
        }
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
        TextView statusView = findViewById(R.id.tv_tts_status);

        // 正在播放 → 暂停
        if (ttsPlaying) {
            tts.stop();
            ttsPlaying = false;
            btnPlayTts.setImageResource(R.drawable.ic_play);
            statusView.setText("已暂停，点击继续播放");
            statusView.setTextColor(0xFF8B7B7B);
            return;
        }

        // 有缓存故事 → 续播（从头播放）
        if (cachedTtsStory != null) {
            ttsPlaying = true;
            btnPlayTts.setImageResource(R.drawable.ic_pause);
            statusView.setText("正在播放花语故事...");
            statusView.setTextColor(0xFF8B7B7B);
            tts.speak(cachedTtsStory, TextToSpeech.QUEUE_FLUSH, null,
                    "flower_story_" + System.currentTimeMillis());
            return;
        }

        // 首次播放 → 生成故事
        btnPlayTts.setEnabled(false);
        statusView.setVisibility(View.VISIBLE);
        statusView.setText("正在生成花语故事...");
        statusView.setTextColor(0xFF8B7B7B);

        try {
            executor.execute(() -> {
                try {
                    String story = deepSeek.generateFlowerStory(flowerName);
                    cachedTtsStory = story;
                    mainHandler.post(() -> {
                        if (destroyed) return;
                        btnPlayTts.setEnabled(true);
                        ttsPlaying = true;
                        btnPlayTts.setImageResource(R.drawable.ic_pause);
                        statusView.setText("正在播放花语故事...");
                        statusView.setTextColor(0xFF8B7B7B);
                        tts.speak(story, TextToSpeech.QUEUE_FLUSH, null,
                                "flower_story_" + System.currentTimeMillis());
                    });
                } catch (Exception e) {
                    Log.e(TAG, "TTS失败", e);
                    String errMsg = e.getMessage() != null ? e.getMessage() : "未知错误";
                    logError("TTS", errMsg);
                    mainHandler.post(() -> {
                        if (destroyed) return;
                        btnPlayTts.setEnabled(true);
                        statusView.setText("失败原因: " + errMsg);
                        statusView.setTextColor(0xFFC8795C);
                    });
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException e) {
            btnPlayTts.setEnabled(true);
            Log.w(TAG, "TTS任务被拒绝，Activity已关闭");
        }
    }

    // ── 收藏 ──

    private void toggleFavorite() {
        if (currentFlower == null) {
            Toast.makeText(this, "数据未就绪，请稍后再试", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isFavorited) {
            database.deleteFavoriteByName(currentFlower.getName());
            isFavorited = false;
            Toast.makeText(this, "已取消收藏", Toast.LENGTH_SHORT).show();
        } else {
            database.insertFavorite(currentFlower);
            isFavorited = true;
            Toast.makeText(this, "已收藏到我的花园", Toast.LENGTH_SHORT).show();
        }
        updateFavoriteIcon();
    }

    private void updateFavoriteIcon() {
        btnFavorite.setImageResource(isFavorited
                ? android.R.drawable.btn_star_big_on
                : android.R.drawable.btn_star_big_off);
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void logError(String tag, String msg) {
        Log.e(tag, msg);
        try {
            File logFile = new File(getFilesDir(), "error_log.txt");
            FileWriter fw = new FileWriter(logFile, true);
            PrintWriter pw = new PrintWriter(fw);
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
            pw.println("[" + time + "] [" + tag + "] " + msg);
            pw.close();
        } catch (IOException ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        destroyed = true;
        executor.shutdown();
        cachedTtsStory = null;
        ttsPlaying = false;
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
    }
}
