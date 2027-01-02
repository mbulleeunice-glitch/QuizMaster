package cm.supptic.quizmaster.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import cm.supptic.quizmaster.R;

/** Résultats : score, total, pourcentage, corrections, explications et conseils. */
public class ResultsActivity extends AppCompatActivity {
    public static final String EXTRA_SCORE = "score";
    public static final String EXTRA_TOTAL = "total";
    public static final String EXTRA_PERCENTAGE = "percentage";
    public static final String EXTRA_CORRECTIONS = "corrections";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_results);
        int score = getIntent().getIntExtra(EXTRA_SCORE, 0);
        int total = getIntent().getIntExtra(EXTRA_TOTAL, 0);
        double percentage = getIntent().getDoubleExtra(EXTRA_PERCENTAGE, 0.0);
        ((CircleScoreView) findViewById(R.id.circle_score)).setPercentage(percentage);
        ((TextView) findViewById(R.id.score)).setText(
                "Score : " + score + " / " + total + " (" + String.format("%.0f%%", percentage) + ")");
        ((TextView) findViewById(R.id.corrections)).setText(
                getIntent().getStringExtra(EXTRA_CORRECTIONS));
        Button stats = findViewById(R.id.back_stats);
        stats.setOnClickListener(v -> {
            startActivity(new Intent(this, StatisticsActivity.class));
            finish();
        });
    }
}
