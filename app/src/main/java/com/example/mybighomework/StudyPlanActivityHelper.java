package com.example.mybighomework;

import android.content.Context;

import com.example.mybighomework.plan.ConversationPlanGenerator;
import com.example.mybighomework.profile.ProfileStorage;
import com.example.mybighomework.repository.StudyPlanRepository;
import com.example.mybighomework.tasks.DailyTaskStorage;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 复用对话生成计划的落地逻辑，供 Activity/Fragment 调用。
 */
public class StudyPlanActivityHelper {
    private final Context context;

    public StudyPlanActivityHelper(Context context) {
        this.context = context.getApplicationContext();
    }

    public void applyGeneratedPlan(UserProfile profile) {
        ConversationPlanGenerator.Result result = new ConversationPlanGenerator().generate(profile);

        // 保存画像更新时间
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        new ProfileStorage(context).save(profile, now);

        // 保存学习计划（异步）
        StudyPlanRepository repo = new StudyPlanRepository(context);
        for (StudyPlan p : result.plans) {
            repo.addStudyPlanAsync(p, null);
        }

        // 写入今日任务与总目标
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        new DailyTaskStorage(context).save(today, result.todayTasks);
        android.content.SharedPreferences sp = context.getSharedPreferences("daily_study", Context.MODE_PRIVATE);
        sp.edit().putLong("daily_target_" + today, result.dailyTargetMinutes).apply();
    }
}
