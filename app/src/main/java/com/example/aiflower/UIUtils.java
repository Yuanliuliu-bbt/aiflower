package com.example.aiflower;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

public class UIUtils {
    @SuppressWarnings("deprecation")
    public static void setupStatusBar(Activity activity, View topBar) {
        Window window = activity.getWindow();

        // 启用边到边显示 (AndroidX 版本, 向下兼容)
        WindowCompat.setDecorFitsSystemWindows(window, false);

        // 透明状态栏 (API < 35 需要; API 35+ 已是默认行为)
        if (Build.VERSION.SDK_INT < 35) {
            window.setStatusBarColor(Color.TRANSPARENT);
        }

        // API < 30: 旧式 stable layout 标志, 确保内容延伸到状态栏后面
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            window.getDecorView().setSystemUiVisibility(
                    window.getDecorView().getSystemUiVisibility()
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }

        if (topBar != null) {
            ViewCompat.setOnApplyWindowInsetsListener(topBar, (v, insets) -> {
                int top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                v.setPadding(v.getPaddingLeft(), top, v.getPaddingRight(), v.getPaddingBottom());

                ViewGroup.LayoutParams lp = v.getLayoutParams();
                lp.height = (int) (56 * v.getResources().getDisplayMetrics().density) + top;
                v.setLayoutParams(lp);
                return insets;
            });
        }
    }
}
