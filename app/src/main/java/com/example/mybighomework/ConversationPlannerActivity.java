package com.example.mybighomework;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.ViewGroup;
import android.widget.TextView;

import com.example.mybighomework.profile.ProfileStorage;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 全屏版对话式规划页，使用与 BottomSheet 相同的逻辑，但放在 Activity 中。
 */
public class ConversationPlannerActivity extends AppCompatActivity {

    private RecyclerView rvChat;
    private EditText etInput;
    private Button btnSend;

    private int stepIndex = 0;
    private final List<Question> steps = new ArrayList<>();
    private final Map<String, String> answers = new LinkedHashMap<>();
    private final List<ChatMessage> messages = new ArrayList<>();
    private ChatAdapter adapter;
    private boolean introShown = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conversation_chat);

        rvChat = findViewById(R.id.rv_chat);
        etInput = findViewById(R.id.et_input);
        btnSend = findViewById(R.id.btn_send);

        adapter = new ChatAdapter(messages);
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        rvChat.setAdapter(adapter);

        setupSteps();
        showBotQuestion();

        btnSend.setOnClickListener(v -> {
            String input = etInput.getText() != null ? etInput.getText().toString().trim() : "";
            if (TextUtils.isEmpty(input)) return;
            addMessage(new ChatMessage(input, false));
            etInput.setText("");
            Question current = stepIndex < steps.size() ? steps.get(stepIndex) : null;
            saveAnswer(input);
            respondToAnswer(current, input);
            stepIndex++;
            if (stepIndex < steps.size()) {
                showBotQuestion();
            } else {
                addMessage(new ChatMessage("我来综合你的回答，生成本周/今日计划...", true));
                finishAndGenerate();
            }
        });
    }

    private void setupSteps() {
        steps.clear();
        steps.add(new Question("听力感知", "简单描述：很弱/一般/不错，或最近分数", new String[]{"很弱，需要强化", "一般，想提速做题"}));
        steps.add(new Question("翻译感知", "简单描述翻译/阅读理解情况", new String[]{"翻译薄弱", "翻译一般，长难句吃力"}));
        steps.add(new Question("写作感知", "写作/小作文/大作文水平和痛点", new String[]{"写作很弱", "模板多但表达生硬"}));
        steps.add(new Question("词汇/口语", "词汇量和口语意愿，如：词汇3k，想加口语；或 留空", new String[]{"词汇少，想背词", "想加口语跟读"}));
        steps.add(new Question("每日/每周可用时间", "如：每日60 每周5 晚上", new String[]{"每日60 每周5 晚上", "每日45 每周6 早上"}));
        steps.add(new Question("考试日期", "请输入考试日期：yyyy-MM-dd，如 2025-06-15", new String[]{"2025-06-15", "2025-12-20"}));
        steps.add(new Question("偏好", "真题优先/错题复盘/模拟/口语等需求", new String[]{"真题优先+错题复盘", "加入口语+模拟考试"}));
    }

    private void showBotQuestion() {
        if (stepIndex < 0 || stepIndex >= steps.size()) return;
        Question q = steps.get(stepIndex);
        String bubble = "(" + (stepIndex + 1) + "/" + steps.size() + ") " + q.title + "\n" + q.hint;
        if (!introShown) {
            addMessage(new ChatMessage("我先快速感受一下你的状态，边听边想怎么排计划。", true));
            introShown = true;
        }
        addMessage(new ChatMessage(bubble, true));
        if (q.quickOptions.length > 0) {
            addMessage(new ChatMessage("可选: " + TextUtils.join(" / ", q.quickOptions), true));
        }
    }

    private void addMessage(ChatMessage msg) {
        messages.add(msg);
        adapter.notifyItemInserted(messages.size() - 1);
        rvChat.scrollToPosition(messages.size() - 1);
    }

    private void saveAnswer(String text) {
        if (stepIndex < 0 || stepIndex >= steps.size()) return;
        Question q = steps.get(stepIndex);
        if (!TextUtils.isEmpty(text)) {
            answers.put(q.title, text);
        }
    }

    private void respondToAnswer(Question q, String input) {
        if (q == null) return;
        String title = q.title;
        if (title.contains("听力") && !TextUtils.isEmpty(input)) {
            addMessage(new ChatMessage("收到你的听力感知，我这边记为听力优先，后面练习会多给一点。", true));
        } else if (title.contains("翻译") && !TextUtils.isEmpty(input)) {
            addMessage(new ChatMessage("翻译/长难句情况已记，等下给你补长难句拆解训练。", true));
        } else if (title.contains("写作") && !TextUtils.isEmpty(input)) {
            addMessage(new ChatMessage("写作痛点收到，会加入小作文/大作文专项和点评节奏。", true));
        } else if (title.contains("每日/每周") && !TextUtils.isEmpty(input)) {
            addMessage(new ChatMessage("时间预算收到，我会按思维曲线分摊到每天，不会超出你能坚持的量。", true));
        } else if (title.contains("考试日期") && !TextUtils.isEmpty(input)) {
            addMessage(new ChatMessage("考试日期记下啦，越临近我会让练习强度平滑上升。", true));
        } else if (title.contains("偏好") && !TextUtils.isEmpty(input)) {
            addMessage(new ChatMessage("偏好收到，真题/错题/模拟/口语我会按需穿插，保持节奏感。", true));
        } else {
            addMessage(new ChatMessage("好嘞，继续聊。", true));
        }
    }

    private void finishAndGenerate() {
        com.example.mybighomework.UserProfile profile = buildProfile();
        if (!TextUtils.isEmpty(profile.getExamDate())) {
            persistExamDate(profile.getExamDate());
        }
        addMessage(new ChatMessage("分析完毕：我会结合你的弱项、时间预算和考试倒计时，用一条平滑的思维曲线排出本周+今日清单。", true));
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        new ProfileStorage(this).save(profile, now);
        new StudyPlanActivityHelper(this).applyGeneratedPlan(profile);
        Toast.makeText(this, "已生成个性化计划并更新今日任务", Toast.LENGTH_LONG).show();
        finish();
    }

    private void persistExamDate(String examDate) {
        // 存到首页可读取的偏好，便于展示倒计时/考试信息
        getSharedPreferences("exam_info", MODE_PRIVATE)
                .edit()
                .putString("exam_date", examDate)
                .apply();
    }

    private com.example.mybighomework.UserProfile buildProfile() {
        com.example.mybighomework.UserProfile profile = new com.example.mybighomework.UserProfile();

        String listen = answers.getOrDefault("听力感知", "");
        String trans = answers.getOrDefault("翻译感知", "");
        String writing = answers.getOrDefault("写作感知", "");
        String vocab = answers.getOrDefault("词汇/口语", "");
        ensureLists(profile);

        profile.setWeakSkills(parseSkills(listen + " " + trans + " " + writing, "弱项"));
        profile.setStrongSkills(parseSkills(listen + " " + trans + " " + writing, "强项"));
        // 简单规则：含“弱”判弱项
        if (listen.contains("弱")) profile.getWeakSkills().add("听力");
        if (trans.contains("弱")) profile.getWeakSkills().add("翻译");
        if (writing.contains("弱")) profile.getWeakSkills().add("写作");
        if (vocab.contains("词汇")) profile.getWeakSkills().add("词汇");
        if (vocab.contains("口语")) profile.getWeakSkills().add("口语");

        String time = answers.getOrDefault("每日/每周可用时间", "");
        int daily = extractNumber(time, 60);
        int days = extractDays(time, 5);
        profile.setDailyMinutes(daily);
        profile.setDaysPerWeek(days);

        profile.setExamDate(answers.getOrDefault("考试日期", ""));
        profile.setPreference(answers.getOrDefault("偏好", ""));
        profile.setWritingSample(answers.getOrDefault("写作/翻译文本(可选)", ""));
        return profile;
    }

    private void ensureLists(com.example.mybighomework.UserProfile profile) {
        if (profile.getWeakSkills() == null) profile.setWeakSkills(new ArrayList<>());
        if (profile.getStrongSkills() == null) profile.setStrongSkills(new ArrayList<>());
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

    static class ChatMessage {
        final String text;
        final boolean isBot;
        ChatMessage(String text, boolean isBot) {
            this.text = text;
            this.isBot = isBot;
        }
    }

    static class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int TYPE_BOT = 0;
        private static final int TYPE_USER = 1;
        private final List<ChatMessage> data;

        ChatAdapter(List<ChatMessage> data) {
            this.data = data;
        }

        @Override
        public int getItemViewType(int position) {
            return data.get(position).isBot ? TYPE_BOT : TYPE_USER;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == TYPE_BOT) {
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_received, parent, false);
            } else {
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_sent, parent, false);
            }
            return new ChatViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            ChatMessage msg = data.get(position);
            ((ChatViewHolder) holder).bind(msg.text);
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        static class ChatViewHolder extends RecyclerView.ViewHolder {
            final TextView tv;
            ChatViewHolder(@NonNull View itemView) {
                super(itemView);
                tv = itemView.findViewById(R.id.tv_message);
            }
            void bind(String text) {
                tv.setText(text);
            }
        }
    }
}
