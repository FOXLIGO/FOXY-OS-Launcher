package com.foxy.launcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

public final class CategoryStore {
    public static final String CAT_GAMES = "games";
    public static final String CAT_BOOKS = "books";
    public static final String CAT_PC = "pc";
    public static final String CAT_ALL = "all";

    private static final String PREFS_NAME = "foxy_launcher_categories";
    private static final String KEY_PREFIX = "pin_";

    private static final String[] GAME_KEYWORDS = {
            "game", "asphalt", "smash", "vector", "subway", "hill", "driving",
            "shadow", "candy", "epsxe", "mame", "retroarch", "myboy", "ppsspp",
            "militia", "alto", "jetpack"
    };

    private static final String[] BOOK_KEYWORDS = {
            "koreader", "readera", "kindle", "pdf", "epub", "moonreader",
            "fbreader", "documents"
    };

    private static final String[] PC_KEYWORDS = {
            "spacedesk", "monitor", "thermalcontrol", "remote", "vnc", "scrcpy"
    };

    private final SharedPreferences prefs;

    public CategoryStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getUserPin(String packageName) {
        return prefs.getString(KEY_PREFIX + packageName, null);
    }

    public void setUserPin(String packageName, String category) {
        SharedPreferences.Editor ed = prefs.edit();
        if (category == null) {
            ed.remove(KEY_PREFIX + packageName);
        } else {
            ed.putString(KEY_PREFIX + packageName, category);
        }
        ed.apply();
    }

    public boolean matchesCategory(AppEntry entry, String category) {
        if (CAT_ALL.equals(category)) {
            return true;
        }
        String pinned = getUserPin(entry.packageName);
        if (pinned != null) {
            return pinned.equals(category);
        }
        String haystack = (entry.packageName + " " + entry.label).toLowerCase(Locale.US);
        if (CAT_GAMES.equals(category)) {
            return containsAny(haystack, GAME_KEYWORDS);
        }
        if (CAT_BOOKS.equals(category)) {
            return containsAny(haystack, BOOK_KEYWORDS);
        }
        if (CAT_PC.equals(category)) {
            return entry.isBuiltinShortcut || containsAny(haystack, PC_KEYWORDS);
        }
        return false;
    }

    private static boolean containsAny(String haystack, String[] keywords) {
        for (String kw : keywords) {
            if (haystack.contains(kw)) {
                return true;
            }
        }
        return false;
    }
}
