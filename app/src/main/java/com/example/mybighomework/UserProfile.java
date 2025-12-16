package com.example.mybighomework;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户学习画像（轻量版），用于对话式规划的输入。
 */
public class UserProfile {
    private String goalExam;
    private String goalScore;
    private String examDate;
    private List<String> weakSkills;
    private List<String> strongSkills;
    private int dailyMinutes;
    private int daysPerWeek;
    private String preference;
    private String writingSample;

    public UserProfile() {
        weakSkills = new ArrayList<>();
        strongSkills = new ArrayList<>();
        dailyMinutes = 60;
        daysPerWeek = 5;
    }

    public String getGoalExam() { return goalExam; }
    public void setGoalExam(String goalExam) { this.goalExam = goalExam; }

    public String getGoalScore() { return goalScore; }
    public void setGoalScore(String goalScore) { this.goalScore = goalScore; }

    public String getExamDate() { return examDate; }
    public void setExamDate(String examDate) { this.examDate = examDate; }

    public List<String> getWeakSkills() { return weakSkills; }
    public void setWeakSkills(List<String> weakSkills) { this.weakSkills = weakSkills; }

    public List<String> getStrongSkills() { return strongSkills; }
    public void setStrongSkills(List<String> strongSkills) { this.strongSkills = strongSkills; }

    public int getDailyMinutes() { return dailyMinutes; }
    public void setDailyMinutes(int dailyMinutes) { this.dailyMinutes = dailyMinutes; }

    public int getDaysPerWeek() { return daysPerWeek; }
    public void setDaysPerWeek(int daysPerWeek) { this.daysPerWeek = daysPerWeek; }

    public String getPreference() { return preference; }
    public void setPreference(String preference) { this.preference = preference; }

    public String getWritingSample() { return writingSample; }
    public void setWritingSample(String writingSample) { this.writingSample = writingSample; }
}
