package com.example.aiflower;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Random;

public class SplashActivity extends AppCompatActivity {

    private boolean isTransitioning = false;

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View mountainView = findViewById(R.id.mountain_view);
        View layoutCenter = findViewById(R.id.layout_center);
        View btnEnter = findViewById(R.id.btn_enter);
        ImageView glowRing = findViewById(R.id.glow_ring);
        ImageView petal1 = findViewById(R.id.petal_fall_1);
        ImageView petal2 = findViewById(R.id.petal_fall_2);
        TextView tvGuide = findViewById(R.id.tv_guide);

        // 入场动画序列
        playEntranceAnimation(mountainView, layoutCenter, tvGuide, petal1, petal2);

        // Logo呼吸光晕
        startBreathingGlow(glowRing);

        // 花瓣持续飘落
        startPetalLoop(petal1, 0);
        startPetalLoop(petal2, 2000);

        // 点击Logo进入主页
        btnEnter.setOnClickListener(v -> {
            if (isTransitioning) return;
            isTransitioning = true;

            // 点击缩放反馈
            btnEnter.animate()
                    .scaleX(0.92f).scaleY(0.92f)
                    .setDuration(100)
                    .withEndAction(() -> {
                        // 圆形扩散转场
                        btnEnter.animate()
                                .scaleX(20f).scaleY(20f)
                                .alpha(0f)
                                .setDuration(300)
                                .setInterpolator(new AccelerateDecelerateInterpolator())
                                .withEndAction(() -> {
                                    if (android.os.Build.VERSION.SDK_INT >= 34) {
                                        overrideActivityTransition(
                                                OVERRIDE_TRANSITION_OPEN, 0, 0);
                                    }
                                    startActivity(new Intent(SplashActivity.this, MainActivity.class));
                                    if (android.os.Build.VERSION.SDK_INT < 34) {
                                        overridePendingTransition(0, 0);
                                    }
                                    finish();
                                })
                                .start();
                    })
                    .start();
        });
    }

    private void playEntranceAnimation(View mountain, View center, View guide,
                                        ImageView petal1, ImageView petal2) {
        // 远山淡入上移
        mountain.setAlpha(0f);
        mountain.setTranslationY(60f);
        mountain.animate()
                .alpha(0.7f)
                .translationY(0f)
                .setDuration(800)
                .setInterpolator(new DecelerateInterpolator())
                .setStartDelay(100)
                .start();

        // 中心区域延迟入场，带弹性效果
        center.animate()
                .alpha(1f)
                .setDuration(600)
                .setInterpolator(new DecelerateInterpolator())
                .setStartDelay(400)
                .start();

        // 底部引导文字延迟淡入
        guide.animate()
                .alpha(0.8f)
                .setDuration(500)
                .setStartDelay(900)
                .start();

        // 花瓣延迟飘落
        petal1.setAlpha(0f);
        petal1.setTranslationY(-200);
        petal1.animate()
                .alpha(0.7f)
                .translationY(0f)
                .setDuration(1000)
                .setInterpolator(new DecelerateInterpolator())
                .setStartDelay(600)
                .start();

        petal2.setAlpha(0f);
        petal2.setTranslationY(-160);
        petal2.animate()
                .alpha(0.6f)
                .translationY(0f)
                .setDuration(900)
                .setInterpolator(new DecelerateInterpolator())
                .setStartDelay(750)
                .start();
    }

    private void startBreathingGlow(ImageView glow) {
        ValueAnimator scaleAnim = ValueAnimator.ofFloat(0.9f, 1.08f);
        scaleAnim.setDuration(2000);
        scaleAnim.setRepeatCount(ValueAnimator.INFINITE);
        scaleAnim.setRepeatMode(ValueAnimator.REVERSE);
        scaleAnim.setInterpolator(new DecelerateInterpolator());
        scaleAnim.addUpdateListener(anim ->
                glow.setScaleX((Float) anim.getAnimatedValue()));
        scaleAnim.start();

        ValueAnimator alphaAnim = ValueAnimator.ofFloat(0.4f, 0.85f);
        alphaAnim.setDuration(2000);
        alphaAnim.setRepeatCount(ValueAnimator.INFINITE);
        alphaAnim.setRepeatMode(ValueAnimator.REVERSE);
        alphaAnim.setInterpolator(new DecelerateInterpolator());
        alphaAnim.addUpdateListener(anim ->
                glow.setAlpha((Float) anim.getAnimatedValue()));
        alphaAnim.start();
    }

    private void startPetalLoop(ImageView petal, long initialDelay) {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            animateOnePetalFall(petal);
        }, initialDelay);
    }

    private void animateOnePetalFall(ImageView petal) {
        Random r = new Random();
        float startX = r.nextInt(200) - 100;
        float endX = startX + r.nextInt(150) - 75;

        petal.setAlpha(0f);
        petal.setTranslationX(startX);
        petal.setTranslationY(-300);
        petal.setRotation(r.nextInt(360));

        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ObjectAnimator.ofFloat(petal, "alpha", 0f, 0.6f, 0f),
                ObjectAnimator.ofFloat(petal, "translationY", -300, 1100),
                ObjectAnimator.ofFloat(petal, "translationX", startX, endX),
                ObjectAnimator.ofFloat(petal, "rotation", petal.getRotation(), petal.getRotation() + r.nextInt(200) + 120)
        );
        set.setDuration(3500 + r.nextInt(1500));
        set.setStartDelay(500 + r.nextInt(1000));

        set.addListener(new Animator.AnimatorListener() {
            @Override public void onAnimationEnd(Animator a) {
                if (!isTransitioning && !isFinishing()) {
                    animateOnePetalFall(petal);
                }
            }
            @Override public void onAnimationStart(Animator a) {}
            @Override public void onAnimationCancel(Animator a) {}
            @Override public void onAnimationRepeat(Animator a) {}
        });
        set.start();
    }
}
