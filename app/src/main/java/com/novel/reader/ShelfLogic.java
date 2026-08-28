package com.novel.reader;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 书架纯逻辑 (可单元测试)
 * - 收藏置顶排序
 * - 按书名搜索过滤
 * - 同文件路径去重
 */
public class ShelfLogic {

    /**
     * 应用收藏标记 + 收藏置顶排序 (稳定: 同组内保持原顺序)
     */
    public static List<Novel> applyFavorites(List<Novel> books, Set<String> favPaths) {
        List<Novel> favs = new ArrayList<>();
        List<Novel> others = new ArrayList<>();
        for (Novel n : books) {
            n.favorite = favPaths != null && favPaths.contains(n.filePath);
            (n.favorite ? favs : others).add(n);
        }
        List<Novel> result = new ArrayList<>(favs);
        result.addAll(others);
        return result;
    }

    /**
     * 按书名过滤 (忽略大小写, contains)
     */
    public static List<Novel> filterByTitle(List<Novel> books, String query) {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>(books);
        }
        String q = query.trim().toLowerCase();
        List<Novel> result = new ArrayList<>();
        for (Novel n : books) {
            if (n.title != null && n.title.toLowerCase().contains(q)) {
                result.add(n);
            }
        }
        return result;
    }

    /**
     * 去重: 同名小说只保留一本 (按 filePath 排序后保留最小的), 用于清理重复
     * 返回需要删除的文件路径列表
     */
    public static List<String> findDuplicates(List<Novel> books) {
        // 按标题分组
        java.util.Map<String, List<Novel>> byTitle = new java.util.LinkedHashMap<>();
        for (Novel n : books) {
            List<Novel> list = byTitle.computeIfAbsent(n.title, k -> new ArrayList<>());
            list.add(n);
        }
        List<String> toDelete = new ArrayList<>();
        for (List<Novel> group : byTitle.values()) {
            if (group.size() <= 1) continue;
            // 保留 filePath 最小的 (lexicographic), 删除其余
            Novel keep = group.get(0);
            for (int i = 1; i < group.size(); i++) {
                if (group.get(i).filePath.compareTo(keep.filePath) < 0) {
                    keep = group.get(i);
                }
            }
            for (Novel n : group) {
                if (n != keep) toDelete.add(n.filePath);
            }
        }
        return toDelete;
    }
}
