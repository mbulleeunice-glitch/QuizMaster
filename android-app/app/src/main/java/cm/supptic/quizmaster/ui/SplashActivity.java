package cm.supptic.quizmaster.ui;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;
import cm.supptic.quizmaster.R;

/** Écran de démarrage : logo et signature, puis routage vers la connexion
 *  (qui redirige vers l'accueil si une session existe). */
public class SplashActivity extends AppCompatActivity {
    private static final long DELAI_MS = 1400;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_splash);
        // Micro-animation discrète du logo : fondu + léger grossissement.
        ObjectAnimator alpha = ObjectAnimator.ofFloat(findViewById(R.id.splash_logo), "alpha", 0f, 1f);
        alpha.setDuration(700);
        alpha.start();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        }, DELAI_MS);
    }
}
