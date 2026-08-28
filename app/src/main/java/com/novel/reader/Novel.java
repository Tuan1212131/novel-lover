package com.novel.reader;

/**
 * 小说数据模型
 */
public class Novel {
    public final String filePath;
    public final String title;
    public final long size;
    public boolean favorite;   // 是否收藏(置顶)

    public Novel(String filePath, String title, long size) {
        this.filePath = filePath;
        this.title = (title != null && !title.isEmpty()) ? title : extractTitle(filePath);
        this.size = size;
        this.favorite = false;
    }

    /**
     * 从 HTML 内容提取书名（<title>标签）
     * 格式：<title>书名 - 在线阅读</title> → 书名
     */
    public static String extractTitleFromHtml(String html) {
        if (html == null) return "";
        int idx = html.indexOf("<title>");
        if (idx >= 0) {
            int end = html.indexOf("</title>", idx);
            if (end > idx) {
                String t = html.substring(idx + 7, end).trim();
                // 去掉 " - 后缀"
                int dash = t.lastIndexOf(" - ");
                if (dash > 0) t = t.substring(0, dash);
                // 去掉 " | " 后缀（如有）
                int pipe = t.lastIndexOf(" | ");
                if (pipe > 0) t = t.substring(0, pipe);
                return t.trim();
            }
        }
        return "";
    }

    /**
     * 从文件路径提取标题（fallback）
     * novel5.html -> "小说 5"
     */
    public static String extractTitle(String path) {
        String name = path;
        int idx = path.lastIndexOf('/');
        if (idx >= 0) name = path.substring(idx + 1);
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);
        if (name.startsWith("novel") && name.length() > 5) {
            String num = name.substring(5);
            if (num.matches("\\d+")) {
                return "小说 " + num;
            }
        }
        return name;
    }

    @Override
    public String toString() {
        return title;
    }
}
