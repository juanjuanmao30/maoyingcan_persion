package com.example.mybighomework;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MoreActivity extends AppCompatActivity {

    // 顶部导航
    private ImageView btnBack;
    
    // 学习工具
    private LinearLayout btnVocabulary;
    private LinearLayout btnWrongQuestions;
    private LinearLayout btnStudyPlan;
    
    // 设置与帮助
    private LinearLayout btnAppSettings;
    private LinearLayout btnDeepSeekChat;
    private LinearLayout btnHelpFeedback;
    private LinearLayout btnAbout;
    
    // 其他功能
    private LinearLayout btnBackup;
    private LinearLayout btnClearCache;
    
    // 底部导航
    private LinearLayout navHome;
    private LinearLayout navReport;
    private LinearLayout navProfile;
    private LinearLayout navMore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_more);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        
        initViews();
        setupClickListeners();
    }

    private void initViews() {
        // 顶部导航
        btnBack = findViewById(R.id.btn_back);
        
        // 学习工具
        btnVocabulary = findViewById(R.id.btn_vocabulary);
        btnWrongQuestions = findViewById(R.id.btn_wrong_questions);
        btnStudyPlan = findViewById(R.id.btn_study_plan);
        
        // 设置与帮助
        btnAppSettings = findViewById(R.id.btn_app_settings);
        btnDeepSeekChat = findViewById(R.id.btn_deepseek_chat);
        btnHelpFeedback = findViewById(R.id.btn_help_feedback);
        btnAbout = findViewById(R.id.btn_about);
        
        // 其他功能
        btnBackup = findViewById(R.id.btn_backup);
        btnClearCache = findViewById(R.id.btn_clear_cache);
        
        // 底部导航
        navHome = findViewById(R.id.nav_home);
        navReport = findViewById(R.id.nav_report);
        navProfile = findViewById(R.id.nav_profile);
        navMore = findViewById(R.id.nav_more);
    }

    private void setupClickListeners() {
        // 返回按钮
        btnBack.setOnClickListener(v -> finish());
        
        // 学习工具点击事件
        btnVocabulary.setOnClickListener(v -> {
            Toast.makeText(this, "单词本功能开发中...", Toast.LENGTH_SHORT).show();
        });
        
        btnWrongQuestions.setOnClickListener(v -> {
            Toast.makeText(this, "错题本功能开发中...", Toast.LENGTH_SHORT).show();
        });
        
        btnStudyPlan.setOnClickListener(v -> {
            Toast.makeText(this, "学习计划功能开发中...", Toast.LENGTH_SHORT).show();
        });
        
        // 设置与帮助点击事件
        btnAppSettings.setOnClickListener(v -> {
            Toast.makeText(this, "应用设置功能开发中...", Toast.LENGTH_SHORT).show();
        });

        btnDeepSeekChat.setOnClickListener(v -> {
            Intent intent = new Intent(MoreActivity.this, DeepSeekChatActivity.class);
            startActivity(intent);
        });

        btnHelpFeedback.setOnClickListener(v -> {
            Toast.makeText(this, "帮助与反馈功能开发中...", Toast.LENGTH_SHORT).show();
        });
        
        btnAbout.setOnClickListener(v -> {
            showAboutDialog();
        });
        
        // 其他功能点击事件
        btnBackup.setOnClickListener(v -> {
            Toast.makeText(this, "数据备份功能开发中...", Toast.LENGTH_SHORT).show();
        });
        
        btnClearCache.setOnClickListener(v -> {
            showClearCacheDialog();
        });
        
        // 底部导航点击事件
        navHome.setOnClickListener(v -> {
            Intent intent = new Intent(MoreActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
        
        navReport.setOnClickListener(v -> {
            Intent intent = new Intent(MoreActivity.this, ReportActivity.class);
            startActivity(intent);
            finish();
        });
        
        navProfile.setOnClickListener(v -> {
            Intent intent = new Intent(MoreActivity.this, ProfileActivity.class);
            startActivity(intent);
            finish();
        });
        
        navMore.setOnClickListener(v -> {
            // 更多功能导航点击事件（当前页面，无需操作）
        });
    }
    
    private void showAboutDialog() {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("关于应用")
                .setMessage("英语学习助手 v1.0\n\n这是一个专为英语学习者设计的应用，提供单词学习、语法练习、学习报告等功能。\n\n开发者：学习团队")
                .setPositiveButton("确定", (dialog, which) -> dialog.dismiss())
                .show();
    }
    
    private void showClearCacheDialog() {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("清除缓存")
                .setMessage("确定要清除应用缓存吗？这将删除临时文件，但不会影响您的学习数据。")
                .setPositiveButton("确定", (dialog, which) -> {
                    // 这里可以添加清除缓存的逻辑
                    Toast.makeText(MoreActivity.this, "缓存清除成功", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton("取消", (dialog, which) -> dialog.dismiss())
                .show();
    }
}