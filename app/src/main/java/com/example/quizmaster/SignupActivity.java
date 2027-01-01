package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;

public class SignupActivity extends AppCompatActivity {

    private TextInputLayout layoutFullname;
    private TextInputLayout layoutEmail;
    private TextInputLayout layoutPassword;
    private TextInputLayout layoutConfirmPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_signup);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        layoutFullname = findViewById(R.id.layout_fullname);
        layoutEmail = findViewById(R.id.layout_email);
        layoutPassword = findViewById(R.id.layout_password);
        layoutConfirmPassword = findViewById(R.id.layout_confirm_password);

        MaterialButton buttonSignup = findViewById(R.id.button_signup);
        buttonSignup.setOnClickListener(v -> attemptSignup());

        android.widget.TextView textLoginLink = findViewById(R.id.text_login_link);
        textLoginLink.setOnClickListener(v -> {
            Intent intent = new Intent(SignupActivity.this, LoginActivity.class);
            startActivity(intent);
        });
    }

    private void attemptSignup() {
        layoutFullname.setError(null);
        layoutEmail.setError(null);
        layoutPassword.setError(null);
        layoutConfirmPassword.setError(null);

        String fullname = safeText(layoutFullname);
        String email = safeText(layoutEmail);
        String password = safeText(layoutPassword);
        String confirmPassword = safeText(layoutConfirmPassword);

        boolean cancel = false;
        View focusView = null;

        if (confirmPassword.isEmpty() || !confirmPassword.equals(password)) {
            layoutConfirmPassword.setError(getString(R.string.error_passwords_do_not_match));
            focusView = layoutConfirmPassword;
            cancel = true;
        }

        if (password.isEmpty() || password.length() < 6) {
            layoutPassword.setError(getString(R.string.error_password_too_short));
            focusView = layoutPassword;
            cancel = true;
        }

        if (email.isEmpty()) {
            layoutEmail.setError(getString(R.string.error_required));
            focusView = layoutEmail;
            cancel = true;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            layoutEmail.setError(getString(R.string.error_invalid_email));
            focusView = layoutEmail;
            cancel = true;
        }

        if (fullname.isEmpty()) {
            layoutFullname.setError(getString(R.string.error_required));
            focusView = layoutFullname;
            cancel = true;
        }

        if (cancel) {
            if (focusView != null) {
                focusView.requestFocus();
            }
        } else {
            Toast.makeText(this, getString(R.string.action_continue), Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(SignupActivity.this, MainActivity.class);
            intent.putExtra("USER_NAME", fullname);
            startActivity(intent);
            finish();
        }
    }

    private String safeText(TextInputLayout layout) {
        if (layout == null) {
            return "";
        }
        android.widget.EditText edit = layout.getEditText();
        if (edit == null || edit.getText() == null) {
            return "";
        }
        return edit.getText().toString().trim();
    }
}