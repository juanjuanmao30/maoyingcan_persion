package com.example.mybighomework;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.content.SharedPreferences;

import com.example.mybighomework.tasks.DailyTaskStorage;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 学习会话：简单的计时界面，返回已学习的毫秒数
 */
public class StudySessionActivity extends AppCompatActivity {

    public static final String EXTRA_PLAN_ID = "plan_id";
    public static final String EXTRA_PLANNED_MINUTES = "planned_minutes";
    public static final String EXTRA_ELAPSED_MILLIS = "elapsed_millis";

    private TextView tvTimer;
    private Button btnStartStop;
    private Button btnFinish;
    private ProgressBar progressStudy;
    private TextView tvProgressText;

    private boolean running = false;
    private long elapsed = 0L; // ms
    private long startTime = 0L;
    private int plannedMinutes = 0;

    private CountDownTimer countDownTimer = null;
    private long dailyTargetMinutes = 0L; // 分钟
    private long dailyElapsedMillis = 0L;
    private String todayKeySuffix;
    private int planId = -1;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_study_session);

        tvTimer = findViewById(R.id.tv_timer);
        btnStartStop = findViewById(R.id.btn_start_stop);
        btnFinish = findViewById(R.id.btn_finish);
        progressStudy = findViewById(R.id.progress_study);
        tvProgressText = findViewById(R.id.tv_progress_text);

        plannedMinutes = getIntent().getIntExtra(EXTRA_PLANNED_MINUTES, 0);
        boolean autoLaunch = getIntent().getBooleanExtra("auto_launch_module", false);
        planId = getIntent().getIntExtra(EXTRA_PLAN_ID, -1);

        if (plannedMinutes > 0) {
            tvTimer.setText(formatTime(elapsed) + " / " + plannedMinutes + " 分钟");
        } else {
            tvTimer.setText(formatTime(elapsed));
        }

        // 初始化今日键与累计数值
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
        String today = sdf.format(new java.util.Date());
        todayKeySuffix = today;
        SharedPreferences sp = getSharedPreferences("daily_study", MODE_PRIVATE);
        dailyTargetMinutes = sp.getLong("daily_target_" + todayKeySuffix, 0L);
        dailyElapsedMillis = sp.getLong("daily_elapsed_" + todayKeySuffix, 0L);
        updateProgressUI();

        btnStartStop.setOnClickListener(v -> {
            if (!running) startTimer(); else stopTimer();
        });

        btnFinish.setOnClickListener(v -> finishSession());

        // 自动跳转到对应模块（如配置）
        if (autoLaunch && planId > 0) {
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Intent moduleIntent = getModuleIntentForPlan(planId);
                if (moduleIntent != null) startActivity(moduleIntent);
            }, 200);
        }
    }

    private Intent getModuleIntentForPlan(int planId) {
        String cat = findPlanCategory(planId);
        if ("词汇".equals(cat)) return new Intent(StudySessionActivity.this, VocabularyActivity.class);
        if ("听力".equals(cat) || "阅读".equals(cat) || "写作".equals(cat)) return new Intent(StudySessionActivity.this, ExamPracticeActivity.class);
        if ("翻译".equals(cat)) return new Intent(StudySessionActivity.this, TextTranslationActivity.class);
        if ("模拟考试".equals(cat) || "考试".equals(cat)) return new Intent(StudySessionActivity.this, MockExamActivity.class);
        if ("错题复盘".equals(cat)) return new Intent(StudySessionActivity.this, WrongQuestionActivity.class);
        // 口语或未知，先回到每日任务页
        return new Intent(StudySessionActivity.this, DailyTaskActivity.class);
    }

    private void startTimer() {
        running = true;
        startTime = System.currentTimeMillis();
        btnStartStop.setText("暂停");

        // 一个简单的每秒更新计时器
        countDownTimer = new CountDownTimer(Long.MAX_VALUE, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                elapsed += System.currentTimeMillis() - startTime;
                startTime = System.currentTimeMillis();
                tvTimer.setText(formatTime(elapsed));
            }

            @Override
            public void onFinish() {}
        };
        countDownTimer.start();
    }

    private void stopTimer() {
        running = false;
        if (countDownTimer != null) countDownTimer.cancel();
        // 更新 elapsed
        long now = System.currentTimeMillis();
        elapsed += now - startTime;
        btnStartStop.setText("开始");
        tvTimer.setText(formatTime(elapsed));
    }

    private void finishSession() {
        if (running) stopTimer();
        Intent result = new Intent();
        result.putExtra(EXTRA_ELAPSED_MILLIS, elapsed);
        int planId = getIntent().getIntExtra(EXTRA_PLAN_ID, -1);
        result.putExtra(EXTRA_PLAN_ID, planId);
        setResult(RESULT_OK, result);
        // 把 elapsed 增加到当日累计
        addElapsedToDaily(elapsed);

        // 如果本次时长达到计划阈值，自动勾选对应的 daily task
        autoCompleteDailyTask(planId, elapsed);

        // 如果达到当日目标，则标记今日所有 activeToday 的计划为已完成
        if (dailyTargetMinutes > 0 && (dailyElapsedMillis >= dailyTargetMinutes * 60_000L)) {
            com.example.mybighomework.repository.StudyPlanRepository repo = new com.example.mybighomework.repository.StudyPlanRepository(getApplication());
            repo.markTodayPlansCompletedAsync(new com.example.mybighomework.repository.StudyPlanRepository.OnPlanUpdatedListener() {
                @Override
                public void onPlanUpdated() {
                    // no-op
                }

                @Override
                public void onError(Exception e) {
                    e.printStackTrace();
                }
            });
        }

        finish();
    }

    private void addElapsedToDaily(long elapsedMillis) {
        SharedPreferences sp = getSharedPreferences("daily_study", MODE_PRIVATE);
        long prev = sp.getLong("daily_elapsed_" + todayKeySuffix, 0L);
        long now = prev + elapsedMillis;
        sp.edit().putLong("daily_elapsed_" + todayKeySuffix, now).apply();
        dailyElapsedMillis = now;
        updateProgressUI();
        maybeMarkReportReady();
    }

    private void maybeMarkReportReady() {
        long targetMillis = dailyTargetMinutes > 0 ? dailyTargetMinutes * 60_000L : plannedMinutes * 60_000L;
        if (targetMillis <= 0) return;
        if (dailyElapsedMillis >= targetMillis) {
            SharedPreferences spTasks = getSharedPreferences("daily_tasks", MODE_PRIVATE);
            spTasks.edit().putBoolean(todayKeySuffix + "_report_ready", true).apply();
        }
    }

    private void autoCompleteDailyTask(int planId, long elapsedMillis) {
        String category = findPlanCategory(planId);
        String taskType = mapCategoryToTaskType(category);

        long threshold = Math.max(1, plannedMinutes) * 60_000L;
        if (plannedMinutes <= 0 || elapsedMillis >= threshold) {
            // 标记 SharedPreferences 状态
            String today = todayKeySuffix;
            SharedPreferences sp = getSharedPreferences("daily_tasks", MODE_PRIVATE);
            sp.edit().putBoolean(today + "_" + taskType, true).apply();

            // 更新持久化任务列表
            DailyTaskStorage storage = new DailyTaskStorage(this);
            java.util.List<com.example.mybighomework.DailyTask> tasks = storage.load(today);
            boolean updated = false;
            for (com.example.mybighomework.DailyTask t : tasks) {
                if (taskType.equals(t.getType())) {
                    t.setCompleted(true);
                    updated = true;
                    break;
                }
            }
            if (updated) {
                storage.save(today, tasks);
            }
        }
    }

    private String findPlanCategory(int planId) {
        if (planId <= 0) return "";
        com.example.mybighomework.repository.StudyPlanRepository repo = new com.example.mybighomework.repository.StudyPlanRepository(getApplication());
        try {
            java.util.List<com.example.mybighomework.StudyPlan> plans = repo.getAllStudyPlans();
            for (com.example.mybighomework.StudyPlan p : plans) {
                if (p.getId() == planId) return p.getCategory();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "";
    }

    private String mapCategoryToTaskType(String category) {
        if ("词汇".equals(category)) return "vocabulary";
        if ("听力".equals(category)) return "listening";
        if ("阅读".equals(category)) return "exam_practice";
        if ("写作".equals(category)) return "writing";
        if ("翻译".equals(category)) return "translation";
        if ("口语".equals(category)) return "oral";
        if ("模拟考试".equals(category) || "考试".equals(category)) return "mock_exam";
        if ("错题复盘".equals(category)) return "wrongbook";
        return "exam_practice";
    }

    private void updateProgressUI() {
        long targetMillis = dailyTargetMinutes * 60_000L;
        if (targetMillis <= 0) {
            int plannedMinutes = getIntent().getIntExtra(EXTRA_PLANNED_MINUTES, 0);
            targetMillis = plannedMinutes * 60_000L;
        }
        long elapsedMinutes = dailyElapsedMillis / 60_000L;
        String text = "已学习 " + elapsedMinutes + " / " + (targetMillis / 60_000L) + " 分钟";
        tvProgressText.setText(text);
        int percent = 0;
        if (targetMillis > 0) percent = (int) Math.min(100, (dailyElapsedMillis * 100) / targetMillis);
        progressStudy.setProgress(percent);
    }

    private String formatTime(long ms) {
        long seconds = ms / 1000;
        long m = seconds / 60;
        long s = seconds % 60;
        return String.format("%02d:%02d", m, s);
    }

    @Override
    protected void onDestroy() {
        if (countDownTimer != null) countDownTimer.cancel();
        super.onDestroy();
    }
}
