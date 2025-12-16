package com.example.mybighomework;

import androidx.camera.core.ExperimentalGetImage;

import com.example.mybighomework.TranslationOverlayView;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.media.Image;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;


import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import com.google.mlkit.nl.translate.TranslateLanguage;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class CameraTranslationActivity extends AppCompatActivity {

    private static final String TAG = "CameraTranslation";
    private static final int REQUEST_CAMERA_PERMISSION = 100;
    // 注意：REQUEST_IMAGE_PICK常量已被Activity Result API取代，不再需要

    // UI组件
    private PreviewView previewView;
    private ImageButton btnBack, btnFlash, btnCapture, btnSelectImage, btnSwitchLanguage;
    private TextView tvSourceLanguage, tvProcessing;
    private ProgressBar progressBar;

    // 拍照结果相关组件
    private FrameLayout photoResultContainer;
    private TranslationOverlayView translationOverlayView;
    private com.google.android.material.floatingactionbutton.FloatingActionButton fabResetZoom, fabRetake, fabClosePhoto;

    // 旧的翻译结果组件（保留用于兼容）
    private androidx.cardview.widget.CardView cardTranslationResult;
    private TextView tvOriginalText, tvTranslatedText;
    private Button btnCopyResult, btnSaveResult;

    // CameraX 组件
    private ImageCapture imageCapture;
    private Camera camera;
    private ExecutorService cameraExecutor;

    // ML Kit / translation service 组件
    private TextRecognizer textRecognizer;
    private com.example.mybighomework.ml.MlTranslationService translatorService;
    private boolean translationAvailable = true;


    // OCR结果存储
    private com.google.mlkit.vision.text.Text lastOcrResult;

    // 注意：translatedTextResult已被移除，因为合成图片已经包含翻译文字

    // Activity Result API for selecting images from gallery
    private ActivityResultLauncher<Intent> selectImageLauncher;

    // 状态变量
    private boolean isFlashOn = false;
    private boolean isModelDownloading = false;
    private boolean isAlbumMode = false; // 是否为相册选择模式
    private String sourceLanguage = TranslateLanguage.CHINESE;
    private String targetLanguage = TranslateLanguage.ENGLISH;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_camera_translation);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 初始化相机执行器
        cameraExecutor = Executors.newSingleThreadExecutor();

        // 初始化视图
        initViews();

        // 设置点击监听器
        setupClickListeners();

        // 初始化ML Kit
        initMLKit();

        // 初始化Activity Result API
        initializeActivityResultLauncher();

        // 检查相机权限并启动相机
        if (checkCameraPermission()) {
            startCamera();
        } else {
            requestCameraPermission();
        }
    }

    private void initializeActivityResultLauncher() {
        selectImageLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            Uri imageUri = result.getData().getData();
                            if (imageUri != null) {
                                processSelectedImage(imageUri);
                            }
                        }
                    }
                });
    }

    // 这个方法已被删除，initMLKit应该只初始化ML Kit组件

    private void initViews() {
        previewView = findViewById(R.id.previewView);
        btnBack = findViewById(R.id.btnBack);
        btnFlash = findViewById(R.id.btnFlash);
        btnCapture = findViewById(R.id.btnCapture);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        btnSwitchLanguage = findViewById(R.id.btnSwitchLanguage);
        tvSourceLanguage = findViewById(R.id.tvSourceLanguage);
        tvProcessing = findViewById(R.id.tvProcessing);
        progressBar = findViewById(R.id.progressBar);

        // 拍照结果相关组件
        photoResultContainer = findViewById(R.id.photoResultContainer);
        translationOverlayView = findViewById(R.id.translationOverlayView);
        fabResetZoom = findViewById(R.id.fabResetZoom);
        fabRetake = findViewById(R.id.fabRetake);
        fabClosePhoto = findViewById(R.id.fabClosePhoto);

        // 旧的翻译结果组件（保留用于相册选择）
        cardTranslationResult = findViewById(R.id.cardTranslationResult);
        tvOriginalText = findViewById(R.id.tvOriginalText);
        tvTranslatedText = findViewById(R.id.tvTranslatedText);
        btnCopyResult = findViewById(R.id.btnCopyResult);
        btnSaveResult = findViewById(R.id.btnSaveResult);

        // 更新语言显示
        if (tvSourceLanguage != null) {
            updateLanguageDisplay();
        }
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> finish());

        btnFlash.setOnClickListener(v -> toggleFlash());

        btnCapture.setOnClickListener(v -> takePhoto());

        btnSelectImage.setOnClickListener(v -> selectImageFromGallery());

        btnSwitchLanguage.setOnClickListener(v -> switchLanguage());

        // 拍照结果相关按钮
        if (fabResetZoom != null) {
            fabResetZoom.setOnClickListener(v -> resetZoom());
        }
        if (fabRetake != null) {
            fabRetake.setOnClickListener(v -> retakePhoto());
        }
        if (fabClosePhoto != null) {
            fabClosePhoto.setOnClickListener(v -> closePhotoResult());
        }

        // 翻译结果相关按钮（用于相册选择）
        if (btnCopyResult != null) {
            btnCopyResult.setOnClickListener(v -> copyTranslationResult());
        }
        if (btnSaveResult != null) {
            btnSaveResult.setOnClickListener(v -> saveTranslationResult());
        }
    }

    private void initMLKit() {
        // 初始化中文OCR识别器
        try {
            textRecognizer = TextRecognition.getClient(new ChineseTextRecognizerOptions.Builder().build());
        } catch (Exception e) {
            Log.e(TAG, "初始化OCR失败", e);
            Toast.makeText(this, "设备不支持本地OCR，拍照翻译不可用", Toast.LENGTH_LONG).show();
            translationAvailable = false;
        }

        // 初始化翻译器服务（通过适配层，未来可替换为 HMS 实现）
        translatorService = com.example.mybighomework.ml.MlServiceFactory.create(this, sourceLanguage, targetLanguage);
        if (translatorService instanceof com.example.mybighomework.ml.NoOpMlTranslationService) {
            translationAvailable = false;
            Toast.makeText(this, "设备缺少翻译服务（无GMS/HMS），仅支持提取文字", Toast.LENGTH_LONG).show();
        } else {
            downloadTranslationModel();
        }
    }

    private void downloadTranslationModel() {
        if (isModelDownloading) return;

        if (!translationAvailable) {
            return;
        }

        isModelDownloading = true;
        showProcessing(true);
        if (tvProcessing != null) {
            tvProcessing.setText("正在下载翻译模型...");
        }

        if (translatorService == null) {
            Log.e(TAG, "translatorService is null");
            isModelDownloading = false;
            showProcessing(false);
            Toast.makeText(this, "翻译服务不可用", Toast.LENGTH_LONG).show();
            return;
        }

        translatorService.downloadModelIfNeeded(new com.example.mybighomework.ml.MlTranslationService.VoidCallback() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "翻译模型下载成功");
                isModelDownloading = false;
                runOnUiThread(() -> {
                    showProcessing(false);
                    Toast.makeText(CameraTranslationActivity.this, "翻译模型准备完成", Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "翻译模型下载失败", e);
                isModelDownloading = false;
                runOnUiThread(() -> {
                    showProcessing(false);
                    Toast.makeText(CameraTranslationActivity.this, "翻译模型下载失败，请检查网络连接", Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.CAMERA},
                REQUEST_CAMERA_PERMISSION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                         @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera();
            } else {
                Toast.makeText(this, "需要相机权限才能使用拍照翻译功能", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                // 解绑所有现有用例
                cameraProvider.unbindAll();

                // 预览用例 - 不指定分辨率，让CameraX自动选择最佳分辨率
                Preview preview = new Preview.Builder()
                        .build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // 图像捕获用例 - 同样不指定分辨率，使用和预览相同的自动选择策略
                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .build();

                // 选择后置相机
                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                // 绑定生命周期
                camera = cameraProvider.bindToLifecycle(this, cameraSelector,
                        preview, imageCapture);

                // 设置闪光灯初始状态
                updateFlashButton();

                Log.d(TAG, "相机启动成功，PreviewView尺寸: " + previewView.getWidth() + "x" + previewView.getHeight());

            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "相机启动失败", e);
                Toast.makeText(this, "相机启动失败", Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void toggleFlash() {
        if (camera != null) {
            isFlashOn = !isFlashOn;
            imageCapture.setFlashMode(isFlashOn ?
                    ImageCapture.FLASH_MODE_ON : ImageCapture.FLASH_MODE_OFF);
            updateFlashButton();
        }
    }

    private void updateFlashButton() {
        if (btnFlash == null) return;

        if (isFlashOn) {
            btnFlash.setImageResource(R.drawable.ic_flash_on);
        } else {
            btnFlash.setImageResource(R.drawable.ic_flash_off);
        }
    }

    private void takePhoto() {
        if (imageCapture == null) return;

        // 显示处理状态
        showProcessing(true);
        if (tvProcessing != null) {
            tvProcessing.setText("正在拍照...");
        }

        // 创建临时文件来保存图片
        try {
            java.io.File outputDir = getCacheDir();
            java.io.File outputFile = java.io.File.createTempFile("camera_capture_", ".jpg", outputDir);

            ImageCapture.OutputFileOptions outputFileOptions =
                    new ImageCapture.OutputFileOptions.Builder(outputFile).build();

            imageCapture.takePicture(outputFileOptions, ContextCompat.getMainExecutor(this),
                    new ImageCapture.OnImageSavedCallback() {
                        @Override
                        public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                            showProcessing(false);
                            showPhotoResult(outputFile);
                        }

                        @Override
                        public void onError(@NonNull ImageCaptureException exception) {
                            Log.e(TAG, "拍照保存失败", exception);
                            showProcessing(false);
                            Toast.makeText(CameraTranslationActivity.this,
                                    "拍照失败: " + exception.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });

        } catch (Exception e) {
            Log.e(TAG, "创建临时文件失败", e);
            showProcessing(false);
            Toast.makeText(this, "拍照失败，请重试", Toast.LENGTH_SHORT).show();
        }
    }

    private void processCapturedImageFile(java.io.File imageFile) {
        try {
            Log.d(TAG, "处理拍照图片文件: " + imageFile.getAbsolutePath());

            // 从文件加载Bitmap
            Bitmap bitmap = BitmapFactory.decodeFile(imageFile.getAbsolutePath());

            if (bitmap == null) {
                Log.e(TAG, "Bitmap解码失败，文件可能损坏");
                showProcessing(false);
                Toast.makeText(this, "图片处理失败，请重试", Toast.LENGTH_SHORT).show();
                return;
            }

            Log.d(TAG, "Bitmap解码成功，尺寸: " + bitmap.getWidth() + "x" + bitmap.getHeight());

            // 进行OCR识别
            recognizeText(bitmap);

            // 删除临时文件
            boolean deleted = imageFile.delete();
            Log.d(TAG, "临时文件删除结果: " + deleted);

        } catch (Exception e) {
            Log.e(TAG, "图像处理失败", e);
            showProcessing(false);
            Toast.makeText(this, "图像处理失败，请重试", Toast.LENGTH_SHORT).show();
        }
    }

    @ExperimentalGetImage
    private void processCapturedImage(ImageProxy image) {
        try {
            // 将ImageProxy转换为Bitmap
            Bitmap bitmap = imageProxyToBitmap(image);

            if (bitmap == null) {
                showProcessing(false);
                Toast.makeText(this, "图片处理失败，请重试", Toast.LENGTH_SHORT).show();
                return;
            }

            // 进行OCR识别
            recognizeText(bitmap);

        } catch (Exception e) {
            Log.e(TAG, "图像处理失败", e);
            showProcessing(false);
            Toast.makeText(this, "图像处理失败，请重试", Toast.LENGTH_SHORT).show();
        } finally {
            image.close();
        }
    }

    @ExperimentalGetImage
    private Bitmap imageProxyToBitmap(ImageProxy image) {
        try {
            Image img = image.getImage();
            if (img == null) {
                Log.e(TAG, "Image is null");
                return null;
            }

            // 获取图像平面
            Image.Plane[] planes = img.getPlanes();
            if (planes.length < 3) {
                Log.e(TAG, "Not enough planes in image");
                return null;
            }

            ByteBuffer yBuffer = planes[0].getBuffer();
            ByteBuffer uBuffer = planes[1].getBuffer();
            ByteBuffer vBuffer = planes[2].getBuffer();

            int ySize = yBuffer.remaining();
            int uSize = uBuffer.remaining();
            int vSize = vBuffer.remaining();

            byte[] nv21 = new byte[ySize + uSize + vSize];

            // 复制Y平面
            yBuffer.get(nv21, 0, ySize);

            // 复制VU平面 (NV21格式)
            vBuffer.get(nv21, ySize, vSize);
            uBuffer.get(nv21, ySize + vSize, uSize);

            // 创建YuvImage
            YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21,
                    img.getWidth(), img.getHeight(), null);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Rect rect = new Rect(0, 0, img.getWidth(), img.getHeight());

            // 压缩为JPEG
            boolean compressSuccess = yuvImage.compressToJpeg(rect, 85, out);
            if (!compressSuccess) {
                Log.e(TAG, "Failed to compress YUV image to JPEG");
                return null;
            }

            byte[] imageBytes = out.toByteArray();
            if (imageBytes.length == 0) {
                Log.e(TAG, "Compressed image bytes is empty");
                return null;
            }

            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
            if (bitmap == null) {
                Log.e(TAG, "Failed to decode bitmap from bytes");
                return null;
            }

            // 根据图像旋转角度旋转bitmap
            int rotationDegrees = image.getImageInfo().getRotationDegrees();
            if (rotationDegrees != 0) {
                android.graphics.Matrix matrix = new android.graphics.Matrix();
                matrix.postRotate(rotationDegrees);
                Bitmap rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0,
                        bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                bitmap.recycle(); // 回收原bitmap
                return rotatedBitmap;
            }

            return bitmap;

        } catch (Exception e) {
            Log.e(TAG, "Bitmap conversion failed", e);
            return null;
        }
    }

    private void recognizeText(Bitmap bitmap) {
        if (bitmap == null) {
            Log.e(TAG, "recognizeText: bitmap is null");
            showProcessing(false);
            Toast.makeText(this, "图片无效，请重试", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "开始OCR识别，图片尺寸: " + bitmap.getWidth() + "x" + bitmap.getHeight());

        if (textRecognizer == null) {
            Log.e(TAG, "textRecognizer is null");
            showProcessing(false);
            Toast.makeText(this, "文字识别器未初始化", Toast.LENGTH_SHORT).show();
            return;
        }

        InputImage image = InputImage.fromBitmap(bitmap, 0);

        textRecognizer.process(image)
                .addOnSuccessListener(new OnSuccessListener<Text>() {
                    @Override
                    public void onSuccess(Text result) {
                        String recognizedText = result.getText().trim();
                        Log.d(TAG, "OCR识别成功，识别到的文字: '" + recognizedText + "'");

                        if (!recognizedText.isEmpty()) {
                            // 保存OCR结果以便后续使用位置信息
                            lastOcrResult = result;

                            if (tvProcessing != null) {
                                tvProcessing.setText("正在翻译...");
                            }

                            // 确保在主线程执行翻译
                            runOnUiThread(() -> {
                                try {
                                    translateText(recognizedText);
                                } catch (Exception e) {
                                    Log.e(TAG, "翻译过程中发生异常", e);
                                    showProcessing(false);
                                    Toast.makeText(CameraTranslationActivity.this, 
                                        "翻译失败：" + e.getMessage(), 
                                        Toast.LENGTH_LONG).show();
                                }
                            });
                        } else {
                            Log.w(TAG, "OCR识别成功但未找到文字");
                            showProcessing(false);
                            Toast.makeText(CameraTranslationActivity.this,
                                    "未识别到文字，请重试", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "OCR识别失败", e);
                        showProcessing(false);
                        Toast.makeText(CameraTranslationActivity.this,
                                "文字识别失败: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                })
                .addOnCompleteListener(task -> {
                    // 确保处理状态被正确关闭
                    if (!task.isSuccessful()) {
                        showProcessing(false);
                    }
                });
    }

    private void translateText(String text) {
        if (!translationAvailable) {
            showProcessing(false);
            Toast.makeText(this, "当前设备仅展示识别文字，未提供翻译服务", Toast.LENGTH_SHORT).show();
            showTranslationResult(text, null);
            return;
        }

        if (translatorService == null) {
            showProcessing(false);
            Toast.makeText(this, "翻译服务未初始化", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "开始翻译文字: " + text);

        // 如果是拍照模式且有多个文字块，进行分段翻译；否则使用整体翻译
        if (lastOcrResult != null && photoResultContainer != null &&
            photoResultContainer.getVisibility() == View.VISIBLE &&
            lastOcrResult.getTextBlocks().size() > 1) {
            translateTextBlocks(text);
        } else {
            // 整体翻译（相册模式或拍照模式但文字块较少）
            translatorService.translate(text, new com.example.mybighomework.ml.MlTranslationService.TranslationCallback() {
                @Override
                public void onSuccess(String translatedText) {
                    Log.d(TAG, "翻译成功: " + translatedText);
                    showTranslationResult(text, translatedText);
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "翻译失败", e);
                    showProcessing(false);
                    String errorMessage = "翻译失败";
                    if (e.getMessage() != null) {
                        errorMessage += ": " + e.getMessage();
                    }
                    Toast.makeText(CameraTranslationActivity.this,
                                    errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    /**
     * 分段翻译OCR识别的文字块
     */
    private void translateTextBlocks(String fullText) {
        if (translatorService == null) {
            showProcessing(false);
            Toast.makeText(this, "翻译服务未初始化", Toast.LENGTH_SHORT).show();
            return;
        }

        if (lastOcrResult == null) {
            Log.w(TAG, "translateTextBlocks called but lastOcrResult is null");
            showProcessing(false);
            Toast.makeText(this, "未能获取到OCR结果", Toast.LENGTH_SHORT).show();
            return;
        }

        final List<Text.TextBlock> blocks = lastOcrResult.getTextBlocks();
        if (blocks == null || blocks.isEmpty()) {
            Log.w(TAG, "没有要翻译的文字块");
            showProcessing(false);
            Toast.makeText(this, "未识别到文字块", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "开始分块翻译，块数: " + blocks.size());

        final String[] translations = new String[blocks.size()];
        final int[] completed = {0};

        for (int i = 0; i < blocks.size(); i++) {
            final int index = i;
            final String blockText = blocks.get(i).getText();

            if (blockText == null || blockText.trim().isEmpty()) {
                translations[index] = "";
                completed[0]++;
                if (completed[0] == blocks.size()) {
                    displayBlockTranslations(translations);
                }
                continue;
            }

            translatorService.translate(blockText, new com.example.mybighomework.ml.MlTranslationService.TranslationCallback() {
                @Override
                public void onSuccess(String translatedText) {
                    translations[index] = translatedText;
                    completed[0]++;
                    if (completed[0] == blocks.size()) {
                        displayBlockTranslations(translations);
                    }
                }

                @Override
                public void onFailure(Exception e) {
                    Log.e(TAG, "文字块翻译失败: " + blockText, e);
                    // 使用原文作为 fallback
                    translations[index] = blockText;
                    completed[0]++;
                    if (completed[0] == blocks.size()) {
                        displayBlockTranslations(translations);
                    }
                }
            });
        }
    }

    /**
     * 显示文字块翻译结果
     */
    private void displayBlockTranslations(String[] translations) {
        StringBuilder combinedTranslation = new StringBuilder();
        for (int i = 0; i < translations.length; i++) {
            if (translations[i] != null && !translations[i].trim().isEmpty()) {
                if (combinedTranslation.length() > 0) {
                    combinedTranslation.append("\n");
                }
                combinedTranslation.append(translations[i]);
            }
        }

        showTranslationResult(lastOcrResult.getText(), combinedTranslation.toString());
    }

    /**
     * 显示拍照结果（图片+翻译）
     */
    private void showPhotoResult(java.io.File imageFile) {
        try {
            // 设置为拍照模式
            isAlbumMode = false;

            // 隐藏相机预览
            if (previewView != null) {
                previewView.setVisibility(View.GONE);
            }

            // 显示拍照结果容器
            if (photoResultContainer != null) {
                photoResultContainer.setVisibility(View.VISIBLE);
            }

            // 显示拍照的图片
            if (translationOverlayView != null) {
                Bitmap bitmap = BitmapFactory.decodeFile(imageFile.getAbsolutePath());
                translationOverlayView.setImageBitmap(bitmap);

                // 注意：合成图片已经包含翻译文字，不需要缩放监听器
            }

            // 开始处理图片中的文字
            showProcessing(true);
            if (tvProcessing != null) {
                tvProcessing.setText("正在识别文字...");
            }

            // 异步处理图片（延迟一点，让用户看到完整的图片）
            cameraExecutor.execute(() -> {
                try {
                    Thread.sleep(300); // 给用户300ms的时间欣赏图片
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                runOnUiThread(() -> {
                    if (tvProcessing != null) {
                        tvProcessing.setText("正在识别文字...");
                    }
                    processCapturedImageFile(imageFile);
                });
            });

        } catch (Exception e) {
            Log.e(TAG, "显示拍照结果失败", e);
            showProcessing(false);
            Toast.makeText(this, "显示图片失败", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 显示相册选择结果（图片+翻译）
     */
    private void showAlbumResult(Bitmap bitmap) {
        Log.d(TAG, "showAlbumResult called, bitmap size: " +
              (bitmap != null ? bitmap.getWidth() + "x" + bitmap.getHeight() : "null"));
        try {
            // 设置为相册模式
            isAlbumMode = true;

            // 隐藏相机预览
            if (previewView != null) {
                previewView.setVisibility(View.GONE);
            }

            // 显示拍照结果容器（复用相同的容器）
            if (photoResultContainer != null) {
                photoResultContainer.setVisibility(View.VISIBLE);
            }

            // 显示选择的图片
            if (translationOverlayView != null) {
                translationOverlayView.setImageBitmap(bitmap);

                // 立即开始OCR识别（关键修复）
                Log.d(TAG, "开始相册图片OCR识别");
                showProcessing(true);
                if (tvProcessing != null) {
                    tvProcessing.setText("正在识别文字...");
                }

                // 确保在主线程执行OCR识别
                runOnUiThread(() -> {
                    try {
                        recognizeText(bitmap);
                    } catch (Exception e) {
                        Log.e(TAG, "OCR识别过程中发生异常", e);
                        showProcessing(false);
                        Toast.makeText(CameraTranslationActivity.this, 
                            "文字识别失败：" + e.getMessage(), 
                            Toast.LENGTH_LONG).show();
                    }
                });
            } else {
                Log.e(TAG, "translationOverlayView 为 null");
                showProcessing(false);
                Toast.makeText(this, "无法显示图片", Toast.LENGTH_SHORT).show();
            }

            // 更新重拍按钮为重新选择图片
            updateRetakeButtonForAlbumMode();

            Log.d(TAG, "showAlbumResult completed successfully");

        } catch (Exception e) {
            Log.e(TAG, "显示相册结果失败", e);
            showProcessing(false);
            Toast.makeText(this, "显示图片失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * 重置缩放
     */
    private void resetZoom() {
        if (translationOverlayView != null) {
            translationOverlayView.resetZoom();

            // 注意：合成图片已经包含翻译文字，不需要重新设置翻译结果

            Toast.makeText(this, "已重置缩放", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 重拍照片或重新选择图片
     */
    private void retakePhoto() {
        if (isAlbumMode) {
            // 相册模式：重新选择图片
            selectImageFromGallery();
        } else {
            // 拍照模式：重拍照片
            closePhotoResult();
            // 相机预览应该还在运行，不需要重新启动
        }
    }

    /**
     * 关闭照片结果显示
     */
    private void closePhotoResult() {
        if (photoResultContainer != null) {
            photoResultContainer.setVisibility(View.GONE);
        }
        // 注意：clearTranslations方法已被移除，因为合成图片已经包含翻译文字

        // 清除OCR结果
        lastOcrResult = null;

        // 重置相册模式状态
        isAlbumMode = false;

        // 恢复相机预览
        if (previewView != null) {
            previewView.setVisibility(View.VISIBLE);
        }
    }

    private void showTranslationResult(String originalText, String translatedText) {
        Log.d(TAG, "showTranslationResult called, isAlbumMode: " + isAlbumMode);
        showProcessing(false);

        // 检查是否是拍照模式或相册模式（有OCR结果且图片容器可见）
        if (photoResultContainer != null && photoResultContainer.getVisibility() == View.VISIBLE
            && lastOcrResult != null && translationOverlayView != null) {
            Log.d(TAG, "显示翻译结果在图片上");
            // 拍照模式或相册模式：在图片上直接叠加翻译结果
            translationOverlayView.setTranslationResult(lastOcrResult, translatedText);

            // 不显示弹窗，翻译文字直接显示在图片上
            Toast.makeText(this, "翻译完成，可使用缩放和滚动查看", Toast.LENGTH_SHORT).show();
        } else {
            Log.d(TAG, "显示传统翻译结果弹窗");
            // 传统模式：使用弹窗显示（保留向后兼容）
            String formattedOriginal = formatLongText(originalText);
            String formattedTranslated = formatLongText(translatedText);

            if (tvOriginalText != null) {
                tvOriginalText.setText(formattedOriginal);
            }
            if (tvTranslatedText != null) {
                tvTranslatedText.setText(formattedTranslated);
            }
            if (cardTranslationResult != null) {
                cardTranslationResult.setVisibility(View.VISIBLE);
                cardTranslationResult.post(() -> {
                    if (cardTranslationResult.getVisibility() == View.VISIBLE) {
                        cardTranslationResult.requestFocus();
                    }
                });
            }
        }

    }

    /**
     * 格式化长文本，使其更易读
     */
    private String formatLongText(String text) {
        if (text == null || text.trim().isEmpty()) {
            return text;
        }

        // 如果文本太长，进行智能截断和格式化
        String trimmedText = text.trim();

        // 移除多余的空白字符和换行符
        trimmedText = trimmedText.replaceAll("\\s+", " ");
        trimmedText = trimmedText.replaceAll("\\n+", "\n");

        // 如果文本超过500个字符，进行截断
        final int MAX_LENGTH = 500;
        if (trimmedText.length() > MAX_LENGTH) {
            trimmedText = trimmedText.substring(0, MAX_LENGTH - 3) + "...";
            Log.w(TAG, "文本过长，已截断显示");

            // 在UI线程中显示提示
            runOnUiThread(() -> {
                Toast.makeText(CameraTranslationActivity.this,
                    "文本内容过长，已自动截断显示",
                    Toast.LENGTH_SHORT).show();
            });
        }

        // 在适当位置添加换行，使其更易读
        if (trimmedText.length() > 50) {
            // 在标点符号后添加换行
            trimmedText = trimmedText.replaceAll("([。！？.!?；;])", "$1\n");
            // 在逗号后添加换行，但避免过度换行
            if (trimmedText.split("\n").length < 10) {
                trimmedText = trimmedText.replaceAll("([，,])", "$1\n");
            }
        }

        return trimmedText;
    }

    /**
     * 更新重拍按钮为相册模式样式
     */
    private void updateRetakeButtonForAlbumMode() {
        if (fabRetake != null) {
            // 在相册模式下，更改图标为相册图标
            fabRetake.setImageResource(R.drawable.ic_gallery);
            // 可以考虑添加一个提示，表示这是重新选择图片
            fabRetake.setContentDescription("重新选择图片");
        }
    }

    private void hideTranslationResult() {
        if (cardTranslationResult != null) {
            cardTranslationResult.setVisibility(View.GONE);
        }
    }

    private void copyTranslationResult() {
        String translatedText = null;

        // 检查是否有OCR结果（拍照模式或相册模式）
        if (lastOcrResult != null && !lastOcrResult.getText().trim().isEmpty()) {
            // 在相册/拍照模式下，从OCR结果获取原文（因为翻译文字在图片上）
            translatedText = lastOcrResult.getText().trim();
        }
        // 否则从传统结果窗口获取
        else if (tvTranslatedText != null) {
            translatedText = tvTranslatedText.getText().toString();
        }

        if (translatedText != null && !translatedText.isEmpty()) {
            copyToClipboard(translatedText);
            Toast.makeText(this, "原文已复制到剪贴板", Toast.LENGTH_SHORT).show();
        }
    }


    private void saveTranslationResult() {
        String originalText = null;
        String translatedText = null;

        // 检查是否有OCR结果（拍照模式或相册模式）
        if (lastOcrResult != null && !lastOcrResult.getText().trim().isEmpty()) {
            originalText = lastOcrResult.getText().trim();
            // 在相册/拍照模式下，由于翻译文字在图片上，我们暂时使用原文
            // TODO: 可以考虑从合成图片中提取翻译文字，或者存储翻译结果
            translatedText = originalText;
        }
        // 否则从传统结果窗口获取
        else if (tvOriginalText != null && tvTranslatedText != null) {
            originalText = tvOriginalText.getText().toString();
            translatedText = tvTranslatedText.getText().toString();
        }

        if (translatedText != null && !translatedText.isEmpty()) {
            saveToVocabulary(originalText, translatedText);
            Toast.makeText(this, "已保存到单词本", Toast.LENGTH_SHORT).show();
        }
    }

    private void copyToClipboard(String text) {
        android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        android.content.ClipData clip = android.content.ClipData.newPlainText("翻译结果", text);
        clipboard.setPrimaryClip(clip);
    }

    private void saveToVocabulary(String original, String translation) {
        // 这里可以实现保存到词汇数据库的逻辑
        // 由于项目已有VocabularyRecord相关的类，这里可以扩展
        Log.d(TAG, "保存词汇: " + original + " -> " + translation);
    }

    private void selectImageFromGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        selectImageLauncher.launch(intent);
    }

    // 注意：onActivityResult方法已被Activity Result API取代，不再需要

    private void processSelectedImage(Uri imageUri) {
        Log.d(TAG, "processSelectedImage called with URI: " + imageUri);
        
        // 重置相关状态
        lastOcrResult = null;
        
        // 检查翻译模型是否准备好
        if (isModelDownloading) {
            Log.w(TAG, "翻译模型正在下载中");
            Toast.makeText(this, "翻译模型正在下载中，请稍后重试", Toast.LENGTH_SHORT).show();
            return;
        }

        // 确保翻译服务已初始化
        if (translatorService == null) {
            Log.e(TAG, "翻译服务未初始化");
            Toast.makeText(this, "翻译服务未初始化，请稍后重试", Toast.LENGTH_SHORT).show();
            downloadTranslationModel(); // 尝试重新下载模型
            return;
        }

        // 隐藏之前的翻译结果
        hideTranslationResult();

        try {
            // 使用现代API加载图片
            Bitmap bitmap = null;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                // Android 9.0+ 使用ImageDecoder
                android.graphics.ImageDecoder.Source source = android.graphics.ImageDecoder.createSource(getContentResolver(), imageUri);
                bitmap = android.graphics.ImageDecoder.decodeBitmap(source);
            } else {
                // Android 8.1及以下使用BitmapFactory
                bitmap = android.graphics.BitmapFactory.decodeStream(getContentResolver().openInputStream(imageUri));
            }

            if (bitmap != null) {
                // 检查图片尺寸，如果过大则进行压缩
                Bitmap processedBitmap = bitmap;
                if (bitmap.getWidth() * bitmap.getHeight() > 4096 * 4096) {
                    try {
                        // 计算压缩比例
                        float scale = (float) Math.sqrt(4096.0 * 4096.0 / (bitmap.getWidth() * bitmap.getHeight()));
                        int newWidth = (int) (bitmap.getWidth() * scale);
                        int newHeight = (int) (bitmap.getHeight() * scale);

                        // 创建压缩后的图片
                        processedBitmap = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);

                        // 释放原图
                        if (processedBitmap != bitmap) {
                            bitmap.recycle();
                        }

                        Log.d(TAG, "图片过大，已压缩: " + bitmap.getWidth() + "x" + bitmap.getHeight() +
                              " -> " + newWidth + "x" + newHeight);
                    } catch (Exception e) {
                        Log.w(TAG, "图片压缩失败，使用原图", e);
                        processedBitmap = bitmap;
                    }
                }

                // 显示处理状态
                showProcessing(true);
                if (tvProcessing != null) {
                    tvProcessing.setText("正在识别文字...");
                }

                // 隐藏相机预览，显示图片结果容器
                showAlbumResult(processedBitmap);
            } else {
                Log.e(TAG, "无法加载图片");
                Toast.makeText(this, "无法加载图片", Toast.LENGTH_SHORT).show();
                showProcessing(false);
            }
        } catch (Exception e) {
            Log.e(TAG, "处理选择的图片失败", e);
            showProcessing(false);
            Toast.makeText(this, "图片处理失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void switchLanguage() {
        // 切换语言
        if (sourceLanguage.equals(TranslateLanguage.CHINESE)) {
            sourceLanguage = TranslateLanguage.ENGLISH;
            targetLanguage = TranslateLanguage.CHINESE;
        } else {
            sourceLanguage = TranslateLanguage.CHINESE;
            targetLanguage = TranslateLanguage.ENGLISH;
        }

        updateLanguageDisplay();

        // 重新下载翻译模型
        downloadTranslationModel();
    }

    private void updateLanguageDisplay() {
        if (tvSourceLanguage == null) return;

        String displayText = sourceLanguage.equals(TranslateLanguage.CHINESE) ? "中文 → 英文" : "英文 → 中文";
        tvSourceLanguage.setText(displayText);
    }



    private void showProcessing(boolean show) {
        if (progressBar != null) {
            progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (tvProcessing != null) {
            tvProcessing.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }




    @Override
    protected void onDestroy() {
        Log.d(TAG, "onDestroy called");
        super.onDestroy();
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
            cameraExecutor = null;
        }

        if (textRecognizer != null) {
            textRecognizer.close();
            textRecognizer = null;
        }

        if (translatorService != null) {
            translatorService.close();
            translatorService = null;
        }

        // 清理图片资源
        if (translationOverlayView != null) {
            translationOverlayView.clearResources();
        }

    }


}
