package com.novel.reader;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 用 SharedPreferences 存书签（App 私有存储，持久）
 */
public class SharedPrefsBookmarkStore implements BookmarkStore {
    private static final String PREFS_NAME = "novel_bookmarks";
    private final SharedPreferences prefs;

    public SharedPrefsBookmarkStore(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Override
    public void save(String key, String value) {
        prefs.edit().putString(key, value).apply();
    }

    @Override
    public String load(String key) {
        return prefs.getString(key, "");
    }

    @Override
    public void clear(String key) {
        prefs.edit().remove(key).apply();
    }
}
