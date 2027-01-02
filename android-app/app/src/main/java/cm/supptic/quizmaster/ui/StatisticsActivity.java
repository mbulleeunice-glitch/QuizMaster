package cm.supptic.quizmaster.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;
import cm.supptic.quizmaster.R;
import cm.supptic.quizmaster.model.Models;
import cm.supptic.quizmaster.network.ApiClient;
import cm.supptic.quizmaster.util.ApiCallback;
import cm.supptic.quizmaster.util.BottomNav;
import cm.supptic.quizmaster.util.LocalCache;
import retrofit2.Call;

/** Historique et statistiques (GET /statistics), avec cache local hors connexion. */
public class StatisticsActivity extends AppCompatActivity {
    private TextView summary;
    private TextView cacheNotice;
    private ArrayAdapter<Models.Attempt> adapter;
    private LocalCache cache;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_statistics);
        summary = findViewById(R.id.summary);
        cacheNotice = findViewById(R.id.cache_notice);
        cache = new LocalCache(this);
        adapter = new ArrayAdapter<Models.Attempt>(this, R.layout.item_history, new ArrayList<>()) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                View row = convertView != null ? convertView
                        : getLayoutInflater().inflate(R.layout.item_history, parent, false);
                Models.Attempt attempt = getItem(position);
                ((TextView) row.findViewById(R.id.history_title)).setText(attempt.title);
                String date = attempt.submitted_at != null && attempt.submitted_at.length() >= 10
                        ? attempt.submitted_at.substring(0, 10) : "";
                ((TextView) row.findViewById(R.id.history_meta)).setText(date);
                TextView scoreView = row.findViewById(R.id.history_score);
                scoreView.setText(String.format("%.0f%%", attempt.percentage));
                scoreView.setTextColor(getContext().getColor(
                        attempt.percentage >= 50 ? R.color.qm_success : R.color.qm_warning));
                return row;
            }
        };
        ((ListView) findViewById(R.id.history)).setAdapter(adapter);
        findViewById(R.id.retry).setOnClickListener(v -> load());
        BottomNav.bind(this, "stats");
        load();
    }

    private void load() {
        cacheNotice.setVisibility(View.GONE);
        ApiClient.get(this).statistics().enqueue(new ApiCallback<Models.Statistics>(this) {
            @Override public void onSuccess(Models.Statistics stats) {
                cache.saveStatistics(stats.total_attempts, stats.average_percentage,
                        stats.best_percentage, stats.history);
                display(stats.total_attempts, stats.average_percentage,
                        stats.best_percentage, stats.history);
            }
            @Override public void onFailure(Call<Models.Statistics> call, Throwable t) {
                // Hors connexion : dernier relevé mis en cache, signalé clairement.
                double[] cached = cache.loadStatisticsSummary();
                if (cached != null) {
                    cacheNotice.setVisibility(View.VISIBLE);
                    display((int) cached[0], cached[1], cached[2], cache.loadHistory());
                } else {
                    summary.setText("Statistiques indisponibles : vérifiez le réseau, puis réessayez.");
                }
            }
        });
    }

    private void display(int totalAttempts, double average, double best,
                         List<Models.Attempt> history) {
        summary.setText("Tentatives : " + totalAttempts
                + "\nMoyenne : " + String.format("%.0f%%", average)
                + "\nMeilleur score : " + String.format("%.0f%%", best));
        adapter.clear();
        if (history != null) {
            for (Models.Attempt attempt : history) {
                adapter.add(attempt);
            }
        }
        adapter.notifyDataSetChanged();
        findViewById(R.id.empty_history).setVisibility(
                history == null || history.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
