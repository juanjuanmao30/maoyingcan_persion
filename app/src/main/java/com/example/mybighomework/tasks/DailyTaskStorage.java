package com.example.mybighomework.tasks;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.mybighomework.DailyTask;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * 持久化每日任务（含完成状态）。
 */
public class DailyTaskStorage {
    private static final String PREFS = "daily_tasks";
    private static final String KEY_PREFIX = "tasks_"; // tasks_yyyy-MM-dd

    private final SharedPreferences sp;
    private final Gson gson = new Gson();
    private final Type listType = new TypeToken<List<DailyTask>>(){}.getType();

    public DailyTaskStorage(Context ctx) {
        sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void save(String dateKey, List<DailyTask> tasks) {
        sp.edit().putString(KEY_PREFIX + dateKey, gson.toJson(tasks)).apply();
    }

    public List<DailyTask> load(String dateKey) {
        String json = sp.getString(KEY_PREFIX + dateKey, null);
        if (json == null) return new ArrayList<>();
        try {
            List<DailyTask> list = gson.fromJson(json, listType);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
