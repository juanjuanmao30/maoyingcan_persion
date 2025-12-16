package com.example.mybighomework.ml;

import android.content.Context;
import android.util.Log;

public class MlServiceFactory {

    private static final String TAG = "MlServiceFactory";

    public static MlTranslationService create(Context context, String sourceLanguage, String targetLanguage) {
        // Prefer HMS on devices with HMS SDK available
        try {
            Class.forName("com.huawei.hms.api.HuaweiApiAvailability");
            Log.d(TAG, "HMS SDK detected, using HmsMlTranslationService");
            MlTranslationService svc = new HmsMlTranslationService(sourceLanguage, targetLanguage);
            svc.init(context);
            return svc;
        } catch (ClassNotFoundException ignored) {
            // HMS not available
        } catch (Throwable t) {
            Log.w(TAG, "Error checking HMS availability", t);
        }

        // Fallback to Google ML Kit if available
        try {
            Class.forName("com.google.mlkit.nl.translate.Translation");
            Log.d(TAG, "Google ML Kit detected, using GmsMlTranslationService");
            MlTranslationService svc = new GmsMlTranslationService(sourceLanguage, targetLanguage);
            svc.init(context);
            return svc;
        } catch (ClassNotFoundException ignored) {
            // Google ML Kit not available
        } catch (Throwable t) {
            Log.w(TAG, "Error checking Google ML Kit availability", t);
        }

        // As a last resort use No-op implementation to avoid crashes
        Log.w(TAG, "No ML translation implementation available, using NoOpMlTranslationService");
        MlTranslationService svc = new NoOpMlTranslationService(sourceLanguage, targetLanguage);
        svc.init(context);
        return svc;
    }
}
