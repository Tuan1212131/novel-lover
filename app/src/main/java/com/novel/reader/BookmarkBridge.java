package com.novel.reader;

import android.webkit.JavascriptInterface;

/**
 * WebView JS 桥：页面 JS 通过 window.NovelBridge 调用
 * 保存/读取书签、返回书架
 */
public class BookmarkBridge {
    private final BookmarkStore store;
    private final String key;
    private final Runnable closeCallback;

    public BookmarkBridge(BookmarkStore store, String key) {
        this(store, key, null);
    }

    public BookmarkBridge(BookmarkStore store, String key, Runnable closeCallback) {
        this.store = store;
        this.key = key;
        this.closeCallback = closeCallback;
    }

    @JavascriptInterface
    public void saveBookmark(String paraId) {
        if (paraId != null && !paraId.isEmpty()) {
            store.save(key, paraId);
        }
    }

    @JavascriptInterface
    public String loadBookmark() {
        String v = store.load(key);
        return v == null ? "" : v;
    }

    @JavascriptInterface
    public void clearBookmark() {
        store.clear(key);
    }

    /**
     * 返回书架：关闭当前阅读页
     */
    @JavascriptInterface
    public void goBackToShelf() {
        if (closeCallback != null) {
            closeCallback.run();
        }
    }

    public String getKey() {
        return key;
    }
}
