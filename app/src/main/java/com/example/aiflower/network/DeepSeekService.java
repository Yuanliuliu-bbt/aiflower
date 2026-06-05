package com.example.aiflower.network;

import android.util.Log;

import com.example.aiflower.BuildConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class DeepSeekService {
    private static final String TAG = "DeepSeekService";
    private static final String API_URL = "https://api.deepseek.com/chat/completions";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final int MAX_RETRIES = 2;

    private final OkHttpClient client;

    public DeepSeekService() {
        client = new OkHttpClient.Builder()
                .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .build();
    }

    private String callDeepSeek(String prompt, int maxTokens, float temperature) throws IOException {
        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", prompt);

        JsonArray messages = new JsonArray();
        messages.add(userMsg);

        JsonObject body = new JsonObject();
        body.addProperty("model", "deepseek-chat");
        body.add("messages", messages);
        body.addProperty("max_tokens", maxTokens);
        body.addProperty("temperature", temperature);

        Request request = new Request.Builder()
                .url(API_URL)
                .post(RequestBody.create(body.toString(), JSON))
                .addHeader("Authorization", "Bearer " + BuildConfig.DEEPSEEK_API_KEY)
                .build();

        return executeWithRetry(request);
    }

    private String executeWithRetry(Request request) throws IOException {
        IOException lastError = null;
        for (int i = 0; i <= MAX_RETRIES; i++) {
            try {
                Response response = client.newCall(request).execute();
                if (response.body() == null) throw new IOException("DeepSeek响应为空");
                String json = response.body().string();

                if (!response.isSuccessful()) {
                    String errMsg = "DeepSeek请求失败: HTTP " + response.code();
                    Log.e(TAG, errMsg + " - " + json);
                    response.close();
                    throw new IOException(errMsg);
                }
                response.close();
                return parseResponse(json);
            } catch (IOException e) {
                lastError = e;
                if (i < MAX_RETRIES) {
                    try {
                        Thread.sleep((long) Math.pow(2, i) * 1000);
                    } catch (InterruptedException ignored) {}
                }
            }
        }
        throw lastError != null ? lastError : new IOException("DeepSeek请求失败");
    }

    public String generateCareGuide(String flowerName) throws IOException {
        return callDeepSeek(
                "请为" + flowerName + "生成一份详细的养护指南，包含：浇水建议、光照需求、适宜温度、施肥方法、注意事项。用简洁中文回答。",
                512, 0.7f);
    }

    public String generateFlowerStory(String flowerName) throws IOException {
        return callDeepSeek(
                "请为" + flowerName + "编写一段约100字的花语故事，包括其花语含义和简短的文化典故背景。语言优美、诗意。",
                300, 0.8f);
    }

    public String generateAll(String flowerName) throws IOException {
        String prompt = "请为" + flowerName + "提供以下内容，用指定格式返回：\n\n" +
                "【养护指南】\n提供浇水、光照、温度、施肥、注意事项等养护建议。\n\n" +
                "【百科信息】\n提供科属分类、花期、形态特征、地理分布。\n\n" +
                "【花语】\n用一句话概括" + flowerName + "的花语含义（如：纯洁的爱、高洁的品格等），15字以内。\n\n" +
                "【花语故事】\n约100字的花语含义和文化典故。\n\n" +
                "【诗词】\n请先判断：中国古典文学中是否有关于" + flowerName + "的真实传世诗词？\n" +
                "- 如有，请提供原文，第一行写作者和出处（如：—— 《山园小梅》· 林逋）\n" +
                "- 如确实没有经典传世诗词，第一行写(NO_CLASSICAL)，然后创作一首并标注(AI创作)\n\n" +
                "【标签】\n提供3-4个文化标签，用逗号分隔。\n\n" +
                "请务必用【】标记各部分标题。";
        return callDeepSeek(prompt, 1200, 0.8f);
    }

    public String generateEnvironmentRecommendation(String prompt) throws IOException {
        return callDeepSeek(prompt, 800, 0.7f);
    }

    public String generateEncyclopedia(String flowerName) throws IOException {
        return callDeepSeek(
                "请为" + flowerName + "提供以下信息：科属分类、花期、形态特征、地理分布。用简洁中文回答。",
                300, 0.5f);
    }

    private String parseResponse(String json) {
        try {
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            JsonArray choices = obj.getAsJsonArray("choices");
            if (choices.size() > 0) {
                JsonObject first = choices.get(0).getAsJsonObject();
                JsonObject message = first.getAsJsonObject("message");
                return message.get("content").getAsString().trim();
            }
        } catch (Exception e) {
            Log.e(TAG, "解析DeepSeek响应失败", e);
        }
        return "";
    }
}
