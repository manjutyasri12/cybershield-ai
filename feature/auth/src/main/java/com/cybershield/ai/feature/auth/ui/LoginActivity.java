package com.cybershield.ai.feature.auth.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.cybershield.ai.core.common.utils.AppExecutors;
import com.cybershield.ai.core.network.auth.FirebaseAuthManager;
import com.cybershield.ai.feature.auth.databinding.ActivityLoginBinding;
import com.cybershield.ai.feature.auth.util.PasswordValidator;
import com.cybershield.ai.feature.auth.viewmodel.LoginViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;

import java.util.concurrent.Executor;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private LoginViewModel viewModel;

    private enum Mode { LOGIN, REGISTER, FORGOT }
    private Mode currentMode = Mode.LOGIN;

    @Inject
    AppExecutors appExecutors;

    @Inject
    FirebaseAuthManager authManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this, new ViewModelProvider.Factory() {
            @NonNull
            @Override
            public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
                return (T) new LoginViewModel(appExecutors, authManager);
            }
        }).get(LoginViewModel.class);

        observeViewModel();
        setupListeners();
        switchMode(Mode.LOGIN);

        // Check existing session
        if (authManager.isUserSignedIn()) {
            FirebaseUser user = authManager.getCurrentUser();
            if (user != null && user.isEmailVerified()) {
                navigateToDashboard();
            }
        }
    }

    private void switchMode(Mode mode) {
        this.currentMode = mode;
        binding.btnTabLogin.setTextColor(mode == Mode.LOGIN ? ContextCompat.getColor(this, com.cybershield.ai.core.common.R.color.primary_sky_blue) : ContextCompat.getColor(this, com.cybershield.ai.core.common.R.color.secondary_text));
        binding.btnTabRegister.setTextColor(mode == Mode.REGISTER ? ContextCompat.getColor(this, com.cybershield.ai.core.common.R.color.primary_sky_blue) : ContextCompat.getColor(this, com.cybershield.ai.core.common.R.color.secondary_text));
        binding.btnTabForgot.setTextColor(mode == Mode.FORGOT ? ContextCompat.getColor(this, com.cybershield.ai.core.common.R.color.primary_sky_blue) : ContextCompat.getColor(this, com.cybershield.ai.core.common.R.color.secondary_text));

        binding.layoutPassword.setVisibility(mode == Mode.FORGOT ? View.GONE : View.VISIBLE);
        binding.layoutConfirmPassword.setVisibility(mode == Mode.REGISTER ? View.VISIBLE : View.GONE);
        binding.layoutPasswordStrength.setVisibility(mode == Mode.REGISTER ? View.VISIBLE : View.GONE);

        binding.btnLogin.setVisibility(mode == Mode.LOGIN ? View.VISIBLE : View.GONE);
        binding.btnRegister.setVisibility(mode == Mode.REGISTER ? View.VISIBLE : View.GONE);
        binding.btnSendReset.setVisibility(mode == Mode.FORGOT ? View.VISIBLE : View.GONE);
        binding.btnBiometric.setVisibility(mode == Mode.LOGIN ? View.VISIBLE : View.GONE);
    }

    private void observeViewModel() {
        viewModel.getIsLoading().observe(this, loading -> {
            binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            binding.btnLogin.setEnabled(!loading);
            binding.btnRegister.setEnabled(!loading);
            binding.btnSendReset.setEnabled(!loading);
        });

        viewModel.getErrorMessage().observe(this, msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            }
        });

        viewModel.getAuthResult().observe(this, resource -> {
            if (resource != null && resource.isSuccess() && resource.data != null) {
                FirebaseUser user = resource.data;
                if (currentMode == Mode.REGISTER) {
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Verification Email Sent")
                            .setMessage("Account created successfully! We sent a verification email to " + user.getEmail() + ". Please check your inbox and verify before logging in.")
                            .setPositiveButton("OK", (dialog, which) -> switchMode(Mode.LOGIN))
                            .show();
                } else if (user.isEmailVerified()) {
                    Toast.makeText(this, "Authentication Successful", Toast.LENGTH_SHORT).show();
                    navigateToDashboard();
                } else {
                    binding.btnResendVerification.setVisibility(View.VISIBLE);
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Email Not Verified")
                            .setMessage("Your email address is not verified yet. Please check your inbox or tap 'Resend Verification Email'.")
                            .setPositiveButton("Resend Email", (dialog, which) -> viewModel.sendVerificationEmail())
                            .setNegativeButton("OK", null)
                            .show();
                }
            }
        });

        viewModel.getActionResult().observe(this, resource -> {
            if (resource != null) {
                if (resource.isSuccess()) {
                    Toast.makeText(this, "Verification / Password Reset Email Sent Successfully", Toast.LENGTH_LONG).show();
                } else if (resource.isError()) {
                    Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void setupListeners() {
        binding.btnTabLogin.setOnClickListener(v -> switchMode(Mode.LOGIN));
        binding.btnTabRegister.setOnClickListener(v -> switchMode(Mode.REGISTER));
        binding.btnTabForgot.setOnClickListener(v -> switchMode(Mode.FORGOT));

        binding.btnLogin.setOnClickListener(v -> {
            String email = binding.etEmail.getText().toString().trim();
            String password = binding.etPassword.getText().toString().trim();
            viewModel.login(email, password);
        });

        binding.btnRegister.setOnClickListener(v -> {
            String email = binding.etEmail.getText().toString().trim();
            String password = binding.etPassword.getText().toString().trim();
            String confirmPassword = binding.etConfirmPassword.getText().toString().trim();
            viewModel.register(email, password, confirmPassword);
        });

        binding.btnSendReset.setOnClickListener(v -> {
            String email = binding.etEmail.getText().toString().trim();
            viewModel.sendPasswordReset(email);
        });

        binding.btnResendVerification.setOnClickListener(v -> viewModel.sendVerificationEmail());

        binding.btnBiometric.setOnClickListener(v -> showBiometricPrompt());

        // Real-time password strength checking
        binding.etPassword.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (currentMode == Mode.REGISTER) {
                    PasswordValidator.ValidationResult val = PasswordValidator.validatePassword(s.toString());
                    binding.progressPasswordStrength.setProgress(val.scorePercent);
                    binding.tvPasswordCriteria.setText(val.feedbackMessage);

                    if (val.scorePercent >= 80) {
                        binding.progressPasswordStrength.setProgressTintList(ContextCompat.getColorStateList(LoginActivity.this, com.cybershield.ai.core.common.R.color.success_color));
                    } else if (val.scorePercent >= 40) {
                        binding.progressPasswordStrength.setProgressTintList(ContextCompat.getColorStateList(LoginActivity.this, com.cybershield.ai.core.common.R.color.warning_color));
                    } else {
                        binding.progressPasswordStrength.setProgressTintList(ContextCompat.getColorStateList(LoginActivity.this, com.cybershield.ai.core.common.R.color.danger_color));
                    }
                }
            }
        });
    }

    private void showBiometricPrompt() {
        if (!authManager.isUserSignedIn()) {
            Toast.makeText(this, "Please log in with email and password first to configure biometric credentials.", Toast.LENGTH_LONG).show();
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                Toast.makeText(LoginActivity.this, "Biometric Authentication Successful", Toast.LENGTH_SHORT).show();
                navigateToDashboard();
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                Toast.makeText(LoginActivity.this, "Biometric Error: " + errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Toast.makeText(LoginActivity.this, "Biometric Authentication Failed", Toast.LENGTH_SHORT).show();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("CyberShield AI Biometric Security")
                .setSubtitle("Log in using your biometric credential")
                .setNegativeButtonText("Cancel")
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    private void navigateToDashboard() {
        try {
            Class<?> dashboardClass = Class.forName("com.cybershield.ai.feature.dashboard.ui.DashboardActivity");
            Intent intent = new Intent(this, dashboardClass);
            startActivity(intent);
            finish();
        } catch (ClassNotFoundException e) {
            Toast.makeText(this, "Dashboard module ready", Toast.LENGTH_SHORT).show();
        }
    }
}
