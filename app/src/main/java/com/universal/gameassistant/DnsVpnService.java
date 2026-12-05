package com.universal.gameassistant;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import android.widget.Toast;

import java.util.HashSet;
import java.util.Set;

public class DnsVpnService extends VpnService {

    public static boolean isDnsActive = false;
    public static boolean isFirewallActive = false;
    public static String activeDnsName = "Default";
    public static String activeDnsIp = "1.1.1.1";

    public static final String EXTRA_DNS_NAME = "dns_name";
    public static final String EXTRA_DNS_PRIMARY = "dns_primary";
    public static final String EXTRA_DNS_SECONDARY = "dns_secondary";
    public static final String EXTRA_FIREWALL_MODE = "firewall_mode";
    public static final String ACTION_STOP = "stop_dns_vpn";

    private ParcelFileDescriptor vpnInterface;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || ACTION_STOP.equals(intent.getAction())) {
            stopVpn();
            stopSelf();
            return START_NOT_STICKY;
        }

        boolean firewallMode = intent.getBooleanExtra(EXTRA_FIREWALL_MODE, false);
        String name = intent.getStringExtra(EXTRA_DNS_NAME);
        String primary = intent.getStringExtra(EXTRA_DNS_PRIMARY);
        String secondary = intent.getStringExtra(EXTRA_DNS_SECONDARY);
        if (primary == null || primary.isEmpty()) primary = "1.1.1.1";
        if (secondary == null || secondary.isEmpty()) secondary = "1.0.0.1";
        if (name == null) name = "Fast DNS";

        stopVpn();
        try {
            Builder builder = new Builder();
            builder.addAddress("10.215.173.1", 32);
            builder.addDnsServer(primary);
            builder.addDnsServer(secondary);

            if (firewallMode) {
                // Zero-Lag Firewall: Route ONLY selected blocked background apps into dummy TUN so they use 0 KB/s!
                SharedPreferences prefs = getSharedPreferences("game_assistant_prefs", MODE_PRIVATE);
                Set<String> blockedApps = prefs.getStringSet("firewall_blocked_apps", new HashSet<>());
                builder.setSession("GameAssistant Zero-Lag Firewall");
                builder.addRoute("0.0.0.0", 0);
                int count = 0;
                for (String pkg : blockedApps) {
                    if (!pkg.equals(getPackageName())) {
                        try {
                            builder.addAllowedApplication(pkg);
                            count++;
                        } catch (Exception ignored) {}
                    }
                }
                if (count == 0) {
                    Toast.makeText(this, "Select apps to block in Firewall first!", Toast.LENGTH_SHORT).show();
                    stopSelf();
                    return START_NOT_STICKY;
                }
                vpnInterface = builder.establish();
                if (vpnInterface != null) {
                    isFirewallActive = true;
                    isDnsActive = false;
                    Toast.makeText(this, "Zero-Lag Firewall ON: " + count + " background apps blocked!", Toast.LENGTH_SHORT).show();
                }
            } else {
                // Fastest DNS mode (no 0.0.0.0 route -> full native game speed)
                builder.setSession("GameAssistant DNS: " + name);
                vpnInterface = builder.establish();
                if (vpnInterface != null) {
                    isDnsActive = true;
                    isFirewallActive = false;
                    activeDnsName = name;
                    activeDnsIp = primary;
                    Toast.makeText(this, "Fastest DNS Active: " + name + " (" + primary + ")", Toast.LENGTH_SHORT).show();
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "VPN start failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            stopVpn();
            stopSelf();
        }

        return START_STICKY;
    }

    private void stopVpn() {
        if (vpnInterface != null) {
            try { vpnInterface.close(); } catch (Exception ignored) {}
            vpnInterface = null;
        }
        isDnsActive = false;
        isFirewallActive = false;
        activeDnsName = "Default";
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopVpn();
    }
}
