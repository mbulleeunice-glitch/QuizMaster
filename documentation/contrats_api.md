# Contrats d'API — QuizMaster v1

**Responsable : MBULE MELLE UNISE (RACI « Contrats API » : A/R)**
Version 1.0 — à valider en réunion de conception (J6).

## 1. Conventions générales

| Élément | Valeur |
|---------|--------|
| Préfixe | `/api/v1` |
| Format | JSON (`application/json`), sauf upload : `multipart/form-data` |
| Authentification | `Authorization: Bearer <access_token>` (sauf inscription et connexion) |
| Jeton | JWT HS256, durée 60 minutes |
| Hôte local | `http://127.0.0.1:8000` — émulateur Android : `http://10.0.2.2:8000` |
| Documentation | Swagger `/docs`, ReDoc `/redoc`, OpenAPI `/openapi.json` |

### Format d'erreur unique

Toute erreur renvoie exactement :

```json
{ "detail": "Message compréhensible par l'utilisateur.", "code": "CODE_ERREUR" }
```

Les détails techniques (traceback, SQL) restent dans les journaux serveur.

### Codes métier utilisés

| Code | HTTP | Signification |
|------|------|---------------|
| `VALIDATION_ERROR` | 422 | Corps de requête invalide |
| `NOT_AUTHENTICATED` | 401 | Jeton absent |
| `INVALID_TOKEN` | 401 | Jeton malformé ou mal signé |
| `TOKEN_EXPIRED` | 401 | Jeton expiré |
| `INVALID_CREDENTIALS` | 401 | E-mail ou mot de passe incorrect |
| `EMAIL_ALREADY_EXISTS` | 409 | Compte déjà créé avec cet e-mail |
| `NOT_FOUND` | 404 | Ressource inexistante ou n'appartenant pas à l'utilisateur |
| `FILE_TOO_LARGE` | 413 | Fichier > 5 Mo |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | Format différent de pdf/docx/md |
| `BAD_REQUEST` | 400 | Soumission invalide (nombre de réponses, doublon, option inconnue) — route `submit` uniquement |
| `ALREADY_SUBMITTED` | 409 | Quiz déjà soumis |
| `INTERNAL_ERROR` | 500 | Erreur serveur inattendue |

## 2. Vue d'ensemble des routes

| Méthode | URL | Auth | Description | Codes |
|---------|-----|------|-------------|-------|
| POST | `/auth/register` | Non | Créer un compte | 201, 409, 422 |
| POST | `/auth/login` | Non | Obtenir un jeton JWT | 200, 401, 422 |
| GET | `/auth/me` | Oui | Profil de l'utilisateur connecté | 200, 401 |
| POST | `/courses/upload` | Oui | Importer un cours | 201, 401, 413, 415, 422 |
| GET | `/courses` | Oui | Lister ses cours | 200, 401 |
| POST | `/quizzes/generate` | Oui | Générer un quiz (5 questions) | 201, 401, 404, 500 |
| GET | `/quizzes/{id}` | Oui | Récupérer un quiz sans les réponses | 200, 401, 404 |
| POST | `/quizzes/{id}/submit` | Oui | Soumettre et obtenir la correction | 200, 400, 401, 404, 409 |
| GET | `/statistics` | Oui | Historique et statistiques | 200, 401 |

> État d'implémentation (partie MBULE) : authentification terminée ; les
> routeurs `courses`, `quizzes` et `statistics` sont créés et protégés, leurs
> endpoints sont à compléter par les modules EVINA/OLAMA (MBU-06).

## 3. Authentification

### `POST /api/v1/auth/register` → 201

Requête :

```json
{
  "email": "etudiant@supptic.cm",
  "password": "MotDePasse2026",
  "full_name": "Victoire Olama"
}
```

Contraintes : e-mail valide et unique (comparaison insensible à la casse),
mot de passe de 8 à 72 octets, nom complet de 2 à 120 caractères.

Réponse :

```json
{
  "id": "3f6a2c1e-0b7d-4a8e-9c2f-1d5e7a9b0c11",
  "email": "etudiant@supptic.cm",
  "full_name": "Victoire Olama",
  "created_at": "2026-11-08T10:00:00"
}
```

Erreurs : `409 EMAIL_ALREADY_EXISTS`, `422 VALIDATION_ERROR`.

### `POST /api/v1/auth/login` → 200

Requête :

```json
{ "email": "etudiant@supptic.cm", "password": "MotDePasse2026" }
```

