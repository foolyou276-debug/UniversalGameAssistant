package com.universal.gameassistant;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/**
 * Pure-Code 5-Second Cinematic Sci-Fi Gaming Boot Sound Synthesizer (44.1kHz PCM).
 * Zero MP3 bloat: generates deep sub-bass drop, rising cyberpunk turbine sweep, and crystal power-up chime.
 */
public class IntroSoundEngine {

    private volatile boolean stopped = false;
    private AudioTrack track;

    public void play5SecBootSound() {
        stopped = false;
        new Thread(() -> {
            int sampleRate = 44100;
            double durationSec = 4.9;
            int totalSamples = (int) (sampleRate * durationSec);
            short[] pcm = new short[totalSamples];

            double phase1 = 0, phase2 = 0, phase3 = 0;
            for (int i = 0; i < totalSamples; i++) {
                double t = i / (double) sampleRate;
                double sample = 0.0;

                // Stage 1 (0.0 - 1.3s): Deep cinematic sub-bass ignition + laser sweep
                if (t < 1.3) {
                    double env = Math.min(1.0, t / 0.15) * (1.0 - Math.max(0.0, (t - 0.9) / 0.4));
                    double fBass = 52.0 + 38.0 * (t / 1.3);
                    phase1 += 2.0 * Math.PI * fBass / sampleRate;
                    double fLaser = 180.0 + 950.0 * Math.pow(t / 1.3, 2.0);
                    phase2 += 2.0 * Math.PI * fLaser / sampleRate;
                    sample += (0.55 * Math.sin(phase1) + 0.18 * Math.sin(phase2)) * env;
                }

                // Stage 2 & 3 (1.1 - 3.9s): Rising cyberpunk turbine power-up chord
                if (t >= 1.1 && t < 3.9) {
                    double lt = (t - 1.1) / 2.8;
                    double env = Math.min(1.0, lt / 0.25) * (1.0 - Math.max(0.0, (lt - 0.82) / 0.18));
                    double baseF = 85.0 + 195.0 * Math.pow(lt, 1.5);
                    phase1 += 2.0 * Math.PI * baseF / sampleRate;
                    phase2 += 2.0 * Math.PI * (baseF * 1.5) / sampleRate;
                    phase3 += 2.0 * Math.PI * (baseF * 2.01) / sampleRate;
                    double pulse = 0.78 + 0.22 * Math.sin(2.0 * Math.PI * 8.0 * lt);
                    sample += (0.35 * Math.sin(phase1) + 0.22 * Math.sin(phase2) + 0.16 * Math.sin(phase3)) * env * pulse;
                }

                // Stage 4 (3.4 - 4.9s): Epic crystal chime + deep impact drop
                if (t >= 3.4) {
                    double ct = t - 3.4;
                    double decay = Math.exp(-ct * 2.6);
                    double impactDecay = Math.exp(-ct * 5.0);
                    double chime = 0.28 * Math.sin(2.0 * Math.PI * 523.25 * ct)
                            + 0.22 * Math.sin(2.0 * Math.PI * 659.25 * ct)
                            + 0.20 * Math.sin(2.0 * Math.PI * 783.99 * ct)
                            + 0.18 * Math.sin(2.0 * Math.PI * 1046.5 * ct);
                    double drop = 0.55 * Math.sin(2.0 * Math.PI * (75.0 * Math.exp(-ct * 1.4)) * ct) * impactDecay;
                    sample += chime * decay + drop;
                }

                // Soft limiter
                sample = Math.tanh(sample * 1.15);
                pcm[i] = (short) (sample * 24000);
            }

            if (stopped) return;
            try {
                track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(pcm.length * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
                track.write(pcm, 0, pcm.length);
                track.play();
            } catch (Exception ignored) {}
        }).start();
    }

    public void stop() {
        stopped = true;
        try {
            if (track != null) {
                track.stop();
                track.release();
                track = null;
            }
        } catch (Exception ignored) {}
    }
}
