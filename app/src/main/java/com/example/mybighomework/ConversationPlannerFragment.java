package com.example.mybighomework;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * 对话式规划的简单底部面板：按步骤收集信息并保存到 SharedPreferences。
 * 目前仅做本地规则引导，后续可替换为 LLM。
 */
public class ConversationPlannerFragment extends BottomSheetDialogFragment {

    private TextView tvQuestion;
    private TextView tvHint;
    private TextView tvSummary;
    private EditText etAnswer;
    private LinearLayout layoutQuickOptions;
    private Button btnNext;
    private Button btnGenerate;
    private Button btnReset;

    private int stepIndex = 0;
    private final List<Question> steps = new ArrayList<>();
    private final Map<String, String> answers = new LinkedHashMap<>();

    public interface OnProfileConfirmed {
        void onProfileSaved(com.example.mybighomework.UserProfile profile, String updated);
    }

    private OnProfileConfirmed callback;

    public static void show(@NonNull FragmentManager fm) {
        ConversationPlannerFragment f = new ConversationPlannerFragment();
        f.show(fm, "conversation_planner");
    }

    public void setCallback(OnProfileConfirmed cb) {
        this.callback = cb;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_conversation_planner, container, false);
        tvQuestion = view.findViewById(R.id.tv_question);
        tvHint = view.findViewById(R.id.tv_hint);
        tvSummary = view.findViewById(R.id.tv_summary);
        etAnswer = view.findViewById(R.id.et_answer);
        layoutQuickOptions = view.findViewById(R.id.layout_quick_options);
        btnNext = view.findViewById(R.id.btn_next);
        btnGenerate = view.findViewById(R.id.btn_generate);
        btnReset = view.findViewById(R.id.btn_reset);

        setupSteps();
        bindStep();
        updateSummary();

        btnNext.setOnClickListener(v -> {
            saveCurrentAnswer();
            stepIndex = Math.min(stepIndex + 1, steps.size() - 1);
            bindStep();
            updateSummary();
        });

        btnGenerate.setOnClickListener(v -> {
            saveCurrentAnswer();
            com.example.mybighomework.UserProfile profile = buildProfile();
            String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            persistProfile(profile, now);
            if (callback != null) {
                callback.onProfileSaved(profile, now);
            }
            updateSummary();
            dismiss();
        });

        btnReset.setOnClickListener(v -> {
            answers.clear();
            stepIndex = 0;
            bindStep();
            updateSummary();
        });

        return view;
    }

    private void setupSteps() {
        steps.clear();
        steps.add(new Question("目标与考试", "目标分/目标考试（四级/六级/考研）与考试日期，如：550分，六级，2025-06-15", new String[]{"六级 520 2025-06-15", "四级 500 2025-12-15", "考研 70% 2025-12-20"}));
        steps.add(new Question("弱项/强项", "输入弱项和强项，如：弱项 听力/翻译，强项 阅读", new String[]{"弱项 听力/翻译，强项 阅读", "弱项 写作，强项 词汇"}));
        steps.add(new Question("每日/每周可用时间", "例如：每日 60 分钟，每周 5 天，偏好 晚上", new String[]{"每日60 每周5 晚上", "每日45 每周6 早上"}));
        steps.add(new Question("写作/翻译文本(可选)", "可粘贴最近一段作文或翻译，便于生成针对性任务", new String[]{}));
        steps.add(new Question("偏好", "是否要真题优先/错题复盘/模拟考试/口语加入", new String[]{"真题优先+错题复盘", "加入口语+模拟考试"}));
    }

    private void bindStep() {
        if (stepIndex < 0 || stepIndex >= steps.size()) return;
        Question q = steps.get(stepIndex);
        tvQuestion.setText((stepIndex + 1) + "/" + steps.size() + " " + q.title);
        tvHint.setText(q.hint);
        etAnswer.setText(answers.getOrDefault(q.title, ""));
        renderQuickOptions(q.quickOptions);
        btnNext.setEnabled(stepIndex < steps.size() - 1);
    }

    private void renderQuickOptions(String[] options) {
        layoutQuickOptions.removeAllViews();
        Context ctx = getContext();
        if (ctx == null) return;
        for (String opt : options) {
            Button b = new Button(ctx);
            b.setAllCaps(false);
            b.setText(opt);
            b.setTextSize(13f);
            b.setPadding(24, 12, 24, 12);
            b.setBackgroundResource(R.drawable.bg_button_purple_outline);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(12);
            b.setLayoutParams(lp);
            b.setOnClickListener(v -> etAnswer.setText(opt));
            layoutQuickOptions.addView(b);
        }
    }

    private void saveCurrentAnswer() {
        if (stepIndex < 0 || stepIndex >= steps.size()) return;
        String text = etAnswer.getText() != null ? etAnswer.getText().toString().trim() : "";
        Question q = steps.get(stepIndex);
        if (!TextUtils.isEmpty(text)) {
            answers.put(q.title, text);
        }
    }

    private void updateSummary() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : answers.entrySet()) {
            sb.append("• ").append(e.getKey()).append(": ").append(e.getValue()).append("\n");
        }
        if (sb.length() == 0) {
            sb.append("尚未收集信息");
        }
        tvSummary.setText(sb.toString());
    }

    private com.example.mybighomework.UserProfile buildProfile() {
        com.example.mybighomework.UserProfile p = new com.example.mybighomework.UserProfile();
        String goal = answers.getOrDefault("目标与考试", "");
        if (!goal.isEmpty()) {
            p.setGoalExam(goal);
            p.setGoalScore(goal);
            p.setExamDate(goal);
        }
        String ws = answers.getOrDefault("弱项/强项", "");
        p.setWeakSkills(parseSkills(ws, "弱项"));
        p.setStrongSkills(parseSkills(ws, "强项"));

        String time = answers.getOrDefault("每日/每周可用时间", "");
        int daily = extractNumber(time, 60);
        int days = extractDays(time, 5);
        p.setDailyMinutes(daily);
        p.setDaysPerWeek(days);

        p.setWritingSample(answers.getOrDefault("写作/翻译文本(可选)", ""));
        p.setPreference(answers.getOrDefault("偏好", ""));
        return p;
    }

    private List<String> parseSkills(String text, String marker) {
        List<String> res = new ArrayList<>();
        if (text == null) return res;
        String[] parts = text.split("，|,|；|;");
        for (String part : parts) {
            if (part.contains(marker)) {
                String cleaned = part.replace(marker, "").replace(":", "").trim();
                if (!cleaned.isEmpty()) {
                    for (String s : cleaned.split("/|,|，| |；|;")) {
                        if (!s.trim().isEmpty()) res.add(s.trim());
                    }
                }
            }
        }
        return res;
    }

    private int extractNumber(String text, int defaultVal) {
        if (text == null) return defaultVal;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(text);
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); } catch (Exception ignored) {}
        }
        return defaultVal;
    }

    private int extractDays(String text, int defaultVal) {
        if (text == null) return defaultVal;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("每周\\s*(\\d+)").matcher(text);
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); } catch (Exception ignored) {}
        }
        return defaultVal;
    }

    private void persistProfile(com.example.mybighomework.UserProfile profile, String now) {
        Context ctx = getContext();
        if (ctx == null) return;
        new com.example.mybighomework.profile.ProfileStorage(ctx).save(profile, now);
    }

    static class Question {
        final String title;
        final String hint;
        final String[] quickOptions;
        Question(String title, String hint, String[] quickOptions) {
            this.title = title;
            this.hint = hint;
            this.quickOptions = quickOptions;
        }
    }
}
