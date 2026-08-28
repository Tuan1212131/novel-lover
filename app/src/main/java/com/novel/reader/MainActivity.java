package com.novel.reader;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.FileObserver;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 书架主页：扫描 /sdcard/NovelReader/ 下的 HTML 小说
 * - 支持黑夜/白天切换（保存偏好）
 * - 顶部搜索栏：按书名过滤
 * - 收藏置顶（SharedPreferences 持久化）
 * - 行内删除按钮：删除小说文件
 * - FileObserver 防抖监测
 */
public class MainActivity extends AppCompatActivity implements BookAdapter.OnBookActionListener {
    private static final String PREFS = "novel_settings";
    private static final String KEY_THEME = "theme_mode";
    private static final String KEY_FAVORITES = "favorite_paths";

    private ListView listView;
    private EditText searchBox;
    private Button themeBtn;
    private FileObserver fileObserver;
    private boolean watching = false;

    // 数据
    private List<Novel> allBooks = new ArrayList<>();      // 扫描到的全部(已收藏置顶排序)
    private List<Novel> shownBooks = new ArrayList<>();    // 过滤后显示的
    private BookAdapter adapter;
    private String currentQuery = "";

    private final Object lock = new Object();
    private long lastRefresh = 0;
    private final Runnable pendingRefresh = new Runnable() {
        @Override public void run() {
            synchronized (lock) { lastRefresh = 0; }
            loadBooks();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        listView = findViewById(R.id.bookList);
        searchBox = findViewById(R.id.searchBox);
        themeBtn = findViewById(R.id.btnTheme);
        updateThemeBtnText();

        Button refreshBtn = findViewById(R.id.btnRefresh);
        refreshBtn.setOnClickListener(v -> loadBooks());
        themeBtn.setOnClickListener(v -> toggleTheme());

        // 搜索过滤
        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                currentQuery = s == null ? "" : s.toString();
                applyFilter();
            }
        });

        setupPermissionAndLoad();
    }

    // ---------- 收藏持久化 ----------
    private Set<String> loadFavorites() {
        SharedPreferences sp = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return new HashSet<>(sp.getStringSet(KEY_FAVORITES, new HashSet<>()));
    }

    private void saveFavorites(Set<String> favs) {
        getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_FAVORITES, favs).apply();
    }

    // ---------- 收藏切换 ----------
    @Override
    public void onFavoriteToggle(Novel novel, int position) {
        Set<String> favs = loadFavorites();
        if (favs.contains(novel.filePath)) {
            favs.remove(novel.filePath);
            Toast.makeText(this, "已取消收藏", Toast.LENGTH_SHORT).show();
        } else {
            favs.add(novel.filePath);
            Toast.makeText(this, "⭐ 已收藏（置顶）", Toast.LENGTH_SHORT).show();
        }
        saveFavorites(favs);
        loadBooks();
    }

    // ---------- 删除 ----------
    @Override
    public void onDelete(final Novel novel, int position) {
        new AlertDialog.Builder(this)
            .setTitle("删除小说")
            .setMessage("确定删除《" + novel.title + "》？\n对应的 HTML 文件也会被删除。")
            .setPositiveButton("删除", (d, w) -> doDelete(novel))
            .setNegativeButton("取消", null)
            .show();
    }

    private void doDelete(Novel novel) {
        try {
            File f = new File(novel.filePath);
            boolean ok = f.exists() && f.delete();
            // 删除收藏标记
            Set<String> favs = loadFavorites();
            if (favs.remove(novel.filePath)) saveFavorites(favs);
            if (ok) {
                Toast.makeText(this, "已删除《" + novel.title + "》", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "删除失败（文件不存在或权限不足）", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "删除异常: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        loadBooks();
    }

    // ---------- 加载 + 排序 + 过滤 ----------
    private void loadBooks() {
        try {
            File dir = new File(Environment.getExternalStorageDirectory(), NovelScanner.DIR_NAME);
            List<Novel> scanned = NovelScanner.scanDir(dir);
            Set<String> favs = loadFavorites();
            // 收藏置顶排序 (并打上收藏标记)
            allBooks = ShelfLogic.applyFavorites(scanned, favs);
            applyFilter();
        } catch (Exception e) {
            Toast.makeText(this, "读取书架失败，请检查「所有文件访问」权限", Toast.LENGTH_LONG).show();
        }
    }

    private void applyFilter() {
        if (allBooks == null) return;
        shownBooks = ShelfLogic.filterByTitle(allBooks, currentQuery);
        int textColor = getColor(R.color.shelf_text);
        adapter = new BookAdapter(this, shownBooks, textColor, this);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, pos, id) -> {
            Novel n = shownBooks.get(pos);
            Intent intent = new Intent(MainActivity.this, ReaderActivity.class);
            intent.putExtra("path", n.filePath);
            intent.putExtra("title", n.title);
            startActivity(intent);
        });
    }

    // ---------- 主题 ----------
    private void applySavedTheme() {
        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int mode = prefs.getInt(KEY_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    private void toggleTheme() {
        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int current = prefs.getInt(KEY_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        int next = (current == AppCompatDelegate.MODE_NIGHT_YES)
                ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_YES;
        prefs.edit().putInt(KEY_THEME, next).apply();
        AppCompatDelegate.setDefaultNightMode(next);
        recreate();
    }

    private void updateThemeBtnText() {
        SharedPreferences prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int mode = prefs.getInt(KEY_THEME, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        themeBtn.setText(mode == AppCompatDelegate.MODE_NIGHT_YES ? "☀️" : "🌙");
    }

    // ---------- 权限 + 监听 ----------
    private void setupPermissionAndLoad() {
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
            Toast.makeText(this, "请授予「所有文件访问」权限后返回", Toast.LENGTH_LONG).show();
        }
        loadBooks();
        startWatching();
    }

    private void startWatching() {
        File dir = new File(Environment.getExternalStorageDirectory(), NovelScanner.DIR_NAME);
        if (!dir.exists()) {
            try { dir.mkdirs(); } catch (Exception e) { return; }
        }
        try {
            fileObserver = new FileObserver(dir.getAbsolutePath(),
                FileObserver.CREATE | FileObserver.DELETE | FileObserver.MODIFY | FileObserver.MOVED_TO) {
                @Override public void onEvent(int event, String path) {
                    if (path != null && path.endsWith(".html")) {
                        debounceRefresh();
                    }
                }
            };
            fileObserver.startWatching();
            watching = true;
        } catch (Exception e) {
        }
    }

    private void debounceRefresh() {
        synchronized (lock) {
            long now = System.currentTimeMillis();
            if (now - lastRefresh < 800) {
                listView.removeCallbacks(pendingRefresh);
                listView.postDelayed(pendingRefresh, 800);
            } else {
                lastRefresh = now;
                runOnUiThread(this::loadBooks);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBooks();
        updateThemeBtnText();
        if (!watching) startWatching();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (fileObserver != null) {
            try { fileObserver.stopWatching(); } catch (Exception e) {}
        }
    }
}
