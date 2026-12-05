package com.universal.gameassistant;

import android.Manifest;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Display;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_IMPORT_TFLITE = 6201;

    private SharedPreferences prefs;
    private TextView tvEmptyGames, btnEdgeSide, btnOpenPermissions;
    private Button btnToggleSidebar, btnAddGame;
    private RecyclerView rvGames;

    private final List<GameItem> gameList = new ArrayList<>();
    private GameAdapter adapter;
    private final SystemStatsHelper dashStats = new SystemStatsHelper();
    private final Handler dashHandler = new Handler(Looper.getMainLooper());
    private final Runnable dashUpdater = new Runnable() {
        @Override public void run() {
            updateDashboardTelemetry();
            dashHandler.postDelayed(this, 1500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        applyImmersiveFullscreen();

        prefs = getSharedPreferences("game_assistant_prefs", MODE_PRIVATE);

        tvEmptyGames = findViewById(R.id.tvEmptyGames);
        btnToggleSidebar = findViewById(R.id.btnToggleSidebar);
        btnEdgeSide = findViewById(R.id.btnEdgeSide);
        btnOpenPermissions = findViewById(R.id.btnOpenPermissions);
        btnAddGame = findViewById(R.id.btnAddGame);
        rvGames = findViewById(R.id.rvGames);

        TextView tvSub = findViewById(R.id.tvDeviceSubtitle);
        tvSub.setText(Build.MANUFACTURER.toUpperCase() + " " + Build.MODEL + " | Android " + Build.VERSION.RELEASE);

        // Horizontal Center Showcase Carousel!
        rvGames.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        adapter = new GameAdapter(gameList, new GameAdapter.OnGameActionListener() {
            @Override public void onPlay(GameItem item) { launchGameWithProfile(item); }
            @Override public void onLongPress(GameItem item) { showPerGameProfileDialog(item); }
        });
        rvGames.setAdapter(adapter);
        new LinearSnapHelper().attachToRecyclerView(rvGames);
        rvGames.post(() -> {
            float d = getResources().getDisplayMetrics().density;
            int cardTotalPx = Math.round(330f * d);
            int sidePad = Math.max(0, (rvGames.getWidth() - cardTotalPx) / 2);
            rvGames.setPadding(sidePad, 0, sidePad, 0);
            rvGames.scrollToPosition(0);
        });

        btnOpenPermissions.setOnClickListener(v -> showSetupAndPermissionsDialog());

        btnEdgeSide.setOnClickListener(v -> {
            boolean right = !prefs.getBoolean("edge_right", false);
            prefs.edit().putBoolean("edge_right", right).apply();
            updateEdgeButton();
            restartOverlayIfRunning();
        });

        findViewById(R.id.btnFirewallPicker).setOnClickListener(v -> showFirewallPickerDialog());
        findViewById(R.id.btnTouchTester).setOnClickListener(v -> startActivity(new Intent(this, TouchTestActivity.class)));
        findViewById(R.id.btnPlaytimeStats).setOnClickListener(v -> showPlaytimeStatsDialog());
        findViewById(R.id.btnHudMapper).setOnClickListener(v -> startActivity(new Intent(this, HudMapperActivity.class)));
        findViewById(R.id.btnImportTflite).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_IMPORT_TFLITE);
        });

        btnToggleSidebar.setOnClickListener(v -> {
            if (GameOverlayService.isRunning) {
                stopService(new Intent(this, GameOverlayService.class));
                btnToggleSidebar.setText("START");
            } else {
                startOverlayService(null, null);
            }
        });

        btnAddGame.setOnClickListener(v -> showAppPickerDialog());

        requestNotificationPermissionIfNeeded();
        autoDetectGamesFirstRun();
        updateEdgeButton();
        loadGames();
    }

    private void applyImmersiveFullscreen() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private void showSetupAndPermissionsDialog() {
        boolean hasOverlay = Settings.canDrawOverlays(this);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        boolean hasDnd = nm != null && nm.isNotificationPolicyAccessGranted();
        boolean hasCall = ContextCompat.checkSelfPermission(this, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED;
        boolean hasAc = AutoClickerService.instance != null;

        String[] items = {
                "1. Overlay Permission: " + (hasOverlay ? "GRANTED" : "TAP TO GRANT"),
                "2. Notification Block (DND): " + (hasDnd ? "GRANTED" : "TAP TO ALLOW"),
                "3. Call Blocker + Mic: " + (hasCall ? "GRANTED" : "TAP TO ALLOW"),
                "4. Auto Clicker / AI Accessibility: " + (hasAc ? "ACTIVE" : "TAP TO ENABLE"),
                "5. Cycle Edge Handle Opacity (" + prefs.getInt("handle_alpha_pct", 88) + "%)"
        };

        new AlertDialog.Builder(this)
                .setTitle("Game Turbo Permissions & Setup")
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
                    } else if (which == 1) {
                        startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                    } else if (which == 2) {
                        ActivityCompat.requestPermissions(this, new String[]{
                                Manifest.permission.READ_PHONE_STATE,
                                Manifest.permission.ANSWER_PHONE_CALLS,
                                Manifest.permission.RECORD_AUDIO
                        }, 20);
                    } else if (which == 3) {
                        Toast.makeText(this, "Enable 'Game Assistant Auto Clicker' in Accessibility", Toast.LENGTH_LONG).show();
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    } else if (which == 4) {
                        int cur = prefs.getInt("handle_alpha_pct", 88);
                        int next = cur >= 90 ? 30 : (cur >= 60 ? 95 : 65);
                        prefs.edit().putInt("handle_alpha_pct", next).apply();
                        restartOverlayIfRunning();
                        Toast.makeText(this, "Handle Opacity: " + next + "%", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_IMPORT_TFLITE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream is = getContentResolver().openInputStream(data.getData());
                 FileOutputStream fos = new FileOutputStream(TfliteVisionPilot.getLocalModelFile(this))) {
                byte[] buf = new byte[8192];
                int len;
                while (is != null && (len = is.read(buf)) > 0) fos.write(buf, 0, len);
                Toast.makeText(this, "Trained .tflite AI Brain Imported!", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Model import failed", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateDashboardTelemetry() {
        TextView tvRam = findViewById(R.id.tvDashRam);
        TextView tvTemp = findViewById(R.id.tvDashTemp);
        TextView tvBat = findViewById(R.id.tvDashBat);
        TextView tvHz = findViewById(R.id.tvDashHz);
        if (tvRam == null) return;
        tvRam.setText("RAM " + dashStats.getRamUsagePercent(this) + "%");
        tvTemp.setText(String.format(Locale.US, "%.1f°C", dashStats.getBatteryTempC(this)));
        tvBat.setText("BAT " + dashStats.getBatteryLevel(this) + "%");
        float maxHz = 60f;
        try {
            Display d = getWindowManager().getDefaultDisplay();
            if (d != null) for (Display.Mode m : d.getSupportedModes()) if (m.getRefreshRate() > maxHz) maxHz = m.getRefreshRate();
        } catch (Exception ignored) {}
        tvHz.setText(Math.round(maxHz) + " Hz");
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersiveFullscreen();
        btnToggleSidebar.setText(GameOverlayService.isRunning ? "STOP" : "START");
        dashHandler.removeCallbacks(dashUpdater);
        dashHandler.post(dashUpdater);
    }

    @Override
    protected void onPause() {
        super.onPause();
        dashHandler.removeCallbacks(dashUpdater);
    }

    private void restartOverlayIfRunning() {
        if (GameOverlayService.isRunning) {
            stopService(new Intent(this, GameOverlayService.class));
            startOverlayService(null, null);
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
            }
        }
    }

    private void updateEdgeButton() {
        btnEdgeSide.setText(prefs.getBoolean("edge_right", false) ? "RIGHT EDGE" : "LEFT EDGE");
    }

    private void startOverlayService(String activeGamePkg, String activeGameName) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Grant Overlay Permission in SETUP / PERMS first!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            return;
        }
        Intent svc = new Intent(this, GameOverlayService.class);
        if (activeGamePkg != null) {
            svc.putExtra("active_game_pkg", activeGamePkg);
            svc.putExtra("active_game_name", activeGameName);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc);
        else startService(svc);
        btnToggleSidebar.setText("STOP");
    }

    private void launchGameWithProfile(GameItem item) {
        startOverlayService(item.packageName, item.name);
        Intent launch = getPackageManager().getLaunchIntentForPackage(item.packageName);
        if (launch != null) startActivity(launch);
        else Toast.makeText(this, "Unable to launch app", Toast.LENGTH_SHORT).show();
    }

    private void showPerGameProfileDialog(GameItem item) {
        String[] options = {
                "Profile: Pro Gamer (120 FPS + Boost + Crosshair)",
                "Profile: Balanced (90 FPS + Normal)",
                "Profile: Battery Saver (60 FPS)",
                "Remove from Game Turbo"
        };
        new AlertDialog.Builder(this)
                .setTitle("Auto Profile: " + item.name)
                .setItems(options, (d, which) -> {
                    if (which == 3) {
                        Set<String> saved = new HashSet<>(prefs.getStringSet("saved_games", new HashSet<>()));
                        saved.remove(item.packageName);
                        prefs.edit().putStringSet("saved_games", saved).apply();
                        loadGames();
                    } else {
                        int mode = which == 0 ? 2 : (which == 1 ? 1 : 0);
                        int fps = which == 0 ? 120 : (which == 1 ? 90 : 60);
                        prefs.edit()
                                .putInt("prof_mode_" + item.packageName, mode)
                                .putInt("prof_fps_" + item.packageName, fps)
                                .putBoolean("prof_cross_" + item.packageName, which == 0)
                                .apply();
                        Toast.makeText(this, "Saved Auto Profile for " + item.name, Toast.LENGTH_SHORT).show();
                    }
                }).show();
    }

    private void showFirewallPickerDialog() {
        PackageManager pm = getPackageManager();
        List<GameItem> userApps = new ArrayList<>();
        for (ApplicationInfo app : pm.getInstalledApplications(0)) {
            if (pm.getLaunchIntentForPackage(app.packageName) != null && !app.packageName.equals(getPackageName())) {
                userApps.add(new GameItem(pm.getApplicationLabel(app).toString(), app.packageName, null));
            }
        }
        Collections.sort(userApps, (a, b) -> a.name.compareToIgnoreCase(b.name));
        Set<String> blocked = new HashSet<>(prefs.getStringSet("firewall_blocked_apps", new HashSet<>()));
        String[] names = new String[userApps.size()];
        boolean[] checked = new boolean[userApps.size()];
        for (int i = 0; i < userApps.size(); i++) {
            names[i] = userApps.get(i).name;
            checked[i] = blocked.contains(userApps.get(i).packageName);
        }
        new AlertDialog.Builder(this)
                .setTitle("Select Background Apps to Block Net")
                .setMultiChoiceItems(names, checked, (dialog, which, isChecked) -> {
                    String pkg = userApps.get(which).packageName;
                    if (isChecked) blocked.add(pkg);
                    else blocked.remove(pkg);
                })
                .setPositiveButton("Save", (d, w) -> {
                    prefs.edit().putStringSet("firewall_blocked_apps", blocked).apply();
                    Toast.makeText(this, blocked.size() + " apps saved for Firewall!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showPlaytimeStatsDialog() {
        StringBuilder sb = new StringBuilder();
        try {
            JSONObject stats = new JSONObject(prefs.getString("playtime_stats_json", "{}"));
            Iterator<String> keys = stats.keys();
            while (keys.hasNext()) {
                String name = keys.next();
                JSONObject o = stats.optJSONObject(name);
                if (o == null) continue;
                sb.append(String.format(Locale.US, "• %s\n   Time: %d min  |  Avg FPS: %d  |  Peak: %.1f°C\n\n",
                        name, o.optLong("secs", 0) / 60, o.optInt("avg_fps", 60), o.optDouble("max_temp", 35.0)));
            }
        } catch (Exception ignored) {}
        if (sb.length() == 0) sb.append("No sessions recorded yet. Launch a game to track playtime & FPS!");
        new AlertDialog.Builder(this)
                .setTitle("Playtime & FPS History")
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .setNeutralButton("Reset", (d, w) -> prefs.edit().remove("playtime_stats_json").apply())
                .show();
    }

    private void autoDetectGamesFirstRun() {
        if (prefs.getBoolean("auto_scanned", false)) return;
        PackageManager pm = getPackageManager();
        Set<String> found = new HashSet<>(prefs.getStringSet("saved_games", new HashSet<>()));
        for (ApplicationInfo app : pm.getInstalledApplications(PackageManager.GET_META_DATA)) {
            if (pm.getLaunchIntentForPackage(app.packageName) == null) continue;
            if ((app.category == ApplicationInfo.CATEGORY_GAME) || ((app.flags & ApplicationInfo.FLAG_IS_GAME) != 0)) {
                found.add(app.packageName);
            }
        }
        prefs.edit().putStringSet("saved_games", found).putBoolean("auto_scanned", true).apply();
    }

    private void loadGames() {
        gameList.clear();
        PackageManager pm = getPackageManager();
        for (String pkg : prefs.getStringSet("saved_games", new HashSet<>())) {
            try {
                ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
                gameList.add(new GameItem(pm.getApplicationLabel(info).toString(), pkg, pm.getApplicationIcon(info)));
            } catch (PackageManager.NameNotFoundException ignored) {}
        }
        Collections.sort(gameList, (a, b) -> a.name.compareToIgnoreCase(b.name));
        adapter.notifyDataSetChanged();
        tvEmptyGames.setVisibility(gameList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showAppPickerDialog() {
        PackageManager pm = getPackageManager();
        List<GameItem> launchable = new ArrayList<>();
        for (ApplicationInfo info : pm.getInstalledApplications(0)) {
            if (pm.getLaunchIntentForPackage(info.packageName) != null && !info.packageName.equals(getPackageName())) {
                launchable.add(new GameItem(pm.getApplicationLabel(info).toString(), info.packageName, null));
            }
        }
        Collections.sort(launchable, (a, b) -> a.name.compareToIgnoreCase(b.name));
        String[] names = new String[launchable.size()];
        for (int i = 0; i < launchable.size(); i++) names[i] = launchable.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle("Add Game or App")
                .setItems(names, (dialog, which) -> {
                    Set<String> saved = new HashSet<>(prefs.getStringSet("saved_games", new HashSet<>()));
                    saved.add(launchable.get(which).packageName);
                    prefs.edit().putStringSet("saved_games", saved).apply();
                    loadGames();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
