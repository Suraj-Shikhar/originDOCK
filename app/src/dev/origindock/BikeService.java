package dev.origindock;

import android.app.Notification;
import android.content.ComponentName;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.List;
import org.json.JSONObject;

/**
 * Bike companion: runs on the MAIN phone once it has notification access. Sends music, calls and
 * notifications to the A50's Bike screen (found on Wi-Fi/hotspot via NSD) and obeys its music buttons.
 * Wire format: one JSON object per line each way; commands from the A50 are "play", "pause", "next", "prev".
 */
public class BikeService extends NotificationListenerService {
    static final String NSD_TYPE = "_originbike._tcp.";
    static volatile BikeService instance; // set while Android has us connected
    static volatile String status = "off";
    volatile PrintWriter out;
    volatile Thread link;
    MediaController media;
    final MediaController.Callback mediaCb = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata m) { sendMedia(); }
        @Override public void onPlaybackStateChanged(PlaybackState s) { sendMedia(); }
    };

    static boolean enabled(android.content.Context c) { return c.getSharedPreferences("dock", MODE_PRIVATE).getBoolean("bikeSend", false); }

    @Override public void onListenerConnected() {
        instance = this;
        getSystemService(MediaSessionManager.class).addOnActiveSessionsChangedListener(this::pickMedia, new ComponentName(this, BikeService.class));
        pickMedia(null);
        if (enabled(this)) startLink();
    }

    @Override public void onListenerDisconnected() { instance = null; stopLink(); }

    void startLink() {
        if (link != null) return;
        link = new Thread(this::runLink, "bike-link");
        link.start();
    }

    void stopLink() {
        Thread t = link;
        link = null;
        status = "off";
        if (t != null) t.interrupt();
        PrintWriter o = out;
        if (o != null) o.close(); // unblocks the reader
    }

    /** Find the A50 on the network, stay connected, reconnect if the link drops. */
    void runLink() {
        Thread me = Thread.currentThread();
        NsdManager nsd = getSystemService(NsdManager.class);
        while (link == me) {
            status = "Looking for the bike screen on Wi-Fi/hotspot…";
            String[] found = new String[2];
            NsdManager.DiscoveryListener dl = new NsdManager.DiscoveryListener() {
                public void onServiceFound(NsdServiceInfo s) {
                    nsd.resolveService(s, new NsdManager.ResolveListener() {
                        public void onServiceResolved(NsdServiceInfo r) {
                            synchronized (found) { found[0] = r.getHost().getHostAddress(); found[1] = "" + r.getPort(); found.notifyAll(); }
                        }
                        public void onResolveFailed(NsdServiceInfo r, int e) { }
                    });
                }
                public void onServiceLost(NsdServiceInfo s) { }
                public void onDiscoveryStarted(String t) { }
                public void onDiscoveryStopped(String t) { }
                public void onStartDiscoveryFailed(String t, int e) { status = "Wi-Fi discovery failed (" + e + ")"; }
                public void onStopDiscoveryFailed(String t, int e) { }
            };
            nsd.discoverServices(NSD_TYPE, NsdManager.PROTOCOL_DNS_SD, dl);
            try {
                synchronized (found) { while (found[0] == null && link == me) found.wait(1000); }
            } catch (InterruptedException e) { break; }
            finally { try { nsd.stopServiceDiscovery(dl); } catch (RuntimeException ignored) { } }
            if (found[0] == null) break;
            try (Socket s = new Socket(found[0], Integer.parseInt(found[1]))) {
                out = new PrintWriter(s.getOutputStream(), true);
                status = "Connected to the bike screen";
                sendMedia();
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                for (String cmd; link == me && (cmd = in.readLine()) != null; ) command(cmd.trim());
            } catch (Exception ignored) { }
            out = null;
            try { Thread.sleep(3000); } catch (InterruptedException e) { break; }
        }
    }

    void send(JSONObject o) {
        PrintWriter w = out;
        if (w != null) w.println(o.toString()); // println on a socket writer is thread-safe
    }

    void pickMedia(List<MediaController> list) { // the app that is playing (or was last), e.g. Spotify/YouTube Music
        if (list == null) list = getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(this, BikeService.class));
        MediaController next = list.isEmpty() ? null : list.get(0);
        for (MediaController c : list)
            if (c.getPlaybackState() != null && c.getPlaybackState().getState() == PlaybackState.STATE_PLAYING) { next = c; break; }
        if (media != null) media.unregisterCallback(mediaCb);
        media = next;
        if (media != null) media.registerCallback(mediaCb);
        sendMedia();
    }

    void sendMedia() {
        try {
            JSONObject o = new JSONObject().put("t", "media");
            MediaController c = media;
            if (c != null && c.getMetadata() != null) {
                o.put("title", c.getMetadata().getString(MediaMetadata.METADATA_KEY_TITLE))
                 .put("artist", c.getMetadata().getString(MediaMetadata.METADATA_KEY_ARTIST))
                 .put("playing", c.getPlaybackState() != null && c.getPlaybackState().getState() == PlaybackState.STATE_PLAYING);
            }
            send(o);
        } catch (Exception ignored) { }
    }

    void command(String cmd) {
        MediaController c = media;
        if (c == null) return;
        MediaController.TransportControls t = c.getTransportControls();
        switch (cmd) {
            case "play": t.play(); break;
            case "pause": t.pause(); break;
            case "next": t.skipToNext(); break;
            case "prev": t.skipToPrevious(); break;
        }
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        boolean call = Notification.CATEGORY_CALL.equals(n.category);
        // skip our own, silent group summaries and ongoing ones (music players, downloads) except incoming calls
        if (out == null || sbn.getPackageName().equals(getPackageName()) || (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0
                || (sbn.isOngoing() && !call)) return;
        try {
            CharSequence title = n.extras.getCharSequence(Notification.EXTRA_TITLE), text = n.extras.getCharSequence(Notification.EXTRA_TEXT);
            String app = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(sbn.getPackageName(), 0)).toString();
            send(new JSONObject().put("t", call ? "call" : "note").put("app", app)
                    .put("title", title == null ? "" : title.toString()).put("text", text == null ? "" : text.toString()));
        } catch (Exception ignored) { }
    }

    @Override public void onNotificationRemoved(StatusBarNotification sbn) {
        if (Notification.CATEGORY_CALL.equals(sbn.getNotification().category))
            try { send(new JSONObject().put("t", "callEnded")); } catch (Exception ignored) { }
    }
}
