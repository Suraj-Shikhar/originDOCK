package dev.origindock;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.provider.DocumentsContract;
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
import org.json.JSONArray;
import org.json.JSONObject;

/** Asks "Choose mode" on every boot, then becomes that mode. */
public class MainActivity extends Activity {
    static final String USB_URL = "http://127.0.0.1:8765/"; // PC helper over USB (`adb reverse`); otherwise found on Wi-Fi
    volatile String dockUrl = USB_URL;                          // the PC we are talking to right now
    static final int PICK_BG = 1, SHARE_SCREEN = 2, PICK_GALLERY = 3;
    MirrorMonitor monitor; // Camera Assist monitor view while shown
    WebView web;
    SharedPreferences prefs;
    volatile Thread speaker; // plays the PC's sound while set
    String mode;
    LocationListener gps; // Bike mode speedometer while set
    Location lastFix;
    double tripM;
    BikeLink bikeLink; // Bike screen: receives music/calls/notifications from the main phone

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
                if (url.startsWith(dockUrl)) v.loadUrl("file:///android_asset/waiting.html");
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                // background and gallery files come from this phone, whichever PC address the page was loaded from
                String path = r.getUrl().getPath(), range = r.getRequestHeaders().get("Range");
                if ("/phone-bg".equals(path)) return background(range);
                return "/gallery".equals(path) ? galleryFile(Uri.parse(r.getUrl().getQueryParameter("u")), range) : null;
            }
        });
        setContentView(web);
        String host = prefs.getString("pcHost", null), token = prefs.getString("pcToken", null);
        if (host != null && token != null) android.webkit.CookieManager.getInstance().setCookie("http://" + host + ":8765", "od=" + token + "; Max-Age=315360000; Path=/");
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
        if ("bike".equals(m)) startGps(); else stopGps();
        // the main phone (sending) must not also announce itself as a bike screen
        if ("bike".equals(m) && !BikeService.enabled(this)) startBikeLink(); else stopBikeLink();
        if (dock || "gallery".equals(m) || "bike".equals(m)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // the dock page applies the saved rotation itself; everything else follows the sensor
        setRequestedOrientation(dock ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        if (!prefs.getBoolean("introDone", false)) web.loadUrl("file:///android_asset/intro.html");
        else if (m == null) web.loadUrl("file:///android_asset/picker.html");
        else if (dock) connectDock();
        else if ("bike".equals(m)) web.loadUrl("file:///android_asset/bike.html");
        else if ("gallery".equals(m)) web.loadUrl("file:///android_asset/gallery.html");
        else if ("camera".equals(m)) web.loadUrl("file:///android_asset/camera.html");
        else web.loadUrl("file:///android_asset/picker.html");
    }

    /** USB first (no pairing), else the PC on this Wi-Fi: saved address, else found by broadcast; pairs if needed. */
    void connectDock() {
        web.loadUrl("file:///android_asset/waiting.html#looking");
        new Thread(() -> {
            String url = null, pairWith = null;
            if (hello(USB_URL) != null) url = USB_URL;
            else {
                java.util.List<String> hosts = new java.util.ArrayList<>();
                String saved = prefs.getString("pcHost", null);
                if (saved != null) hosts.add(saved);
                hosts.addAll(discover());
                for (String h : hosts) {
                    JSONObject r = hello("http://" + h + ":8765/");
                    if (r == null) continue;
                    if (r.optBoolean("paired")) { url = "http://" + h + ":8765/"; prefs.edit().putString("pcHost", h).apply(); break; }
                    if (pairWith == null) pairWith = h + "|" + r.optString("name", "your PC");
                }
            }
            String go = url, pairing = pairWith;
            runOnUiThread(() -> {
                if (!"dock".equals(mode)) return;  // the user left meanwhile
                if (go != null) { dockUrl = go; web.loadUrl(go); }
                else if (pairing != null) web.loadUrl("file:///android_asset/pair.html#" + Uri.encode(pairing));
                else web.loadUrl("file:///android_asset/waiting.html");
            });
        }, "find-pc").start();
    }

    /** GET /api/hello with our pairing cookie; null if nothing answers. */
    JSONObject hello(String base) {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(base + "api/hello").openConnection();
            c.setConnectTimeout(700); c.setReadTimeout(1500);
            String token = prefs.getString("pcToken", null);
            if (token != null) c.setRequestProperty("Cookie", "od=" + token);
            try (InputStream in = c.getInputStream()) { return new JSONObject(new String(in.readAllBytes(), "UTF-8")); }
        } catch (Exception e) { return null; }
    }

    /** Ask the local network "ORIGINDOCK?"; every PC helper answers. */
    java.util.List<String> discover() {
        java.util.List<String> found = new java.util.ArrayList<>();
        try (java.net.DatagramSocket s = new java.net.DatagramSocket()) {
            s.setBroadcast(true); s.setSoTimeout(1200);
            byte[] q = "ORIGINDOCK?".getBytes();
            s.send(new java.net.DatagramPacket(q, q.length, java.net.InetAddress.getByName("255.255.255.255"), 8767));
            byte[] buf = new byte[128];
            while (true) {
                java.net.DatagramPacket p = new java.net.DatagramPacket(buf, buf.length);
                s.receive(p);
                if (new String(p.getData(), 0, p.getLength()).startsWith("ORIGINDOCK ")) found.add(p.getAddress().getHostAddress());
            }
        } catch (Exception timeoutOrNoWifi) { }
        return found;
    }

    void startGps() {
        if (gps != null) return;
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 0);
            return;
        }
        tripM = prefs.getFloat("tripM", 0);  // the trip survives app restarts
        gps = l -> {
            if (l.getAccuracy() < 25) { // ignore poor fixes, and GPS drift while standing still
                if (lastFix != null && l.getSpeed() > 1) { tripM += l.distanceTo(lastFix); prefs.edit().putFloat("tripM", (float) tripM).apply(); }
                lastFix = l;
            }
            web.evaluateJavascript("window.onGps&&onGps(" + l.getSpeed() * 3.6 + "," + tripM / 1000 + "," + l.getAccuracy()
                    + "," + (l.hasBearing() ? l.getBearing() : -1) + ")", null);
        };
        getSystemService(LocationManager.class).requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, gps, getMainLooper());
    }

    void stopGps() {
        if (gps == null) return;
        getSystemService(LocationManager.class).removeUpdates(gps);
        gps = null;
        lastFix = null;
    }

    void startBikeLink() {
        if (bikeLink != null) return;
        bikeLink = new BikeLink(getSystemService(android.net.nsd.NsdManager.class), line -> {
            String js;
            try { js = new JSONObject(line).toString(); } // only plain JSON reaches the page, never code
            catch (Exception e) { return; }
            runOnUiThread(() -> web.evaluateJavascript("window.onBike&&onBike(" + js + ")", null));
        });
        bikeLink.start();
    }

    void stopBikeLink() {
        if (bikeLink != null) { bikeLink.stop(); bikeLink = null; }
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED && "bike".equals(mode)) startGps();
    }

    File bgFile() { return new File(getFilesDir(), "background"); }

    /** Serves the picked background from app storage, with Range support so videos can loop. */
    WebResourceResponse background(String range) {
        File f = bgFile();
        if (!f.exists()) return new WebResourceResponse("text/plain", null, 404, "Not Found", null, null);
        try {
            return serve(new FileInputStream(f), f.length(), prefs.getString("bgMime", "image/jpeg"), range);
        } catch (Exception e) {
            return new WebResourceResponse("text/plain", null, 500, "Error", null, null);
        }
    }

    /** Serves one photo/video from the folder picked for Gallery mode. */
    WebResourceResponse galleryFile(Uri u, String range) {
        try {
            AssetFileDescriptor afd = getContentResolver().openAssetFileDescriptor(u, "r");
            return serve(afd.createInputStream(), afd.getLength(), getContentResolver().getType(u), range);
        } catch (Exception e) {
            return new WebResourceResponse("text/plain", null, 404, "Not Found", null, null);
        }
    }

    /** Streams a file with Range support so videos can play and loop. size < 0 = unknown. */
    WebResourceResponse serve(InputStream in, long size, String mime, String range) throws java.io.IOException {
        if (size < 0) return new WebResourceResponse(mime, null, in);
        long start = 0, end = size - 1;
        if (range != null && range.startsWith("bytes=")) {
            String[] p = range.substring(6).split("-", -1);
            if (!p[0].isEmpty()) start = Long.parseLong(p[0]);
            if (p.length > 1 && !p[1].isEmpty()) end = Math.min(Long.parseLong(p[1]), size - 1);
        }
        in.skip(start);
        Map<String, String> h = new HashMap<>();
        h.put("Accept-Ranges", "bytes");
        h.put("Content-Length", String.valueOf(end - start + 1));
        if (range != null) h.put("Content-Range", "bytes " + start + "-" + end + "/" + size);
        return new WebResourceResponse(mime, null, range != null ? 206 : 200, range != null ? "Partial Content" : "OK", h, in);
    }

    /** Every photo/video under a picked folder, subfolders included. */
    void listGallery(Uri tree, String docId, JSONArray out) throws Exception {
        String[] cols = {DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_MIME_TYPE};
        try (Cursor c = getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId), cols, null, null, null)) {
            while (c != null && c.moveToNext()) {
                String id = c.getString(0), mime = c.getString(1);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) listGallery(tree, id, out);
                else if (mime != null && (mime.startsWith("image/") || mime.startsWith("video/")))
                    out.put(new JSONObject().put("u", DocumentsContract.buildDocumentUriUsingTree(tree, id).toString())
                            .put("video", mime.startsWith("video/")));
            }
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == SHARE_SCREEN && res == RESULT_OK && data != null) {
            startForegroundService(new Intent(this, MirrorService.class).putExtra("code", res).putExtra("data", data));
            try { startActivity(new Intent(android.provider.MediaStore.INTENT_ACTION_VIDEO_CAMERA)); } // open the phone's own camera app
            catch (RuntimeException ignored) { }
            return;
        }
        if (req == PICK_GALLERY && res == RESULT_OK && data != null) {
            getContentResolver().takePersistableUriPermission(data.getData(), Intent.FLAG_GRANT_READ_URI_PERMISSION); // keep access after reboot
            prefs.edit().putString("galleryTree", data.getData().toString()).apply();
            web.reload();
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
            try (java.net.Socket sock = new java.net.Socket(Uri.parse(dockUrl).getHost(), 8766)) {
                sock.getOutputStream().write(("TOKEN " + prefs.getString("pcToken", "-") + "\n").getBytes());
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

    class Bridge {
        @JavascriptInterface public void setMode(String m) {
            if (m == null) prefs.edit().remove("mode").apply(); else prefs.edit().putString("mode", m).apply();
            runOnUiThread(() -> show(m));
        }
        @JavascriptInterface public void chooseMode() { setMode(null); }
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
        @JavascriptInterface public void pickGalleryFolder() {
            runOnUiThread(() -> startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_GALLERY));
        }
        @JavascriptInterface public void loadGallery() { // lists the folder in the background, then calls onGallery(items | null)
            String t = prefs.getString("galleryTree", null);
            new Thread(() -> {
                JSONArray out = new JSONArray();
                if (t != null) try { Uri tree = Uri.parse(t); listGallery(tree, DocumentsContract.getTreeDocumentId(tree), out); }
                catch (Exception e) { android.util.Log.w("originDOCK", "gallery list failed", e); }
                String js = t == null ? "null" : out.toString();
                runOnUiThread(() -> web.evaluateJavascript("window.onGallery&&onGallery(" + js + ")", null));
            }, "gallery-scan").start();
        }
        @JavascriptInterface public void setSpeaker(boolean on) {
            if (on && speaker == null) { speaker = new Thread(MainActivity.this::runSpeaker, "speaker"); speaker.start(); }
            if (!on) speaker = null;
        }
        @JavascriptInterface public boolean speakerOn() { return speaker != null; }
        @JavascriptInterface public void startMonitor() {
            runOnUiThread(() -> {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                monitor = new MirrorMonitor(MainActivity.this, MainActivity.this::closeMonitor, accent());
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
        @JavascriptInterface public void resetTrip() { tripM = 0; lastFix = null; prefs.edit().putFloat("tripM", 0).apply(); }
        @JavascriptInterface public void bikeCmd(String c) { BikeLink l = bikeLink; if (l != null) l.send(c); }
        @JavascriptInterface public boolean bikeSending() { return BikeService.enabled(MainActivity.this); }
        @JavascriptInterface public String bikeSendStatus() {
            if (!getSystemService(android.app.NotificationManager.class).isNotificationListenerAccessGranted(
                    new android.content.ComponentName(MainActivity.this, BikeService.class))) return "needs access";
            return BikeService.status;
        }
        @JavascriptInterface public void setBikeSending(boolean on) { // this phone = main phone, sends its info to the bike screen
            prefs.edit().putBoolean("bikeSend", on).apply();
            BikeService s = BikeService.instance;
            if (on && s == null) // no notification access yet: the user has to switch it on in Settings
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            else if (s != null) { if (on) s.startLink(); else s.stopLink(); }
            runOnUiThread(() -> show(mode));
        }
        @JavascriptInterface public boolean openMaps() { // offline maps app on this phone, if one is installed
            for (String pkg : new String[]{"app.organicmaps", "app.organicmaps.web", "net.osmand", "net.osmand.plus"}) {
                Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) { startActivity(i); return true; }
            }
            return false;
        }
        @JavascriptInterface public void retry() { runOnUiThread(MainActivity.this::connectDock); }
        @JavascriptInterface public void introDone() { prefs.edit().putBoolean("introDone", true).apply(); runOnUiThread(() -> show(mode)); }
        @JavascriptInterface public void showIntro() { prefs.edit().putBoolean("introDone", false).apply(); runOnUiThread(() -> show(mode)); }
        @JavascriptInterface public void pair(String host, String code) { // 6-digit code from the PC window -> token kept on this phone
            new Thread(() -> {
                String err = null;
                try {
                    java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(
                            "http://" + host + ":8765/api/pair?code=" + Uri.encode(code)).openConnection();
                    c.setConnectTimeout(1500); c.setReadTimeout(3000);
                    if (c.getResponseCode() == 200) {
                        JSONObject r = new JSONObject(new String(c.getInputStream().readAllBytes(), "UTF-8"));
                        String token = r.getString("token");
                        prefs.edit().putString("pcToken", token).putString("pcHost", host).apply();
                        android.webkit.CookieManager cm = android.webkit.CookieManager.getInstance();
                        cm.setCookie("http://" + host + ":8765", "od=" + token + "; Max-Age=315360000; Path=/");
                        cm.flush();
                    } else err = c.getResponseCode() == 429 ? "Too many tries. Restart originDOCK on the PC for a new code." : "That code didn't match. Check the PC window.";
                } catch (Exception e) { err = "Couldn't reach the PC. Same Wi-Fi?"; }
                String msg = err;
                runOnUiThread(() -> { if (msg == null) connectDock(); else web.evaluateJavascript("onPairError(" + JSONObject.quote(msg) + ")", null); });
            }, "pair").start();
        }
        @JavascriptInterface public void haptic() { // a short tick on every tap
            Vibrator v = getSystemService(Vibrator.class);
            if (v != null) v.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE));
        }
        @JavascriptInterface public String getClip() {
            android.content.ClipData c = getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
            return c == null || c.getItemCount() == 0 ? "" : String.valueOf(c.getItemAt(0).coerceToText(MainActivity.this));
        }
        @JavascriptInterface public void setClip(String text) {
            getSystemService(android.content.ClipboardManager.class).setPrimaryClip(android.content.ClipData.newPlainText("PC", text));
        }
        @JavascriptInterface public void setScreenDim(boolean dim) { // StandBy: this window only, the system setting stays
            runOnUiThread(() -> {
                WindowManager.LayoutParams lp = getWindow().getAttributes();
                lp.screenBrightness = dim ? 0.05f : WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
                getWindow().setAttributes(lp);
            });
        }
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
        @JavascriptInterface public void setOrientation(String o) {
            int v = "reverse".equals(o) ? ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                  : "portrait".equals(o) ? ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                  : "auto".equals(o) ? ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                  : ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
            runOnUiThread(() -> { if ("dock".equals(mode)) setRequestedOrientation(v); });
        }
    }

    int accent() { // the accent picked in the dock's Settings, for native screens
        try {
            JSONObject o = new JSONObject(prefs.getString("settings", "{}"));
            String a = o.optString("accent", "#c6f432");
            return android.graphics.Color.parseColor("auto".equals(a) ? o.optString("autoColor", "#c6f432") : a);
        }
        catch (Exception e) { return 0xFFC6F432; }  // "auto" or unset
    }

    void closeMonitor() {
        if (monitor == null) return;
        monitor.stop();
        monitor = null;
        setContentView(web);
        show(mode);
    }

    @Override public void onBackPressed() {
        if (monitor != null) { closeMonitor(); return; }
        if ("dock".equals(mode)) web.evaluateJavascript("window.dockBack&&dockBack()", null);
        else if (mode != null) new Bridge().chooseMode();
        else super.onBackPressed(); // picker: leave the app like any normal app
    }
}
