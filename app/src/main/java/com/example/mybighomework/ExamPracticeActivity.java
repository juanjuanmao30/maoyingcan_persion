package com.example.mybighomework;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Date;
import com.example.mybighomework.database.AppDatabase;
import com.example.mybighomework.database.entity.WrongQuestionEntity;
import com.example.mybighomework.database.entity.QuestionEntity;
import com.example.mybighomework.repository.WrongQuestionRepository;
import com.example.mybighomework.repository.QuestionRepository;
import com.example.mybighomework.utils.ModuleStatisticsManager;
import com.example.mybighomework.utils.ExamTypeManager;

public class ExamPracticeActivity extends AppCompatActivity {

    // UI组件
    private ImageView btnBack;
    private TextView tvProgress, tvScore, tvQuestion, tvResult;
    private ImageView ivResult;
    private ProgressBar progressBar;
    private Button btnOptionA, btnOptionB, btnOptionC, btnOptionD;
    private Button btnNext, btnRestart, btnFinish;
    private LinearLayout layoutOptions;
    private CardView layoutResult; // 修改为CardView类型
    private LinearLayout navHome, navReport, navProfile, navMore;
    private TextView tvExamType, tvTimeRemaining;

    // 考试数据
    private List<ExamQuestion> examQuestions;
    private int currentQuestionIndex = 0;
    private int score = 0;
    private int totalQuestions = 20; // 真题练习通常题目更多
    private boolean isAnswered = false;
    private String examType = "四级真题"; // 考试类型

    private WrongQuestionRepository wrongQuestionRepository;
    private QuestionRepository questionRepository;
    private ExamTypeManager examTypeManager;

    // 真题数据类
    private static class ExamQuestion {
        String question;
        String[] options;
        int correctAnswer;
        String explanation;

