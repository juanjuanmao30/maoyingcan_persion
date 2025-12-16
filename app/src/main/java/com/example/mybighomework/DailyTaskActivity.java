package com.example.mybighomework;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.example.mybighomework.tasks.DailyTaskStorage;

public class DailyTaskActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvDate;
    private TextView tvProgress;
    private ProgressBar progressBar;
    private RecyclerView recyclerView;
    private LinearLayout navHome, navReport, navProfile, navMore;
    
    private DailyTaskAdapter adapter;
    private List<DailyTask> taskList;
    private SharedPreferences sharedPreferences;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daily_task);
        
        initViews();
        initData();
        setupClickListeners();
        updateProgress();
    }
    
    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        tvDate = findViewById(R.id.tv_date);
        tvProgress = findViewById(R.id.tv_progress);
        progressBar = findViewById(R.id.progress_bar);
        recyclerView = findViewById(R.id.recycler_view);
        navHome = findViewById(R.id.nav_home);
        navReport = findViewById(R.id.nav_report);
        navProfile = findViewById(R.id.nav_profile);
        navMore = findViewById(R.id.nav_more);
        
        // 设置当前日期
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy年MM月dd日", Locale.CHINESE);
        tvDate.setText(sdf.format(new Date()));
        
        // 设置RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
    }
    
    private void initData() {
        sharedPreferences = getSharedPreferences("daily_tasks", MODE_PRIVATE);
        taskList = new ArrayList<>();

        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        DailyTaskStorage storage = new DailyTaskStorage(this);
        List<DailyTask> stored = storage.load(today);
        if (!stored.isEmpty()) {
            taskList.addAll(stored);
        } else {
            // 回退默认任务
            taskList.add(new DailyTask("词汇练习", "学习20个新单词", "vocabulary", false));
            taskList.add(new DailyTask("真题练习", "完成一套阅读理解", "exam_practice", false));
            taskList.add(new DailyTask("听力训练", "听力练习30分钟", "listening", false));
            taskList.add(new DailyTask("写作练习", "完成一篇作文", "writing", false));
            taskList.add(new DailyTask("每日一句", "学习今日英语句子", "daily_sentence", false));
            storage.save(today, taskList);
        }

        // 从SharedPreferences加载任务完成状态
        loadTaskStatus();
        
        adapter = new DailyTaskAdapter(taskList, new DailyTaskAdapter.OnTaskClickListener() {
            @Override
            public void onTaskClick(DailyTask task, int position) {
                handleTaskClick(task, position);
            }
            
            @Override
            public void onTaskComplete(DailyTask task, int position) {
                task.setCompleted(!task.isCompleted());
                saveTaskStatus();
                updateProgress();
                adapter.notifyItemChanged(position);
                
                if (task.isCompleted()) {
                    Toast.makeText(DailyTaskActivity.this, "任务完成！", Toast.LENGTH_SHORT).show();
                }
            }
        });
        
        recyclerView.setAdapter(adapter);
    }
    
    private void handleTaskClick(DailyTask task, int position) {
        Intent intent = null;
        
        switch (task.getType()) {
            case "vocabulary":
                intent = new Intent(this, VocabularyActivity.class);
                break;
            case "exam_practice":
                intent = new Intent(this, ExamPracticeActivity.class);
                break;
            case "daily_sentence":
                intent = new Intent(this, DailySentenceActivity.class);
                break;
            case "listening":
                intent = new Intent(this, ExamPracticeActivity.class);
                break;
            case "writing":
                intent = new Intent(this, ExamPracticeActivity.class);
                break;
            case "translation":
                intent = new Intent(this, TextTranslationActivity.class);
                break;
            case "mock_exam":
                intent = new Intent(this, MockExamActivity.class);
                break;
            case "wrongbook":
                intent = new Intent(this, WrongQuestionActivity.class);
                break;
            case "oral":
                Toast.makeText(this, "口语模块即将上线", Toast.LENGTH_SHORT).show();
                return;
        }
        
        if (intent != null) {
            startActivity(intent);
        }
    }
    
    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());
        
        // 底部导航点击事件
        navHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });
        
        navReport.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReportActivity.class);
            startActivity(intent);
        });
        
        navProfile.setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileActivity.class);
            startActivity(intent);
        });
        
        navMore.setOnClickListener(v -> {
            Intent intent = new Intent(this, MoreActivity.class);
            startActivity(intent);
        });
    }
    
    private void updateProgress() {
        int completedTasks = 0;
        for (DailyTask task : taskList) {
            if (task.isCompleted()) {
                completedTasks++;
            }
        }
        
        int totalTasks = taskList.size();
        tvProgress.setText(completedTasks + "/" + totalTasks);
        progressBar.setMax(totalTasks);
        progressBar.setProgress(completedTasks);
    }
    
    private void saveTaskStatus() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        
        for (int i = 0; i < taskList.size(); i++) {
            DailyTask task = taskList.get(i);
            editor.putBoolean(today + "_" + task.getType(), task.isCompleted());
        }
        editor.apply();

        // 持久化整个列表（含完成状态）
        new DailyTaskStorage(this).save(today, taskList);
    }
    
    private void loadTaskStatus() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        
        for (DailyTask task : taskList) {
            boolean isCompleted = sharedPreferences.getBoolean(today + "_" + task.getType(), false);
            task.setCompleted(isCompleted);
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // 当从其他Activity返回时，重新加载任务状态
        loadTaskStatus();
        updateProgress();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }
}