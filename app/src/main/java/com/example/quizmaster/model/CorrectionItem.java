package com.example.quizmaster.model;

import java.io.Serializable;

/**
 * Modèle UI représentant la correction détaillée d'une question après soumission.
 */
public class CorrectionItem implements Serializable {

    private final String statement;
    private final boolean correct;
    private final String correctAnswer;
    private final String explanation;

    public CorrectionItem(String statement, boolean correct, String correctAnswer, String explanation) {
        this.statement = statement;
        this.correct = correct;
        this.correctAnswer = correctAnswer;
        this.explanation = explanation;
    }

    public String getStatement() {
        return statement;
    }

    public boolean isCorrect() {
        return correct;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public String getExplanation() {
        return explanation;
    }
}
