package com.universal.gameassistant;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AiMemoryManager {

    private final SharedPreferences prefs;

    public AiMemoryManager(Context ctx) {
        prefs = ctx.getSharedPreferences("game_assistant_prefs", Context.MODE_PRIVATE);
    }

    public void addMemory(String fact) {
        if (fact == null || fact.trim().isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(prefs.getString("ai_memory_json", "[]"));
            String clean = fact.trim();
            for (int i = 0; i < arr.length(); i++) {
                if (clean.equalsIgnoreCase(arr.optString(i))) return;
            }
            arr.put(clean);
            // Keep latest 50 memories
            while (arr.length() > 50) {
                JSONArray trimmed = new JSONArray();
                for (int i = 1; i < arr.length(); i++) trimmed.put(arr.get(i));
                arr = trimmed;
            }
            prefs.edit().putString("ai_memory_json", arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    public List<String> getAllMemories() {
        List<String> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString("ai_memory_json", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i);
                if (!s.isEmpty()) list.add(s);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public String searchMemory(String query) {
        String q = query.toLowerCase(Locale.US);
        String[] words = q.split("\s+");
        List<String> all = getAllMemories();
        String best = null;
        int bestScore = 0;
        for (String mem : all) {
            String m = mem.toLowerCase(Locale.US);
            int score = 0;
            for (String w : words) {
                if (w.length() >= 3 && m.contains(w)) score++;
            }
            if (score > bestScore) {
                bestScore = score;
                best = mem;
            }
        }
        return best;
    }

    public void clearMemories() {
        prefs.edit().remove("ai_memory_json").apply();
    }
}
