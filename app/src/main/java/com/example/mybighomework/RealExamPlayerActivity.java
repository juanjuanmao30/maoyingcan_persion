package com.example.mybighomework;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.mybighomework.repository.PaperRepository;
import com.example.mybighomework.repository.PaperRepository.Question;
import com.example.mybighomework.repository.PaperRepository.Section;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 整卷/专项播放与作答页，支持客观题自动判分，主观题展示参考答案。
 */
public class RealExamPlayerActivity extends AppCompatActivity {

    public static final String EXTRA_PAPER_ID = "paper_id";
    public static final String EXTRA_MODE = "mode"; // real/mock/section
    public static final String EXTRA_SECTION = "section"; // optional
    public static final String EXTRA_EXAM_TYPE = "exam_type"; // CET4/CET6...
    public static final String EXTRA_EXAM_DISPLAY = "exam_display"; // 四级/六级 文案
    public static final String EXTRA_PAPER_TITLE = "paper_title";

    private ImageView btnBack;
    private TextView tvTitle;
    private TextView tvPaper;
    private TextView tvProgress;
    private TextView tvSection;
    private TextView tvQuestion;
    private LinearLayout optionsContainer;
    private EditText etAnswer;
    private Button btnShowReference;
    private TextView tvReference;
    private Button btnPrev;
    private Button btnNext;
    private Button btnSubmit;

    private final List<FlatQuestion> questions = new ArrayList<>();
    private final Map<Integer, AnswerRecord> answers = new HashMap<>();
    private int index = 0;