Réponse :

```json
{ "access_token": "eyJhbGciOiJIUzI1NiIs...", "token_type": "bearer", "expires_in": 3600 }
```

Erreur : `401 INVALID_CREDENTIALS` (message identique pour e-mail inconnu et
mauvais mot de passe).

### `GET /api/v1/auth/me` → 200

En-tête : `Authorization: Bearer <access_token>`. Réponse : même objet que
`register`. Erreurs : `401 NOT_AUTHENTICATED`, `INVALID_TOKEN`, `TOKEN_EXPIRED`.

## 4. Cours

### `POST /api/v1/courses/upload` → 201

`multipart/form-data` : `file` (PDF, DOCX ou Markdown, 5 Mo max), `title` (texte).

```json
{
  "id": "a1b2c3d4-...",
  "title": "Chimie organique L2",
  "file_type": "pdf",
  "char_count": 18450,
  "created_at": "2026-11-09T09:12:00"
}
```

Erreurs : `413 FILE_TOO_LARGE`, `415 UNSUPPORTED_MEDIA_TYPE`,
`422 VALIDATION_ERROR` (aucun texte exploitable).

### `GET /api/v1/courses` → 200

```json
{
  "total": 1,
  "items": [
    {
      "id": "a1b2c3d4-...",
      "title": "Chimie organique L2",
      "file_type": "pdf",
      "created_at": "2026-11-09T09:12:00"
    }
  ]
}
```

Seuls les cours de l'utilisateur connecté sont renvoyés.

## 5. Quiz

### `POST /api/v1/quizzes/generate` → 201

```json
{ "course_id": "a1b2c3d4-..." }
```

Réponse (le champ `source` vaut `ai` ou `fallback`) :

```json
{
  "id": "7e8f9a0b-...",
  "title": "Quiz : Chimie organique L2",
  "source": "ai",
  "questions": [
    {
      "id": "q-1",
      "position": 1,
      "statement": "Quel est le groupe fonctionnel de l'alcool ?",
      "options": [
        { "label": "A", "content": "Carbonyle" },
        { "label": "B", "content": "Hydroxyle" },
        { "label": "C", "content": "Amine" },
        { "label": "D", "content": "Ester" }
      ]
    }
  ]
}
```

Exactement cinq questions, **sans indication de bonne réponse**.
Erreurs : `404 NOT_FOUND` (cours inconnu ou appartenant à un autre utilisateur).

### `GET /api/v1/quizzes/{id}` → 200

Même format que la génération. `404 NOT_FOUND` si le quiz n'appartient pas à
l'utilisateur connecté.

### `POST /api/v1/quizzes/{id}/submit` → 200

```json
{
  "answers": [
    { "question_id": "q-1", "option_label": "B" },
    { "question_id": "q-2", "option_label": "D" }
  ]
}
```

Réponse :

```json
{
  "attempt_id": "c9d8e7f6-...",
  "score": 4,
  "total": 5,
  "percentage": 80.00,
  "corrections": [
    {
      "question_id": "q-1",
      "correct_label": "B",
      "is_correct": true,
      "explanation": "L'alcool est caractérisé par le groupe hydroxyle -OH.",
      "advice": null
    }
  ]
}
```

Chaque correction contient `advice` : le conseil de révision (une phrase,
300 caractères maximum) **uniquement pour les questions fausses**, et `null`
pour les questions réussies.

Erreurs : `400 BAD_REQUEST` si le nombre de réponses est différent de cinq
(ou réponse en double, question ou option inconnue),
`409 ALREADY_SUBMITTED` si le quiz a déjà été soumis.

## 6. Statistiques

### `GET /api/v1/statistics` → 200

```json
{
  "total_attempts": 3,
  "average_percentage": 72.00,
  "best_percentage": 80.00,
  "history": [
    {
      "quiz_id": "7e8f9a0b-...",
      "title": "Quiz : Chimie organique L2",
      "percentage": 80.00,
      "submitted_at": "2026-11-10T18:30:00"
    }
  ]
}
```

## 7. Règles transverses

- Chaque ressource (cours, quiz, tentative) est vérifiée comme appartenant à
  l'utilisateur connecté ; sinon `404`.
- Aucune bonne réponse n'est exposée avant la soumission.
- Les clés d'IA ne transitent jamais vers Android.
- Les dates sont au format ISO 8601.
- Les identifiants sont des UUID version 4.
