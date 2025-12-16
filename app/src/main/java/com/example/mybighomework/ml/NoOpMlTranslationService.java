package com.example.mybighomework.ml;

import android.content.Context;
import android.util.Log;

public class NoOpMlTranslationService implements MlTranslationService {

    private static final String TAG = "NoOpMlTranslation";

    private final String source;
    private final String target;

    public NoOpMlTranslationService(String source, String target) {
        this.source = source;
        this.target = target;
    }

    @Override
    public void init(Context context) {
        Log.w(TAG, "NoOpMlTranslationService initialized for " + source + "->" + target);
    }

    @Override
    public void downloadModelIfNeeded(VoidCallback callback) {
        if (callback != null) {
            callback.onFailure(new UnsupportedOperationException("Translation service not available on this device"));
        }
    }

    @Override
    public void translate(String text, TranslationCallback callback) {
        if (callback != null) {
            callback.onFailure(new UnsupportedOperationException("Translation service not available on this device"));
        }
    }

    @Override
    public void close() {
        // no-op
    }
}
