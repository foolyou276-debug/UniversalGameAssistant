package com.universal.gameassistant;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.List;
import java.util.Locale;
import java.util.Random;

public class AiCoPilotHelper {

    public interface ReplyCallback {
        void onReply(String replyText);
    }

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean voiceEnabled = true;
    private final AiMemoryManager memory;
    private final Random rng = new Random();

    private static final String[] HYPE_LINES = {
            "Let's go! Keep your aim steady, zone is yours!",
            "Nice pace! Pre-aim corners and watch your mini-map.",
            "Stay sharp! High ground wins fights every single time.",
            "Smooth frames! Reload behind cover and clutch this!"
    };

    public AiCoPilotHelper(Context ctx) {
        memory = new AiMemoryManager(ctx);
        try {
            tts = new TextToSpeech(ctx.getApplicationContext(), status -> {
                if (status == TextToSpeech.SUCCESS) {
                    tts.setLanguage(Locale.US);
                    tts.setSpeechRate(1.08f);
                    ttsReady = true;
                }
            });
        } catch (Exception ignored) {}
    }

    public AiMemoryManager getMemory() {
        return memory;
    }

    public void setVoiceEnabled(boolean enabled) {
        this.voiceEnabled = enabled;
        if (!enabled && tts != null) {
            try { tts.stop(); } catch (Exception ignored) {}
        }
    }

    public boolean isVoiceEnabled() {
        return voiceEnabled;
    }

    public void speak(String text) {
        if (voiceEnabled && ttsReady && tts != null && text != null && !text.isEmpty()) {
            try { tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ai_copilot"); } catch (Exception ignored) {}
        }
    }

    public void askAi(String userMsg, String unusedKey, int fps, float tempC, int pingMs, ReplyCallback cb) {
        String lower = userMsg.toLowerCase(Locale.US).trim();
        String reply;

        // 1. Teach AI to remember something ("remember ...", "yaad rakh ...", "save ...")
        if (lower.startsWith("remember ") || lower.startsWith("yaad ") || lower.startsWith("save ")) {
            memory.addMemory(userMsg.trim());
            reply = "Memory saved! I will remember: " + userMsg.trim();
        }
        // 2. Show all memories ("memory", "kya yaad hai")
        else if (lower.contains("memory") || lower.contains("yaad hai") || lower.contains("what do you remember")) {
            List<String> all = memory.getAllMemories();
            if (all.isEmpty()) {
                reply = "My memory is empty right now. Tell me 'remember ...' and I will save it!";
            } else {
                StringBuilder sb = new StringBuilder("I remember (" + all.size() + "): ");
                int start = Math.max(0, all.size() - 3);
                for (int i = start; i < all.size(); i++) {
                    if (i > start) sb.append(" | ");
                    sb.append(all.get(i));
                }
                reply = sb.toString();
            }
        }
        // 3. Clear memory
        else if (lower.contains("forget all") || lower.contains("clear memory")) {
            memory.clearMemories();
            reply = "All AI memories cleared!";
        }
        // 4. Search memory first before falling back to gaming tips
        else {
            String recalled = memory.searchMemory(userMsg);
            if (recalled != null) {
                reply = "From my memory: " + recalled;
            } else {
                reply = getSmartOfflineReply(lower, fps, tempC, pingMs);
            }
        }

        cb.onReply(reply);
        speak(reply);
    }

    private String getSmartOfflineReply(String q, int fps, float tempC, int pingMs) {
        if (q.contains("sens") || q.contains("headshot") || q.contains("aim")) {
            return "Pro Tip: Set Touch Sensitivity to +4 or +5, enable Crosshair Studio, and map your Fire button in HUD Mapper!";
        }
        if (q.contains("lag") || q.contains("fps") || q.contains("boost")) {
            return String.format(Locale.US, "Live %d FPS (%.1f°C). Tap 1-Click Cleaner, turn ON Net Firewall, and lock 90/120 FPS!", fps, tempC);
        }
        if (q.contains("ping") || q.contains("net") || q.contains("dns")) {
            return String.format(Locale.US, "Live ping is %s. Run DNS Speed Test to auto-select the fastest DNS!", pingMs > 0 ? (pingMs + "ms") : "checking");
        }
        if (q.contains("hot") || q.contains("heat") || q.contains("temp") || q.contains("battery")) {
            return String.format(Locale.US, "Phone temp is %.1f°C. Switch to Battery Saver mode to cool down.", tempC);
        }
        return HYPE_LINES[rng.nextInt(HYPE_LINES.length)];
    }

    public void shutdown() {
        try { if (tts != null) { tts.stop(); tts.shutdown(); tts = null; } } catch (Exception ignored) {}
    }
}
