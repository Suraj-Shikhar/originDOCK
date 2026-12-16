package dev.origindock;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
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
    final TextView status, info;
    final View grid;
    final LinearLayout bar;
    final int accent;
    volatile boolean running;
    boolean fill, showGrid;
    int vw, vh, frames;
    ServerSocket server;
    NsdManager.RegistrationListener nsdReg;
    final Runnable hideBar;

    MirrorMonitor(Activity act, Runnable onClose, int accent) {
        this.act = act;
        this.accent = accent;
        root = new FrameLayout(act);
        root.setBackgroundColor(Color.BLACK);
        video = new SurfaceView(act);
        root.addView(video, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        grid = new View(act) { // rule-of-thirds lines, for framing shots
            final Paint p = new Paint();
            { p.setColor(0x99FFFFFF); p.setStrokeWidth(2); }
            @Override protected void onDraw(Canvas c) {
                for (int i = 1; i < 3; i++) {
                    c.drawLine(getWidth() * i / 3f, 0, getWidth() * i / 3f, getHeight(), p);
                    c.drawLine(0, getHeight() * i / 3f, getWidth(), getHeight() * i / 3f, p);
                }
            }
        };
        grid.setVisibility(View.GONE);
        root.addView(grid, new FrameLayout.LayoutParams(-1, -1));
        status = label(20, Color.WHITE);
        status.setPadding(48, 36, 48, 36);
        root.addView(status, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        info = label(14, 0xCCFFFFFF);  // fps + resolution, so a laggy link is obvious
        info.setPadding(24, 12, 24, 12);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
        ip.setMargins(0, 24, 24, 0);
        root.addView(info, ip);
        info.setVisibility(View.GONE);
        bar = new LinearLayout(act);
        bar.setPadding(12, 12, 12, 12);
        bar.setBackground(round(0xCC141414, 72));
        TextView gridB = button("Grid", false), fillB = button("Fill", false), close = button("✕  Close", false);
        gridB.setOnClickListener(v -> { showGrid = !showGrid; grid.setVisibility(showGrid ? View.VISIBLE : View.GONE); style(gridB, showGrid); poke(); });
        fillB.setOnClickListener(v -> { fill = !fill; style(fillB, fill); if (vw > 0) fit(vw, vh); poke(); });
        close.setOnClickListener(v -> onClose.run());
        for (TextView b : new TextView[]{gridB, fillB, close}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(8, 0, 8, 0);
            bar.addView(b, lp);
        }
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bp.setMargins(0, 0, 0, 40);
        root.addView(bar, bp);
        hideBar = () -> { if (vw > 0) bar.animate().alpha(0).withEndAction(() -> bar.setVisibility(View.INVISIBLE)); };
        root.setOnClickListener(v -> poke());  // tap the picture to bring the controls back
    }

    TextView label(int sp, int color) {
        TextView t = new TextView(act);
        t.setTextColor(color); t.setTextSize(sp); t.setGravity(Gravity.CENTER);
        t.setBackground(round(0xB3000000, 40));
        return t;
    }
    TextView button(String text, boolean main) {
        TextView b = new TextView(act);
        b.setText(text); b.setTextSize(17); b.setPadding(44, 26, 44, 26);
        style(b, main);
        return b;
    }
    void style(TextView b, boolean on) {
        b.setBackground(round(on ? accent : 0xFF262626, 48));
        int r = Color.red(accent), g = Color.green(accent), bl = Color.blue(accent);
        b.setTextColor(on && (r * 299 + g * 587 + bl * 114) / 1000 > 140 ? 0xFF0D0D0D : Color.WHITE);
    }
    static GradientDrawable round(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(radius);
        return d;
    }
    void poke() {
        bar.removeCallbacks(hideBar);
        bar.setVisibility(View.VISIBLE); bar.animate().alpha(1);
        bar.postDelayed(hideBar, 4000);
    }

    View view() { return root; }

    void start() {
        running = true;
        say("Waiting for your main phone…\nOn it: originDOCK → Camera → Send my screen\n(same Wi-Fi or hotspot)");
        video.getHolder().addCallback(new SurfaceHolder.Callback() {
            public void surfaceCreated(SurfaceHolder h) { new Thread(MirrorMonitor.this::serve, "monitor").start(); }
            public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) { }
            public void surfaceDestroyed(SurfaceHolder h) { stop(); }
        });
        poke();
        root.postDelayed(this::fpsTick, 1000);
    }

    void fpsTick() {
        if (!running) return;
        int n = frames; frames = 0;
        if (vw > 0) { info.setText(n + " fps · " + vw + "×" + vh); info.setVisibility(View.VISIBLE); }
        root.postDelayed(this::fpsTick, 1000);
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
                    if (running) { vw = 0; say("Main phone disconnected. Waiting…"); act.runOnUiThread(() -> { this.info.setVisibility(View.GONE); poke(); }); }
                }
            }
        } catch (IOException e) {
            if (running) say("Monitor error: " + e.getMessage());
        }
    }

    void play(DataInputStream in) throws IOException {
        int w = in.readInt(), h = in.readInt();
        vw = w; vh = h;
        act.runOnUiThread(() -> { fit(w, h); poke(); });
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
                for (int o; (o = dec.dequeueOutputBuffer(info, 0)) >= 0; ) { dec.releaseOutputBuffer(o, true); frames++; } // newest frames, no queueing
            }
        } finally {
            try { dec.stop(); } catch (RuntimeException ignored) { }
            dec.release();
        }
    }

    void fit(int w, int h) { // Fit keeps the whole picture (bars), Fill covers the screen (crops the edges)
        float s = fill ? Math.max(root.getWidth() / (float) w, root.getHeight() / (float) h)
                       : Math.min(root.getWidth() / (float) w, root.getHeight() / (float) h);
        video.setLayoutParams(new FrameLayout.LayoutParams(Math.round(w * s), Math.round(h * s), Gravity.CENTER));
    }

    void say(String text) { act.runOnUiThread(() -> { status.setText(text); status.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE); }); }

    void stop() {
        running = false;
        try { if (server != null) server.close(); } catch (IOException ignored) { }
        if (nsdReg != null) { try { act.getSystemService(NsdManager.class).unregisterService(nsdReg); } catch (RuntimeException ignored) { } nsdReg = null; }
    }
}
