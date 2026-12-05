package com.universal.gameassistant;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public class AutoClickerService extends AccessibilityService {

    public interface VolumeTriggerListener {
        boolean isVolumeTriggerArmed();
        void onVolumeUpHoldStart();
        void onVolumeUpHoldRelease();
    }

    public static AutoClickerService instance;
    public static volatile String currentForegroundPackage = null;
    public static VolumeTriggerListener volumeTriggerListener;
    private boolean isVolUpHeld = false;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event != null && event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && event.getPackageName() != null) {
            String pkg = event.getPackageName().toString();
            if (!pkg.equals("com.universal.gameassistant")
                    && !pkg.equals("com.android.systemui")
                    && !pkg.equals("android")
                    && !pkg.contains("inputmethod")
                    && !pkg.contains("keyboard")
                    && !pkg.contains("launcher")
                    && !pkg.contains("miui.home")
                    && !pkg.contains("trebuchet")) {
                currentForegroundPackage = pkg;
            }
        }
    }

    @Override
    public void onInterrupt() {}

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (event != null && event.getKeyCode() == KeyEvent.KEYCODE_VOLUME_UP) {
            VolumeTriggerListener listener = volumeTriggerListener;
            if (listener != null && listener.isVolumeTriggerArmed()) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    if (!isVolUpHeld) {
                        isVolUpHeld = true;
                        listener.onVolumeUpHoldStart();
                    }
                    return true; // Consume key so volume bar doesn't pop up while firing!
                } else if (event.getAction() == KeyEvent.ACTION_UP) {
                    isVolUpHeld = false;
                    listener.onVolumeUpHoldRelease();
                    return true;
                }
            }
        }
        return super.onKeyEvent(event);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isVolUpHeld = false;
        instance = null;
    }

    public void performTap(float x, float y, long durationMs) {
        Path p = new Path();
        p.moveTo(x, y);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(p, 0, Math.max(15, durationMs));
        GestureDescription gesture = new GestureDescription.Builder().addStroke(stroke).build();
        dispatchGesture(gesture, null, null);
    }

    public void performSwipe(float x1, float y1, float x2, float y2, long durationMs) {
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(p, 0, Math.max(80, durationMs));
        GestureDescription gesture = new GestureDescription.Builder().addStroke(stroke).build();
        dispatchGesture(gesture, null, null);
    }
}
