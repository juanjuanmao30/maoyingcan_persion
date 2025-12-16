package com.example.mybighomework;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;


import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.mybighomework.database.AppDatabase;
import com.example.mybighomework.database.entity.UserSettingsEntity;
import com.example.mybighomework.repository.UserSettingsRepository;
import com.example.mybighomework.repository.ExamRecordRepository;
import com.example.mybighomework.repository.VocabularyRecordRepository;
import com.example.mybighomework.viewmodel.MainViewModel;
import com.example.mybighomework.utils.QuestionDataInitializer;
import com.example.mybighomework.utils.ExamTypeManager;

public class MainActivity extends AppCompatActivity {

    private LinearLayout navReport;
    private LinearLayout navProfile;
    private LinearLayout navMore;
    private LinearLayout llVocabulary;
    private LinearLayout llRealExam;
    private LinearLayout llMockExam;
    private LinearLayout llErrorBook;
    private LinearLayout llListening;
    private LinearLayout llReading;
    private LinearLayout llTranslation;
    private LinearLayout llWriting;
    private LinearLayout llSpecialFocus;
    private LinearLayout llStudyPlan;
    private LinearLayout llDailySentence;
    private LinearLayout llDailyTask;
    private LinearLayout llCameraTranslation;
    private LinearLayout llAiAssistant;
    private LinearLayout llTextTranslation;
    private TextView tvTaskProgress;

    // 学习进度相关的TextView
    private TextView tvStudyDays;
    private TextView tvVocabularyCount;
    private TextView tvExamScore;
    
    // 考试类型徽章
    private LinearLayout llExamBadge;
    private android.widget.ImageView ivExamBadgeIcon;
    private TextView tvExamBadgeText;
    private ExamTypeManager examTypeManager;
    
    // ViewModel（推荐使用）
    private MainViewModel viewModel;
    
