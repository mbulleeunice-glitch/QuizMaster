package com.example.quizmaster.model;

import java.io.Serializable;

/**
 * Modèle UI représentant une tentative de quiz dans l'historique.
 */
public class HistoryItem implements Serializable {

    private final String id;
    private final String quizTitle;
    private final int percentage;
    private final String submittedAt;

    public HistoryItem(String id, String quizTitle, int percentage, String submittedAt) {
        this.id = id;
        this.quizTitle = quizTitle;
        this.percentage = percentage;
        this.submittedAt = submittedAt;
    }

    public String getId() {
        return id;
    }

    public String getQuizTitle() {
        return quizTitle;
    }

    public int getPercentage() {
        return percentage;
    }

    public String getSubmittedAt() {
        return submittedAt;
    }
}
