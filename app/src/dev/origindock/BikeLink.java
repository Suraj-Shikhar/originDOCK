package dev.origindock;

import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Consumer;

/** Bike screen side of the companion link (runs on the A50): announces itself on Wi-Fi, passes each JSON line on. */
class BikeLink {
    final NsdManager nsd;
    final Consumer<String> onMessage;
    volatile boolean running;
    volatile PrintWriter out;
    ServerSocket server;
    NsdManager.RegistrationListener nsdReg;

    BikeLink(NsdManager nsd, Consumer<String> onMessage) { this.nsd = nsd; this.onMessage = onMessage; }

    void start() {
        running = true;
        new Thread(this::serve, "bike-screen").start();
    }

    void serve() {
        try {
            server = new ServerSocket(0);
            NsdServiceInfo info = new NsdServiceInfo();
            info.setServiceName("originDOCK bike");
            info.setServiceType(BikeService.NSD_TYPE);
            info.setPort(server.getLocalPort());
            nsdReg = new NsdManager.RegistrationListener() {
                public void onServiceRegistered(NsdServiceInfo i) { }
                public void onRegistrationFailed(NsdServiceInfo i, int e) { }
                public void onServiceUnregistered(NsdServiceInfo i) { }
                public void onUnregistrationFailed(NsdServiceInfo i, int e) { }
            };
            nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, nsdReg);
            while (running) {
                try (Socket s = server.accept()) {
                    out = new PrintWriter(s.getOutputStream(), true);
                    onMessage.accept("{\"t\":\"link\",\"on\":true}");
                    BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                    for (String line; running && (line = in.readLine()) != null; ) onMessage.accept(line);
                } catch (IOException ignored) { }
                out = null;
                if (running) onMessage.accept("{\"t\":\"link\",\"on\":false}");
            }
        } catch (IOException ignored) { }
    }

    void send(String cmd) { PrintWriter w = out; if (w != null) w.println(cmd); }

    void stop() {
        running = false;
        PrintWriter w = out;
        if (w != null) w.close(); // drops the main phone's connection too
        try { if (server != null) server.close(); } catch (IOException ignored) { }
        if (nsdReg != null) { try { nsd.unregisterService(nsdReg); } catch (RuntimeException ignored) { } nsdReg = null; }
    }
}
