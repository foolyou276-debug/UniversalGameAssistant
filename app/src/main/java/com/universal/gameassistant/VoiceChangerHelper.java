package com.universal.gameassistant;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;

import androidx.core.content.ContextCompat;

public class VoiceChangerHelper {

    public static final int FX_OFF = 0;
    public static final int FX_GIRL = 1;
    public static final int FX_DEEP = 2;
    public static final int FX_ROBOT = 3;
    public static final int FX_ALIEN = 4;

    private volatile boolean active = false;
    private volatile int currentFx = FX_OFF;
    private Thread worker;

    public boolean isActive() {
        return active;
    }

    public int getCurrentFx() {
        return currentFx;
    }

    public String getFxName(int fx) {
        switch (fx) {
            case FX_GIRL: return "Girl / High Pitch";
            case FX_DEEP: return "Deep Bass";
            case FX_ROBOT: return "Robot";
            case FX_ALIEN: return "Alien";
            default: return "OFF";
        }
    }

    public boolean start(Context ctx, int fxMode) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        stop();
        if (fxMode == FX_OFF) return true;
        currentFx = fxMode;
        active = true;

        worker = new Thread(() -> {
            int inRate = 22050;
            int outRate = inRate;
            if (fxMode == FX_GIRL) outRate = 30000;       // Pitch UP
            else if (fxMode == FX_DEEP) outRate = 15500;  // Pitch DOWN
            else if (fxMode == FX_ALIEN) outRate = 26500;

            int minBuf = AudioRecord.getMinBufferSize(inRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (minBuf <= 0) minBuf = 2048;

            AudioRecord recorder = null;
            AudioTrack track = null;
            try {
                recorder = new AudioRecord(MediaRecorder.AudioSource.MIC, inRate,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2);

                track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(outRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(minBuf * 2)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build();

                short[] buf = new short[minBuf / 2];
                recorder.startRecording();
                track.play();
                double phase = 0.0;

                while (active) {
                    int read = recorder.read(buf, 0, buf.length);
                    if (read > 0) {
                        if (fxMode == FX_ROBOT || fxMode == FX_ALIEN) {
                            double modFreq = fxMode == FX_ROBOT ? 55.0 : 120.0;
                            for (int i = 0; i < read; i++) {
                                double mod = Math.sin(2.0 * Math.PI * modFreq * phase / inRate);
                                buf[i] = (short) (buf[i] * mod);
                                phase++;
                            }
                        }
                        track.write(buf, 0, read);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                try { if (recorder != null) { recorder.stop(); recorder.release(); } } catch (Exception ignored) {}
                try { if (track != null) { track.stop(); track.release(); } } catch (Exception ignored) {}
            }
        });
        worker.start();
        return true;
    }

    public void stop() {
        active = false;
        currentFx = FX_OFF;
        if (worker != null) {
            try { worker.join(300); } catch (InterruptedException ignored) {}
            worker = null;
        }
    }
}
