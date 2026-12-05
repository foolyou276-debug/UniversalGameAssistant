package com.universal.gameassistant;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

public class ScreenCaptureActivity extends Activity {

    public static final String EXTRA_MODE = "capture_mode";
    public static final String MODE_SCREENSHOT = "screenshot";
    public static final String MODE_RECORD = "record";
    public static final String MODE_AI_VISION = "ai_vision";
    public static final String MODE_AI_LEARN = "ai_learn";
    private static final int REQ_CODE = 4001;

    private String mode = MODE_SCREENSHOT;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) mode = MODE_SCREENSHOT;

        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        if (mpm != null) {
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_CODE);
        } else {
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CODE && resultCode == RESULT_OK && data != null) {
            Intent svc = new Intent(this, ScreenCaptureService.class);
            svc.putExtra(ScreenCaptureService.EXTRA_ACTION, mode);
            svc.putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode);
            svc.putExtra(ScreenCaptureService.EXTRA_DATA, data);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc);
            else startService(svc);
        } else {
            Toast.makeText(this, "Screen capture permission cancelled", Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
