package com.example.aiflower.network;

import android.util.Base64;
import android.util.Log;

import com.example.aiflower.BuildConfig;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * 百度AI服务 - 植物识别 + TTS语音合成
 */
public class BaiduAiService {
    private static final String TAG = "BaiduAiService";
    private static final String PLANT_API = "https://aip.baidubce.com/rest/2.0/image-classify/v1/plant";
    private static final String TOKEN_API = "https://aip.baidubce.com/oauth/2.0/token";
    private static final String TTS_API = "https://tsn.baidu.com/text2audio";

    private final OkHttpClient client;
    private final Gson gson = new Gson();
    private String accessToken;

    public BaiduAiService() {
        client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    /**
     * 获取Access Token (用于植物识别)
     */
    public String getAccessToken() throws IOException {
        if (accessToken != null && !accessToken.isEmpty()) return accessToken;

        String url = TOKEN_API + "?grant_type=client_credentials" +
                "&client_id=" + BuildConfig.BAIDU_API_KEY +
                "&client_secret=" + BuildConfig.BAIDU_SECRET_KEY;

        Request request = new Request.Builder().url(url).get().build();
        try (Response response = client.newCall(request).execute()) {
            if (response.body() == null) throw new IOException("Token response empty");
            String json = response.body().string();
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            accessToken = obj.get("access_token").getAsString();
            Log.d(TAG, "Token获取成功: " + accessToken.substring(0, 8) + "...");
            return accessToken;
        }
    }

    /**
     * 植物识别 - 传入Base64编码的图片，返回识别结果列表
     */
    public List<PlantResult> recognizePlant(String imageBase64) throws IOException {
        String token = getAccessToken();
        try {
            return recognizePlantWithToken(imageBase64, token);
        } catch (IOException e) {
            // Token过期,刷新后重试一次
            if (e.getMessage() != null && e.getMessage().contains("token")) {
                accessToken = null;
                token = getAccessToken();
                return recognizePlantWithToken(imageBase64, token);
            }
            throw e;
        }
    }

    private List<PlantResult> recognizePlantWithToken(String imageBase64, String token) throws IOException {
        String url = PLANT_API + "?access_token=" + token;

        FormBody formBody = new FormBody.Builder()
                .add("image", imageBase64)
                .add("top_num", "3")
                .build();

        Request request = new Request.Builder()
                .url(url)
                .post(formBody)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (response.body() == null) throw new IOException("识别响应为空");
            String json = response.body().string();
            Log.d(TAG, "识别结果: " + json.substring(0, Math.min(200, json.length())));
            // 检查token过期
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            if (obj.has("error_code")) {
                int code = obj.get("error_code").getAsInt();
                if (code == 110 || code == 111) {
                    throw new IOException("token expired");
                }
            }
            return parsePlantResults(json);
        }
    }

    /**
     * TTS语音合成 - 将文本转为语音字节数组
     */
    public byte[] textToSpeech(String text) throws IOException {
        String token = getAccessToken();
        String cuid = "aiflower_" + System.currentTimeMillis();

        FormBody formBody = new FormBody.Builder()
                .add("tok", token)
                .add("tex", text)
                .add("cuid", cuid)
                .add("ctp", "1")     // 1=服务端
                .add("lan", "zh")    // 中文
                .add("spd", "4")     // 语速: 0-9, 4=中速
                .add("pit", "5")     // 语调: 0-9
                .add("vol", "7")     // 音量: 0-9
                .add("per", "0")     // 发音人: 0=女声
                .add("aue", "3")     // 格式: 3=mp3
                .build();

        Request request = new Request.Builder()
                .url(TTS_API)
                .post(formBody)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (response.body() == null) throw new IOException("TTS响应为空");
            String contentType = response.header("Content-Type", "");
            if (contentType.contains("audio")) {
                return response.body().bytes();
            } else {
                String errorJson = response.body().string();
                Log.e(TAG, "TTS错误响应: " + errorJson);
                String detail = parseTtsError(errorJson);
                throw new IOException("TTS合成失败: " + detail);
            }
        }
    }

    private String parseTtsError(String json) {
        try {
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            int errNo = obj.has("err_no") ? obj.get("err_no").getAsInt() : -1;
            String errMsg = obj.has("err_msg") ? obj.get("err_msg").getAsString() : "未知错误";
            switch (errNo) {
                case 500: return "文本过长或不支持(500) - 请缩短文本";
                case 501: return "参数错误(501) - " + errMsg;
                case 502: return "Token验证失败(502) - 请检查API Key或开通TTS服务";
                case 503: return "合成引擎错误(503) - 请稍后重试";
                default: return errNo + ": " + errMsg;
            }
        } catch (Exception e) {
            return "无法解析错误: " + json;
        }
    }

    /**
     * 解析植物识别返回的JSON
     */
    private List<PlantResult> parsePlantResults(String json) {
        List<PlantResult> results = new ArrayList<>();
        try {
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            JsonArray resultArray = obj.getAsJsonArray("result");
            for (int i = 0; i < resultArray.size(); i++) {
                JsonObject item = resultArray.get(i).getAsJsonObject();
                PlantResult pr = new PlantResult();
                pr.name = item.get("name").getAsString();
                pr.score = item.get("score").getAsFloat();
                if (item.has("baike_info")) {
                    JsonObject baike = item.getAsJsonObject("baike_info");
                    pr.description = baike.has("description") ? baike.get("description").getAsString() : "";
                    pr.imageUrl = baike.has("image_url") ? baike.get("image_url").getAsString() : "";
                }
                results.add(pr);
            }
        } catch (Exception e) {
            Log.e(TAG, "解析识别结果失败", e);
        }
        return results;
    }

    /**
     * 植物识别结果
     */
    public static class PlantResult {
        public String name;        // 花名
        public float score;        // 置信度
        public String description; // 百科描述
        public String imageUrl;    // 百科图片URL
    }
}
