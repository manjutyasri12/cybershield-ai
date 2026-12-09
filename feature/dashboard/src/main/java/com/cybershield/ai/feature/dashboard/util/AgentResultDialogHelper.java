package com.cybershield.ai.feature.dashboard.util;

import android.content.Context;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class AgentResultDialogHelper {

    public static void showResultDialog(Context context, String title, float score, String categoryOrAction, String explanation) {
        String scoreLabel = String.format("Score: %.2f", score);
        String message = "Category / Action: " + categoryOrAction + "\n\n" +
                scoreLabel + "\n\n" +
                "Detailed Analysis & Explanation:\n" + explanation;

        new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setIcon(android.R.drawable.ic_dialog_info)
                .setPositiveButton("Close", null)
                .show();
    }
}
