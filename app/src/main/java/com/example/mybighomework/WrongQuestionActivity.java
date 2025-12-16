package com.example.mybighomework;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.example.mybighomework.database.AppDatabase;
import com.example.mybighomework.database.entity.WrongQuestionEntity;
import com.example.mybighomework.repository.WrongQuestionRepository;

public class WrongQuestionActivity extends AppCompatActivity {

    // UI组件
    private ImageView btnBack, btnClearAll;
    private TextView tvTotalWrong, tvMasteredCount, tvAccuracyRate;
    private Button btnFilterAll, btnFilterVocabulary, btnFilterGrammar, btnFilterReading;
    private Button btnPracticeWrong, btnExportWrong;
    private RecyclerView rvWrongQuestions;
    private LinearLayout layoutEmpty;
    private LinearLayout navHome, navReport, navProfile, navMore;

    // 数据相关
    private List<WrongQuestionEntity> wrongQuestions;
    private List<WrongQuestionEntity> filteredQuestions;
    private WrongQuestionAdapter adapter;
    private String currentFilter = "全部";
    private WrongQuestionRepository wrongQuestionRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        try {
            setContentView(R.layout.activity_wrong_question);
            
            initViews();
            initDatabase();
            initData();
            setupClickListeners();
            setupBackPressedCallback();
            setupRecyclerView();
            loadWrongQuestions();
        } catch (Exception e) {
            Toast.makeText(this, "初始化失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
            finish();
        }
    }

    private void setupBackPressedCallback() {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }

