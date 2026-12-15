package dev.origindock;

import android.app.Activity;
import android.graphics.Color;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;

/** Monitor side of Camera Assist (runs on the A50): announces itself on Wi-Fi, receives H.264 and shows it full screen. */
class MirrorMonitor {
    final Activity act;
    final FrameLayout root;
    final SurfaceView video;
    final TextView status;
    volatile boolean running;
    ServerSocket server;
    NsdManager.RegistrationListener nsdReg;

    MirrorMonitor(Activity act) {
        this.act = act;
        root = new FrameLayout(act);
        root.setBackgroundColor(Color.BLACK);
        video = new SurfaceView(act);
        root.addView(video, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        status = new TextView(act);
        status.setTextColor(0xFFC6F432);
        status.setTextSize(18);
        status.setPadding(40, 30, 40, 30);
        root.addView(status, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START));
    }

    View view() { return root; }

    void start() {
        running = true;
        say("Waiting for your main phone…\nOn it: open originDOCK → Camera → Send my screen (same Wi-Fi)");
        video.getHolder().addCallback(new SurfaceHolder.Callback() {
            public void surfaceCreated(SurfaceHolder h) { new Thread(MirrorMonitor.this::serve, "monitor").start(); }
            public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) { }
            public void surfaceDestroyed(SurfaceHolder h) { stop(); }
        });
    }

    void serve() {
        try {
            server = new ServerSocket(0);
            NsdServiceInfo info = new NsdServiceInfo();
            info.setServiceName("originDOCK monitor");
            info.setServiceType(MirrorService.NSD_TYPE);
            info.setPort(server.getLocalPort());
            nsdReg = new NsdManager.RegistrationListener() {
                public void onServiceRegistered(NsdServiceInfo i) { }
                public void onRegistrationFailed(NsdServiceInfo i, int e) { say("Wi-Fi announce failed (" + e + ")"); }
                public void onServiceUnregistered(NsdServiceInfo i) { }
                public void onUnregistrationFailed(NsdServiceInfo i, int e) { }
            };
            act.getSystemService(NsdManager.class).registerService(info, NsdManager.PROTOCOL_DNS_SD, nsdReg);
            while (running) {
                try (Socket s = server.accept()) {
                    say("");
                    play(new DataInputStream(new java.io.BufferedInputStream(s.getInputStream(), 1 << 16)));
                } catch (IOException e) {
                    if (running) say("Main phone disconnected. Waiting…");
                }
            }
        } catch (IOException e) {
            if (running) say("Monitor error: " + e.getMessage());
        }
    }

    void play(DataInputStream in) throws IOException {
        int w = in.readInt(), h = in.readInt();
        act.runOnUiThread(() -> fit(w, h));
        MediaCodec dec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        try {
            dec.configure(MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h), video.getHolder().getSurface(), null, 0);
            dec.start();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            byte[] buf = new byte[0];
            while (running) {
                int len = in.readInt(), flags = in.readInt();
                if (buf.length < len) buf = new byte[len];
                in.readFully(buf, 0, len);
                int i = dec.dequeueInputBuffer(50_000);
                if (i >= 0) {
                    ByteBuffer b = dec.getInputBuffer(i);
                    b.clear(); b.put(buf, 0, len);
                    dec.queueInputBuffer(i, 0, len, System.nanoTime() / 1000, flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG);
                }
                for (int o; (o = dec.dequeueOutputBuffer(info, 0)) >= 0; ) dec.releaseOutputBuffer(o, true); // show newest frames, no queueing
            }
        } finally {
            try { dec.stop(); } catch (RuntimeException ignored) { }
            dec.release();
        }
    }

    void fit(int w, int h) { // keep the aspect ratio, letterbox the rest
        float s = Math.min(root.getWidth() / (float) w, root.getHeight() / (float) h);
        video.setLayoutParams(new FrameLayout.LayoutParams(Math.round(w * s), Math.round(h * s), Gravity.CENTER));
    }

    void say(String text) { act.runOnUiThread(() -> { status.setText(text); status.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE); }); }

    void stop() {
        running = false;
        try { if (server != null) server.close(); } catch (IOException ignored) { }
        if (nsdReg != null) { try { act.getSystemService(NsdManager.class).unregisterService(nsdReg); } catch (RuntimeException ignored) { } nsdReg = null; }
    }
}
