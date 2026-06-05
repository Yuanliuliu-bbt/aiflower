package com.example.aiflower;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.aiflower.ui.PetalFab;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private PreviewView viewfinder;
    private ImageButton btnCapture;
    private ImageButton btnGallery;
    private PetalFab petalFab;
    private ImageCapture imageCapture;
    private Camera camera;
    private ExecutorService cameraExecutor;
    private MediaPlayer bgmPlayer;
    private SharedPreferences prefs;
    private ScaleGestureDetector scaleDetector;
    private float currentZoomRatio = 1.0f;
    private volatile boolean isTakingPhoto = false;
    private static final String PREFS_NAME = "aiflower_settings";
    private static final String KEY_BGM = "bgm_enabled";

    private final ActivityResultLauncher<String> cameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) startCamera();
                else Toast.makeText(this, "需要相机权限才能识花", Toast.LENGTH_LONG).show();
            });

    private final ActivityResultLauncher<Intent> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) processGalleryImage(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 全局崩溃捕获 - 将堆栈信息显示在弹窗中方便截图反馈
        final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final java.io.File logDir = getFilesDir();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            String msg = throwable.getClass().getSimpleName() + ": "
                    + (throwable.getMessage() != null ? throwable.getMessage() : "");
            java.io.StringWriter sw = new java.io.StringWriter();
            java.io.PrintWriter pw = new java.io.PrintWriter(sw);
            throwable.printStackTrace(pw);
            String trace = sw.toString();
            // 写文件
            try {
                java.io.File logFile = new java.io.File(logDir, "crash_log.txt");
                java.io.FileWriter fw = new java.io.FileWriter(logFile, true);
                fw.write("=== " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                        java.util.Locale.getDefault()).format(new java.util.Date()) + " ===\n");
                fw.write(trace);
                fw.write("\n\n");
                fw.close();
            } catch (Exception ignored) {}
            // 弹窗显示 — 必须在主线程
            String finalMsg = msg;
            String finalTrace = trace;
            mainHandler.post(() -> {
                try {
                    new android.app.AlertDialog.Builder(MainActivity.this)
                            .setTitle("应用崩溃")
                            .setMessage("请截图发给开发者：\n\n" + finalMsg + "\n\n" + finalTrace.substring(0,
                                    Math.min(800, finalTrace.length())))
                            .setPositiveButton("确定", (d, w) -> android.os.Process.killProcess(
                                    android.os.Process.myPid()))
                            .show();
                } catch (Exception e) {
                    android.os.Process.killProcess(android.os.Process.myPid());
                }
            });
            try { Thread.sleep(5000); } catch (InterruptedException ignored) {}
            android.os.Process.killProcess(android.os.Process.myPid());
        });

        setContentView(R.layout.activity_main);

        // 透明状态栏 - 手动设置避免EdgeToEdge与CameraX SurfaceView冲突
        UIUtils.setupStatusBar(this, null);

        viewfinder = findViewById(R.id.viewfinder);
        btnCapture = findViewById(R.id.btn_capture);
        btnGallery = findViewById(R.id.btn_gallery);
        cameraExecutor = Executors.newSingleThreadExecutor();
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        setupPetalFab();
        setupPinchZoom();

        btnCapture.setOnClickListener(v -> takePhoto());
        btnGallery.setOnClickListener(v -> openGallery());

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            cameraPermission.launch(Manifest.permission.CAMERA);
        }
    }

    private void setupPetalFab() {
        FloatingActionButton fab = findViewById(R.id.fab_petal);
        petalFab = new PetalFab(this);
        petalFab.bindViews(
                fab,
                findViewById(R.id.mask_overlay),
                findViewById(R.id.menu_garden),
                findViewById(R.id.menu_encyc),
                findViewById(R.id.menu_profile)
        );
        petalFab.setMenuListeners(
                v -> startActivity(new Intent(this, FavoriteActivity.class)),
                v -> startActivity(new Intent(this, EncyclopediaActivity.class)),
                v -> startActivity(new Intent(this, ProfileActivity.class))
        );
    }

    private void setupPinchZoom() {
        scaleDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                if (camera == null) return true;

                float scale = detector.getScaleFactor();
                float newZoom = currentZoomRatio * scale;
                // 限制在1x ~ 5x范围
                newZoom = Math.max(1.0f, Math.min(5.0f, newZoom));

                try {
                    camera.getCameraControl().setZoomRatio(newZoom);
                    currentZoomRatio = newZoom;
                } catch (Exception ignored) {}

                return true;
            }
        });

        viewfinder.setOnTouchListener((v, event) -> {
            scaleDetector.onTouchEvent(event);
            return true;
        });
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();
                CameraSelector cameraSelector = new CameraSelector.Builder()
                        .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                        .build();

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();

                androidx.camera.core.Preview preview =
                        new androidx.camera.core.Preview.Builder().build();
                preview.setSurfaceProvider(viewfinder.getSurfaceProvider());

                provider.unbindAll();
                camera = provider.bindToLifecycle(this, cameraSelector, preview, imageCapture);

            } catch (Exception e) {
                Toast.makeText(this, "相机启动失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void takePhoto() {
        if (imageCapture == null || isTakingPhoto) return;
        isTakingPhoto = true;

        java.io.File photoFile = new java.io.File(getFilesDir(),
                "flower_" + System.currentTimeMillis() + ".jpg");

        ImageCapture.OutputFileOptions options =
                new ImageCapture.OutputFileOptions.Builder(photoFile).build();

        imageCapture.takePicture(options, cameraExecutor,
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults output) {
                        try {
                            Bitmap bitmap = decodeSampledBitmap(
                                    Uri.fromFile(photoFile), 2048, 2048);
                            if (bitmap == null) {
                                runOnUiThread(() -> {
                                    Toast.makeText(MainActivity.this,
                                            "图片读取失败", Toast.LENGTH_SHORT).show();
                                    isTakingPhoto = false;
                                });
                                return;
                            }
                            String cachePath = saveBitmapToCache(bitmap);
                            bitmap.recycle();
                            runOnUiThread(() -> {
                                if (!isFinishing() && !isDestroyed()) {
                                    navigateToResult(cachePath);
                                }
                                isTakingPhoto = false;
                            });
                        } catch (Exception e) {
                            runOnUiThread(() -> {
                                Toast.makeText(MainActivity.this,
                                        "图片处理失败", Toast.LENGTH_SHORT).show();
                                isTakingPhoto = false;
                            });
                        }
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        runOnUiThread(() -> {
                            Toast.makeText(MainActivity.this,
                                    "拍摄失败: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                            isTakingPhoto = false;
                        });
                    }
                });
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }

    private void processGalleryImage(Uri uri) {
        cameraExecutor.execute(() -> {
            try {
                Bitmap bitmap = decodeSampledBitmap(uri, 2048, 2048);
                if (bitmap == null) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this,
                            "图片读取失败", Toast.LENGTH_SHORT).show());
                    return;
                }
                String imagePath = saveBitmapToCache(bitmap);
                bitmap.recycle();
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        navigateToResult(imagePath);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "图片读取失败", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private Bitmap decodeSampledBitmap(Uri uri, int maxWidth, int maxHeight) {
        int inSampleSize = 1;
        // 第一遍：只解码边界获取尺寸
        InputStream is1 = null;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            is1 = getContentResolver().openInputStream(uri);
            if (is1 == null) return null;
            BitmapFactory.decodeStream(is1, null, opts);
            int h = opts.outHeight;
            int w = opts.outWidth;
            while (h > maxHeight || w > maxWidth) {
                inSampleSize *= 2;
                h /= 2;
                w /= 2;
            }
        } catch (Exception e) {
            return null;
        } finally {
            try { if (is1 != null) is1.close(); } catch (IOException ignored) {}
        }

        // 第二遍：实际解码
        InputStream is2 = null;
        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = inSampleSize;
            is2 = getContentResolver().openInputStream(uri);
            if (is2 == null) return null;
            return BitmapFactory.decodeStream(is2, null, opts);
        } catch (Exception e) {
            return null;
        } finally {
            try { if (is2 != null) is2.close(); } catch (IOException ignored) {}
        }
    }


    private String saveBitmapToCache(Bitmap bitmap) {
        java.io.File file = new java.io.File(getFilesDir(),
                "flower_" + System.currentTimeMillis() + ".jpg");
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            fos.flush();
            return file.getAbsolutePath();
        } catch (IOException e) {
            return "";
        }
    }

    private void navigateToResult(String imagePath) {
        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra("image_path", imagePath);
        startActivity(intent);
    }

    private void playBgm() {
        if (bgmPlayer != null && bgmPlayer.isPlaying()) return;
        try {
            android.content.res.AssetFileDescriptor afd = getAssets().openFd("bgm.mp3");
            bgmPlayer = new MediaPlayer();
            bgmPlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            bgmPlayer.setLooping(true);
            bgmPlayer.setVolume(0.3f, 0.3f);
            bgmPlayer.prepare();
            bgmPlayer.start();
        } catch (Exception e) {
            bgmPlayer = null;
        }
    }

    private void stopBgm() {
        if (bgmPlayer != null) {
            if (bgmPlayer.isPlaying()) bgmPlayer.stop();
            bgmPlayer.release();
            bgmPlayer = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs.getBoolean(KEY_BGM, false)) {
            playBgm();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopBgm();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
        stopBgm();
    }
}
