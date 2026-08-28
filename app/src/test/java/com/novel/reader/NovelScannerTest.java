package com.novel.reader;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 单元测试：NovelScanner 扫描 + 书名提取
 */
public class NovelScannerTest {

    @Test
    public void extractTitleFromHtml_normal() {
        String html = "<html><head><title>穿书反派，把阴湿女主养成病娇了 - 在线阅读</title></head></html>";
        assertEquals("穿书反派，把阴湿女主养成病娇了", Novel.extractTitleFromHtml(html));
    }

    @Test
    public void extractTitleFromHtml_noSuffix() {
        String html = "<title>莫惹病娇：被病娇姐姐拿捏了</title>";
        assertEquals("莫惹病娇：被病娇姐姐拿捏了", Novel.extractTitleFromHtml(html));
    }

    @Test
    public void extractTitleFromHtml_pipeSuffix() {
        String html = "<title>合租奇遇记 | 在线阅读</title>";
        assertEquals("合租奇遇记", Novel.extractTitleFromHtml(html));
    }

    @Test
    public void extractTitleFromHtml_noTitle() {
        assertEquals("", Novel.extractTitleFromHtml("<html><body>no title</body></html>"));
    }

    @Test
    public void extractTitleFromHtml_null() {
        assertEquals("", Novel.extractTitleFromHtml(null));
    }

    @Test
    public void extractTitle_novel5() {
        assertEquals("小说 5", Novel.extractTitle("/sdcard/NovelReader/novel5.html"));
    }

    @Test
    public void extractTitle_chineseName() {
        assertEquals("穿书反派", Novel.extractTitle("/sdcard/NovelReader/穿书反派.html"));
    }

    @Test
    public void scanDir_nonexistent() {
        assertTrue(NovelScanner.scanDir(new File("/nonexistent_dir_xyz")).isEmpty());
    }

    @Test
    public void scanDir_extractsRealTitle() {
        File dir = new File(System.getProperty("java.io.tmpdir"), "test_novels_" + System.currentTimeMillis());
        dir.mkdirs();
        try {
            // novel5.html 带真实书名 title
            String html5 = "<html><head><title>穿书反派，把阴湿女主养成病娇了 - 在线阅读</title></head><body></body></html>";
            File f5 = new File(dir, "novel5.html");
            Files.write(f5.toPath(), html5.getBytes(StandardCharsets.UTF_8));

            String html3 = "<html><head><title>莫惹病娇 - 在线阅读</title></head></html>";
            File f3 = new File(dir, "novel3.html");
            Files.write(f3.toPath(), html3.getBytes(StandardCharsets.UTF_8));

            new File(dir, "readme.txt").createNewFile();  // 应被忽略

            List<Novel> books = NovelScanner.scanDir(dir);
            assertEquals(2, books.size());
            // 按文件名排序：novel3 在 novel5 前
            assertEquals("莫惹病娇", books.get(0).title);
            assertEquals("穿书反派，把阴湿女主养成病娇了", books.get(1).title);
        } catch (Exception e) {
            fail(e.getMessage());
        } finally {
            File[] fs = dir.listFiles();
            if (fs != null) {
                for (File f : fs) if (f.isFile()) f.delete();
            }
            dir.delete();
        }
    }

    @Test
    public void scanDir_fallbackToFilename() {
        File dir = new File(System.getProperty("java.io.tmpdir"), "test_novels_fb_" + System.currentTimeMillis());
        dir.mkdirs();
        try {
            // 无 title 的 HTML → fallback 文件名
            File f = new File(dir, "novel2.html");
            Files.write(f.toPath(), "<html><body>no title</body></html>".getBytes(StandardCharsets.UTF_8));

            List<Novel> books = NovelScanner.scanDir(dir);
            assertEquals(1, books.size());
            assertEquals("小说 2", books.get(0).title);
        } catch (Exception e) {
            fail(e.getMessage());
        } finally {
            File[] fs = dir.listFiles();
            if (fs != null) for (File f : fs) if (f.isFile()) f.delete();
            dir.delete();
        }
    }
}
