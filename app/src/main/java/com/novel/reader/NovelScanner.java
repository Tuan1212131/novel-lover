package com.novel.reader;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 扫描小说目录，发现所有 .html 小说，提取书名
 * 目录：/sdcard/NovelReader/
 * 所有文件操作带异常保护，权限不足返回空（不崩溃）
 */
public class NovelScanner {
    public static final String DIR_NAME = "NovelReader";

    public static List<Novel> scanDir(File dir) {
        List<Novel> list = new ArrayList<>();
        if (dir == null || !dir.exists() || !dir.isDirectory()) {
            return list;
        }
        File[] files;
        try {
            files = dir.listFiles();
        } catch (Exception e) {
            // 权限/IO 异常：返回空，不崩溃
            return list;
        }
        if (files != null) {
            for (File f : files) {
                try {
                    if (f.isFile() && f.getName().toLowerCase().endsWith(".html")) {
                        list.add(new Novel(f.getAbsolutePath(), extractTitleFromFile(f), f.length()));
                    }
                } catch (Exception e) {
                    // 单个文件异常跳过
                }
            }
        }
        Collections.sort(list, new Comparator<Novel>() {
            @Override
            public int compare(Novel a, Novel b) {
                return a.filePath.compareTo(b.filePath);
            }
        });
        return list;
    }

    public static String extractTitleFromFile(File f) {
        try {
            FileInputStream fis = new FileInputStream(f);
            byte[] buf = new byte[8192];
            int n;
            try {
                n = fis.read(buf);
            } finally {
                fis.close();
            }
            if (n > 0) {
                String content = new String(buf, 0, n, StandardCharsets.UTF_8);
                String t = Novel.extractTitleFromHtml(content);
                if (!t.isEmpty()) return t;
            }
        } catch (Exception e) {
            // ignore
        }
        return Novel.extractTitle(f.getAbsolutePath());
    }
}
