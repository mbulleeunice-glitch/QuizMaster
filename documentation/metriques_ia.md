# Métriques IA — QuizMaster

## Résultats

À compléter par exécution du script `backend/scripts/mesurer_ia.py`
(10 générations Gemini réelles sur les textes de
`backend/scripts/textes_mesure/`, avec une clé dans `backend/.env`).
Le script remplit le tableau et la synthèse ci-dessous ; ne pas écrire de
clé dans ce fichier.

| Texte | Temps | Source | JSON valide |
|---|---|---|---|
| _(à compléter)_ | | | |

## Synthèse

- Taux de JSON valide : à compléter par exécution du script
- Taux de repli sur le secours : à compléter par exécution du script
- Temps moyen de génération : à compléter par exécution du script
- Temps maximal de génération : à compléter par exécution du script

## Protocole

1. Renseigner `GEMINI_API_KEY` dans `backend/.env` (jamais versionné).
2. Depuis `backend/` : `python scripts/mesurer_ia.py --autorise-reel`.
   Sans `--autorise-reel`, le script s'arrête immédiatement **sans charger
   `backend/.env`** (aucune clé utilisée automatiquement).
3. Le script s'arrête proprement si la clé est absente après autorisation ; il mesure le temps,
   la source (`ai`/`fallback`) et la validité du JSON (5 questions, 4
   propositions, explication, `advice` non vide ≤ 300 caractères — objectif
   visé : 9 JSON valides sur 10).
4. Reporter les résultats dans `documentation/rapport_tests.md`.
