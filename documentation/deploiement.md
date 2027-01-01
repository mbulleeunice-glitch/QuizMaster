# Déploiement — QuizMaster (Render + Neon)

Aucun compte (Render, Neon, GitHub, Google AI Studio) n'est accessible à
l'agent de finalisation : les étapes ci-dessous sont à exécuter par un humain,
dans l'ordre. Aucune clé ne doit jamais être écrite dans le dépôt.

## 1. PostgreSQL sur Neon (gratuit)

1. Créer un projet sur <https://neon.tech>, base PostgreSQL 16 ou 17.
2. Copier la chaîne de connexion affichée, par exemple
   `postgresql://utilisateur:motdepasse@ep-xxx.aws-…/neondb?sslmode=require`.
3. Le backend convertit automatiquement `postgresql://` en
   `postgresql+psycopg://` (pilote psycopg) dans `app/core/config.py` ;
   la conversion est couverte par `tests/test_config.py`.
4. Schéma : soit `alembic upgrade head` (recommandé, via la commande de
   démarrage Render), soit le rejeu de `database/creation_postgresql.sql`
   (voir `documentation/base_de_donnees.md`).

## 2. Service web sur Render (gratuit)

1. Pousser la branche `feature/finalisation-groupe8` sur GitHub (validation
   humaine requise, voir le rapport de finalisation).
2. Sur Render : *New → Web Service*, choisir le dépôt, ou *New → Blueprint*
   avec `backend/render.yaml`. Racine du service : `backend/`.
   - Build : `pip install -r requirements.txt`
   - Start : `alembic upgrade head && uvicorn app.main:app --host 0.0.0.0 --port $PORT`
3. Variables d'environnement à saisir dans le tableau de bord Render
   (jamais dans le dépôt ; `backend/render.yaml` les déclare en `sync: false`) :

| Variable | Rôle | Valeur |
|---|---|---|
| `DATABASE_URL` | Chaîne Neon (`postgresql://…`, convertie automatiquement) | secrète |
| `SECRET_KEY` | Signature JWT. Générer : `python -c "import secrets; print(secrets.token_urlsafe(48))"` | secrète, jamais la valeur de développement (un avertissement est journalisé au démarrage si elle est utilisée) |
| `AI_PROVIDER` | Fournisseur d'IA : `gemini`, `groq` ou `mock` | `gemini` |
| `GEMINI_API_KEY` | Clé Google AI Studio (serveur uniquement) | secrète |
| `GEMINI_MODEL` | Modèle Gemini | `gemini-3.5-flash-lite` |
| `GROQ_API_KEY` / `GROQ_MODEL` | Fournisseur alternatif optionnel | clé secrète / `openai/gpt-oss-20b` |
| `AI_TIMEOUT_SECONDS` | Délai d'appel IA côté serveur | `30` |
| `CORS_ORIGINS` | Origines autorisées (Swagger/tests navigateur) | par ex. `*` en démonstration |

4. Vérifications après déploiement :
   - `https://<service>.onrender.com/health` → `{"status": "ok"}`
   - `https://<service>.onrender.com/docs` (Swagger)
   - journaux Render : aucun avertissement « SECRET_KEY de développement ».

## 3. Plan gratuit Render et application Android

Le plan gratuit met le service en veille après environ 15 minutes
d'inactivité ; le premier appel suivant prend alors environ une minute
(le réveil). Conséquences prévues dans l'application :

- délais réseau Android d'au moins 120 secondes (voir `ApiClient`) ;
- écran de chargement de génération expliquant qu'une première requête peut
  être lente ;
- en cas d'échec de l'IA ou réseau, le quiz de secours du backend prend le
  relais : l'étudiant n'est jamais bloqué.

Optionnel pour les démonstrations : un moniteur externe gratuit
(UptimeRobot) qui interroge `/health` toutes les 5 minutes évite la veille.

## 4. Clés et quotas

- Rotation de la clé Gemini : créer une nouvelle clé dans Google AI Studio,
  la remplacer dans Render, redéployer, puis révoquer l'ancienne.
- Surveillance des quotas : journaux Render (un 429 Gemini/Groq bascule
  immédiatement sur le quiz de secours) et console Google AI Studio.
- Ne jamais placer `GEMINI_API_KEY` ni `GROQ_API_KEY` dans l'application
  Android, les tests, la documentation ou Git.