    // Repository实例（保留用于其他功能）
    private UserSettingsRepository userSettingsRepository;
    private VocabularyRecordRepository vocabularyRecordRepository;
    private ExamRecordRepository examRecordRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 如果上次有崩溃日志，提醒用户并展示（便于诊断）
        try {
            java.io.File crashFile = new java.io.File(getFilesDir(), "last_crash.log");
            if (crashFile.exists() && crashFile.length() > 0) {
                java.util.Scanner s = new java.util.Scanner(crashFile).useDelimiter("\\A");
                final String contents = s.hasNext() ? s.next() : "";
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("检测到上次崩溃")
                        .setMessage("上次运行时发生崩溃，已记录部分堆栈信息。是否查看？")
                        .setPositiveButton("查看", (dialog, which) -> {
                            new androidx.appcompat.app.AlertDialog.Builder(MainActivity.this)
                                    .setTitle("崩溃日志 (部分)")
                                    .setMessage(contents.length() > 4000 ? contents.substring(0, 4000) + "\n... (日志太长，已截断)" : contents)
                                    .setPositiveButton("删除日志", (d2, w2) -> {
                                        crashFile.delete();
                                    })
                                    .setNegativeButton("关闭", null)
                                    .show();
                        })
                        .setNegativeButton("忽略并删除", (d, w) -> crashFile.delete())
                        .show();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        
        // 初始化 ViewModel（自动管理生命周期）
        viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        
        // 初始化 Repository（用于其他功能）
        userSettingsRepository = new UserSettingsRepository(this);
        AppDatabase database = AppDatabase.getInstance(this);
        vocabularyRecordRepository = new VocabularyRecordRepository(database.vocabularyDao());
        examRecordRepository = new ExamRecordRepository(database.examDao());
        
        // 初始化 ExamTypeManager（考试类型管理）
        examTypeManager = ExamTypeManager.getInstance(this);
        
        // 初始化题目数据（首次运行或数据更新时）
        QuestionDataInitializer.initializeIfNeeded(getApplication());
        
        initViews();
        setupClickListeners();
        observeViewModel(); // 观察 ViewModel 的数据变化
        updateTaskProgress();
        // loadStudyProgressData(); // 不再需要手动调用，LiveData 会自动更新
    }
    
    private void initViews() {
        navReport = findViewById(R.id.nav_report);
        navProfile = findViewById(R.id.nav_profile);
        navMore = findViewById(R.id.nav_more);
        llVocabulary = findViewById(R.id.ll_vocabulary);
        llRealExam = findViewById(R.id.ll_real_exam);
        llMockExam = findViewById(R.id.ll_mock_exam);
        llErrorBook = findViewById(R.id.ll_error_book);
        llListening = findViewById(R.id.ll_listening);
        llReading = findViewById(R.id.ll_reading);
        llTranslation = findViewById(R.id.ll_translation);
        llWriting = findViewById(R.id.ll_writing);
        llSpecialFocus = findViewById(R.id.ll_special_focus);
        llStudyPlan = findViewById(R.id.ll_study_plan);
        llDailySentence = findViewById(R.id.ll_daily_sentence);
        llDailyTask = findViewById(R.id.ll_daily_task);
        llCameraTranslation = findViewById(R.id.ll_camera_translation);
        llAiAssistant = findViewById(R.id.ll_ai_assistant);
        llTextTranslation = findViewById(R.id.ll_text_translation);
        tvTaskProgress = findViewById(R.id.tv_task_progress);

        
        // 学习进度相关的TextView
        tvStudyDays = findViewById(R.id.tv_study_days);
        tvVocabularyCount = findViewById(R.id.tv_vocabulary_count);
        tvExamScore = findViewById(R.id.tv_exam_score);
        
        // 考试类型徽章（从设置读取）
        llExamBadge = findViewById(R.id.ll_exam_badge);
        ivExamBadgeIcon = findViewById(R.id.iv_exam_badge_icon);
        tvExamBadgeText = findViewById(R.id.tv_exam_badge_text);
        updateExamBadge();
    }
    // 顶部考试类型切换组已移除（迁移至设置页），保留该注释以说明历史原因。

    /**
     * Called after exam type is changed by the user.
     * Update UI and refresh any data/queries that depend on the exam type.
     */
    private void onExamTypeChanged(String newType) {
        // 更新页面显示（如果有需要）
        // 1) 主页面若有显示考试类型的控件可以在这里更新（我们已移除旧的tv_exam_type）
        // 2) 触发题库刷新：如果主页包含题库列表，需要刷新查询；目前入口页面使用 ExamTypeManager 在其它 Activity 中读取当前类型。
        // 如需立即刷新主页上依赖题库的数据，请在此添加刷新逻辑。
    }
    
    private void setupClickListeners() {
        // 词汇训练点击事件
        llVocabulary.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, VocabularyActivity.class);
                startActivity(intent);
            }
        });

        // 听力专项
        llListening.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SectionPracticeListActivity.class);
            intent.putExtra(SectionPracticeListActivity.EXTRA_SECTION, "listening");
            startActivity(intent);
        });

        // 阅读专项
        llReading.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SectionPracticeListActivity.class);
            intent.putExtra(SectionPracticeListActivity.EXTRA_SECTION, "reading");
            startActivity(intent);
        });

        // 翻译专项
        llTranslation.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SectionPracticeListActivity.class);
            intent.putExtra(SectionPracticeListActivity.EXTRA_SECTION, "translation");
            startActivity(intent);
        });

        // 写作专项（进入翻译页，自动用点评模式）
        llWriting.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SectionPracticeListActivity.class);
            intent.putExtra(SectionPracticeListActivity.EXTRA_SECTION, "writing");
            startActivity(intent);
        });

        // 专项/错题本直达
        llSpecialFocus.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, WrongQuestionActivity.class);
            startActivity(intent);
        });
        
        // 真题练习点击事件
        llRealExam.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, RealExamSelectActivity.class);
                intent.putExtra(RealExamSelectActivity.EXTRA_MODE, "real");
                startActivity(intent);
            }
        });
        
        // 模拟考试点击事件
        llMockExam.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, RealExamSelectActivity.class);
                intent.putExtra(RealExamSelectActivity.EXTRA_MODE, "mock");
                startActivity(intent);
            }
        });
        
        // 学习报告导航点击事件
        navReport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, ReportActivity.class);
                startActivity(intent);
            }
        });
        
        // 个人中心导航点击事件
        navProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
                startActivity(intent);
            }
        });
        
        // 更多功能导航点击事件
        navMore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, MoreActivity.class);
                startActivity(intent);
            }
        });
        
        // 错题本点击事件
        llErrorBook.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, WrongQuestionActivity.class);
                startActivity(intent);
            }
        });
        
        // 学习计划点击事件
        llStudyPlan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, StudyPlanActivity.class);
                startActivity(intent);
            }
        });
        
        // 每日一句点击事件
        llDailySentence.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, DailySentenceActivity.class);
                startActivity(intent);
            }
        });
        
        // 今日任务点击事件
        llDailyTask.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, DailyTaskActivity.class);
                startActivity(intent);
            }
        });

        // 拍照翻译点击事件
        llCameraTranslation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, CameraTranslationActivity.class);
                startActivity(intent);
            }
        });

        // AI学习助手点击事件
        llAiAssistant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, DeepSeekChatActivity.class);
                startActivity(intent);
            }
        });

        // 输入翻译点击事件
        llTextTranslation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, TextTranslationActivity.class);
                startActivity(intent);
            }
        });
        
        // 顶部切换控件处理已在 toggle 组中设置

    }
    
    private void updateTaskProgress() {
        SharedPreferences sharedPreferences = getSharedPreferences("daily_tasks", MODE_PRIVATE);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
        String today = sdf.format(new java.util.Date());
        
        // 定义任务类型列表，与DailyTaskActivity中的保持一致
        String[] taskTypes = {"vocabulary", "exam_practice", "listening", "writing", "translation", "wrongbook", "daily_sentence", "report_ready"};
        
        int completedTasks = 0;
        for (String taskType : taskTypes) {
            if (sharedPreferences.getBoolean(today + "_" + taskType, false)) {
                completedTasks++;
            }
        }
        
        int totalTasks = taskTypes.length;
        tvTaskProgress.setText(completedTasks + "/" + totalTasks);
    }

    private void updateExamBadge() {
        if (tvExamBadgeText == null) return;
        if (examTypeManager == null) examTypeManager = ExamTypeManager.getInstance(this);
        String current = examTypeManager.getCurrentExamType();
        tvExamBadgeText.setText(current);
        // 可根据类型调整图标或颜色（目前使用同一图标）
    }
    
    private void loadStudyProgressData() {
        // 在后台线程中加载数据
        new Thread(() -> {
            try {
                // 获取用户设置数据
                UserSettingsEntity userSettings = null;
                int masteredVocabularyCount = 0;
                double averageScore = 0.0;
                
                try {
                    userSettings = userSettingsRepository.getUserSettings();
                } catch (Exception e) {
                    e.printStackTrace();
                }
                
                try {
                    masteredVocabularyCount = vocabularyRecordRepository.getMasteredVocabularyCount();
                } catch (Exception e) {
                    e.printStackTrace();
                    masteredVocabularyCount = 0;
                }
                
                try {
                    averageScore = examRecordRepository.getAverageScore();
                    // 检查是否为NaN或无穷大
                    if (Double.isNaN(averageScore) || Double.isInfinite(averageScore)) {
                        averageScore = 0.0;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    averageScore = 0.0;
                }
                
                // 在主线程中更新UI
                final UserSettingsEntity finalUserSettings = userSettings;
                final int finalMasteredCount = masteredVocabularyCount;
                final double finalAverageScore = averageScore;
                
                runOnUiThread(() -> {
                    try {
                        if (finalUserSettings != null) {
                            // 显示学习连续天数
                            tvStudyDays.setText(String.valueOf(finalUserSettings.getStudyStreak()));
                        } else {
                            tvStudyDays.setText("0");
                        }
                        
                        // 显示词汇掌握量
                        tvVocabularyCount.setText(String.valueOf(finalMasteredCount));
                        
                        // 显示平均考试成绩
                        if (finalAverageScore > 0) {
                            tvExamScore.setText(String.valueOf((int) finalAverageScore));
                        } else {
                            tvExamScore.setText("--");
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        // 如果UI更新出错，设置默认值
                        tvStudyDays.setText("0");
                        tvVocabularyCount.setText("0");
                        tvExamScore.setText("--");
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                // 如果出错，在主线程中显示默认值
                runOnUiThread(() -> {
                    try {
                        tvStudyDays.setText("0");
                        tvVocabularyCount.setText("0");
                        tvExamScore.setText("--");
                    } catch (Exception uiException) {
                        uiException.printStackTrace();
                    }
                });
            }
        }).start();
    }
    
    /**
     * 观察 ViewModel 的数据变化
     * LiveData 会自动在后台线程查询数据，在主线程更新UI
     * ✅ 推荐使用这个方法替代 loadStudyProgressData()
     */
    private void observeViewModel() {
        // 观察词汇掌握数量（LiveData 自动异步查询和更新）
        viewModel.getMasteredVocabularyCount().observe(this, count -> {
            if (count != null) {
                tvVocabularyCount.setText(String.valueOf(count));
            } else {
                tvVocabularyCount.setText("0");
            }
        });
        
        // 获取学习天数（使用异步方法）
        loadUserSettingsAsync();
        
        // 获取平均考试分数（使用异步方法）
        viewModel.getAverageExamScore(new MainViewModel.OnResultListener<Double>() {
            @Override
            public void onSuccess(Double result) {
                runOnUiThread(() -> {
                    if (result != null && result > 0) {
                        tvExamScore.setText(String.valueOf(result.intValue()));
                    } else {
                        tvExamScore.setText("--");
                    }
                });
            }
            
            @Override
            public void onError(Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> tvExamScore.setText("--"));
            }
        });
    }
    
    /**
     * 异步加载用户设置
     */
    private void loadUserSettingsAsync() {
        new Thread(() -> {
            try {
                UserSettingsEntity settings = userSettingsRepository.getUserSettings();
                runOnUiThread(() -> {
                    if (settings != null) {
                        tvStudyDays.setText(String.valueOf(settings.getStudyStreak()));
                    } else {
                        tvStudyDays.setText("0");
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> tvStudyDays.setText("0"));
            }
        }).start();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // 当从其他Activity返回时，更新任务进度
        updateTaskProgress();
        // LiveData 会自动更新，不需要手动调用
        // 但为了确保学习天数更新，手动刷新一次
        loadUserSettingsAsync();
        // 页面返回时刷新考试徽章（如果在设置中修改过）
        updateExamBadge();
    }
    
    /**
     * 更新显示的考试类型
     */
    private void updateExamTypeDisplay() {
        // 已移除旧的页面考试类型显示，顶部 toggle 控件显示已足够。
    }
}