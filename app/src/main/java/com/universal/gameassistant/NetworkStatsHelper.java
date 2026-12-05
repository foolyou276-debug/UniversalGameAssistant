package com.universal.gameassistant;

import android.net.TrafficStats;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class NetworkStatsHelper {

    public static class DnsOption {
        public final String name;
        public final String primary;
        public final String secondary;
        public int pingMs = 9999;

        public DnsOption(String name, String primary, String secondary) {
            this.name = name;
            this.primary = primary;
            this.secondary = secondary;
        }
    }

    private long prevRxBytes = -1;
    private long prevTxBytes = -1;
    private long prevTimeMs = 0;

    public long lastDownBps = 0;
    public long lastUpBps = 0;
    public volatile int livePingMs = -1;

    public void sampleTrafficSpeed() {
        long now = System.currentTimeMillis();
        long rx = TrafficStats.getTotalRxBytes();
        long tx = TrafficStats.getTotalTxBytes();

        if (rx == TrafficStats.UNSUPPORTED || tx == TrafficStats.UNSUPPORTED) {
            lastDownBps = 0;
            lastUpBps = 0;
            return;
        }

        if (prevRxBytes >= 0 && prevTimeMs > 0) {
            long dt = Math.max(100, now - prevTimeMs);
            lastDownBps = Math.max(0, ((rx - prevRxBytes) * 1000L) / dt);
            lastUpBps = Math.max(0, ((tx - prevTxBytes) * 1000L) / dt);
        }
        prevRxBytes = rx;
        prevTxBytes = tx;
        prevTimeMs = now;
    }

    public static String formatSpeed(long bytesPerSec) {
        if (bytesPerSec >= 1024L * 1024L) {
            return String.format(Locale.US, "%.1fM/s", bytesPerSec / (1024.0 * 1024.0));
        } else if (bytesPerSec >= 1024L) {
            return String.format(Locale.US, "%dK/s", bytesPerSec / 1024L);
        } else {
            return bytesPerSec + "B/s";
        }
    }

    public static int measureTcpPing(String host, int port, int timeoutMs) {
        long start = System.nanoTime();
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), timeoutMs);
            long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
            return (int) Math.max(1, elapsedMs);
        } catch (Exception e) {
            return -1;
        }
    }

    public void updateLivePingAsync(String targetDnsIp) {
        String host = (targetDnsIp != null && !targetDnsIp.isEmpty()) ? targetDnsIp : "1.1.1.1";
        new Thread(() -> {
            int ms = measureTcpPing(host, 53, 1500);
            if (ms < 0) ms = measureTcpPing("8.8.8.8", 53, 1500);
            livePingMs = ms;
        }).start();
    }

    public static List<DnsOption> getPresetDnsList() {
        List<DnsOption> list = new ArrayList<>();
        list.add(new DnsOption("Cloudflare", "1.1.1.1", "1.0.0.1"));
        list.add(new DnsOption("Google DNS", "8.8.8.8", "8.8.4.4"));
        list.add(new DnsOption("Quad9", "9.9.9.9", "149.112.112.112"));
        list.add(new DnsOption("AdGuard", "94.140.14.14", "94.140.15.15"));
        list.add(new DnsOption("OpenDNS", "208.67.222.222", "208.67.220.220"));
        list.add(new DnsOption("NextDNS", "45.90.28.0", "45.90.30.0"));
        return list;
    }

    public static List<DnsOption> testAllDnsSpeeds() {
        List<DnsOption> list = getPresetDnsList();
        List<Thread> threads = new ArrayList<>();
        for (DnsOption opt : list) {
            Thread t = new Thread(() -> {
                int p1 = measureTcpPing(opt.primary, 53, 1500);
                int p2 = measureTcpPing(opt.primary, 53, 1500);
                if (p1 > 0 && p2 > 0) opt.pingMs = (p1 + p2) / 2;
                else if (p1 > 0) opt.pingMs = p1;
                else if (p2 > 0) opt.pingMs = p2;
                else opt.pingMs = 9999;
            });
            t.start();
            threads.add(t);
        }
        for (Thread t : threads) {
            try { t.join(2500); } catch (InterruptedException ignored) {}
        }
        Collections.sort(list, (a, b) -> Integer.compare(a.pingMs, b.pingMs));
        return list;
    }
}
