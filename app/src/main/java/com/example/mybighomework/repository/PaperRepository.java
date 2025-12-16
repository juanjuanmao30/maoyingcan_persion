package com.example.mybighomework.repository;

import android.content.Context;
import android.content.res.AssetManager;
import android.text.TextUtils;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 题库加载与查询工具，基于 assets/papers_demo.json 的 demo 数据。
 * 支持按考试类型、paperId、section 过滤，并提供最小判分能力（客观题）。
 */
public class PaperRepository {

    private static final String DEMO_FILE = "papers_demo.json";
    private static PaperRepository instance;

    private final Context appContext;
    private List<Paper> cachedPapers = new ArrayList<>();

    private PaperRepository(Context context) {
        this.appContext = context.getApplicationContext();
        loadFromAssetsIfNeeded();
    }

    public static synchronized PaperRepository getInstance(Context context) {
        if (instance == null) {
            instance = new PaperRepository(context);
        }
        return instance;
    }

    private void loadFromAssetsIfNeeded() {
        if (!cachedPapers.isEmpty()) return;
        String json = readAssetText(DEMO_FILE);
        if (TextUtils.isEmpty(json)) {
            // fallback 内置最小 demo，避免缺文件导致空指针
            json = getFallbackJson();
        }
        try {
            Gson gson = new Gson();
            Type type = new TypeToken<PaperList>() {}.getType();
            PaperList data = gson.fromJson(json, type);
            if (data != null && data.papers != null) {
                cachedPapers = data.papers;
            }
        } catch (Exception e) {
            e.printStackTrace();
            cachedPapers = new ArrayList<>();
        }
    }

    private String readAssetText(String name) {
        AssetManager am = appContext.getAssets();
        try (InputStream is = am.open(name);
             BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (IOException e) {
            return null;
        }
    }

    public List<Paper> getPapersByExamType(String examType) {
        loadFromAssetsIfNeeded();
        if (TextUtils.isEmpty(examType)) return cachedPapers;
        List<Paper> result = new ArrayList<>();
        for (Paper p : cachedPapers) {
            if (examType.equalsIgnoreCase(p.examType)) {
                result.add(p);
            }
        }
        sortByYearDesc(result);
        return result;
    }

    public Paper getPaperById(String paperId) {
        loadFromAssetsIfNeeded();
        if (TextUtils.isEmpty(paperId)) return null;
        for (Paper p : cachedPapers) {
            if (paperId.equalsIgnoreCase(p.paperId)) return p;
        }
        return null;
    }

    public List<Paper> getPapersByExamAndSection(String examType, String section) {
        List<Paper> target = getPapersByExamType(examType);
        List<Paper> filtered = new ArrayList<>();
        for (Paper p : target) {
            if (hasSection(p, section)) {
                filtered.add(p);
            }
        }
        return filtered;
    }

    public List<Section> getSectionsForPaper(String paperId, String sectionFilter) {
        Paper p = getPaperById(paperId);
        if (p == null || p.sections == null) return new ArrayList<>();
        if (TextUtils.isEmpty(sectionFilter)) return p.sections;
        List<Section> result = new ArrayList<>();
        for (Section s : p.sections) {
            if (sectionFilter.equalsIgnoreCase(s.section)) {
                result.add(s);
            }
        }
        return result;
    }

    public float judgeObjective(Question q, List<String> userAnswer) {
        if (q == null) return 0f;
        if (userAnswer == null) return 0f;
        if (q.options == null || q.options.isEmpty()) return 0f; // 主观题不判分
        List<String> correct = extractAnswers(q.answer);
        if (correct.isEmpty()) return 0f;
        if (correct.size() == 1) {
            return correct.get(0).equalsIgnoreCase(userAnswer.get(0)) ? q.points : 0f;
        }
        // 多选需集合完全一致
        if (userAnswer.size() != correct.size()) return 0f;
        Map<String, Integer> map = new HashMap<>();
        for (String c : correct) map.put(c, map.getOrDefault(c, 0) + 1);
        for (String u : userAnswer) {
            if (!map.containsKey(u)) return 0f;
            map.put(u, map.get(u) - 1);
        }
        for (int v : map.values()) {
            if (v != 0) return 0f;
        }
        return q.points;
    }

    public List<String> extractAnswers(JsonElement answer) {
        List<String> result = new ArrayList<>();
        if (answer == null) return result;
        try {
            if (answer.isJsonArray()) {
                for (JsonElement e : answer.getAsJsonArray()) {
                    result.add(e.getAsString());
                }
            } else if (answer.isJsonPrimitive()) {
                result.add(answer.getAsString());
            } else {
                result.add(answer.toString());
            }
        } catch (Exception e) {
            // ignore
        }
        return result;
    }

    private boolean hasSection(Paper paper, String section) {
        if (paper == null || paper.sections == null) return false;
        for (Section s : paper.sections) {
            if (section.equalsIgnoreCase(s.section)) return true;
        }
        return false;
    }

    private void sortByYearDesc(List<Paper> list) {
        Collections.sort(list, new Comparator<Paper>() {
            @Override
            public int compare(Paper o1, Paper o2) {
                return safe(o2.year).compareTo(safe(o1.year));
            }

            private String safe(String s) {
                return s == null ? "" : s;
            }
        });
    }

    private String getFallbackJson() {
        return "{\n  \"papers\": []\n}";
    }

    // 数据模型
    public static class PaperList {
        public List<Paper> papers;
    }

    public static class Paper {
        public String examType;
        public String year;
        public String paperId;
        public String title;
        public List<Section> sections;
    }

    public static class Section {
        public String section;
        public List<Question> questions;
    }

    public static class Question {
        public String questionId;
        public String type;
        public String content;
        public List<String> options;
        public JsonElement answer;
        public String analysis;
        public float points;
        public String audioUrl;
        public Integer durationSec;
        public String sample;
        public List<String> tags;
    }
}
