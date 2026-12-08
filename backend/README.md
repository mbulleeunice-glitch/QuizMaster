# QuizMaster — Backend FastAPI

Partie **MBULE MELLE UNISE — Coordination / Backend** (branche `feature/backend-api`).

Ce dossier contient le squelette du backend, l'authentification JWT et le socle
commun sur lequel les modules des autres membres viennent se greffer.

## 1. Tâches couvertes

| ID | Livrable | État |
|----|----------|------|
| MBU-01 | Environnement virtuel, FastAPI/Uvicorn, `/docs` accessible | ✔ |
| MBU-02 | Trois routes de test (GET, POST, paramètre d'URL) dans `app/exercices/` | ✔ |
| MBU-03 | Squelette `backend/`, configuration par variables d'environnement | ✔ |
| MBU-04 | `POST /auth/register`, `POST /auth/login`, JWT + bcrypt | ✔ |
| MBU-05 | Protection JWT, format d'erreur unique `{"detail", "code"}` | ✔ |
| MBU-06 | Points d'intégration prêts (routeurs protégés, `services/`) | squelette |

## 2. Structure

```
backend/
├── app/
│   ├── main.py                 Point d'entrée FastAPI (/docs, routeurs, erreurs)
│   ├── core/
│   │   ├── config.py           Réglages lus depuis .env / l'environnement
│   │   ├── security.py         bcrypt + création/vérification JWT
│   │   ├── deps.py             get_current_user (routes protégées)
│   │   └── errors.py           Format d'erreur normalisé + gestionnaires
│   ├── db/database.py          Engine, session, Base, get_db, init_db
│   ├── models/user.py          Table users (les 6 autres : EVINA)
│   ├── schemas/auth.py         Schémas Pydantic d'authentification
│   ├── routers/
│   │   ├── auth.py             register / login / me
│   │   ├── courses.py          squelette protégé (à compléter)
│   │   ├── quizzes.py          squelette protégé (à compléter)
│   │   └── statistics.py       squelette protégé (à compléter)
│   ├── exercices/              Routes de formation MBU-02
│   └── services/               Emplacement des services (extraction, IA, score)
├── tests/                      pytest — 22 tests verts
├── requirements.txt            Dépendances de production
├── requirements-dev.txt        + pytest / httpx
├── .env.example                Modèle de configuration (à copier en .env)
├── pytest.ini
└── demarrer_backend.bat        Lancement Windows en un clic
```

## 3. Installation (Windows)

```bat
cd C:\Users\<vous>\Desktop\QuizMaster\backend
python -m venv .venv
.venv\Scripts\python.exe -m pip install -r requirements-dev.txt
copy .env.example .env
```

Ouvrir `.env` et définir une vraie `SECRET_KEY` :

```bat
python -c "import secrets; print(secrets.token_urlsafe(48))"
```

## 4. Lancement

```bat
cd backend
.venv\Scripts\python.exe -m uvicorn app.main:app --reload --port 8000
```

ou double-cliquer `demarrer_backend.bat`.

- Swagger : http://127.0.0.1:8000/docs
- ReDoc : http://127.0.0.1:8000/redoc
- Santé : http://127.0.0.1:8000/health
- Depuis l'émulateur Android : `http://10.0.2.2:8000/api/v1`

Au premier démarrage, les tables manquantes sont créées automatiquement
(développement). En production, appliquer les migrations SQL d'EVINA.

## 5. Contrat d'authentification

Toutes les routes sont préfixées par `/api/v1`.

### `POST /api/v1/auth/register` → 201

```json
{ "email": "etudiant@supptic.cm", "password": "MotDePasse2026", "full_name": "Victoire Olama" }
```

Réponse :

```json
{ "id": "3f6a2c1e-...", "email": "etudiant@supptic.cm",
  "full_name": "Victoire Olama", "created_at": "2026-11-08T10:00:00" }
```

Erreurs : `409 EMAIL_ALREADY_EXISTS`, `422 VALIDATION_ERROR`.

### `POST /api/v1/auth/login` → 200

```json
{ "email": "etudiant@supptic.cm", "password": "MotDePasse2026" }
```

Réponse :

```json
{ "access_token": "eyJ...", "token_type": "bearer", "expires_in": 3600 }
```

Erreur : `401 INVALID_CREDENTIALS`.

### Route protégée

```
GET /api/v1/auth/me
Authorization: Bearer <access_token>
```

Sans jeton : `401 NOT_AUTHENTICATED`. Jeton expiré : `401 TOKEN_EXPIRED`.
Jeton invalide : `401 INVALID_TOKEN`.

### Format d'erreur unique

```json
{ "detail": "Un compte existe déjà avec cette adresse e-mail.",
  "code": "EMAIL_ALREADY_EXISTS" }
```

## 6. Tests

```bat
cd backend
.venv\Scripts\python.exe -m pytest
```

La suite utilise une base SQLite temporaire : elle ne touche pas à la base de
développement et ne nécessite pas PostgreSQL.

## 7. Intégration des autres modules

- **EVINA (EVI-03/04/05)** : ajouter les modèles dans `app/models/`, compléter
  `app/db/database.py` si besoin et fournir les migrations SQL/Alembic.
- **OLAMA (OLA-03/04/05/07)** : créer `services/extraction.py`,
  `services/ai_client.py`, `services/validation.py`, puis ajouter les routes
  dans `app/routers/quizzes.py` (déjà protégé par JWT).
- **NGWA / ESSAMBA** : consommer `/api/v1/auth/*` ; utiliser
  `http://10.0.2.2:8000/api/v1` depuis l'émulateur.
- **NDINGA** : importer les routes dans la collection Postman (`/docs` fournit
  le schéma OpenAPI complet).

> Le routeur `app/exercices/` est un livrable de formation : il peut être
> retiré de `main.py` en production.
