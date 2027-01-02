# Disponibilité du backend et réveil automatique — QuizMaster

## Sondes backend

| Endpoint | Rôle | Réponses |
|---|---|---|
| `GET /health` | Le processus répond (sans dépendance) | `200 {"status":"ok"}` |
| `GET /ready` | Le backend **et** PostgreSQL répondent | `200 {"status":"ready","database":"ok"}` ou `503 {"status":"not_ready","database":"unavailable"}` |

Aucune information sensible (identifiants, URL de connexion, clés) n'est
exposée par ces sondes. `/health` sert à réveiller le service ; `/ready`
sert aux vérifications de déploiement (`backend/scripts/verifier_deploiement.py`)
et diagnostique une base injoignable alors que le processus répond.

## Indicateur Android (écran d'accueil)

En haut de l'écran principal : une pastille colorée et un libellé. Toucher
la zone relance une vérification manuelle.

| État | Pastille | Texte affiché |
|---|---|---|
| Vérification | gris | « Vérification du serveur... (secondes) » |
| Actif | vert | « Serveur opérationnel » |
| Réveil en cours | orange | « Réveil du serveur en cours... (secondes) » |
| Hors service | rouge | « Serveur indisponible — touchez pour réessayer » |
| Pas de connexion | gris | « Pas de connexion Internet sur cet appareil » |

## Mécanisme (ServerHealthMonitor)

- Sonde unique centralisée (`GET /health`, URL déduite de la seule
  constante `BuildConfig.API_BASE_URL`), **une seule vérification en vol**
  à la fois ; annulation propre à la destruction de l'écran.
- Délai par appel ≈ 95 s (le réveil gratuit Render prend ~1 minute).
- Délais progressifs entre tentatives rapprochées : 3 s, 6 s, 12 s, 25 s ;
  après 5 échecs rapprochés → « Hors service », puis une tentative toutes
  les 60 s. Sans connexion Internet détectée sur l'appareil → état dédié,
  dialogue toutes les 30 s, **jamais présenté comme une panne du serveur**.
- Toute réponse HTTP (y compris 401/403) prouve que le serveur est
  joignable ; seuls les délais dépassés et les 502/503 comptent comme
  signes de réveil. Quand le serveur est actif, aucun sondage permanent :
  la vérification repart au retour sur l'écran ou au toucher manuel.
- Compteur de secondes écoulées pendant le réveil, mis à jour chaque seconde.

Limite assumée : l'état « Actif » reflète `/health` (processus joignable).
La disponibilité complète (base incluse) se vérifie via `/ready`.

## URL distante de production

L'URL de la sonde est déduite de l'unique constante `BuildConfig.API_BASE_URL`
(`network/ServerHealthMonitor.java`). En build release, l'application sonde
donc `https://quizmaster-backend-5vsw.onrender.com/health` (HTTPS, autorisé par
`network_security_config.xml`). Le monitoring fonctionne sans changement avec
l'URL distante : un appel peut prendre jusqu'à ~95 s si le service gratuit
Render est en veille ; les autres appels API utilisent le même réveil.
Détail du déploiement : `documentation/rapport-deploiement-production.md`.
