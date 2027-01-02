# Déploiement — QuizMaster (Render + Neon)

Aucun compte (Render, Neon, GitHub, Google AI Studio) n'est accessible à
l'agent : les étapes ci-dessous sont à exécuter par un humain, dans l'ordre.
Aucune clé ne doit jamais être écrite dans le dépôt. L'état réel du
déploiement (ce qui est fait et ce qui reste) est dans
`documentation/rapport-deploiement-production.md`.

Branche de déploiement : `deploy/render-neon-production` (créée depuis le
commit `21df701` de `feature/finalisation-groupe8`). Ne jamais modifier
directement `feature/finalisation-groupe8` ni faire de force-push.

## 1. PostgreSQL sur Neon (gratuit)

1. Créer un projet sur <https://neon.tech> (région proche des utilisateurs),
   base PostgreSQL 16 ou 17. Le projet QuizMaster a été validé sur
   PostgreSQL 16.
2. Copier la chaîne de connexion affichée, par exemple
   `postgresql://utilisateur:motdepasse@ep-xxx.aws-…/neondb?sslmode=require`.
   Garder `?sslmode=require` (chiffrement obligatoire, exigé par Neon).
3. Le backend convertit automatiquement `postgresql://` en
   `postgresql+psycopg://` (pilote psycopg) dans `app/core/config.py` ; la
   conversion est couverte par `tests/test_config.py`.
4. Schéma : `alembic upgrade head` (recommandé, lancé par la commande de
   démarrage Render), ou rejeu de `database/creation_postgresql.sql` (voir
   `documentation/base_de_donnees.md`). Ne jamais réinitialiser une base réelle.
5. Connexions : le moteur SQLAlchemy utilise `pool_pre_ping` sur PostgreSQL
   (une connexion coupée par Neon est recréée). Le plan gratuit Neon a une
   limite de connexions simultanées ; un seul service Render suffit.

## 2. Service web sur Render (gratuit)

1. Pousser la branche `deploy/render-neon-production` sur GitHub (validation
   humaine requise).
2. Sur Render : *New → Blueprint*, choisir le dépôt et la branche
   `deploy/render-neon-production`. Render lit le fichier `render.yaml` situé
   **à la racine du dépôt** (il n'y a plus de `backend/render.yaml`).
   - Service : `quizmaster-backend`, racine : `backend/`
   - Build : `pip install -r requirements.txt`
   - Start : `alembic upgrade head && uvicorn app.main:app --host 0.0.0.0 --port $PORT`
   - Sonde de santé Render : `/health`
   - Python : `3.12` (`PYTHON_VERSION` dans `render.yaml` et fichier
     `backend/.python-version`)
3. Variables d'environnement à saisir dans le tableau de bord Render
   (jamais dans le dépôt ; `render.yaml` les déclare en `sync: false`) :

| Variable | Rôle | Valeur |
|---|---|---|
| `APP_ENV` | Environnement : `development`, `test` ou `production` | `production` |
| `DEBUG` | Mode débogage | `false` |
| `DATABASE_URL` | Chaîne Neon (`postgresql://…?sslmode=require`, convertie automatiquement) | secrète |
| `SECRET_KEY` | Signature JWT. Générer : `python -c "import secrets; print(secrets.token_urlsafe(48))"` | secrète, 32 octets minimum conseillés, jamais une valeur d'exemple |
| `AI_PROVIDER` | Fournisseur d'IA : `gemini`, `groq` ou `mock` | `gemini` |
| `GEMINI_API_KEY` | Clé Google AI Studio (serveur uniquement) | secrète |
| `GEMINI_MODEL` | Modèle Gemini | `gemini-3.5-flash-lite` |
| `GROQ_API_KEY` / `GROQ_MODEL` | Fournisseur alternatif optionnel | clé secrète / `openai/gpt-oss-20b` |
| `AI_TIMEOUT_SECONDS` | Délai d'appel IA côté serveur | `30` |
| `CORS_ORIGINS` | Origines autorisées (Swagger/tests navigateur) | par ex. `*` en démonstration |

Garde-fous au démarrage : avec `APP_ENV=production`, le backend **refuse de
démarrer** si `SECRET_KEY` est une valeur d'exemple du dépôt ou si
`DATABASE_URL` pointe vers SQLite. Un avertissement est aussi journalisé si
`DEBUG=true`.

4. Vérifications après déploiement :
   - `https://<service>.onrender.com/health` → `200 {"status": "ok"}`
   - `https://<service>.onrender.com/ready` → `200 {"status": "ready", "database": "ok"}` si PostgreSQL répond, `503` sinon (aucune information sensible exposée)
   - `https://<service>.onrender.com/docs` (Swagger)
   - ou en une commande : `python backend/scripts/verifier_deploiement.py https://<service>.onrender.com`
   - journaux Render : aucun avertissement « SECRET_KEY de développement ».
   - **Ne pas déclarer le backend opérationnel sur le seul statut « Live »** :
     `/health` et `/ready` doivent répondre 200.

## 2 bis. Migrations Alembic en production

La commande de démarrage Render applique les migrations avant Uvicorn
(`alembic upgrade head && uvicorn …`). Ne jamais réinitialiser une base réelle.

Migrations existantes (dans l'ordre) :

1. `0001` — schéma initial : tables `users`, `courses`, `quizzes`,
   `attempts`, `questions`, `options`, `answers` (création seule, aucune
   destruction).
2. `0002` — ajout de `questions.advice` (`TEXT NOT NULL DEFAULT ''`) : ajout
   de colonne sans suppression.

- **Première initialisation** : base Neon vide → déployer le service tel quel
  (les migrations créent les tables), puis vérifier (ci-dessous).
- **Migration normale** : pousser le code contenant la nouvelle migration ;
  redéployer le service (la commande de démarrage rejoue `alembic upgrade head`,
  sans effet destructif).
- **Vérification** : `alembic current` doit afficher le dernier identifiant
  (`0002`), `GET /ready` doit renvoyer `200`, et la suite de tests doit passer
  avant déploiement (`python -m pytest -q`).
- **Validation humaine** : toute migration sur une base réelle doit être
  validée par une personne avant le premier déploiement.
- **Restauration en cas de problème** : Neon propose des points de restauration
  (instantanés) du projet ; restaurer l'instantané antérieur au déploiement
  fautif, redéployer le commit précédent du code, puis revérifier `/ready` et
  `/health`. Ne jamais lancer de `downgrade base` sur la production sans
  sauvegarde vérifiée.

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

Configuration Android (URL du backend) :

- `android-app/app/build.gradle` définit une seule URL dans `defaultConfig` :
  `BuildConfig.API_BASE_URL` = `https://quizmaster-backend-5vsw.onrender.com/api/v1/`
  (Render), pour debug comme pour release.
- Serveur local : `gradlew assembleDebug -PapiBaseUrl=…` (le HTTP n'est
  autorisé que dans la variante debug).
- Si le nom du service Render change, remplacer cette URL unique, puis
  reconstruire.
- Le monitoring de disponibilité (`ServerHealthMonitor`) déduit `/health` de
  cette même constante : il fonctionne avec l'URL distante sans autre
  changement.

## 4. Clés et quotas

- Rotation de la clé Gemini : créer une nouvelle clé dans Google AI Studio,
  la remplacer dans Render, redéployer, puis révoquer l'ancienne.
- Surveillance des quotas : journaux Render (un 429 Gemini/Groq bascule
  immédiatement sur le quiz de secours) et console Google AI Studio.
- Ne jamais placer `GEMINI_API_KEY` ni `GROQ_API_KEY` dans l'application
  Android, les tests, la documentation ou Git.
