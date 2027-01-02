# Liste des livrables — QuizMaster (groupe 8)

État au 2027-01-02, après push de la branche `feature/finalisation-groupe8`.

| Livrable | Statut | Emplacement | Reste à faire |
|---|---|---|---|
| APK Android | Fait (debug) : build vérifié, APK copié en local (non versionné) | `livrables/quizmaster-debug.apk`, sortie `android-app/app/build/outputs/apk/debug/` | APK signé release seulement hors dépôt ; test téléphone réel |
| Code source Android | Fait : module final `android-app/`, parcours complet + indicateur de disponibilité/réveil du serveur sur l'accueil (`ServerHealthMonitor`, voir `disponibilite_serveur.md`) | `android-app/` | Test téléphone réel |
| Code source backend | Fait : 111 tests verts (SQLite et PostgreSQL 16), sondes `/health` et `/ready` | `backend/` | Déploiement effectif |
| Scripts PostgreSQL (EVINA) | Fait et testé sur PostgreSQL 16 réel (Docker) | `database/creation_postgresql.sql`, copie `livrables/script_creation_bd.sql` | Rejeu sur la base Neon créée par un humain |
| Documentation technique | Fait | `documentation/architecture.md`, `documentation/base_de_donnees.md`, `documentation/deploiement.md` | — |
| Documentation du prompt et du format JSON | Fait (résultats de mesure à compléter par le script) | `documentation/prompt_ia.md`, `documentation/metriques_ia.md` | Exécuter `backend/scripts/mesurer_ia.py` avec la clé de l'équipe |
| Guide d'utilisation | Fait | `documentation/guide_utilisation.md` | — |
| Rapport de tests | Fait, mis à jour après les tests émulateur du 2027-01-02 | `documentation/rapport_tests.md` | Compléter métriques IA et téléphone réel |
| Dépôt GitHub | **Fait** : branche poussée et vérifiée sur `origin` (aucune PR créée) | `feature/finalisation-groupe8` sur le distant | Créer la PR depuis `documentation/PR_description.md` après relecture |
| Description de PR | Préparée, non créée | `documentation/PR_description.md` | Création par un humain après validation |
| Déploiement Render/Neon | Partiel : préparé (`render.yaml`, scripts), non exécuté | `render.yaml` (racine), `backend/scripts/verifier_deploiement.py`, `documentation/deploiement.md`, `documentation/rapport-deploiement-production.md` | Comptes Neon + Render et variables, par un humain |

Décisions prises à défaut de réponse de l'équipe (à valider) :
module Android final `android-app/` ; `advice` ajouté au JSON et à la
correction ; Groq implémenté (modèle `openai/gpt-oss-20b`, documenté).
