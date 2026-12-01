package ru.tenzathirty.neuropump;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Base64;
import android.webkit.DownloadListener;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.app.Activity;
import android.os.Message;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * NeuroPump — обёртка WebView вокруг встроенной веб-сборки.
 * Вся логика (игры, прогресс, экраны) — в assets/www (Vite + React).
 * Сеть нужна только для API (рейтинг, Premium-проверка по коду привязки).
 */
public class MainActivity extends Activity {

    private WebView webView;

    /** Сохраняет data:image/...;base64 в Галерею (картинка серии из веб-сборки). */
    private void saveDataImage(String url) {
        if (url == null || !url.startsWith("data:image/")) return;
        try {
            int comma = url.indexOf(',');
            if (comma < 0) return;
            byte[] bytes = Base64.decode(url.substring(comma + 1), Base64.DEFAULT);
            String filename = "neuropump-" + System.currentTimeMillis() + ".png";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, filename);
                values.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/NeuroPump");
                Uri uri = getContentResolver().insert(
                        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) return;
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    if (out != null) out.write(bytes);
                }
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES);
                File file = new File(dir, filename);
                try (OutputStream out = new FileOutputStream(file)) {
                    out.write(bytes);
                }
                MediaScannerConnection.scanFile(this, new String[]{file.getAbsolutePath()},
                        new String[]{"image/png"}, null);
            }
        } catch (Exception ignored) { }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);           // localStorage — прогресс и код привязки
        s.setAllowFileAccess(true);             // file:///android_asset/*
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportMultipleWindows(true);      // чтобы срабатывал onCreateWindow при window.open

        // window.open(...) в JS идёт мимо shouldOverrideUrlLoading — ловим здесь
        // и отправляем ссылку наружу (Telegram/браузер), а не в белый экран WebView.
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog,
                                          boolean isUserGesture, Message resultMsg) {
                final WebView popup = new WebView(MainActivity.this);
                popup.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, String url) {
                        if (url != null && (url.startsWith("http://") || url.startsWith("https://")
                                || url.startsWith("tg://"))) {
                            try {
                                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                            } catch (ActivityNotFoundException e) {
                                if (url.startsWith("tg://")) {
                                    try {
                                        startActivity(new Intent(Intent.ACTION_VIEW,
                                                Uri.parse("https://t.me/neuropump_bot")));
                                    } catch (ActivityNotFoundException ignored) { }
                                }
                            }
                        }
                        return true; // никогда не грузим «всплывшее» окно внутри приложения
                    }
                });
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(popup);
                resultMsg.sendToTarget();
                return true;
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url == null) return false;
                Uri uri = Uri.parse(url);
                String scheme = uri.getScheme() == null ? "" : uri.getScheme();
                // Картинка серии: data:image/png;base64 — сохраняем в Галерею, не грузим как страницу
                if (url.startsWith("data:image/")) {
                    saveDataImage(url);
                    return true;
                }
                // Встроенная сборка и наш API остаются внутри WebView
                if (scheme.equals("file") || scheme.equals("about")) {
                    return false;
                }
                if ((scheme.equals("http") || scheme.equals("https"))
                        && url.startsWith("https://neuropump-api.10za30.ru")) {
                    return false;
                }
                // Всё остальное — наружу: https://t.me/... в Telegram/браузер,
                // tg://resolve?... — напрямую в Telegram. Без этого WebView
                // показывал белый экран net::ERR_UNKNOWN_URL_SCHEME.
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                    startActivity(intent);
                } catch (ActivityNotFoundException e) {
                    // tg:// без установленного Telegram — открываем веб-версию
                    if (scheme.equals("tg")) {
                        try {
                            startActivity(new Intent(Intent.ACTION_VIEW,
                                    Uri.parse("https://t.me/neuropump_bot")));
                        } catch (ActivityNotFoundException ignored) { }
                    }
                }
                return true;
            }
        });
        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent,
                                        String contentDisposition, String mimetype,
                                        long contentLength) {
                saveDataImage(url);
            }
        });
        webView.loadUrl("file:///android_asset/www/index.html");
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
