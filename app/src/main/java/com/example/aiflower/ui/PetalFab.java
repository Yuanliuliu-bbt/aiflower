package com.example.aiflower.ui;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;

/**
 * 花瓣FAB - 点击展开三个菜单项，竖直排列在FAB上方
 */
public class PetalFab extends FrameLayout {

    private View fabButton, maskOverlay;
    private View menuGarden, menuEncyc, menuProfile;
    private boolean isExpanded = false;

    public PetalFab(Context context) {
        super(context);
    }

    public PetalFab(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void bindViews(View fab, View mask, View garden, View encyc, View profile) {
        this.fabButton = fab;
        this.maskOverlay = mask;
        this.menuGarden = garden;
        this.menuEncyc = encyc;
        this.menuProfile = profile;

        fabButton.setOnClickListener(v -> toggle());
        maskOverlay.setOnClickListener(v -> collapse());
        maskOverlay.setVisibility(GONE);
    }

    public void toggle() {
        if (isExpanded) collapse(); else expand();
    }

    public void expand() {
        if (isExpanded) return;
        isExpanded = true;

        maskOverlay.setVisibility(VISIBLE);
        ObjectAnimator.ofFloat(maskOverlay, "alpha", 0f, 0.4f).setDuration(200);

        popup(menuProfile, dp(90), 0);
        popup(menuEncyc,  dp(150), 50);
        popup(menuGarden,  dp(210), 100);

        fabButton.animate().rotation(45f).setDuration(250).start();
    }

    private void popup(View view, float offsetY, long delay) {
        view.setVisibility(VISIBLE);
        view.setAlpha(0f);
        view.setScaleX(0.4f);
        view.setScaleY(0.4f);
        view.setTranslationY(offsetY);

        view.animate()
                .alpha(1f)
                .scaleX(1f).scaleY(1f)
                .translationY(0f)
                .setDuration(280)
                .setStartDelay(delay)
                .setInterpolator(new OvershootInterpolator(0.6f))
                .start();
    }

    public void collapse() {
        if (!isExpanded) return;
        isExpanded = false;

        ObjectAnimator maskFade = ObjectAnimator.ofFloat(maskOverlay, "alpha", 0.4f, 0f);
        maskFade.setDuration(200);
        maskFade.addListener(new Animator.AnimatorListener() {
            @Override public void onAnimationStart(Animator a) {}
            @Override public void onAnimationEnd(Animator a) { maskOverlay.setVisibility(GONE); }
            @Override public void onAnimationCancel(Animator a) {}
            @Override public void onAnimationRepeat(Animator a) {}
        });
        maskFade.start();

        shrink(menuProfile, dp(90), 0);
        shrink(menuEncyc,  dp(150), 40);
        shrink(menuGarden,  dp(210), 80);

        fabButton.animate().rotation(0f).setDuration(200).start();
    }

    private void shrink(View view, float offsetY, long delay) {
        view.animate()
                .alpha(0f)
                .scaleX(0.4f).scaleY(0.4f)
                .translationY(offsetY)
                .setDuration(160)
                .setStartDelay(delay)
                .withEndAction(() -> view.setVisibility(GONE))
                .start();
    }

    public boolean isExpanded() {
        return isExpanded;
    }

    public void setMenuListeners(OnClickListener garden, OnClickListener encyc, OnClickListener profile) {
        menuGarden.setOnClickListener(v -> { collapse(); garden.onClick(v); });
        menuEncyc.setOnClickListener(v -> { collapse(); encyc.onClick(v); });
        menuProfile.setOnClickListener(v -> { collapse(); profile.onClick(v); });
    }

    private float dp(float dp) {
        return dp * getResources().getDisplayMetrics().density;
    }
}
