package com.example.aiflower;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.aiflower.data.FlowerDatabase;

import java.io.File;

/**
 * 个人中心 - 模拟登录 + 数据统计 + 设置
 */
public class ProfileActivity extends AppCompatActivity {

    private TextView tvNickname, tvSignature;
    private TextView tvFavCount, tvRecogCount, tvDays, tvCareTip, tvCacheSize;
    private Switch switchBgm;
    private FlowerDatabase database;
    private SharedPreferences prefs;

    private static final String PREFS_NAME = "aiflower_settings";
    private static final String KEY_BGM = "bgm_enabled";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        UIUtils.setupStatusBar(this, findViewById(R.id.layout_top_bar));

        database = new FlowerDatabase(this);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        initViews();
        loadStats();
    }

    private void initViews() {
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvNickname = findViewById(R.id.tv_nickname);
        tvSignature = findViewById(R.id.tv_signature);
        tvFavCount = findViewById(R.id.tv_fav_count);
        tvRecogCount = findViewById(R.id.tv_recog_count);
        tvDays = findViewById(R.id.tv_days);
        tvCareTip = findViewById(R.id.tv_care_tip);
        tvCacheSize = findViewById(R.id.tv_cache_size);
        switchBgm = findViewById(R.id.switch_bgm);

        // 默认头像昵称
        tvNickname.setText("花语探索者");

        // 开关
        switchBgm.setChecked(prefs.getBoolean(KEY_BGM, false));
        switchBgm.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean(KEY_BGM, isChecked).apply());

        // 计算缓存大小
        updateCacheSize();

        // 清理缓存
        findViewById(R.id.item_clear_cache).setOnClickListener(v -> clearCache());

        // 关于
        findViewById(R.id.item_about).setOnClickListener(v ->
                android.widget.Toast.makeText(this, "识花见语 v1.0\nAI识花 · 传统文化 · 诗意生活",
                        android.widget.Toast.LENGTH_LONG).show());

        // 收藏花园入口
        findViewById(R.id.item_garden).setOnClickListener(v ->
                startActivity(new Intent(this, FavoriteActivity.class)));

        // 识花历史入口
        findViewById(R.id.item_history).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));

        // 赏花打卡日历入口
        findViewById(R.id.item_calendar).setOnClickListener(v ->
                startActivity(new Intent(this, CalendarCheckinActivity.class)));

        // 养护提醒列表入口
        findViewById(R.id.item_reminder).setOnClickListener(v ->
                startActivity(new Intent(this, CareTipsActivity.class)));
    }

    private void loadStats() {
        int favCount = database.getFavoriteCount();
        int recogCount = database.getRecognitionCount();
        tvFavCount.setText(String.valueOf(favCount));
        tvSignature.setText("已与 " + favCount + " 种花相遇");
        tvRecogCount.setText(String.valueOf(recogCount));
        tvDays.setText(String.valueOf(Math.max(1, recogCount)));
        tvCareTip.setText(recogCount > 0 ? "今天有 " + Math.min(recogCount, 3) + " 种花可能需要浇水" : "暂无待养护花卉");
    }

    private final java.util.concurrent.ExecutorService cacheExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    private void updateCacheSize() {
        cacheExecutor.execute(() -> {
            long size = getDirSize(getCacheDir());
            mainHandler.post(() -> tvCacheSize.setText(size > 0 ? (size / 1024 / 1024) + "MB" : "0MB"));
        });
    }

    private void clearCache() {
        cacheExecutor.execute(() -> {
            deleteDir(getCacheDir());
            mainHandler.post(() -> {
                tvCacheSize.setText("0MB");
                android.widget.Toast.makeText(this, "缓存已清理", android.widget.Toast.LENGTH_SHORT).show();
            });
        });
    }

    private long getDirSize(File dir) {
        long size = 0;
        if (dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    size += file.isDirectory() ? getDirSize(file) : file.length();
                }
            }
        }
        return size;
    }

    private void deleteDir(File dir) {
        if (dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) deleteDir(file);
                    else file.delete();
                }
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStats();
    }
}
