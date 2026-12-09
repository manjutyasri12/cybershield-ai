package com.cybershield.ai.core.database.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "network_test_results")
public class NetworkTestResult {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long timestamp;
    private String connectionType;
    private float downloadSpeedMbps;
    private float uploadSpeedMbps;
    private long latencyMs;
    private String qualityRating;
    private boolean isVpnActive;
    private boolean isMetered;

    public NetworkTestResult(long timestamp, String connectionType, float downloadSpeedMbps, float uploadSpeedMbps, long latencyMs, String qualityRating, boolean isVpnActive, boolean isMetered) {
        this.timestamp = timestamp;
        this.connectionType = connectionType;
        this.downloadSpeedMbps = downloadSpeedMbps;
        this.uploadSpeedMbps = uploadSpeedMbps;
        this.latencyMs = latencyMs;
        this.qualityRating = qualityRating;
        this.isVpnActive = isVpnActive;
        this.isMetered = isMetered;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getTimestamp() { return timestamp; }
    public String getConnectionType() { return connectionType; }
    public float getDownloadSpeedMbps() { return downloadSpeedMbps; }
    public float getUploadSpeedMbps() { return uploadSpeedMbps; }
    public long getLatencyMs() { return latencyMs; }
    public String getQualityRating() { return qualityRating; }
    public boolean isVpnActive() { return isVpnActive; }
    public boolean isMetered() { return isMetered; }
}
