package com.example.mybighomework;

import android.app.Application;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;


public class MyApplication extends Application {
    
    @Override
    public void onCreate() {
        super.onCreate();
        // Application initialization

        // 全局未捕获异常处理器：记录到文件，便于在模拟器/真机上定位崩溃原因
        final Thread.UncaughtExceptionHandler defaultHandler = Thread.getDefaultUncaughtExceptionHandler();
        final Context ctx = this;
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                File crashFile = new File(ctx.getFilesDir(), "last_crash.log");
                try (FileWriter fw = new FileWriter(crashFile, false);
                     PrintWriter pw = new PrintWriter(fw)) {
                    pw.println("Thread: " + thread.getName());
                    throwable.printStackTrace(pw);
                    pw.flush();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            // 在主线程短暂提示用户（尽量不要阻塞崩溃流程）
            try {
                new Handler(Looper.getMainLooper()).post(() -> {
                    Toast.makeText(ctx, "应用发生未处理的异常：已记录到 last_crash.log", Toast.LENGTH_LONG).show();
                });
            } catch (Exception ignored) {}

            // 将异常传递给系统默认处理器（让系统生成崩溃对话 / 退出）
            if (defaultHandler != null) defaultHandler.uncaughtException(thread, throwable);
        });
    }
}
