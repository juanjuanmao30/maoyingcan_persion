package com.example.mybighomework;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;

import java.util.ArrayList;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.mybighomework.adapter.TranslationHistoryAdapter;
import com.example.mybighomework.database.AppDatabase;
import com.example.mybighomework.database.dao.TranslationHistoryDao;
import com.example.mybighomework.database.entity.TranslationHistoryEntity;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.example.mybighomework.utils.ExamTypeManager;
// ML Kit/download conditions removed; using MlTranslationService abstraction
import com.google.mlkit.nl.translate.TranslateLanguage;

import java.util.List;

/**
 * 文本输入翻译Activity
 */
public class TextTranslationActivity extends AppCompatActivity {

    private static final String TAG = "TextTranslation";
    private static final int REQUEST_RECORD_AUDIO_PERMISSION = 200;

    // UI组件
    private ImageButton btnBack, btnSwitchLanguage, btnClearInput, btnClearHistory, btnCopyResult;
    private TextView tvSourceLanguage, tvTargetLanguage, tvEmptyHistory, tvTranslationResult;
    private TextView tvScoreTitle, tvScoreValue, tvScoreExplain, tvRewriteTitle, tvRewriteText;
    private EditText etInputText;
    private Button btnTranslate;
    private Button btnGenerateTopic;
    private CardView cardTranslationResult;
    private RecyclerView rvHistory;
    private FloatingActionButton fabVoiceInput;
    private ProgressBar progressBar;

    // 数据相关
    private TranslationHistoryDao historyDao;
    private TranslationHistoryAdapter historyAdapter;

    // ML Kit 翻译器（通过适配层实现）
    private com.example.mybighomework.ml.MlTranslationService translatorService;
    private String sourceLanguage = TranslateLanguage.ENGLISH;
    private String targetLanguage = TranslateLanguage.CHINESE;
    private boolean isModelDownloading = false;

    // 语音识别
    private SpeechRecognizer speechRecognizer;
    private boolean isListening = false;
    private ActivityResultLauncher<Intent> voiceRecognitionLauncher;
    private boolean writingMode = false;
            private final String[] cetWriting = new String[]{
                "Directions: For this part, you are allowed 30 minutes to write an essay on the topic of Keeping a Positive Attitude. You should write at least 120 words but no more than 180 words.",
                "Directions: Write an essay titled On Campus Reading. You should write at least 120 words but no more than 180 words.",
                "Directions: Write an essay on The Impact of Short Videos on Students. 120-180 words."
            };
            private final String[] cetTranslation = new String[]{
                "将下列句子翻译成英文：\"中国的共享单车近年来发展迅速。\"",
                "将下列句子翻译成英文：\"长城不仅是军事防御工程，也是文化象征。\""
            };
            private final String[] ieltsWriting = new String[]{
                "IELTS Task 2: Some people think governments should invest more in public transport rather than building more roads. To what extent do you agree or disagree? 250 words.",
                "IELTS Task 2: University students should pay the full cost of their education. Do you agree or disagree? 250 words."
            };
            private final String[] toeflWriting = new String[]{
                "TOEFL Independent Writing: Do you agree or disagree with the following statement? Television has destroyed communication among friends and family. Use specific reasons and examples to support your opinion. (300 words)",
                "TOEFL Integrated Writing: Summarize the points made in the lecture about renewable energy incentives and explain how they cast doubt on the points made in the reading passage."
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_text_translation);

        writingMode = getIntent().getBooleanExtra("mode_writing", false);

        // 初始化翻译服务（根据设备自动选择 GMS / HMS / No-op）
        translatorService = com.example.mybighomework.ml.MlServiceFactory.create(this, sourceLanguage, targetLanguage);
        if (translatorService instanceof com.example.mybighomework.ml.NoOpMlTranslationService) {
            Toast.makeText(this, "当前设备缺少翻译服务，翻译功能受限", Toast.LENGTH_LONG).show();
        }

