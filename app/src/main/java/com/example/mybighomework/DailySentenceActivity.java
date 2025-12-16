package com.example.mybighomework;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mybighomework.database.entity.DailySentenceEntity;
import com.example.mybighomework.repository.DailySentenceRepository;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DailySentenceActivity extends AppCompatActivity {

    private ImageView ivBack, ivShare;
    private TextView tvDate, tvEnglishSentence, tvChineseTranslation, tvViewAllHistory;
    private Button btnPlayAudio, btnFavorite, btnPractice;
    private LinearLayout llVocabularyList;
    private RecyclerView rvHistory;

    // 发音
    private TextToSpeech tts;
    private boolean ttsReady = false;

    // 数据仓库
    private DailySentenceRepository repository;
    private Handler mainHandler;
    
    // 当前句子数据
    private DailySentenceEntity currentSentence;
    private List<DailySentenceEntity> historyList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daily_sentence);

        // 初始化
        repository = new DailySentenceRepository(this);
        mainHandler = new Handler(Looper.getMainLooper());
        historyList = new ArrayList<>();
        
        initViews();
        setupClickListeners();
        initTTS();
        
        // 初始化示例数据
        initializeSampleData();
        
        // 加载数据
        loadTodaySentence();
        loadHistoryData();
    }

    private void initTTS() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(Locale.US);
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED;
            } else {
                ttsReady = false;
            }
            if (!ttsReady) {
                Toast.makeText(this, "设备暂不支持语音发音", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        ivShare = findViewById(R.id.iv_share);
        tvDate = findViewById(R.id.tv_date);
        tvEnglishSentence = findViewById(R.id.tv_english_sentence);
        tvChineseTranslation = findViewById(R.id.tv_chinese_translation);
        tvViewAllHistory = findViewById(R.id.tv_view_all_history);
        btnPlayAudio = findViewById(R.id.btn_play_audio);
        btnFavorite = findViewById(R.id.btn_favorite);
        btnPractice = findViewById(R.id.btn_practice);
        llVocabularyList = findViewById(R.id.ll_vocabulary_list);
        rvHistory = findViewById(R.id.rv_history);
        
        // 设置RecyclerView
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
    }
    
    /**
     * 初始化示例数据
     */
    private void initializeSampleData() {
        repository.initializeSampleData(() -> {
            // 数据初始化完成
        });
    }

    private void setupClickListeners() {
        // 返回按钮
        ivBack.setOnClickListener(v -> finish());

        // 分享按钮
        ivShare.setOnClickListener(v -> shareSentence());

        // 播放音频按钮
        btnPlayAudio.setOnClickListener(v -> playAudio());

        // 收藏按钮
        btnFavorite.setOnClickListener(v -> toggleFavorite());

        // 练习按钮
        btnPractice.setOnClickListener(v -> startPractice());

        // 查看全部历史记录
        tvViewAllHistory.setOnClickListener(v -> viewAllHistory());
    }

    /**
     * 加载今日句子
     */
    private void loadTodaySentence() {
        // 设置当前日期
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy年MM月dd日 EEEE", Locale.CHINESE);
        tvDate.setText(dateFormat.format(calendar.getTime()));

        // 从数据库加载今日句子
        repository.getTodaySentence(sentence -> {
            currentSentence = sentence;
            mainHandler.post(() -> {
                displayCurrentSentence();
            });
        });
    }
    
    /**
     * 显示当前句子
     */
    private void displayCurrentSentence() {
        if (currentSentence == null) return;
        
        // 显示句子内容
        tvEnglishSentence.setText(currentSentence.getEnglishText());
        tvChineseTranslation.setText(currentSentence.getChineseText());
        
        // 更新收藏按钮状态
        updateFavoriteButton(currentSentence.isFavorited());
        
        // 显示词汇解析
        displayVocabulary();
    }
    
    /**
     * 加载历史记录
     */
    private void loadHistoryData() {
        repository.getRecentSentences(5, sentences -> {
            historyList.clear();
            historyList.addAll(sentences);
            mainHandler.post(() -> {
                updateHistoryRecyclerView();
            });
        });
    }
    
    /**
     * 更新历史记录RecyclerView
     */
    private void updateHistoryRecyclerView() {
        DailySentenceHistoryAdapter adapter = new DailySentenceHistoryAdapter(convertToLegacyFormat(historyList));
        rvHistory.setAdapter(adapter);
    }
    
    /**
     * 转换为旧格式（用于适配器）
     */
    private List<DailySentence> convertToLegacyFormat(List<DailySentenceEntity> entities) {
        List<DailySentence> result = new ArrayList<>();
        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat outputFormat = new SimpleDateFormat("yyyy年MM月dd日", Locale.CHINESE);
        
        for (DailySentenceEntity entity : entities) {
            try {
                String formattedDate = entity.getDate();
                try {
                    formattedDate = outputFormat.format(inputFormat.parse(entity.getDate()));
                } catch (Exception e) {
                    // 保持原格式
                }
                
                DailySentence sentence = new DailySentence(
                    entity.getEnglishText(),
                    entity.getChineseText(),
                    entity.getAuthor(),
                    formattedDate
                );
                result.add(sentence);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return result;
    }

    /**
     * 显示词汇解析
     */
    private void displayVocabulary() {
        llVocabularyList.removeAllViews();
        
        if (currentSentence == null || currentSentence.getVocabularyJson() == null) {
            return;
        }
        
        try {
            JSONArray vocabArray = new JSONArray(currentSentence.getVocabularyJson());
            for (int i = 0; i < vocabArray.length(); i++) {
                JSONObject vocabObj = vocabArray.getJSONObject(i);
                String word = vocabObj.getString("word");
                String meaning = vocabObj.getString("meaning");
                
                View vocabView = getLayoutInflater().inflate(R.layout.item_vocabulary, llVocabularyList, false);
                TextView tvWord = vocabView.findViewById(R.id.tv_word);
                TextView tvMeaning = vocabView.findViewById(R.id.tv_meaning);
                
                tvWord.setText(word);
                tvMeaning.setText(meaning);
                
                llVocabularyList.addView(vocabView);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 分享句子
     */
    private void shareSentence() {
        if (currentSentence == null) return;
        
        String shareText = currentSentence.getEnglishText() + "\n\n" + 
                          currentSentence.getChineseText() + "\n\n" +
                          "—— " + currentSentence.getAuthor();
        
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "每日一句分享");
        
        startActivity(Intent.createChooser(shareIntent, "分享到"));
    }

    private void playAudio() {
        if (currentSentence == null) {
            Toast.makeText(this, "暂无句子可播放", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!ttsReady || tts == null) {
            Toast.makeText(this, "设备暂不支持语音发音", Toast.LENGTH_SHORT).show();
            return;
        }

        String toSpeak = currentSentence.getEnglishText();
        btnPlayAudio.setText("播放中...");
        btnPlayAudio.setEnabled(false);

        tts.speak(toSpeak, TextToSpeech.QUEUE_FLUSH, null, "daily_sentence_play");

        // 简单恢复按钮状态，生产可监听 UtteranceProgressListener
        btnPlayAudio.postDelayed(() -> {
            btnPlayAudio.setText("播放");
            btnPlayAudio.setEnabled(true);
        }, 2000);
    }

    /**
     * 切换收藏状态
     */
    private void toggleFavorite() {
        if (currentSentence == null) return;
        
        boolean newFavoriteStatus = !currentSentence.isFavorited();
        
        repository.toggleFavorite(currentSentence.getId(), newFavoriteStatus, () -> {
            currentSentence.setFavorited(newFavoriteStatus);
            mainHandler.post(() -> {
                updateFavoriteButton(newFavoriteStatus);
                String message = newFavoriteStatus ? "已添加到收藏" : "已取消收藏";
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            });
        });
    }
    
    /**
     * 更新收藏按钮状态
     */
    private void updateFavoriteButton(boolean isFavorited) {
        if (isFavorited) {
            btnFavorite.setText("已收藏");
        } else {
            btnFavorite.setText("收藏");
        }
    }

    /**
     * 开始练习
     */
    private void startPractice() {
        if (currentSentence == null) return;
        
        // 标记为已学习
        repository.markAsLearned(currentSentence.getId(), () -> {
            currentSentence.setHasLearned(true);
        });
        
        Toast.makeText(this, "练习功能开发中", Toast.LENGTH_SHORT).show();
        
        // TODO: 可以跳转到练习界面
        // Intent intent = new Intent(this, SentencePracticeActivity.class);
        // intent.putExtra("sentenceId", currentSentence.getId());
        // startActivity(intent);
    }

    /**
     * 查看全部历史记录
     */
    private void viewAllHistory() {
        Toast.makeText(this, "查看全部历史记录", Toast.LENGTH_SHORT).show();
        
        // TODO: 可以跳转到历史记录详情页面
        // Intent intent = new Intent(this, SentenceHistoryActivity.class);
        // startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}