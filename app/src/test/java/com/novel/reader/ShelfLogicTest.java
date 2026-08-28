package com.novel.reader;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ShelfLogicTest {

    private Novel novel(String path, String title) {
        return new Novel(path, title, 100);
    }

    @Test
    public void testApplyFavorites_收藏置顶() {
        Novel a = novel("/sdcard/NovelReader/novel1.html", "甲书");
        Novel b = novel("/sdcard/NovelReader/novel2.html", "乙书");
        Novel c = novel("/sdcard/NovelReader/novel3.html", "丙书");
        Set<String> favs = new HashSet<>(Arrays.asList(b.filePath));

        List<Novel> result = ShelfLogic.applyFavorites(Arrays.asList(a, b, c), favs);

        assertEquals(3, result.size());
        assertEquals("乙书", result.get(0).title);   // 收藏的置顶
        assertTrue(result.get(0).favorite);
        assertFalse(result.get(1).favorite);
        // 非收藏保持原顺序
        assertEquals("甲书", result.get(1).title);
        assertEquals("丙书", result.get(2).title);
    }

    @Test
    public void testApplyFavorites_无收藏保持原序() {
        Novel a = novel("/sdcard/NovelReader/novel1.html", "甲书");
        Novel b = novel("/sdcard/NovelReader/novel2.html", "乙书");
        List<Novel> result = ShelfLogic.applyFavorites(Arrays.asList(a, b), new HashSet<>());
        assertEquals("甲书", result.get(0).title);
        assertEquals("乙书", result.get(1).title);
        assertFalse(result.get(0).favorite);
    }

    @Test
    public void testFilterByTitle_按书名搜索() {
        Novel a = novel("/sdcard/NovelReader/novel1.html", "合租室友是女同");
        Novel b = novel("/sdcard/NovelReader/novel2.html", "穿书反派");
        Novel c = novel("/sdcard/NovelReader/novel3.html", "无法离开我的病娇妻子");

        List<Novel> r1 = ShelfLogic.filterByTitle(Arrays.asList(a, b, c), "病娇");
        assertEquals(1, r1.size());
        assertEquals("无法离开我的病娇妻子", r1.get(0).title);

        // 空查询返回全部
        List<Novel> r2 = ShelfLogic.filterByTitle(Arrays.asList(a, b, c), "");
        assertEquals(3, r2.size());

        // 空格 trim
        List<Novel> r3 = ShelfLogic.filterByTitle(Arrays.asList(a, b, c), "  合租  ");
        assertEquals(1, r3.size());
    }

    @Test
    public void testFindDuplicates_找重复同名() {
        Novel a = novel("/sdcard/NovelReader/novel10.html", "同一本书");
        Novel b = novel("/sdcard/NovelReader/novel14.html", "同一本书");
        Novel c = novel("/sdcard/NovelReader/novel2.html", "另一本");

        List<String> dup = ShelfLogic.findDuplicates(Arrays.asList(a, b, c));
        // 同名的两个文件, 保留 novel10 (较小), 删除 novel14
        assertEquals(1, dup.size());
        assertEquals("/sdcard/NovelReader/novel14.html", dup.get(0));
    }

    @Test
    public void testFilter_无匹配返回空() {
        Novel a = novel("/sdcard/NovelReader/novel1.html", "甲书");
        List<Novel> r = ShelfLogic.filterByTitle(Arrays.asList(a), "不存在的书");
        assertEquals(0, r.size());
    }
}
