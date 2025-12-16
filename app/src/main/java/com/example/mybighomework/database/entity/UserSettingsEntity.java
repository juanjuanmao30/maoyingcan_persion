package com.example.mybighomework.database.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "user_settings")
public class UserSettingsEntity {
    @PrimaryKey
    private int id = 1; // 单例设置，只有一条记录
    
    private String userName;
    private String userAvatar; // 头像路径
    private int dailyStudyGoal; // 每日学习目标（分钟）
    private boolean notificationEnabled; // 是否开启通知
    private String notificationTime; // 通知时间
    private String preferredExamType; // 偏好的考试类型
    private String themeMode; // 主题模式：light, dark, auto
    private boolean soundEnabled; // 是否开启音效
    private int studyStreak; // 连续学习天数
    private long lastStudyDate; // 最后学习日期
    private long registrationDate; // 注册日期

    // 构造函数
    public UserSettingsEntity() {
        this.registrationDate = System.currentTimeMillis();
        this.lastStudyDate = System.currentTimeMillis();
        this.dailyStudyGoal = 30; // 默认30分钟
        this.notificationEnabled = true;
        this.notificationTime = "20:00";
        this.preferredExamType = "四级";
        this.themeMode = "auto";
        this.soundEnabled = true;
        this.studyStreak = 0;
        this.userName = "学习者";
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserAvatar() { return userAvatar; }
    public void setUserAvatar(String userAvatar) { this.userAvatar = userAvatar; }

    public int getDailyStudyGoal() { return dailyStudyGoal; }
    public void setDailyStudyGoal(int dailyStudyGoal) { this.dailyStudyGoal = dailyStudyGoal; }

    public boolean isNotificationEnabled() { return notificationEnabled; }
    public void setNotificationEnabled(boolean notificationEnabled) { this.notificationEnabled = notificationEnabled; }

    public String getNotificationTime() { return notificationTime; }
    public void setNotificationTime(String notificationTime) { this.notificationTime = notificationTime; }

    public String getPreferredExamType() { return preferredExamType; }
    public void setPreferredExamType(String preferredExamType) { this.preferredExamType = preferredExamType; }

    public String getThemeMode() { return themeMode; }
    public void setThemeMode(String themeMode) { this.themeMode = themeMode; }

    public boolean isSoundEnabled() { return soundEnabled; }
    public void setSoundEnabled(boolean soundEnabled) { this.soundEnabled = soundEnabled; }

    public int getStudyStreak() { return studyStreak; }
    public void setStudyStreak(int studyStreak) { this.studyStreak = studyStreak; }

    public long getLastStudyDate() { return lastStudyDate; }
    public void setLastStudyDate(long lastStudyDate) { this.lastStudyDate = lastStudyDate; }

    public long getRegistrationDate() { return registrationDate; }
    public void setRegistrationDate(long registrationDate) { this.registrationDate = registrationDate; }

    // 更新学习连续天数
    public void updateStudyStreak() {
        long today = System.currentTimeMillis();
        long oneDayInMillis = 24 * 60 * 60 * 1000;
        
        // 检查是否是连续的一天
        if (today - lastStudyDate <= oneDayInMillis) {
            studyStreak++;
        } else {
            studyStreak = 1; // 重新开始计算
        }
        
        lastStudyDate = today;
    }
}