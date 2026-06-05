package com.example.aiflower.ui;

import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.example.aiflower.network.BaiduAiService.PlantResult;

import java.util.List;

/**
 * 三档置信度处理
 * ≥85%: 直接揭晓
 * 70-85%: 最佳 + "可能也是"备选
 * <70%: 拍摄引导 + 模糊推荐
 */
public class ConfidenceHandler {
    private static final String TAG = "ConfidenceHandler";

    private final View layoutConfHint;
    private final TextView tvConfHint;
    private final ResultCallback callback;

    public interface ResultCallback {
        void onHighConfidence(PlantResult top);
        void onMediumConfidence(List<PlantResult> results);
        void onLowConfidence(List<PlantResult> results);
        void onLoadAdditionalContent();
    }

    public ConfidenceHandler(View layoutConfHint, TextView tvConfHint, ResultCallback callback) {
        this.layoutConfHint = layoutConfHint;
        this.tvConfHint = tvConfHint;
        this.callback = callback;
    }

    public void handle(List<PlantResult> results) {
        PlantResult top = results.get(0);
        float confidence = top.score;

        if (confidence >= 0.85f) {
            callback.onHighConfidence(top);
            Log.d(TAG, "高置信度: " + top.name + " = " + String.format("%.1f%%", top.score * 100));
        } else if (confidence >= 0.70f) {
            callback.onMediumConfidence(results);
            Log.d(TAG, "中置信度: " + results.get(0).name + " = " +
                    String.format("%.1f%%", results.get(0).score * 100));
        } else {
            callback.onLowConfidence(results);
            Log.d(TAG, "低置信度: " + results.get(0).name + " = " +
                    String.format("%.1f%%", results.get(0).score * 100));
        }

        callback.onLoadAdditionalContent();
    }

    public void showLow(String msg) {
        layoutConfHint.setVisibility(View.VISIBLE);
        tvConfHint.setText(msg);
    }

    public void showLowWithAlternatives(List<PlantResult> results) {
        layoutConfHint.setVisibility(View.VISIBLE);

        StringBuilder hint = new StringBuilder("无法确定，帮我看得更准一点？\n\n");
        hint.append("拍摄小建议:\n");
        hint.append("· 请让花朵占画面更大些\n");
        hint.append("· 尝试转到花朵正面角度\n");
        hint.append("· 保持稳定，避免晃动\n\n");

        if (!results.isEmpty()) {
            hint.append("以下是可能的近亲花卉:\n");
            for (PlantResult pr : results) {
                hint.append("· ").append(pr.name)
                    .append(" (").append(String.format("%.0f%%", pr.score * 100)).append(")\n");
            }
        }
        tvConfHint.setText(hint.toString());
    }
}
