package com.universal.gameassistant;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ScreenCaptureService extends Service {

    public static boolean isRecording = false;
    public static boolean isVisionAiRunning = false;
    public static boolean isLearningModeRunning = false;
    public static volatile int currentLearnActionLabel = 0; // Updated live while playing/learning
    public static volatile long lastAiLatencyMs = 0;
    public static volatile String lastAiActionName = "IDLE";

    public static final String EXTRA_ACTION = "action";
    public static final String EXTRA_RESULT_CODE = "result_code";
    public static final String EXTRA_DATA = "result_data";
    public static final String ACTION_STOP_RECORD = "stop_record";
    public static final String ACTION_STOP_VISION = "stop_vision";
    private static final String CHANNEL_ID = "game_assistant_capture_channel";

    private MediaProjection mediaProjection;
    private VirtualDisplay virtualDisplay;
    private ImageReader visionReader;
    private MediaRecorder mediaRecorder;
    private ParcelFileDescriptor videoPfd;
    private final TfliteVisionPilot tflitePilot = new TfliteVisionPilot();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastFrameProcessMs = 0;
    private int savedFramesCount = 0;
    private File learnDir;
    private FileWriter csvWriter;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) { stopSelf(); return START_NOT_STICKY; }

        String action = intent.getStringExtra(EXTRA_ACTION);
        if (ACTION_STOP_RECORD.equals(action) || ACTION_STOP_VISION.equals(action)) {
            stopAllAndCleanup();
            stopSelf();
            return START_NOT_STICKY;
        }

        String label = "Capturing Screen...";
        if (ScreenCaptureActivity.MODE_RECORD.equals(action)) label = "Recording Gameplay Video...";
        else if (ScreenCaptureActivity.MODE_AI_VISION.equals(action)) label = "Offline TFLite Vision AI Playing...";
        else if (ScreenCaptureActivity.MODE_AI_LEARN.equals(action)) label = "AI Learning From Your Gameplay...";
        startCaptureForeground(label);

        int resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, -1);
        Intent data = intent.getParcelableExtra(EXTRA_DATA);
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        if (mpm == null || data == null) { stopSelf(); return START_NOT_STICKY; }

        mediaProjection = mpm.getMediaProjection(resultCode, data);
        if (mediaProjection == null) { stopSelf(); return START_NOT_STICKY; }

        if (ScreenCaptureActivity.MODE_RECORD.equals(action)) {
            startScreenRecording();
        } else if (ScreenCaptureActivity.MODE_AI_VISION.equals(action)) {
            startOfflineVisionAiLoop();
        } else if (ScreenCaptureActivity.MODE_AI_LEARN.equals(action)) {
            startGameplayLearningRecorder();
        } else {
            handler.postDelayed(this::takeSingleScreenshot, 350);
        }

        return START_NOT_STICKY;
    }

    private void startCaptureForeground(String text) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Game Screen Capture", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
        Notification notif = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Game Assistant")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setOngoing(true)
                .build();
        int fgsType = Build.VERSION.SDK_INT >= 29 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION : 0;
        startForeground(102, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
    }

    private DisplayMetrics getMetrics() {
        DisplayMetrics dm = new DisplayMetrics();
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (wm != null && wm.getDefaultDisplay() != null) wm.getDefaultDisplay().getRealMetrics(dm);
        else dm = getResources().getDisplayMetrics();
        return dm;
    }

    // ==================== OFFLINE MILLISECOND TFLITE VISION AI ====================
    private void startOfflineVisionAiLoop() {
        File modelFile = TfliteVisionPilot.getLocalModelFile(this);
        if (!tflitePilot.loadModelFromFile(modelFile)) {
            Toast.makeText(this, "No trained game_brain.tflite imported yet! Import model in main app first.", Toast.LENGTH_LONG).show();
            stopAllAndCleanup();
            stopSelf();
            return;
        }
        isVisionAiRunning = true;
        Toast.makeText(this, "Offline TFLite Vision AI Active! Analyzing frames in ms...", Toast.LENGTH_SHORT).show();

        DisplayMetrics dm = getMetrics();
        int capW = 320;
        int capH = Math.max(180, (int) (320f * dm.heightPixels / Math.max(1f, dm.widthPixels)));
        visionReader = ImageReader.newInstance(capW, capH, PixelFormat.RGBA_8888, 2);
        virtualDisplay = mediaProjection.createVirtualDisplay("GA_VisionAI", capW, capH, dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, visionReader.getSurface(), null, handler);

        visionReader.setOnImageAvailableListener(reader -> {
            Image img = null;
            try {
                img = reader.acquireLatestImage();
                if (img == null || !isVisionAiRunning) return;
                long now = System.currentTimeMillis();
                if (now - lastFrameProcessMs < 120) return; // ~8-10 decisions/sec
                lastFrameProcessMs = now;

                Bitmap bmp = imageToBitmap(img, capW, capH);
                int actionIdx = tflitePilot.predictAction(bmp);
                bmp.recycle();

                lastAiLatencyMs = tflitePilot.lastInferenceMs;
                lastAiActionName = TfliteVisionPilot.ACTION_NAMES[actionIdx];
                executeHudMappedAction(actionIdx, dm.widthPixels, dm.heightPixels);
            } catch (Exception ignored) {
            } finally {
                if (img != null) img.close();
            }
        }, handler);
    }

    private void executeHudMappedAction(int actionIdx, int screenW, int screenH) {
        AutoClickerService ac = AutoClickerService.instance;
        if (ac == null || actionIdx == 0) return;
        SharedPreferences prefs = getSharedPreferences("game_assistant_prefs", MODE_PRIVATE);
        try {
            JSONObject hud = new JSONObject(prefs.getString("hud_map_json", "{}"));
            float fx = (float) (hud.optDouble("fire_x", 0.85) * screenW);
            float fy = (float) (hud.optDouble("fire_y", 0.72) * screenH);
            float jx = (float) (hud.optDouble("jump_x", 0.92) * screenW);
            float jy = (float) (hud.optDouble("jump_y", 0.54) * screenH);
            float mx = (float) (hud.optDouble("medkit_x", 0.64) * screenW);
            float my = (float) (hud.optDouble("medkit_y", 0.84) * screenH);
            float rx = (float) (hud.optDouble("run_x", 0.16) * screenW);
            float ry = (float) (hud.optDouble("run_y", 0.36) * screenH);
            float joyX = (float) (hud.optDouble("joy_x", 0.16) * screenW);
            float joyY = (float) (hud.optDouble("joy_y", 0.74) * screenH);

            switch (actionIdx) {
                case 1: ac.performTap(fx, fy, 45); break;
                case 2: ac.performTap(jx, jy, 40); break;
                case 3: ac.performTap(mx, my, 40); break;
                case 4: ac.performTap(rx, ry, 40); break;
                case 5: ac.performSwipe(joyX, joyY, joyX - 110f, joyY, 160); break;
                case 6: ac.performSwipe(joyX, joyY, joyX + 110f, joyY, 160); break;
            }
        } catch (Exception ignored) {}
    }

    // ==================== LIVE GAMEPLAY DATASET RECORDER (LEARN FROM ME) ====================
    private void startGameplayLearningRecorder() {
        try {
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            File baseDir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            learnDir = new File(baseDir, "GameAI_Dataset_" + ts);
            File framesDir = new File(learnDir, "frames");
            framesDir.mkdirs();
            csvWriter = new FileWriter(new File(learnDir, "dataset.csv"));
            csvWriter.write("frame,action_id,action_name,timestamp_ms\n");

            // Save HUD map alongside dataset
            SharedPreferences prefs = getSharedPreferences("game_assistant_prefs", MODE_PRIVATE);
            try (FileWriter hw = new FileWriter(new File(learnDir, "hud_map.json"))) {
                hw.write(prefs.getString("hud_map_json", "{}"));
            }

            savedFramesCount = 0;
            isLearningModeRunning = true;
            Toast.makeText(this, "AI Learning Started! Play normally — frames saved to Android/data/.../Documents/" + learnDir.getName(), Toast.LENGTH_LONG).show();

            DisplayMetrics dm = getMetrics();
            int capW = 320;
            int capH = Math.max(180, (int) (320f * dm.heightPixels / Math.max(1f, dm.widthPixels)));
            visionReader = ImageReader.newInstance(capW, capH, PixelFormat.RGBA_8888, 2);
            virtualDisplay = mediaProjection.createVirtualDisplay("GA_Learn", capW, capH, dm.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, visionReader.getSurface(), null, handler);

            visionReader.setOnImageAvailableListener(reader -> {
                Image img = null;
                try {
                    img = reader.acquireLatestImage();
                    if (img == null || !isLearningModeRunning) return;
                    long now = System.currentTimeMillis();
                    if (now - lastFrameProcessMs < 250) return; // 4 training frames/sec
                    lastFrameProcessMs = now;

                    Bitmap bmp = imageToBitmap(img, capW, capH);
                    Bitmap small = Bitmap.createScaledBitmap(bmp, TfliteVisionPilot.INPUT_W, TfliteVisionPilot.INPUT_H, false);
                    bmp.recycle();

                    savedFramesCount++;
                    String fname = String.format(Locale.US, "frame_%05d.jpg", savedFramesCount);
                    try (FileOutputStream fos = new FileOutputStream(new File(framesDir, fname))) {
                        small.compress(Bitmap.CompressFormat.JPEG, 82, fos);
                    }
                    small.recycle();

                    int act = currentLearnActionLabel;
                    csvWriter.write(fname + "," + act + "," + TfliteVisionPilot.ACTION_NAMES[act] + "," + now + "\n");
                    csvWriter.flush();
                } catch (Exception ignored) {
                } finally {
                    if (img != null) img.close();
                }
            }, handler);
        } catch (Exception e) {
            Toast.makeText(this, "Learn mode error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            stopAllAndCleanup();
            stopSelf();
        }
    }

    private Bitmap imageToBitmap(Image img, int w, int h) {
        Image.Plane[] planes = img.getPlanes();
        ByteBuffer buffer = planes[0].getBuffer();
        int pixelStride = planes[0].getPixelStride();
        int rowStride = planes[0].getRowStride();
        int rowPadding = rowStride - pixelStride * w;
        Bitmap raw = Bitmap.createBitmap(w + rowPadding / pixelStride, h, Bitmap.Config.ARGB_8888);
        raw.copyPixelsFromBuffer(buffer);
        Bitmap cropped = Bitmap.createBitmap(raw, 0, 0, w, h);
        raw.recycle();
        return cropped;
    }

    private void takeSingleScreenshot() {
        try {
            DisplayMetrics dm = getMetrics();
            int w = dm.widthPixels, h = dm.heightPixels;
            ImageReader reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
            virtualDisplay = mediaProjection.createVirtualDisplay("GA_Screenshot", w, h, dm.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, handler);
            reader.setOnImageAvailableListener(r -> {
                Image img = null;
                try {
                    img = r.acquireLatestImage();
                    if (img == null) return;
                    r.setOnImageAvailableListener(null, null);
                    Bitmap cropped = imageToBitmap(img, w, h);
                    saveBitmapToGallery(cropped);
                    cropped.recycle();
                } catch (Exception e) {
                    Toast.makeText(this, "Screenshot failed", Toast.LENGTH_SHORT).show();
                } finally {
                    if (img != null) img.close();
                    reader.close();
                    stopAllAndCleanup();
                    stopSelf();
                }
            }, handler);
        } catch (Exception e) { stopAllAndCleanup(); stopSelf(); }
    }

    private void saveBitmapToGallery(Bitmap bmp) throws Exception {
        String name = "GA_Shot_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png";
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/GameAssistant");
        ContentResolver cr = getContentResolver();
        Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
        if (uri != null) {
            try (OutputStream os = cr.openOutputStream(uri)) { if (os != null) bmp.compress(Bitmap.CompressFormat.PNG, 100, os); }
            Toast.makeText(this, "Screenshot saved to Pictures/GameAssistant!", Toast.LENGTH_SHORT).show();
        }
    }

    private void startScreenRecording() {
        try {
            DisplayMetrics dm = getMetrics();
            int w = dm.widthPixels, h = dm.heightPixels;
            if (Math.max(w, h) > 1280) {
                float scale = 1280f / Math.max(w, h);
                w = Math.round(w * scale); h = Math.round(h * scale);
            }
            w = (w / 2) * 2; h = (h / 2) * 2;
            String name = "GA_Rec_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".mp4";
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Video.Media.DISPLAY_NAME, name);
            cv.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            cv.put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/GameAssistant");
            Uri uri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) throw new Exception("Cannot create video");
            videoPfd = getContentResolver().openFileDescriptor(uri, "w");
            mediaRecorder = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(this) : new MediaRecorder();
            boolean hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
            if (hasMic) mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setOutputFile(videoPfd.getFileDescriptor());
            mediaRecorder.setVideoSize(w, h);
            mediaRecorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            if (hasMic) mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setVideoEncodingBitRate(6 * 1024 * 1024);
            mediaRecorder.setVideoFrameRate(30);
            mediaRecorder.prepare();
            virtualDisplay = mediaProjection.createVirtualDisplay("GA_Recorder", w, h, dm.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, mediaRecorder.getSurface(), null, null);
            mediaRecorder.start();
            isRecording = true;
            Toast.makeText(this, "Recording Started!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Recording failed", Toast.LENGTH_SHORT).show();
            stopAllAndCleanup(); stopSelf();
        }
    }

    private void stopAllAndCleanup() {
        if (mediaRecorder != null) {
            try { if (isRecording) mediaRecorder.stop(); } catch (Exception ignored) {}
            try { mediaRecorder.reset(); mediaRecorder.release(); } catch (Exception ignored) {}
            mediaRecorder = null;
        }
        if (videoPfd != null) { try { videoPfd.close(); } catch (Exception ignored) {} videoPfd = null; }
        if (isRecording) Toast.makeText(this, "Video saved to Movies/GameAssistant!", Toast.LENGTH_SHORT).show();
        if (isLearningModeRunning) Toast.makeText(this, "AI Dataset saved: " + savedFramesCount + " frames!", Toast.LENGTH_LONG).show();
        if (csvWriter != null) { try { csvWriter.close(); } catch (Exception ignored) {} csvWriter = null; }
        if (visionReader != null) { try { visionReader.close(); } catch (Exception ignored) {} visionReader = null; }
        if (virtualDisplay != null) { try { virtualDisplay.release(); } catch (Exception ignored) {} virtualDisplay = null; }
        if (mediaProjection != null) { try { mediaProjection.stop(); } catch (Exception ignored) {} mediaProjection = null; }
        tflitePilot.close();
        isRecording = false;
        isVisionAiRunning = false;
        isLearningModeRunning = false;
    }

    @Override public void onDestroy() { super.onDestroy(); stopAllAndCleanup(); }
    @Nullable @Override public IBinder onBind(Intent intent) { return null; }
}