    private void initViews() {
        try {
            // 顶部控件
            btnBack = findViewById(R.id.btn_back);
            btnClearAll = findViewById(R.id.btn_clear_all);
            
            // 统计信息
            tvTotalWrong = findViewById(R.id.tv_total_wrong);
            tvMasteredCount = findViewById(R.id.tv_mastered_count);
            tvAccuracyRate = findViewById(R.id.tv_accuracy_rate);
            
            // 筛选按钮
            btnFilterAll = findViewById(R.id.btn_filter_all);
            btnFilterVocabulary = findViewById(R.id.btn_filter_vocabulary);
            btnFilterGrammar = findViewById(R.id.btn_filter_grammar);
            btnFilterReading = findViewById(R.id.btn_filter_reading);
            
            // 操作按钮
            btnPracticeWrong = findViewById(R.id.btn_practice_wrong);
            btnExportWrong = findViewById(R.id.btn_export_wrong);
            
            // 列表和空状态
            rvWrongQuestions = findViewById(R.id.rv_wrong_questions);
            layoutEmpty = findViewById(R.id.layout_empty);
            
            // 底部导航
            navHome = findViewById(R.id.nav_home);
            navReport = findViewById(R.id.nav_report);
            navProfile = findViewById(R.id.nav_profile);
            navMore = findViewById(R.id.nav_more);
            
            // 检查关键组件
            if (btnBack == null || rvWrongQuestions == null || layoutEmpty == null) {
                Toast.makeText(this, "布局初始化失败", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        } catch (Exception e) {
            Toast.makeText(this, "初始化视图时发生错误: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void initDatabase() {
        wrongQuestionRepository = new WrongQuestionRepository(AppDatabase.getInstance(this).wrongQuestionDao());
    }
    
    private void loadWrongQuestions() {
        wrongQuestionRepository.getAllWrongQuestions(entities -> {
            runOnUiThread(() -> {
                if (entities != null) {
                    wrongQuestions.clear();
                    wrongQuestions.addAll(entities);
                    updateStatistics();
                    filterQuestions(currentFilter);
                }
            });
        });
    }

    private void initData() {
        wrongQuestions = new ArrayList<>();
        filteredQuestions = new ArrayList<>();
    }

    private void setupRecyclerView() {
        adapter = new WrongQuestionAdapter(this, filteredQuestions, new WrongQuestionAdapter.OnItemActionListener() {
            @Override
            public void onShowExplanation(WrongQuestionEntity question) {
                // 显示解析逻辑已在adapter中处理
            }

            @Override
            public void onMarkMastered(WrongQuestionEntity question) {
                question.setMastered(true);
                wrongQuestionRepository.updateWrongQuestion(question);
                adapter.notifyDataSetChanged();
                updateStatistics();
                Toast.makeText(WrongQuestionActivity.this, "已标记为掌握", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onRemove(WrongQuestionEntity question) {
                showRemoveConfirmDialog(question);
            }
        });
        
        rvWrongQuestions.setLayoutManager(new LinearLayoutManager(this));
        rvWrongQuestions.setAdapter(adapter);
    }

    private void setupClickListeners() {
        // 返回按钮
        btnBack.setOnClickListener(v -> finish());
        
        // 清空所有错题
        btnClearAll.setOnClickListener(v -> showClearAllConfirmDialog());
        
        // 筛选按钮
        btnFilterAll.setOnClickListener(v -> filterQuestions("全部"));
        btnFilterVocabulary.setOnClickListener(v -> filterQuestions("词汇训练"));
        btnFilterGrammar.setOnClickListener(v -> filterQuestions("真题练习"));
        btnFilterReading.setOnClickListener(v -> filterQuestions("模拟考试"));
        
        // 错题练习
        btnPracticeWrong.setOnClickListener(v -> startWrongQuestionPractice());
        
        // 导出错题
        btnExportWrong.setOnClickListener(v -> exportWrongQuestions());
        
        // 底部导航
        navHome.setOnClickListener(v -> {
            Intent intent = new Intent(WrongQuestionActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });
        
        navReport.setOnClickListener(v -> {
            Intent intent = new Intent(WrongQuestionActivity.this, ReportActivity.class);
            startActivity(intent);
            finish();
        });
        
        navProfile.setOnClickListener(v -> {
            Intent intent = new Intent(WrongQuestionActivity.this, ProfileActivity.class);
            startActivity(intent);
            finish();
        });
        
        navMore.setOnClickListener(v -> {
            Intent intent = new Intent(WrongQuestionActivity.this, MoreActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void filterQuestions(String category) {
        currentFilter = category;
        filteredQuestions.clear();
        
        if ("全部".equals(category)) {
            filteredQuestions.addAll(wrongQuestions);
        } else {
            for (WrongQuestionEntity question : wrongQuestions) {
                if (category.equals(question.getCategory())) {
                    filteredQuestions.add(question);
                }
            }
        }
        
        // 更新筛选按钮状态
        updateFilterButtonStates(category);
        
        // 更新列表显示
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        
        // 显示/隐藏空状态
        updateEmptyState();
    }

    private void updateFilterButtonStates(String activeFilter) {
        // 重置所有按钮状态
        btnFilterAll.setBackgroundResource(R.drawable.button_secondary_background);
        btnFilterVocabulary.setBackgroundResource(R.drawable.button_secondary_background);
        btnFilterGrammar.setBackgroundResource(R.drawable.button_secondary_background);
        btnFilterReading.setBackgroundResource(R.drawable.button_secondary_background);
        
        // 设置激活按钮状态
        switch (activeFilter) {
            case "全部":
                btnFilterAll.setBackgroundResource(R.drawable.button_primary_background);
                break;
            case "词汇训练":
                btnFilterVocabulary.setBackgroundResource(R.drawable.button_primary_background);
                break;
            case "真题练习":
                btnFilterGrammar.setBackgroundResource(R.drawable.button_primary_background);
                break;
            case "模拟考试":
                btnFilterReading.setBackgroundResource(R.drawable.button_primary_background);
                break;
        }
    }

    private void updateStatistics() {
        int totalWrong = wrongQuestions.size();
        int masteredCount = 0;
        
        for (WrongQuestionEntity question : wrongQuestions) {
            if (question.isMastered()) {
                masteredCount++;
            }
        }
        
        tvTotalWrong.setText(String.valueOf(totalWrong));
        tvMasteredCount.setText(String.valueOf(masteredCount));
        
        double accuracyRate = totalWrong > 0 ? (double) masteredCount / totalWrong * 100 : 0;
        tvAccuracyRate.setText(String.format("%.1f%%", accuracyRate));
    }

    private void updateEmptyState() {
        if (filteredQuestions.isEmpty()) {
            rvWrongQuestions.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            rvWrongQuestions.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
        }
    }

    private void showRemoveConfirmDialog(WrongQuestionEntity question) {
        new AlertDialog.Builder(this)
            .setTitle("移除错题")
            .setMessage("确定要移除这道错题吗？")
            .setPositiveButton("确定", (dialog, which) -> {
                wrongQuestionRepository.deleteWrongQuestionById(question.getId());
                wrongQuestions.remove(question);
                filteredQuestions.remove(question);
                adapter.notifyDataSetChanged();
                updateStatistics();
                updateEmptyState();
                Toast.makeText(this, "已移除错题", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("取消", null)
            .show();
    }

    private void showClearAllConfirmDialog() {
        new AlertDialog.Builder(this)
            .setTitle("清空错题本")
            .setMessage("确定要清空所有错题吗？此操作不可恢复。")
            .setPositiveButton("确定", (dialog, which) -> {
                wrongQuestionRepository.deleteAllWrongQuestions();
                wrongQuestions.clear();
                filteredQuestions.clear();
                adapter.notifyDataSetChanged();
                updateStatistics();
                updateEmptyState();
                Toast.makeText(this, "已清空错题本", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("取消", null)
            .show();
    }

    private void startWrongQuestionPractice() {
        if (filteredQuestions.isEmpty()) {
            Toast.makeText(this, "当前没有可练习的错题", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 这里可以启动错题练习模式
        // Intent intent = new Intent(this, WrongQuestionPracticeActivity.class);
        // startActivity(intent);
        Toast.makeText(this, "错题练习功能开发中...", Toast.LENGTH_SHORT).show();
    }

    private void exportWrongQuestions() {
        if (wrongQuestions.isEmpty()) {
            Toast.makeText(this, "没有错题可导出", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 这里可以实现导出功能
        Toast.makeText(this, "导出功能开发中...", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWrongQuestions();
    }
}