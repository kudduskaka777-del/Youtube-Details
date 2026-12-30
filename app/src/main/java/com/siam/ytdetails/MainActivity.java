package com.siam.ytdetails;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private WebView web;
    private final ExecutorService pool = Executors.newFixedThreadPool(4);
    private String pendingLink = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setMediaPlaybackRequiresUserGesture(true);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.setBackgroundColor(0xFF020617);
        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        pendingLink = extractLink(getIntent());
        web.loadUrl("file:///android_asset/index.html");
        web.postDelayed(() -> {
            if (!pendingLink.isEmpty()) pushLink(pendingLink);
        }, 900);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        String l = extractLink(i);
        if (!l.isEmpty()) pushLink(l);
    }

    private String extractLink(Intent i) {
        if (i == null) return "";
        if (Intent.ACTION_SEND.equals(i.getAction())) {
            String t = i.getStringExtra(Intent.EXTRA_TEXT);
            return t == null ? "" : t.trim();
        }
        if (Intent.ACTION_VIEW.equals(i.getAction()) && i.getData() != null) return i.getDataString();
        return "";
    }

    private void pushLink(String l) {
        String js = "window.__openLink && window.__openLink(" + JSONObject.quote(l) + ")";
        web.evaluateJavascript(js, null);
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    public class Bridge {
        @JavascriptInterface public String paste() {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(MainActivity.this);
                return t == null ? "" : t.toString().trim();
            }
            return "";
        }

        @JavascriptInterface public void copy(String text) {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("YouTube Details", text == null ? "" : text));
        }

        @JavascriptInterface public void toast(String msg) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show());
        }

        @JavascriptInterface public void download(String url, String name) {
            runOnUiThread(() -> {
                try {
                    DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                    r.setTitle(name);
                    r.setDescription("YouTube Details");
                    r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                    DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                    dm.enqueue(r);
                    Toast.makeText(MainActivity.this, "Downloading to Downloads: " + name, Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Download failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface public String getKey() {
            SharedPreferences p = getSharedPreferences("ytdetails", MODE_PRIVATE);
            return p.getString("apiKey", "");
        }

        @JavascriptInterface public void setKey(String k) {
            getSharedPreferences("ytdetails", MODE_PRIVATE).edit()
                .putString("apiKey", k == null ? "" : k.trim()).apply();
        }

        /** Async GET; result delivered to window.__fetchCb(id, ok, body). */
        @JavascriptInterface public void fetch(final String id, final String url) {
            pool.execute(() -> {
                boolean ok = false; String body = "";
                HttpURLConnection c = null;
                try {
                    c = (HttpURLConnection) new URL(url).openConnection();
                    c.setConnectTimeout(20000); c.setReadTimeout(30000);
                    c.setInstanceFollowRedirects(true);
                    c.setRequestProperty("User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/124 Safari/537.36");
                    c.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
                    c.setRequestProperty("Cookie", "CONSENT=YES+cb; SOCS=CAI");
                    int code = c.getResponseCode();
                    InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                    StringBuilder sb = new StringBuilder();
                    if (in != null) {
                        BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                        char[] buf = new char[16384]; int n; int total = 0;
                        while ((n = br.read(buf)) > 0 && total < 10_000_000) { sb.append(buf, 0, n); total += n; }
                        br.close();
                    }
                    body = sb.toString();
                    ok = code < 400;
                    if (!ok) body = "HTTP " + code;
                } catch (Exception e) {
                    body = e.getMessage() == null ? "Network error" : e.getMessage();
                } finally { if (c != null) c.disconnect(); }
                final boolean fok = ok; final String fbody = body;
                runOnUiThread(() -> web.evaluateJavascript(
                    "window.__fetchCb(" + JSONObject.quote(id) + "," + fok + "," + JSONObject.quote(fbody) + ")", null));
            });
        }
    }
}
