package com.novel.reader;

import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;

/**
 * 阅读器：WebView 加载本地 HTML，注入书签 + 书架返回功能（JS 桥）
 * 优化：加载时不遍历段落（避免大文件卡顿），点书签按钮才进入标记模式
 */
public class ReaderActivity extends AppCompatActivity {
    private WebView webView;
    private BookmarkBridge bridge;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reader);

        final String path = getIntent().getStringExtra("path");
        String title = getIntent().getStringExtra("title");
        if (title != null) setTitle(title);

        webView = findViewById(R.id.webview);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE); // 避免缓存旧内容

        final String key = new File(path).getName();
        SharedPrefsBookmarkStore store = new SharedPrefsBookmarkStore(this);
        bridge = new BookmarkBridge(store, key, new Runnable() {
            @Override public void run() { finish(); }
        });
        webView.addJavascriptInterface(bridge, "NovelBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                injectLightScript(view, bridge);
            }
        });

        webView.loadUrl("file://" + path);
    }

    /**
     * 轻量注入：拦截书架链接 + 书签按钮（点按钮才遍历段落）
     */
    private void injectLightScript(WebView view, BookmarkBridge bridge) {
        String saved = bridge.loadBookmark();
        String savedId = saved == null ? "" : saved;
        savedId = savedId.replace("\\", "\\\\").replace("'", "\\'");

        String script =
            "(function(){" +
            "  if(window.__bookmarkInjected) return; window.__bookmarkInjected=true;" +
            // 拦截书架链接（精确匹配，避免误拦）
            "  var shelf=document.querySelectorAll('a[href=\"index.html\"],a[href=\"./index.html\"],a[href=\"../index.html\"]');" +
            "  for(var i=0;i<shelf.length;i++){" +
            "    shelf[i].addEventListener('click',function(e){ e.preventDefault(); if(window.NovelBridge) NovelBridge.goBackToShelf(); });" +
            "  }" +
            // 书签按钮
            "  var btn=document.createElement('button');" +
            "  btn.textContent='🔖';" +
            "  btn.style.cssText='position:fixed;top:16px;right:16px;z-index:9999;font-size:18px;padding:8px 11px;border:none;border-radius:50%;background:#4285f4;color:#fff;cursor:pointer;opacity:0.9;';" +
            "  document.body.appendChild(btn);" +
            "  btn.onclick=function(){" +
            "    var mark=document.querySelectorAll('.novel-content p');" +
            "    if(mark.length===0) mark=document.querySelectorAll('p');" +
            "    for(var j=0;j<mark.length;j++){" +
            "      (function(p){ p.style.cursor='pointer'; p.style.outline='1px dashed rgba(66,133,244,0.5)';" +
            "        p.onclick=function(){ var id=p.id||p.getAttribute('id');" +
            "          if(id&&window.NovelBridge){ NovelBridge.saveBookmark(id); }" +
            "          for(var k=0;k<mark.length;k++){ mark[k].style.outline=''; mark[k].onclick=null; mark[k].style.cursor=''; }" +
            "          alert('✅ 已标记，下次进入自动跳转');" +
            "        };" +
            "      })(mark[j]);" +
            "    }" +
            "  };" +
            // 恢复书签（getElementById 快速定位）
            "  var saved='" + savedId + "';" +
            "  if(saved){ var el=document.getElementById(saved);" +
            "    if(el){ setTimeout(function(){ el.scrollIntoView({behavior:'smooth',block:'center'});" +
            "      el.style.background='rgba(255,200,0,0.35)';" +
            "      setTimeout(function(){ el.style.background=''; },2500);" +
            "    },400); }" +
            "  }" +
            "})();";

        view.evaluateJavascript(script, null);
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
