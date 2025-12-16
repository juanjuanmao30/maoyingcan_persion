package com.example.mybighomework.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 管理当前选中的考试类型（四六级 vs 考研英语）
 * 使用 SharedPreferences 持久化存储用户选择
 */
public class ExamTypeManager {

    private static final String PREFS_NAME = "ExamTypePrefs";
    private static final String KEY_EXAM_TYPE = "current_exam_type";
    
    public static final String EXAM_TYPE_CET4 = "四级";      // CET-4
    public static final String EXAM_TYPE_CET6 = "六级";      // CET-6
    public static final String EXAM_TYPE_POSTGRADUATE = "考研英语";  // 考研英语 (Postgraduate English)

    private static ExamTypeManager instance;
    private final SharedPreferences prefs;
    private String currentExamType;

    private ExamTypeManager(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        // 默认为四级
        this.currentExamType = prefs.getString(KEY_EXAM_TYPE, EXAM_TYPE_CET4);
    }

    /**
     * 获取 ExamTypeManager 单例
     */
    public static ExamTypeManager getInstance(Context context) {
        if (instance == null) {
            instance = new ExamTypeManager(context);
        }
        return instance;
    }

    /**
     * 获取当前选中的考试类型
     */
    public String getCurrentExamType() {
        return currentExamType;
    }

    /**
     * 设置考试类型
     */
    public void setExamType(String examType) {
        if (examType.equals(EXAM_TYPE_CET4) || examType.equals(EXAM_TYPE_CET6) || examType.equals(EXAM_TYPE_POSTGRADUATE)) {
            this.currentExamType = examType;
            prefs.edit().putString(KEY_EXAM_TYPE, examType).apply();
        }
    }

    /**
     * 切换考试类型
     */
    public void toggleExamType() {
        // 简单切换：四级 -> 六级 -> 考研英语 -> 四级
        String newType;
        if (EXAM_TYPE_CET4.equals(currentExamType)) {
            newType = EXAM_TYPE_CET6;
        } else if (EXAM_TYPE_CET6.equals(currentExamType)) {
            newType = EXAM_TYPE_POSTGRADUATE;
        } else {
            newType = EXAM_TYPE_CET4;
        }
        setExamType(newType);
    }

    /**
     * 判断是否为四六级
     */
    public boolean isCET4() {
        return EXAM_TYPE_CET4.equals(currentExamType);
    }

    public boolean isCET6() {
        return EXAM_TYPE_CET6.equals(currentExamType);
    }

    /**
     * 判断是否为考研英语
     */
    public boolean isPostgraduate() {
        return EXAM_TYPE_POSTGRADUATE.equals(currentExamType);
    }

    /**
     * 重置为默认类型
     */
    public void resetToDefault() {
        setExamType(EXAM_TYPE_CET4);
    }
}
