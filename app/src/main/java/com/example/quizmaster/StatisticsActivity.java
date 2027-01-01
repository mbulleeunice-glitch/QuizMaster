package com.example.quizmaster;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.quizmaster.util.EdgeToEdgeHelper;
import com.example.quizmaster.util.UiMockDataProvider;

import java.util.Locale;

/**
 * Écran de statistiques globales de l'utilisateur.
 * Affiche le total de tentatives, le score moyen et le meilleur score.
 */
public class StatisticsActivity extends AppCompatActivity {

    private TextView tvTotalAttempts;
    private TextView tvAveragePercentage;
    private TextView tvBestPercentage;
    private ProgressBar pbLoading;
    private TextView tvErrorMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_statistics);

        tvTotalAttempts = findViewById(R.id.tv_total_attempts);
        tvAveragePercentage = findViewById(R.id.tv_average_percentage);
        tvBestPercentage = findViewById(R.id.tv_best_percentage);
        pbLoading = findViewById(R.id.pb_loading);
        tvErrorMessage = findViewById(R.id.tv_error_message);
        Button btnBackHome = findViewById(R.id.btn_back_home);

        btnBackHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        loadStatistics();
    }

    private void loadStatistics() {
        pbLoading.setVisibility(View.VISIBLE);
        tvErrorMessage.setVisibility(View.GONE);

        // TODO(API): Remplacer par l'appel GET /statistics (Retrofit).
        int totalAttempts = UiMockDataProvider.getTotalAttempts();
        int averagePercentage = UiMockDataProvider.getAveragePercentage();
        int bestPercentage = UiMockDataProvider.getBestPercentage();

        pbLoading.setVisibility(View.GONE);
        tvTotalAttempts.setText(String.valueOf(totalAttempts));
        tvAveragePercentage.setText(String.format(Locale.FRANCE, "%d %%", averagePercentage));
        tvBestPercentage.setText(String.format(Locale.FRANCE, "%d %%", bestPercentage));
    }
}
