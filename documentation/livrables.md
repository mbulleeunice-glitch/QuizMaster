# Liste des livrables — QuizMaster (groupe 8)

| Livrable | Statut | Emplacement | Reste à faire |
|---|---|---|---|
| APK Android | En attente du résultat du build de finalisation | `livrables/` (copie de l'APK debug si le build réussit) | Build sur un poste disposant des dépendances ; APK signé release seulement hors dépôt |
| Code source Android | Terminé (module final `android-app/`) | `android-app/` | Test sur téléphone réel |
| Code source backend | Terminé (98 tests verts, voir rapport) | `backend/` | Déploiement effectif |
| Scripts PostgreSQL (EVINA) | Terminé et **testé sur PostgreSQL 16 réel** (Docker) | `database/creation_postgresql.sql`, copie `livrables/script_creation_bd.sql` | Rejeu sur la base Neon créée par un humain |
| Documentation technique | Terminée | `documentation/architecture.md`, `documentation/base_de_donnees.md` | — |
| Documentation du prompt et du format JSON | Terminée | `documentation/prompt_ia.md`, `documentation/metriques_ia.md` | Mesurer les métriques après déploiement |
| Guide d'utilisation | Terminé | `documentation/guide_utilisation.md` | — |
| Rapport de tests | Terminé (résultats réellement exécutés) | `documentation/rapport_tests.md` | Compléter métriques IA et parcours téléphone réel |
| Dépôt GitHub à jour | **En attente de validation humaine** | branche locale `feature/finalisation-groupe8` | Push après confirmation explicite (aucun push effectué) |
| Déploiement Render/Neon | Préparé, non exécuté | `backend/render.yaml`, `documentation/deploiement.md` | Création des comptes Neon et Render, saisie des secrets |

Décisions prises à défaut de réponse de l'équipe (à valider) :
module Android final `android-app/` ; `advice` ajouté au JSON et à la
correction ; Groq implémenté (modèle `openai/gpt-oss-20b`, documenté).
