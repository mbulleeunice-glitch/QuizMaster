# QuizMaster — Backend FastAPI

API REST du projet QuizMaster (SUP'PTIC, groupe 8) : authentification JWT,
import de cours (PDF/DOCX/Markdown), génération de QCM par IA (Gemini, ou
Groq en alternatif, ou quiz de secours), correction et statistiques.
Contrat d'API : `../documentation/contrats_api.md`.

## Installation et lancement (local)

```bat
cd backend
python -m venv .venv
.venv\Scripts\python.exe -m pip install -r requirements-dev.txt
copy .env.example .env
```

Renseigner dans `.env` une vraie `SECRET_KEY` (jamais versionnée) :

```bat
python -c "import secrets; print(secrets.token_urlsafe(48))"
```

Modes IA (`AI_PROVIDER`) :

- `mock` — aucun appel réseau, questions de test (tests et développement) ;
- `gemini` — `GEMINI_API_KEY` + `GEMINI_MODEL=gemini-3.5-flash-lite` ;
- `groq` — `GROQ_API_KEY` + `GROQ_MODEL=openai/gpt-oss-20b` (httpx, API
  compatible OpenAI, aucun SDK supplémentaire).

En cas d'échec de l'IA, le quiz de secours (`app/fallback/quiz_secours.json`)
prend automatiquement le relais : l'étudiant n'est jamais bloqué.

```bat
.venv\Scripts\python.exe -m uvicorn app.main:app --reload --port 8000
```

Swagger : http://127.0.0.1:8000/docs — Santé : `/health`.
Depuis l'émulateur Android : `http://10.0.2.2:8000`.

## Base de données

- SQLite en local par défaut (tables créées au démarrage) ;
- PostgreSQL en production : renseigner `DATABASE_URL`
  (`postgresql://…` est converti automatiquement en `postgresql+psycopg://`),
  puis `alembic upgrade head`. Script de création généré :
  `../database/creation_postgresql.sql` (voir
  `../documentation/base_de_donnees.md`).

## Tests

```bat
cd backend
python -m pytest -q
```

Les tests n'appellent jamais Gemini ni Groq (`AI_PROVIDER=mock`) et utilisent
une base SQLite temporaire.

## Variables d'environnement

Voir `.env.example` (valeurs factices) : `DATABASE_URL`, `SECRET_KEY`,
`AI_PROVIDER`, `GEMINI_API_KEY`, `GEMINI_MODEL`, `GROQ_API_KEY`,
`GROQ_MODEL`, `AI_TIMEOUT_SECONDS`, `CORS_ORIGINS`, limites d'import.

## Déploiement

Render (plan gratuit) + Neon : blueprint `render.yaml`, variables à saisir
dans le tableau de bord Render (secrets en `sync: false`). Procédure
complète : `../documentation/deploiement.md`.
