package com.example.aiflower.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class FlowerCanvas extends View {

    private String flowerName = "";
    private Paint petalPaint, centerPaint, stemPaint, leafPaint, stamenPaint, veinPaint;
    private List<FallingPetal> fallingPetals = new ArrayList<>();
    private Random random = new Random();
    private ValueAnimator animator;
    private float rotationAngle = 0f;
    private float breathePhase = 0f;
    private int[] petalColors = new int[]{0xFFFFB6C1, 0xFFFF69B4};
    private int[] leafColors = new int[]{0xFF66BB6A, 0xFF4CAF50};

    public FlowerCanvas(Context context) {
        super(context);
        init();
    }

    public FlowerCanvas(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        petalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        petalPaint.setStyle(Paint.Style.FILL);

        centerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerPaint.setStyle(Paint.Style.FILL);

        stamenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        stamenPaint.setStyle(Paint.Style.FILL);
        stamenPaint.setColor(Color.parseColor("#FFD700"));

        stemPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        stemPaint.setStyle(Paint.Style.STROKE);
        stemPaint.setStrokeWidth(5f);
        stemPaint.setColor(Color.parseColor("#5B8C5A"));

        leafPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        leafPaint.setStyle(Paint.Style.FILL);

        veinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        veinPaint.setStyle(Paint.Style.STROKE);
        veinPaint.setStrokeWidth(1f);
        veinPaint.setColor(Color.argb(80, 255, 255, 255));

        petalColors = new int[]{0xFFFFB6C1, 0xFFFF69B4};
        leafColors = new int[]{0xFF66BB6A, 0xFF4CAF50};

        for (int i = 0; i < 25; i++) {
            fallingPetals.add(new FallingPetal());
        }

        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(3000);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            updatePetals();
            rotationAngle = (rotationAngle + 0.2f) % 360f;
            breathePhase += 0.05f;
            invalidate();
        });
        animator.start();
    }

    public void setFlowerName(String name) {
        this.flowerName = name;
        applyFlowerConfig(name);
        invalidate();
    }

    private void applyFlowerConfig(String name) {
        if (name == null) {
            petalColors = new int[]{0xFFFFB6C1, 0xFFFF69B4};
            leafColors = new int[]{0xFF66BB6A, 0xFF4CAF50};
            return;
        }
        if (name.contains("梅")) {
            petalColors = new int[]{0xFFFFE4E1, 0xFFFF69B4, 0xFFFF1493};
            leafColors = new int[]{0xFF5B8C5A, 0xFF3D6B3D};
        } else if (name.contains("牡丹")) {
            petalColors = new int[]{0xFFFFF0F5, 0xFFFF1493, 0xFFC71585};
            leafColors = new int[]{0xFF6B9B4A, 0xFF4A7A3A};
        } else if (name.contains("荷") || name.contains("莲")) {
            petalColors = new int[]{0xFFFFF5F5, 0xFFFFB6C1, 0xFFFF69B4};
            leafColors = new int[]{0xFF5B9A5A, 0xFF3D7A3D};
        } else if (name.contains("菊")) {
            petalColors = new int[]{0xFFFFF8DC, 0xFFFFD700, 0xFFFFA500};
            leafColors = new int[]{0xFF5B8C5A, 0xFF3D6B3D};
        } else if (name.contains("兰")) {
            petalColors = new int[]{0xFFF8F0FF, 0xFFC39BDB, 0xFF9B59B6};
            leafColors = new int[]{0xFF4A8C4A, 0xFF2D6B2D};
        } else if (name.contains("桃")) {
            petalColors = new int[]{0xFFFFF0F5, 0xFFFFB7B2, 0xFFFF8A80};
            leafColors = new int[]{0xFF6B9B4A, 0xFF4A7A3A};
        } else if (name.contains("樱")) {
            petalColors = new int[]{0xFFFFFAFA, 0xFFFFD1DC, 0xFFFFB7C5};
            leafColors = new int[]{0xFF6B9B4A, 0xFF4A7A3A};
        } else if (name.contains("玫瑰")) {
            petalColors = new int[]{0xFFFFE4E1, 0xFFFF1744, 0xFFD50000};
            leafColors = new int[]{0xFF4A8C3A, 0xFF2D6B2D};
        } else {
            String[] hueGroups = {"#FFB6C1:#FF69B4", "#FFD1DC:#FF1493", "#FFE0B2:#FF9800", "#E1BEE7:#9C27B0"};
            String[] picked = hueGroups[random.nextInt(hueGroups.length)].split(":");
            petalColors = new int[]{Color.parseColor("#FFF5F5"), Color.parseColor(picked[0]), Color.parseColor(picked[1])};
            leafColors = new int[]{0xFF66BB6A, 0xFF4CAF50};
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = Math.min(cx, cy) * 0.55f;

        canvas.save();

        // 花茎
        float stemTop = cy + r * 0.7f;
        float stemBot = getHeight() - 10;
        canvas.drawLine(cx, stemTop, cx, stemBot, stemPaint);

        // 叶子
        drawLeaf(canvas, cx, stemTop + r * 0.35f, -35, r * 0.6f);
        drawLeaf(canvas, cx, stemTop + r * 0.7f, 25, r * 0.55f);

        // 花朵主体带轻微旋转和呼吸
        canvas.save();
        canvas.rotate(rotationAngle * 0.3f, cx, cy);
        float breathe = 0.95f + 0.05f * (float) Math.sin(breathePhase);
        canvas.scale(breathe, breathe, cx, cy);

        drawFlower(canvas, cx, cy, r);

        canvas.restore();

        // 飘落花瓣
        for (FallingPetal p : fallingPetals) {
            p.update(getWidth(), getHeight());
            p.draw(canvas);
        }

        canvas.restore();
    }

    private void drawFlower(Canvas canvas, float cx, float cy, float r) {
        int layers = getLayerCount();
        int petalsPerLayer = getPetalCount();

        for (int layer = 0; layer < layers; layer++) {
            float layerR = r * (0.85f - layer * 0.15f);
            float offset = (layer % 2 == 0) ? 0f : (180f / petalsPerLayer);
            int alpha = 255 - layer * 25;

            for (int i = 0; i < petalsPerLayer; i++) {
                float angle = (360f / petalsPerLayer) * i + offset;
                double rad = Math.toRadians(angle);

                float px = cx + (float) (Math.cos(rad) * layerR * 0.25f);
                float py = cy + (float) (Math.sin(rad) * layerR * 0.25f);

                canvas.save();
                canvas.translate(px, py);
                canvas.rotate(angle);

                drawPetal(canvas, 0, 0, layerR, alpha);
                canvas.restore();
            }
        }

        // 花蕊
        drawCenter(canvas, cx, cy, r * 0.22f);
    }

    private void drawPetal(Canvas canvas, float x, float y, float size, int alpha) {
        float petalH = size * 0.72f;
        float petalW = size * 0.32f;

        // 花瓣渐变
        int[] colors = new int[petalColors.length];
        for (int i = 0; i < petalColors.length; i++) {
            colors[i] = Color.argb(
                    Math.min(255, Color.alpha(petalColors[i]) + alpha - 200),
                    Color.red(petalColors[i]),
                    Color.green(petalColors[i]),
                    Color.blue(petalColors[i]));
        }
        RadialGradient g = new RadialGradient(x, y - petalH * 0.3f, petalH,
                colors, null, Shader.TileMode.CLAMP);
        petalPaint.setShader(g);

        Path path = buildPetalPath(x, y, petalW, petalH);
        canvas.drawPath(path, petalPaint);
        petalPaint.setShader(null);

        // 花瓣中脉
        veinPaint.setAlpha(40);
        canvas.drawLine(x, y - petalH * 0.85f, x, y + petalH * 0.1f, veinPaint);
    }

    private Path buildPetalPath(float x, float y, float w, float h) {
        Path path = new Path();
        String name = flowerName != null ? flowerName : "";

        if (name.contains("菊")) {
            // 菊花：细长卷曲花瓣
            path.moveTo(x, y - h);
            path.cubicTo(x - w * 0.3f, y - h * 0.4f, x - w * 0.6f, y + h * 0.1f, x - w * 0.2f, y + h * 0.15f);
            path.cubicTo(x, y + h * 0.1f, x + w * 0.6f, y + h * 0.1f, x + w * 0.2f, y + h * 0.15f);
            path.cubicTo(x + w * 0.6f, y - h * 0.4f, x + w * 0.3f, y - h * 0.6f, x, y - h);
        } else if (name.contains("荷") || name.contains("莲")) {
            // 荷花：宽大尖瓣
            path.moveTo(x, y - h);
            path.cubicTo(x - w * 0.7f, y - h * 0.5f, x - w, y + h * 0.05f, x - w * 0.15f, y + h * 0.12f);
            path.quadTo(x, y + h * 0.05f, x + w * 0.15f, y + h * 0.12f);
            path.cubicTo(x + w, y + h * 0.05f, x + w * 0.7f, y - h * 0.5f, x, y - h);
        } else if (name.contains("兰")) {
            // 兰花：细长椭圆
            path.moveTo(x, y - h);
            path.cubicTo(x - w * 0.5f, y - h * 0.6f, x - w * 0.7f, y + h * 0.2f, x - w * 0.1f, y + h * 0.1f);
            path.quadTo(x, y + h * 0.05f, x + w * 0.1f, y + h * 0.1f);
            path.cubicTo(x + w * 0.7f, y + h * 0.2f, x + w * 0.5f, y - h * 0.6f, x, y - h);
        } else {
            // 梅花/牡丹/玫瑰/默认：圆润花瓣
            path.moveTo(x, y - h);
            path.cubicTo(x - w, y - h * 0.5f, x - w * 0.9f, y + h * 0.15f, x - w * 0.1f, y + h * 0.1f);
            path.quadTo(x, y + h * 0.05f, x + w * 0.1f, y + h * 0.1f);
            path.cubicTo(x + w * 0.9f, y + h * 0.15f, x + w, y - h * 0.5f, x, y - h);
        }
        path.close();
        return path;
    }

    private void drawCenter(Canvas canvas, float cx, float cy, float r) {
        // 花蕊底色
        centerPaint.setShader(new RadialGradient(cx, cy, r,
                new int[]{Color.parseColor("#FFD700"), Color.parseColor("#FF8F00"), Color.parseColor("#E65100")},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, centerPaint);
        centerPaint.setShader(null);

        // 蕊点
        int dotCount = 12;
        for (int i = 0; i < dotCount; i++) {
            float angle = i * (360f / dotCount);
            double rad = Math.toRadians(angle);
            float dist = r * 0.55f;
            float dx = (float) (Math.cos(rad) * dist);
            float dy = (float) (Math.sin(rad) * dist);
            float dotR = r * 0.12f;
            stamenPaint.setAlpha(200);
            canvas.drawCircle(cx + dx, cy + dy, dotR, stamenPaint);
        }
        // 中心点
        stamenPaint.setAlpha(255);
        canvas.drawCircle(cx, cy, r * 0.18f, stamenPaint);
    }

    private void drawLeaf(Canvas canvas, float x, float y, float angle, float size) {
        if (leafColors == null || leafColors.length == 0) {
            leafColors = new int[]{0xFF66BB6A, 0xFF4CAF50};
        }
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(angle);

        // 叶面渐变
        leafPaint.setShader(new LinearGradient(0, -size * 0.3f, 0, size * 0.3f,
                leafColors, null, Shader.TileMode.CLAMP));

        Path leafPath = new Path();
        leafPath.moveTo(0, -size * 0.45f);
        leafPath.cubicTo(-size * 0.25f, -size * 0.2f, -size * 0.3f, size * 0.2f, 0, size * 0.45f);
        leafPath.cubicTo(size * 0.3f, size * 0.2f, size * 0.25f, -size * 0.2f, 0, -size * 0.45f);
        leafPath.close();
        canvas.drawPath(leafPath, leafPaint);
        leafPaint.setShader(null);

        // 叶脉
        veinPaint.setAlpha(60);
        canvas.drawLine(0, -size * 0.4f, 0, size * 0.4f, veinPaint);
        for (int i = 1; i <= 3; i++) {
            float yOff = -size * 0.35f + i * size * 0.18f;
            float vLen = size * 0.12f;
            canvas.drawLine(0, yOff, -vLen, yOff - 2, veinPaint);
            canvas.drawLine(0, yOff, vLen, yOff - 2, veinPaint);
        }

        canvas.restore();
    }

    private int getLayerCount() {
        if (flowerName == null) return 1;
        if (flowerName.contains("牡丹") || flowerName.contains("玫瑰")) return 3;
        if (flowerName.contains("菊")) return 2;
        return 1;
    }

    private int getPetalCount() {
        if (flowerName == null) return 6;
        if (flowerName.contains("菊")) return 18;
        if (flowerName.contains("牡丹")) return 8;
        if (flowerName.contains("兰")) return 5;
        if (flowerName.contains("梅")) return 5;
        if (flowerName.contains("荷") || flowerName.contains("莲")) return 7;
        if (flowerName.contains("桃") || flowerName.contains("樱")) return 5;
        if (flowerName.contains("玫瑰")) return 7;
        return 6;
    }

    private void updatePetals() {
        for (FallingPetal p : fallingPetals) {
            p.y += p.speed;
            p.rotation += p.rotationSpeed;
            p.x += p.drift;
            if (p.y > getHeight() + 60) p.reset(getWidth());
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) animator.cancel();
    }

    private class FallingPetal {
        float x, y, speed, rotation, rotationSpeed, drift;
        float w, h;
        int alpha, color;
        boolean isChrysanthemum;
        final Paint paint;
        final Path path = new Path();

        FallingPetal() {
            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setStyle(Paint.Style.FILL);
            color = petalColors != null && petalColors.length > 0
                    ? petalColors[petalColors.length - 1] : 0xFFFFB6C1;
            reset(0);
        }

        void reset(int width) {
            Random r = new Random();
            x = r.nextFloat() * (width > 0 ? width : 600);
            y = -r.nextFloat() * 300;
            speed = 1.2f + r.nextFloat() * 2.8f;
            rotation = r.nextFloat() * 360;
            rotationSpeed = -1.5f + r.nextFloat() * 3f;
            drift = -0.3f + r.nextFloat() * 0.6f;
            float s = 8 + r.nextFloat() * 10;
            w = s * 0.45f;
            h = s;
            alpha = 60 + r.nextInt(100);
            isChrysanthemum = flowerName != null && flowerName.contains("菊");
            buildPath();
        }

        void buildPath() {
            path.reset();
            if (isChrysanthemum) {
                path.moveTo(0, -h);
                path.cubicTo(-w * 0.2f, -h * 0.3f, -w * 0.5f, h * 0.3f, -w * 0.1f, h * 0.15f);
                path.cubicTo(0, h * 0.1f, w * 0.5f, h * 0.3f, w * 0.1f, h * 0.15f);
                path.cubicTo(w * 0.3f, -h * 0.3f, w * 0.2f, -h * 0.5f, 0, -h);
            } else {
                path.moveTo(0, -h);
                path.cubicTo(-w, -h * 0.4f, -w * 0.9f, h * 0.2f, -w * 0.1f, h * 0.1f);
                path.quadTo(0, h * 0.05f, w * 0.1f, h * 0.1f);
                path.cubicTo(w * 0.9f, h * 0.2f, w, -h * 0.4f, 0, -h);
            }
            path.close();
        }

        void update(int width, int height) {
            y += speed;
            rotation += rotationSpeed;
            x += drift;
            if (y > height + 60) reset(width);
        }

        void draw(Canvas canvas) {
            paint.setColor(color);
            paint.setAlpha(alpha);

            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(rotation);
            canvas.drawPath(path, paint);
            canvas.restore();
        }
    }
}