        // 设置全屏显示，让内容延伸到状态栏
        getWindow().getDecorView().setSystemUiVisibility(
                android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                        android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        );
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);

        initViews();
        initActivityResultLauncher();
        initDatabase();
        initTranslator();
        setupClickListeners();
        loadHistory();

        // 启动模型下载（若实现可用）
        downloadTranslationModel();
    }

    private void initActivityResultLauncher() {
        voiceRecognitionLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        Intent data = result.getData();
                        if (data != null) {
                            ArrayList<String> results = data.getStringArrayListExtra(
                                    RecognizerIntent.EXTRA_RESULTS);
                            if (results != null && !results.isEmpty()) {
                                String recognizedText = results.get(0);
                                etInputText.setText(recognizedText);
                                performTranslation();
                            }
                        }
                    }
                }
        );
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        btnSwitchLanguage = findViewById(R.id.btn_switch_language);
        btnClearInput = findViewById(R.id.btn_clear_input);
        btnClearHistory = findViewById(R.id.btn_clear_history);
        btnCopyResult = findViewById(R.id.btn_copy_result);
        tvSourceLanguage = findViewById(R.id.tv_source_language);
        tvTargetLanguage = findViewById(R.id.tv_target_language);
        tvEmptyHistory = findViewById(R.id.tv_empty_history);
        tvTranslationResult = findViewById(R.id.tv_translation_result);
        tvScoreTitle = findViewById(R.id.tv_score_title);
        tvScoreValue = findViewById(R.id.tv_score_value);
        tvScoreExplain = findViewById(R.id.tv_score_explain);
        tvRewriteTitle = findViewById(R.id.tv_rewrite_title);
        tvRewriteText = findViewById(R.id.tv_rewrite_text);
        etInputText = findViewById(R.id.et_input_text);
        btnTranslate = findViewById(R.id.btn_translate);
        btnGenerateTopic = findViewById(R.id.btn_generate_topic);
        cardTranslationResult = findViewById(R.id.card_translation_result);
        rvHistory = findViewById(R.id.rv_history);
        fabVoiceInput = findViewById(R.id.fab_voice_input);
        progressBar = findViewById(R.id.progress_bar);

        if (writingMode) {
            etInputText.setHint("粘贴作文/翻译段落，我帮你评分点评");
            if (tvScoreTitle != null) tvScoreTitle.setText("AI 评分 · 写作/翻译");
            View tools = findViewById(R.id.ll_writing_tools);
            if (tools != null) tools.setVisibility(View.VISIBLE);
        }

        // 设置历史记录RecyclerView
        historyAdapter = new TranslationHistoryAdapter();
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(historyAdapter);

        updateLanguageDisplay();
    }

    private void initDatabase() {
        AppDatabase database = AppDatabase.getInstance(this);
        historyDao = database.translationHistoryDao();
    }

    private void initTranslator() {
        downloadTranslationModel();
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnSwitchLanguage.setOnClickListener(v -> switchLanguage());

        btnClearInput.setOnClickListener(v -> {
            etInputText.setText("");
            cardTranslationResult.setVisibility(View.GONE);
        });

        btnTranslate.setOnClickListener(v -> performTranslation());

        if (btnGenerateTopic != null) {
            btnGenerateTopic.setOnClickListener(v -> fillRandomTopic());
        }

        btnCopyResult.setOnClickListener(v -> copyTranslationResult());

        btnClearHistory.setOnClickListener(v -> showClearHistoryDialog());

        fabVoiceInput.setOnClickListener(v -> requestVoiceInput());

        // 历史记录点击事件
        historyAdapter.setOnItemClickListener(history -> {
            etInputText.setText(history.getSourceText());
            tvTranslationResult.setText(history.getTranslatedText());
            cardTranslationResult.setVisibility(View.VISIBLE);
        });
    }

    private void downloadTranslationModel() {
        if (isModelDownloading) return;

        if (translatorService == null) {
            Toast.makeText(this, "翻译服务不可用", Toast.LENGTH_LONG).show();
            return;
        }
        if (translatorService instanceof com.example.mybighomework.ml.NoOpMlTranslationService) {
            Toast.makeText(this, "设备缺少翻译服务，无法完成翻译", Toast.LENGTH_LONG).show();
            return;
        }

        isModelDownloading = true;
        showProgress(true);

        translatorService.downloadModelIfNeeded(new com.example.mybighomework.ml.MlTranslationService.VoidCallback() {
            @Override
            public void onSuccess() {
                isModelDownloading = false;
                runOnUiThread(() -> {
                    showProgress(false);
                    Log.d(TAG, "翻译模型下载成功");
                    Toast.makeText(TextTranslationActivity.this, "翻译模型准备完成", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onFailure(Exception e) {
                isModelDownloading = false;
                runOnUiThread(() -> {
                    showProgress(false);
                    Log.e(TAG, "翻译模型下载失败", e);
                    Toast.makeText(TextTranslationActivity.this, "翻译模型下载失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void performTranslation() {
        final String inputText = etInputText.getText().toString().trim();
        if (inputText.isEmpty()) {
            Toast.makeText(this, "请输入要翻译的文本", Toast.LENGTH_SHORT).show();
            return;
        }

        if (translatorService == null) {
            Toast.makeText(this, "翻译服务不可用", Toast.LENGTH_LONG).show();
            return;
        }

        showProgress(true);

        translatorService.translate(inputText, new com.example.mybighomework.ml.MlTranslationService.TranslationCallback() {
            @Override
            public void onSuccess(String translatedText) {
                runOnUiThread(() -> {
                    showProgress(false);
                    displayTranslationResult(translatedText);
                    saveToHistory(inputText, translatedText);
                });
            }

            @Override
            public void onFailure(Exception e) {
                runOnUiThread(() -> {
                    showProgress(false);
                    Log.e(TAG, "翻译失败", e);
                    Toast.makeText(TextTranslationActivity.this, "翻译失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void showProgress(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    private void switchLanguage() {
        // 交换源语言和目标语言
        String temp = sourceLanguage;
        sourceLanguage = targetLanguage;
        targetLanguage = temp;

        updateLanguageDisplay();

        // 重建翻译服务以匹配新语言方向
        if (translatorService != null) {
            try {
                translatorService.close();
            } catch (Exception e) {
                Log.w(TAG, "关闭旧翻译服务失败", e);
            }
        }
        translatorService = com.example.mybighomework.ml.MlServiceFactory.create(this, sourceLanguage, targetLanguage);

        // 重新下载/校验模型
        downloadTranslationModel();

        // 如果输入框有内容，自动重新翻译
        if (!TextUtils.isEmpty(etInputText.getText())) {
            performTranslation();
        }
    }

    private void updateLanguageDisplay() {
        tvSourceLanguage.setText(getLanguageDisplayName(sourceLanguage));
        tvTargetLanguage.setText(getLanguageDisplayName(targetLanguage));
    }

    private String getLanguageDisplayName(String languageCode) {
        if (TranslateLanguage.ENGLISH.equals(languageCode)) {
            return "英文";
        } else if (TranslateLanguage.CHINESE.equals(languageCode)) {
            return "中文";
        } else {
            return languageCode;
        }
    }

    private void displayTranslationResult(String translatedText) {
        tvTranslationResult.setText(translatedText);
        cardTranslationResult.setVisibility(View.VISIBLE);
        showAgentScore(etInputText.getText().toString().trim(), translatedText);
        showRewriteSuggestion(etInputText.getText().toString().trim(), translatedText);
    }

    private void saveToHistory(String sourceText, String translatedText) {
        new Thread(() -> {
            try {
                TranslationHistoryEntity history = new TranslationHistoryEntity(
                        sourceText, translatedText, sourceLanguage, targetLanguage);
                historyDao.insert(history);

                runOnUiThread(this::loadHistory);
            } catch (Exception e) {
                Log.e(TAG, "保存历史记录失败", e);
            }
        }).start();
    }

    private void loadHistory() {
        new Thread(() -> {
            try {
                List<TranslationHistoryEntity> historyList = historyDao.getRecent(50);
                runOnUiThread(() -> {
                    historyAdapter.setHistoryList(historyList);
                    tvEmptyHistory.setVisibility(historyList.isEmpty() ? View.VISIBLE : View.GONE);
                    rvHistory.setVisibility(historyList.isEmpty() ? View.GONE : View.VISIBLE);
                });
            } catch (Exception e) {
                Log.e(TAG, "加载历史记录失败", e);
            }
        }).start();
    }

    private void showAgentScore(String sourceText, String translatedText) {
        if (tvScoreValue == null || tvScoreExplain == null) return;
        if (TextUtils.isEmpty(sourceText)) {
            tvScoreValue.setText("--/100");
            tvScoreExplain.setText("写点内容，我来给出得分与改进建议。");
            return;
        }

        int lengthScore = Math.min(40, sourceText.length() / 6 + 20);
        boolean hasPunct = sourceText.contains("。") || sourceText.contains("，") || sourceText.contains(".") || sourceText.contains(",");
        int cohesionScore = hasPunct ? 20 : 10;
        int clarityScore = translatedText.isEmpty() ? 10 : Math.min(30, translatedText.length() / 8 + 10);
        int bonus = writingMode ? 5 : 0;

        int raw = lengthScore + cohesionScore + clarityScore + bonus;
        int score = clamp(raw, 55, 98);

        StringBuilder advice = new StringBuilder();
        advice.append("整体给到 ").append(score).append(" 分。 ");
        if (!hasPunct) advice.append("多用标点分句，提升可读性。 ");
        if (sourceText.length() < 80) advice.append("篇幅偏短，可再扩展论证。 ");
        if (translatedText.length() < sourceText.length() * 0.5) advice.append("译文略薄弱，补足信息量。 ");
        advice.append("建议：刻意练习长难句重写，结尾收束观点。");

        tvScoreValue.setText(score + "/100");
        tvScoreExplain.setText(advice.toString());
    }

    private void showRewriteSuggestion(String sourceText, String translatedText) {
        if (tvRewriteText == null || tvRewriteTitle == null) return;
        if (TextUtils.isEmpty(sourceText)) {
            tvRewriteText.setText("输入内容后，将自动给出改写范例。");
            return;
        }
        // 更接近真实批改：生成更正式的句式并给结构提示
        String rewrite = sourceText
            .replaceAll("(?i)I think", "In my view")
            .replaceAll("(?i)very", "highly")
            .replaceAll("(?i)good", "effective")
            .replaceAll("(?i)important", "crucial")
            .replaceAll("(?i)people", "individuals")
            + "\n\n段落结构建议：\n1) 开头：改写题目+立场。\n2) 主体1：论点+例证/数据。\n3) 主体2：对立面简述并反驳。\n4) 结尾：重申立场+行动呼吁。";
        tvRewriteText.setText(rewrite);
    }

    private void fillRandomTopic() {
        String examType = ExamTypeManager.getInstance(this).getCurrentExamType();
        String topic = pickByExam(examType);
        etInputText.setText(topic);
        etInputText.setSelection(topic.length());
        Toast.makeText(this, "已填入" + examType + "题型，可直接写作并获取改写/评分", Toast.LENGTH_SHORT).show();
    }

    private String pickByExam(String examType) {
        String[] bank;
        if (examType != null && examType.contains("四")) bank = cetWriting;
        else if (examType != null && examType.contains("六")) bank = cetWriting;
        else if (examType != null && examType.toLowerCase().contains("ielts")) bank = ieltsWriting;
        else if (examType != null && examType.toLowerCase().contains("toefl")) bank = toeflWriting;
        else bank = cetWriting;
        if (bank.length == 0) return "Directions: Write an essay on a recent campus issue. 150 words.";
        int idx = (int) (Math.random() * bank.length);
        return bank[idx];
    }

    private int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }

    private void copyTranslationResult() {
        String translatedText = tvTranslationResult.getText().toString();
        if (!TextUtils.isEmpty(translatedText)) {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("translation", translatedText);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, "已复制到剪贴板", Toast.LENGTH_SHORT).show();
        }
    }

    private void showClearHistoryDialog() {
        new AlertDialog.Builder(this)
                .setTitle("清空历史记录")
                .setMessage("确定要清空所有翻译历史记录吗？")
                .setPositiveButton("确定", (dialog, which) -> clearHistory())
                .setNegativeButton("取消", null)
                .show();
    }

    private void clearHistory() {
        new Thread(() -> {
            try {
                historyDao.deleteAll();
                runOnUiThread(() -> {
                    loadHistory();
                    Toast.makeText(TextTranslationActivity.this,
                            "历史记录已清空", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                Log.e(TAG, "清空历史记录失败", e);
            }
        }).start();
    }

    private void requestVoiceInput() {
        // 检查录音权限
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_RECORD_AUDIO_PERMISSION);
        } else {
            startVoiceRecognition();
        }
    }

    private void startVoiceRecognition() {
        if (isListening) {
            stopVoiceRecognition();
            return;
        }

        // 优先使用内置 SpeechRecognizer
        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
                speechRecognizer.setRecognitionListener(new RecognitionListener() {
                    @Override
                    public void onReadyForSpeech(Bundle params) {
                        isListening = true;
                        runOnUiThread(() -> {
                            Toast.makeText(TextTranslationActivity.this,
                                    "请开始说话...", Toast.LENGTH_SHORT).show();
                            fabVoiceInput.setImageResource(R.drawable.ic_mic_recording);
                        });
                    }

                    @Override
                    public void onBeginningOfSpeech() {
                        Log.d(TAG, "开始说话");
                    }

                    @Override
                    public void onRmsChanged(float rmsdB) {
                        // 音量变化，忽略即可
                    }

                    @Override
                    public void onBufferReceived(byte[] buffer) {
                        // 不处理缓冲
                    }

                    @Override
                    public void onEndOfSpeech() {
                        Log.d(TAG, "结束说话");
                    }

                    @Override
                    public void onError(int error) {
                        isListening = false;
                        runOnUiThread(() -> {
                            fabVoiceInput.setImageResource(R.drawable.ic_mic);
                            String errorMessage = getErrorMessage(error);
                            Toast.makeText(TextTranslationActivity.this,
                                    errorMessage, Toast.LENGTH_SHORT).show();
                        });
                    }

                    @Override
                    public void onResults(Bundle results) {
                        isListening = false;
                        ArrayList<String> matches = results.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION);
                        if (matches != null && !matches.isEmpty()) {
                            String recognizedText = matches.get(0);
                            runOnUiThread(() -> {
                                fabVoiceInput.setImageResource(R.drawable.ic_mic);
                                etInputText.setText(recognizedText);
                                performTranslation();
                            });
                        }
                    }

                    @Override
                    public void onPartialResults(Bundle partialResults) {
                        // 可选：处理部分结果
                    }

                    @Override
                    public void onEvent(int eventType, Bundle params) {
                        // 不处理事件
                    }
                });
            }

            // 设置识别参数
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            String languageCode = TranslateLanguage.ENGLISH.equals(sourceLanguage)
                    ? "en-US" : "zh-CN";
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageCode);
            intent.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, languageCode);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);

            speechRecognizer.startListening(intent);
            return; // 成功启动
        } catch (Exception e) {
            Log.e(TAG, "SpeechRecognizer 启动失败，尝试外部语音识别", e);
            speechRecognizer = null;
            Toast.makeText(this, "设备语音输入不可用，试试手动输入", Toast.LENGTH_SHORT).show();
        }

        // 备用方案：使用外部语音识别（Activity Result）
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            String languageCode = TranslateLanguage.ENGLISH.equals(sourceLanguage)
                    ? "en-US" : "zh-CN";
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode);
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "请开始说话...");
            voiceRecognitionLauncher.launch(intent);
            return;
        } catch (Exception e) {
            Log.e(TAG, "外部语音识别失败", e);
        }

        // 如果都失败
        Toast.makeText(this, "您的设备不支持语音识别功能", Toast.LENGTH_LONG).show();
    }

    private void stopVoiceRecognition() {
        if (speechRecognizer != null && isListening) {
            speechRecognizer.stopListening();
            isListening = false;
            fabVoiceInput.setImageResource(R.drawable.ic_mic);
        }
    }

    private String getErrorMessage(int errorCode) {
        switch (errorCode) {
            case SpeechRecognizer.ERROR_AUDIO:
                return "音频错误";
            case SpeechRecognizer.ERROR_CLIENT:
                return "客户端错误";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                return "权限不足";
            case SpeechRecognizer.ERROR_NETWORK:
                return "网络错误";
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                return "网络超时";
            case SpeechRecognizer.ERROR_NO_MATCH:
                return "没有识别到语音，请重试";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                return "识别服务忙";
            case SpeechRecognizer.ERROR_SERVER:
                return "服务器错误";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                return "没有语音输入";
            default:
                return "识别失败，请重试";
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                          @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECORD_AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 权限授予后，启动语音识别
                startVoiceRecognition();
            } else {
                Toast.makeText(this, "需要录音权限才能使用语音输入", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (translatorService != null) {
            try {
                translatorService.close();
            } catch (Exception e) {
                Log.w(TAG, "Error closing translatorService", e);
            }
            translatorService = null;
        }
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 暂停时停止语音识别
        stopVoiceRecognition();
    }

    
}

