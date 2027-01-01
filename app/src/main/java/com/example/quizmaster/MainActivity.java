package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        String userName = getIntent().getStringExtra("USER_NAME");
        if (userName == null || userName.isEmpty()) {
            userName = "Utilisateur";
        }

        android.widget.TextView textGreeting = findViewById(R.id.text_greeting);
        textGreeting.setText(getString(R.string.dashboard_greeting, userName));

        int[] categoryIds = {
                R.id.button_category_general,
                R.id.button_category_science,
                R.id.button_category_history,
                R.id.button_category_geography,
                R.id.button_category_sport,
                R.id.button_category_arts
        };
        for (int id : categoryIds) {
            MaterialButton button = findViewById(id);
            button.setOnClickListener(v ->
                    Toast.makeText(this, button.getText() + " - bientôt disponible", Toast.LENGTH_SHORT).show()
            );
        }

        MaterialButton buttonStart = findViewById(R.id.button_start);
        buttonStart.setOnClickListener(v ->
                Toast.makeText(this, R.string.action_continue, Toast.LENGTH_SHORT).show()
        );

        android.widget.TextView textProfile = findViewById(R.id.text_profile);
        textProfile.setOnClickListener(v ->
                Toast.makeText(this, "Mon profil", Toast.LENGTH_SHORT).show()
        );

        android.widget.TextView textLogout = findViewById(R.id.text_logout);
        textLogout.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, WelcomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }
}