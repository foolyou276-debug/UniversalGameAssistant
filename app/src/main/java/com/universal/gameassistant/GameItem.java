package com.universal.gameassistant;

import android.graphics.drawable.Drawable;

public class GameItem {
    public final String name;
    public final String packageName;
    public final Drawable icon;

    public GameItem(String name, String packageName, Drawable icon) {
        this.name = name;
        this.packageName = packageName;
        this.icon = icon;
    }
}
