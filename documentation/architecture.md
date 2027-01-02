# Documentation technique — QuizMaster

## Architecture

```text
Android (Java/XML, android-app/)
  └─ Retrofit + OkHttp + Gson ──HTTPS──▶ FastAPI (backend/, Render)
                                            ├─ PostgreSQL Neon (comptes, cours, quiz, tentatives)
                                            ├─ Gemini (défaut) / Groq (alternatif) — côté serveur
                                            └─ Quiz de secours JSON si l'IA échoue
  └─ SQLite local (cache des statistiques et de l'historique, hors connexion)
```

- **Android** (`cm.supptic.quizmaster`) : écrans XML, `ApiService` unique
  (toutes les routes du contrat), jeton JWT dans `TokenStore` envoyé par un
  intercepteur OkHttp (401 → retour à la connexion), URL de base unique
  (`BuildConfig.API_BASE_URL` : HTTPS Render pour tous les types de build),
  délais réseau ≥ 120 s. L'écran d'accueil affiche
  un indicateur de disponibilité du backend (pastille + libellé + compteur),
  piloté par la sonde centralisée `ServerHealthMonitor` sur `/health` :
  voir `documentation/disponibilite_serveur.md`.
- **Hors connexion** : seul le dernier relevé de statistiques/historique
  (cache SQLite local, signalé comme tel) reste consultable ; tout le reste
  nécessite le réseau, et rien de local n'est jamais présenté comme synchronisé.
- **Backend** (`backend/`, FastAPI, une seule application `app/main.py`) :
  routes `/api/v1/auth`, `/courses`, `/quizzes` (generate, GET, submit),
  `/statistics`. Format d'erreur unique `{detail, code}` (contrat :
  `documentation/contrats_api.md`, journal : `CHANGELOG_contrat.md`).
- **IA** : prompt `quiz_v2` (`documentation/prompt_ia.md`), sortie JSON
  validée strictement (5 questions, 4 propositions, explication, `advice`
  ≤ 300 caractères). Un quiz valide est conservé en entier ou refusé ;
  en cas d'échec, le quiz de secours JSON prend le relais.
- **Bases** : PostgreSQL (Neon) en production, migrations Alembic
  (`0001`, `0002` ajoute `questions.advice`) ; SQLite en développement et
  tests ; cache SQLite local Android pour l'historique/les statistiques.

## Flux de données

Inscription/connexion (JWT 60 min) → import multipart (PDF/DOCX/MD,
5 Mo, extraction du texte côté serveur) → génération (prompt → IA → validation
→ persistance, ou secours) → passage du quiz sans bonne réponse exposée →
soumission → correction (score, explications, `advice` des seules questions
fausses) → tentative enregistrée → statistiques et historique.

## Sécurité

- Mots de passe hachés (bcrypt), JWT HS256 (`SECRET_KEY` serveur uniquement,
  avertissement au démarrage si la valeur de développement est utilisée) ;
- clés Gemini/Groq uniquement dans les variables d'environnement du serveur
  (Render), jamais dans l'application ni le dépôt ;
- validation des fichiers importés (type, taille, texte exploitable),
  ressources vérifiées comme appartenant à l'utilisateur connecté (404 sinon) ;
- Android : HTTPS uniquement (URL Render unique) ; trafic en clair autorisé en debug
  seulement, pour un serveur local.

## Déploiement

Render plan gratuit + Neon : voir `documentation/deploiement.md`
(blueprint `render.yaml` à la racine, variables, veille du service ~15 min,
premier appel lent, rotation des clés).

## Limites connues

- Pas d'Ollama ni de modèle local : Internet requis (hors cache local) ;
- métriques IA réelles non mesurées (voir `documentation/metriques_ia.md`) ;
- l'application historique `app/` (données factices) a été remplacée par
  `android-app/` connectée au backend ;
- un quiz ne peut être soumis qu'une fois (409 ensuite).
