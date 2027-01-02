package cm.supptic.quizmaster.util;

import static org.junit.Assert.assertEquals;

import cm.supptic.quizmaster.model.Models;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class CorrectionFormatterTest {
    private static Models.Correction correction(String id, String label, boolean ok, String advice) {
        Models.Correction c = new Models.Correction();
        c.question_id = id;
        c.correct_label = label;
        c.is_correct = ok;
        c.explanation = "Explication " + id;
        c.advice = advice;
        return c;
    }

    @Test public void afficheQuestionReponseChoisieEtConseil() {
        List<String> options = Arrays.asList("A|UDP", "B|TCP", "C|ICMP", "D|ARP",
                "A|16", "B|32", "C|64", "D|a|b");
        String text = CorrectionFormatter.format(
                Arrays.asList(correction("q1", "B", true, null), correction("q2", "D", false, "Relire")),
                Arrays.asList("q1", "q2"), Arrays.asList("Transport ?", "Bits ?"),
                options, new String[]{"B", "A"});
        assertEquals("1. Transport ?\n✔ Bonne réponse : B. TCP\nExplication q1\n\n"
                + "2. Bits ?\n✘ Votre réponse : A. 16\nBonne réponse : D. a|b\nExplication q2\n"
                + "Conseil : Relire", text);
    }
}
