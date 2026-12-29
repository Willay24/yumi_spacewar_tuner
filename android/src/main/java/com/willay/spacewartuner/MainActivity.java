package com.willay.spacewartuner;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.view.View;
import android.webkit.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    // Fake https origin, served entirely from the APK's assets
    private static final String HOST = "app.local";
    private WebView web;
    private KsuBridge bridge;
    private volatile String insetsCss = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        if (!night) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10 /* LIGHT_NAVIGATION_BAR */;
        getWindow().getDecorView().setSystemUiVisibility(flags);

        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        bridge = new KsuBridge(this, web);
        web.addJavascriptInterface(bridge, "ksu");

        web.setWebViewClient(new WebViewClient() {
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                // The page holds a root bridge: nothing outside the APK may load in it
                if (HOST.equals(request.getUrl().getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, request.getUrl())); } catch (Exception ignored) { }
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest request) {
                return serve(request.getUrl().getScheme(), request.getUrl().getHost(), request.getUrl().getPath());
            }
        });

        web.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { @Override public android.view.WindowInsets onApplyWindowInsets(View v, android.view.WindowInsets insets) {
            float d = getResources().getDisplayMetrics().density;
            int top = Math.round(insets.getSystemWindowInsetTop() / d);
            int bottom = Math.round(insets.getSystemWindowInsetBottom() / d);
            insetsCss = ":root{--safe-area-inset-top:" + top + "px;--safe-area-inset-bottom:" + bottom + "px}";
            web.evaluateJavascript("document.documentElement.style.setProperty('--safe-area-inset-top','" + top
                    + "px');document.documentElement.style.setProperty('--safe-area-inset-bottom','" + bottom + "px')", null);
            return insets;
        } });

        web.setBackgroundColor(Color.TRANSPARENT); // no white flash before the page paints
        setContentView(web);
        web.loadUrl("https://" + HOST + "/index.html");
    }

    /** System dialog first; once Android stops showing it, open the settings page. */
    void askNotifications() {
        String permission = "android.permission.POST_NOTIFICATIONS";
        boolean asked = getPreferences(MODE_PRIVATE).getBoolean("asked", false);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(permission) != 0
                && (!asked || shouldShowRequestPermissionRationale(permission))) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("asked", true).apply();
            requestPermissions(new String[]{permission}, 1);
        } else {
            startActivity(new Intent("android.settings.APP_NOTIFICATION_SETTINGS")
                    .putExtra("android.provider.extra.APP_PACKAGE", getPackageName()));
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        refreshPermissions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissions();
    }

    private void refreshPermissions() {
        web.evaluateJavascript("dispatchEvent(new Event('app-permissions'))", null);
    }

    private WebResourceResponse serve(String scheme, String host, String path) {
        try {
            if ("ksu".equals(scheme) && "icon".equals(host)) {
                Drawable icon = getPackageManager().getApplicationIcon(path.substring(1));
                Bitmap bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
                icon.setBounds(0, 0, 96, 96);
                icon.draw(new Canvas(bitmap));
                ByteArrayOutputStream png = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, png);
                return new WebResourceResponse("image/png", null, new ByteArrayInputStream(png.toByteArray()));
            }
            if (!HOST.equals(host)) return response("text/plain", new ByteArrayInputStream(new byte[0]));
            if (path.equals("/internal/insets.css")) return css(insetsCss);
            if (path.equals("/internal/colors.css")) return css(monetCss());
            String mime = path.endsWith(".js") ? "text/javascript" : path.endsWith(".css") ? "text/css"
                    : path.endsWith(".html") ? "text/html" : path.endsWith(".svg") ? "image/svg+xml"
                    : path.endsWith(".webp") ? "image/webp" : path.endsWith(".woff2") ? "font/woff2"
                    : "application/octet-stream";
            return response(mime, getAssets().open(path.substring(1)));
        } catch (Exception e) {
            return response("text/plain", new ByteArrayInputStream(new byte[0]));
        }
    }

    /** Material You accent on Android 12+, like the root manager provides. */
    private String monetCss() {
        int id = getResources().getIdentifier("system_accent1_500", "color", "android");
        if (Build.VERSION.SDK_INT < 31 || id == 0) return "";
        return String.format(":root{--primary:#%06x}", getColor(id) & 0xffffff);
    }

    private static WebResourceResponse css(String text) {
        return response("text/css", new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    private static WebResourceResponse response(String mime, InputStream data) {
        return new WebResourceResponse(mime, "utf-8", data);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        bridge.close();
        web.destroy();
        super.onDestroy();
    }
}
