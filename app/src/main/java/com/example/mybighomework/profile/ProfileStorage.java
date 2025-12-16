package com.example.mybighomework.profile;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.mybighomework.UserProfile;
import com.google.gson.Gson;

/**
 * 画像存储：使用 SharedPreferences + Gson 序列化。
 */
public class ProfileStorage {
    private static final String PREFS = "conversation_profile";
    private static final String KEY_PROFILE = "profile_json";
    private static final String KEY_UPDATED = "last_updated";

    private final SharedPreferences sp;
    private final Gson gson = new Gson();

    public ProfileStorage(Context ctx) {
        this.sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void save(UserProfile profile, String updated) {
        sp.edit()
                .putString(KEY_PROFILE, gson.toJson(profile))
                .putString(KEY_UPDATED, updated)
                .apply();
    }

    public UserProfile load() {
        String json = sp.getString(KEY_PROFILE, null);
        if (json == null || json.isEmpty()) return null;
        try {
            return gson.fromJson(json, UserProfile.class);
        } catch (Exception e) {
            return null;
        }
    }

    public String lastUpdated() {
        return sp.getString(KEY_UPDATED, "");
    }
}
