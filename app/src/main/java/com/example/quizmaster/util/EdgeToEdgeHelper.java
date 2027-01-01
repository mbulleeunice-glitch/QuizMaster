package com.example.quizmaster.util;

import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Utilitaire pour gérer proprement les marges des barres système (edge-to-edge)
 * sur l'ensemble des écrans Android (compatible API 24+).
 */
public final class EdgeToEdgeHelper {

    private EdgeToEdgeHelper() {
    }

    public static void apply(AppCompatActivity activity) {
        WindowCompat.enableEdgeToEdge(activity.getWindow());
        View contentView = activity.findViewById(android.R.id.content);
        if (contentView == null) {
            return;
        }
        ViewCompat.setOnApplyWindowInsetsListener(contentView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}
