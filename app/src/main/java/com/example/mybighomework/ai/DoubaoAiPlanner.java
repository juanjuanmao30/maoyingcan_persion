package com.example.mybighomework.ai;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.example.mybighomework.StudyPlan;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Doubao AI 的占位实现。
 * 如果在 SharedPreferences 找不到 key，会返回模拟结果作为回退。
 */
public class DoubaoAiPlanner implements AiPlanner {

    private static final String PREFS = "ai_prefs";
    private static final String KEY_API = "doubao_api_key";
    private static final String KEY_BASE = "doubao_api_base";

    private final Context context;
    private final OkHttpClient client;
    private final Handler mainHandler;
    private final Gson gson;

    public DoubaoAiPlanner(Context ctx){
        this.context = ctx.getApplicationContext();
        this.client = new OkHttpClient.Builder()
            .callTimeout(java.time.Duration.ofSeconds(20))
            .build();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.gson = new Gson();
    }

    public boolean isConfigured(){
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = sp.getString(KEY_API, "");
        String base = sp.getString(KEY_BASE, "");
        return key != null && !key.isEmpty() && base != null && !base.isEmpty();
    }

    @Override
    public void generatePlan(List<String> areas, int dailyMinutes, int daysPerWeek, Callback cb) {
        if(!isConfigured()){
            // 返回一个本地模拟结果（主线程回调）
            mainHandler.post(() -> {
                List<StudyPlan> plans = new ArrayList<>();
                int per = Math.max(10, dailyMinutes / Math.max(1, areas.size()));
                for (String a : areas){
                    StudyPlan p = new StudyPlan(a + " 强化", a, "每日练习 " + per + " 分钟：题目练习 + 讲解", "", per + " 分钟", "中");
                    p.setActiveToday(true);
                    plans.add(p);
                }
                cb.onSuccess(plans);
            });
            return;
        }

        // 如果配置了 key 和 base，则构造请求发送给豆包（示例形式，需根据实际 API 文档调整）
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String apiKey = sp.getString(KEY_API, "");
        String base = sp.getString(KEY_BASE, "");

        // 构造请求体（JSON），实际字段需按豆包文档调整
        Type t = new TypeToken<List<String>>(){}.getType();
        String areasJson = gson.toJson(areas, t);
        String bodyJson = gson.toJson(new RequestPayload(areas, dailyMinutes, daysPerWeek));

        RequestBody body = RequestBody.create(bodyJson, MediaType.parse("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url(base + "/v1/generate_study_plan")
                .addHeader("Authorization", "Bearer " + apiKey)
                .post(body)
                .build();

        client.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                mainHandler.post(() -> cb.onError(e));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                String resp = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()){
                    mainHandler.post(() -> cb.onError(new IOException("HTTP " + response.code() + ": " + resp)));
                    return;
                }

                if (resp.isEmpty()){
                    mainHandler.post(() -> cb.onError(new IOException("Empty response from Doubao")));
                    return;
                }

                try{
                    // 解析返回的计划项，假设返回格式为 [{"title":"...","description":"...","durationMinutes":30}, ...]
                    Type listType = new TypeToken<List<SimplePlan>>(){}.getType();
                    List<SimplePlan> simples = gson.fromJson(resp, listType);
                    if (simples == null || simples.isEmpty()){
                        mainHandler.post(() -> cb.onError(new IOException("Doubao returned no plans")));
                        return;
                    }

                    List<StudyPlan> plans = new ArrayList<>();
                    for(SimplePlan s : simples){
                        StudyPlan p = new StudyPlan(s.title, "智能计划", s.description, "", s.durationMinutes + " 分钟", "中");
                        p.setActiveToday(true);
                        plans.add(p);
                    }
                    mainHandler.post(() -> cb.onSuccess(plans));
                }catch (Exception ex){
                    mainHandler.post(() -> cb.onError(ex));
                }
            }
        });
    }

    // 简单请求体结构
    static class RequestPayload {
        List<String> areas;
        int dailyMinutes;
        int daysPerWeek;

        RequestPayload(List<String> areas, int dailyMinutes, int daysPerWeek){
            this.areas = areas;
            this.dailyMinutes = dailyMinutes;
            this.daysPerWeek = daysPerWeek;
        }
    }

    // 简单响应映射
    static class SimplePlan { 
        String title;
        String description;
        int durationMinutes;
    }
}
