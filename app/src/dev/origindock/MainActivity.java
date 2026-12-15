package dev.origindock;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ResolveInfo;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.net.Uri;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

/** Home screen: asks "Choose mode" on every boot, then becomes that mode. */
public class MainActivity extends Activity {
    static final String DOCK_URL = "http://127.0.0.1:8765/"; // PC helper, forwarded over USB by `adb reverse`
    static final String BG_URL = DOCK_URL + "phone-bg";      // served from this phone, not the PC
    static final int PICK_BG = 1, SHARE_SCREEN = 2;
    MirrorMonitor monitor; // Camera Assist monitor view while shown
    WebView web;
    SharedPreferences prefs;
    volatile Thread speaker; // plays the PC's sound while set
    String mode;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("dock", MODE_PRIVATE);
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false); // muted video backgrounds autoplay
        web.addJavascriptInterface(new Bridge(), "Dock");
        web.setWebViewClient(new WebViewClient() {
            @Override public void onReceivedError(WebView v, int code, String desc, String url) {
                if (url.startsWith(DOCK_URL)) v.loadUrl("file:///android_asset/waiting.html");
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return r.getUrl().toString().startsWith(BG_URL) ? background(r.getRequestHeaders().get("Range")) : null;
            }
        });
        setContentView(web);
    }

    @Override protected void onNewIntent(Intent i) { // from the quick-settings "Dock mode" tile
        super.onNewIntent(i);
        setIntent(i);
    }

    @Override protected void onResume() {
        super.onResume();
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN);
        int boot = Settings.Global.getInt(getContentResolver(), Settings.Global.BOOT_COUNT, 0);
        if (prefs.getInt("boot", -1) != boot) // new boot -> always ask again
            prefs.edit().putInt("boot", boot).remove("mode").apply();
        if (getIntent().getBooleanExtra("chooseMode", false)) {
            getIntent().removeExtra("chooseMode");
            prefs.edit().remove("mode").apply();
        }
        show(prefs.getString("mode", null));
    }

    void show(String m) {
        mode = m;
        boolean dock = "dock".equals(m);
        if (dock) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // the dock page applies the saved rotation itself; everything else follows the sensor
        setRequestedOrientation(dock ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        if (m == null) web.loadUrl("file:///android_asset/picker.html");
        else if (dock) web.loadUrl(DOCK_URL);
        else if ("phone".equals(m)) openPhoneLauncher();
        else if ("camera".equals(m)) web.loadUrl("file:///android_asset/camera.html");
        else web.loadUrl("file:///android_asset/soon.html#" + m);
    }

    void openPhoneLauncher() { // hand over to the normal LineageOS home screen
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(home, 0)) {
            String pkg = r.activityInfo.packageName;
            // skip ourselves and Settings' FallbackHome (a system placeholder apps aren't allowed to start)
            if (pkg.equals(getPackageName()) || pkg.equals("com.android.settings")) continue;
            try { // plain MAIN intent: Android restricts apps from starting another activity *as* HOME
                startActivity(new Intent(Intent.ACTION_MAIN).setClassName(pkg, r.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            } catch (RuntimeException e) { android.util.Log.w("originDOCK", "launcher " + pkg + " not startable", e); }
        }
        prefs.edit().remove("mode").apply(); // no usable launcher: never crash-loop, show the picker instead
        web.loadUrl("file:///android_asset/picker.html");
    }

    File bgFile() { return new File(getFilesDir(), "background"); }

    /** Serves the picked background from app storage, with Range support so videos can loop. */
    WebResourceResponse background(String range) {
        File f = bgFile();
        if (!f.exists()) return new WebResourceResponse("text/plain", null, 404, "Not Found", null, null);
        try {
            long size = f.length(), start = 0, end = size - 1;
            if (range != null && range.startsWith("bytes=")) {
                String[] p = range.substring(6).split("-", -1);
                if (!p[0].isEmpty()) start = Long.parseLong(p[0]);
                if (p.length > 1 && !p[1].isEmpty()) end = Math.min(Long.parseLong(p[1]), size - 1);
            }
            InputStream in = new FileInputStream(f);
            in.skip(start);
            Map<String, String> h = new HashMap<>();
            h.put("Accept-Ranges", "bytes");
            h.put("Content-Length", String.valueOf(end - start + 1));
            if (range != null) h.put("Content-Range", "bytes " + start + "-" + end + "/" + size);
            String mime = prefs.getString("bgMime", "image/jpeg");
            return new WebResourceResponse(mime, null, range != null ? 206 : 200, range != null ? "Partial Content" : "OK", h, in);
        } catch (Exception e) {
            return new WebResourceResponse("text/plain", null, 500, "Error", null, null);
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == SHARE_SCREEN && res == RESULT_OK && data != null) {
            startForegroundService(new Intent(this, MirrorService.class).putExtra("code", res).putExtra("data", data));
            try { startActivity(new Intent(android.provider.MediaStore.INTENT_ACTION_VIDEO_CAMERA)); } // open the phone's own camera app
            catch (RuntimeException ignored) { }
            return;
        }
        if (req != PICK_BG || res != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        new Thread(() -> { // copy into app storage so it survives even if the original file is deleted
            try (InputStream in = getContentResolver().openInputStream(uri); OutputStream out = new java.io.FileOutputStream(bgFile())) {
                byte[] buf = new byte[1 << 16];
                for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
                prefs.edit().putString("bgMime", getContentResolver().getType(uri)).apply();
                runOnUiThread(() -> web.evaluateJavascript("window.onBackground&&onBackground()", null));
            } catch (Exception ignored) { }
        }).start();
    }

    /** Phone as PC speaker: reads 16-bit PCM from the helper (USB, port 8766) and plays it with low latency. */
    void runSpeaker() {
        Thread me = Thread.currentThread();
        while (speaker == me) {
            try (java.net.Socket sock = new java.net.Socket("127.0.0.1", 8766)) {
                InputStream in = new java.io.BufferedInputStream(sock.getInputStream(), 1 << 16);
                StringBuilder head = new StringBuilder();
                for (int c; (c = in.read()) != 10 && c >= 0; ) head.append((char) c); // header line ends at '\n'
                int rate = Integer.parseInt(head.toString().split(" ")[1]);
                int min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT);
                AudioTrack track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                        .setAudioFormat(new AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                        .setBufferSizeInBytes(min).setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY).build();
                track.play();
                byte[] buf = new byte[4096];
                long maxBacklog = rate * 4L * 40 / 1000; // keep at most ~40 ms queued: less echo next to the laptop speakers
                try {
                    for (int n; speaker == me && (n = in.read(buf)) > 0; ) {
                        track.write(buf, 0, n & ~3);
                        int extra = in.available() - (int) maxBacklog;
                        if (extra > 0) in.skip(extra & ~3);
                    }
                } finally { track.release(); }
            } catch (Exception e) {
                try { Thread.sleep(1000); } catch (InterruptedException ie) { return; } // helper not up yet: retry
            }
        }
    }

    static void su(String cmd) { // needs root granted to this app in KernelSU
        try { Runtime.getRuntime().exec(new String[]{"su", "-c", cmd}); } catch (Exception ignored) { }
    }

    class Bridge {
        @JavascriptInterface public void setMode(String m) {
            if (m == null) prefs.edit().remove("mode").apply(); else prefs.edit().putString("mode", m).apply();
            runOnUiThread(() -> show(m));
        }
        @JavascriptInterface public void chooseMode() { setMode(null); }
        @JavascriptInterface public boolean isHomeScreen() { // "Phone" mode only makes sense when we are the launcher
            ResolveInfo r = getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0);
            return r != null && r.activityInfo != null && getPackageName().equals(r.activityInfo.packageName);
        }
        @JavascriptInterface public String getSettings() { return prefs.getString("settings", "{}"); }
        @JavascriptInterface public void saveSettings(String json) { prefs.edit().putString("settings", json).apply(); }
        @JavascriptInterface public String background() { // "" | "image" | "video"
            return bgFile().exists() ? prefs.getString("bgMime", "image/").split("/")[0] : "";
        }
        @JavascriptInterface public void pickBackground() {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                    .putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
            startActivityForResult(i, PICK_BG);
        }
        @JavascriptInterface public void clearBackground() { bgFile().delete(); }
        @JavascriptInterface public void setSpeaker(boolean on) {
            if (on && speaker == null) { speaker = new Thread(MainActivity.this::runSpeaker, "speaker"); speaker.start(); }
            if (!on) speaker = null;
        }
        @JavascriptInterface public boolean speakerOn() { return speaker != null; }
        @JavascriptInterface public void startMonitor() {
            runOnUiThread(() -> {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                monitor = new MirrorMonitor(MainActivity.this);
                setContentView(monitor.view());
                monitor.start();
            });
        }
        @JavascriptInterface public void startSender() {
            runOnUiThread(() -> startActivityForResult(getSystemService(android.media.projection.MediaProjectionManager.class)
                    .createScreenCaptureIntent(), SHARE_SCREEN));
        }
        @JavascriptInterface public void stopSender() { stopService(new Intent(MainActivity.this, MirrorService.class)); }
        @JavascriptInterface public String senderStatus() { return MirrorService.status; }
        @JavascriptInterface public void retry() { runOnUiThread(() -> web.loadUrl(DOCK_URL)); }
        @JavascriptInterface public void vibrate(int ms) {
            Vibrator v = getSystemService(Vibrator.class);
            if (v != null) v.vibrate(VibrationEffect.createWaveform(new long[]{0, ms, 120, ms}, -1)); // double buzz: easy to notice
        }
        @JavascriptInterface public String phoneInfo() {
            ConnectivityManager cm = getSystemService(ConnectivityManager.class);
            NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
            BatteryManager bm = getSystemService(BatteryManager.class);
            int plugged = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                    .getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            return "{\"wifi\":" + getSystemService(WifiManager.class).isWifiEnabled()
                    + ",\"wifiConnected\":" + (nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
                    + ",\"bt\":" + (Settings.Global.getInt(getContentResolver(), "bluetooth_on", 0) == 1)
                    + ",\"battery\":" + bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    + ",\"charging\":" + (plugged != 0) + "}";
        }
        @JavascriptInterface public void setWifi(boolean on) { su("cmd wifi set-wifi-enabled " + (on ? "enabled" : "disabled")); }
        @JavascriptInterface public void setBluetooth(boolean on) { su("cmd bluetooth_manager " + (on ? "enable" : "disable")); }
        @JavascriptInterface public void setOrientation(String o) {
            int v = "reverse".equals(o) ? ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                  : "portrait".equals(o) ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                  : "auto".equals(o) ? ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                  : ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
            runOnUiThread(() -> { if ("dock".equals(mode)) setRequestedOrientation(v); });
        }
    }

    @Override public void onBackPressed() {
        if (monitor != null) { monitor.stop(); monitor = null; setContentView(web); show(mode); return; }
        if ("dock".equals(mode)) web.evaluateJavascript("window.dockBack&&dockBack()", null);
        else new Bridge().chooseMode();
    }
}
