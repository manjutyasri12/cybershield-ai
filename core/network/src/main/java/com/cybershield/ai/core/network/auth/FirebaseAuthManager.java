package com.cybershield.ai.core.network.auth;

import com.cybershield.ai.core.common.result.Resource;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Firebase Authentication & Optional Cloud Sync manager.
 * Respects Privacy-First principles: auth handles user identity only;
 * threat logs stay on-device unless cloud backup is explicitly enabled.
 */
@Singleton
public class FirebaseAuthManager {

    private final FirebaseAuth firebaseAuth;

    @Inject
    public FirebaseAuthManager() {
        this.firebaseAuth = FirebaseAuth.getInstance();
    }

    public boolean isUserSignedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    public FirebaseUser getCurrentUser() {
        return firebaseAuth.getCurrentUser();
    }

    public void signInWithEmail(String email, String password, AuthCallback callback) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    if (authResult.getUser() != null) {
                        callback.onResult(Resource.success(authResult.getUser()));
                    } else {
                        callback.onResult(Resource.error("Authentication failed: empty user", null));
                    }
                })
                .addOnFailureListener(e -> callback.onResult(Resource.error(e.getMessage() != null ? e.getMessage() : "Authentication failed", e)));
    }

    public void signUpWithEmail(String email, String password, AuthCallback callback) {
        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    if (authResult.getUser() != null) {
                        callback.onResult(Resource.success(authResult.getUser()));
                    } else {
                        callback.onResult(Resource.error("User creation failed", null));
                    }
                })
                .addOnFailureListener(e -> callback.onResult(Resource.error(e.getMessage() != null ? e.getMessage() : "Registration failed", e)));
    }

    public void sendEmailVerification(FirebaseUser user, ActionCallback callback) {
        if (user != null) {
            user.sendEmailVerification()
                    .addOnSuccessListener(aVoid -> callback.onResult(Resource.success(null)))
                    .addOnFailureListener(e -> callback.onResult(Resource.error(e.getMessage() != null ? e.getMessage() : "Failed to send verification email", e)));
        } else {
            callback.onResult(Resource.error("User session expired", null));
        }
    }

    public void sendPasswordResetEmail(String email, ActionCallback callback) {
        firebaseAuth.sendPasswordResetEmail(email)
                .addOnSuccessListener(aVoid -> callback.onResult(Resource.success(null)))
                .addOnFailureListener(e -> callback.onResult(Resource.error(e.getMessage() != null ? e.getMessage() : "Password reset failed", e)));
    }

    public void reloadUser(FirebaseUser user, ActionCallback callback) {
        if (user != null) {
            user.reload()
                    .addOnSuccessListener(aVoid -> callback.onResult(Resource.success(null)))
                    .addOnFailureListener(e -> callback.onResult(Resource.error(e.getMessage() != null ? e.getMessage() : "User refresh failed", e)));
        } else {
            callback.onResult(Resource.error("No active user session", null));
        }
    }

    public void signOut() {
        firebaseAuth.signOut();
    }

    public interface AuthCallback {
        void onResult(Resource<FirebaseUser> result);
    }

    public interface ActionCallback {
        void onResult(Resource<Void> result);
    }
}
