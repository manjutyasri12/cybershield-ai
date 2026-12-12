package com.cybershield.ai.feature.dashboard.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.cybershield.ai.core.common.utils.AppExecutors;
import com.cybershield.ai.core.network.api.FogNodeApi;
import com.cybershield.ai.feature.dashboard.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.util.Date;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FogDashboardDialogHelper {

    public static void showFogDashboard(
            @NonNull Context context,
            @NonNull FogNodeApi fogApi,
            @NonNull AppExecutors appExecutors
    ) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_fog_dashboard, null);

        TextView tvStatus = dialogView.findViewById(R.id.tvFogConnectionStatus);
        TextView tvLastSyncTime = dialogView.findViewById(R.id.tvLastSyncTime);
        ProgressBar progressBar = dialogView.findViewById(R.id.progressFog);
        TextView tvNodeCount = dialogView.findViewById(R.id.tvRegisteredNodes);
        TextView tvOnlineNodes = dialogView.findViewById(R.id.tvOnlineNodes);
        TextView tvAlertCount = dialogView.findViewById(R.id.tvTotalAlerts);
        TextView tvCorrelatedThreats = dialogView.findViewById(R.id.tvCorrelatedThreats);
        TextView tvRecommendations = dialogView.findViewById(R.id.tvActiveRecommendations);

        TextView tvFogNodesFeed = dialogView.findViewById(R.id.tvFogNodesFeed);
        TextView tvCorrelatedFeed = dialogView.findViewById(R.id.tvCorrelatedFeed);
        TextView tvRecommendationsFeed = dialogView.findViewById(R.id.tvRecommendationsFeed);

        MaterialButton btnRefresh = dialogView.findViewById(R.id.btnRefreshFog);
        MaterialButton btnRegisterNode = dialogView.findViewById(R.id.btnRegisterFogNode);
        MaterialButton btnSubmitAlert = dialogView.findViewById(R.id.btnSubmitFogAlert);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle("Collaborative Security Dashboard")
                .setView(dialogView)
                .setNegativeButton("Close", null)
                .create();

        Runnable loadDataRunnable = () -> {
            progressBar.setVisibility(View.VISIBLE);

            // 1. Fetch Overview
            fogApi.getFogOverview().enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    progressBar.setVisibility(View.GONE);
                    if (response.isSuccessful() && response.body() != null) {
                        JsonObject obj = response.body();
                        tvStatus.setText("Coordinator Status: ONLINE (10.0.2.2:8000)");
                        tvLastSyncTime.setText("Last sync: " + new Date().toString().substring(11, 19));
                        tvNodeCount.setText(String.valueOf(obj.get("total_nodes").getAsInt()));
                        tvOnlineNodes.setText(String.valueOf(obj.get("online_nodes").getAsInt()));
                        tvAlertCount.setText(String.valueOf(obj.get("total_alerts").getAsInt()));
                        tvCorrelatedThreats.setText(String.valueOf(obj.get("correlated_threats").getAsInt()));
                        tvRecommendations.setText(String.valueOf(obj.get("active_recommendations").getAsInt()));
                    } else {
                        tvStatus.setText("Coordinator Status: OFFLINE / DISCONNECTED");
                        tvLastSyncTime.setText("Last sync: Failed");
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    progressBar.setVisibility(View.GONE);
                    tvStatus.setText("Coordinator Status: OFFLINE (Edge Mode Active)");
                    tvLastSyncTime.setText("Operating in Edge-Only Autonomous Mode");
                }
            });

            // 2. Fetch Nodes
            fogApi.getNodes().enqueue(new Callback<List<JsonObject>>() {
                @Override
                public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        List<JsonObject> nodes = response.body();
                        StringBuilder sb = new StringBuilder();
                        for (JsonObject n : nodes) {
                            String name = n.get("name").getAsString();
                            String status = n.get("status").getAsString();
                            int alerts = n.get("alert_count").getAsInt();
                            sb.append("• ").append(name).append(" [").append(status).append("] — Alerts: ").append(alerts).append("\n");
                        }
                        if (nodes.isEmpty()) {
                            sb.append("No Fog Nodes registered yet.");
                        }
                        tvFogNodesFeed.setText(sb.toString());
                    } else {
                        tvFogNodesFeed.setText("Fog Nodes unavailable offline.");
                    }
                }

                @Override
                public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                    tvFogNodesFeed.setText("Fog Nodes unavailable (Coordinator Offline).");
                }
            });

            // 3. Fetch Correlated Threats
            fogApi.getCorrelatedThreats().enqueue(new Callback<List<JsonObject>>() {
                @Override
                public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        List<JsonObject> threats = response.body();
                        StringBuilder sb = new StringBuilder();
                        for (JsonObject t : threats) {
                            String cat = t.get("category").getAsString();
                            String status = t.get("status").getAsString();
                            int count = t.get("node_count").getAsInt();
                            String hash = t.get("indicator_hash").getAsString().substring(0, 10);
                            sb.append("• [").append(status).append("] ").append(cat).append(" — Hash: ").append(hash).append("... (Reported by ").append(count).append(" nodes)\n");
                        }
                        if (threats.isEmpty()) {
                            sb.append("No multi-node correlated threats detected.");
                        }
                        tvCorrelatedFeed.setText(sb.toString());
                    } else {
                        tvCorrelatedFeed.setText("Correlated threats unavailable offline.");
                    }
                }

                @Override
                public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                    tvCorrelatedFeed.setText("Correlated threats unavailable (Coordinator Offline).");
                }
            });

            // 4. Fetch Recommendations
            fogApi.getRecommendations().enqueue(new Callback<List<JsonObject>>() {
                @Override
                public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        List<JsonObject> recs = response.body();
                        StringBuilder sb = new StringBuilder();
                        for (JsonObject r : recs) {
                            String desc = r.get("description").getAsString();
                            String priority = r.get("priority").getAsString();
                            sb.append("• [").append(priority).append("] ").append(desc).append("\n");
                        }
                        if (recs.isEmpty()) {
                            sb.append("No active collaborative security advisories.");
                        }
                        tvRecommendationsFeed.setText(sb.toString());
                    } else {
                        tvRecommendationsFeed.setText("Security recommendations unavailable offline.");
                    }
                }

                @Override
                public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                    tvRecommendationsFeed.setText("Security recommendations unavailable (Coordinator Offline).");
                }
            });
        };

        btnRefresh.setOnClickListener(v -> loadDataRunnable.run());

        // 2. Register Fog Node
        btnRegisterNode.setOnClickListener(v -> {
            JsonObject req = new JsonObject();
            req.addProperty("node_id", "node-android-edge-01");
            req.addProperty("name", "Android Edge Device Node");
            req.addProperty("ip_address", "10.0.2.16");

            progressBar.setVisibility(View.VISIBLE);
            fogApi.registerNode(req).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    progressBar.setVisibility(View.GONE);
                    if (response.isSuccessful()) {
                        Toast.makeText(context, "Registered Android Edge Node with Fog Coordinator!", Toast.LENGTH_SHORT).show();
                        loadDataRunnable.run();
                    } else {
                        Toast.makeText(context, "Node Registration Error", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(context, "Fog Coordinator unreachable", Toast.LENGTH_SHORT).show();
                }
            });
        });

        // 3. Submit Test Alert
        btnSubmitAlert.setOnClickListener(v -> {
            JsonObject req = new JsonObject();
            req.addProperty("node_id", "node-android-edge-01");
            req.addProperty("indicator_raw", "http://suspicious-phish-portal.top/login");
            req.addProperty("category", "PHISHING");
            req.addProperty("severity", "HIGH");
            req.addProperty("risk_score", 0.95);
            req.addProperty("details", "Phishing indicator submitted from Android Edge");

            progressBar.setVisibility(View.VISIBLE);
            fogApi.submitAlert(req).enqueue(new Callback<JsonObject>() {
                @Override
                public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                    progressBar.setVisibility(View.GONE);
                    if (response.isSuccessful()) {
                        Toast.makeText(context, "Security Alert Submitted to Fog Coordinator!", Toast.LENGTH_SHORT).show();
                        loadDataRunnable.run();
                    } else {
                        Toast.makeText(context, "Alert Submission Failed", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<JsonObject> call, Throwable t) {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(context, "Fog Coordinator unreachable", Toast.LENGTH_SHORT).show();
                }
            });
        });

        // Initial load
        loadDataRunnable.run();

        dialog.show();
    }
}
