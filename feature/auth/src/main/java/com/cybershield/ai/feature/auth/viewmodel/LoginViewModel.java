package com.cybershield.ai.feature.auth.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.cybershield.ai.core.common.base.BaseViewModel;
import com.cybershield.ai.core.common.result.Resource;
import com.cybershield.ai.core.common.utils.AppExecutors;
import com.cybershield.ai.core.network.auth.FirebaseAuthManager;
import com.cybershield.ai.feature.auth.util.PasswordValidator;
import com.google.firebase.auth.FirebaseUser;

public class LoginViewModel extends BaseViewModel {

    private final FirebaseAuthManager authManager;
    private final MutableLiveData<Resource<FirebaseUser>> authResult = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> actionResult = new MutableLiveData<>();
    private final MutableLiveData<PasswordValidator.ValidationResult> passwordValidation = new MutableLiveData<>();

    private int failedAttempts = 0;
    private long lockoutEndTime = 0;

    public LoginViewModel(AppExecutors appExecutors, FirebaseAuthManager authManager) {
        super(appExecutors);
        this.authManager = authManager;
    }

    public LiveData<Resource<FirebaseUser>> getAuthResult() {
        return authResult;
    }

    public LiveData<Resource<Void>> getActionResult() {
        return actionResult;
    }

    public LiveData<PasswordValidator.ValidationResult> getPasswordValidation() {
        return passwordValidation;
    }

    public void validatePasswordInput(String password) {
        passwordValidation.setValue(PasswordValidator.validatePassword(password));
    }

    public void login(String email, String password) {
        long now = System.currentTimeMillis();
        if (now < lockoutEndTime) {
            long remainingSec = (lockoutEndTime - now) / 1000;
            errorMessage.setValue("Too many failed attempts. Please wait " + remainingSec + " seconds.");
            return;
        }

        if (email.isEmpty() || password.isEmpty()) {
            errorMessage.setValue("Please enter email and password");
            return;
        }

        isLoading.setValue(true);
        authManager.signInWithEmail(email, password, result -> {
            isLoading.setValue(false);
            if (result.isSuccess()) {
                failedAttempts = 0;
                authResult.setValue(result);
            } else {
                failedAttempts++;
                if (failedAttempts >= 5) {
                    lockoutEndTime = System.currentTimeMillis() + 30000; // 30 sec lockout
                    errorMessage.setValue("Too many failed attempts. Temporary 30-second delay applied.");
                } else {
                    errorMessage.setValue(result.message != null ? result.message : "Authentication failed");
                }
            }
        });
    }

    public void register(String email, String password, String confirmPassword) {
        if (email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            errorMessage.setValue("Please fill in all registration fields");
            return;
        }

        if (!password.equals(confirmPassword)) {
            errorMessage.setValue("Passwords do not match");
            return;
        }

        PasswordValidator.ValidationResult valResult = PasswordValidator.validatePassword(password);
        if (!valResult.isValid) {
            errorMessage.setValue(valResult.feedbackMessage);
            return;
        }

        isLoading.setValue(true);
        authManager.signUpWithEmail(email, password, result -> {
            isLoading.setValue(false);
            if (result.isSuccess()) {
                // Send email verification after successful registration
                authManager.sendEmailVerification(result.data, res -> {
                    actionResult.setValue(res);
                });
                authResult.setValue(result);
            } else {
                errorMessage.setValue(result.message != null ? result.message : "Registration failed");
            }
        });
    }

    public void sendPasswordReset(String email) {
        if (email.isEmpty()) {
            errorMessage.setValue("Please enter your registered email address");
            return;
        }

        isLoading.setValue(true);
        authManager.sendPasswordResetEmail(email, result -> {
            isLoading.setValue(false);
            actionResult.setValue(result);
        });
    }

    public void sendVerificationEmail() {
        FirebaseUser user = authManager.getCurrentUser();
        if (user == null) {
            errorMessage.setValue("No active user session found.");
            return;
        }
        isLoading.setValue(true);
        authManager.sendEmailVerification(user, result -> {
            isLoading.setValue(false);
            actionResult.setValue(result);
        });
    }
}
