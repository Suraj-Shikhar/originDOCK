package dev.origindock;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.IBinder;
import android.util.DisplayMetrics;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;

/**
 * Sender side of Camera Assist: runs on the MAIN phone. Captures its screen (so the native camera app's
 * preview), encodes H.264 and streams it to the A50 monitor found on Wi-Fi via NSD (mDNS).
 * Wire format: int width, int height, then repeated [int length, int flags, bytes].
 */
public class MirrorService extends Service {
    static final String NSD_TYPE = "_origindock._tcp.";
    static volatile String status = "idle";
    MediaProjection projection;
    volatile boolean running;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("mirror", "Camera Assist", NotificationManager.IMPORTANCE_LOW));
        Notification n = new Notification.Builder(this, "mirror").setContentTitle("Sending screen to originDOCK")
                .setSmallIcon(android.R.drawable.ic_menu_camera).build();
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        Intent data = intent.getParcelableExtra("data", Intent.class);
        projection = getSystemService(MediaProjectionManager.class).getMediaProjection(intent.getIntExtra("code", 0), data);
        projection.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() { stopSelf(); }
        }, null);
        running = true;
        new Thread(this::discoverAndStream, "mirror").start();
        return START_NOT_STICKY;
    }

    void discoverAndStream() {
        status = "Looking for the dock on Wi-Fi…";
        NsdManager nsd = getSystemService(NsdManager.class);
        NsdManager.DiscoveryListener listener = new NsdManager.DiscoveryListener() {
            public void onServiceFound(NsdServiceInfo s) {
                nsd.resolveService(s, new NsdManager.ResolveListener() {
                    public void onServiceResolved(NsdServiceInfo r) { stream(r.getHost().getHostAddress(), r.getPort()); }
                    public void onResolveFailed(NsdServiceInfo r, int e) { status = "Found the dock but couldn't connect (" + e + ")"; }
                });
            }
            public void onDiscoveryStarted(String t) { }
            public void onDiscoveryStopped(String t) { }
            public void onServiceLost(NsdServiceInfo s) { }
            public void onStartDiscoveryFailed(String t, int e) { status = "Wi-Fi discovery failed (" + e + ")"; }
            public void onStopDiscoveryFailed(String t, int e) { }
        };
        nsd.discoverServices(NSD_TYPE, NsdManager.PROTOCOL_DNS_SD, listener);
    }

    synchronized void stream(String host, int port) {
        if (!running || status.startsWith("Streaming")) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        float scale = Math.min(1f, 1280f / Math.max(dm.widthPixels, dm.heightPixels)); // 720p-class: smooth over Wi-Fi
        int w = Math.round(dm.widthPixels * scale) & ~15, h = Math.round(dm.heightPixels * scale) & ~15;
        MediaCodec enc = null;
        VirtualDisplay vd = null;
        try (Socket sock = new Socket(host, port)) {
            sock.setTcpNoDelay(true);
            DataOutputStream out = new DataOutputStream(sock.getOutputStream());
            MediaFormat f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h);
            f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
            f.setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000);
            f.setInteger(MediaFormat.KEY_FRAME_RATE, 30);
            f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
            f.setInteger(MediaFormat.KEY_LATENCY, 0);
            enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
            enc.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            vd = projection.createVirtualDisplay("origindock-mirror", w, h, dm.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, enc.createInputSurface(), null, null);
            enc.start();
            out.writeInt(w); out.writeInt(h);
            status = "Streaming to " + host;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            byte[] buf = new byte[0];
            while (running) {
                int i = enc.dequeueOutputBuffer(info, 100_000);
                if (i < 0) continue;
                ByteBuffer b = enc.getOutputBuffer(i);
                if (buf.length < info.size) buf = new byte[info.size];
                b.position(info.offset); b.get(buf, 0, info.size);
                out.writeInt(info.size); out.writeInt(info.flags); out.write(buf, 0, info.size);
                enc.releaseOutputBuffer(i, false);
            }
        } catch (IOException | RuntimeException e) {
            status = "Stopped: " + e.getMessage();
        } finally {
            if (vd != null) vd.release();
            if (enc != null) { try { enc.stop(); } catch (RuntimeException ignored) { } enc.release(); }
        }
        if (running) stopSelf();
    }

    @Override public void onDestroy() {
        running = false;
        if (projection != null) projection.stop();
        status = "idle";
        super.onDestroy();
    }
}
