# Prompt IA et format JSON — QuizMaster

## Prompt actif : `quiz_v2`

Le prompt est défini dans `backend/app/services/prompt.py`
(`PROMPT_VERSION = "quiz_v2"`, template `PROMPT_TEMPLATE`).
L'ancienne version `quiz_v1` est conservée dans le même fichier
(`PROMPT_TEMPLATE_V1`) pour traçabilité.

Texte complet de `quiz_v2` :

```text
Tu es un enseignant chargé de créer un QCM de révision.
À partir UNIQUEMENT du texte ci-dessous, produis exactement 5 questions à choix multiples.

Règles :
- Chaque question possède exactement 4 propositions étiquetées A, B, C, D.
- Une seule proposition est correcte.
- Chaque question comporte une explication pédagogique de la bonne réponse,
  400 caractères maximum.
- Chaque question comporte un conseil de révision (« advice ») : une seule phrase,
  300 caractères maximum, non vide, qui aide l'étudiant à réviser la notion visée.
- N'introduis aucune notion absente du texte. Si une notion manque, ne l'utilise pas.
- Réponds uniquement avec un objet JSON valide, sans texte avant ni après.

Format attendu :
{"questions":[{"statement":"...","options":[{"label":"A","content":"..."},{"label":"B","content":"..."},{"label":"C","content":"..."},{"label":"D","content":"..."}],"correct_label":"A","explanation":"...","advice":"..."}]}

Texte du cours :
<<<
{texte}
>>>
```

## Exemple de sortie valide

```json
{
  "questions": [
    {
      "statement": "Quel groupe caractérise un alcool ?",
      "options": [
        {"label": "A", "content": "Carbonyle"},
        {"label": "B", "content": "Hydroxyle"},
        {"label": "C", "content": "Amine"},
        {"label": "D", "content": "Ester"}
      ],
      "correct_label": "B",
      "explanation": "L'alcool possède un groupe hydroxyle -OH.",
      "advice": "Relisez la famille des alcools et notez le groupe -OH."
    }
  ]
}
```

## Règles de validation (`app/services/validation.py`)

Un quiz est complet et valide, ou il est refusé en entier (jamais de quiz
partiel) :

- exactement 5 questions ;
- par question : `statement` non vide ; exactement 4 propositions étiquetées
  A, B, C, D sans doublon de libellé ; `correct_label` ∈ {A, B, C, D} ;
  `explanation` non vide, 500 caractères maximum ;
  `advice` **non vide, 300 caractères maximum** (nouveau en `quiz_v2`) ;
- les clôtures Markdown ```` ```json ```` autour du JSON sont tolérées.

## Mode de repli

`app/services/quiz_service.py` : une tentative, puis une seule nouvelle
tentative (aucune seconde tentative après un 429). En cas d'échec de l'IA,
de quota dépassé ou de JSON invalide (y compris un `advice` absent), le jeu
de secours `app/fallback/quiz_secours.json` (10 questions, chacune avec un
`advice`) est renvoyé avec `source = "fallback"` : l'étudiant n'est jamais
bloqué. La bonne réponse et le conseil ne sont jamais exposés avant la
soumission ; `advice` n'apparaît dans la correction que pour les questions
fausses (`null` sinon).

## Fournisseurs et variables d'environnement

| Variable | Rôle |
|---|---|
| `AI_PROVIDER` | `gemini` (défaut), `groq` ou `mock` (tests, aucun appel réseau) |
| `GEMINI_API_KEY`, `GEMINI_MODEL` | Clé et modèle Gemini (`gemini-3.5-flash-lite`) |
| `GROQ_API_KEY`, `GROQ_MODEL` | Fournisseur alternatif Groq via httpx, API compatible OpenAI (`https://api.groq.com/openai/v1/chat/completions`) ; modèle vérifié dans la documentation Groq : `openai/gpt-oss-20b` (remplace `llama-3.1-8b-instant`, déprécié) |
| `AI_TIMEOUT_SECONDS` | Délai maximum d'appel IA côté serveur (30 s) |

Règles d'erreur communes : HTTP 429 → `AIQuotaError` (bascule immédiate sur
le secours), tout autre échec → `AIError` (une nouvelle tentative, puis le
secours). Les clés ne vivent que côté serveur (variables Render / `.env`
local, jamais dans le dépôt ni dans l'application Android).
