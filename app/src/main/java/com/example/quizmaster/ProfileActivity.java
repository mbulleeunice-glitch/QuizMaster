package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.quizmaster.util.EdgeToEdgeHelper;
import com.example.quizmaster.util.SessionManager;

/**
 * Écran de profil utilisateur.
 * Affiche le nom complet, l'adresse e-mail et permet la déconnexion.
 */
public class ProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_profile);

        SessionManager sessionManager = new SessionManager(this);

        TextView tvProfileName = findViewById(R.id.tv_profile_name);
        TextView tvProfileEmail = findViewById(R.id.tv_profile_email);
        Button btnLogout = findViewById(R.id.btn_logout);

        // TODO(API): Optionnellement rafraîchir le profil via GET /auth/me.
        tvProfileName.setText(sessionManager.getFullName());
        tvProfileEmail.setText(sessionManager.getEmail());

        btnLogout.setOnClickListener(v -> {
            sessionManager.clearSession();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
