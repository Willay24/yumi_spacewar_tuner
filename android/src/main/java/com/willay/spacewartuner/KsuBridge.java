package com.willay.spacewartuner;

import android.app.Activity;
import android.content.pm.*;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;
import java.util.concurrent.*;
import org.json.*;

/** The subset of the KernelSU `window.ksu` API that the WebUI uses. */
final class KsuBridge {
    private final Activity activity;
    private final WebView web;
    private final RootShell shell;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();

    KsuBridge(Activity activity, WebView web) {
        this.activity = activity;
        this.web = web;
        shell = new RootShell(activity.getCacheDir());
    }

    @JavascriptInterface
    public void exec(final String command, final String options, final String callback) {
        if (!callback.matches("[A-Za-z0-9_]+")) return;
        worker.execute(new Runnable() { public void run() {
            String cwd = "";
            try { cwd = new JSONObject(options).optString("cwd"); } catch (JSONException ignored) { }
            RootShell.Result r = shell.exec(cwd.isEmpty() ? command : "cd " + RootShell.quote(cwd) + "\n" + command);
            final String js = "window['" + callback + "']&&window['" + callback + "'](" + r.code + ","
                    + JSONObject.quote(r.out) + "," + JSONObject.quote(r.err) + ")";
            activity.runOnUiThread(new Runnable() { public void run() {
                if (!activity.isDestroyed()) web.evaluateJavascript(js, null);
            } });
        } });
    }

    @JavascriptInterface
    public void toast(final String message) {
        activity.runOnUiThread(new Runnable() { public void run() {
            Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
        } });
    }

    @JavascriptInterface
    public String listPackages(String type) {
        JSONArray names = new JSONArray();
        for (ApplicationInfo a : activity.getPackageManager().getInstalledApplications(0)) {
            boolean system = (a.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if ("all".equals(type) || system == "system".equals(type)) names.put(a.packageName);
        }
        return names.toString();
    }

    @JavascriptInterface
    public String getPackagesInfo(String json) {
        JSONArray result = new JSONArray();
        PackageManager pm = activity.getPackageManager();
        try {
            JSONArray names = new JSONArray(json);
            for (int i = 0; i < names.length(); i++) {
                try {
                    PackageInfo p = pm.getPackageInfo(names.getString(i), 0);
                    result.put(new JSONObject()
                            .put("packageName", p.packageName)
                            .put("appLabel", p.applicationInfo.loadLabel(pm).toString())
                            .put("versionName", p.versionName)
                            .put("uid", p.applicationInfo.uid)
                            .put("isSystem", (p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0));
                } catch (PackageManager.NameNotFoundException ignored) { }
            }
        } catch (JSONException ignored) { }
        return result.toString();
    }

    @JavascriptInterface public String moduleInfo() { return "{\"id\":\"yumi\",\"moduleDir\":\"/data/adb/modules/yumi\"}"; }
    @JavascriptInterface public void enableEdgeToEdge(boolean on) { /* always on */ }
    @JavascriptInterface public void fullScreen(boolean on) { }
    @JavascriptInterface public void exit() { activity.runOnUiThread(new Runnable() { public void run() { activity.finish(); } }); }

    // App-only extras; the WebUI checks they exist before calling
    @JavascriptInterface
    public boolean notificationsGranted() {
        return activity.getSystemService(android.app.NotificationManager.class).areNotificationsEnabled();
    }

    @JavascriptInterface
    public void requestNotifications() {
        activity.runOnUiThread(new Runnable() { public void run() { ((MainActivity) activity).askNotifications(); } });
    }

    @JavascriptInterface public void showStatus(String mode) { Status.show(activity, mode); }

    void close() {
        worker.shutdownNow();
        // not synchronized with a running command on purpose: never block the UI thread
        new Thread() { public void run() { shell.close(); } }.start();
    }
}
