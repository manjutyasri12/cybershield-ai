package com.cybershield.ai.feature.dashboard.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.cybershield.ai.core.database.dao.NetworkTestResultDao;
import com.cybershield.ai.core.database.entity.NetworkTestResult;
import com.cybershield.ai.core.network.model.NetworkMetrics;
import com.cybershield.ai.core.network.speed.SpeedTestEngine;
import com.cybershield.ai.feature.dashboard.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

public class NetworkSpeedDialogHelper {

    public static void showSpeedTestDialog(
            @NonNull Context context,
            @NonNull SpeedTestEngine speedTestEngine,
            @NonNull NetworkTestResultDao networkTestResultDao
    ) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_network_speed_test, null);

        TextView tvStatus = dialogView.findViewById(R.id.tvSpeedTestStatus);
        ProgressBar progressBar = dialogView.findViewById(R.id.progressSpeedTest);
        TextView tvDownloadSpeed = dialogView.findViewById(R.id.tvDownloadSpeed);
        TextView tvUploadSpeed = dialogView.findViewById(R.id.tvUploadSpeed);
        TextView tvLatency = dialogView.findViewById(R.id.tvLatency);
        TextView tvConnectionType = dialogView.findViewById(R.id.tvConnectionType);
        TextView tvSecurityAnalysis = dialogView.findViewById(R.id.tvSecurityAnalysis);
        MaterialButton btnStartTest = dialogView.findViewById(R.id.btnStartSpeedTest);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle("Internet Speed & Network Guard")
                .setView(dialogView)
                .setNegativeButton("Close", null)
                .create();

        btnStartTest.setOnClickListener(v -> {
            btnStartTest.setEnabled(false);
            progressBar.setVisibility(View.VISIBLE);
            tvStatus.setText("Starting network throughput test...");

            speedTestEngine.runSpeedTest(new SpeedTestEngine.SpeedTestCallback() {
                @Override
                public void onProgress(String phase, float currentMbps) {
                    tvStatus.setText(phase);
                }

                @Override
                public void onCompleted(NetworkMetrics metrics) {
                    btnStartTest.setEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText("Speed Test Completed - Quality: " + metrics.getQualityRating());

                    tvDownloadSpeed.setText(String.format(Locale.ROOT, "%.2f Mbps", metrics.getDownloadRateMbps()));
                    tvUploadSpeed.setText(String.format(Locale.ROOT, "%.2f Mbps", metrics.getUploadRateMbps()));
                    tvLatency.setText(metrics.getLatencyMs() + " ms");
                    tvConnectionType.setText(metrics.getConnectionType());

                    StringBuilder secDetails = new StringBuilder();
                    secDetails.append("• Connection: ").append(metrics.getConnectionType()).append("\n");
                    secDetails.append("• Internet Validation: ").append(metrics.isValidated() ? "Connected & Validated" : "Unverified / Limited").append("\n");
                    secDetails.append("• Wi-Fi Security Type: ").append(metrics.getWifiSecurityType()).append("\n");
                    secDetails.append("• VPN Transport: ").append(metrics.isVpnActive() ? "Active (Encrypted Tunnel)" : "Inactive").append("\n");
                    secDetails.append("• Connection Metered: ").append(metrics.isMetered() ? "Yes" : "No").append("\n\n");
                    secDetails.append("Recommendation:\n").append(metrics.getSecurityRecommendation());

                    tvSecurityAnalysis.setText(secDetails.toString());

                    // Save to Room DB asynchronously
                    new Thread(() -> {
                        NetworkTestResult entity = new NetworkTestResult(
                                metrics.getTimestamp(),
                                metrics.getConnectionType(),
                                metrics.getDownloadRateMbps(),
                                metrics.getUploadRateMbps(),
                                metrics.getLatencyMs(),
                                metrics.getQualityRating(),
                                metrics.isVpnActive(),
                                metrics.isMetered()
                        );
                        networkTestResultDao.insertTestResult(entity);
                    }).start();
                }

                @Override
                public void onError(String errorMessage) {
                    btnStartTest.setEnabled(true);
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText("Speed test failed");
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });

        dialog.show();
    }
}
