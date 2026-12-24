package com.foxy.launcher;

import android.graphics.drawable.Drawable;

public final class AppEntry {
    public final String packageName;
    public final String activityName;
    public final String label;
    public final Drawable icon;
    public final boolean isBuiltinShortcut;

    public AppEntry(String packageName, String activityName, String label, Drawable icon, boolean isBuiltinShortcut) {
        this.packageName = packageName;
        this.activityName = activityName;
        this.label = label;
        this.icon = icon;
        this.isBuiltinShortcut = isBuiltinShortcut;
    }
}
