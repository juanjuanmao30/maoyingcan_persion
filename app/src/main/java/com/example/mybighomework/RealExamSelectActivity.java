package com.example.mybighomework;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.mybighomework.repository.PaperRepository;
import com.example.mybighomework.repository.PaperRepository.Paper;
import com.example.mybighomework.utils.ExamTypeManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 真题/模拟考试入口：展示考试类型 → 年份 → 卷的三级列表。
 * mode = real | mock 由入口决定，题源相同（demo 数据）。
 */
public class RealExamSelectActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "mode"; // real / mock

    private ImageView btnBack;
    private TextView tvTitle;
    private TextView tvExamType;
    private TextView tvModeHint;
    private TextView tvEmpty;
    private LinearLayout containerYears;

    private PaperRepository paperRepository;
    private ExamTypeManager examTypeManager;
    private String currentExamTypeCode;
    private String displayExamType;
    private String mode;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_real_exam_select);
        paperRepository = PaperRepository.getInstance(this);
        examTypeManager = ExamTypeManager.getInstance(this);
        mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) mode = "real";

        initViews();
        bindData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        tvTitle = findViewById(R.id.tv_title);
        tvExamType = findViewById(R.id.tv_exam_type);
        tvModeHint = findViewById(R.id.tv_mode_hint);
        tvEmpty = findViewById(R.id.tv_empty);
        containerYears = findViewById(R.id.container_years);

        tvTitle.setText("real".equals(mode) ? "真题练习" : "模拟考试");
        tvModeHint.setText("模式：" + ("real".equals(mode) ? "整卷练习" : "模拟考试"));

        btnBack.setOnClickListener(v -> finish());
    }

    private void bindData() {
        displayExamType = examTypeManager.getCurrentExamType();
        currentExamTypeCode = mapExamTypeToCode(displayExamType);
        tvExamType.setText("当前考试：" + displayExamType);

        List<Paper> papers = paperRepository.getPapersByExamType(currentExamTypeCode);
        if (papers == null) papers = new ArrayList<>();
        if (papers.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            containerYears.removeAllViews();
            return;
        }
        tvEmpty.setVisibility(View.GONE);

        Map<String, List<Paper>> grouped = groupByYear(papers);
        LayoutInflater inflater = LayoutInflater.from(this);
        containerYears.removeAllViews();
        for (Map.Entry<String, List<Paper>> entry : grouped.entrySet()) {
            View yearView = inflater.inflate(R.layout.item_year_group, containerYears, false);
            TextView tvYear = yearView.findViewById(R.id.tv_year);
            LinearLayout paperContainer = yearView.findViewById(R.id.container_papers);
            tvYear.setText(entry.getKey());
            for (Paper paper : entry.getValue()) {
                View paperView = inflater.inflate(R.layout.item_paper_chip, paperContainer, false);
                TextView tvPaper = paperView.findViewById(R.id.tv_paper);
                tvPaper.setText(paper.title != null ? paper.title : paper.paperId);
                paperView.setOnClickListener(v -> openPaper(paper.paperId, paper.title));
                paperContainer.addView(paperView);
            }
            containerYears.addView(yearView);
        }
    }

    private Map<String, List<Paper>> groupByYear(List<Paper> papers) {
        Map<String, List<Paper>> map = new LinkedHashMap<>();
        for (Paper p : papers) {
            String year = p.year == null ? "未标年份" : p.year;
            if (!map.containsKey(year)) {
                map.put(year, new ArrayList<>());
            }
            map.get(year).add(p);
        }
        return map;
    }

    private void openPaper(String paperId, String title) {
        Intent intent = new Intent(this, RealExamPlayerActivity.class);
        intent.putExtra(RealExamPlayerActivity.EXTRA_PAPER_ID, paperId);
        intent.putExtra(RealExamPlayerActivity.EXTRA_MODE, mode);
        intent.putExtra(RealExamPlayerActivity.EXTRA_EXAM_TYPE, currentExamTypeCode);
        intent.putExtra(RealExamPlayerActivity.EXTRA_EXAM_DISPLAY, displayExamType);
        intent.putExtra(RealExamPlayerActivity.EXTRA_PAPER_TITLE, title);
        startActivity(intent);
    }

    private String mapExamTypeToCode(String display) {
        if (ExamTypeManager.EXAM_TYPE_CET4.equals(display)) return "CET4";
        if (ExamTypeManager.EXAM_TYPE_CET6.equals(display)) return "CET6";
        if (ExamTypeManager.EXAM_TYPE_POSTGRADUATE.equals(display)) return "POSTGRAD";
        return display;
    }
}
