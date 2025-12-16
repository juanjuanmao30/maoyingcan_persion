package com.example.mybighomework.plan;

import com.example.mybighomework.DailyTask;
import com.example.mybighomework.StudyPlan;
import com.example.mybighomework.UserProfile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 根据用户画像生成学习计划和今日任务的简易规则引擎（无 LLM）。
 */
public class ConversationPlanGenerator {

    public static class Result {
        public final List<StudyPlan> plans;
        public final List<DailyTask> todayTasks;
        public final int dailyTargetMinutes;
        public Result(List<StudyPlan> plans, List<DailyTask> todayTasks, int dailyTargetMinutes) {
            this.plans = plans;
            this.todayTasks = todayTasks;
            this.dailyTargetMinutes = dailyTargetMinutes;
        }
    }

    public Result generate(UserProfile profile) {
        int dailyMinutes = Math.max(30, profile.getDailyMinutes());
        int daysPerWeek = profile.getDaysPerWeek() > 0 ? profile.getDaysPerWeek() : 5;

        double curveFactor = computeCurveFactor(profile.getExamDate());
        dailyMinutes = (int) Math.min(180, Math.round(dailyMinutes * curveFactor));

        Map<String, Integer> weights = new LinkedHashMap<>();
        // 弱项优先
        for (String w : profile.getWeakSkills()) {
            weights.put(w, weights.getOrDefault(w, 0) + 2);
        }
        // 默认模块
        ensure(weights, "听力");
        ensure(weights, "阅读");
        ensure(weights, "写作");
        ensure(weights, "翻译");
        ensure(weights, "词汇");
        // 口语偏好
        if (contains(profile.getPreference(), "口语")) {
            ensure(weights, "口语");
        }
        // 模拟/真题偏好
        if (contains(profile.getPreference(), "模拟") || contains(profile.getPreference(), "真题")) {
            ensure(weights, "模拟考试");
        }
        // 错题复盘
        if (contains(profile.getPreference(), "错题")) {
            ensure(weights, "错题复盘");
        }

        int totalWeight = weights.values().stream().mapToInt(i -> i).sum();
        if (totalWeight <= 0) totalWeight = weights.size();

        List<StudyPlan> plans = new ArrayList<>();
        List<DailyTask> todayTasks = new ArrayList<>();

        for (Map.Entry<String, Integer> e : weights.entrySet()) {
            String category = e.getKey();
            int minutes = Math.max(10, dailyMinutes * e.getValue() / totalWeight);
            StudyPlan p = new StudyPlan(category + " 强化", category, "按思维曲线分配 " + minutes + " 分钟", "", minutes + " 分钟", 0, "中", "未开始", true);
            p.setPlannedMinutesPerSession(minutes);
            p.setDaysPerWeek(daysPerWeek);
            plans.add(p);

            // 今日任务
            String type = mapCategoryToTaskType(category);
            todayTasks.add(new DailyTask(category + " 练习", "完成 " + minutes + " 分钟", type, false));
        }

        return new Result(plans, todayTasks, dailyMinutes);
    }

    private double computeCurveFactor(String examDate) {
        if (examDate == null || examDate.isEmpty()) return 1.0;
        try {
            java.time.LocalDate exam = java.time.LocalDate.parse(examDate);
            java.time.LocalDate today = java.time.LocalDate.now();
            long days = java.time.temporal.ChronoUnit.DAYS.between(today, exam);
            if (days <= 0) return 1.0;
            if (days <= 30) return 1.25;
            if (days <= 60) return 1.15;
            if (days <= 90) return 1.08;
            return 1.0;
        } catch (Exception e) {
            return 1.0;
        }
    }

    private void ensure(Map<String, Integer> map, String key) {
        map.putIfAbsent(key, 1);
    }

    private boolean contains(String text, String keyword) {
        if (text == null) return false;
        return text.contains(keyword);
    }

    private String mapCategoryToTaskType(String category) {
        switch (category) {
            case "词汇": return "vocabulary";
            case "听力": return "listening";
            case "阅读": return "exam_practice";
            case "写作": return "writing";
            case "翻译": return "translation";
            case "口语": return "oral";
            case "模拟考试": return "mock_exam";
            case "错题复盘": return "wrongbook";
            default: return "exam_practice";
        }
    }
}
