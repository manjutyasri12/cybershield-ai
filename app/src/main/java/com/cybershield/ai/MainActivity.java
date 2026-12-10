package com.cybershield.ai;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.cybershield.ai.feature.agents.base.AgentResult;
import com.cybershield.ai.feature.agents.phishing.PhishingDetectorAgent;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class MainActivity extends AppCompatActivity {

    @Inject
    PhishingDetectorAgent phishingDetectorAgent;

    private Button analyzeButton;
    private Button btnOpenDashboard;
    private EditText urlInput;
    private ProgressBar progressBar;
    private TextView resultView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(createContent());
    }

    @NonNull
    private View createContent() {
        int padding = dp(24);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(padding, padding, padding, padding);
        layout.setBackgroundColor(Color.parseColor("#F4FAFF"));

        TextView title = new TextView(this);
        title.setText("CyberShield AI");
        title.setTextSize(26);
        title.setTextColor(Color.parseColor("#173B57"));
        title.setGravity(Gravity.CENTER);

        TextView subtitle = new TextView(this);
        subtitle.setText("Private On-Device Edge Security Engine");
        subtitle.setTextSize(14);
        subtitle.setTextColor(Color.parseColor("#71869A"));
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(8), 0, dp(24));

        btnOpenDashboard = new Button(this);
        btnOpenDashboard.setText("Open CyberShield AI Dashboard");
        btnOpenDashboard.setBackgroundColor(Color.parseColor("#2699D6"));
        btnOpenDashboard.setTextColor(Color.WHITE);
        btnOpenDashboard.setOnClickListener(view -> openDashboard());

        urlInput = new EditText(this);
        urlInput.setHint("Paste a website address");
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setSingleLine(true);
        urlInput.setTextColor(Color.parseColor("#173B57"));
        urlInput.setHintTextColor(Color.parseColor("#71869A"));
        urlInput.setText("https://example.com");

        analyzeButton = new Button(this);
        analyzeButton.setText("Analyze URL");
        analyzeButton.setBackgroundColor(Color.parseColor("#87CEEB"));
        analyzeButton.setTextColor(Color.parseColor("#173B57"));
        analyzeButton.setOnClickListener(view -> analyzeUrl());

        progressBar = new ProgressBar(this);
        progressBar.setVisibility(View.GONE);

        resultView = new TextView(this);
        resultView.setText("Enter a URL to check it on this device.");
        resultView.setTextSize(14);
        resultView.setTextColor(Color.parseColor("#173B57"));
        resultView.setPadding(0, dp(24), 0, 0);

        layout.addView(title, matchWidth());
        layout.addView(subtitle, matchWidth());
        layout.addView(btnOpenDashboard, matchWidth());
        layout.addView(urlInput, matchWidth());
        layout.addView(analyzeButton, matchWidth());
        layout.addView(progressBar, wrapWidth());
        layout.addView(resultView, matchWidth());
        return layout;
    }

    private void openDashboard() {
        try {
            Class<?> dashboardClass = Class.forName("com.cybershield.ai.feature.dashboard.ui.DashboardActivity");
            Intent intent = new Intent(this, dashboardClass);
            startActivity(intent);
        } catch (ClassNotFoundException ignored) {
        }
    }

    private void analyzeUrl() {
        String url = urlInput.getText().toString().trim();
        if (url.isEmpty()) {
            resultView.setText("Enter a URL before analyzing.");
            resultView.setTextColor(Color.parseColor("#F0A43A"));
            return;
        }

        setLoading(true);
        phishingDetectorAgent.analyzeUrl(url, this::showResult);
    }

    private void showResult(@NonNull AgentResult result) {
        setLoading(false);
        int score = Math.round(result.getRiskScore() * 100);
        if (result.isThreatDetected()) {
            resultView.setTextColor(Color.parseColor("#E05252"));
            resultView.setText("DANGEROUS • " + score + "% risk\n\n" + result.getSummary()
                    + "\n\nRecommended action: Do not open this link. Verify it with the official service.");
        } else {
            resultView.setTextColor(Color.parseColor("#22A06B"));
            resultView.setText("NO HIGH-RISK INDICATORS • " + score + "% risk\n\n"
                    + result.getSummary()
                    + "\n\nRecommended action: Continue cautiously and verify unexpected requests.");
        }
    }

    private void setLoading(boolean isLoading) {
        analyzeButton.setEnabled(!isLoading);
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
    }

    @NonNull
    private LinearLayout.LayoutParams matchWidth() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, dp(6), 0, dp(6));
        return params;
    }

    @NonNull
    private LinearLayout.LayoutParams wrapWidth() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
