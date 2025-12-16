package com.example.mybighomework.ai;

import com.example.mybighomework.StudyPlan;

import java.util.List;

/**
 * 生成学习计划的抽象接口
 */
public interface AiPlanner {

    interface Callback {
        void onSuccess(List<StudyPlan> plans);
        void onError(Exception e);
    }

    /**
     * 异步生成学习计划
     * @param areas 薄弱项，例如 ["听力", "阅读"]
     * @param dailyMinutes 每天学习分钟数
     * @param daysPerWeek 每周学习天数
     * @param callback 回调
     */
    void generatePlan(List<String> areas, int dailyMinutes, int daysPerWeek, Callback callback);
}
