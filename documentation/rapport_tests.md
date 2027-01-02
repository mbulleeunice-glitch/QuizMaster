# Rapport de tests — QuizMaster

Rédigé après exécution réelle (2027-01-01). Ne sont présentés comme réussis
que les tests effectivement exécutés dans cet environnement.

## 1. Tests automatisés backend (pytest)

- Commande : `python -m pytest -q` (dans `backend/`, `AI_PROVIDER=mock`)
- Résultat : **111 tests passés, 0 échec**, sur SQLite et sur PostgreSQL 16 avec
  `TEST_DATABASE_URL` (98 historiques + sondes
  `/health`-`/ready` + garde-fou `--autorise-reel` du script de mesure ;
  1 avertissement de dépréciation
  sans rapport avec le projet, dans starlette/anyio).
- Couverture : authentification, import (PDF/DOCX/MD, rejets 413/415/422),
  extraction de texte, validation du JSON de l'IA (dont `advice`),
  client IA (mock, sélection gemini/groq/mock, Groq via
  `httpx.MockTransport` : succès, 429, timeout, clé absente),
  génération avec repli sur le secours, lecture de quiz sans bonne réponse,
  soumission et calcul des scores, statistiques, modèles et contraintes,
  migrations SQLite, configuration (URL Neon, `SECRET_KEY` de développement
  signalée au démarrage).

## 2. Tests fonctionnels (parcours API complet, mode mock)

Exécutés via le client de test FastAPI contre l'application réelle
(inscription → … → statistiques) le 2027-01-01 :

