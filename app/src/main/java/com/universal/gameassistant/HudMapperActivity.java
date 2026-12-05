package com.universal.gameassistant;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

public class HudMapperActivity extends AppCompatActivity {

    private static final int REQ_HUD_IMG = 6101;
    private SharedPreferences prefs;
    private ImageView ivHud;
    private View pinFire, pinJump, pinMedkit, pinRun, pinJoy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hud_mapper);

        prefs = getSharedPreferences("game_assistant_prefs", MODE_PRIVATE);
        ivHud = findViewById(R.id.ivHudScreenshot);
        pinFire = findViewById(R.id.pinFire);
        pinJump = findViewById(R.id.pinJump);
        pinMedkit = findViewById(R.id.pinMedkit);
        pinRun = findViewById(R.id.pinRun);
        pinJoy = findViewById(R.id.pinJoy);

        makeDraggable(pinFire);
        makeDraggable(pinJump);
        makeDraggable(pinMedkit);
        makeDraggable(pinRun);
        makeDraggable(pinJoy);

        String savedImg = prefs.getString("hud_img_uri", null);
        if (savedImg != null) {
            try { ivHud.setImageURI(Uri.parse(savedImg)); } catch (Exception ignored) {}
        }

        findViewById(R.id.hudRoot).post(this::restoreSavedPins);

        findViewById(R.id.btnPickHudImg).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, REQ_HUD_IMG);
        });

        findViewById(R.id.btnSaveHudMap).setOnClickListener(v -> {
            saveAllPins();
            Toast.makeText(this, "HUD Layout Saved! AI now knows Fire, Jump, Medkit, Run & Joystick!", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_HUD_IMG && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) {}
            prefs.edit().putString("hud_img_uri", uri.toString()).apply();
            ivHud.setImageURI(uri);
        }
    }

    private void makeDraggable(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            float dX, dY;
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    dX = view.getX() - event.getRawX();
                    dY = view.getY() - event.getRawY();
                    return true;
                } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
                    view.setX(event.getRawX() + dX);
                    view.setY(event.getRawY() + dY);
                    return true;
                }
                return false;
            }
        });
    }

    private void restoreSavedPins() {
        View root = findViewById(R.id.hudRoot);
        int w = Math.max(1, root.getWidth());
        int h = Math.max(1, root.getHeight());
        try {
            JSONObject obj = new JSONObject(prefs.getString("hud_map_json", "{}"));
            placePin(pinFire, obj.optDouble("fire_x", 0.85), obj.optDouble("fire_y", 0.72), w, h);
            placePin(pinJump, obj.optDouble("jump_x", 0.92), obj.optDouble("jump_y", 0.54), w, h);
            placePin(pinMedkit, obj.optDouble("medkit_x", 0.64), obj.optDouble("medkit_y", 0.84), w, h);
            placePin(pinRun, obj.optDouble("run_x", 0.16), obj.optDouble("run_y", 0.36), w, h);
            placePin(pinJoy, obj.optDouble("joy_x", 0.16), obj.optDouble("joy_y", 0.74), w, h);
        } catch (Exception ignored) {}
    }

    private void placePin(View pin, double nx, double ny, int w, int h) {
        pin.setX((float) (nx * w) - pin.getWidth() / 2f);
        pin.setY((float) (ny * h) - pin.getHeight() / 2f);
    }

    private void saveAllPins() {
        View root = findViewById(R.id.hudRoot);
        float w = Math.max(1f, root.getWidth());
        float h = Math.max(1f, root.getHeight());
        try {
            JSONObject obj = new JSONObject();
            obj.put("fire_x", (pinFire.getX() + pinFire.getWidth() / 2f) / w);
            obj.put("fire_y", (pinFire.getY() + pinFire.getHeight() / 2f) / h);
            obj.put("jump_x", (pinJump.getX() + pinJump.getWidth() / 2f) / w);
            obj.put("jump_y", (pinJump.getY() + pinJump.getHeight() / 2f) / h);
            obj.put("medkit_x", (pinMedkit.getX() + pinMedkit.getWidth() / 2f) / w);
            obj.put("medkit_y", (pinMedkit.getY() + pinMedkit.getHeight() / 2f) / h);
            obj.put("run_x", (pinRun.getX() + pinRun.getWidth() / 2f) / w);
            obj.put("run_y", (pinRun.getY() + pinRun.getHeight() / 2f) / h);
            obj.put("joy_x", (pinJoy.getX() + pinJoy.getWidth() / 2f) / w);
            obj.put("joy_y", (pinJoy.getY() + pinJoy.getHeight() / 2f) / h);
            prefs.edit().putString("hud_map_json", obj.toString()).apply();
        } catch (Exception ignored) {}
    }
}
