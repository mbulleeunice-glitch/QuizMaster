package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.example.quizmaster.util.EdgeToEdgeHelper;
import com.example.quizmaster.util.SessionManager;

/**
 * Écran de démarrage (ESS-01).
 * Vérifie la présence d'une session JWT locale et redirige vers HomeActivity ou LoginActivity.
 */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 1200L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable navigateRunnable = this::checkSessionAndNavigate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_splash);

        handler.postDelayed(navigateRunnable, SPLASH_DELAY_MS);
    }

    private void checkSessionAndNavigate() {
        SessionManager sessionManager = new SessionManager(this);

        // TODO(API): Optionnellement valider le JWT via l'endpoint /auth/me avant redirection.
        Intent nextIntent;
        if (sessionManager.hasValidSession()) {
            nextIntent = new Intent(this, HomeActivity.class);
        } else {
            nextIntent = new Intent(this, LoginActivity.class);
        }

        startActivity(nextIntent);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(navigateRunnable);
        super.onDestroy();
    }
}
