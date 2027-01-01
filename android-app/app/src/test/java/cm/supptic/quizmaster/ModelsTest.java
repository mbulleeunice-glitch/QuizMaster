package cm.supptic.quizmaster;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import cm.supptic.quizmaster.model.Models;
import org.junit.Test;

/** Parsing des DTO échangés avec le backend (contrat d'API). */
public class ModelsTest {

    @Test public void parseQuizWithoutCorrectAnswer() {
        String json = "{\"id\":\"q1\",\"title\":\"Quiz\",\"source\":\"ai\",\"questions\":["
                + "{\"id\":\"1\",\"position\":1,\"statement\":\"?\","
                + "\"options\":[{\"label\":\"A\",\"content\":\"a\"},{\"label\":\"B\",\"content\":\"b\"}]}]}";
        Models.Quiz quiz = new Gson().fromJson(json, Models.Quiz.class);
        assertEquals(1, quiz.questions.size());
        assertEquals("A", quiz.questions.get(0).options.get(0).label);
        assertEquals("ai", quiz.source);
    }

    @Test public void parseCorrectionAdviceOnlyWhenWrong() {
        String json = "["
                + "{\"question_id\":\"1\",\"correct_label\":\"B\",\"is_correct\":true,"
                + "\"explanation\":\"ok\",\"advice\":null},"
                + "{\"question_id\":\"2\",\"correct_label\":\"A\",\"is_correct\":false,"
                + "\"explanation\":\"non\",\"advice\":\"Relisez ce point du cours.\"}]";
        Models.Correction[] corrections =
                new Gson().fromJson(json, Models.Correction[].class);
        assertNull(corrections[0].advice);
        assertEquals("Relisez ce point du cours.", corrections[1].advice);
        assertTrue(corrections[0].is_correct);
    }

    @Test public void parseStatistics() {
        String json = "{\"total_attempts\":2,\"average_percentage\":70.0,"
                + "\"best_percentage\":80.0,\"history\":[{\"quiz_id\":\"q\","
                + "\"title\":\"Quiz\",\"percentage\":80.0,\"submitted_at\":\"2027-01-01\"}]}";
        Models.Statistics stats = new Gson().fromJson(json, Models.Statistics.class);
        assertEquals(2, stats.total_attempts);
        assertEquals(1, stats.history.size());
    }
}
