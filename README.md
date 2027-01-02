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
  développer et tester (`python -m pytest -q` : 112 tests).
- Mode `gemini` : renseigner `GEMINI_API_KEY` dans `.env` (jamais commité).
  Détails : `backend/README.md`.

## Application Android (debug)

```bat
cd android-app
gradlew assembleDebug
```

Debug → émulateur `http://10.0.2.2:8000/api/v1/` ; release → service Render
HTTPS (URL unique dans `android-app/app/build.gradle`, voir
`documentation/deploiement.md`).

### Tester sur un vrai téléphone

Téléphone et ordinateur sur le même Wi-Fi, backend lancé avec `--host 0.0.0.0` :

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

- URL de production prévue : `https://quizmaster-backend.onrender.com/api/v1/`
  (à confirmer après création du service Render, branche
  `deploy/render-neon-production`).
- L'APK de démonstration est copié dans `livrables/` lorsque le build
  réussit (fichier non versionné).

## Générer l'APK de démonstration

```bat
cd android-app
gradlew assembleDebug
copy app\build\outputs\apk\debug\app-debug.apk ..\livrables\quizmaster-debug.apk
```

L'APK debug se connecte à l'émulateur (`10.0.2.2:8000`). Pour un téléphone
réel sur le serveur déployé, renseigner l'URL Render dans l'unique constante
release de `android-app/app/build.gradle`, puis `gradlew assembleRelease`
(scénario de démonstration : démarrer le backend local ou déployé, installer
l'APK, s'inscrire, importer un cours .md, générer, passer le quiz, montrer
l'indicateur de réveil en haut de l'accueil, puis l'historique hors connexion).

## Documentation

- Disponibilité/réveil du serveur : `documentation/disponibilite_serveur.md`
- Utilisation : `documentation/guide_utilisation.md`
- Architecture : `documentation/architecture.md`
- Tests : `documentation/rapport_tests.md`
- Livrables : `documentation/livrables.md`
