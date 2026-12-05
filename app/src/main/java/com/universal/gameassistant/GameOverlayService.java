package com.universal.gameassistant;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Choreographer;
import android.view.Display;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class GameOverlayService extends Service {

    public static boolean isRunning = false;
    private static final String CHANNEL_ID = "game_assistant_overlay_channel";

    private WindowManager wm;
    private SharedPreferences prefs;

    private View edgeHandleView;
    private WindowManager.LayoutParams handleParams;

    private View panelView;
    private WindowManager.LayoutParams panelParams;
    private boolean isPanelOpen = false;

    // Sub-overlays
    private View notesView, dnsView, appPickerView, crossStudioView, audioFxView, macrosView, calcView;
    private boolean isNotesOpen, isDnsOpen, isAppPickerOpen, isCrossStudioOpen, isAudioFxOpen, isMacrosOpen, isCalcOpen;
    private int editingNoteIndex = -1;

    // Pinned Note Card (Feature 20)
    private TextView pinnedNoteView;
    private WindowManager.LayoutParams pinnedNoteParams;

    // Floating Countdown Timer & Stopwatch Pill with Alarm
    private TextView timerPillView;
    private WindowManager.LayoutParams timerPillParams;
    private boolean isTimerOpen = false;
    private boolean isTimerRunning = false;
    private boolean isCountdownMode = true;
    private long timerSeconds = 60; // Default 1-min countdown (long-press to cycle 30s / 1m / 3m / 5m / Stopwatch)
    private int countdownPresetIdx = 1;
    private final long[] countdownPresets = {30, 60, 180, 300, 0}; // 0 = Stopwatch

    // Volume-Up Hold-to-Rapid-Tap Trigger
    private View volTargetView;
    private WindowManager.LayoutParams volTargetParams;
    private boolean isVolTriggerArmed = false;
    private boolean isVolFiring = false;

    // Night Eye-Shield & Rotation Lock (Features 5 & 7)
    private View eyeShieldView;
    private boolean isEyeShieldOn = false;
    private View rotateLockView;
    private int rotateLockMode = 0; // 0=OFF, 1=Landscape, 2=Reverse Landscape

    // Mini Floating Window
    private View miniWinView;
    private WindowManager.LayoutParams miniWinParams;
    private boolean isMiniWinOpen = false;
    private TextView miniBubbleView;
    private WindowManager.LayoutParams miniBubbleParams;
    private boolean isMiniMinimized = false;

    // HUD, Crosshair, Touch Lock
    private GameTurboHudView hudPillView;
    private WindowManager.LayoutParams hudParams;
    private boolean isHudVisible = false;
    private CrosshairView crosshairView;
    private boolean isCrosshairVisible = false;
    private int crossStyle = 0, crossColor = 0, crossAlpha = 230;
    private float crossScale = 1.0f;
    private View touchLockView;
    private boolean isTouchLocked = false;
    private long lastUnlockTap = 0;

    // Auto Clicker & Auto Swipe Controller
    private static class AcTarget {
        boolean isSwipe;
        View startView, endView;
        WindowManager.LayoutParams startParams, endParams;
    }
    private View acBarView;
    private WindowManager.LayoutParams acBarParams;
    private boolean isAcOpen = false;
    private boolean isAcRunning = false;
    private int acIntervalMs = 100;
    private int acStepIndex = 0;
    private final List<AcTarget> acTargets = new ArrayList<>();

    // State & Helpers
    private boolean isRightEdge = false;
    private int currentMode = 1;
    private int targetFps = 60;
    private int currentTheme = 0; // 0=Cyber, 1=Red, 2=AMOLED, 3=Liquid Glass
    private boolean isDndActive = false;
    private String activeGameName = "Gaming Session";
    private String activeGamePkg = null;
    private String lastShownLogoPkg = null;
    private long sessionSeconds = 0;
    private long fpsSum = 0;
    private float peakTempC = 0f;
    private long lastOverheatAlertMs = 0;
    private boolean batteryAlarmTriggered = false;

    private PowerManager.WakeLock gameWakeLock;
    private final SystemStatsHelper statsHelper = new SystemStatsHelper();
    private final NetworkStatsHelper netHelper = new NetworkStatsHelper();

    // AI Playmate & Auto-Play Pilot Mode
    private View aiView;
    private WindowManager.LayoutParams aiParams;
    private boolean isAiOpen = false;
    private boolean isAiMinimized = false;
    private CyberAiBubbleView aiBubbleView;
    private WindowManager.LayoutParams aiBubbleParams;
    private boolean isAiPilotRunning = false;
    private int aiPlayStyle = 0; // 0=AFK Farm, 1=Move+Tap Combat, 2=Auto Loot/Skip
    private AiCoPilotHelper aiHelper;
    private final Random aiRng = new Random();

    private final SoundEqHelper soundEq = new SoundEqHelper();
    private final VoiceChangerHelper voiceChanger = new VoiceChangerHelper();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int frameCount = 0;
    private int currentFps = 60;
    private long lastFpsTime = 0;
    private int tickCounter = 0;
    private String lastBoostSummary = "Kills background apps, frees RAM & optimizes";

    private final Choreographer.FrameCallback fpsCallback = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            if (!isRunning) return;
            frameCount++;
            long now = System.currentTimeMillis();
            if (lastFpsTime == 0) lastFpsTime = now;
            else if (now - lastFpsTime >= 1000) {
                currentFps = frameCount;
                frameCount = 0;
                lastFpsTime = now;
            }
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    private final Runnable acLoop = new Runnable() {
        @Override
        public void run() {
            if (!isAcRunning || acTargets.isEmpty()) return;
            AutoClickerService svc = AutoClickerService.instance;
            if (svc == null) {
                isAcRunning = false;
                Toast.makeText(GameOverlayService.this, "Enable Auto Clicker in Accessibility Settings!", Toast.LENGTH_LONG).show();
                return;
            }
            if (acStepIndex >= acTargets.size()) acStepIndex = 0;
            AcTarget t = acTargets.get(acStepIndex);
            acStepIndex = (acStepIndex + 1) % acTargets.size();

            int[] loc1 = new int[2];
            t.startView.getLocationOnScreen(loc1);
            float x1 = loc1[0] + t.startView.getWidth() / 2f;
            float y1 = loc1[1] + t.startView.getHeight() / 2f;

            if (t.isSwipe && t.endView != null) {
                int[] loc2 = new int[2];
                t.endView.getLocationOnScreen(loc2);
                float x2 = loc2[0] + t.endView.getWidth() / 2f;
                float y2 = loc2[1] + t.endView.getHeight() / 2f;
                svc.performSwipe(x1, y1, x2, y2, Math.min(350, Math.max(120, acIntervalMs)));
            } else {
                svc.performTap(x1, y1, 35);
            }
            handler.postDelayed(this, acIntervalMs);
        }
    };


    private final Runnable volFireLoop = new Runnable() {
        @Override
        public void run() {
            if (!isVolFiring || volTargetView == null) return;
            AutoClickerService svc = AutoClickerService.instance;
            if (svc == null) { isVolFiring = false; return; }
            int[] loc = new int[2];
            volTargetView.getLocationOnScreen(loc);
            float tx = loc[0] + volTargetView.getWidth() / 2f;
            float ty = loc[1] + volTargetView.getHeight() / 2f;
            svc.performTap(tx, ty, 25);
            handler.postDelayed(this, Math.max(40, acIntervalMs));
        }
    };


    private final Runnable aiPilotLoop = new Runnable() {
        @Override
        public void run() {
            if (!isAiPilotRunning) return;
            AutoClickerService svc = AutoClickerService.instance;
            if (svc == null) {
                isAiPilotRunning = false;
                Toast.makeText(GameOverlayService.this, "Enable Accessibility 'Game Assistant Auto Clicker' for AI Auto-Pilot!", Toast.LENGTH_LONG).show();
                return;
            }
            int w = getResources().getDisplayMetrics().widthPixels;
            int h = getResources().getDisplayMetrics().heightPixels;
            int jitterX = aiRng.nextInt(36) - 18;
            int jitterY = aiRng.nextInt(36) - 18;

            float fireX = w * 0.85f, fireY = h * 0.72f, jumpX = w * 0.92f, jumpY = h * 0.54f, joyX = w * 0.16f, joyY = h * 0.74f;
            try {
                JSONObject hud = new JSONObject(prefs.getString("hud_map_json", "{}"));
                fireX = (float) (hud.optDouble("fire_x", 0.85) * w);
                fireY = (float) (hud.optDouble("fire_y", 0.72) * h);
                jumpX = (float) (hud.optDouble("jump_x", 0.92) * w);
                jumpY = (float) (hud.optDouble("jump_y", 0.54) * h);
                joyX = (float) (hud.optDouble("joy_x", 0.16) * w);
                joyY = (float) (hud.optDouble("joy_y", 0.74) * h);
            } catch (Exception ignored) {}

            if (aiPlayStyle == 0) {
                if (aiRng.nextInt(4) == 0) svc.performSwipe(joyX, joyY, joyX + (aiRng.nextBoolean() ? 120 : -120), joyY - 40, 260);
                else svc.performTap(fireX + jitterX, fireY + jitterY, 45);
                handler.postDelayed(this, 650 + aiRng.nextInt(450));
            } else if (aiPlayStyle == 1) {
                int r = aiRng.nextInt(5);
                if (r == 0) svc.performTap(jumpX + jitterX, jumpY + jitterY, 40);
                else if (r <= 2) svc.performSwipe(joyX, joyY, joyX + (aiRng.nextInt(220) - 110), joyY + (aiRng.nextInt(160) - 80), 280);
                else svc.performTap(fireX + jitterX, fireY + jitterY, 50);
                handler.postDelayed(this, 420 + aiRng.nextInt(320));
            } else {
                // Auto Loot / Story Skip: taps lower-right continue/loot area
                svc.performTap(w * 0.78f + jitterX, h * 0.82f + jitterY, 40);
                handler.postDelayed(this, 900 + aiRng.nextInt(500));
            }
        }
    };

    private final Runnable statsUpdater = new Runnable() {
        @Override
        public void run() {
            if (!isRunning) return;
            sessionSeconds++;
            fpsSum += currentFps;
            netHelper.sampleTrafficSpeed();
            if (tickCounter % 2 == 0) netHelper.updateLivePingAsync(DnsVpnService.activeDnsIp);
            if (isTimerOpen && isTimerRunning) {
                if (isCountdownMode) {
                    if (timerSeconds > 0) {
                        timerSeconds--;
                        updateTimerPillText();
                        if (timerSeconds == 0) {
                            isTimerRunning = false;
                            updateTimerPillText();
                            triggerTimerAlarm();
                        }
                    }
                } else {
                    timerSeconds++;
                    updateTimerPillText();
                }
            }
            if (sessionSeconds % 15 == 0) persistPlaytimeStats();
            tickCounter++;
            updateStatsUI();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        isRunning = true;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences("game_assistant_prefs", MODE_PRIVATE);

        isRightEdge = prefs.getBoolean("edge_right", false);
        targetFps = prefs.getInt("target_fps", 60);
        currentTheme = prefs.getInt("sidebar_theme", 0);
        crossStyle = prefs.getInt("cs_style", 0);
        crossColor = prefs.getInt("cs_color", 0);
        crossScale = prefs.getFloat("cs_scale", 1.0f);
        crossAlpha = prefs.getInt("cs_alpha", 230);

        aiHelper = new AiCoPilotHelper(this);
        startForegroundNotification();
        createEdgeHandle();
        applyFpsTarget(targetFps, false);
        AutoClickerService.volumeTriggerListener = new AutoClickerService.VolumeTriggerListener() {
            @Override
            public boolean isVolumeTriggerArmed() {
                return isVolTriggerArmed && volTargetView != null;
            }
            @Override
            public void onVolumeUpHoldStart() {
                handler.post(() -> {
                    if (!isVolTriggerArmed || volTargetView == null) return;
                    isVolFiring = true;
                    setVolTargetTouchable(false);
                    handler.removeCallbacks(volFireLoop);
                    handler.post(volFireLoop);
                });
            }
            @Override
            public void onVolumeUpHoldRelease() {
                handler.post(() -> {
                    isVolFiring = false;
                    handler.removeCallbacks(volFireLoop);
                    setVolTargetTouchable(true);
                });
            }
        };
        Choreographer.getInstance().postFrameCallback(fpsCallback);
        handler.post(statsUpdater);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.hasExtra("active_game_pkg")) {
            String pkg = intent.getStringExtra("active_game_pkg");
            if (pkg != null && !pkg.isEmpty()) { activeGamePkg = pkg; }
            String name = intent.getStringExtra("active_game_name");
            if (name != null && !name.isEmpty()) { activeGameName = name; if (aiHelper != null) aiHelper.getMemory().addMemory("Last played game: " + name + " at " + targetFps + " FPS"); }
            // Feature 1: Apply Per-Game Auto Profile if saved
            if (pkg != null && prefs.contains("prof_fps_" + pkg)) {
                currentMode = prefs.getInt("prof_mode_" + pkg, 1);
                targetFps = prefs.getInt("prof_fps_" + pkg, 60);
                boolean wantCross = prefs.getBoolean("prof_cross_" + pkg, false);
                applyFpsTarget(targetFps, false);
                if (currentMode == 2) {
                    acquireGameWakeLock();
                    new Thread(this::performRealBoostAndOptimize).start();
                }
                if (wantCross && !isCrosshairVisible) toggleCrosshair();
                Toast.makeText(this, "Auto Profile Applied: " + activeGameName + " (" + targetFps + " FPS)", Toast.LENGTH_SHORT).show();
            }
        }
        return START_STICKY;
    }

    private void persistPlaytimeStats() {
        try {
            JSONObject all = new JSONObject(prefs.getString("playtime_stats_json", "{}"));
            JSONObject cur = all.optJSONObject(activeGameName);
            if (cur == null) cur = new JSONObject();
            long prevSecs = cur.optLong("secs", 0);
            cur.put("secs", prevSecs + 15);
            cur.put("avg_fps", (int) (fpsSum / Math.max(1, sessionSeconds)));
            cur.put("max_temp", Math.max(cur.optDouble("max_temp", 0.0), peakTempC));
            all.put(activeGameName, cur);
            prefs.edit().putString("playtime_stats_json", all.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Game Assistant Overlay", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
        Notification notif = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Game Assistant Pro Active")
                .setContentText("All gaming tools, Auto Clicker & DNS active")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setOngoing(true)
                .build();
        int fgsType = Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0;
        if (Build.VERSION.SDK_INT >= 34) startForeground(101, notif, fgsType); else startForeground(101, notif);
    }

    private int getOverlayType() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private int getThemeDrawableRes() {
        switch (currentTheme % 4) {
            case 1: return R.drawable.bg_panel_red;
            case 2: return R.drawable.bg_panel_amoled;
            case 3: return R.drawable.bg_panel_liquid;
            default: return R.drawable.bg_panel_glass;
        }
    }

    private void createEdgeHandle() {
        edgeHandleView = new CyberEdgeHandleView(this, isRightEdge);
        int alphaPct = prefs.getInt("handle_alpha_pct", 88);
        edgeHandleView.setAlpha(Math.max(0.15f, alphaPct / 100f));

        handleParams = new WindowManager.LayoutParams(
                dp(26), dp(124), getOverlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );
        handleParams.gravity = (isRightEdge ? Gravity.END : Gravity.START) | Gravity.TOP;
        handleParams.x = 0;
        handleParams.y = dp(140);

        edgeHandleView.setOnTouchListener(new View.OnTouchListener() {
            private int initY; private float downY, downX; private boolean moved;
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initY = handleParams.y; downY = event.getRawY(); downX = event.getRawX(); moved = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        float dy = event.getRawY() - downY;
                        float dx = Math.abs(event.getRawX() - downX);
                        if (Math.abs(dy) > 15) {
                            moved = true;
                            handleParams.y = Math.max(dp(40), initY + (int) dy);
                            wm.updateViewLayout(edgeHandleView, handleParams);
                        } else if (dx > 35 && !isPanelOpen) {
                            moved = true;
                            togglePanel();
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) togglePanel();
                        return true;
                }
                return false;
            }
        });
        wm.addView(edgeHandleView, handleParams);
    }

    private void togglePanel() { if (isPanelOpen) closePanel(); else openPanel(); }

    private void openPanel() {
        if (isPanelOpen) return;
        panelView = LayoutInflater.from(this).inflate(R.layout.overlay_panel, null);
        // CyberPanelFrameLayout draws the pure-code crystalline frame

        panelParams = new WindowManager.LayoutParams(
                dp(286), dp(316),
                getOverlayType(),
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                        | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? WindowManager.LayoutParams.FLAG_BLUR_BEHIND : 0),
                PixelFormat.TRANSLUCENT
        );
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            panelParams.setBlurBehindRadius(32);
        }
        panelParams.gravity = (isRightEdge ? Gravity.END : Gravity.START) | Gravity.CENTER_VERTICAL;
        panelParams.x = dp(12);
        applyRefreshRateToParams(panelParams, targetFps);

        setupPanelListeners();
        panelView.setAlpha(0f);
        panelView.setScaleX(0.92f);
        panelView.setScaleY(0.92f);
        panelView.setTranslationX(isRightEdge ? dp(40) : -dp(40));
        wm.addView(panelView, panelParams);
        panelView.animate().alpha(1f).scaleX(1f).scaleY(1f).translationX(0f).setDuration(220).start();
        isPanelOpen = true;
        updateStatsUI();
    }

    private void closePanel() {
        if (panelView != null && isPanelOpen) {
            try { wm.removeView(panelView); } catch (Exception ignored) {}
            panelView = null;
            isPanelOpen = false;
        }
    }

    private void setupPanelListeners() {
        panelView.findViewById(R.id.btnClosePanel).setOnClickListener(v -> closePanel());
        View pPerf = panelView.findViewById(R.id.pageHbPerf);
        View pTune = panelView.findViewById(R.id.pageHbTune);
        View pTools = panelView.findViewById(R.id.pageHbTools);
        View pApps = panelView.findViewById(R.id.pageHbApps);
        View tPerf = panelView.findViewById(R.id.tabHbPerf);
        View tTune = panelView.findViewById(R.id.tabHbTune);
        View tTools = panelView.findViewById(R.id.tabHbTools);
        View tApps = panelView.findViewById(R.id.tabHbApps);
        if (tPerf != null && tTune != null && tTools != null && tApps != null) {
            View.OnClickListener tabClick = v -> {
                int id = v.getId();
                if (pPerf != null) pPerf.setVisibility(id == R.id.tabHbPerf ? View.VISIBLE : View.GONE);
                if (pTune != null) pTune.setVisibility(id == R.id.tabHbTune ? View.VISIBLE : View.GONE);
                if (pTools != null) pTools.setVisibility(id == R.id.tabHbTools ? View.VISIBLE : View.GONE);
                if (pApps != null) pApps.setVisibility(id == R.id.tabHbApps ? View.VISIBLE : View.GONE);
                int idx = id == R.id.tabHbPerf ? 0 : (id == R.id.tabHbTune ? 1 : (id == R.id.tabHbTools ? 2 : 3));
                applyHyperBoostTheme(idx);
            };
            tPerf.setOnClickListener(tabClick);
            tTune.setOnClickListener(tabClick);
            tTools.setOnClickListener(tabClick);
            tApps.setOnClickListener(tabClick);
        }
        TextView btnTouchStd = panelView.findViewById(R.id.btnTouchStd);
        TextView btnTouchUltra = panelView.findViewById(R.id.btnTouchUltra);
        if (btnTouchStd != null && btnTouchUltra != null) {
            btnTouchStd.setOnClickListener(v -> {
                prefs.edit().putBoolean("ultra_touch", false).apply();
                applyHyperBoostTheme(-1);
                Toast.makeText(this, "Touch response: Standard", Toast.LENGTH_SHORT).show();
            });
            btnTouchUltra.setOnClickListener(v -> {
                prefs.edit().putBoolean("ultra_touch", true).apply();
                applyHyperBoostTheme(-1);
                Toast.makeText(this, "Ultra touch response active", Toast.LENGTH_SHORT).show();
            });
        }
        panelView.findViewById(R.id.btnOpenMiniBrowser).setOnClickListener(v -> { closePanel(); openMiniFloatingWindow("https://www.google.com"); });
        populateSmartAppsBar();
        lastShownLogoPkg = null;
        updatePanelGameLogo();

        // 1-Click Cleaner & Boost
        TextView tvBoostResult = panelView.findViewById(R.id.tvBoostResult);
        tvBoostResult.setText(lastBoostSummary);
        TextView btnOneClickBoost = panelView.findViewById(R.id.btnOneClickBoost);
        btnOneClickBoost.setOnClickListener(v -> {
            btnOneClickBoost.setText("CLEANING & OPTIMIZING...");
            btnOneClickBoost.setEnabled(false);
            new Thread(() -> {
                String summary = performRealBoostAndOptimize();
                handler.post(() -> {
                    lastBoostSummary = summary;
                    if (panelView != null && isPanelOpen) {
                        btnOneClickBoost.setText("BOOST RAM & PURGE");
                        btnOneClickBoost.setEnabled(true);
                        tvBoostResult.setText(summary);
                        tvBoostResult.setTextColor(Color.parseColor("#00E676"));
                        updateStatsUI();
                    }
                    Toast.makeText(GameOverlayService.this, summary, Toast.LENGTH_SHORT).show();
                });
            }).start();
        });

        // FPS Lock 60/90/120
        TextView btnFps60 = panelView.findViewById(R.id.btnFps60);
        TextView btnFps90 = panelView.findViewById(R.id.btnFps90);
        TextView btnFps120 = panelView.findViewById(R.id.btnFps120);
        refreshFpsButtons(btnFps60, btnFps90, btnFps120);
        View.OnClickListener fpsClick = v -> {
            if (v.getId() == R.id.btnFps60) targetFps = 60;
            else if (v.getId() == R.id.btnFps90) targetFps = 90;
            else targetFps = 120;
            prefs.edit().putInt("target_fps", targetFps).apply();
            applyFpsTarget(targetFps, true);
            refreshFpsButtons(btnFps60, btnFps90, btnFps120);
        };
        btnFps60.setOnClickListener(fpsClick); btnFps90.setOnClickListener(fpsClick); btnFps120.setOnClickListener(fpsClick);

        // Performance Modes
        TextView btnLow = panelView.findViewById(R.id.btnModeLow);
        TextView btnBal = panelView.findViewById(R.id.btnModeBalanced);
        TextView btnPro = panelView.findViewById(R.id.btnModePro);
        View.OnClickListener modeClick = v -> {
            if (v.getId() == R.id.btnModeLow) { currentMode = 0; releaseGameWakeLock(); targetFps = 60; applyFpsTarget(60, false); refreshFpsButtons(btnFps60, btnFps90, btnFps120); }
            else if (v.getId() == R.id.btnModeBalanced) { currentMode = 1; releaseGameWakeLock(); }
            else { currentMode = 2; acquireGameWakeLock(); if (!isDndActive) toggleDnd(false); new Thread(this::performRealBoostAndOptimize).start(); }
            refreshModeButtons(btnLow, btnBal, btnPro);
            Toast.makeText(this, currentMode == 0 ? "Battery Saver Mode" : (currentMode == 1 ? "Balanced Mode" : "Pro Gamer Mode"), Toast.LENGTH_SHORT).show();
        };
        btnLow.setOnClickListener(modeClick); btnBal.setOnClickListener(modeClick); btnPro.setOnClickListener(modeClick);
        refreshModeButtons(btnLow, btnBal, btnPro);

        // Tools Grid
        TextView btnDnd = panelView.findViewById(R.id.btnToolDnd);
        TextView btnCall = panelView.findViewById(R.id.btnToolCallBlock);
        TextView btnDns = panelView.findViewById(R.id.btnToolDns);
        TextView btnFw = panelView.findViewById(R.id.btnToolFirewall);
        TextView btnShot = panelView.findViewById(R.id.btnToolScreenshot);
        TextView btnRec = panelView.findViewById(R.id.btnToolRecord);
        TextView btnHud = panelView.findViewById(R.id.btnToolFps);
        TextView btnAc = panelView.findViewById(R.id.btnToolAutoClicker);
        TextView btnCross = panelView.findViewById(R.id.btnToolCrosshair);
        TextView btnAudio = panelView.findViewById(R.id.btnToolAudioFx);
        TextView btnRot = panelView.findViewById(R.id.btnToolRotateLock);
        TextView btnTimer = panelView.findViewById(R.id.btnToolTimer);
        TextView btnNotes = panelView.findViewById(R.id.btnToolNotes);
        TextView btnMacros = panelView.findViewById(R.id.btnToolMacros);
        TextView btnCalc = panelView.findViewById(R.id.btnToolCalc);
        TextView btnEye = panelView.findViewById(R.id.btnToolEyeShield);
        TextView btnLock = panelView.findViewById(R.id.btnToolTouchLock);
        View btnTheme = panelView.findViewById(R.id.btnToolTheme);
        TextView btnExit = panelView.findViewById(R.id.btnToolExit);

        btnDnd.setBackgroundResource(isDndActive ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnCall.setBackgroundResource(prefs.getBoolean("call_blocker_on", false) ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnDns.setBackgroundResource(DnsVpnService.isDnsActive ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnFw.setBackgroundResource(DnsVpnService.isFirewallActive ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnRec.setBackgroundResource(ScreenCaptureService.isRecording ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnRec.setText(ScreenCaptureService.isRecording ? "STOP\nREC ■" : "RECORD\nVIDEO");
        btnHud.setBackgroundResource(isHudVisible ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnAc.setBackgroundResource(isAcOpen ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnCross.setBackgroundResource(isCrosshairVisible ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnRot.setBackgroundResource(rotateLockMode > 0 ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnTimer.setBackgroundResource(isTimerOpen ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
        btnEye.setBackgroundResource(isEyeShieldOn ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);

        btnDnd.setOnClickListener(v -> { toggleDnd(true); btnDnd.setBackgroundResource(isDndActive ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle); });
        btnCall.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ANSWER_PHONE_CALLS) != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Allow Call Blocker in main app first!", Toast.LENGTH_SHORT).show(); return;
            }
            boolean next = !prefs.getBoolean("call_blocker_on", false);
            prefs.edit().putBoolean("call_blocker_on", next).apply();
            btnCall.setBackgroundResource(next ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle);
            Toast.makeText(this, next ? "Call Blocker ON (Busy tone)" : "Call Blocker OFF", Toast.LENGTH_SHORT).show();
        });
        btnDns.setOnClickListener(v -> { closePanel(); openDnsOverlay(); });
        btnFw.setOnClickListener(v -> {
            if (DnsVpnService.isFirewallActive) {
                Intent stop = new Intent(this, DnsVpnService.class);
                stop.setAction(DnsVpnService.ACTION_STOP);
                startService(stop);
                btnFw.setBackgroundResource(R.drawable.bg_lg_opt_idle);
                Toast.makeText(this, "Net Firewall OFF", Toast.LENGTH_SHORT).show();
            } else {
                Intent i = new Intent(this, VpnConsentActivity.class);
                i.putExtra(DnsVpnService.EXTRA_FIREWALL_MODE, true);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                closePanel();
            }
        });
        btnShot.setOnClickListener(v -> {
            closePanel();
            Intent i = new Intent(this, ScreenCaptureActivity.class);
            i.putExtra(ScreenCaptureActivity.EXTRA_MODE, ScreenCaptureActivity.MODE_SCREENSHOT);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        btnRec.setOnClickListener(v -> {
            if (ScreenCaptureService.isRecording) {
                Intent stop = new Intent(this, ScreenCaptureService.class);
                stop.putExtra(ScreenCaptureService.EXTRA_ACTION, ScreenCaptureService.ACTION_STOP_RECORD);
                startService(stop);
                btnRec.setBackgroundResource(R.drawable.bg_lg_opt_idle);
                btnRec.setText("RECORD\nVIDEO");
            } else {
                closePanel();
                Intent rec = new Intent(this, ScreenCaptureActivity.class);
                rec.putExtra(ScreenCaptureActivity.EXTRA_MODE, ScreenCaptureActivity.MODE_RECORD);
                rec.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(rec);
            }
        });
        btnHud.setOnClickListener(v -> { toggleHudPill(); btnHud.setBackgroundResource(isHudVisible ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle); });
        btnAc.setOnClickListener(v -> { closePanel(); if (isAcOpen) closeAutoClicker(); else openAutoClicker(); });
        btnCross.setOnClickListener(v -> { closePanel(); openCrosshairStudio(); });
        btnAudio.setOnClickListener(v -> { closePanel(); openAudioFxOverlay(); });
        btnRot.setOnClickListener(v -> { cycleRotationLock(); btnRot.setBackgroundResource(rotateLockMode > 0 ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle); });
        btnTimer.setOnClickListener(v -> { toggleTimerPill(); btnTimer.setBackgroundResource(isTimerOpen ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle); });
        btnNotes.setOnClickListener(v -> { closePanel(); openNotesOverlay(); });
        btnMacros.setOnClickListener(v -> { closePanel(); openMacrosOverlay(); });
        btnCalc.setOnClickListener(v -> { closePanel(); openCalculatorOverlay(); });
        btnEye.setOnClickListener(v -> { toggleEyeShield(); btnEye.setBackgroundResource(isEyeShieldOn ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_idle); });
        panelView.findViewById(R.id.btnToolAiMode).setOnClickListener(v -> { closePanel(); openAiModeOverlay(); });
        btnLock.setOnClickListener(v -> { closePanel(); showTouchLock(); });
        btnTheme.setOnClickListener(v -> {
            currentTheme = (currentTheme + 1) % 4;
            prefs.edit().putInt("sidebar_theme", currentTheme).apply();
            // CyberPanelFrameLayout draws the pure-code crystalline frame
            String[] names = {"Cyber Cyan", "Retrio Red", "AMOLED Black", "Liquid Glass"};
            Toast.makeText(this, "Theme: " + names[currentTheme], Toast.LENGTH_SHORT).show();
        });
        btnExit.setOnClickListener(v -> stopSelf());

        // Sensitivity Slider
        SeekBar seekSens = panelView.findViewById(R.id.seekSensitivity);
        TextView tvSens = panelView.findViewById(R.id.tvSensValue);
        int curSpeed = getCurrentPointerSpeed();
        seekSens.setProgress(curSpeed + 7);
        tvSens.setText((curSpeed > 0 ? "+" : "") + curSpeed);
        seekSens.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) { int s = p - 7; tvSens.setText((s > 0 ? "+" : "") + s); }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) { applyTouchSensitivity(sb.getProgress() - 7); }
        });

        // Brightness Lock Slider (Feature 5)
        SeekBar seekBright = panelView.findViewById(R.id.seekBrightness);
        try { seekBright.setProgress(Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 160)); } catch (Exception ignored) {}
        seekBright.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) {
                if (u && Settings.System.canWrite(GameOverlayService.this)) {
                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(15, p));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {
                if (!Settings.System.canWrite(GameOverlayService.this)) {
                    Toast.makeText(GameOverlayService.this, "Allow 'Modify system settings' for Brightness Lock", Toast.LENGTH_SHORT).show();
                    Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                }
            }
        });

        // Volume Slider
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        SeekBar seekVol = panelView.findViewById(R.id.seekVolume);
        if (am != null) {
            seekVol.setMax(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            seekVol.setProgress(am.getStreamVolume(AudioManager.STREAM_MUSIC));
            seekVol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar sb, int p, boolean u) { if (u) am.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0); }
                @Override public void onStartTrackingTouch(SeekBar sb) {}
                @Override public void onStopTrackingTouch(SeekBar sb) {}
            });
        }
    }


    // ==================== AI PLAYMATE & AUTO-PLAY PILOT MODE ====================
    private void openAiModeOverlay() {
        if (isAiMinimized) { restoreAiMode(); return; }
        if (isAiOpen) return;

        aiView = LayoutInflater.from(this).inflate(R.layout.overlay_ai_mode, null);
        aiView.setBackgroundResource(getThemeDrawableRes());
        aiParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        aiParams.gravity = Gravity.CENTER;
        aiParams.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;

        aiView.findViewById(R.id.aiTitleBar).setOnTouchListener(makeDragListener(aiView, aiParams));
        aiView.findViewById(R.id.btnCloseAi).setOnClickListener(v -> closeAiModeOverlay());
        aiView.findViewById(R.id.btnAiMinimize).setOnClickListener(v -> minimizeAiMode());

        TextView tvMsg = aiView.findViewById(R.id.tvAiMessage);
        TextView btnVoice = aiView.findViewById(R.id.btnAiVoiceToggle);
        btnVoice.setText(aiHelper.isVoiceEnabled() ? "VOICE ON" : "MUTED");
        btnVoice.setOnClickListener(v -> {
            boolean next = !aiHelper.isVoiceEnabled();
            aiHelper.setVoiceEnabled(next);
            btnVoice.setText(next ? "VOICE ON" : "MUTED");
            btnVoice.setBackgroundResource(next ? R.drawable.bg_tool_btn_active : R.drawable.bg_tool_btn);
        });

        TextView btnPilot = aiView.findViewById(R.id.btnToggleAiPilot);
        btnPilot.setText(isAiPilotRunning ? " STOP AI AUTO-PLAY PILOT" : "▶ START AI AUTO-PLAY PILOT");
        btnPilot.setOnClickListener(v -> {
            if (isAiPilotRunning) {
                isAiPilotRunning = false;
                handler.removeCallbacks(aiPilotLoop);
                btnPilot.setText("▶ START AI AUTO-PLAY PILOT");
                tvMsg.setText("AI Pilot paused. You have full control!");
                aiHelper.speak("AI Pilot paused. You are in control.");
            } else {
                if (AutoClickerService.instance == null) {
                    Toast.makeText(this, "Enable 'Game Assistant Auto Clicker' in Accessibility first!", Toast.LENGTH_LONG).show();
                    Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    return;
                }
                isAiPilotRunning = true;
                btnPilot.setText(" STOP AI AUTO-PLAY PILOT");
                String[] modeNames = {"AFK Farm", "Move + Combat Tap", "Auto Loot"};
                String status = "AI Pilot active (" + modeNames[aiPlayStyle] + ")! Playing with you now — minimize me to keep watching.";
                tvMsg.setText(status);
                aiHelper.speak("AI Playmate activated! Let's play!");
                handler.post(aiPilotLoop);
            }
        });

        TextView sFarm = aiView.findViewById(R.id.btnAiStyleFarm);
        TextView sCombat = aiView.findViewById(R.id.btnAiStyleCombat);
        TextView sSkip = aiView.findViewById(R.id.btnAiStyleSkip);
        View.OnClickListener styleClick = v -> {
            if (v.getId() == R.id.btnAiStyleFarm) aiPlayStyle = 0;
            else if (v.getId() == R.id.btnAiStyleCombat) aiPlayStyle = 1;
            else aiPlayStyle = 2;
            sFarm.setBackgroundResource(aiPlayStyle == 0 ? R.drawable.bg_tool_btn_active : R.drawable.bg_tool_btn);
            sCombat.setBackgroundResource(aiPlayStyle == 1 ? R.drawable.bg_tool_btn_active : R.drawable.bg_tool_btn);
            sSkip.setBackgroundResource(aiPlayStyle == 2 ? R.drawable.bg_tool_btn_active : R.drawable.bg_tool_btn);
        };
        sFarm.setOnClickListener(styleClick); sCombat.setOnClickListener(styleClick); sSkip.setOnClickListener(styleClick);

        TextView btnVisionAi = aiView.findViewById(R.id.btnToggleVisionAi);
        btnVisionAi.setText(ScreenCaptureService.isVisionAiRunning ? " STOP OFFLINE VISION AI" : "START OFFLINE TFLITE VISION AI");
        btnVisionAi.setOnClickListener(v -> {
            if (ScreenCaptureService.isVisionAiRunning) {
                Intent stop = new Intent(this, ScreenCaptureService.class);
                stop.putExtra(ScreenCaptureService.EXTRA_ACTION, ScreenCaptureService.ACTION_STOP_VISION);
                startService(stop);
                btnVisionAi.setText("START OFFLINE TFLITE VISION AI");
                tvMsg.setText("Offline Vision AI stopped.");
            } else {
                closeAiModeOverlay();
                Intent i = new Intent(this, ScreenCaptureActivity.class);
                i.putExtra(ScreenCaptureActivity.EXTRA_MODE, ScreenCaptureActivity.MODE_AI_VISION);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            }
        });

        TextView btnLearn = aiView.findViewById(R.id.btnToggleLearnMode);
        btnLearn.setText(ScreenCaptureService.isLearningModeRunning ? "STOP LEARNING" : "LEARN FROM ME");
        btnLearn.setOnClickListener(v -> {
            if (ScreenCaptureService.isLearningModeRunning) {
                Intent stop = new Intent(this, ScreenCaptureService.class);
                stop.putExtra(ScreenCaptureService.EXTRA_ACTION, ScreenCaptureService.ACTION_STOP_VISION);
                startService(stop);
                btnLearn.setText("LEARN FROM ME");
                tvMsg.setText("Gameplay dataset saved! Upload to Colab notebook to train game_brain.tflite.");
            } else {
                closeAiModeOverlay();
                Intent i = new Intent(this, ScreenCaptureActivity.class);
                i.putExtra(ScreenCaptureActivity.EXTRA_MODE, ScreenCaptureActivity.MODE_AI_LEARN);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            }
        });

        aiView.findViewById(R.id.btnOpenHudMapper).setOnClickListener(v -> {
            closeAiModeOverlay();
            Intent i = new Intent(this, HudMapperActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });

        EditText etInput = aiView.findViewById(R.id.etAiInput);

        aiView.findViewById(R.id.btnAiSend).setOnClickListener(v -> {
            String q = etInput.getText().toString().trim();
            if (q.isEmpty()) return;
            etInput.setText("");
            sendAiPrompt(q, tvMsg);
        });

        wm.addView(aiView, aiParams);
        isAiOpen = true;
        isAiMinimized = false;
    }

    private void sendAiPrompt(String prompt, TextView tvMsg) {
        tvMsg.setText(" Thinking...");
        String apiKey = prefs.getString("gemini_api_key", "");
        float temp = statsHelper.getBatteryTempC(this);
        aiHelper.askAi(prompt, apiKey, currentFps, temp, netHelper.livePingMs, reply ->
                handler.post(() -> { if (tvMsg != null) tvMsg.setText(" " + reply); }));
    }

    private void minimizeAiMode() {
        if (!isAiOpen || aiView == null) return;
        aiView.setVisibility(View.GONE);
        isAiMinimized = true;

        aiBubbleView = new CyberAiBubbleView(this);

        aiBubbleParams = new WindowManager.LayoutParams(
                dp(62), dp(62), getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        aiBubbleParams.gravity = Gravity.TOP | Gravity.END;
        aiBubbleParams.x = dp(18);
        aiBubbleParams.y = dp(120);

        aiBubbleView.setOnTouchListener(new View.OnTouchListener() {
            int ix, iy; float dx, dy; boolean moved;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { ix = aiBubbleParams.x; iy = aiBubbleParams.y; dx = e.getRawX(); dy = e.getRawY(); moved = false; return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    if (Math.abs(e.getRawX() - dx) > 10 || Math.abs(e.getRawY() - dy) > 10) {
                        moved = true; aiBubbleParams.x = ix - (int)(e.getRawX() - dx); aiBubbleParams.y = iy + (int)(e.getRawY() - dy);
                        wm.updateViewLayout(aiBubbleView, aiBubbleParams);
                    }
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) { if (!moved) restoreAiMode(); return true; }
                return false;
            }
        });
        wm.addView(aiBubbleView, aiBubbleParams);
    }

    private void restoreAiMode() {
        if (aiBubbleView != null) { try { wm.removeView(aiBubbleView); } catch (Exception ignored) {} aiBubbleView = null; }
        if (aiView != null) aiView.setVisibility(View.VISIBLE);
        isAiMinimized = false;
    }

    private void closeAiModeOverlay() {
        isAiPilotRunning = false;
        handler.removeCallbacks(aiPilotLoop);
        if (aiBubbleView != null) { try { wm.removeView(aiBubbleView); } catch (Exception ignored) {} aiBubbleView = null; }
        if (aiView != null) { try { wm.removeView(aiView); } catch (Exception ignored) {} aiView = null; }
        isAiOpen = false;
        isAiMinimized = false;
    }

    // ==================== AUTO CLICKER + AUTO SWIPE ====================
    private void openAutoClicker() {
        if (isAcOpen) return;
        if (AutoClickerService.instance == null) {
            Toast.makeText(this, "Please enable 'Game Assistant Auto Clicker' in Accessibility Settings first!", Toast.LENGTH_LONG).show();
            Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return;
        }
        acBarView = LayoutInflater.from(this).inflate(R.layout.overlay_autoclicker, null);
        acBarParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        acBarParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        acBarParams.y = dp(70);

        acBarView.findViewById(R.id.btnAcDrag).setOnTouchListener(makeDragListener(acBarView, acBarParams));

        TextView btnPlay = acBarView.findViewById(R.id.btnAcPlay);
        TextView btnSpeed = acBarView.findViewById(R.id.btnAcSpeed);
        btnSpeed.setText(acIntervalMs + "ms");

        btnPlay.setOnClickListener(v -> {
            if (isAcRunning) {
                isAcRunning = false;
                AutoClickerService.volumeTriggerListener = null;
        closeVolumeUpTrigger();
        handler.removeCallbacks(acLoop);
                setAcTargetsTouchable(true);
                btnPlay.setText("PLAY");
            } else {
                if (acTargets.isEmpty()) addAcTapTarget();
                isAcRunning = true;
                acStepIndex = 0;
                setAcTargetsTouchable(false);
                btnPlay.setText("");
                handler.post(acLoop);
            }
        });

        acBarView.findViewById(R.id.btnAcAddTap).setOnClickListener(v -> addAcTapTarget());
        acBarView.findViewById(R.id.btnAcAddSwipe).setOnClickListener(v -> addAcSwipeTarget());
        TextView btnVolTrig = acBarView.findViewById(R.id.btnAcVolTrigger);
        btnVolTrig.setBackgroundResource(isVolTriggerArmed ? R.drawable.bg_tool_btn_active : R.drawable.bg_tool_btn);
        btnVolTrig.setOnClickListener(v -> {
            toggleVolumeUpTrigger();
            btnVolTrig.setBackgroundResource(isVolTriggerArmed ? R.drawable.bg_tool_btn_active : R.drawable.bg_tool_btn);
        });
        btnSpeed.setOnClickListener(v -> {
            int[] speeds = {50, 100, 200, 500, 1000};
            int next = speeds[0];
            for (int i = 0; i < speeds.length; i++) if (speeds[i] == acIntervalMs) { next = speeds[(i + 1) % speeds.length]; break; }
            acIntervalMs = next;
            btnSpeed.setText(acIntervalMs + "ms");
        });
        acBarView.findViewById(R.id.btnAcClear).setOnClickListener(v -> removeLastAcTarget());
        acBarView.findViewById(R.id.btnAcClose).setOnClickListener(v -> closeAutoClicker());

        wm.addView(acBarView, acBarParams);
        isAcOpen = true;
    }

    private void addAcTapTarget() {
        AcTarget t = new AcTarget();
        t.isSwipe = false;
        TextView dot = createTargetBubble(String.valueOf(acTargets.size() + 1), R.drawable.bg_target_tap);
        WindowManager.LayoutParams lp = createTargetParams(dp(140) + acTargets.size() * dp(25), dp(260));
        dot.setOnTouchListener(makeDragListener(dot, lp));
        t.startView = dot; t.startParams = lp;
        wm.addView(dot, lp);
        acTargets.add(t);
    }

    private void addAcSwipeTarget() {
        AcTarget t = new AcTarget();
        t.isSwipe = true;
        int id = acTargets.size() + 1;
        TextView sDot = createTargetBubble("S" + id, R.drawable.bg_target_swipe);
        TextView eDot = createTargetBubble("E" + id, R.drawable.bg_target_swipe);
        WindowManager.LayoutParams lp1 = createTargetParams(dp(110), dp(340));
        WindowManager.LayoutParams lp2 = createTargetParams(dp(230), dp(200));
        sDot.setOnTouchListener(makeDragListener(sDot, lp1));
        eDot.setOnTouchListener(makeDragListener(eDot, lp2));
        t.startView = sDot; t.startParams = lp1;
        t.endView = eDot; t.endParams = lp2;
        wm.addView(sDot, lp1);
        wm.addView(eDot, lp2);
        acTargets.add(t);
        Toast.makeText(this, "Drag S" + id + " (Start) & E" + id + " (End) for Auto Swipe!", Toast.LENGTH_SHORT).show();
    }

    private TextView createTargetBubble(String label, int bgRes) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(11f);
        tv.setGravity(Gravity.CENTER);
        tv.setBackgroundResource(bgRes);
        return tv;
    }

    private WindowManager.LayoutParams createTargetParams(int x, int y) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                dp(40), dp(40), getOverlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = x; lp.y = y;
        return lp;
    }

    private void setAcTargetsTouchable(boolean touchable) {
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        if (!touchable) flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        for (AcTarget t : acTargets) {
            t.startParams.flags = flags;
            try { wm.updateViewLayout(t.startView, t.startParams); } catch (Exception ignored) {}
            if (t.endView != null && t.endParams != null) {
                t.endParams.flags = flags;
                try { wm.updateViewLayout(t.endView, t.endParams); } catch (Exception ignored) {}
            }
        }
    }

    private void removeLastAcTarget() {
        if (acTargets.isEmpty()) return;
        AcTarget t = acTargets.remove(acTargets.size() - 1);
        try { wm.removeView(t.startView); } catch (Exception ignored) {}
        if (t.endView != null) { try { wm.removeView(t.endView); } catch (Exception ignored) {} }
    }


    private void toggleVolumeUpTrigger() {
        if (isVolTriggerArmed) {
            closeVolumeUpTrigger();
            Toast.makeText(this, "Volume-Up Rapid Tap OFF", Toast.LENGTH_SHORT).show();
            return;
        }
        TextView dot = createTargetBubble("V+", R.drawable.bg_target_vol);
        volTargetParams = createTargetParams(dp(220), dp(300));
        dot.setOnTouchListener(makeDragListener(dot, volTargetParams));
        volTargetView = dot;
        wm.addView(volTargetView, volTargetParams);
        isVolTriggerArmed = true;
        Toast.makeText(this, "Drag 'V+' onto Fire button! HOLD Volume Up to rapid-tap, release to stop.", Toast.LENGTH_LONG).show();
    }

    private void setVolTargetTouchable(boolean touchable) {
        if (volTargetView == null || volTargetParams == null) return;
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        if (!touchable) flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        volTargetParams.flags = flags;
        try { wm.updateViewLayout(volTargetView, volTargetParams); } catch (Exception ignored) {}
    }

    private void closeVolumeUpTrigger() {
        isVolTriggerArmed = false;
        isVolFiring = false;
        handler.removeCallbacks(volFireLoop);
        if (volTargetView != null) {
            try { wm.removeView(volTargetView); } catch (Exception ignored) {}
            volTargetView = null;
        }
    }

    private void triggerTimerAlarm() {
        Toast.makeText(this, " TIMER FINISHED! ALARM!", Toast.LENGTH_LONG).show();
        try {
            Vibrator vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vib != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib.vibrate(VibrationEffect.createWaveform(new long[]{0, 400, 200, 400, 200, 500}, -1));
                } else {
                    vib.vibrate(1200);
                }
            }
        } catch (Exception ignored) {}
        new Thread(() -> {
            try {
                ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
                for (int i = 0; i < 4; i++) {
                    tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 350);
                    Thread.sleep(450);
                }
                tg.release();
            } catch (Exception ignored) {}
        }).start();
    }

    private void closeAutoClicker() {
        isAcRunning = false;
        AutoClickerService.volumeTriggerListener = null;
        closeVolumeUpTrigger();
        handler.removeCallbacks(acLoop);
        closeVolumeUpTrigger();
        while (!acTargets.isEmpty()) removeLastAcTarget();
        if (acBarView != null && isAcOpen) {
            try { wm.removeView(acBarView); } catch (Exception ignored) {}
            acBarView = null;
        }
        isAcOpen = false;
    }

    // ==================== CROSSHAIR STUDIO (Feature 2) ====================
    private void openCrosshairStudio() {
        if (isCrossStudioOpen) return;
        crossStudioView = LayoutInflater.from(this).inflate(R.layout.overlay_crosshair_studio, null);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;

        crossStudioView.findViewById(R.id.btnCloseCrossStudio).setOnClickListener(v -> closeCrosshairStudio());
        crossStudioView.findViewById(R.id.btnToggleCrossOnOff).setOnClickListener(v -> toggleCrosshair());

        int[] styleIds = {R.id.btnCsStyle0, R.id.btnCsStyle1, R.id.btnCsStyle2, R.id.btnCsStyle3};
        for (int i = 0; i < 4; i++) {
            final int s = i;
            crossStudioView.findViewById(styleIds[i]).setOnClickListener(v -> { crossStyle = s; applyCrosshairConfig(); });
        }
        int[] colorIds = {R.id.btnCsColor0, R.id.btnCsColor1, R.id.btnCsColor2, R.id.btnCsColor3, R.id.btnCsColor4};
        for (int i = 0; i < 5; i++) {
            final int c = i;
            crossStudioView.findViewById(colorIds[i]).setOnClickListener(v -> { crossColor = c; applyCrosshairConfig(); });
        }

        SeekBar sSize = crossStudioView.findViewById(R.id.seekCsSize);
        sSize.setProgress(Math.round((crossScale - 0.5f) * 10));
        sSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) { crossScale = 0.5f + (p / 10f); applyCrosshairConfig(); }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        SeekBar sAlpha = crossStudioView.findViewById(R.id.seekCsAlpha);
        sAlpha.setProgress(crossAlpha - 50);
        sAlpha.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean u) { crossAlpha = 50 + p; applyCrosshairConfig(); }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        wm.addView(crossStudioView, lp);
        isCrossStudioOpen = true;
    }

    private void applyCrosshairConfig() {
        prefs.edit().putInt("cs_style", crossStyle).putInt("cs_color", crossColor)
                .putFloat("cs_scale", crossScale).putInt("cs_alpha", crossAlpha).apply();
        if (!isCrosshairVisible) toggleCrosshair();
        if (crosshairView != null) crosshairView.configure(crossStyle, crossColor, crossScale, crossAlpha);
    }

    private void closeCrosshairStudio() {
        if (crossStudioView != null && isCrossStudioOpen) {
            try { wm.removeView(crossStudioView); } catch (Exception ignored) {}
            crossStudioView = null;
            isCrossStudioOpen = false;
        }
    }

    // ==================== SOUND EQ & VOICE CHANGER (Features 4 & 16) ====================
    private void openAudioFxOverlay() {
        if (isAudioFxOpen) return;
        audioFxView = LayoutInflater.from(this).inflate(R.layout.overlay_audio_fx, null);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;

        audioFxView.findViewById(R.id.btnCloseAudioFx).setOnClickListener(v -> closeAudioFxOverlay());
        audioFxView.findViewById(R.id.btnEqNormal).setOnClickListener(v -> Toast.makeText(this, soundEq.applyMode(SoundEqHelper.MODE_NORMAL), Toast.LENGTH_SHORT).show());
        audioFxView.findViewById(R.id.btnEqFootsteps).setOnClickListener(v -> Toast.makeText(this, soundEq.applyMode(SoundEqHelper.MODE_FOOTSTEPS), Toast.LENGTH_SHORT).show());
        audioFxView.findViewById(R.id.btnEqBass).setOnClickListener(v -> Toast.makeText(this, soundEq.applyMode(SoundEqHelper.MODE_GUNFIRE_BASS), Toast.LENGTH_SHORT).show());

        int[] vcIds = {R.id.btnVcOff, R.id.btnVcGirl, R.id.btnVcDeep, R.id.btnVcRobot, R.id.btnVcAlien};
        int[] vcModes = {VoiceChangerHelper.FX_OFF, VoiceChangerHelper.FX_GIRL, VoiceChangerHelper.FX_DEEP, VoiceChangerHelper.FX_ROBOT, VoiceChangerHelper.FX_ALIEN};
        for (int i = 0; i < vcIds.length; i++) {
            final int mode = vcModes[i];
            audioFxView.findViewById(vcIds[i]).setOnClickListener(v -> {
                if (mode == VoiceChangerHelper.FX_OFF) {
                    voiceChanger.stop();
        closeAiModeOverlay();
        if (aiHelper != null) aiHelper.shutdown();
                    Toast.makeText(this, "Voice Changer OFF", Toast.LENGTH_SHORT).show();
                } else if (voiceChanger.start(this, mode)) {
                    Toast.makeText(this, "Voice Changer: " + voiceChanger.getFxName(mode), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Allow Microphone permission in main app first!", Toast.LENGTH_LONG).show();
                }
            });
        }

        wm.addView(audioFxView, lp);
        isAudioFxOpen = true;
    }

    private void closeAudioFxOverlay() {
        if (audioFxView != null && isAudioFxOpen) {
            try { wm.removeView(audioFxView); } catch (Exception ignored) {}
            audioFxView = null;
            isAudioFxOpen = false;
        }
    }

    // ==================== ROTATION LOCK, NIGHT EYE-SHIELD, STOPWATCH (Features 5, 7, 8) ====================
    private void cycleRotationLock() {
        rotateLockMode = (rotateLockMode + 1) % 3;
        if (rotateLockView != null) { try { wm.removeView(rotateLockView); } catch (Exception ignored) {} rotateLockView = null; }
        if (rotateLockMode == 0) {
            Toast.makeText(this, "Rotation Lock OFF (Auto)", Toast.LENGTH_SHORT).show();
            return;
        }
        rotateLockView = new View(this);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                0, 0, getOverlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        lp.screenOrientation = rotateLockMode == 1
                ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE;
        wm.addView(rotateLockView, lp);
        Toast.makeText(this, rotateLockMode == 1 ? "Locked: Landscape" : "Locked: Reverse Landscape", Toast.LENGTH_SHORT).show();
    }

    private void toggleEyeShield() {
        if (isEyeShieldOn && eyeShieldView != null) {
            try { wm.removeView(eyeShieldView); } catch (Exception ignored) {}
            eyeShieldView = null;
            isEyeShieldOn = false;
            Toast.makeText(this, "Night Eye-Shield OFF", Toast.LENGTH_SHORT).show();
            return;
        }
        eyeShieldView = new View(this);
        eyeShieldView.setBackgroundColor(Color.argb(65, 255, 140, 20));
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                getOverlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        wm.addView(eyeShieldView, lp);
        isEyeShieldOn = true;
        Toast.makeText(this, "Night Eye-Shield ON", Toast.LENGTH_SHORT).show();
    }

    private void toggleTimerPill() {
        if (isTimerOpen && timerPillView != null) {
            try { wm.removeView(timerPillView); } catch (Exception ignored) {}
            timerPillView = null;
            isTimerOpen = false;
            isTimerRunning = false;
            return;
        }
        timerPillView = new TextView(this);
        timerPillView.setBackgroundResource(R.drawable.bg_hud_pill);
        timerPillView.setTextColor(Color.parseColor("#FF9100"));
        timerPillView.setTextSize(11f);
        timerPillView.setPadding(dp(10), dp(4), dp(10), dp(4));
        countdownPresetIdx = 1;
        isCountdownMode = true;
        timerSeconds = countdownPresets[countdownPresetIdx];
        isTimerRunning = true;
        updateTimerPillText();

        timerPillParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        timerPillParams.gravity = Gravity.TOP | Gravity.END;
        timerPillParams.x = dp(20);
        timerPillParams.y = dp(28);

        timerPillView.setOnClickListener(v -> {
            if (isCountdownMode && timerSeconds == 0) {
                timerSeconds = countdownPresets[countdownPresetIdx];
                isTimerRunning = true;
            } else {
                isTimerRunning = !isTimerRunning;
            }
            updateTimerPillText();
        });
        timerPillView.setOnLongClickListener(v -> {
            countdownPresetIdx = (countdownPresetIdx + 1) % countdownPresets.length;
            long preset = countdownPresets[countdownPresetIdx];
            isCountdownMode = (preset > 0);
            timerSeconds = preset;
            isTimerRunning = true;
            updateTimerPillText();
            Toast.makeText(this, isCountdownMode ? ("Countdown Alarm: " + (preset >= 60 ? (preset / 60) + " min" : preset + " sec")) : "Stopwatch Mode", Toast.LENGTH_SHORT).show();
            return true;
        });
        wm.addView(timerPillView, timerPillParams);
        isTimerOpen = true;
        Toast.makeText(this, "Timer Started (1m Alarm). Tap=Pause, Long-press=Change 30s/1m/3m/5m/Stopwatch!", Toast.LENGTH_LONG).show();
    }

    private void updateTimerPillText() {
        if (timerPillView == null) return;
        long m = timerSeconds / 60;
        long s = timerSeconds % 60;
        timerPillView.setText(String.format(Locale.US, "%s %02d:%02d", isTimerRunning ? "TMR" : "PAUSE", m, s));
    }

    // ==================== QUICK CHAT MACROS (Feature 9) ====================
    private void openMacrosOverlay() {
        if (isMacrosOpen) return;
        macrosView = LayoutInflater.from(this).inflate(R.layout.overlay_macros, null);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;

        macrosView.findViewById(R.id.btnCloseMacros).setOnClickListener(v -> closeMacrosOverlay());
        LinearLayout llList = macrosView.findViewById(R.id.llMacroList);
        EditText etNew = macrosView.findViewById(R.id.etNewMacro);

        macrosView.findViewById(R.id.btnAddMacro).setOnClickListener(v -> {
            String msg = etNew.getText().toString().trim();
            if (msg.isEmpty()) return;
            Set<String> set = new HashSet<>(prefs.getStringSet("chat_macros", getDefaultMacros()));
            set.add(msg);
            prefs.edit().putStringSet("chat_macros", set).apply();
            etNew.setText("");
            refreshMacrosList(llList);
        });

        refreshMacrosList(llList);
        wm.addView(macrosView, lp);
        isMacrosOpen = true;
    }

    private Set<String> getDefaultMacros() {
        Set<String> d = new HashSet<>();
        d.add("Enemy ahead! Watch out!");
        d.add("Revive me please!");
        d.add("Rush together now!");
        d.add("Drop ammo / medkit!");
        return d;
    }

    private void refreshMacrosList(LinearLayout container) {
        container.removeAllViews();
        Set<String> macros = prefs.getStringSet("chat_macros", getDefaultMacros());
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        for (String m : macros) {
            TextView tv = new TextView(this);
            tv.setText("  " + m);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(11.5f);
            tv.setBackgroundResource(R.drawable.bg_tool_btn);
            tv.setPadding(dp(10), dp(7), dp(10), dp(7));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(5);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> {
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("GameMacro", m));
                Toast.makeText(this, "Copied! Paste in game chat.", Toast.LENGTH_SHORT).show();
                closeMacrosOverlay();
            });
            container.addView(tv);
        }
    }

    private void closeMacrosOverlay() {
        if (macrosView != null && isMacrosOpen) {
            try { wm.removeView(macrosView); } catch (Exception ignored) {}
            macrosView = null;
            isMacrosOpen = false;
        }
    }

    // ==================== FLOATING MINI CALCULATOR (Feature 20) ====================
    private void openCalculatorOverlay() {
        if (isCalcOpen) return;
        calcView = LayoutInflater.from(this).inflate(R.layout.overlay_calculator, null);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = dp(40); lp.y = dp(100);

        calcView.findViewById(R.id.calcTitleBar).setOnTouchListener(makeDragListener(calcView, lp));
        calcView.findViewById(R.id.btnCloseCalc).setOnClickListener(v -> closeCalculatorOverlay());

        TextView tvDisp = calcView.findViewById(R.id.tvCalcDisplay);
        GridLayout grid = calcView.findViewById(R.id.calcGrid);
        String[] keys = {"7","8","9","/","4","5","6","*","1","2","3","-","C","0","=","+"};
        final double[] firstVal = {0};
        final String[] op = {""};
        final boolean[] resetNext = {true};

        for (String k : keys) {
            TextView b = new TextView(this);
            b.setText(k);
            b.setTextColor(k.equals("=") ? Color.parseColor("#00E676") : (k.equals("C") ? Color.parseColor("#FF3D57") : Color.WHITE));
            b.setTextSize(14f);
            b.setGravity(Gravity.CENTER);
            b.setBackgroundResource(R.drawable.bg_tool_btn);
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = dp(50); glp.height = dp(40);
            glp.setMargins(dp(3), dp(3), dp(3), dp(3));
            b.setLayoutParams(glp);

            b.setOnClickListener(v -> {
                String cur = tvDisp.getText().toString();
                if (k.equals("C")) {
                    tvDisp.setText("0"); firstVal[0] = 0; op[0] = ""; resetNext[0] = true;
                } else if ("+-*/".contains(k)) {
                    try { firstVal[0] = Double.parseDouble(cur); } catch (Exception ignored) {}
                    op[0] = k; resetNext[0] = true;
                } else if (k.equals("=")) {
                    try {
                        double second = Double.parseDouble(cur);
                        double res = second;
                        if (op[0].equals("+")) res = firstVal[0] + second;
                        else if (op[0].equals("-")) res = firstVal[0] - second;
                        else if (op[0].equals("*")) res = firstVal[0] * second;
                        else if (op[0].equals("/") && second != 0) res = firstVal[0] / second;
                        tvDisp.setText(res == (long) res ? String.valueOf((long) res) : String.format(Locale.US, "%.2f", res));
                    } catch (Exception ignored) {}
                    op[0] = ""; resetNext[0] = true;
                } else {
                    tvDisp.setText(resetNext[0] || cur.equals("0") ? k : cur + k);
                    resetNext[0] = false;
                }
            });
            grid.addView(b);
        }

        wm.addView(calcView, lp);
        isCalcOpen = true;
    }

    private void closeCalculatorOverlay() {
        if (calcView != null && isCalcOpen) {
            try { wm.removeView(calcView); } catch (Exception ignored) {}
            calcView = null;
            isCalcOpen = false;
        }
    }

    // ==================== PINNED NOTE HUD (Feature 20) ====================
    private void pinNoteToScreen(String title, String body) {
        if (pinnedNoteView != null) { try { wm.removeView(pinnedNoteView); } catch (Exception ignored) {} pinnedNoteView = null; }
        pinnedNoteView = new TextView(this);
        pinnedNoteView.setBackgroundResource(R.drawable.bg_hud_pill);
        pinnedNoteView.setTextColor(Color.WHITE);
        pinnedNoteView.setTextSize(10.5f);
        pinnedNoteView.setPadding(dp(10), dp(6), dp(10), dp(6));
        pinnedNoteView.setText(" " + title + "\n" + body + "\n(Long-press to close)");

        pinnedNoteParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        pinnedNoteParams.gravity = Gravity.TOP | Gravity.START;
        pinnedNoteParams.x = dp(20); pinnedNoteParams.y = dp(80);
        pinnedNoteView.setOnTouchListener(makeDragListener(pinnedNoteView, pinnedNoteParams));
        pinnedNoteView.setOnLongClickListener(v -> {
            try { wm.removeView(pinnedNoteView); } catch (Exception ignored) {}
            pinnedNoteView = null;
            return true;
        });
        wm.addView(pinnedNoteView, pinnedNoteParams);
    }

    // ==================== SMART SLIDER, MINI WINDOW, DNS, NOTES, BOOST ====================
    private void updatePanelGameLogo() {
        if (panelView == null || !isPanelOpen) return;
        ImageView ivLogo = panelView.findViewById(R.id.ivPanelGameLogo);
        if (ivLogo == null) return;

        // Priority 1: Live foreground app/game from AccessibilityService, Priority 2: Launched game from V-Space Console
        String livePkg = AutoClickerService.currentForegroundPackage;
        String targetPkg = (livePkg != null && !livePkg.isEmpty()) ? livePkg : activeGamePkg;

        if (targetPkg != null && targetPkg.equals(lastShownLogoPkg)) return;

        // Perfect circular clip for any square/adaptive game icon
        ivLogo.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        ivLogo.setClipToOutline(true);

        if (targetPkg != null && !targetPkg.isEmpty()) {
            try {
                android.graphics.drawable.Drawable appIcon = getPackageManager().getApplicationIcon(targetPkg);
                ivLogo.setImageDrawable(appIcon);
                lastShownLogoPkg = targetPkg;
                return;
            } catch (Exception ignored) {}
        }
        ivLogo.setImageResource(R.drawable.ic_app_logo_circle);
        lastShownLogoPkg = "";
    }

    private void populateSmartAppsBar() {
        if (panelView == null) return;
        LinearLayout bar = panelView.findViewById(R.id.llSmartAppsBar);
        bar.removeAllViews();
        PackageManager pm = getPackageManager();
        Set<String> savedApps = new HashSet<>(prefs.getStringSet("smart_slider_apps", new HashSet<>()));

        // Auto-detect popular floating apps on first launch so dock looks rich immediately
        if (savedApps.isEmpty()) {
            String[] defaults = {
                "com.android.chrome",
                "com.google.android.youtube",
                "com.whatsapp",
                "com.discord",
                "org.telegram.messenger"
            };
            for (String p : defaults) {
                try {
                    pm.getApplicationInfo(p, 0);
                    savedApps.add(p);
                } catch (Exception ignored) {}
            }
        }

        int addedCount = 0;
        for (String pkg : savedApps) {
            try {
                ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
                ImageView iv = new ImageView(this);
                iv.setImageDrawable(pm.getApplicationIcon(info));
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(26), dp(26));
                lp.rightMargin = dp(6);
                iv.setLayoutParams(lp);
                iv.setOnClickListener(v -> { closePanel(); launchAppInFloatingMode(pkg); });
                iv.setOnLongClickListener(v -> {
                    Set<String> updated = new HashSet<>(prefs.getStringSet("smart_slider_apps", new HashSet<>()));
                    updated.remove(pkg);
                    prefs.edit().putStringSet("smart_slider_apps", updated).apply();
                    populateSmartAppsBar();
                    return true;
                });
                bar.addView(iv);
                addedCount++;
            } catch (Exception ignored) {}
        }

        // Built-in glossy quick-tool icons so the bottom dock always has 5 crisp shortcuts
        if (addedCount < 5) {
            addDockShortcut(bar, "W", R.drawable.bg_dock_icon_web, Color.WHITE, () -> { closePanel(); openMiniFloatingWindow("https://www.google.com"); });
            addDockShortcut(bar, "YT", R.drawable.bg_dock_icon_yt, Color.parseColor("#FF0000"), () -> { closePanel(); openMiniFloatingWindow("https://m.youtube.com"); });
            addDockShortcut(bar, "N", R.drawable.bg_dock_icon_notes, Color.WHITE, () -> { closePanel(); openNotesOverlay(); });
            addDockShortcut(bar, "C", R.drawable.bg_dock_icon_calc, Color.WHITE, () -> { closePanel(); openCalculatorOverlay(); });
            addDockShortcut(bar, "T", R.drawable.bg_dock_icon_timer, Color.parseColor("#181924"), () -> { closePanel(); toggleTimerPill(); });
        }

        TextView btnAdd = new TextView(this);
        btnAdd.setText("+"); btnAdd.setTextColor(Color.parseColor("#C8A2FF")); btnAdd.setTextSize(17f);
        btnAdd.setGravity(Gravity.CENTER); btnAdd.setBackgroundResource(R.drawable.bg_dock_icon_add);
        btnAdd.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(26)));
        btnAdd.setOnClickListener(v -> { closePanel(); openSmartAppPickerOverlay(); });
        bar.addView(btnAdd);
    }

    private void addDockShortcut(LinearLayout bar, String label, int bgRes, int txtColor, Runnable action) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(txtColor);
        tv.setTextSize(10f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setBackgroundResource(bgRes);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(26), dp(26));
        lp.rightMargin = dp(6);
        tv.setLayoutParams(lp);
        tv.setOnClickListener(v -> action.run());
        bar.addView(tv);
    }

    private void launchAppInFloatingMode(String pkg) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch == null) return;
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        try {
            ActivityOptions opts = ActivityOptions.makeBasic();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                int w = getResources().getDisplayMetrics().widthPixels;
                int h = getResources().getDisplayMetrics().heightPixels;
                opts.setLaunchBounds(new Rect(dp(24), dp(80), Math.min(w - dp(24), dp(340)), Math.min(h - dp(80), dp(540))));
            }
            startActivity(launch, opts.toBundle());
        } catch (Exception e) { startActivity(launch); }
    }

    private void openSmartAppPickerOverlay() {
        if (isAppPickerOpen) return;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_panel_glass);
        root.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("ADD APP TO SMART SLIDER"); title.setTextColor(Color.parseColor("#00E5FF")); title.setTextSize(12.5f);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = new TextView(this);
        close.setText(""); close.setTextColor(Color.WHITE); close.setGravity(Gravity.CENTER);
        close.setBackgroundResource(R.drawable.bg_tool_btn); close.setLayoutParams(new LinearLayout.LayoutParams(dp(28), dp(28)));
        close.setOnClickListener(v -> closeSmartAppPickerOverlay());
        header.addView(title); header.addView(close); root.addView(header);

        ScrollView sv = new ScrollView(this);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(dp(280), dp(320)); svLp.topMargin = dp(8); sv.setLayoutParams(svLp);
        LinearLayout listLayout = new LinearLayout(this); listLayout.setOrientation(LinearLayout.VERTICAL);

        PackageManager pm = getPackageManager();
        List<GameItem> launchable = new ArrayList<>();
        for (ApplicationInfo app : pm.getInstalledApplications(0)) {
            if (pm.getLaunchIntentForPackage(app.packageName) != null && !app.packageName.equals(getPackageName())) {
                launchable.add(new GameItem(pm.getApplicationLabel(app).toString(), app.packageName, null));
            }
        }
        Collections.sort(launchable, (a, b) -> a.name.compareToIgnoreCase(b.name));
        for (GameItem item : launchable) {
            TextView row = new TextView(this);
            row.setText(item.name); row.setTextColor(Color.WHITE); row.setTextSize(12f);
            row.setBackgroundResource(R.drawable.bg_tool_btn); row.setPadding(dp(10), dp(8), dp(10), dp(8));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(4); row.setLayoutParams(rlp);
            row.setOnClickListener(v -> {
                Set<String> saved = new HashSet<>(prefs.getStringSet("smart_slider_apps", new HashSet<>()));
                saved.add(item.packageName);
                prefs.edit().putStringSet("smart_slider_apps", saved).apply();
                closeSmartAppPickerOverlay(); openPanel();
            });
            listLayout.addView(row);
        }
        sv.addView(listLayout); root.addView(sv);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;
        appPickerView = root; wm.addView(appPickerView, lp); isAppPickerOpen = true;
    }

    private void closeSmartAppPickerOverlay() {
        if (appPickerView != null && isAppPickerOpen) {
            try { wm.removeView(appPickerView); } catch (Exception ignored) {}
            appPickerView = null; isAppPickerOpen = false;
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void openMiniFloatingWindow(String initialUrl) {
        if (isMiniMinimized) { restoreMiniWindow(); return; }
        if (isMiniWinOpen) return;
        miniWinView = LayoutInflater.from(this).inflate(R.layout.overlay_mini_window, null);
        miniWinParams = new WindowManager.LayoutParams(
                dp(300), dp(360), getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        miniWinParams.gravity = Gravity.TOP | Gravity.START;
        miniWinParams.x = dp(24); miniWinParams.y = dp(90);

        miniWinView.findViewById(R.id.miniTitleBar).setOnTouchListener(makeDragListener(miniWinView, miniWinParams));
        miniWinView.findViewById(R.id.btnMiniClose).setOnClickListener(v -> closeMiniFloatingWindow());
        miniWinView.findViewById(R.id.btnMiniMinimize).setOnClickListener(v -> minimizeMiniWindow());

        WebView webView = miniWinView.findViewById(R.id.miniWebView);
        WebSettings ws = webView.getSettings(); ws.setJavaScriptEnabled(true); ws.setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient()); webView.loadUrl(initialUrl);

        EditText etUrl = miniWinView.findViewById(R.id.etMiniUrl);
        miniWinView.findViewById(R.id.btnMiniGo).setOnClickListener(v -> {
            String q = etUrl.getText().toString().trim();
            if (q.isEmpty()) return;
            if (!q.startsWith("http://") && !q.startsWith("https://")) {
                q = (q.contains(".") && !q.contains(" ")) ? "https://" + q : "https://www.google.com/search?q=" + Uri.encode(q);
            }
            webView.loadUrl(q);
        });
        wm.addView(miniWinView, miniWinParams); isMiniWinOpen = true; isMiniMinimized = false;
    }

    private void minimizeMiniWindow() {
        if (!isMiniWinOpen || miniWinView == null) return;
        miniWinView.setVisibility(View.GONE); isMiniMinimized = true;
        miniBubbleView = new TextView(this);
        miniBubbleView.setText("MINI"); miniBubbleView.setTextColor(Color.parseColor("#061018"));
        miniBubbleView.setTextSize(10f); miniBubbleView.setGravity(Gravity.CENTER);
        miniBubbleView.setBackgroundResource(R.drawable.bg_boost_btn);
        miniBubbleParams = new WindowManager.LayoutParams(
                dp(46), dp(46), getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        miniBubbleParams.gravity = Gravity.TOP | Gravity.START;
        miniBubbleParams.x = miniWinParams.x; miniBubbleParams.y = miniWinParams.y;
        miniBubbleView.setOnTouchListener(new View.OnTouchListener() {
            int ix, iy; float dx, dy; boolean moved;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { ix = miniBubbleParams.x; iy = miniBubbleParams.y; dx = e.getRawX(); dy = e.getRawY(); moved = false; return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    if (Math.abs(e.getRawX() - dx) > 10 || Math.abs(e.getRawY() - dy) > 10) {
                        moved = true; miniBubbleParams.x = ix + (int)(e.getRawX() - dx); miniBubbleParams.y = iy + (int)(e.getRawY() - dy);
                        wm.updateViewLayout(miniBubbleView, miniBubbleParams);
                    }
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) { if (!moved) restoreMiniWindow(); return true; }
                return false;
            }
        });
        wm.addView(miniBubbleView, miniBubbleParams);
    }

    private void restoreMiniWindow() {
        if (miniBubbleView != null) { try { wm.removeView(miniBubbleView); } catch (Exception ignored) {} miniBubbleView = null; }
        if (miniWinView != null) miniWinView.setVisibility(View.VISIBLE);
        isMiniMinimized = false;
    }

    private void closeMiniFloatingWindow() {
        if (miniBubbleView != null) { try { wm.removeView(miniBubbleView); } catch (Exception ignored) {} miniBubbleView = null; }
        if (miniWinView != null) { try { wm.removeView(miniWinView); } catch (Exception ignored) {} miniWinView = null; }
        isMiniWinOpen = false; isMiniMinimized = false;
    }

    private void openDnsOverlay() {
        if (isDnsOpen) return;
        dnsView = LayoutInflater.from(this).inflate(R.layout.overlay_dns, null);
        WindowManager.LayoutParams dpParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        dpParams.gravity = Gravity.CENTER;

        TextView tvStatus = dnsView.findViewById(R.id.tvDnsStatus);
        LinearLayout llResults = dnsView.findViewById(R.id.llDnsResults);
        TextView btnTest = dnsView.findViewById(R.id.btnTestAutoDns);
        tvStatus.setText(DnsVpnService.isDnsActive ? ("Active DNS: " + DnsVpnService.activeDnsName) : "Active DNS: Default");
        dnsView.findViewById(R.id.btnCloseDns).setOnClickListener(v -> closeDnsOverlay());
        dnsView.findViewById(R.id.btnDisableDns).setOnClickListener(v -> {
            Intent stop = new Intent(this, DnsVpnService.class); stop.setAction(DnsVpnService.ACTION_STOP); startService(stop);
            tvStatus.setText("Active DNS: Default");
        });
        btnTest.setOnClickListener(v -> {
            btnTest.setText("TESTING ALL DNS..."); btnTest.setEnabled(false); llResults.removeAllViews();
            new Thread(() -> {
                List<NetworkStatsHelper.DnsOption> tested = NetworkStatsHelper.testAllDnsSpeeds();
                handler.post(() -> {
                    if (dnsView == null || !isDnsOpen) return;
                    btnTest.setText("TEST DNS SPEED & AUTO-SELECT BEST"); btnTest.setEnabled(true);
                    NetworkStatsHelper.DnsOption best = tested.isEmpty() ? null : tested.get(0);
                    for (int i = 0; i < tested.size(); i++) {
                        NetworkStatsHelper.DnsOption opt = tested.get(i);
                        TextView row = new TextView(this);
                        row.setText((i == 0 ? " " : "") + opt.name + " (" + opt.primary + ") — " + (opt.pingMs < 9000 ? opt.pingMs + "ms" : "Timeout"));
                        row.setTextColor(i == 0 ? Color.parseColor("#00E676") : Color.WHITE); row.setTextSize(11f);
                        row.setBackgroundResource(i == 0 ? R.drawable.bg_tool_btn_active : R.drawable.bg_tool_btn);
                        row.setPadding(dp(10), dp(7), dp(10), dp(7));
                        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        rlp.bottomMargin = dp(4); row.setLayoutParams(rlp);
                        row.setOnClickListener(rv -> applySelectedDns(opt));
                        llResults.addView(row);
                    }
                    if (best != null && best.pingMs < 9000) {
                        tvStatus.setText("Auto-Selected: " + best.name + " (" + best.pingMs + "ms)");
                        applySelectedDns(best);
                    }
                });
            }).start();
        });
        wm.addView(dnsView, dpParams); isDnsOpen = true; updateStatsUI();
    }

    private void applySelectedDns(NetworkStatsHelper.DnsOption opt) {
        Intent i = new Intent(this, VpnConsentActivity.class);
        i.putExtra(DnsVpnService.EXTRA_DNS_NAME, opt.name);
        i.putExtra(DnsVpnService.EXTRA_DNS_PRIMARY, opt.primary);
        i.putExtra(DnsVpnService.EXTRA_DNS_SECONDARY, opt.secondary);
        i.putExtra(DnsVpnService.EXTRA_FIREWALL_MODE, false);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    private void closeDnsOverlay() {
        if (dnsView != null && isDnsOpen) { try { wm.removeView(dnsView); } catch (Exception ignored) {} dnsView = null; isDnsOpen = false; }
    }

    private void openNotesOverlay() {
        if (isNotesOpen) return;
        notesView = LayoutInflater.from(this).inflate(R.layout.overlay_notes, null);
        editingNoteIndex = -1;
        WindowManager.LayoutParams np = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT);
        np.gravity = Gravity.CENTER;
        np.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;

        EditText etTitle = notesView.findViewById(R.id.etNoteTitle);
        EditText etBody = notesView.findViewById(R.id.etNoteBody);
        LinearLayout llList = notesView.findViewById(R.id.llNotesList);

        notesView.findViewById(R.id.btnCloseNotes).setOnClickListener(v -> closeNotesOverlay());
        notesView.findViewById(R.id.btnNewNote).setOnClickListener(v -> { editingNoteIndex = -1; etTitle.setText(""); etBody.setText(""); });
        notesView.findViewById(R.id.btnSaveNote).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String body = etBody.getText().toString().trim();
            if (title.isEmpty() && body.isEmpty()) return;
            if (title.isEmpty()) title = "Untitled Note";
            saveNote(title, body);
            refreshNotesList(llList, etTitle, etBody);
            Toast.makeText(this, "Note Saved!", Toast.LENGTH_SHORT).show();
        });
        notesView.findViewById(R.id.btnPinNote).setOnClickListener(v -> {
            String t = etTitle.getText().toString().trim();
            String b = etBody.getText().toString().trim();
            if (t.isEmpty() && b.isEmpty()) { Toast.makeText(this, "Open or write a note to pin!", Toast.LENGTH_SHORT).show(); return; }
            pinNoteToScreen(t.isEmpty() ? "Note" : t, b);
            closeNotesOverlay();
        });
        notesView.findViewById(R.id.btnDeleteNote).setOnClickListener(v -> {
            if (editingNoteIndex >= 0) { deleteNote(editingNoteIndex); editingNoteIndex = -1; etTitle.setText(""); etBody.setText(""); refreshNotesList(llList, etTitle, etBody); }
        });
        refreshNotesList(llList, etTitle, etBody);
        wm.addView(notesView, np); isNotesOpen = true;
    }

    private void closeNotesOverlay() {
        if (notesView != null && isNotesOpen) { try { wm.removeView(notesView); } catch (Exception ignored) {} notesView = null; isNotesOpen = false; }
    }

    private JSONArray getSavedNotesArray() {
        try { return new JSONArray(prefs.getString("game_notes_json", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    private void saveNote(String title, String body) {
        try {
            JSONArray arr = getSavedNotesArray();
            JSONObject obj = new JSONObject(); obj.put("title", title); obj.put("body", body);
            if (editingNoteIndex >= 0 && editingNoteIndex < arr.length()) arr.put(editingNoteIndex, obj);
            else { arr.put(obj); editingNoteIndex = arr.length() - 1; }
            prefs.edit().putString("game_notes_json", arr.toString()).apply();
        } catch (Exception ignored) {}
    }
    private void deleteNote(int idx) {
        try {
            JSONArray arr = getSavedNotesArray(); JSONArray next = new JSONArray();
            for (int i = 0; i < arr.length(); i++) if (i != idx) next.put(arr.get(i));
            prefs.edit().putString("game_notes_json", next.toString()).apply();
        } catch (Exception ignored) {}
    }
    private void refreshNotesList(LinearLayout container, EditText etTitle, EditText etBody) {
        container.removeAllViews();
        JSONArray arr = getSavedNotesArray();
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i;
            JSONObject obj = arr.optJSONObject(i); if (obj == null) continue;
            String title = obj.optString("title", "Note"), body = obj.optString("body", "");
            LinearLayout item = new LinearLayout(this); item.setOrientation(LinearLayout.VERTICAL);
            item.setBackgroundResource(R.drawable.bg_tool_btn); item.setPadding(dp(10), dp(6), dp(10), dp(6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(5); item.setLayoutParams(lp);
            TextView tvT = new TextView(this); tvT.setText(title); tvT.setTextColor(Color.parseColor("#00E5FF")); tvT.setTextSize(12f);
            TextView tvB = new TextView(this); tvB.setText(body); tvB.setTextColor(Color.parseColor("#B0BACF")); tvB.setTextSize(10f); tvB.setMaxLines(1);
            item.addView(tvT); item.addView(tvB);
            item.setOnClickListener(v -> { editingNoteIndex = idx; etTitle.setText(title); etBody.setText(body); });
            container.addView(item);
        }
    }

    private View.OnTouchListener makeDragListener(View view, WindowManager.LayoutParams params) {
        return new View.OnTouchListener() {
            int ix, iy; float dx, dy;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { ix = params.x; iy = params.y; dx = e.getRawX(); dy = e.getRawY(); return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    params.x = ix + (int)(e.getRawX() - dx); params.y = iy + (int)(e.getRawY() - dy);
                    try { wm.updateViewLayout(view, params); } catch (Exception ignored) {}
                    return true;
                }
                return false;
            }
        };
    }

    private void refreshFpsButtons(TextView b60, TextView b90, TextView b120) {
        b60.setBackgroundResource(targetFps == 60 ? R.drawable.bg_mode_pill_active : R.drawable.bg_mode_pill_idle);
        b90.setBackgroundResource(targetFps == 90 ? R.drawable.bg_mode_pill_active : R.drawable.bg_mode_pill_idle);
        applyHyperBoostTheme(-1);
    }

    private void applyRefreshRateToParams(WindowManager.LayoutParams lp, int fps) {
        if (lp == null) return;
        lp.preferredRefreshRate = (float) fps;
        try {
            Display d = wm.getDefaultDisplay();
            if (d != null) {
                Display.Mode best = null; float diff = Float.MAX_VALUE;
                for (Display.Mode m : d.getSupportedModes()) {
                    float df = Math.abs(m.getRefreshRate() - fps);
                    if (df < diff) { diff = df; best = m; }
                }
                if (best != null) lp.preferredDisplayModeId = best.getModeId();
            }
        } catch (Exception ignored) {}
    }

    private void applyFpsTarget(int fps, boolean showToast) {
        if (edgeHandleView != null && handleParams != null) { applyRefreshRateToParams(handleParams, fps); try { wm.updateViewLayout(edgeHandleView, handleParams); } catch (Exception ignored) {} }
        if (panelView != null && panelParams != null && isPanelOpen) { applyRefreshRateToParams(panelParams, fps); try { wm.updateViewLayout(panelView, panelParams); } catch (Exception ignored) {} }
        if (fps >= 90) acquireGameWakeLock();
        if (showToast) Toast.makeText(this, "Display Refresh Locked to " + fps + " FPS!", Toast.LENGTH_SHORT).show();
    }

    private int getCurrentPointerSpeed() {
        try { return Settings.System.getInt(getContentResolver(), "pointer_speed", 0); } catch (Exception e) { return prefs.getInt("saved_pointer_speed", 0); }
    }

    private void applyTouchSensitivity(int speed) {
        prefs.edit().putInt("saved_pointer_speed", speed).apply();
        if (!Settings.System.canWrite(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); return;
        }
        try { Settings.System.putInt(getContentResolver(), "pointer_speed", speed); Toast.makeText(this, "Touch Sensitivity Updated!", Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
    }

    private String performRealBoostAndOptimize() {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        PackageManager pm = getPackageManager();
        if (am == null || pm == null) return "Boost unavailable";
        long beforeFreeMb = statsHelper.getFreeRamMb(this);
        int clearedCount = 0;
        for (ApplicationInfo app : pm.getInstalledApplications(0)) {
            if ((app.flags & ApplicationInfo.FLAG_SYSTEM) == 0 && !app.packageName.equals(getPackageName())) {
                try { am.killBackgroundProcesses(app.packageName); clearedCount++; } catch (Exception ignored) {}
            }
        }
        handler.post(() -> { if (!isDndActive) toggleDnd(false); acquireGameWakeLock(); applyFpsTarget(targetFps, false); });
        System.gc();
        try { Thread.sleep(350); } catch (InterruptedException ignored) {}
        long afterFreeMb = statsHelper.getFreeRamMb(this);
        long freedMb = Math.max(0, afterFreeMb - beforeFreeMb);
        return freedMb > 0
                ? String.format(Locale.US, "Boosted! +%d MB RAM freed • %d apps cleared", freedMb, clearedCount)
                : String.format(Locale.US, "Optimized! %d bg apps cleared • Free: %d MB", clearedCount, afterFreeMb);
    }

    private void acquireGameWakeLock() {
        try {
            if (gameWakeLock == null) {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                if (pm != null) gameWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GameAssistant::ProGamerLock");
            }
            if (gameWakeLock != null && !gameWakeLock.isHeld()) gameWakeLock.acquire(2 * 60 * 60 * 1000L);
        } catch (Exception ignored) {}
    }

    private void releaseGameWakeLock() {
        try { if (gameWakeLock != null && gameWakeLock.isHeld()) gameWakeLock.release(); } catch (Exception ignored) {}
    }

    private int activeHbTab = 0;

    private void refreshModeButtons(TextView low, TextView bal, TextView pro) {
        low.setBackgroundResource(currentMode == 0 ? R.drawable.bg_lg_mode_ice : 0);
        bal.setBackgroundResource(currentMode == 1 ? R.drawable.bg_lg_mode_mint : 0);
        pro.setBackgroundResource(currentMode == 2 ? R.drawable.bg_lg_mode_crimson : 0);
        low.setTextColor(currentMode == 0 ? Color.WHITE : Color.parseColor("#CCFFFFFF"));
        bal.setTextColor(currentMode == 1 ? Color.WHITE : Color.parseColor("#CCFFFFFF"));
        pro.setTextColor(currentMode == 2 ? Color.WHITE : Color.parseColor("#CCFFFFFF"));
        applyHyperBoostTheme(-1);
    }

    private void applyHyperBoostTheme(int newTab) {
        if (newTab >= 0) activeHbTab = newTab;
        if (panelView == null) return;
        int accent = currentMode == 0 ? Color.parseColor("#38E8FF")
                : (currentMode == 2 ? Color.parseColor("#FF2E55") : Color.parseColor("#34D399"));
        int optBg = currentMode == 0 ? R.drawable.bg_lg_opt_ice
                : (currentMode == 2 ? R.drawable.bg_lg_opt_crimson : R.drawable.bg_lg_opt_mint);

        HyperBoostGaugeView gFps = panelView.findViewById(R.id.gaugeFps);
        HyperBoostGaugeView gNet = panelView.findViewById(R.id.gaugeNet);
        if (gFps != null) gFps.setAccentColor(accent);
        if (gNet != null) gNet.setAccentColor(accent);

        int[] tabWraps = {R.id.tabHbPerf, R.id.tabHbTune, R.id.tabHbTools, R.id.tabHbApps};
        int[] tvTabs = {R.id.tvTabPerf, R.id.tvTabTune, R.id.tvTabTools, R.id.tvTabApps};
        int[] ivTabs = {R.id.ivTabPerf, R.id.ivTabTune, R.id.ivTabTools, R.id.ivTabApps};
        for (int i = 0; i < 4; i++) {
            View wrap = panelView.findViewById(tabWraps[i]);
            TextView tv = panelView.findViewById(tvTabs[i]);
            ImageView iv = panelView.findViewById(ivTabs[i]);
            boolean sel = (i == activeHbTab);
            if (wrap != null) wrap.setBackgroundResource(sel ? optBg : 0);
            if (tv != null) tv.setTextColor(sel ? Color.WHITE : Color.parseColor("#CCFFFFFF"));
            if (iv != null) {
                iv.setAlpha(sel ? 1f : 0.72f);
                iv.setColorFilter(Color.WHITE);
            }
        }

        boolean ultra = prefs.getBoolean("ultra_touch", true);
        TextView tStd = panelView.findViewById(R.id.btnTouchStd);
        TextView tUlt = panelView.findViewById(R.id.btnTouchUltra);
        if (tStd != null && tUlt != null) {
            tStd.setBackgroundResource(ultra ? R.drawable.bg_lg_opt_idle : optBg);
            tStd.setTextColor(Color.WHITE);
            tUlt.setBackgroundResource(ultra ? optBg : R.drawable.bg_lg_opt_idle);
            tUlt.setTextColor(Color.WHITE);
        }

        TextView b60 = panelView.findViewById(R.id.btnFps60);
        TextView b90 = panelView.findViewById(R.id.btnFps90);
        TextView b120 = panelView.findViewById(R.id.btnFps120);
        if (b60 != null && b90 != null && b120 != null) {
            b60.setBackgroundResource(targetFps == 60 ? optBg : R.drawable.bg_lg_opt_idle);
            b90.setBackgroundResource(targetFps == 90 ? optBg : R.drawable.bg_lg_opt_idle);
            b120.setBackgroundResource(targetFps == 120 ? optBg : R.drawable.bg_lg_opt_idle);
            b60.setTextColor(Color.WHITE);
            b90.setTextColor(Color.WHITE);
            b120.setTextColor(Color.WHITE);
        }
    }

    private void toggleHudPill() {
        if (isHudVisible && hudPillView != null) {
            try { wm.removeView(hudPillView); } catch (Exception ignored) {}
            hudPillView = null;
            isHudVisible = false;
            return;
        }
        hudPillView = new GameTurboHudView(this);
        hudParams = new WindowManager.LayoutParams(
                dp(320), dp(112),
                getOverlayType(), WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        hudParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        hudParams.x = 0;
        hudParams.y = dp(10);

        hudPillView.setOnTouchListener(new View.OnTouchListener() {
            int ix, iy; float dx, dy; boolean moved, onClose;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        ix = hudParams.x; iy = hudParams.y; dx = e.getRawX(); dy = e.getRawY();
                        moved = false;
                        onClose = hudPillView.isPointOnCloseButton(e.getX(), e.getY());
                        hudPillView.setCloseHighlighted(onClose);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.abs(e.getRawX() - dx) > 8 || Math.abs(e.getRawY() - dy) > 8) {
                            moved = true;
                            hudPillView.setCloseHighlighted(false);
                            hudParams.x = ix + (int) (e.getRawX() - dx);
                            hudParams.y = iy + (int) (e.getRawY() - dy);
                            try { wm.updateViewLayout(hudPillView, hudParams); } catch (Exception ignored) {}
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        hudPillView.setCloseHighlighted(false);
                        if (!moved && onClose) {
                            toggleHudPill();
                        }
                        return true;
                }
                return false;
            }
        });
        wm.addView(hudPillView, hudParams);
        isHudVisible = true;
    }

    private void toggleCrosshair() {
        if (isCrosshairVisible && crosshairView != null) { wm.removeView(crosshairView); crosshairView = null; isCrosshairVisible = false; return; }
        crosshairView = new CrosshairView(this);
        crosshairView.configure(crossStyle, crossColor, crossScale, crossAlpha);
        WindowManager.LayoutParams cp = new WindowManager.LayoutParams(
                dp(80), dp(80), getOverlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        cp.gravity = Gravity.CENTER;
        wm.addView(crosshairView, cp); isCrosshairVisible = true;
    }

    private void showTouchLock() {
        if (isTouchLocked) return;
        CyberTouchLockView lockView = new CyberTouchLockView(this);
        lockView.setOnClickListener(v -> {
            long now = System.currentTimeMillis();
            if (now - lastUnlockTap < 450) {
                try { wm.removeView(touchLockView); } catch (Exception ignored) {}
                touchLockView = null;
                isTouchLocked = false;
                Toast.makeText(this, "Touch Unlocked", Toast.LENGTH_SHORT).show();
            } else {
                lastUnlockTap = now;
            }
        });
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                getOverlayType(), WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON, PixelFormat.TRANSLUCENT);
        touchLockView = lockView;
        wm.addView(touchLockView, lp);
        isTouchLocked = true;
    }

    private void toggleDnd(boolean showToast) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null || !nm.isNotificationPolicyAccessGranted()) {
            if (showToast) Toast.makeText(this, "Allow DND access in main app first", Toast.LENGTH_SHORT).show();
            return;
        }
        isDndActive = !isDndActive;
        nm.setInterruptionFilter(isDndActive ? NotificationManager.INTERRUPTION_FILTER_ALARMS : NotificationManager.INTERRUPTION_FILTER_ALL);
        if (showToast) Toast.makeText(this, isDndActive ? "Notifications Blocked" : "DND OFF", Toast.LENGTH_SHORT).show();
    }

    private void updateStatsUI() {
        int cpuPct = statsHelper.getCpuUsagePercent();
        int gpuPct = statsHelper.getGpuUsagePercent();
        int ramPct = statsHelper.getRamUsagePercent(this);
        long freeMb = statsHelper.getFreeRamMb(this);
        int batLvl = statsHelper.getBatteryLevel(this);
        float tempC = statsHelper.getBatteryTempC(this);
        if (tempC > peakTempC) peakTempC = tempC;

        // Feature 6: Overheat Warning Alert (>= 42.0°C)
        long now = System.currentTimeMillis();
        if (tempC >= 42.0f && now - lastOverheatAlertMs > 60000) {
            lastOverheatAlertMs = now;
            Toast.makeText(this, " OVERHEAT ALERT: Phone is " + String.format(Locale.US, "%.1f°C! Consider Battery Saver Mode.", tempC), Toast.LENGTH_LONG).show();
        }

        // Feature 12: Battery Health Alarm (85%+ while charging)
        Intent batIntent = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int status = batIntent != null ? batIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1) : -1;
        boolean charging = (status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL);
        if (charging && batLvl >= 85 && !batteryAlarmTriggered) {
            batteryAlarmTriggered = true;
            Toast.makeText(this, " Battery Health Alert: " + batLvl + "% charged! Unplug to protect battery.", Toast.LENGTH_LONG).show();
        } else if (!charging) {
            batteryAlarmTriggered = false;
        }

        String cpuText = cpuPct >= 0 ? (cpuPct + "%") : "N/A";
        String gpuText = gpuPct >= 0 ? (gpuPct + "%") : "N/A";
        String downStr = "DN " + NetworkStatsHelper.formatSpeed(netHelper.lastDownBps);
        String upStr = "UP " + NetworkStatsHelper.formatSpeed(netHelper.lastUpBps);
        String pingStr = netHelper.livePingMs > 0 ? (netHelper.livePingMs + "ms") : "--ms";

        if (panelView != null && isPanelOpen) {
            ((TextView) panelView.findViewById(R.id.tvStatFps)).setText(String.valueOf(currentFps));
            ((TextView) panelView.findViewById(R.id.tvStatCpu)).setText(cpuText);
            ((TextView) panelView.findViewById(R.id.tvStatGpu)).setText(gpuText);
            ((TextView) panelView.findViewById(R.id.tvStatRam)).setText(String.valueOf(ramPct));
            HyperBoostGaugeView gFps = panelView.findViewById(R.id.gaugeFps);
            HyperBoostGaugeView gNet = panelView.findViewById(R.id.gaugeNet);
            if (gFps != null) gFps.setGaugeData("Frame rate", String.valueOf(currentFps), "fps", Math.min(1f, currentFps / 120f));
            if (gNet != null) {
                String pVal = netHelper.livePingMs > 0 ? String.valueOf(netHelper.livePingMs) : "--";
                float pPct = netHelper.livePingMs > 0 ? Math.max(0.15f, Math.min(1f, 1f - (netHelper.livePingMs / 250f))) : 0.6f;
                gNet.setGaugeData("Network", pVal, "ms", pPct);
            }
            TextView tvHbBat = panelView.findViewById(R.id.tvHbBattery);
            TextView tvHbTmp = panelView.findViewById(R.id.tvHbTemp);
            if (tvHbBat != null) tvHbBat.setText(batLvl + "%");
            if (tvHbTmp != null) tvHbTmp.setText(String.format(Locale.US, "%.1f°C", tempC));
            updatePanelGameLogo();
            ((TextView) panelView.findViewById(R.id.tvNetDown)).setText(downStr);
            ((TextView) panelView.findViewById(R.id.tvNetUp)).setText(upStr);
            ((TextView) panelView.findViewById(R.id.tvNetPing)).setText("PING " + pingStr);
            ((TextView) panelView.findViewById(R.id.tvTempBadge)).setText(String.format(Locale.US, "%.1f°C", tempC));
            ((TextView) panelView.findViewById(R.id.tvBatteryFooter)).setText(
                    String.format(Locale.US, "Battery: %d%%  •  Free RAM: %d MB", batLvl, freeMb));
        }

        if (dnsView != null && isDnsOpen) {
            ((TextView) dnsView.findViewById(R.id.tvDnsLiveDown)).setText(downStr);
            ((TextView) dnsView.findViewById(R.id.tvDnsLiveUp)).setText(upStr);
            ((TextView) dnsView.findViewById(R.id.tvDnsLivePing)).setText("PING " + pingStr);
        }


    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        persistPlaytimeStats();
        handler.removeCallbacks(statsUpdater);
        AutoClickerService.volumeTriggerListener = null;
        closeVolumeUpTrigger();
        handler.removeCallbacks(acLoop);
        releaseGameWakeLock();
        soundEq.release();
        voiceChanger.stop();
        closeAiModeOverlay();
        if (aiHelper != null) aiHelper.shutdown();
        closePanel(); closeNotesOverlay(); closeDnsOverlay(); closeSmartAppPickerOverlay();
        closeMiniFloatingWindow(); closeAutoClicker(); closeCrosshairStudio();
        closeAudioFxOverlay(); closeMacrosOverlay(); closeCalculatorOverlay();
        if (edgeHandleView != null) { try { wm.removeView(edgeHandleView); } catch (Exception ignored) {} }
        if (hudPillView != null) { try { wm.removeView(hudPillView); } catch (Exception ignored) {} }
        if (crosshairView != null) { try { wm.removeView(crosshairView); } catch (Exception ignored) {} }
        if (touchLockView != null) { try { wm.removeView(touchLockView); } catch (Exception ignored) {} }
        if (eyeShieldView != null) { try { wm.removeView(eyeShieldView); } catch (Exception ignored) {} }
        if (rotateLockView != null) { try { wm.removeView(rotateLockView); } catch (Exception ignored) {} }
        if (timerPillView != null) { try { wm.removeView(timerPillView); } catch (Exception ignored) {} }
        if (pinnedNoteView != null) { try { wm.removeView(pinnedNoteView); } catch (Exception ignored) {} }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) { return null; }
}
