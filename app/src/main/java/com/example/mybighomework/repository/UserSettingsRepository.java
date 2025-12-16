package com.example.mybighomework.repository;

import android.content.Context;

import com.example.mybighomework.database.AppDatabase;
import com.example.mybighomework.database.dao.UserSettingsDao;
import com.example.mybighomework.database.entity.UserSettingsEntity;

public class UserSettingsRepository {
    private UserSettingsDao userSettingsDao;
    
    public UserSettingsRepository(Context context) {
        AppDatabase database = AppDatabase.getInstance(context);
        userSettingsDao = database.userSettingsDao();
    }
    
    // 获取用户设置
    public UserSettingsEntity getUserSettings() {
        UserSettingsEntity settings = userSettingsDao.getUserSettings();
        if (settings == null) {
            settings = new UserSettingsEntity();
            userSettingsDao.insert(settings);
        }
        return settings;
    }
    
    // 更新用户设置
    public void updateUserSettings(UserSettingsEntity settings) {
        userSettingsDao.update(settings);
    }
    
    // 更新用户名
    public void updateUserName(String userName) {
        userSettingsDao.updateUserName(userName);
    }
    
    // 更新头像
    public void updateUserAvatar(String avatarPath) {
        userSettingsDao.updateUserAvatar(avatarPath);
    }
    
    // 更新每日学习目标
    public void updateDailyStudyGoal(int goal) {
        userSettingsDao.updateDailyStudyGoal(goal);
    }
    
    // 更新通知设置
    public void updateNotificationEnabled(boolean enabled) {
        userSettingsDao.updateNotificationEnabled(enabled);
    }
    
    public void updateNotificationTime(String time) {
        userSettingsDao.updateNotificationTime(time);
    }
    
    // 更新偏好考试类型
    public void updatePreferredExamType(String examType) {
        userSettingsDao.updatePreferredExamType(examType);
    }
    
    // 更新主题模式
    public void updateThemeMode(String theme) {
        userSettingsDao.updateThemeMode(theme);
    }
    
    // 更新音效设置
    public void updateSoundEnabled(boolean enabled) {
        userSettingsDao.updateSoundEnabled(enabled);
    }
    
    // 更新学习连续天数
    public void updateStudyStreak() {
        UserSettingsEntity settings = getUserSettings();
        settings.updateStudyStreak();
        updateUserSettings(settings);
    }
    
    // 获取特定设置值
    public int getDailyStudyGoal() {
        return userSettingsDao.getDailyStudyGoal();
    }
    
    public int getStudyStreak() {
        return userSettingsDao.getStudyStreak();
    }
    
    public boolean isNotificationEnabled() {
        return userSettingsDao.isNotificationEnabled();
    }
    
    public boolean isSoundEnabled() {
        return userSettingsDao.isSoundEnabled();
    }
    
    public String getPreferredExamType() {
        return userSettingsDao.getPreferredExamType();
    }
    
    public String getThemeMode() {
        return userSettingsDao.getThemeMode();
    }
}