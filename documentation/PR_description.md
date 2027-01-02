# Pull request — Finalisation groupe 8 (lots A à G)

> À créer par un humain après relecture. Ne pas créer la PR depuis l'agent.

## Titre

`feat(finalisation): lots A à G — advice, Groq, PostgreSQL, déploiement Render, Android complet, documentation et nettoyage`

## Résumé

Cette branche termine le travail du groupe : le backend gagne les conseils
de révision (`advice`) et un second fournisseur IA (Groq), le script
PostgreSQL est généré et testé sur une vraie base, le déploiement Render/Neon
est préparé, l'application Android `android-app/` devient le module final
(parcours complet + cache hors connexion, build debug vérifié), et la
documentation de livraison est rédigée. L'ancien module `app/` à données
factices est supprimé.

## Changements par zone

- **Backend** : champ `advice` (prompt `quiz_v2` conservant `quiz_v1`,
  validation ≤ 300 caractères, quiz de secours, mock, modèle + migration
  Alembic `0002`, correction limitée aux questions fausses) ; conversion
  automatique `postgresql://` → `postgresql+psycopg://` (Neon).
- **IA** : Groq via httpx (API compatible OpenAI, modèle
  `openai/gpt-oss-20b` vérifié dans la documentation Groq) ; mêmes règles
  d'erreur que Gemini (429 → repli immédiat, échec → un essai puis secours) ;
  tests `MockTransport` (succès, 429, timeout).
- **Base** : `database/creation_postgresql.sql` généré des migrations,
  testé sur PostgreSQL 16 réel (Docker) ; `test_migrations.py` vert sur SQLite.
- **Déploiement** : `render.yaml` à la racine (aucun secret, `sync: false`),
  `documentation/deploiement.md`, scripts `verifier_deploiement.py` et
  `mesurer_ia.py` (+ 10 textes de mesure).
- **Android** (`android-app/`) : génération, quiz 5 questions, résultats avec
  conseils, historique/statistiques, cache SQLite hors connexion signalé,
  URL `BuildConfig` (debug `10.0.2.2`, release HTTPS unique), délais
  ≥ 120 s, HTTP clair limité à `10.0.2.2`, tests unitaires DTO/jeton.
- **Documentation** : contrat et `CHANGELOG_contrat.md` à jour (`advice`,
  `BAD_REQUEST`), `prompt_ia.md`, `metriques_ia.md`, `architecture.md`,
  `guide_utilisation.md`, `rapport_tests.md`, `livrables.md`, README racine
  et backend.

## Résultats des tests (statuts réels)

- Backend : `python -m pytest -q` — **104 tests passés, 0 échec** (dont sondes `/health`/`/ready` et garde-fou anti-clé du script de mesure).
- Android : `testDebugUnitTest` vert, `assembleDebug` **BUILD SUCCESSFUL**
  (2027-01-01), APK de démonstration non versionné.
- Tests fonctionnels API (mode mock) : inscription, connexion, imports
  PDF/DOCX/MD et rejets 413/415, génération, correction et score exact,
  historique/statistiques, repli — réussis (détail : `rapport_tests.md`).
- Émulateur : voir la section « Tests sur émulateur » de
  `documentation/rapport_tests.md` (résultats réels du 2027-01-02).

## Points non testés et pourquoi

- Déploiement Render/Neon : comptes humains requis (préparé, non exécuté).
- Téléphone réel : aucun appareil disponible dans l'environnement de
  finalisation ; parcours couvert sur émulateur si indiqué dans le rapport.
- Métriques Gemini réelles : script préparé (`scripts/mesurer_ia.py`),
  résultats à compléter par exécution avec la clé de l'équipe.

## Demande de relecture

Merci à un autre membre du groupe de relire cette PR, de vérifier la
checklist ci-dessous, puis de la fusionner après validation.

## Checklist pour le relecteur

- [ ] `cd backend && python -m pytest -q` vert (104 tests).
- [ ] Aucun secret : `git log --all -- backend/.env` vide ; pas de clé dans
      le diff ; `backend/.env`, keystore et APK absents du dépôt.
- [ ] Contrat à jour : `documentation/contrats_api.md` et
      `CHANGELOG_contrat.md` décrivent `advice` et `BAD_REQUEST`.
- [ ] Aucune logique métier modifiée hors périmètre validé (validation,
      repli, correction).
- [ ] Build Android debug reproductible (`gradlew assembleDebug`).
- [ ] `documentation/rapport_tests.md` honnête sur les points non testés.
