package com.novel.reader;

/**
 * 书签存储抽象接口（便于单元测试 mock）
 */
public interface BookmarkStore {
    void save(String key, String value);
    String load(String key);
    void clear(String key);
}
