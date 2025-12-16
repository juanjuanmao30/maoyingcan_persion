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
 * 专项训练入口：根据 section（listening/reading/translation/writing）列出可用年份/卷。
 */
public class SectionPracticeListActivity extends AppCompatActivity {

    public static final String EXTRA_SECTION = "section"; // listening/reading/translation/writing

    private ImageView btnBack;
    private TextView tvTitle;
    private TextView tvSection;
    private TextView tvEmpty;
    private LinearLayout containerYears;

    private String section;
    private PaperRepository paperRepository;
    private ExamTypeManager examTypeManager;
    private String examTypeCode;
    private String examDisplay;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_section_practice_list);
        paperRepository = PaperRepository.getInstance(this);
        examTypeManager = ExamTypeManager.getInstance(this);
        section = getIntent().getStringExtra(EXTRA_SECTION);
        if (section == null) section = "listening";

        initViews();
        bindData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        tvTitle = findViewById(R.id.tv_title);
        tvSection = findViewById(R.id.tv_section);
        tvEmpty = findViewById(R.id.tv_empty);
        containerYears = findViewById(R.id.container_years);

        tvTitle.setText("专项训练");
        tvSection.setText("模块：" + sectionLabel(section));
        btnBack.setOnClickListener(v -> finish());
    }

    private void bindData() {
        examDisplay = examTypeManager.getCurrentExamType();
        examTypeCode = mapExamTypeToCode(examDisplay);
        List<Paper> papers = paperRepository.getPapersByExamAndSection(examTypeCode, section);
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
        intent.putExtra(RealExamPlayerActivity.EXTRA_MODE, "section");
        intent.putExtra(RealExamPlayerActivity.EXTRA_SECTION, section);
        intent.putExtra(RealExamPlayerActivity.EXTRA_EXAM_TYPE, examTypeCode);
        intent.putExtra(RealExamPlayerActivity.EXTRA_EXAM_DISPLAY, examDisplay);
        intent.putExtra(RealExamPlayerActivity.EXTRA_PAPER_TITLE, title);
        startActivity(intent);
    }

    private String sectionLabel(String section) {
        switch (section) {
            case "listening":
                return "听力";
            case "reading":
                return "阅读";
            case "translation":
                return "翻译";
            case "writing":
                return "写作";
            default:
                return section;
        }
    }

    private String mapExamTypeToCode(String display) {
        if (ExamTypeManager.EXAM_TYPE_CET4.equals(display)) return "CET4";
        if (ExamTypeManager.EXAM_TYPE_CET6.equals(display)) return "CET6";
        if (ExamTypeManager.EXAM_TYPE_POSTGRADUATE.equals(display)) return "POSTGRAD";
        return display;
    }
}
