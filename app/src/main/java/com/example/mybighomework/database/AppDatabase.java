package com.example.mybighomework.database;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import com.example.mybighomework.database.converter.DateConverter;
import com.example.mybighomework.database.converter.StringArrayConverter;
import com.example.mybighomework.database.dao.DailySentenceDao;
import com.example.mybighomework.database.dao.ExamDao;
import com.example.mybighomework.database.dao.QuestionDao;
import com.example.mybighomework.database.dao.StudyPlanDao;
import com.example.mybighomework.database.dao.StudyRecordDao;
import com.example.mybighomework.database.dao.TranslationHistoryDao;
import com.example.mybighomework.database.dao.UserDao;
import com.example.mybighomework.database.dao.UserSettingsDao;
import com.example.mybighomework.database.dao.VocabularyDao;
import com.example.mybighomework.database.dao.WrongQuestionDao;
import com.example.mybighomework.database.entity.DailySentenceEntity;
import com.example.mybighomework.database.entity.ExamRecordEntity;
import com.example.mybighomework.database.entity.QuestionEntity;
import com.example.mybighomework.database.entity.StudyPlanEntity;
import com.example.mybighomework.database.entity.StudyRecordEntity;
import com.example.mybighomework.database.entity.TranslationHistoryEntity;
import com.example.mybighomework.database.entity.UserEntity;
import com.example.mybighomework.database.entity.UserSettingsEntity;
import com.example.mybighomework.database.entity.VocabularyRecordEntity;
import com.example.mybighomework.database.entity.WrongQuestionEntity;

@Database(
    entities = {
        StudyPlanEntity.class,
        VocabularyRecordEntity.class,
        ExamRecordEntity.class,
        UserSettingsEntity.class,
        QuestionEntity.class,
        StudyRecordEntity.class,
        UserEntity.class,
        WrongQuestionEntity.class,
        DailySentenceEntity.class,
        TranslationHistoryEntity.class
    },
    version = 7,  // 更新版本号（添加翻译历史记录表）
    exportSchema = false
)
@TypeConverters({DateConverter.class, StringArrayConverter.class})
public abstract class AppDatabase extends RoomDatabase {
    
    private static volatile AppDatabase INSTANCE;
    private static final String DATABASE_NAME = "english_learning_db";
    
    public abstract StudyPlanDao studyPlanDao();
    public abstract VocabularyDao vocabularyDao();
    public abstract ExamDao examDao();
    public abstract UserSettingsDao userSettingsDao();
    public abstract QuestionDao questionDao();
    public abstract StudyRecordDao studyRecordDao();
    public abstract UserDao userDao();
    public abstract WrongQuestionDao wrongQuestionDao();
    public abstract DailySentenceDao dailySentenceDao();
    public abstract TranslationHistoryDao translationHistoryDao();
    
    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        AppDatabase.class,
                        DATABASE_NAME
                    )
                    // 已移除 allowMainThreadQueries()，所有数据库操作必须在后台线程
                    .fallbackToDestructiveMigration()
                    .build();
                    
                    // 在后台线程初始化默认用户设置
                    initializeDefaultSettingsAsync(INSTANCE);
                }
            }
        }
        return INSTANCE;
    }
    
    private static void initializeDefaultSettingsAsync(AppDatabase database) {
        new Thread(() -> {
            try {
                UserSettingsEntity settings = database.userSettingsDao().getUserSettings();
                if (settings == null) {
                    settings = new UserSettingsEntity();
                    database.userSettingsDao().insert(settings);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
    
    public static void destroyInstance() {
        INSTANCE = null;
    }
}