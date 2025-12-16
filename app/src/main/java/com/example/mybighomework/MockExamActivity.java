package com.example.mybighomework;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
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

public class MockExamActivity extends AppCompatActivity {

    // UI组件
    private ImageView btnBack;
    private TextView tvProgress, tvScore, tvQuestion, tvResult, tvTimeRemaining;
    private ImageView ivResult;
    private ProgressBar progressBar;
    private Button btnOptionA, btnOptionB, btnOptionC, btnOptionD;
    private Button btnNext, btnRestart, btnFinish, btnSubmit;
    private LinearLayout layoutOptions;
    private CardView layoutResult;
    private LinearLayout navHome, navReport, navProfile, navMore;
    private TextView tvExamType, tvExamTitle;

    // 考试数据
    private List<MockQuestion> mockQuestions;
    private int currentQuestionIndex = 0;
    private int score = 0;
    private int totalQuestions = 30; // 模拟考试题目数量
    private boolean isAnswered = false;
    private String examType = "模拟考试";
    private CountDownTimer examTimer;
    private long timeLeftInMillis = 90 * 60 * 1000; // 90分钟
    private boolean isExamFinished = false;
    
    private WrongQuestionRepository wrongQuestionRepository;
    private QuestionRepository questionRepository;
    private ExamTypeManager examTypeManager;

    // 模拟考试题目类
    private static class MockQuestion {
        String question;
        String[] options;
        int correctAnswer;
        String explanation;
        String category; // 题目类型：词汇、语法、阅读等

