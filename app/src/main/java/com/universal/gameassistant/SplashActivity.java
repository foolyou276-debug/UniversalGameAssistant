package com.universal.gameassistant;

import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity implements TextureView.SurfaceTextureListener {

    private TextureView textureView;
    private MediaPlayer mediaPlayer;
    private Surface videoSurface;
    private boolean hasNavigated = false;
    private int savedPositionMs = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Edge-to-edge Fullscreen including display cutout / punch-hole
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.activity_splash);
        applyImmersiveFullscreen();

        textureView = findViewById(R.id.introTextureView);
        textureView.setSurfaceTextureListener(this);
    }

    private void applyImmersiveFullscreen() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyImmersiveFullscreen();
        }
    }

    @Override
    public void onSurfaceTextureAvailable(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
        startIntroVideo(surfaceTexture, width, height);
    }

    @Override
    public void onSurfaceTextureSizeChanged(@NonNull SurfaceTexture surfaceTexture, int width, int height) {
        if (mediaPlayer != null && mediaPlayer.getVideoWidth() > 0 && mediaPlayer.getVideoHeight() > 0) {
            applyCenterCropTransform(width, height, mediaPlayer.getVideoWidth(), mediaPlayer.getVideoHeight());
        }
    }

    @Override
    public boolean onSurfaceTextureDestroyed(@NonNull SurfaceTexture surfaceTexture) {
        releasePlayer();
        return true;
    }

    @Override
    public void onSurfaceTextureUpdated(@NonNull SurfaceTexture surfaceTexture) {
        // No-op
    }

    private void startIntroVideo(SurfaceTexture surfaceTexture, int viewWidth, int viewHeight) {
        releasePlayer();
        AssetFileDescriptor afd = null;
        try {
            afd = getResources().openRawResourceFd(R.raw.intro_video);
            if (afd == null) {
                openNextScreen();
                return;
            }
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build());
            mediaPlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            afd = null;

            videoSurface = new Surface(surfaceTexture);
            mediaPlayer.setSurface(videoSurface);
            mediaPlayer.setLooping(false);
            mediaPlayer.setVolume(1.0f, 1.0f);

            mediaPlayer.setOnVideoSizeChangedListener((mp, videoW, videoH) -> {
                if (videoW > 0 && videoH > 0) {
                    applyCenterCropTransform(textureView.getWidth(), textureView.getHeight(), videoW, videoH);
                }
            });

            mediaPlayer.setOnPreparedListener(mp -> {
                int vw = mp.getVideoWidth();
                int vh = mp.getVideoHeight();
                if (vw > 0 && vh > 0) {
                    applyCenterCropTransform(viewWidth, viewHeight, vw, vh);
                }
                if (savedPositionMs > 0) {
                    mp.seekTo(savedPositionMs);
                }
                mp.start();
            });

            // Open app ONLY after Full HD intro video finishes completely
            mediaPlayer.setOnCompletionListener(mp -> openNextScreen());

            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                openNextScreen();
                return true;
            });

            mediaPlayer.prepareAsync();
        } catch (Exception e) {
            if (afd != null) {
                try { afd.close(); } catch (Exception ignored) {}
            }
            openNextScreen();
        }
    }

    private void applyCenterCropTransform(int viewW, int viewH, int videoW, int videoH) {
        if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return;
        float viewRatio = (float) viewW / viewH;
        float videoRatio = (float) videoW / videoH;

        float scaleX = 1f;
        float scaleY = 1f;
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio;
        } else {
            scaleY = viewRatio / videoRatio;
        }

        Matrix matrix = new Matrix();
        matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f);
        textureView.setTransform(matrix);
    }

    private void openNextScreen() {
        if (hasNavigated) return;
        hasNavigated = true;
        releasePlayer();
        boolean seenWelcome = getSharedPreferences("game_assistant_prefs", MODE_PRIVATE)
                .getBoolean("onboarding_done", false);
        Class<?> nextScreen = seenWelcome ? MainActivity.class : WelcomeActivity.class;
        startActivity(new Intent(SplashActivity.this, nextScreen));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    public void onBackPressed() {
        // Non-skippable: wait until the Full HD intro video finishes
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    savedPositionMs = mediaPlayer.getCurrentPosition();
                    mediaPlayer.pause();
                }
            } catch (Exception ignored) {}
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersiveFullscreen();
        if (mediaPlayer != null && !hasNavigated) {
            try {
                mediaPlayer.start();
            } catch (Exception ignored) {}
        }
    }

    private void releasePlayer() {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.setOnCompletionListener(null);
                mediaPlayer.setOnPreparedListener(null);
                mediaPlayer.setOnErrorListener(null);
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
        if (videoSurface != null) {
            try {
                videoSurface.release();
            } catch (Exception ignored) {}
            videoSurface = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releasePlayer();
    }
}
