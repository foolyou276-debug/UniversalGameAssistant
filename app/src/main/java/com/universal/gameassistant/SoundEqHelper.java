package com.universal.gameassistant;

import android.media.audiofx.BassBoost;
import android.media.audiofx.Equalizer;

public class SoundEqHelper {

    public static final int MODE_NORMAL = 0;
    public static final int MODE_FOOTSTEPS = 1;
    public static final int MODE_GUNFIRE_BASS = 2;

    private Equalizer eq;
    private BassBoost bass;
    private int currentMode = MODE_NORMAL;

    public int getCurrentMode() {
        return currentMode;
    }

    public String applyMode(int mode) {
        currentMode = mode;
        try {
            if (eq == null) {
                eq = new Equalizer(0, 0);
                eq.setEnabled(true);
            }
            if (bass == null) {
                bass = new BassBoost(0, 0);
                bass.setEnabled(true);
            }

            short bands = eq.getNumberOfBands();
            short[] range = eq.getBandLevelRange();
            short minLvl = range[0];
            short maxLvl = range[1];

            if (mode == MODE_NORMAL) {
                for (short i = 0; i < bands; i++) eq.setBandLevel(i, (short) 0);
                bass.setStrength((short) 0);
                return "Sound EQ: Normal";
            } else if (mode == MODE_FOOTSTEPS) {
                // Boost high-mid & treble bands (2kHz - 8kHz) where footsteps live, trim muddy sub-bass
                for (short i = 0; i < bands; i++) {
                    int freqHz = eq.getCenterFreq(i) / 1000;
                    if (freqHz >= 1500) {
                        eq.setBandLevel(i, (short) (maxLvl * 0.85f));
                    } else if (freqHz <= 200) {
                        eq.setBandLevel(i, (short) (minLvl * 0.3f));
                    } else {
                        eq.setBandLevel(i, (short) (maxLvl * 0.35f));
                    }
                }
                bass.setStrength((short) 150);
                return "Footstep Boost EQ Active!";
            } else {
                // Gunfire / Cinema Bass
                for (short i = 0; i < bands; i++) {
                    int freqHz = eq.getCenterFreq(i) / 1000;
                    if (freqHz <= 300) eq.setBandLevel(i, (short) (maxLvl * 0.85f));
                    else if (freqHz >= 3000) eq.setBandLevel(i, (short) (maxLvl * 0.5f));
                    else eq.setBandLevel(i, (short) 0);
                }
                bass.setStrength((short) 700);
                return "Gunfire Bass Boost Active!";
            }
        } catch (Exception e) {
            return "EQ mode saved (Device audio session restricted)";
        }
    }

    public void release() {
        try { if (eq != null) { eq.release(); eq = null; } } catch (Exception ignored) {}
        try { if (bass != null) { bass.release(); bass = null; } } catch (Exception ignored) {}
    }
}
