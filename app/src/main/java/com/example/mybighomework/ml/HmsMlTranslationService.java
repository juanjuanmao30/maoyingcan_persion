package com.example.mybighomework.ml;

import android.content.Context;
import android.util.Log;

/**
 * HMS implementation placeholder.
 * Currently acts as a safe stub: if HMS ML SDK is present this class can be enhanced to use it.
 * For now it returns failure callbacks indicating HMS translation is not configured.
 */
public class HmsMlTranslationService implements MlTranslationService {

    private static final String TAG = "HmsMlTranslationSvc";

    private final String source;
    private final String target;

    public HmsMlTranslationService(String source, String target) {
        this.source = source;
        this.target = target;
    }

    @Override
    public void init(Context context) {
        Log.d(TAG, "init called");
        // TODO: implement real HMS ML Kit logic (requires adding HMS SDK to Gradle)
    }

    @Override
    public void downloadModelIfNeeded(VoidCallback callback) {
        if (callback != null) {
            callback.onFailure(new UnsupportedOperationException("HMS translation is not implemented in this build. Please add HMS SDK or use GMS flavor."));
        }
    }

    @Override
    public void translate(String text, TranslationCallback callback) {
        if (callback != null) {
            callback.onFailure(new UnsupportedOperationException("HMS translation is not implemented in this build."));
        }
    }

    @Override
    public void close() {
        // no-op
    }
}
