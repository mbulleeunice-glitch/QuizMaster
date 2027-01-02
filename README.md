# QuizMaster — SUP'PTIC, groupe 8

Application Android qui transforme des cours (PDF, DOCX, Markdown) en QCM de
5 questions générés par IA (Gemini côté serveur, Groq en alternatif, quiz de
secours automatique en cas d'échec), avec correction, conseils de révision,
historique et statistiques.

## Structure

```text
android-app/     Application Android finale (Java/XML, Retrofit/OkHttp)
backend/         API FastAPI (auth JWT, cours, quiz, statistiques)
database/        Script de création PostgreSQL (généré des migrations)
documentation/   Contrats, architecture, déploiement, tests, guides
livrables/       Script SQL et APK de démonstration (non versionné)
```

## Backend en local

```bat
cd backend
python -m venv .venv
.venv\Scripts\python.exe -m pip install -r requirements-dev.txt
copy .env.example .env
.venv\Scripts\python.exe -m uvicorn app.main:app --reload --port 8000
```

- Mode `mock` (`AI_PROVIDER=mock` dans `.env`) : aucun appel réseau, pour
  développer et tester (`python -m pytest -q` : 111 tests).
- Mode `gemini` : renseigner `GEMINI_API_KEY` dans `.env` (jamais commité).
  Détails : `backend/README.md`.

## Application Android (debug)

```bat
cd android-app
gradlew assembleDebug
```

L'application utilise une URL unique pour tous les types de build :
`https://quizmaster-backend-5vsw.onrender.com/api/v1/` (service Render HTTPS,
définie dans `android-app/app/build.gradle`, voir `documentation/deploiement.md`).

### Tester avec un serveur local

L'APK vise par défaut le serveur Render. Pour viser un serveur local, en debug
uniquement (le HTTP y est autorisé) : émulateur `http://10.0.2.2:8000/api/v1/`,
ou téléphone sur le même Wi-Fi avec le backend lancé en `--host 0.0.0.0` :

```bat
gradlew assembleDebug -PapiBaseUrl=http://ADRESSE_IP_DU_PC:8000/api/v1/
```

### APK signé

Créer `android-app/keystore.properties` (jamais versionné) avec `storeFile`,
`storePassword`, `keyAlias` et `keyPassword`, puis `gradlew assembleRelease`.

## Production

Backend FastAPI sur Render + PostgreSQL Neon + Gemini côté serveur :
procédure complète dans `documentation/deploiement.md` (blueprint `render.yaml`
à la racine du dépôt) et état réel du déploiement dans
`documentation/rapport-deploiement-production.md`.

- URL de production : `https://quizmaster-backend-5vsw.onrender.com/api/v1/`
  (service Render, branche `deploy/render-neon-production`).
- L'APK de démonstration est copié dans `livrables/` lorsque le build
  réussit (fichier non versionné).

## Générer l'APK de démonstration

```bat
cd android-app
gradlew assembleDebug
copy app\build\outputs\apk\debug\app-debug.apk ..\livrables\quizmaster-debug.apk
```

L'APK debug comme l'APK release se connectent au serveur Render déployé
(`https://quizmaster-backend-5vsw.onrender.com/api/v1/`). Pour produire l'APK
release : `gradlew assembleRelease` (scénario de démonstration : installer
l'APK, s'inscrire, importer un cours .md, générer, passer le quiz, montrer
l'indicateur de réveil en haut de l'accueil, puis l'historique hors connexion).

## Documentation

- Disponibilité/réveil du serveur : `documentation/disponibilite_serveur.md`
- Utilisation : `documentation/guide_utilisation.md`
- Architecture : `documentation/architecture.md`
- Tests : `documentation/rapport_tests.md`
- Livrables : `documentation/livrables.md`
