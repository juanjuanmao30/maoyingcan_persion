package com.example.mybighomework;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.example.mybighomework.adapter.ChatMessageAdapter;
import com.example.mybighomework.api.DeepSeekApiService;
import com.example.mybighomework.model.ChatMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * DeepSeek AI 聊天界面
 * 提供与 DeepSeek 大模型的对话功能
 * 
 * 功能：
 * 1. AI 对话 - 与 DeepSeek 进行智能对话
 * 2. 英语学习助手 - 可用于翻译、语法纠错、作文批改等
 * 3. 学习建议 - 获取个性化学习建议
 * 4. 问答解惑 - 解答英语学习相关问题
 */
public class DeepSeekChatActivity extends AppCompatActivity {
    
    private static final String TAG = "DeepSeekChatActivity";
    private static final String PREF_NAME = "deepseek_config";
    private static final String KEY_API_KEY = "api_key";
    
    // UI 组件
    private RecyclerView rvMessages;
    private EditText etInput;
    private ImageButton btnSend, btnBack, btnSettings;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    
    // 适配器和数据
    private ChatMessageAdapter adapter;
    private List<ChatMessage> messageList;
    
    // DeepSeek API 服务
    private DeepSeekApiService apiService;
    
    // 主线程 Handler
    private Handler mainHandler;
    
