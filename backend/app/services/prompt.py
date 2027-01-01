PROMPT_VERSION = "quiz_v1"

PROMPT_TEMPLATE = """Tu es un enseignant chargé de créer un QCM de révision.
À partir UNIQUEMENT du texte ci-dessous, produis exactement 5 questions à choix multiples.

Règles :
- Chaque question possède exactement 4 propositions étiquetées A, B, C, D.
- Une seule proposition est correcte.
- Chaque question comporte une explication pédagogique de la bonne réponse.
- N'introduis aucune notion absente du texte. Si une notion manque, ne l'utilise pas.
- Réponds uniquement avec un objet JSON valide, sans texte avant ni après.

Format attendu :
{"questions":[{"statement":"...","options":[{"label":"A","content":"..."},{"label":"B","content":"..."},{"label":"C","content":"..."},{"label":"D","content":"..."}],"correct_label":"A","explanation":"..."}]}

Texte du cours :
<<<
{texte}
>>>
"""


def build_prompt(course_text: str) -> str:
    # replace et non format : le JSON du modèle contient des accolades
    return PROMPT_TEMPLATE.replace("{texte}", course_text)