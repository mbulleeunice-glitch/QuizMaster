package cm.supptic.quizmaster.model;

import java.util.List;

/** Les noms des champs suivent exactement le JSON du contrat d'API. */
public class Models {
    public static class RegisterRequest {
        final String email, password, full_name;
        public RegisterRequest(String e, String p, String n) { email = e; password = p; full_name = n; }
    }
    public static class LoginRequest {
        final String email, password;
        public LoginRequest(String e, String p) { email = e; password = p; }
    }
    public static class GenerateRequest {
        final String course_id;
        public GenerateRequest(String id) { course_id = id; }
    }
    public static class Answer {
        final String question_id, option_label;
        public Answer(String q, String o) { question_id = q; option_label = o; }
    }
    public static class SubmitRequest {
        final List<Answer> answers;
        public SubmitRequest(List<Answer> a) { answers = a; }
    }
    public static class Token { public String access_token; }
    public static class User { public String id, email, full_name; }
    public static class Course { public String id, title, file_type, created_at; }
    public static class CourseList { public int total; public List<Course> items; }
    public static class Option { public String label, content; }
    public static class Question { public String id, statement; public int position; public List<Option> options; }
    public static class Quiz { public String id, title, source; public List<Question> questions; }
    public static class Correction {
        public String question_id, correct_label, explanation, advice;
        public boolean is_correct;
    }
    public static class Result {
        public String attempt_id;
        public int score, total;
        public double percentage;
        public List<Correction> corrections;
    }
    public static class Attempt { public String quiz_id, title, submitted_at; public double percentage; }
    public static class Statistics {
        public int total_attempts;
        public double average_percentage, best_percentage;
        public List<Attempt> history;
    }
}
