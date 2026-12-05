package com.universal.gameassistant;

import android.app.Activity;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.widget.Toast;

public class VpnConsentActivity extends Activity {

    private static final int REQ_VPN = 5001;
    private String dnsName, dnsPrimary, dnsSecondary;
    private boolean firewallMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dnsName = getIntent().getStringExtra(DnsVpnService.EXTRA_DNS_NAME);
        dnsPrimary = getIntent().getStringExtra(DnsVpnService.EXTRA_DNS_PRIMARY);
        dnsSecondary = getIntent().getStringExtra(DnsVpnService.EXTRA_DNS_SECONDARY);
        firewallMode = getIntent().getBooleanExtra(DnsVpnService.EXTRA_FIREWALL_MODE, false);

        Intent prep = VpnService.prepare(this);
        if (prep != null) {
            startActivityForResult(prep, REQ_VPN);
        } else {
            launchDnsService();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VPN && resultCode == RESULT_OK) {
            launchDnsService();
        } else {
            Toast.makeText(this, "VPN permission cancelled", Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    private void launchDnsService() {
        Intent svc = new Intent(this, DnsVpnService.class);
        svc.putExtra(DnsVpnService.EXTRA_DNS_NAME, dnsName);
        svc.putExtra(DnsVpnService.EXTRA_DNS_PRIMARY, dnsPrimary);
        svc.putExtra(DnsVpnService.EXTRA_DNS_SECONDARY, dnsSecondary);
        svc.putExtra(DnsVpnService.EXTRA_FIREWALL_MODE, firewallMode);
        startService(svc);
    }
}
