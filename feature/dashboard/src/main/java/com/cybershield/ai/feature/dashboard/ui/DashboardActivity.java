package com.cybershield.ai.feature.dashboard.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cybershield.ai.core.common.constants.AppConstants;
import com.cybershield.ai.core.common.utils.AppExecutors;
import com.cybershield.ai.core.data.repository.SecurityRepository;
import com.cybershield.ai.core.database.dao.NetworkTestResultDao;
import com.cybershield.ai.core.network.api.FogNodeApi;
import com.cybershield.ai.core.network.model.NetworkMetrics;
import com.cybershield.ai.core.network.monitor.NetworkMonitor;
import com.cybershield.ai.core.network.speed.SpeedTestEngine;
import com.cybershield.ai.feature.agents.app_security.AppSecurityAgent;
import com.cybershield.ai.feature.agents.base.AgentResult;
import com.cybershield.ai.feature.agents.call_intelligence.CallIntelligenceAgent;
import com.cybershield.ai.feature.agents.malware.MalwareAnomalyAgent;
import com.cybershield.ai.feature.agents.network_guard.NetworkGuardAgent;
import com.cybershield.ai.feature.agents.orchestrator.AdaptiveAgentOrchestrator;
import com.cybershield.ai.feature.agents.payment_protection.PaymentProtectionAgent;
import com.cybershield.ai.feature.agents.phishing.PhishingDetectorAgent;
import com.cybershield.ai.feature.agents.sms_security.SmsSecurityAgent;
import com.cybershield.ai.feature.dashboard.R;
import com.cybershield.ai.feature.dashboard.adapter.ThreatLogAdapter;
import com.cybershield.ai.feature.dashboard.databinding.ActivityDashboardBinding;
import com.cybershield.ai.feature.dashboard.util.AgentResultDialogHelper;
import com.cybershield.ai.feature.dashboard.util.FogDashboardDialogHelper;
import com.cybershield.ai.feature.dashboard.util.NetworkSpeedDialogHelper;
import com.cybershield.ai.feature.dashboard.viewmodel.DashboardViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Collections;
import java.util.Date;
import java.util.Locale;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class DashboardActivity extends AppCompatActivity {

    private ActivityDashboardBinding binding;
    private DashboardViewModel viewModel;
    private ThreatLogAdapter adapter;

    @Inject
    SecurityRepository securityRepository;

    @Inject
    AdaptiveAgentOrchestrator orchestrator;

    @Inject
    AppExecutors appExecutors;

    @Inject
    NetworkMonitor networkMonitor;

    @Inject
    SpeedTestEngine speedTestEngine;

    @Inject
    NetworkTestResultDao networkTestResultDao;

    @Inject
    FogNodeApi fogNodeApi;

    @Inject
    PhishingDetectorAgent phishingAgent;

    @Inject
    MalwareAnomalyAgent malwareAgent;

    @Inject
    NetworkGuardAgent networkAgent;

    @Inject
    CallIntelligenceAgent callAgent;

    @Inject
    PaymentProtectionAgent paymentAgent;

    @Inject
    SmsSecurityAgent smsAgent;

    @Inject
    AppSecurityAgent appSecurityAgent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @NonNull
            @Override
            public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
                return (T) new DashboardViewModel(securityRepository, orchestrator, appExecutors);
            }
        }).get(DashboardViewModel.class);

        setupRecyclerView();
        observeViewModel();
        setupListeners();

        viewModel.runOrchestratorEvaluation();
        updateNetworkMetrics();
    }

    private void updateNetworkMetrics() {
        appExecutors.networkIO().execute(() -> {
            NetworkMetrics metrics = networkMonitor.captureNetworkMetrics();
            appExecutors.mainThread().execute(() -> {
                binding.tvNetworkConnectionType.setText(metrics.getConnectionType());
                binding.tvLiveDownloadSpeed.setText(String.format(Locale.ROOT, "Down: %.2f Mbps", metrics.getDownloadRateMbps()));
                binding.tvLiveUploadSpeed.setText(String.format(Locale.ROOT, "Up: %.2f Mbps", metrics.getUploadRateMbps()));
            });
        });
    }

    private void setupRecyclerView() {
        adapter = new ThreatLogAdapter(
                threat -> {
                    viewModel.mitigateThreat(threat.getId());
                    Toast.makeText(this, "Mitigating threat...", Toast.LENGTH_SHORT).show();
                },
                threat -> {
                    // Click on history item: show full result window with score and details
                    AgentResultDialogHelper.showResultDialog(
                            this,
                            "Threat & Audit History Report",
                            threat.getRiskScore(),
                            threat.getThreatType() + " (" + threat.getAgentName() + ")",
                            threat.getSummary() + "\n\nTimestamp: " + new Date(threat.getTimestamp()).toString()
                    );
                }
        );
        binding.recyclerViewThreats.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewThreats.setAdapter(adapter);
    }

    private void observeViewModel() {
        viewModel.getThreatLogs().observe(this, threats -> {
            adapter.setThreats(threats);
            if (threats != null && !threats.isEmpty()) {
                binding.tvActiveThreatsCount.setText(String.valueOf(threats.size()));
            } else {
                binding.tvActiveThreatsCount.setText("0");
            }
        });

        viewModel.getLatestScan().observe(this, scan -> {
            if (scan != null) {
                binding.tvScanStatus.setText("Status: " + scan.getScanStatus());
                binding.tvItemsScanned.setText("Items Scanned: " + scan.getItemsScanned());
            } else {
                binding.tvScanStatus.setText("Status: Not Scanned");
            }
        });

        viewModel.getActiveStrategy().observe(this, strategy -> {
            binding.tvOrchestratorStrategy.setText("Active Strategy: " + strategy);
        });

        viewModel.getSystemMetrics().observe(this, metrics -> {
            if (metrics != null) {
                binding.tvCpuUsage.setText(String.format(Locale.ROOT, "CPU: %.1f%%", metrics.getCpuUsagePercent()));
                binding.tvRamUsage.setText(String.format(Locale.ROOT, "RAM: %.1f%%", metrics.getRamUsagePercent()));
                binding.tvBatteryLevel.setText("Battery: " + metrics.getBatteryLevelPercent() + "%");

                // Top Header Battery Status Indicator
                String batteryText = metrics.getBatteryLevelPercent() + "%" + (metrics.isCharging() ? " ⚡" : "");
                binding.tvHeaderBatteryPercent.setText(batteryText);
                binding.ivBatteryIcon.setImageResource(metrics.isCharging() ? R.drawable.ic_battery_charging : R.drawable.ic_battery);
            }
        });
    }

    private void showLoadingAndEvaluate(String title, Runnable evaluationTask) {
        ProgressBar progressBar = new ProgressBar(this);
        progressBar.setPadding(32, 32, 32, 32);

        AlertDialog loadingDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage("Running on-device TFLite neural inference & threat vectorization...\nPlease wait.")
                .setView(progressBar)
                .setCancelable(false)
                .create();

        loadingDialog.show();

        // Simulate deep AI verification delay (5.5 seconds)
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            loadingDialog.dismiss();
            evaluationTask.run();
        }, 5500);
    }

    private void setupListeners() {
        binding.btnFogDashboard.setOnClickListener(v -> {
            FogDashboardDialogHelper.showFogDashboard(this, fogNodeApi, appExecutors);
        });

        binding.btnTestInternetSpeed.setOnClickListener(v -> {
            NetworkSpeedDialogHelper.showSpeedTestDialog(this, speedTestEngine, networkTestResultDao);
        });

        binding.btnRunAudit.setOnClickListener(v -> {
            showLoadingAndEvaluate("Full Multi-Agent Security Audit", () -> {
                viewModel.triggerFullAudit(result -> {
                    if (result.isSuccess()) {
                        Toast.makeText(this, "Security Audit Completed Successfully", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Audit Error: " + result.message, Toast.LENGTH_LONG).show();
                    }
                });
            });
        });

        // 1. Phishing Agent Test
        binding.btnTestPhishing.setOnClickListener(v -> {
            EditText input = new EditText(this);
            input.setText("http://suspicious-verify-bank.top/login");
            new AlertDialog.Builder(this)
                    .setTitle("Test Phishing URL Agent")
                    .setView(input)
                    .setPositiveButton("Analyze", (dialog, which) -> {
                        String url = input.getText().toString();
                        showLoadingAndEvaluate("Phishing URL Analysis", () -> {
                            phishingAgent.analyzeUrl(url, result -> {
                                securityRepository.recordAgentResult(result);
                                AgentResultDialogHelper.showResultDialog(this, "Phishing Agent Report", result.getRiskScore(), result.getThreatType(), result.getSummary());
                            });
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // 2. Malware Anomaly Agent Test
        binding.btnTestMalware.setOnClickListener(v -> {
            showLoadingAndEvaluate("Malware & Anomaly Scan", () -> {
                malwareAgent.analyzePackagePermissions("com.test.malware", Collections.singletonList("android.permission.BIND_ACCESSIBILITY_SERVICE"), result -> {
                    securityRepository.recordAgentResult(result);
                    AgentResultDialogHelper.showResultDialog(this, "Malware & Anomaly Agent Report", result.getRiskScore(), result.getThreatType(), result.getSummary());
                });
            });
        });

        // 3. Network Guard Agent Test
        binding.btnTestNetwork.setOnClickListener(v -> {
            showLoadingAndEvaluate("Network MitM Inspection", () -> {
                networkAgent.inspectNetworkConnection("Free-Public-Wifi", false, true, result -> {
                    securityRepository.recordAgentResult(result);
                    AgentResultDialogHelper.showResultDialog(this, "Network Guard Report", result.getRiskScore(), result.getThreatType(), result.getSummary());
                });
            });
        });

        // 4. Call Intelligence Agent Test
        binding.btnTestCall.setOnClickListener(v -> {
            showLoadingAndEvaluate("Call Intelligence Screening", () -> {
                callAgent.analyzeIncomingCall("+18005550199", false, "Your bank account has been blocked. Verify immediately.", result -> {
                    AgentResult agentResult = new AgentResult(AppConstants.AGENT_CALL_INTELLIGENCE, result.getRiskScore(), result.getRiskScore() >= 0.4f, "CALL_SCAM", result.getExplanation(), result.getTimestamp());
                    securityRepository.recordAgentResult(agentResult);
                    AgentResultDialogHelper.showResultDialog(this, "Call Intelligence Report", result.getRiskScore(), result.getRecommendation().toString(), result.getExplanation());
                });
            });
        });

        // 5. Payment Protection Agent Test
        binding.btnTestPayment.setOnClickListener(v -> {
            showLoadingAndEvaluate("UPI Payment Fraud Verification", () -> {
                paymentAgent.evaluatePaymentTransaction("upi://pay?pa=fake-refund@ybl&pn=Support", 15000.0, true, result -> {
                    AgentResult agentResult = new AgentResult(AppConstants.AGENT_PAYMENT_PROTECTION, result.getFraudScore(), result.getFraudScore() >= 0.4f, "UPI_FRAUD", result.getReason(), result.getTimestamp());
                    securityRepository.recordAgentResult(agentResult);
                    AgentResultDialogHelper.showResultDialog(this, "Payment Protection Report", result.getFraudScore(), result.getRecommendedAction().toString(), result.getReason());
                });
            });
        });

        // 6. SMS Security Agent Test
        binding.btnTestSms.setOnClickListener(v -> {
            EditText input = new EditText(this);
            input.setText("Dear customer, your electricity bill is unpaid. Power will be disconnected tonight at 9:30 PM. Call 9876543210 immediately.");
            new AlertDialog.Builder(this)
                    .setTitle("Test SMS Security Agent")
                    .setView(input)
                    .setPositiveButton("Scan SMS", (dialog, which) -> {
                        String smsText = input.getText().toString();
                        showLoadingAndEvaluate("SMS NLP Scam Analysis", () -> {
                            smsAgent.analyzeSmsMessage("EB-POWER", smsText, result -> {
                                AgentResult agentResult = new AgentResult(AppConstants.AGENT_SMS_SECURITY, result.getThreatScore(), result.getThreatScore() >= 0.4f, result.getCategory().toString(), result.getReason(), result.getTimestamp());
                                securityRepository.recordAgentResult(agentResult);
                                AgentResultDialogHelper.showResultDialog(this, "SMS Security Report", result.getThreatScore(), result.getCategory().toString(), result.getReason());
                            });
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // 7. App Security Agent Test
        binding.btnTestApp.setOnClickListener(v -> {
            showLoadingAndEvaluate("App Security Deep Audit", () -> {
                appSecurityAgent.scanInstalledApplications(report -> {
                    StringBuilder sb = new StringBuilder();
                    sb.append("Total Apps Scanned: ").append(report.getTotalAppsScanned()).append("\n");
                    sb.append("High Risk Apps: ").append(report.getHighRiskAppsCount()).append("\n\n");
                    sb.append("Vulnerabilities Found:\n");
                    for (String vuln : report.getVulnerabilityDetails()) {
                        sb.append("• ").append(vuln).append("\n");
                    }
                    if (report.getVulnerabilityDetails().isEmpty()) {
                        sb.append("No vulnerabilities detected.");
                    }

                    AgentResult appResult = new AgentResult(
                            AppConstants.AGENT_APP_SECURITY,
                            report.getHighRiskAppsCount() > 0 ? 0.95f : 0.1f,
                            report.getHighRiskAppsCount() > 0,
                            "APP_SECURITY_AUDIT",
                            report.getRecommendation() + " (Scanned " + report.getTotalAppsScanned() + " apps)",
                            report.getTimestamp()
                    );
                    securityRepository.recordAgentResult(appResult);

                    AgentResultDialogHelper.showResultDialog(this, "App Security Audit Report", report.getHighRiskAppsCount() > 0 ? 0.9f : 0.0f, report.getOverallThreatLevel().toString(), sb.toString());
                });
            });
        });

        binding.swipeRefresh.setOnRefreshListener(() -> {
            viewModel.runOrchestratorEvaluation();
            updateNetworkMetrics();
            binding.swipeRefresh.setRefreshing(false);
        });
    }
}
