package com.example.mybighomework.ml;

import android.content.Context;

public interface MlTranslationService {

    void init(Context context);

    void downloadModelIfNeeded(VoidCallback callback);

    void translate(String text, TranslationCallback callback);

    void close();

    interface VoidCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    interface TranslationCallback {
        void onSuccess(String translatedText);
        void onFailure(Exception e);
    }
}
