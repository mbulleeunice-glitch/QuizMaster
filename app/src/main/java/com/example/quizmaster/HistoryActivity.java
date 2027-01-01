package com.example.quizmaster;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quizmaster.adapter.HistoryAdapter;
import com.example.quizmaster.model.HistoryItem;
import com.example.quizmaster.util.EdgeToEdgeHelper;
import com.example.quizmaster.util.UiMockDataProvider;

import java.util.List;

/**
 * Écran d'historique des quiz complétés.
 */
public class HistoryActivity extends AppCompatActivity {

    private RecyclerView rvHistory;
    private ProgressBar pbLoading;
    private TextView tvEmptyState;
    private TextView tvErrorMessage;
    private HistoryAdapter historyAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.apply(this);
        setContentView(R.layout.activity_history);

        rvHistory = findViewById(R.id.rv_history);
        pbLoading = findViewById(R.id.pb_loading);
        tvEmptyState = findViewById(R.id.tv_empty_state);
        tvErrorMessage = findViewById(R.id.tv_error_message);

        historyAdapter = new HistoryAdapter();
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(historyAdapter);

        loadHistory();
    }

    private void loadHistory() {
        pbLoading.setVisibility(View.VISIBLE);
        tvErrorMessage.setVisibility(View.GONE);
        tvEmptyState.setVisibility(View.GONE);

        // TODO(API): Remplacer par l'appel GET /history (Retrofit).
        List<HistoryItem> items = UiMockDataProvider.getHistory();
        pbLoading.setVisibility(View.GONE);

        if (items.isEmpty()) {
            rvHistory.setVisibility(View.GONE);
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            rvHistory.setVisibility(View.VISIBLE);
            tvEmptyState.setVisibility(View.GONE);
            historyAdapter.submitList(items);
        }
    }
}
