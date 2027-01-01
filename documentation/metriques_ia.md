# Métriques IA — QuizMaster

## État : non mesurées dans cet environnement

Les métriques Gemini ci-dessous **restent à mesurer** : l'environnement de
finalisation ne dispose d'aucune clé Gemini valide et le proxy bloque
`generativelanguage.googleapis.com` (contournement interdit par les règles
du projet). Aucun chiffre n'est donc présenté comme mesuré.

Résultats réellement vérifiés en mode `mock` (aucun appel réseau) :
validation stricte du JSON (5 questions, 4 propositions, `advice` non vide
≤ 300 caractères), repli sur le quiz de secours en cas de JSON invalide,
d'`advice` absent, d'erreur IA ou de quota — couverts par
`backend/tests/test_validation.py`, `test_quiz_service.py` et `test_ai_client.py`.

## Protocole de mesure (à exécuter avec une vraie clé Gemini)

1. Préparer 10 textes de cours différents (PDF/DOCX/MD, ≥ 300 caractères).
2. Pour chacun, appeler `POST /quizzes/generate` sur le service déployé et
   noter : durée, `source` (`ai`/`fallback`), validité du JSON au sens de
   `validation.py` (dont la présence d'`advice`).
3. Calculer : taux de JSON valide (objectif visé : 9/10), temps moyen de
   génération, taux de repli sur le secours, exactitude des scores
   (soumettre des réponses connues et comparer).
4. Consigner les résultats dans `documentation/rapport_tests.md`
   (section métriques) avant la soutenance.

Même protocole applicable au fournisseur Groq (`AI_PROVIDER=groq`) si une
clé Groq est disponible.
