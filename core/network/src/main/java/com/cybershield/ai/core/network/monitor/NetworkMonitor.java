package com.cybershield.ai.core.network.monitor;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.TrafficStats;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;

import androidx.annotation.NonNull;

import com.cybershield.ai.core.network.model.NetworkMetrics;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

/**
 * Real-time Device & Network Throughput Monitor.
 * Uses ConnectivityManager, NetworkCapabilities, WifiManager, and TrafficStats byte counters.
 */
@Singleton
public class NetworkMonitor {

    private final Context context;
    private long lastRxBytes = 0;
    private long lastTxBytes = 0;
    private long lastSampleTime = 0;

    @Inject
    public NetworkMonitor(@NonNull @ApplicationContext Context context) {
        this.context = context.getApplicationContext();
        this.lastRxBytes = TrafficStats.getTotalRxBytes();
        this.lastTxBytes = TrafficStats.getTotalTxBytes();
        this.lastSampleTime = System.currentTimeMillis();
    }

    @NonNull
    public NetworkMetrics captureNetworkMetrics() {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);

        String connectionType = "DISCONNECTED";
        boolean isVpn = false;
        boolean isCaptivePortal = false;
        boolean isMetered = false;
        boolean isValidated = false;

        if (cm != null) {
            isMetered = cm.isActiveNetworkMetered();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Network activeNetwork = cm.getActiveNetwork();
                if (activeNetwork != null) {
                    NetworkCapabilities caps = cm.getNetworkCapabilities(activeNetwork);
                    if (caps != null) {
                        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                            connectionType = "WI-FI";
                        } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                            connectionType = "CELLULAR";
                        } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                            connectionType = "ETHERNET";
                        }

                        isVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
                        isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
                        isCaptivePortal = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
                    }
                }
            } else {
                android.net.NetworkInfo netInfo = cm.getActiveNetworkInfo();
                if (netInfo != null && netInfo.isConnected()) {
                    connectionType = netInfo.getTypeName().toUpperCase();
                }
            }
        }

        // Determine Wi-Fi Security Type
        String wifiSecurityType = getWifiSecurityTypeInternal(connectionType);
        String recommendation = buildSecurityRecommendation(connectionType, wifiSecurityType, isVpn, isMetered);

        // Calculate TrafficStats throughput rate over sample interval
        long now = System.currentTimeMillis();
        long currentRxBytes = TrafficStats.getTotalRxBytes();
        long currentTxBytes = TrafficStats.getTotalTxBytes();

        long timeDeltaSec = Math.max(1, (now - lastSampleTime) / 1000);
        long rxBytesDelta = Math.max(0, currentRxBytes - lastRxBytes);
        long txBytesDelta = Math.max(0, currentTxBytes - lastTxBytes);

        this.lastRxBytes = currentRxBytes;
        this.lastTxBytes = currentTxBytes;
        this.lastSampleTime = now;

        // Bytes/sec to Mbps
        float downloadRateMbps = (rxBytesDelta * 8.0f) / (timeDeltaSec * 1_000_000.0f);
        float uploadRateMbps = (txBytesDelta * 8.0f) / (timeDeltaSec * 1_000_000.0f);

        String qualityRating;
        if ("DISCONNECTED".equals(connectionType)) {
            qualityRating = "POOR";
        } else if (isValidated) {
            qualityRating = "EXCELLENT";
        } else {
            qualityRating = "GOOD";
        }

        return new NetworkMetrics(
                connectionType,
                downloadRateMbps,
                uploadRateMbps,
                0,
                isVpn,
                isCaptivePortal,
                isMetered,
                isValidated,
                wifiSecurityType,
                recommendation,
                qualityRating,
                now
        );
    }

    private String getWifiSecurityTypeInternal(String connectionType) {
        if (!"WI-FI".equalsIgnoreCase(connectionType)) {
            return "N/A (CELLULAR)";
        }

        try {
            WifiManager wifiManager = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null) {
                WifiInfo wifiInfo = wifiManager.getConnectionInfo();
                if (wifiInfo != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        int secType = wifiInfo.getCurrentSecurityType();
                        switch (secType) {
                            case WifiInfo.SECURITY_TYPE_OPEN:
                            case WifiInfo.SECURITY_TYPE_OWE:
                                return "OPEN (Unencrypted)";
                            case WifiInfo.SECURITY_TYPE_WEP:
                                return "WEP (Legacy Risk)";
                            case WifiInfo.SECURITY_TYPE_PSK:
                                return "WPA2 Personal";
                            case WifiInfo.SECURITY_TYPE_SAE:
                                return "WPA3 Personal";
                            case WifiInfo.SECURITY_TYPE_EAP:
                            case WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE:
                                return "Enterprise WPA2/WPA3";
                            default:
                                return "WPA2/WPA3 (Protected)";
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "WPA2/WPA3 (Protected)";
    }

    private String buildSecurityRecommendation(String connectionType, String wifiSecurity, boolean isVpn, boolean isMetered) {
        if ("DISCONNECTED".equals(connectionType)) {
            return "No active network connection detected. Connect to Wi-Fi or Mobile Data.";
        }

        StringBuilder sb = new StringBuilder();
        if ("WI-FI".equalsIgnoreCase(connectionType)) {
            if (wifiSecurity.contains("OPEN") || wifiSecurity.contains("WEP")) {
                sb.append("⚠️ Open Wi-Fi Network: Does not use link-layer encryption. Avoid sensitive activity unless using HTTPS or a trusted VPN.");
            } else if (wifiSecurity.contains("WPA3")) {
                sb.append("✓ WPA3 Wi-Fi: Strong modern encryption protocol detected.");
            } else {
                sb.append("✓ WPA2 Wi-Fi: Standard link-layer encryption active.");
            }
        } else {
            sb.append("✓ Mobile Cellular Network: Encrypted carrier connection.");
        }

        if (isVpn) {
            sb.append(" Encrypted VPN tunnel active.");
        }
        if (isMetered) {
            sb.append(" Network reported as metered data.");
        }

        return sb.toString();
    }
}
