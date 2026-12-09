package com.cybershield.ai.core.network.model;

import androidx.annotation.NonNull;

public class NetworkMetrics {

    private final String connectionType;
    private final float downloadRateMbps;
    private final float uploadRateMbps;
    private final long latencyMs;
    private final boolean isVpnActive;
    private final boolean isCaptivePortal;
    private final boolean isMetered;
    private final boolean isValidated;
    private final String wifiSecurityType;
    private final String securityRecommendation;
    private final String qualityRating;
    private final long timestamp;

    public NetworkMetrics(
            @NonNull String connectionType,
            float downloadRateMbps,
            float uploadRateMbps,
            long latencyMs,
            boolean isVpnActive,
            boolean isCaptivePortal,
            boolean isMetered,
            boolean isValidated,
            @NonNull String wifiSecurityType,
            @NonNull String securityRecommendation,
            @NonNull String qualityRating,
            long timestamp
    ) {
        this.connectionType = connectionType;
        this.downloadRateMbps = downloadRateMbps;
        this.uploadRateMbps = uploadRateMbps;
        this.latencyMs = latencyMs;
        this.isVpnActive = isVpnActive;
        this.isCaptivePortal = isCaptivePortal;
        this.isMetered = isMetered;
        this.isValidated = isValidated;
        this.wifiSecurityType = wifiSecurityType;
        this.securityRecommendation = securityRecommendation;
        this.qualityRating = qualityRating;
        this.timestamp = timestamp;
    }

    @NonNull public String getConnectionType() { return connectionType; }
    public float getDownloadRateMbps() { return downloadRateMbps; }
    public float getUploadRateMbps() { return uploadRateMbps; }
    public long getLatencyMs() { return latencyMs; }
    public boolean isVpnActive() { return isVpnActive; }
    public boolean isCaptivePortal() { return isCaptivePortal; }
    public boolean isMetered() { return isMetered; }
    public boolean isValidated() { return isValidated; }
    @NonNull public String getWifiSecurityType() { return wifiSecurityType; }
    @NonNull public String getSecurityRecommendation() { return securityRecommendation; }
    @NonNull public String getQualityRating() { return qualityRating; }
    public long getTimestamp() { return timestamp; }
}