    private PaperRepository paperRepository;
    private String paperId;
    private String paperTitle;
    private String mode;
    private String sectionFilter;
    private String examDisplay;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_real_exam_player);
        paperRepository = PaperRepository.getInstance(this);

        paperId = getIntent().getStringExtra(EXTRA_PAPER_ID);
        paperTitle = getIntent().getStringExtra(EXTRA_PAPER_TITLE);
        mode = getIntent().getStringExtra(EXTRA_MODE);
        sectionFilter = getIntent().getStringExtra(EXTRA_SECTION);
        examDisplay = getIntent().getStringExtra(EXTRA_EXAM_DISPLAY);
        if (mode == null) mode = "real";

        initViews();
        loadData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        tvTitle = findViewById(R.id.tv_title);
        tvPaper = findViewById(R.id.tv_paper);
        tvProgress = findViewById(R.id.tv_progress);
        tvSection = findViewById(R.id.tv_section);
        tvQuestion = findViewById(R.id.tv_question);
        optionsContainer = findViewById(R.id.options_container);
        etAnswer = findViewById(R.id.et_answer);
        btnShowReference = findViewById(R.id.btn_show_reference);
        tvReference = findViewById(R.id.tv_reference);
        btnPrev = findViewById(R.id.btn_prev);
        btnNext = findViewById(R.id.btn_next);
        btnSubmit = findViewById(R.id.btn_submit);

        tvTitle.setText("mock".equals(mode) ? "模拟考试" : "真题练习");
        btnBack.setOnClickListener(v -> finish());

        btnPrev.setOnClickListener(v -> {
            if (index > 0) {
                index--;
                showQuestion();
            }
        });
        btnNext.setOnClickListener(v -> moveNext());
        btnSubmit.setOnClickListener(v -> submitPaper());
        btnShowReference.setOnClickListener(v -> toggleReference());
    }

    private void loadData() {
        List<Section> sections = paperRepository.getSectionsForPaper(paperId, sectionFilter);
        if (sections == null || sections.isEmpty()) {
            Toast.makeText(this, "未找到试卷或题目", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        for (Section s : sections) {
            if (s.questions == null) continue;
            for (Question q : s.questions) {
                questions.add(new FlatQuestion(s.section, q));
            }
        }
        if (questions.isEmpty()) {
            Toast.makeText(this, "题目为空", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        index = 0;
        tvPaper.setText(TextUtils.isEmpty(paperTitle) ? paperId : paperTitle);
        showQuestion();
    }

    private void showQuestion() {
        if (index < 0 || index >= questions.size()) return;
        FlatQuestion fq = questions.get(index);
        Question q = fq.question;
        tvProgress.setText("进度 " + (index + 1) + "/" + questions.size());
        tvSection.setText("模块：" + fq.section);
        tvQuestion.setText(q.content);

        // reset
        optionsContainer.removeAllViews();
        optionsContainer.setVisibility(View.GONE);
        etAnswer.setVisibility(View.GONE);
        btnShowReference.setVisibility(View.GONE);
        tvReference.setVisibility(View.GONE);
        etAnswer.setText("");

        AnswerRecord saved = answers.get(index);
        if (q.options != null && !q.options.isEmpty()) {
            optionsContainer.setVisibility(View.VISIBLE);
            LayoutInflater inflater = LayoutInflater.from(this);
            for (int i = 0; i < q.options.size(); i++) {
                View optionView = inflater.inflate(R.layout.item_paper_chip, optionsContainer, false);
                TextView tv = optionView.findViewById(R.id.tv_paper);
                tv.setText(optionLabel(i) + " " + q.options.get(i));
                final int choiceIndex = i;
                optionView.setOnClickListener(v -> {
                    AnswerRecord record = answers.getOrDefault(index, new AnswerRecord());
                    record.userAnswer = new ArrayList<>();
                    record.userAnswer.add(optionLabel(choiceIndex));
                    record.score = paperRepository.judgeObjective(q, record.userAnswer);
                    answers.put(index, record);
                    highlightSelection(choiceIndex);
                });
                optionsContainer.addView(optionView);
            }
            if (saved != null && saved.userAnswer != null && !saved.userAnswer.isEmpty()) {
                int savedIndex = decodeLabel(saved.userAnswer.get(0));
                highlightSelection(savedIndex);
            }
        } else {
            etAnswer.setVisibility(View.VISIBLE);
            btnShowReference.setVisibility(View.VISIBLE);
            if (saved != null && saved.userAnswerText != null) {
                etAnswer.setText(saved.userAnswerText);
            }
        }
    }

    private void highlightSelection(int selectedIndex) {
        int count = optionsContainer.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = optionsContainer.getChildAt(i);
            if (i == selectedIndex) {
                child.setBackgroundResource(R.drawable.bg_progress_panel);
            } else {
                child.setBackgroundResource(R.drawable.bg_button_secondary);
            }
        }
    }

    private void moveNext() {
        if (index >= questions.size() - 1) {
            submitPaper();
            return;
        }
        saveSubjectiveIfNeeded();
        index++;
        showQuestion();
    }

    private void saveSubjectiveIfNeeded() {
        FlatQuestion fq = questions.get(index);
        Question q = fq.question;
        if (q.options == null || q.options.isEmpty()) {
            String text = etAnswer.getText().toString();
            AnswerRecord record = answers.getOrDefault(index, new AnswerRecord());
            record.userAnswerText = text;
            // 主观题暂不自动评分
            answers.put(index, record);
        }
    }

    private void submitPaper() {
        saveSubjectiveIfNeeded();
        float totalScore = 0f;
        float totalPoints = 0f;
        int answered = 0;
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i).question;
            totalPoints += q.points;
            AnswerRecord r = answers.get(i);
            if (q.options != null && !q.options.isEmpty()) {
                if (r != null && r.userAnswer != null && !r.userAnswer.isEmpty()) {
                    answered++;
                    totalScore += r.score;
                }
            } else {
                if (r != null && r.userAnswerText != null && !r.userAnswerText.isEmpty()) {
                    answered++;
                }
            }
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("交卷完成")
                .setMessage("已答：" + answered + "/" + questions.size() + "\n客观题得分：" + totalScore + " / " + totalPoints + "\n主观题请对照参考答案自评。")
                .setPositiveButton("确定", (d, w) -> finish())
                .setNegativeButton("继续检查", null);
        builder.show();
    }

    private void toggleReference() {
        FlatQuestion fq = questions.get(index);
        Question q = fq.question;
        StringBuilder ref = new StringBuilder();
        if (q.answer != null) {
            List<String> answersList = paperRepository.extractAnswers(q.answer);
            if (!answersList.isEmpty()) {
                ref.append("参考答案: ").append(TextUtils.join(", ", answersList)).append("\n");
            }
        }
        if (!TextUtils.isEmpty(q.sample)) {
            ref.append("范文/示例: ").append(q.sample).append("\n");
        }
        if (!TextUtils.isEmpty(q.analysis)) {
            ref.append("解析: ").append(q.analysis);
        }
        tvReference.setText(ref.toString());
        tvReference.setVisibility(tvReference.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    }

    private String optionLabel(int index) {
        return "" + (char) ('A' + index);
    }

    private int decodeLabel(String label) {
        if (TextUtils.isEmpty(label)) return -1;
        char c = Character.toUpperCase(label.charAt(0));
        return c - 'A';
    }

    private static class FlatQuestion {
        final String section;
        final Question question;

        FlatQuestion(String section, Question question) {
            this.section = section;
            this.question = question;
        }
    }

    private static class AnswerRecord {
        List<String> userAnswer; // 用于客观题
        String userAnswerText;   // 主观题
        float score;
    }
}
