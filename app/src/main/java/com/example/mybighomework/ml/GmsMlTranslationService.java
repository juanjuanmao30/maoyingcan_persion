package com.example.mybighomework.ml;

import android.content.Context;
import android.util.Log;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.nl.translate.Translation;

public class GmsMlTranslationService implements MlTranslationService {

    private static final String TAG = "GmsMlTranslationService";

    private final String sourceLang;
    private final String targetLang;
    private Translator translator;

    public GmsMlTranslationService(String sourceLang, String targetLang) {
        this.sourceLang = sourceLang;
        this.targetLang = targetLang;
    }

    @Override
    public void init(Context context) {
        // no-op for now; translator will be created when downloading
    }

    @Override
    public void downloadModelIfNeeded(final VoidCallback callback) {
        try {
            TranslatorOptions options = new TranslatorOptions.Builder()
                    .setSourceLanguage(sourceLang)
                    .setTargetLanguage(targetLang)
                    .build();

            if (translator != null) {
                translator.close();
            }

            translator = Translation.getClient(options);

            DownloadConditions conditions = new DownloadConditions.Builder()
                    .requireWifi()
                    .build();

            translator.downloadModelIfNeeded(conditions)
                    .addOnSuccessListener(new OnSuccessListener<Void>() {
                        @Override
                        public void onSuccess(Void unused) {
                            if (callback != null) callback.onSuccess();
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(Exception e) {
                            Log.e(TAG, "downloadModelIfNeeded failed", e);
                            if (callback != null) callback.onFailure(e);
                        }
                    });
        } catch (Exception e) {
            Log.e(TAG, "exception in downloadModelIfNeeded", e);
            if (callback != null) callback.onFailure(e);
        }
    }

    @Override
    public void translate(String text, final TranslationCallback callback) {
        if (translator == null) {
            if (callback != null) callback.onFailure(new IllegalStateException("Translator not initialized"));
            return;
        }

        translator.translate(text)
                .addOnSuccessListener(new OnSuccessListener<String>() {
                    @Override
                    public void onSuccess(String s) {
                        if (callback != null) callback.onSuccess(s);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(Exception e) {
                        if (callback != null) callback.onFailure(e);
                    }
                });
    }

    @Override
    public void close() {
        try {
            if (translator != null) {
                translator.close();
                translator = null;
            }
        } catch (Exception e) {
            Log.w(TAG, "close failed", e);
        }
    }
}
