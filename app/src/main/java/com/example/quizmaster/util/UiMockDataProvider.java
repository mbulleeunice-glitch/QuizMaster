package com.example.quizmaster.util;

import com.example.quizmaster.model.CorrectionItem;
import com.example.quizmaster.model.CourseItem;
import com.example.quizmaster.model.HistoryItem;
import com.example.quizmaster.model.QuizQuestion;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Fournisseur de données locales temporaires pour tester le parcours UI complet
 * en attendant le branchement des endpoints REST backend (Retrofit).
 *
 * TODO(API): Remplacer les appels à cette classe par les appels réseau du backend.
 */
public final class UiMockDataProvider {

    private static final List<CourseItem> COURSES = new ArrayList<>();
    private static final List<HistoryItem> HISTORY = new ArrayList<>();
    private static List<CorrectionItem> lastCorrections = new ArrayList<>();

    static {
        COURSES.add(new CourseItem(
                "course-1",
                "Introduction aux bases de données relationnelles",
                "PDF",
                "Importé le 15/03/2026"
        ));
        COURSES.add(new CourseItem(
                "course-2",
                "Programmation orientée objet en Java",
                "DOCX",
                "Importé le 18/03/2026"
        ));
        COURSES.add(new CourseItem(
                "course-3",
                "Architecture mobile Android & XML",
                "MD",
                "Importé le 20/03/2026"
        ));

        HISTORY.add(new HistoryItem(
                "attempt-1",
                "Introduction aux bases de données relationnelles",
                80,
                "Soumis le 18/03/2026 à 14:30"
        ));
        HISTORY.add(new HistoryItem(
                "attempt-2",
                "Programmation orientée objet en Java",
                60,
                "Soumis le 19/03/2026 à 10:15"
        ));
    }

    private UiMockDataProvider() {
    }

    public static List<CourseItem> getCourses() {
        return new ArrayList<>(COURSES);
    }

    public static void addCourse(String title, String fileType) {
        String date = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(new Date());
        String id = "course-" + (COURSES.size() + 1);
        COURSES.add(0, new CourseItem(id, title, fileType.toUpperCase(Locale.ROOT), "Importé le " + date));
    }

    public static List<QuizQuestion> getSampleQuestionsForCourse(String courseTitle) {
        List<QuizQuestion> questions = new ArrayList<>();
        questions.add(new QuizQuestion(
                "q1",
                "Dans le cours « " + courseTitle + " », quel est l'objectif principal d'une structuration claire des concepts ?",
                "Faciliter la compréhension et la mémorisation",
                "Augmenter la taille des documents",
                "Supprimer les définitions clés",
                "Rendre les révisions plus lentes",
                0,
                "Une structuration claire permet d'identifier rapidement les notions essentielles et améliore la rétention."
        ));
        questions.add(new QuizQuestion(
                "q2",
                "Quelle bonne pratique est recommandée lors de l'analyse d'un support de cours universitaire ?",
                "Ignorer les exemples pratiques",
                "Synthétiser les définitions et relier les concepts entre eux",
                "Lire uniquement la dernière page",
                "Apprendre les numéros de pages par cœur",
                1,
                "Synthétiser les idées majeures et faire des liens entre les chapitres renforce l'apprentissage actif."
        ));
        questions.add(new QuizQuestion(
                "q3",
                "Pourquoi les quiz à choix multiples avec correction expliquée sont-ils efficaces ?",
                "Ils remplacent totalement le cours",
                "Ils évitent de lire les questions",
                "Ils permettent de tester ses acquis et de comprendre ses erreurs immédiatement",
                "Ils ne nécessitent aucune réflexion",
                2,
                "Le retour immédiat (feedback) accompagné d'une explication pédagogique corrige rapidement les malentendus."
        ));
        questions.add(new QuizQuestion(
                "q4",
                "Quel format de document fait partie des fichiers acceptés par QuizMaster ?",
                "Fichier audio MP3",
                "Archive exécutable EXE",
                "Vidéo MP4",
                "Document PDF, DOCX ou Markdown (.md)",
                3,
                "QuizMaster accepte les documents textuels PDF, DOCX et Markdown (.md) jusqu'à 5 Mo."
        ));
        questions.add(new QuizQuestion(
                "q5",
                "Que permet de suivre l'écran Statistiques de QuizMaster ?",
                "Le nombre de tentatives, le score moyen et le meilleur score",
                "La météo locale",
                "La luminosité de l'écran",
                "La liste des contacts du téléphone",
                0,
                "Les statistiques regroupent le total de tentatives, le score moyen et le meilleur score pour suivre votre progression."
        ));
        return questions;
    }

    public static void saveQuizAttempt(String courseTitle, int percentage, List<CorrectionItem> corrections) {
        String date = new SimpleDateFormat("dd/MM/yyyy 'à' HH:mm", Locale.FRANCE).format(new Date());
        String id = "attempt-" + (HISTORY.size() + 1);
        HISTORY.add(0, new HistoryItem(id, courseTitle, percentage, "Soumis le " + date));
        lastCorrections = new ArrayList<>(corrections);
    }

    public static List<CorrectionItem> getLastCorrections() {
        return new ArrayList<>(lastCorrections);
    }

    public static List<HistoryItem> getHistory() {
        return new ArrayList<>(HISTORY);
    }

    public static int getTotalAttempts() {
        return HISTORY.size();
    }

    public static int getAveragePercentage() {
        if (HISTORY.isEmpty()) {
            return 0;
        }
        int sum = 0;
        for (HistoryItem item : HISTORY) {
            sum += item.getPercentage();
        }
        return Math.round((float) sum / HISTORY.size());
    }

    public static int getBestPercentage() {
        int best = 0;
        for (HistoryItem item : HISTORY) {
            if (item.getPercentage() > best) {
                best = item.getPercentage();
            }
        }
        return best;
    }
}
