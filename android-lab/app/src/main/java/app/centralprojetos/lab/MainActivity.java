package app.centralprojetos.lab;

import android.app.Activity;
import android.os.Bundle;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebViewClient;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;

public final class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String START = "https://" + HOST + "/assets/index.html";
    private static final List<String> PATHS = Arrays.asList("/assets/index.html", "/assets/lab.js", "/assets/style.css");
    private WebView web;
    private static boolean allowed(Uri uri) {
        return "https".equals(uri.getScheme()) && HOST.equals(uri.getEncodedAuthority())
            && PATHS.contains(uri.getEncodedPath()) && uri.getEncodedQuery() == null;
    }
    private static WebResourceResponse blocked() {
        return new WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden",
            java.util.Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
    }
    // Lab-only: fixed mapping, never derive a filesystem path from a URL.
    // All three files are bundled, no network or dynamic content.
    private WebResourceResponse bundled(Uri uri) {
        if (!allowed(uri)) return null;
        final String name, type;
        switch (uri.getEncodedPath()) {
            case "/assets/index.html": name = "index.html"; type = "text/html"; break;
            case "/assets/lab.js": name = "lab.js"; type = "application/javascript"; break;
            case "/assets/style.css": name = "style.css"; type = "text/css"; break;
            default: return null;
        }
        try {
            return new WebResourceResponse(type, "UTF-8", getAssets().open(name));
        } catch (IOException e) {
            return null;
        }
    }
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        web = new WebView(this);
        WebView.setWebContentsDebuggingEnabled(false);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !START.equals(request.getUrl().toString());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (!"GET".equals(request.getMethod()) || !allowed(request.getUrl())) return blocked();
                WebResourceResponse response = bundled(request.getUrl());
                return response == null ? blocked() : response;
            }
        });
        FrameLayout layout = new FrameLayout(this);
        layout.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        layout.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(layout);
        web.loadUrl(START);
    }
    @Override protected void onDestroy() {
        if (web != null) {
            if (web.getParent() instanceof ViewGroup) ((ViewGroup) web.getParent()).removeView(web);
            web.destroy(); web = null;
        }
        super.onDestroy();
    }
}
