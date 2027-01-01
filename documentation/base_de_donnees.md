# Base de données — QuizMaster

**Responsable : EVINA (EVI-03, EVI-04, EVI-05)**

Cible : PostgreSQL. SQLite est utilisé pour le développement local et les tests.
Les modèles sont dans `backend/app/models/`, les migrations dans
`backend/migrations/`.

## Schéma

```mermaid
erDiagram
    users ||--o{ courses : importe
    users ||--o{ quizzes : possede
    users ||--o{ attempts : effectue
    courses ||--o{ quizzes : genere
    quizzes ||--|{ questions : contient
    questions ||--|{ options : propose
    quizzes ||--o| attempts : "soumis une fois"
    attempts ||--|{ answers : contient
    questions ||--o{ answers : concerne
    options ||--o{ answers : choisie

    users {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        timestamptz created_at
    }
    courses {
        uuid id PK
        uuid user_id FK
        varchar title
        varchar original_filename
        varchar file_type
        text extracted_text
        int char_count
        timestamptz created_at
    }
    quizzes {
        uuid id PK
        uuid user_id FK
        uuid course_id FK
        varchar title
        varchar source
        timestamptz created_at
    }
    questions {
        uuid id PK
        uuid quiz_id FK
        int position
        text statement
        text explanation
        text advice
    }
    options {
        uuid id PK
        uuid question_id FK
        varchar label
        text content
        boolean is_correct
    }
    attempts {
        uuid id PK
        uuid user_id FK
        uuid quiz_id FK
        int score
        int total
        numeric percentage
        timestamptz submitted_at
    }
    answers {
        uuid id PK
        uuid attempt_id FK
        uuid question_id FK
        uuid option_id FK
        boolean is_correct
    }
```

## Règles garanties par la base

| Règle | Contrainte |
|-------|------------|
| Un e-mail par compte | `ix_users_email` (unique) |
| Formats `pdf`, `docx`, `md` uniquement | `ck_courses_file_type` |
| Source `ai` ou `fallback` | `ck_quizzes_source` |
| Positions de 1 à 5, sans doublon dans un quiz | `ck_questions_position`, `uq_questions_quiz_position` |
| Options A à D, sans doublon dans une question | `ck_options_label`, `uq_options_question_label` |
| Au plus une bonne réponse par question | `uq_options_one_correct` (index partiel) |
| Un quiz soumis une seule fois | `uq_attempts_quiz` |
| Score compris entre 0 et le total | `ck_attempts_score` |
| Une réponse par question et par tentative | `uq_answers_attempt_question` |

La base ne vérifie pas qu'un quiz a exactement cinq questions, ni que l'option
choisie appartient à la question : ces contrôles reviennent au service qui
enregistre le quiz ou la soumission.

## Choix de conception

- Supprimer un utilisateur supprime ses cours, ses quiz et ses tentatives
  (`ON DELETE CASCADE`).
- `extracted_text` est limité à `MAX_TEXT_CHARS`, la taille envoyée à l'IA.
  `char_count` garde la longueur du document complet.
- Le fichier importé n'est pas conservé, seulement son texte.
- `questions.advice` (migration `0002`) : conseil de révision par question,
  valeur par défaut vide pour les anciennes lignes.

## Script de création PostgreSQL et rejeu

`database/creation_postgresql.sql` est généré depuis les migrations :

```bash
cd backend
DATABASE_URL=postgresql://quizmaster:motdepasse@localhost:5432/quizmaster_dev \
  alembic upgrade head --sql > ../database/creation_postgresql.sql
```

Rejeu sur une base vide (la commande de production reste
`alembic upgrade head`, qui laisse la table `alembic_version` à jour) :

```bash
psql "$DATABASE_URL" -v ON_ERROR_STOP=1 -f database/creation_postgresql.sql
```

Vérifié le 2027-01-01 sur un conteneur PostgreSQL 16 local (Docker) :
rejeu du script sans erreur (8 tables, `questions.advice` présent,
`alembic_version` à `0002`), et `alembic upgrade head` en ligne sur une
seconde base vide aboutit également à `0002`. Sur SQLite,
`tests/test_migrations.py` passe.
