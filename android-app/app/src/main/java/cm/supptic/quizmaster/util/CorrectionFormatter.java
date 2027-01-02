package cm.supptic.quizmaster.util;

import cm.supptic.quizmaster.model.Models;
import java.util.List;

/** Texte de la correction : question, réponse choisie, bonne réponse, conseil. */
public final class CorrectionFormatter {
    private CorrectionFormatter() {
    }

    /** {@code flatOptions} : 4 entrées « LABEL|contenu » par question. */
    public static String format(List<Models.Correction> corrections, List<String> questionIds,
                                List<String> statements, List<String> flatOptions, String[] chosen) {
        StringBuilder text = new StringBuilder();
        for (Models.Correction correction : corrections) {
            int index = questionIds.indexOf(correction.question_id);
            if (index < 0) continue;
            if (text.length() > 0) text.append("\n\n");
            text.append(index + 1).append(". ").append(statements.get(index)).append('\n');
            if (correction.is_correct) {
                text.append("✔ Bonne réponse : ");
            } else {
                text.append("✘ Votre réponse : ")
                        .append(option(flatOptions, index, chosen[index])).append('\n')
                        .append("Bonne réponse : ");
            }
            text.append(option(flatOptions, index, correction.correct_label)).append('\n');
            text.append(correction.explanation);
            if (!correction.is_correct && correction.advice != null && !correction.advice.isEmpty()) {
                text.append("\nConseil : ").append(correction.advice);
            }
        }
        return text.toString();
    }

    private static String option(List<String> flatOptions, int question, String label) {
        for (int i = question * 4; i < question * 4 + 4 && i < flatOptions.size(); i++) {
            String entry = flatOptions.get(i);
            if (entry.startsWith(label + "|")) return label + ". " + entry.substring(2);
        }
        return label;
    }
}