        MockQuestion(String question, String[] options, int correctAnswer, String explanation, String category) {
            this.question = question;
            this.options = options;
            this.correctAnswer = correctAnswer;
            this.explanation = explanation;
            this.category = category;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        try {
            setContentView(R.layout.activity_mock_exam);
            
            initDatabase();
            initViews();
            initMockExamData();
            setupClickListeners();
            setupBackPressedCallback();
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
    
    private void setupBackPressedCallback() {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (examTimer != null) {
                    examTimer.cancel();
                }
                finish();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }

    private void initViews() {
        try {
            // 顶部控件
            btnBack = findViewById(R.id.btn_back);
            tvProgress = findViewById(R.id.tv_progress);
            tvScore = findViewById(R.id.tv_score);
            progressBar = findViewById(R.id.progress_bar);
            tvExamType = findViewById(R.id.tv_exam_type);
            tvExamTitle = findViewById(R.id.tv_exam_title);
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
            btnSubmit = findViewById(R.id.btn_submit);

            // 底部导航
            navHome = findViewById(R.id.nav_home);
            navReport = findViewById(R.id.nav_report);
            navProfile = findViewById(R.id.nav_profile);
            navMore = findViewById(R.id.nav_more);
            
            // 检查关键组件是否为null
            if (btnBack == null || tvProgress == null || tvQuestion == null || 
                btnOptionA == null || btnOptionB == null || btnOptionC == null || btnOptionD == null ||
                layoutOptions == null || layoutResult == null || tvTimeRemaining == null) {
                Toast.makeText(this, "布局初始化失败", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        } catch (Exception e) {
            Toast.makeText(this, "初始化视图时发生错误: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void initMockExamData() {
        mockQuestions = new ArrayList<>();
        
        // 从数据库加载模拟题
        String currentExamType = normalizeExamType(examTypeManager.getCurrentExamType());
        loadMockQuestionsFromDatabase(currentExamType, "模拟考试");
    }
    
    /**
     * 从数据库加载模拟题
     */
    private void loadMockQuestionsFromDatabase(String examType, String source) {
        questionRepository.getRandomQuestionsByExamType(examType, 40, new QuestionRepository.OnDataLoadListener<List<QuestionEntity>>() {
            @Override
            public void onDataLoaded(List<QuestionEntity> questions) {
                runOnUiThread(() -> {
                    mockQuestions.clear();
                    for (QuestionEntity q : questions) {
                        // 只加载模拟考试的题目
                        if (source.equals(q.getSource())) {
                            mockQuestions.add(new MockQuestion(
                                    q.getQuestionText(),
                                    q.getOptions(),
                                    q.getCorrectAnswer(),
                                    q.getExplanation(),
                                    q.getCategory()
                            ));
                        }
                    }

                    if (mockQuestions.isEmpty()) {
                        Toast.makeText(MockExamActivity.this, "题目加载失败，请稍后重试", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }

                    // 打乱顺序并重置状态
                    Collections.shuffle(mockQuestions);
                    totalQuestions = Math.min(mockQuestions.size(), 30);
                    currentQuestionIndex = 0;
                    score = 0;
                    isAnswered = false;
                    isExamFinished = false;

                    // 成功加载后再启动倒计时并展示第一题
                    startExamTimer();
                    showCurrentQuestion();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    Toast.makeText(MockExamActivity.this, "加载题目失败: " + error, Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        });
    }

    /**
     * 将四级/六级映射到题库的“四六级”标签，避免查询不到题目直接退出。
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
        btnBack.setOnClickListener(v -> {
            if (examTimer != null) {
                examTimer.cancel();
            }
            finish();
        });

        // 选项按钮
        btnOptionA.setOnClickListener(v -> selectOption(0));
        btnOptionB.setOnClickListener(v -> selectOption(1));
        btnOptionC.setOnClickListener(v -> selectOption(2));
        btnOptionD.setOnClickListener(v -> selectOption(3));

        // 下一题按钮
        btnNext.setOnClickListener(v -> nextQuestion());

        // 提交考试按钮
        btnSubmit.setOnClickListener(v -> submitExam());

        // 重新开始按钮
        btnRestart.setOnClickListener(v -> restartExam());

        // 完成考试按钮
        btnFinish.setOnClickListener(v -> finishExam());

        // 底部导航点击事件
        navHome.setOnClickListener(v -> {
            if (examTimer != null) {
                examTimer.cancel();
            }
            Intent intent = new Intent(MockExamActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        });

        navReport.setOnClickListener(v -> {
            if (examTimer != null) {
                examTimer.cancel();
            }
            Intent intent = new Intent(MockExamActivity.this, ReportActivity.class);
            startActivity(intent);
            finish();
        });

        navProfile.setOnClickListener(v -> {
            if (examTimer != null) {
                examTimer.cancel();
            }
            Intent intent = new Intent(MockExamActivity.this, ProfileActivity.class);
            startActivity(intent);
            finish();
        });

        navMore.setOnClickListener(v -> {
            if (examTimer != null) {
                examTimer.cancel();
            }
            Intent intent = new Intent(MockExamActivity.this, MoreActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void startExamTimer() {
        examTimer = new CountDownTimer(timeLeftInMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeftInMillis = millisUntilFinished;
                updateTimerDisplay();
            }

            @Override
            public void onFinish() {
                timeLeftInMillis = 0;
                updateTimerDisplay();
                Toast.makeText(MockExamActivity.this, "考试时间到！自动提交", Toast.LENGTH_LONG).show();
                submitExam();
            }
        }.start();
    }

    private void updateTimerDisplay() {
        int minutes = (int) (timeLeftInMillis / 1000) / 60;
        int seconds = (int) (timeLeftInMillis / 1000) % 60;
        String timeFormatted = String.format("%02d:%02d", minutes, seconds);
        tvTimeRemaining.setText("剩余时间: " + timeFormatted);
        
        // 时间不足时改变颜色
        if (timeLeftInMillis < 10 * 60 * 1000) { // 少于10分钟
            tvTimeRemaining.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));
        }
    }

    private void showCurrentQuestion() {
        if (mockQuestions == null || mockQuestions.isEmpty()) {
            Toast.makeText(this, "题目数据加载失败", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        if (currentQuestionIndex >= totalQuestions || currentQuestionIndex >= mockQuestions.size()) {
            showFinalResult();
            return;
        }

        MockQuestion currentQuestion = mockQuestions.get(currentQuestionIndex);
        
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
        tvExamTitle.setText("四级模拟考试");

        // 显示题目
        tvQuestion.setText("第" + (currentQuestionIndex + 1) + "题 [" + currentQuestion.category + "]：" + currentQuestion.question);

        // 设置选项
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
        if (isAnswered || isExamFinished) return;
        
        if (mockQuestions == null || currentQuestionIndex >= mockQuestions.size()) {
            Toast.makeText(this, "数据异常", Toast.LENGTH_SHORT).show();
            return;
        }

        isAnswered = true;
        MockQuestion currentQuestion = mockQuestions.get(currentQuestionIndex);
        
        if (currentQuestion == null || currentQuestion.options == null) {
            Toast.makeText(this, "题目数据异常", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (selectedOption < 0 || selectedOption >= currentQuestion.options.length) {
            Toast.makeText(this, "选项索引异常", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 检查答案
        boolean isCorrect = selectedOption == currentQuestion.correctAnswer;
        
        if (isCorrect) {
            score += 3; // 模拟考试每题3分
            ivResult.setImageResource(R.drawable.ic_check);
            tvResult.setText("正确！\n" + (currentQuestion.explanation != null ? currentQuestion.explanation : ""));
            tvResult.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
            
            // 答对题目时增加模拟考试模块统计数
            ModuleStatisticsManager.getInstance(this).incrementMockExamCorrectCount();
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

    private void saveWrongQuestion(MockQuestion item, int userAnswerIndex) {
        WrongQuestionEntity wrongQuestion = new WrongQuestionEntity();
        wrongQuestion.setQuestionText(item.question);
        wrongQuestion.setOptions(item.options);
        wrongQuestion.setCorrectAnswerIndex(item.correctAnswer);
        wrongQuestion.setUserAnswerIndex(userAnswerIndex);
        wrongQuestion.setExplanation(item.explanation);
        wrongQuestion.setCategory("模拟考试");
        wrongQuestion.setSource("MockExamActivity");
        wrongQuestion.setWrongTime(new Date());
        wrongQuestionRepository.addWrongQuestion(wrongQuestion);
    }

    private void highlightAnswers(int selectedOption, int correctOption) {
        Button[] buttons = {btnOptionA, btnOptionB, btnOptionC, btnOptionD};
        
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i] == null) continue;
            
            if (i == correctOption) {
                // 正确答案的样式
                buttons[i].setBackgroundResource(R.drawable.btn_correct_background);
            } else if (i == selectedOption) {
                // 用户选择的错误答案的样式
                buttons[i].setBackgroundResource(R.drawable.btn_error_background);
            } else {
                // 其他未选择的错误答案，恢复默认样式并禁用
                buttons[i].setBackgroundResource(R.drawable.btn_default_background);
            }
            // 禁用所有按钮，防止重复选择
            buttons[i].setEnabled(false);
        }
    }

    private void resetOptionButtons() {
        Button[] buttons = {btnOptionA, btnOptionB, btnOptionC, btnOptionD};
        
        for (Button button : buttons) {
            if (button != null) {
                button.setBackgroundResource(R.drawable.btn_default_background);
                button.setEnabled(true);
            }
        }
    }

    private void nextQuestion() {
        currentQuestionIndex++;
        showCurrentQuestion();
    }

    private void submitExam() {
        if (examTimer != null) {
            examTimer.cancel();
        }
        isExamFinished = true;
        showFinalResult();
    }

    private void restartExam() {
        currentQuestionIndex = 0;
        score = 0;
        isAnswered = false;
        isExamFinished = false;
        timeLeftInMillis = 90 * 60 * 1000;
        
        if (examTimer != null) {
            examTimer.cancel();
        }
        
        if (mockQuestions != null && !mockQuestions.isEmpty()) {
            Collections.shuffle(mockQuestions);
        }
        
        startExamTimer();
        showCurrentQuestion();
        Toast.makeText(this, "重新开始模拟考试", Toast.LENGTH_SHORT).show();
    }

    private void finishExam() {
        submitExam();
    }

    private void showFinalResult() {
        if (examTimer != null) {
            examTimer.cancel();
        }
        
        isExamFinished = true;
        String message = "模拟考试完成！\n总得分: " + score + "/" + (totalQuestions * 3) + "\n";
        
        double percentage = (double) score / (totalQuestions * 3) * 100;
        if (percentage >= 85) {
            message += "优秀！超过四级标准！";
        } else if (percentage >= 70) {
            message += "良好！达到四级水平！";
        } else if (percentage >= 60) {
            message += "及格！继续努力！";
        } else {
            message += "需要加强练习！";
        }

        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        
        // 可以在这里添加保存成绩的逻辑
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (examTimer != null) {
            examTimer.cancel();
        }
    }
}