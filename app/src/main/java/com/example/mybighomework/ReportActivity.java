package com.example.mybighomework;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.mybighomework.database.AppDatabase;
import com.example.mybighomework.database.entity.UserSettingsEntity;
import com.example.mybighomework.repository.UserSettingsRepository;
import com.example.mybighomework.repository.ExamRecordRepository;
import com.example.mybighomework.repository.VocabularyRecordRepository;
import com.example.mybighomework.repository.StudyRecordRepository;
import com.example.mybighomework.database.dao.QuestionDao;
import com.example.mybighomework.utils.ModuleStatisticsManager;
import com.github.mikephil.charting.charts.RadarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.RadarData;
import com.github.mikephil.charting.data.RadarDataSet;
import com.github.mikephil.charting.data.RadarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReportActivity extends AppCompatActivity {

    private LinearLayout navHome;
    private LinearLayout navReport;
    private LinearLayout navProfile;
    private LinearLayout navMore;
    
    // 数据显示控件
    private TextView tvTotalHours;
    private TextView tvStudyDaysReport;
    private TextView tvVocabularyMastered;
    private TextView tvAverageScore;
    
    // 各模块统计数据显示控件
    private TextView tvVocabularyProgress;
    private TextView tvVocabularyDetail;
    private TextView tvRealExamProgress;
    private TextView tvRealExamDetail;
    private TextView tvMockExamScore;
    private TextView tvMockExamDetail;

    private RadarChart radarChart;
    
    // Repository实例
    private UserSettingsRepository userSettingsRepository;
    private ExamRecordRepository examRecordRepository;
    private VocabularyRecordRepository vocabularyRecordRepository;
    private StudyRecordRepository studyRecordRepository;
    private QuestionDao questionDao;
    
    private ExecutorService executorService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_report), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        
        // 初始化Repository
        AppDatabase database = AppDatabase.getInstance(this);
        executorService = Executors.newFixedThreadPool(3);
        userSettingsRepository = new UserSettingsRepository(this);
        examRecordRepository = new ExamRecordRepository(database.examDao());
        vocabularyRecordRepository = new VocabularyRecordRepository(database.vocabularyDao());
        studyRecordRepository = new StudyRecordRepository(database.studyRecordDao());
        questionDao = database.questionDao();
        
        initViews();
        setupClickListeners();
        loadReportData();
    }
    
    private void initViews() {
        navHome = findViewById(R.id.nav_home);
        navReport = findViewById(R.id.nav_report);
        navProfile = findViewById(R.id.nav_profile);
        navMore = findViewById(R.id.nav_more);

        // 初始化数据显示控件
        tvTotalHours = findViewById(R.id.tv_total_hours);
        tvStudyDaysReport = findViewById(R.id.tv_study_days_report);
        tvVocabularyMastered = findViewById(R.id.tv_vocabulary_mastered);
        tvAverageScore = findViewById(R.id.tv_average_score);

        // 初始化各模块统计数据显示控件
        tvVocabularyProgress = findViewById(R.id.tv_vocabulary_progress);
        tvVocabularyDetail = findViewById(R.id.tv_vocabulary_detail);
        tvRealExamProgress = findViewById(R.id.tv_real_exam_progress);
        tvRealExamDetail = findViewById(R.id.tv_real_exam_detail);
        tvMockExamScore = findViewById(R.id.tv_mock_exam_score);
        tvMockExamDetail = findViewById(R.id.tv_mock_exam_detail);
        radarChart = findViewById(R.id.radar_chart);
    }
    
    private void setupClickListeners() {
        // 首页导航点击事件
        navHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 返回主页面
                Intent intent = new Intent(ReportActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
                finish();
            }
        });
        
        // 学习报告导航点击事件（当前页面，无需操作）
        navReport.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // 当前就在学习报告页面，无需操作
            }
        });
        
        // 个人中心导航点击事件
        navProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ReportActivity.this, ProfileActivity.class);
                startActivity(intent);
                finish();
            }
        });
        
        // 更多功能导航点击事件
        navMore.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(ReportActivity.this, MoreActivity.class);
                startActivity(intent);
                finish();
            }
        });
    }
    
    
    private void loadReportData() {
        executorService.execute(() -> {
            try {
                // 获取用户设置数据
                UserSettingsEntity userSettings = userSettingsRepository.getUserSettings();
                
                // 计算真实的连续学习天数
                List<String> studyDays = studyRecordRepository.getDistinctStudyDays();
                int studyStreak = calculateStudyStreak(studyDays);
                int masteredVocabularyCount = vocabularyRecordRepository.getMasteredVocabularyCount();
                double averageScore = examRecordRepository.getAverageScore();
                
                // 使用ModuleStatisticsManager获取各模块答对题数
                ModuleStatisticsManager statisticsManager = ModuleStatisticsManager.getInstance(this);
                int vocabularyCorrectCount = statisticsManager.getVocabularyCorrectCount();
                int examPracticeCorrectCount = statisticsManager.getExamPracticeCorrectCount();
                int mockExamCorrectCount = statisticsManager.getMockExamCorrectCount();
                int errorQuestionCorrectCount = statisticsManager.getErrorQuestionCorrectCount();
                
                // 计算实际学习时长（基于学习记录的总时间）
                double actualStudyHours = studyRecordRepository.getTotalStudyTimeHours();
                final double totalHours = actualStudyHours > 0 ? actualStudyHours : masteredVocabularyCount * 0.05; // 每个词汇约5分钟

                // 在主线程更新UI
                runOnUiThread(() -> {
                    // 更新学习概览数据
                    tvStudyDaysReport.setText(String.valueOf(studyStreak));
                    tvTotalHours.setText(String.format("%.1f", totalHours));
                    tvVocabularyMastered.setText(String.valueOf(masteredVocabularyCount));
                    tvAverageScore.setText(String.format("%.0f", averageScore));

                    // 更新词汇训练统计
                    int vocabularyTotal = 3247; // 目标词汇量
                    int vocabularyProgress = Math.min(100, (int)((masteredVocabularyCount * 100.0) / vocabularyTotal));
                    tvVocabularyProgress.setText(vocabularyProgress + "%");
                    tvVocabularyDetail.setText("已学习 " + masteredVocabularyCount + " 词 | 目标 " + vocabularyTotal + " 词");
                    
                    // 更新真题练习统计
                    int totalExamQuestions = 200; // 假设总共200道题
                    int examProgress = Math.min(100, (int)((examPracticeCorrectCount * 100.0) / totalExamQuestions));
                    tvRealExamProgress.setText(examProgress + "%");
                    int examAccuracy = examPracticeCorrectCount > 0 ? 78 : 0; // 示例正确率
                    tvRealExamDetail.setText("已完成 " + examPracticeCorrectCount + " 题 | 正确率 " + examAccuracy + "%");
                    
                    // 更新模拟考试统计
                    tvMockExamScore.setText(String.format("%.0f分", averageScore));
                    int mockExamCount = mockExamCorrectCount > 0 ? 8 : 0; // 示例考试次数
                    tvMockExamDetail.setText("已完成 " + mockExamCount + " 次模拟考试 | 平均分 " + String.format("%.0f", averageScore));
                    updateRadarChart(
                        vocabularyProgress,
                        examProgress,
                        (int)Math.min(100, averageScore),
                        clampTo100(errorQuestionCorrectCount),
                        clampTo100(examPracticeCorrectCount),
                        clampTo100((int)(totalHours * 10))
                    );
                });
                
            } catch (Exception e) {
                e.printStackTrace();
                // 在主线程显示默认值
                runOnUiThread(() -> {
                    tvStudyDaysReport.setText("0");
                    tvTotalHours.setText("0.0");
                    tvVocabularyMastered.setText("0");
                    tvAverageScore.setText("0");

                    // 各模块统计数据默认值
                    tvVocabularyProgress.setText("0%");
                    tvVocabularyDetail.setText("已学习 0 词 | 目标 3247 词");
                    tvRealExamProgress.setText("0%");
                    tvRealExamDetail.setText("已完成 0 题 | 正确率 0%");
                    tvMockExamScore.setText("0分");
                    tvMockExamDetail.setText("已完成 0 次模拟考试 | 平均分 0");
                });
            }
        });
    }
    
    
    
    @Override
    protected void onResume() {
        super.onResume();
        // 当从其他Activity返回时，重新加载报告数据
        loadReportData();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }

    /**
     * 计算连续学习天数
     * @param studyDays 有学习记录的日期列表（格式：YYYY-MM-DD）
     * @return 连续学习天数
     */
    private int calculateStudyStreak(List<String> studyDays) {
        if (studyDays == null || studyDays.isEmpty()) {
            return 0;
        }

        // 对日期进行排序（最新的在前）
        studyDays.sort((a, b) -> b.compareTo(a));

        int streak = 0;
        long currentTime = System.currentTimeMillis();
        long oneDayInMillis = 24 * 60 * 60 * 1000;

        // 检查今天是否学习了
        boolean studiedToday = false;
        if (!studyDays.isEmpty()) {
            try {
                String todayStr = new java.text.SimpleDateFormat("yyyy-MM-dd")
                    .format(new java.util.Date(currentTime));
                studiedToday = studyDays.get(0).equals(todayStr);
            } catch (Exception e) {
                // 忽略日期格式错误
            }
        }

        // 如果今天没有学习，从昨天开始计算
        if (!studiedToday && !studyDays.isEmpty()) {
            currentTime -= oneDayInMillis;
        }

        // 计算连续天数
        for (String day : studyDays) {
            try {
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
                long dayTime = sdf.parse(day).getTime();

                // 计算与当前日期的差距（天数）
                long daysDiff = (currentTime - dayTime) / oneDayInMillis;

                if (daysDiff == streak) {
                    streak++;
                } else {
                    break; // 连续中断
                }
            } catch (Exception e) {
                // 忽略解析错误
                break;
            }
        }

        return streak;
    }

    private int clampTo100(int val) {
        return Math.max(0, Math.min(100, val));
    }

    private void updateRadarChart(int vocab, int exam, int mock, int wrongbook, int listening, int overall) {
        if (radarChart == null) return;

        String[] labels = new String[]{"词汇", "真题/阅读", "模拟", "错题复盘", "听力/写作", "综合时间"};

        List<RadarEntry> entries = new java.util.ArrayList<>();
        entries.add(new RadarEntry(vocab));
        entries.add(new RadarEntry(exam));
        entries.add(new RadarEntry(mock));
        entries.add(new RadarEntry(wrongbook));
        entries.add(new RadarEntry(listening));
        entries.add(new RadarEntry(overall));

        RadarDataSet dataSet = new RadarDataSet(entries, "训练雷达");
        dataSet.setColor(getColor(R.color.primary_blue));
        dataSet.setFillColor(getColor(R.color.primary_blue));
        dataSet.setDrawFilled(true);
        dataSet.setFillAlpha(80);
        dataSet.setLineWidth(2f);
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(getColor(R.color.text_primary));

        RadarData data = new RadarData(dataSet);
        radarChart.setData(data);

        XAxis xAxis = radarChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setTextColor(getColor(R.color.text_secondary));
        xAxis.setTextSize(11f);

        YAxis yAxis = radarChart.getYAxis();
        yAxis.setAxisMinimum(0f);
        yAxis.setAxisMaximum(100f);
        yAxis.setLabelCount(5, true);
        yAxis.setDrawLabels(false);

        radarChart.getDescription().setEnabled(false);
        radarChart.getLegend().setEnabled(false);
        radarChart.invalidate();
    }
}