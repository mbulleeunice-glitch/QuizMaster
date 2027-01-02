# Rapport de déploiement en production — QuizMaster

Date de l'audit et des vérifications : 2027-01-02. Ne sont déclarés comme
faits que les éléments réellement vérifiés dans cet environnement.

## 1. Architecture de production

```text
Android (release, HTTPS)
  └─ Retrofit/OkHttp ──▶ https://quizmaster-backend.onrender.com/api/v1/
                            └─ FastAPI (Render, plan gratuit)
                                 ├─ PostgreSQL Neon (DATABASE_URL, sslmode=require)
                                 ├─ Gemini (GEMINI_API_KEY côté serveur)
                                 └─ Quiz de secours JSON si l'IA échoue
```

Sondes : `GET /health` (processus) et `GET /ready` (processus + PostgreSQL).

## 2. État Git

- Branche de travail : `deploy/render-neon-production`, créée depuis
  `feature/finalisation-groupe8` au commit
  `21df701af1c263328f700ad8e14be822dee7b2f4`.
- Modifications préparées sur cette branche :
  - `render.yaml` déplacé de `backend/` vers la racine (Render lit le
    blueprint à la racine) ; ajout de `healthCheckPath: /health`, `APP_ENV`,
    `DEBUG` ;
  - `backend/requirements.txt` : ajout de `python-docx==1.2.0` (utilisé par
    l'import DOCX, il manquait) ;
  - `backend/.python-version` (3.12) ;
  - `backend/app/main.py` : refus de démarrage en production si `SECRET_KEY`
    de développement ou base SQLite ;
  - documentation mise à jour ; ce rapport.
- Aucun commit ni push effectué sans validation humaine.

## 3. Configuration Neon

- Statut : **non créée** (nécessite un compte humain sur <https://neon.tech>).
- Prérequis vérifiés dans le code : conversion `postgresql://` →
  `postgresql+psycopg://`, `sslmode=require` conservé, `pool_pre_ping`
  activé, SQLAlchemy 2.1 + psycopg 3.3 + Alembic 1.20.
- Migrations (`alembic upgrade head`) : `0001` (schéma initial, 7 tables) et
  `0002` (colonne `questions.advice`). Aucune n'est destructive. Le SQL
  PostgreSQL généré hors ligne a été vérifié (tables `users`, `courses`, …).
  L'exécution sur la base réelle sera faite par Render au premier déploiement,
  après validation humaine.

## 4. Configuration Render

- Blueprint : `render.yaml` à la racine, service `quizmaster-backend`,
  racine `backend`, plan gratuit, Python 3.12.11, sonde `/health`.
- Build : `pip install -r requirements.txt`
- Start : `alembic upgrade head && uvicorn app.main:app --host 0.0.0.0 --port $PORT`
- Variables : `APP_ENV=production`, `DEBUG=false`, `AI_PROVIDER=gemini`,
  `GEMINI_MODEL=gemini-3.5-flash-lite`, `AI_TIMEOUT_SECONDS=30`,
  `GROQ_MODEL=openai/gpt-oss-20b` ; à saisir dans le tableau de bord
  (`sync: false`) : `DATABASE_URL`, `SECRET_KEY`, `GEMINI_API_KEY`,
  `GROQ_API_KEY`, `CORS_ORIGINS`.
- Statut : **service non créé**. L'URL prévue
  `https://quizmaster-backend.onrender.com/health` (et `/ready`, `/docs`,
  `/`) renvoie aujourd'hui **HTTP 404** : le service n'existe pas encore.

## 5. Configuration Android

- URL définie par `BuildConfig.API_BASE_URL` dans
  `android-app/app/build.gradle` :
  - debug : `http://10.0.2.2:8000/api/v1/` (backend local, émulateur) ;
  - release : `https://quizmaster-backend.onrender.com/api/v1/` (HTTPS Render).
- `network_security_config.xml` : HTTP en clair limité à `10.0.2.2`, tout le
  reste en HTTPS.
- Monitoring : `ServerHealthMonitor` déduit `/health` de la même constante ;
  aucun changement nécessaire pour l'URL distante.
- Signature release : aucune configuration de signature dans le dépôt
  (volontaire). Pour produire un APK signé : créer un keystore local (hors
  dépôt), puis signer avec Android Studio ou `apksigner` ; ne jamais
  versionner le keystore ni ses mots de passe.

## 6. Vérifications effectuées

| Contrôle | Résultat |
|---|---|
| Tests backend `python -m pytest -q` | 112 réussis |
| SQL Alembic pour PostgreSQL (`alembic upgrade head --sql`) | généré sans erreur |
| `GET https://quizmaster-backend.onrender.com/health` | HTTP 404 (service absent) |
| Tests unitaires Android (`testDebugUnitTest`) | 9 tests réussis, 0 échec |
| Compilation Android debug (`assembleDebug`) | à jour, APK debug existant non écrasé |
| Compilation Android release (`assembleRelease`) | BUILD SUCCESSFUL avec `-x lintVitalRelease` ; APK `app-release-unsigned.apk` produit (non signé, URL HTTPS Render). La tâche `lintVitalAnalyzeRelease` ne s'est pas terminée dans cet environnement (blocage) ; à relancer sur un poste sain. |

## 7. Tests restant à réaliser (après création des comptes)

1. Créer la base Neon et copier `DATABASE_URL`.
2. Pousser la branche, créer le Blueprint Render, saisir les secrets.
3. Vérifier `/health` 200, `/ready` 200 (`{"status":"ready","database":"ok"}`).
4. Inscrire un compte de test autorisé, se connecter, consulter le profil.
5. Importer un document de test, générer un quiz Gemini (vérifier 5 questions),
   soumettre, vérifier correction, explications et conseils.
6. Vérifier historique, statistiques, déconnexion.
7. Vérifier l'indicateur de disponibilité sur l'appareil avec l'URL distante.
8. Construire l'APK release avec l'URL réelle et le tester sur un appareil.

Ces tests nécessitent un compte réel (Neon, Render, Google) et une
autorisation humaine ; ils n'ont pas été simulés.

## 8. Sécurité

- Aucun secret dans le dépôt ; `.env`, `*.db`, `*.apk`, `*.jks`, `*.keystore`
  exclus par `.gitignore`.
- `CORS_ORIGINS` à définir dans Render (éviter `*` hors démonstration).
- HTTPS obligatoire côté Android en release ; JWT HS256 signé par
  `SECRET_KEY` fournie uniquement par Render.
- Remarque locale : `backend/.env` (non versionné) contient `JWT_SECRET` alors
  que le code attend `SECRET_KEY` ; à corriger localement si besoin, sans
  impact sur Render.

## 9. Limites du plan gratuit

- Render : mise en veille après ~15 min d'inactivité, réveil ~1 min,
  ressources limitées (512 Mo), pas de garantie de disponibilité permanente.
- Neon : stockage et connexions simultanées limités ; suspension possible des
  calculs gratuits après inactivité (reprise automatique).
- Gemini : quotas gratuits ; en cas de 429 ou d'échec, le quiz de secours
  prend le relais.

## 10. Maintenance, redémarrage et diagnostic

- Redémarrage : Render → service → *Manual Deploy → Deploy latest commit* (ou
  redéploiement d'un commit).
- Diagnostic : `/health` (processus), `/ready` (base), journaux Render
  (avertissements SECRET_KEY/DEBUG, erreurs de migration, erreurs IA).
- Vérification rapide : `python backend/scripts/verifier_deploiement.py <URL>`.
- Base de données : `alembic current` via la console Render ; restauration par
  instantané Neon en cas de problème.
- Rotation de clé Gemini : nouvelle clé dans Google AI Studio, remplacement
  dans Render, redéploiement, révocation de l'ancienne.

## 11. Actions manuelles restantes

1. Créer le projet Neon et communiquer `DATABASE_URL` uniquement dans Render.
2. Créer une clé Gemini dans Google AI Studio.
3. Valider les migrations `0001` et `0002` sur la base réelle.
4. Valider puis pousser la branche `deploy/render-neon-production`.
5. Créer le Blueprint Render et saisir les variables secrètes.
6. Confirmer l'URL publique réelle et l'aligner si besoin dans
   `android-app/app/build.gradle`.
7. Exécuter le protocole de tests de bout en bout (§7) avec un compte de test
   autorisé.
8. Créer le keystore local et signer l'APK/AAB release si une diffusion est
   prévue (aucune publication automatique sur Google Play).
