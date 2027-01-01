package com.example.quizmaster.model;

import java.io.Serializable;

/**
 * Modèle UI représentant une question QCM à 4 choix (A, B, C, D).
 */
public class QuizQuestion implements Serializable {

    private final String id;
    private final String statement;
    private final String optionA;
    private final String optionB;
    private final String optionC;
    private final String optionD;
    private final int correctIndex; // 0 = A, 1 = B, 2 = C, 3 = D
    private final String explanation;

    public QuizQuestion(
            String id,
            String statement,
            String optionA,
            String optionB,
            String optionC,
            String optionD,
            int correctIndex,
            String explanation
    ) {
        this.id = id;
        this.statement = statement;
        this.optionA = optionA;
        this.optionB = optionB;
        this.optionC = optionC;
        this.optionD = optionD;
        this.correctIndex = correctIndex;
        this.explanation = explanation;
    }

    public String getId() {
        return id;
    }

    public String getStatement() {
        return statement;
    }

    public String getOptionA() {
        return optionA;
    }

    public String getOptionB() {
        return optionB;
    }

    public String getOptionC() {
        return optionC;
    }

    public String getOptionD() {
        return optionD;
    }

    public int getCorrectIndex() {
        return correctIndex;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getOptionByIndex(int index) {
        switch (index) {
            case 0:
                return optionA;
            case 1:
                return optionB;
            case 2:
                return optionC;
            case 3:
                return optionD;
            default:
                return "";
        }
    }
}