    // 当前 AI 回复的消息（用于流式更新）
    private ChatMessage currentAiMessage;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deepseek_chat);
        
        initViews();
        initData();
        setupListeners();
        
        // 显示欢迎消息
        showWelcomeMessage();
    }
    
    /**
     * 初始化视图
     */
    private void initViews() {
        rvMessages = findViewById(R.id.rv_messages);
        etInput = findViewById(R.id.et_input);
        btnSend = findViewById(R.id.btn_send);
        btnBack = findViewById(R.id.btn_back);
        btnSettings = findViewById(R.id.btn_settings);
        progressBar = findViewById(R.id.progress_bar);
        tvEmpty = findViewById(R.id.tv_empty);
        
        // 设置 RecyclerView
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        rvMessages.setLayoutManager(layoutManager);
    }
    
    /**
     * 初始化数据
     */
    private void initData() {
        // 初始化消息列表
        messageList = new ArrayList<>();
        adapter = new ChatMessageAdapter(this, messageList);
        rvMessages.setAdapter(adapter);
        
        // 初始化 Handler
        mainHandler = new Handler(Looper.getMainLooper());
        
        // 获取 API Key
        String apiKey = getApiKey();
        if (TextUtils.isEmpty(apiKey)) {
            showApiKeyDialog();
        } else {
            apiService = new DeepSeekApiService(apiKey);
        }
    }
    
    /**
     * 设置监听器
     */
    private void setupListeners() {
        // 返回按钮
        btnBack.setOnClickListener(v -> finish());
        
        // 设置按钮
        btnSettings.setOnClickListener(v -> showApiKeyDialog());
        
        // 发送按钮
        btnSend.setOnClickListener(v -> sendMessage());
        
        // 输入框回车发送
        etInput.setOnEditorActionListener((v, actionId, event) -> {
            sendMessage();
            return true;
        });
    }
    
    /**
     * 显示欢迎消息
     */
    private void showWelcomeMessage() {
        String welcomeText = "👋 你好！我是你的英语学习 AI 助手。\n\n" +
                "我可以帮你：\n" +
                "• 翻译英文句子或文章\n" +
                "• 纠正语法错误\n" +
                "• 批改英语作文\n" +
                "• 解释词汇用法\n" +
                "• 提供学习建议\n" +
                "• 解答英语相关问题\n\n" +
                "请问有什么可以帮到你的吗？";
        
        ChatMessage welcomeMessage = new ChatMessage(
                ChatMessage.TYPE_RECEIVED,
                welcomeText,
                System.currentTimeMillis()
        );
        
        messageList.add(welcomeMessage);
        adapter.notifyItemInserted(messageList.size() - 1);
        updateEmptyView();
    }
    
    /**
     * 发送消息
     */
    private void sendMessage() {
        String input = etInput.getText().toString().trim();
        
        if (TextUtils.isEmpty(input)) {
            Toast.makeText(this, "请输入消息", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (apiService == null) {
            Toast.makeText(this, "请先配置 API Key", Toast.LENGTH_SHORT).show();
            showApiKeyDialog();
            return;
        }
        
        // 清空输入框
        etInput.setText("");
        
        // 添加用户消息
        ChatMessage userMessage = new ChatMessage(
                ChatMessage.TYPE_SENT,
                input,
                System.currentTimeMillis()
        );
        messageList.add(userMessage);
        adapter.notifyItemInserted(messageList.size() - 1);
        rvMessages.smoothScrollToPosition(messageList.size() - 1);
        updateEmptyView();
        
        // 显示加载状态
        showLoading(true);
        
        // 构建消息历史
        List<DeepSeekApiService.ChatMessage> apiMessages = buildApiMessages();
        
        // 发送请求（使用流式输出）
        apiService.chatStream(apiMessages, new DeepSeekApiService.StreamCallback() {
            @Override
            public void onChunk(String chunk) {
                mainHandler.post(() -> {
                    if (currentAiMessage == null) {
                        // 创建新的 AI 消息
                        currentAiMessage = new ChatMessage(
                                ChatMessage.TYPE_RECEIVED,
                                chunk,
                                System.currentTimeMillis()
                        );
                        messageList.add(currentAiMessage);
                        adapter.notifyItemInserted(messageList.size() - 1);
                        rvMessages.smoothScrollToPosition(messageList.size() - 1);
                    } else {
                        // 追加内容到现有消息
                        currentAiMessage.setContent(currentAiMessage.getContent() + chunk);
                        adapter.notifyItemChanged(messageList.size() - 1);
                        rvMessages.smoothScrollToPosition(messageList.size() - 1);
                    }
                    updateEmptyView();
                });
            }
            
            @Override
            public void onComplete() {
                mainHandler.post(() -> {
                    showLoading(false);
                    currentAiMessage = null;
                });
            }
            
            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    showLoading(false);
                    currentAiMessage = null;
                    Toast.makeText(DeepSeekChatActivity.this, 
                            "发送失败: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
    
    /**
     * 构建 API 消息列表
     */
    private List<DeepSeekApiService.ChatMessage> buildApiMessages() {
        List<DeepSeekApiService.ChatMessage> apiMessages = new ArrayList<>();
        
        // 添加系统提示（定义 AI 角色）
        String systemPrompt = "你是一个专业的英语学习助手，擅长帮助学生提高英语水平。" +
                "你可以进行翻译、语法纠错、作文批改、词汇解释等。" +
                "请用简洁、友好的方式回答问题。";
        apiMessages.add(new DeepSeekApiService.ChatMessage("system", systemPrompt));
        
        // 添加历史消息（最近10条）
        int startIndex = Math.max(0, messageList.size() - 10);
        for (int i = startIndex; i < messageList.size(); i++) {
            ChatMessage msg = messageList.get(i);
            String role = msg.getType() == ChatMessage.TYPE_SENT ? "user" : "assistant";
            apiMessages.add(new DeepSeekApiService.ChatMessage(role, msg.getContent()));
        }
        
        return apiMessages;
    }
    
    /**
     * 显示/隐藏加载状态
     */
    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnSend.setEnabled(!show);
        etInput.setEnabled(!show);
    }
    
    /**
     * 更新空状态视图
     */
    private void updateEmptyView() {
        tvEmpty.setVisibility(messageList.isEmpty() ? View.VISIBLE : View.GONE);
    }
    
    /**
     * 显示 API Key 配置对话框
     */
    private void showApiKeyDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("配置 DeepSeek API Key");
        
        final EditText input = new EditText(this);
        input.setHint("请输入 API Key");
        input.setText(getApiKey());
        input.setPadding(50, 20, 50, 20);
        builder.setView(input);
        
        builder.setPositiveButton("确定", (dialog, which) -> {
            String apiKey = input.getText().toString().trim();
            if (!TextUtils.isEmpty(apiKey)) {
                saveApiKey(apiKey);
                if (apiService == null) {
                    apiService = new DeepSeekApiService(apiKey);
                } else {
                    apiService.setApiKey(apiKey);
                }
                Toast.makeText(this, "API Key 已保存", Toast.LENGTH_SHORT).show();
            }
        });
        
        builder.setNegativeButton("取消", null);
        
        builder.setNeutralButton("如何获取？", (dialog, which) -> {
            Toast.makeText(this, "请访问 https://platform.deepseek.com 注册并获取 API Key", 
                    Toast.LENGTH_LONG).show();
        });
        
        builder.show();
    }
    
    /**
     * 获取 API Key
     */
    private String getApiKey() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_API_KEY, "");
    }
    
    /**
     * 保存 API Key
     */
    private void saveApiKey(String apiKey) {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_API_KEY, apiKey).apply();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (apiService != null) {
            apiService.shutdown();
        }
    }
}