        ExamQuestion(String question, String[] options, int correctAnswer, String explanation) {
            this.question = question;
            this.options = options;
            this.correctAnswer = correctAnswer;
            this.explanation = explanation;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        try {
            setContentView(R.layout.activity_exam_practice);
            
            initDatabase();
            initViews();
            initExamData();
            setupClickListeners();
        } catch (Exception e) {
            Toast.makeText(this, "初始化失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
            finish();
        }
    }

    private void initDatabase() {
        AppDatabase database = AppDatabase.getInstance(this);
        wrongQuestionRepository = new WrongQuestionRepository(database.wrongQuestionDao());
        questionRepository = new QuestionRepository(getApplication());
        examTypeManager = ExamTypeManager.getInstance(this);
    }

    private void initViews() {
        try {
            // 顶部控件
            btnBack = findViewById(R.id.btn_back);
            tvProgress = findViewById(R.id.tv_progress);
            tvScore = findViewById(R.id.tv_score);
            progressBar = findViewById(R.id.progress_bar);
            tvExamType = findViewById(R.id.tv_exam_type);
            tvTimeRemaining = findViewById(R.id.tv_time_remaining);

            // 题目显示区域
            tvQuestion = findViewById(R.id.tv_question);

            // 选项按钮
            btnOptionA = findViewById(R.id.btn_option_a);
            btnOptionB = findViewById(R.id.btn_option_b);
            btnOptionC = findViewById(R.id.btn_option_c);
            btnOptionD = findViewById(R.id.btn_option_d);

            // 结果显示区域
            layoutOptions = findViewById(R.id.layout_options);
            layoutResult = findViewById(R.id.layout_result);
            ivResult = findViewById(R.id.iv_result);
            tvResult = findViewById(R.id.tv_result);
            btnNext = findViewById(R.id.btn_next);

            // 底部操作按钮
            btnRestart = findViewById(R.id.btn_restart);
            btnFinish = findViewById(R.id.btn_finish);

            // 底部导航
            navHome = findViewById(R.id.nav_home);
            navReport = findViewById(R.id.nav_report);
            navProfile = findViewById(R.id.nav_profile);
            navMore = findViewById(R.id.nav_more);
            
            // 检查关键组件是否为null
            if (btnBack == null || tvProgress == null || tvQuestion == null || 
                btnOptionA == null || btnOptionB == null || btnOptionC == null || btnOptionD == null ||
                layoutOptions == null || layoutResult == null) {
                Toast.makeText(this, "布局初始化失败", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        } catch (Exception e) {
            Toast.makeText(this, "初始化视图时发生错误: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void initExamData() {
        examQuestions = new ArrayList<>();
        // 从数据库加载真题练习题目（异步回调里再进入显示逻辑，避免空列表被误判）
        String currentExamType = normalizeExamType(examTypeManager.getCurrentExamType());
        loadQuestionsFromDatabase(currentExamType, "真题练习");
    }
    
    /**
     * 从数据库加载指定类型的题目
     */
    private void loadQuestionsFromDatabase(String examType, String source) {
        questionRepository.getRandomQuestionsByExamType(examType, 30, new QuestionRepository.OnDataLoadListener<List<QuestionEntity>>() {
            @Override
            public void onDataLoaded(List<QuestionEntity> questions) {
                runOnUiThread(() -> {
                    examQuestions.clear();
                    for (QuestionEntity q : questions) {
                        // 只加载真题练习的题目
                        if (source.equals(q.getSource())) {
                            examQuestions.add(new ExamQuestion(
                                    q.getQuestionText(),
                                    q.getOptions(),
                                    q.getCorrectAnswer(),
                                    q.getExplanation()
                            ));
                        }
                    }

                    if (examQuestions.isEmpty()) {
                        Toast.makeText(ExamPracticeActivity.this, "题目加载失败，请稍后重试", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    Collections.shuffle(examQuestions);
                    totalQuestions = Math.min(examQuestions.size(), 20);
                    currentQuestionIndex = 0;
                    score = 0;
                    isAnswered = false;
                    showCurrentQuestion();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(ExamPracticeActivity.this, "加载题目失败: " + error, Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        });
    }

    /**
     * 将单独的四级/六级映射回题库使用的通用“四六级”标签，避免查询不到数据导致直接 finish。
     */
    private String normalizeExamType(String rawType) {
        if (rawType == null) return "四六级";
        if (rawType.equals("四级") || rawType.equals("六级")) {
            return "四六级";
        }
        return rawType;
    }
    
    private void setupClickListeners() {
        // 返回按钮
        btnBack.setOnClickListener(v -> finish());

        // 选项按钮
        btnOptionA.setOnClickListener(v -> selectOption(0));
        btnOptionB.setOnClickListener(v -> selectOption(1));
        btnOptionC.setOnClickListener(v -> selectOption(2));
        btnOptionD.setOnClickListener(v -> selectOption(3));

        // 下一题按钮
        btnNext.setOnClickListener(v -> nextQuestion());

        // 重新开始按钮
        btnRestart.setOnClickListener(v -> restartExam());

        // 完成考试按钮
        btnFinish.setOnClickListener(v -> finishExam());

        // 底部导航点击事件
        navHome.setOnClickListener(v -> {
            Intent intent = new Intent(ExamPracticeActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        navReport.setOnClickListener(v -> {
            Intent intent = new Intent(ExamPracticeActivity.this, ReportActivity.class);
            startActivity(intent);
            finish();
        });

        navProfile.setOnClickListener(v -> {
            Intent intent = new Intent(ExamPracticeActivity.this, ProfileActivity.class);
            startActivity(intent);
            finish();
        });

        navMore.setOnClickListener(v -> {
            Intent intent = new Intent(ExamPracticeActivity.this, MoreActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void showCurrentQuestion() {
        // 添加安全检查
        if (examQuestions == null || examQuestions.isEmpty()) {
            Toast.makeText(this, "题目数据加载失败", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        if (currentQuestionIndex >= totalQuestions || currentQuestionIndex >= examQuestions.size()) {
            showFinalResult();
            return;
        }

        ExamQuestion currentQuestion = examQuestions.get(currentQuestionIndex);
        
        // 添加题目对象的安全检查
        if (currentQuestion == null || currentQuestion.question == null || currentQuestion.options == null) {
            Toast.makeText(this, "题目数据异常", Toast.LENGTH_SHORT).show();
            nextQuestion();
            return;
        }
        
        // 更新进度
        tvProgress.setText((currentQuestionIndex + 1) + "/" + totalQuestions);
        progressBar.setProgress((currentQuestionIndex + 1) * 100 / totalQuestions);
        tvScore.setText("得分: " + score);
        tvExamType.setText(examType);

        // 显示题目
        tvQuestion.setText("第" + (currentQuestionIndex + 1) + "题：" + currentQuestion.question);

        // 设置选项 - 添加安全检查
        if (currentQuestion.options.length >= 4) {
            btnOptionA.setText("A. " + currentQuestion.options[0]);
            btnOptionB.setText("B. " + currentQuestion.options[1]);
            btnOptionC.setText("C. " + currentQuestion.options[2]);
            btnOptionD.setText("D. " + currentQuestion.options[3]);
        } else {
            Toast.makeText(this, "选项数据不完整", Toast.LENGTH_SHORT).show();
            nextQuestion();
            return;
        }

        // 重置按钮状态
        resetOptionButtons();

        // 显示选项，隐藏结果
        layoutOptions.setVisibility(View.VISIBLE);
        layoutResult.setVisibility(View.GONE);
        
        isAnswered = false;
    }

    private void selectOption(int selectedOption) {
        if (isAnswered) return;
        
        // 添加安全检查
        if (examQuestions == null || currentQuestionIndex >= examQuestions.size()) {
            Toast.makeText(this, "数据异常", Toast.LENGTH_SHORT).show();
            return;
        }

        isAnswered = true;
        ExamQuestion currentQuestion = examQuestions.get(currentQuestionIndex);
        
        // 添加题目对象的安全检查
        if (currentQuestion == null || currentQuestion.options == null) {
            Toast.makeText(this, "题目数据异常", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 检查选项索引是否有效
        if (selectedOption < 0 || selectedOption >= currentQuestion.options.length) {
            Toast.makeText(this, "选项索引异常", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 检查答案
        boolean isCorrect = selectedOption == currentQuestion.correctAnswer;
        
        if (isCorrect) {
            score += 5; // 真题练习每题5分
            ivResult.setImageResource(R.drawable.ic_check);
            tvResult.setText("正确！\n" + (currentQuestion.explanation != null ? currentQuestion.explanation : ""));
            tvResult.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));

            // 答对题目时增加真题练习模块统计数
            ModuleStatisticsManager.getInstance(this).incrementExamPracticeCorrectCount();
        } else {
            ivResult.setImageResource(R.drawable.ic_close);
            String correctAnswerText = "";
            if (currentQuestion.correctAnswer >= 0 && currentQuestion.correctAnswer < currentQuestion.options.length) {
                correctAnswerText = currentQuestion.options[currentQuestion.correctAnswer];
            }
            tvResult.setText("错误！正确答案是: " + correctAnswerText + 
                           "\n" + (currentQuestion.explanation != null ? currentQuestion.explanation : ""));
            tvResult.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));
        
            saveWrongQuestion(currentQuestion, selectedOption);
        }

        // 高亮正确答案和用户选择
        highlightAnswers(selectedOption, currentQuestion.correctAnswer);

        // 显示结果区域
        layoutResult.setVisibility(View.VISIBLE);
        
        // 更新得分显示
        tvScore.setText("得分: " + score);
    }

    private void saveWrongQuestion(ExamQuestion item, int userAnswerIndex) {
        WrongQuestionEntity wrongQuestion = new WrongQuestionEntity();
        wrongQuestion.setQuestionText(item.question);
        wrongQuestion.setOptions(item.options);
        wrongQuestion.setCorrectAnswerIndex(item.correctAnswer);
        wrongQuestion.setUserAnswerIndex(userAnswerIndex);
        wrongQuestion.setExplanation(item.explanation);
        wrongQuestion.setCategory("真题练习");
        wrongQuestion.setSource("ExamPracticeActivity");
        wrongQuestion.setWrongTime(new Date());
        wrongQuestionRepository.addWrongQuestion(wrongQuestion);
    }

    private void highlightAnswers(int selectedOption, int correctOption) {
        Button[] buttons = {btnOptionA, btnOptionB, btnOptionC, btnOptionD};
        
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i] == null) continue; // 添加空指针检查
            
            if (i == correctOption) {
                // 正确答案显示绿色
                buttons[i].setBackgroundResource(R.drawable.btn_correct_background);
            } else if (i == selectedOption) {
                // 错误选择显示红色
                buttons[i].setBackgroundResource(R.drawable.btn_error_background);
            } else {
                // 其他未选择的选项恢复默认样式
                buttons[i].setBackgroundResource(R.drawable.btn_default_background);
            }
            buttons[i].setEnabled(false);
        }
    }

    private void resetOptionButtons() {
        Button[] buttons = {btnOptionA, btnOptionB, btnOptionC, btnOptionD};
        
        for (Button button : buttons) {
            if (button != null) { // 添加空指针检查
                button.setBackgroundResource(R.drawable.btn_default_background);
                button.setEnabled(true);
            }
        }
    }

    private void nextQuestion() {
        currentQuestionIndex++;
        showCurrentQuestion();
    }

    private void restartExam() {
        currentQuestionIndex = 0;
        score = 0;
        isAnswered = false;
        if (examQuestions != null && !examQuestions.isEmpty()) {
            Collections.shuffle(examQuestions);
        }
        showCurrentQuestion();
        Toast.makeText(this, "重新开始真题练习", Toast.LENGTH_SHORT).show();
    }

    private void finishExam() {
        showFinalResult();
    }

    private void showFinalResult() {
        String message = "真题练习完成！\n总得分: " + score + "/" + (totalQuestions * 5) + "\n";
        
        double percentage = (double) score / (totalQuestions * 5) * 100;
        if (percentage >= 80) {
            message += "优秀！达到四级水平！";
        } else if (percentage >= 60) {
            message += "良好！继续努力！";
        } else {
            message += "需要加强练习！";
        }

        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        
        // 可以在这里添加保存成绩的逻辑
        finish();
    }
}