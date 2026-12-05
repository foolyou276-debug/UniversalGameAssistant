package com.universal.gameassistant;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

public class WelcomeActivity extends AppCompatActivity {

    private boolean isLaunching = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        ImageView hero = findViewById(R.id.ivWelcomeHero);
        View shockwave = findViewById(R.id.welcomeShockwave);
        View flash = findViewById(R.id.welcomeFlash);
        View pulseZone = findViewById(R.id.btnTapToStartZone);

        // Smooth cinematic entrance
        hero.setAlpha(0f);
        hero.setScaleX(1.08f);
        hero.setScaleY(1.08f);
        hero.animate()
                .alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(750)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        ObjectAnimator pulse = ObjectAnimator.ofFloat(pulseZone, "alpha", 0.12f, 0.55f);
        pulse.setDuration(900);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.start();

        View.OnClickListener enterConsole = v -> {
            if (isLaunching) return;
            isLaunching = true;
            pulse.cancel();

            // Crisp haptic tap feel
            try {
                Vibrator vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (vib != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE));
                    } else {
                        vib.vibrate(40);
                    }
                }
            } catch (Exception ignored) {}

            // 1. Button press burst
            pulseZone.animate().scaleX(1.25f).scaleY(1.25f).alpha(0f).setDuration(260).start();

            // 2. Neon shockwave ring burst outward
            shockwave.setAlpha(1f);
            shockwave.animate()
                    .scaleX(15f).scaleY(15f).alpha(0f)
                    .setDuration(540)
                    .setInterpolator(new AccelerateInterpolator(1.3f))
                    .start();

            // 3. Hero artwork warp-zoom forward into console
            hero.animate()
                    .scaleX(1.28f).scaleY(1.28f).alpha(0f)
                    .setDuration(520)
                    .setInterpolator(new AccelerateInterpolator())
                    .start();

            // 4. Energy flash peak -> launch MainActivity
            flash.animate().alpha(0.6f).setDuration(220).withEndAction(() ->
                    flash.animate().alpha(0f).setDuration(260).start()
            ).start();

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                SharedPreferences prefs = getSharedPreferences("game_assistant_prefs", MODE_PRIVATE);
                prefs.edit().putBoolean("onboarding_done", true).apply();
                startActivity(new Intent(WelcomeActivity.this, MainActivity.class));
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                finish();
            }, 520);
        };

        pulseZone.setOnClickListener(enterConsole);
        findViewById(R.id.welcomeRoot).setOnClickListener(enterConsole);
    }
}
