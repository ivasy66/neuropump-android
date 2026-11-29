package ru.tenzathirty.neuropump;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.app.Activity;

/**
 * NeuroPump — обёртка WebView вокруг встроенной веб-сборки.
 * Вся логика (игры, прогресс, экраны) — в assets/www (Vite + React).
 * Сеть нужна только для API (рейтинг, Premium-проверка по коду привязки).
 */
public class MainActivity extends Activity {

    private WebView webView;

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

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url == null) return false;
                Uri uri = Uri.parse(url);
                String scheme = uri.getScheme() == null ? "" : uri.getScheme();
                // Встроенная сборка и наш API остаются внутри WebView
                if (scheme.equals("file") || scheme.equals("about") || scheme.equals("data")) {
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
