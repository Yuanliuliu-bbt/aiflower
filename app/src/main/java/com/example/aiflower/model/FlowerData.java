package com.example.aiflower.model;

/**
 * 花卉数据模型
 */
public class FlowerData {
    private String name;           // 中文名
    private String scientificName; // 学名
    private String flowerLanguage; // 花语
    private String family;         // 科属
    private String bloomPeriod;    // 花期
    private String description;    // 形态描述
    private String careGuide;      // AI养护指南
    private String poetry;         // 古诗词
    private String legend;         // 传说典故
    private String videoUrl;       // 视频URL
    private String imageBase64;    // 识别原图Base64
    private String imagePath;      // 原图本地路径
    private float confidence;      // 置信度
    private long collectTime;      // 收藏时间
    private String jsonCache;      // 完整JSON缓存

    public FlowerData() {}

    public FlowerData(String name, String scientificName) {
        this.name = name;
        this.scientificName = scientificName;
        this.collectTime = System.currentTimeMillis();
    }

    // Getters & Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getScientificName() { return scientificName; }
    public void setScientificName(String scientificName) { this.scientificName = scientificName; }

    public String getFlowerLanguage() { return flowerLanguage; }
    public void setFlowerLanguage(String flowerLanguage) { this.flowerLanguage = flowerLanguage; }

    public String getFamily() { return family; }
    public void setFamily(String family) { this.family = family; }

    public String getBloomPeriod() { return bloomPeriod; }
    public void setBloomPeriod(String bloomPeriod) { this.bloomPeriod = bloomPeriod; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCareGuide() { return careGuide; }
    public void setCareGuide(String careGuide) { this.careGuide = careGuide; }

    public String getPoetry() { return poetry; }
    public void setPoetry(String poetry) { this.poetry = poetry; }

    public String getLegend() { return legend; }
    public void setLegend(String legend) { this.legend = legend; }

    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }

    public String getImageBase64() { return imageBase64; }
    public void setImageBase64(String imageBase64) { this.imageBase64 = imageBase64; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public float getConfidence() { return confidence; }
    public void setConfidence(float confidence) { this.confidence = confidence; }

    public long getCollectTime() { return collectTime; }
    public void setCollectTime(long collectTime) { this.collectTime = collectTime; }

    public String getJsonCache() { return jsonCache; }
    public void setJsonCache(String jsonCache) { this.jsonCache = jsonCache; }

    /**
     * 获取置信度等级: 0=低, 1=中, 2=高
     */
    public int getConfidenceLevel() {
        if (confidence >= 0.85f) return 2;
        if (confidence >= 0.70f) return 1;
        return 0;
    }
}
