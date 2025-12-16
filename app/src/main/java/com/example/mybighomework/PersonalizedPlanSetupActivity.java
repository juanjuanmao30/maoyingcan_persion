package com.example.mybighomework;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.mybighomework.StudyPlan;
import com.example.mybighomework.repository.StudyPlanRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple UI to collect user preferences and generate a plan (locally for now).
 */
public class PersonalizedPlanSetupActivity extends AppCompatActivity {

    private CheckBox cbListening, cbReading, cbWriting, cbVocab, cbSpeaking;
    private EditText etDailyMinutes;
    private Spinner spinnerDaysPerWeek;
    private Button btnGenerate;

    private StudyPlanRepository studyPlanRepository;
    private com.example.mybighomework.ai.DoubaoAiPlanner doubaoAiPlanner;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_personalized_plan_setup);

        cbListening = findViewById(R.id.cb_listening);
        cbReading = findViewById(R.id.cb_reading);
        cbWriting = findViewById(R.id.cb_writing);
        cbVocab = findViewById(R.id.cb_vocabulary);
        cbSpeaking = findViewById(R.id.cb_speaking);
        etDailyMinutes = findViewById(R.id.et_daily_minutes);
        spinnerDaysPerWeek = findViewById(R.id.spinner_days_per_week);
        btnGenerate = findViewById(R.id.btn_generate_plan);

        studyPlanRepository = new StudyPlanRepository(getApplication());
        doubaoAiPlanner = new com.example.mybighomework.ai.DoubaoAiPlanner(this);

        ArrayAdapter<Integer> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new Integer[]{3,4,5,6,7});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDaysPerWeek.setAdapter(adapter);

        btnGenerate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                generatePlan();
            }
        });
    }

    private void generatePlan(){
        int minutes = 30;
        try{
            String s = etDailyMinutes.getText().toString().trim();
            if(!s.isEmpty()) minutes = Integer.parseInt(s);
        }catch (Exception ignored){ }

        int days = (Integer) spinnerDaysPerWeek.getSelectedItem();

        List<String> areas = new ArrayList<>();
        if(cbListening.isChecked()) areas.add("听力");
        if(cbReading.isChecked()) areas.add("阅读");
        if(cbWriting.isChecked()) areas.add("写作");
        if(cbVocab.isChecked()) areas.add("词汇");
        if(cbSpeaking.isChecked()) areas.add("口语");

        if(areas.isEmpty()){
            Toast.makeText(this, "请选择至少一项薄弱项", Toast.LENGTH_SHORT).show();
            return;
        }

        // 如果豆包已配置，则优先调用远端生成；否则使用本地启发式生成
        final List<String> finalAreas = areas;
        final int finalMinutes = minutes;
        final int finalDays = days;

        if (doubaoAiPlanner.isConfigured()) {
            android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
            pd.setMessage("正在请求智能生成，请稍候...");
            pd.setCancelable(false);
            pd.show();

            doubaoAiPlanner.generatePlan(areas, minutes, days, new com.example.mybighomework.ai.AiPlanner.Callback() {
                @Override
                public void onSuccess(List<StudyPlan> plans) {
                    pd.dismiss();
                    showPreviewAndSave(plans, finalMinutes, finalDays);
                }

                @Override
                public void onError(Exception e) {
                    pd.dismiss();
                    e.printStackTrace();
                    Toast.makeText(PersonalizedPlanSetupActivity.this, "智能生成失败，已使用本地方案作为回退。", Toast.LENGTH_LONG).show();
                    // 回退到本地启发式生成
                    localGenerateAndSave(finalAreas, finalMinutes, finalDays);
                }
            });
        } else {
            // 未配置，直接本地生成并保存
            localGenerateAndSave(finalAreas, finalMinutes, finalDays);
        }
    }
    private void localGenerateAndSave(List<String> areas, int minutes, int days){
        int perDayMinutes = Math.max(10, minutes / Math.max(1, areas.size()));
        for(String area : areas){
            String title = area + " 强化";
            String description = "每日安排 " + perDayMinutes + " 分钟练习 " + area;
            String durationStr = perDayMinutes + " 分钟";

            StudyPlan plan = new StudyPlan(title, area, description, "", durationStr, "中");
            plan.setActiveToday(true);
            plan.setPlannedMinutesPerSession(perDayMinutes);
            plan.setDaysPerWeek(days);

            studyPlanRepository.addStudyPlanAsync(plan, new StudyPlanRepository.OnPlanSavedListener() {
                @Override
                public void onPlanSaved(long id) { }

                @Override
                public void onError(Exception e) { e.printStackTrace(); }
            });
        }
        // 设置今天的总体目标为用户输入的分钟数（用于进度合并）
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
        String today = sdf.format(new java.util.Date());
        android.content.SharedPreferences sp = getSharedPreferences("daily_study", MODE_PRIVATE);
        sp.edit().putLong("daily_target_" + today, minutes).apply();

        Toast.makeText(this, "计划已生成并添加到学习计划，今日任务将显示对应内容。", Toast.LENGTH_LONG).show();
        finish();
    }

    private void showPreviewAndSave(List<StudyPlan> plans, int minutes, int days){
        if (plans == null || plans.isEmpty()){
            Toast.makeText(this, "未生成有效计划，已取消。", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (StudyPlan p : plans){
            sb.append("• ").append(p.getTitle()).append(" — ").append(p.getDuration()).append("\n");
        }

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("智能生成计划预览")
                .setMessage(sb.toString())
                .setPositiveButton("确认并保存", (dialog, which) -> {
                    // 保存所有计划
                    for (StudyPlan p : plans){
                        // 如果返回中没有指定每次分钟或每周天数，使用请求时的值作为默认
                        if (p.getPlannedMinutesPerSession() <= 0) p.setPlannedMinutesPerSession(minutes);
                        if (p.getDaysPerWeek() <= 0) p.setDaysPerWeek(days);

                        studyPlanRepository.addStudyPlanAsync(p, new StudyPlanRepository.OnPlanSavedListener() {
                            @Override
                            public void onPlanSaved(long id) {
                                // no-op
                            }

                            @Override
                            public void onError(Exception e) {
                                e.printStackTrace();
                            }
                        });
                    }
                    // 保存当天总体目标
                    java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault());
                    String today = sdf.format(new java.util.Date());
                    android.content.SharedPreferences sp = getSharedPreferences("daily_study", MODE_PRIVATE);
                    sp.edit().putLong("daily_target_" + today, minutes).apply();

                    Toast.makeText(this, "智能计划已保存到学习计划。", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
