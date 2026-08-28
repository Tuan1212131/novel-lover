package com.novel.reader;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 单元测试：BookmarkBridge 书签 + 返回书架回调
 */
public class BookmarkBridgeTest {

    static class InMemoryStore implements BookmarkStore {
        private final Map<String, String> map = new HashMap<>();
        @Override public void save(String key, String value) { map.put(key, value); }
        @Override public String load(String key) { return map.getOrDefault(key, ""); }
        @Override public void clear(String key) { map.remove(key); }
    }

    @Test
    public void saveAndLoad() {
        BookmarkStore store = new InMemoryStore();
        BookmarkBridge bridge = new BookmarkBridge(store, "novel5.html");
        bridge.saveBookmark("p123");
        assertEquals("p123", bridge.loadBookmark());
    }

    @Test
    public void clear() {
        BookmarkStore store = new InMemoryStore();
        BookmarkBridge bridge = new BookmarkBridge(store, "novel5.html");
        bridge.saveBookmark("p123");
        bridge.clearBookmark();
        assertEquals("", bridge.loadBookmark());
    }

    @Test
    public void saveEmpty_doesNotOverwrite() {
        BookmarkStore store = new InMemoryStore();
        BookmarkBridge bridge = new BookmarkBridge(store, "novel5.html");
        bridge.saveBookmark("p50");
        bridge.saveBookmark("");
        assertEquals("p50", bridge.loadBookmark());
    }

    @Test
    public void saveNull_doesNotOverwrite() {
        BookmarkStore store = new InMemoryStore();
        BookmarkBridge bridge = new BookmarkBridge(store, "novel5.html");
        bridge.saveBookmark("p50");
        bridge.saveBookmark(null);
        assertEquals("p50", bridge.loadBookmark());
    }

    @Test
    public void differentKeys_isolated() {
        BookmarkStore store = new InMemoryStore();
        BookmarkBridge b1 = new BookmarkBridge(store, "novel5.html");
        BookmarkBridge b2 = new BookmarkBridge(store, "novel3.html");
        b1.saveBookmark("p5");
        b2.saveBookmark("p9");
        assertEquals("p5", b1.loadBookmark());
        assertEquals("p9", b2.loadBookmark());
    }

    @Test
    public void loadEmpty_returnsEmpty() {
        BookmarkStore store = new InMemoryStore();
        BookmarkBridge bridge = new BookmarkBridge(store, "novel1.html");
        assertEquals("", bridge.loadBookmark());
    }

    @Test
    public void goBackToShelf_triggersCallback() {
        BookmarkStore store = new InMemoryStore();
        final AtomicBoolean called = new AtomicBoolean(false);
        BookmarkBridge bridge = new BookmarkBridge(store, "novel5.html", new Runnable() {
            @Override public void run() { called.set(true); }
        });
        bridge.goBackToShelf();
        assertTrue("回调应被调用", called.get());
    }

    @Test
    public void goBackToShelf_noCallback_noCrash() {
        BookmarkStore store = new InMemoryStore();
        BookmarkBridge bridge = new BookmarkBridge(store, "novel5.html");  // 无回调
        bridge.goBackToShelf();  // 不应崩溃
        assertTrue(true);
    }
}
