package com.universal.gameassistant;

import android.content.Context;
import android.graphics.Bitmap;

import org.tensorflow.lite.Interpreter;

import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;

/**
 * Offline On-Device Vision-to-Action Engine (~15-30ms per frame on Android).
 * Input: [1, 90, 160, 3] float32 RGB normalized [0..1]
 * Output: [1, 7] action probabilities:
 *   0=IDLE, 1=FIRE, 2=JUMP, 3=MEDKIT, 4=RUN, 5=MOVE_LEFT, 6=MOVE_RIGHT
 */
public class TfliteVisionPilot {

    public static final int INPUT_W = 160;
    public static final int INPUT_H = 90;
    public static final int NUM_ACTIONS = 7;

    public static final String[] ACTION_NAMES = {
            "IDLE", "FIRE", "JUMP", "MEDKIT", "RUN", "MOVE_LEFT", "MOVE_RIGHT"
    };

    private Interpreter interpreter;
    private final ByteBuffer inputBuffer;
    private final int[] pixelBuf = new int[INPUT_W * INPUT_H];
    public long lastInferenceMs = 0;

    public TfliteVisionPilot() {
        inputBuffer = ByteBuffer.allocateDirect(4 * INPUT_W * INPUT_H * 3);
        inputBuffer.order(ByteOrder.nativeOrder());
    }

    public boolean loadModelFromFile(File modelFile) {
        close();
        if (modelFile == null || !modelFile.exists()) return false;
        try {
            FileInputStream fis = new FileInputStream(modelFile);
            FileChannel fc = fis.getChannel();
            MappedByteBuffer mbb = fc.map(FileChannel.MapMode.READ_ONLY, 0, fc.size());
            Interpreter.Options opts = new Interpreter.Options();
            opts.setNumThreads(4);
            interpreter = new Interpreter(mbb, opts);
            fis.close();
            return true;
        } catch (Exception e) {
            close();
            return false;
        }
    }

    public boolean isLoaded() {
        return interpreter != null;
    }

    /**
     * Runs millisecond offline inference on a live game screen Bitmap.
     * Returns predicted action index (0..6).
     */
    public int predictAction(Bitmap frame) {
        if (interpreter == null || frame == null) return 0;
        long t0 = System.nanoTime();
        Bitmap scaled = Bitmap.createScaledBitmap(frame, INPUT_W, INPUT_H, false);
        scaled.getPixels(pixelBuf, 0, INPUT_W, 0, 0, INPUT_W, INPUT_H);
        if (scaled != frame) scaled.recycle();

        inputBuffer.rewind();
        for (int p : pixelBuf) {
            inputBuffer.putFloat(((p >> 16) & 0xFF) / 255.0f);
            inputBuffer.putFloat(((p >> 8) & 0xFF) / 255.0f);
            inputBuffer.putFloat((p & 0xFF) / 255.0f);
        }

        float[][] output = new float[1][NUM_ACTIONS];
        interpreter.run(inputBuffer, output);
        lastInferenceMs = (System.nanoTime() - t0) / 1_000_000L;

        int bestIdx = 0;
        float bestProb = output[0][0];
        for (int i = 1; i < NUM_ACTIONS; i++) {
            if (output[0][i] > bestProb) {
                bestProb = output[0][i];
                bestIdx = i;
            }
        }
        return bestProb >= 0.45f ? bestIdx : 0;
    }

    public static File getLocalModelFile(Context ctx) {
        return new File(ctx.getFilesDir(), "game_brain.tflite");
    }

    public void close() {
        if (interpreter != null) {
            try { interpreter.close(); } catch (Exception ignored) {}
            interpreter = null;
        }
    }
}