| Scénario | Attendu | Obtenu | Statut |
|---|---|---|---|
| Création de compte | 201 | 201 | Réussi |
| Connexion | 200 + JWT | 200 | Réussi |
| Import Markdown valide | 201, texte extrait, `char_count` > 0 | 201, 639 caractères | Réussi |
| Import format non pris en charge | 415 `UNSUPPORTED_MEDIA_TYPE` | 415 | Réussi |
| Fichier trop volumineux (> 5 Mo) | 413 `FILE_TOO_LARGE` | 413 | Réussi |
| Import PDF et DOCX valides | 201, texte extrait | couverts par `test_courses.py` / `test_extraction.py` (verts) | Réussi |
| Génération de 5 questions à 4 propositions | 201, 5 questions | 201, 5 questions, `source=ai` (mock) | Réussi |
| Aucune bonne réponse avant soumission | pas de `correct_label` exposé | vérifié | Réussi |
| Calcul exact du score | 4 bonnes réponses sur 5 → 80 % | score 4/5, 80.0 % | Réussi |
| Correction et `advice` | `advice` seulement si faux, `null` sinon | vérifié | Réussi |
| Enregistrement et consultation (historique/statistiques) | 1 tentative, 80 % | vérifié | Réussi |
| Double soumission | 409 `ALREADY_SUBMITTED` | 409 | Réussi |
| Repli si JSON invalide ou `advice` absent | quiz de secours, jamais de blocage | `test_quiz_service.py` vert | Réussi |
| Indisponibilité de l'IA (429, timeout) | repli immédiat ou après 1 essai | `test_quiz_service.py` / `test_ai_client.py` verts | Réussi |
| Perte de connexion pendant le parcours Android | message clair, réessai, cache local | implémenté (`StatisticsActivity`, `LocalCache`) ; non exercé sur émulateur (voir §3) | Non testé |
| Parcours Android complet sur le backend déployé | inscription → … → statistiques | backend non déployé (comptes Render/Neon hors de portée de l'agent) | Non testé |

## 3. Tests sur émulateur Android (2027-01-02)

Environnement : AVD `Pixel_6_API_36` (API 36, x86_64, swiftshader), backend
local en mode mock sur `127.0.0.1:8000` (l'émulateur joint l'hôte via
`10.0.2.2`), APK debug version 1.0 (versionCode 1) construit le 2027-01-02
avec l'URL de développement `http://10.0.2.2:8000/api/v1/`.

| Étape | Résultat obtenu | Statut |
|---|---|---|
| Installation de l'APK et lancement | `adb install` OK, écrans de connexion/inscription affichés | Réussi |
| Inscription via l'interface | compte créé côté serveur (HTTP 201 dans le journal backend ; une seconde inscription du même e-mail renvoie 409) | Réussi |
| Connexion via l'interface | saisie automatisée adb instable dans cet émulateur dégradé (focus de champs aléatoire, ANR « System UI » récurrents, `uiautomator` en `null root node`) : les tentatives n'ont pas abouti à une session, sans erreur applicative observée | Non testé |
| Import d'un .md, génération, quiz, soumission, résultats avec conseils, historique/statistiques, hors connexion (cache) | non atteints, pour la même raison d'instabilité de l'émulateur (départs en échec : allocation mémoire, puis espace disque C: saturé — snapshot AVD de 8 Go supprimé pour relancer) | Non testé |

Ces étapes restent couvertes par les tests fonctionnels API (§2) et les
tests unitaires Android (§4) ; le parcours complet sur émulateur sain ou
téléphone réel reste à exécuter par un humain.

**Refonte UI/UX du 2027-01-02** (même émulateur, build avec la nouvelle
identité) : captures réelles dans `documentation/visuels/` — l'écran de
démarrage système affiche la nouvelle icône adaptative (Q cyan sur dégradé
nuit→violet) et le splash applicatif (logo, « Learn smarter. Challenge
yourself. », indicateur de progression) ainsi que l'écran de connexion
refondu (carte, champs, œil de visibilité, bouton principal) sont
**validés visuellement**. L'accueil connecté n'a pas pu être capturé :
la saisie automatisée du mot de passe reste non fiable dans cet
émulateur et l'injection de jeton via `run-as` y est refusée ; les écrans
connectés (accueil, quiz, résultats, statistiques, profil) sont donc
**implémentés mais non inspectés visuellement** sur cette session.

**Audit visuel final du 2027-01-02** (second passage, même AVD, backend
mock sur base temporaire dédiée, compte de démonstration créé pour
l'audit) : le parcours complet a été exécuté sur l'émulateur —
inscription (201), connexion (200), import d'un .md via le sélecteur de
fichiers (201, carte du cours et compteur mis à jour), génération mockée
(201, aucun `correct_label` visible avant soumission — vérifié sur
capture), sélection des réponses avec état coché visible, dialogue de
confirmation, soumission (5/5, anneau à 100 %, correction détaillée),
statistiques/historique (1 tentative, 100 %), profil (données du
backend), déconnexion (retour à la connexion), mode sombre (accueil et
connexion capturés). L'indicateur affiche « Serveur opérationnel » (vert)
sur l'accueil. Captures : `documentation/visuels/` (13 fichiers, dont
l'icône dans le lanceur, sans rognage). Défauts constatés puis corrigés
et revalidés par capture : padding horizontal perdu sur quiz/résultats
(`fitsSystemWindows` déplacé vers la racine ScrollView), coins carrés de
la carte dégradée d'accueil (nouveau `bg_gradient_card` arrondi), icône
d'import blanche invisible sur bouton clair (teinte `qm_brand`), texte
« Se déconnecter » collé aux bords (padding des boutons dans le design
system), hint du mot de passe tronqué à l'inscription (texte raccourci).
Non capturé : le dialogue de génération (le mock répond trop vite pour
la capture) — génération validée fonctionnellement (201 + écran de
quiz), dialogue **partiellement validé**. Statuts : splash, connexion,
inscription, accueil, quiz, confirmation, résultats, statistiques,
profil, mode sombre et icône lanceur **VALIDÉS VISUELLEMENT et
FONCTIONNELLEMENT** sur émulateur ; téléphone physique non testé.

## 4. Tests unitaires et build Android

- `testDebugUnitTest` : tests unitaires du parsing des DTO (dont `advice`
  présent/null) et de la gestion du jeton (`ModelsTest`, `TokenStoreTest`)
  — verts.
- `assembleDebug` : **BUILD SUCCESSFUL** le 2027-01-01 (Gradle 8.10.2,
  AGP 8.8.0 ; un premier essai avec AGP 8.7.3 avait échoué sur le
  téléchargement `dl.google.com`). APK debug copié dans
  `livrables/quizmaster-debug.apk` (non versionné). Aucun APK signé release
  n'a été produit. Le parcours sur émulateur/téléphone réel reste à faire.

## 5. Base de données PostgreSQL

- `database/creation_postgresql.sql` régénéré depuis les migrations
  (`alembic upgrade head --sql`, configuration PostgreSQL).
- **Testé sur PostgreSQL réel** : conteneur Docker `postgres:16-alpine`
  éphémère — rejeu du script sans erreur (8 tables, `questions.advice`,
  `alembic_version = 0002`) et `alembic upgrade head` en ligne sur une
  seconde base vide → `0002`. Conteneur supprimé après test.
- `test_migrations.py` passe avec SQLite.

## 6. Métriques IA

Non mesurées de façon retenue : le script `scripts/mesurer_ia.py` a été
exercé une fois pendant sa mise au point et a atteint Gemini via la clé
déjà présente dans le `backend/.env` local (non versionné) ; conformément
à la consigne de livraison, ses valeurs n'ont pas été conservées —
`documentation/metriques_ia.md` reste « à compléter par exécution du
script » par un humain. Protocole : `documentation/metriques_ia.md`
(taux de JSON valide visé 9/10, temps moyen, taux de repli). Conformité
JSON et exactitude des scores : vérifiées par les tests automatisés
ci-dessus (mode mock).

## 7. Erreurs détectées et corrigées pendant la finalisation

- `advice` absent de la sortie IA, du modèle, du secours et de la correction
  → ajout complet (prompt `quiz_v2`, validation, migration `0002`, secours,
  contrat) ;
- fournisseur Groq déclaré mais non implémenté → implémenté via httpx,
  modèle vérifié dans la documentation Groq (`openai/gpt-oss-20b`) ;
- URL Neon `postgresql://` incompatible avec SQLAlchemy → conversion
  automatique `postgresql+psycopg://` testée ;
- Android : aucune URL de production, délais réseau de 60 s insuffisants
  pour le réveil Render, HTTP en clair trop large, écrans quiz/résultats/
  statistiques absents du module final, aucun cache hors ligne
  → corrigés (voir `documentation/livrables.md` pour l'état du build) ;
- `database/alembic_gen.log` (fichier vide) ajouté par erreur au commit de
  déploiement → retiré du dépôt au lot nettoyage.
- Tests émulateur du 2027-01-02 : le disque C: étant saturé (~0,5 Go
  libre), le snapshot de démarrage de l'AVD locale (8 Go, régénérable,
  sans données de l'équipe) a été supprimé pour permettre le démarrage ;
  l'émulateur est resté instable (voir §3).

## Revue finale du 2027-01-02 : défauts corrigés

Backend, chacun reproduit puis retesté sur PostgreSQL 16 :

| Défaut | Correction |
|---|---|
| Cours DOCX en tableaux refusé (« aucun texte exploitable ») | tableaux lus dans l'ordre du document |
| Erreur 500 si l'IA ou le nom saisi contient un caractère nul ou invalide | caractères retirés avant enregistrement |
| Explications de plus de 500 caractères rejetées alors que le prompt ne fixait aucune limite (repli inutile sur le secours) | limite annoncée à l'IA |
| Clé JWT d'exemple du dépôt acceptée en production | démarrage refusé, avertissement sous 32 octets |
| Connexion à la base occupée pendant tout l'appel à l'IA | connexion rendue avant l'appel ; 60 générations simultanées réussies (mode mock) |
| URL `postgres://` non convertie | conversion ajoutée |

Android, défauts trouvés à la lecture du code :

| Défaut | Correction |
|---|---|
| Plantage en touchant « Suivant » sans choisir, à partir de la question 2 | sélection réinitialisée entre les questions |
| Bouton œil du mot de passe sans effet | comparaison de la variation complète |
| Seul le premier cours visible sur l'accueil | liste affichée en entier |
| Bouton de validation bloqué après une coupure réseau | bouton réactivé, réponses conservées |
| « Revoir mes réponses » ne permettait pas de revenir | retour à la question 1, touche Retour gérée |
| Statut du serveur mis à jour hors du thread principal, permission réseau absente (corrigés par Olavic21) | affichage sur le thread principal, `ACCESS_NETWORK_STATE` ajoutée |
| Réponses perdues à la rotation | état sauvegardé |
| Ouverture des statistiques impossible sur Android 7 (`java.time`) | format de date compatible |
| Statistiques du compte précédent visibles après déconnexion | cache effacé |
| Correction sans rappel de la question | question, réponse choisie et bonne réponse affichées |

Vérifications : code Android compilé contre l'API Android 23 avec des
bouchons pour AndroidX, Retrofit et OkHttp, et 12 tests unitaires réussis.
**Non fait dans cet environnement** : build Gradle complet (assuré par le
workflow GitHub « Vérification ») et parcours manuel sur émulateur ou
téléphone après ces corrections.
