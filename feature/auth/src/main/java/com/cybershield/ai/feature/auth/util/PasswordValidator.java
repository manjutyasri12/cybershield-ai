package com.cybershield.ai.feature.auth.util;

import androidx.annotation.NonNull;

import java.util.regex.Pattern;

public class PasswordValidator {

    private static final Pattern UPPERCASE = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL_CHAR = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{}|;:,.<>?]");

    public static class ValidationResult {
        public final boolean isValid;
        public final int scorePercent;
        public final String strengthLabel;
        public final String feedbackMessage;

        public ValidationResult(boolean isValid, int scorePercent, String strengthLabel, String feedbackMessage) {
            this.isValid = isValid;
            this.scorePercent = scorePercent;
            this.strengthLabel = strengthLabel;
            this.feedbackMessage = feedbackMessage;
        }
    }

    @NonNull
    public static ValidationResult validatePassword(@NonNull String password) {
        if (password.length() < 12) {
            return new ValidationResult(false, 20, "WEAK", "Password must be at least 12 characters long");
        }

        boolean hasUpper = UPPERCASE.matcher(password).find();
        boolean hasLower = LOWERCASE.matcher(password).find();
        boolean hasDigit = DIGIT.matcher(password).find();
        boolean hasSpecial = SPECIAL_CHAR.matcher(password).find();

        int criteriaMet = 1;
        if (hasUpper) criteriaMet++;
        if (hasLower) criteriaMet++;
        if (hasDigit) criteriaMet++;
        if (hasSpecial) criteriaMet++;

        int scorePercent = (criteriaMet * 20);

        String normalized = password.toLowerCase();
        if (normalized.contains("123456") || normalized.contains("password") || normalized.contains("qwerty")) {
            return new ValidationResult(false, 30, "WEAK", "Password contains predictable sequence");
        }

        if (!hasUpper) {
            return new ValidationResult(false, scorePercent, "WEAK", "Include at least one uppercase letter (A-Z)");
        }
        if (!hasLower) {
            return new ValidationResult(false, scorePercent, "WEAK", "Include at least one lowercase letter (a-z)");
        }
        if (!hasDigit) {
            return new ValidationResult(false, scorePercent, "MEDIUM", "Include at least one number (0-9)");
        }
        if (!hasSpecial) {
            return new ValidationResult(false, scorePercent, "MEDIUM", "Include at least one special character (!@#$%^&*)");
        }

        String label = scorePercent >= 80 ? "STRONG" : "MEDIUM";
        return new ValidationResult(true, scorePercent, label, "Password meets all security criteria (" + label + ")");
    }
}
