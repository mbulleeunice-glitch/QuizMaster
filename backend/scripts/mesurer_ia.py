"""Mesure des générations IA sur 10 textes de cours (à exécuter par un humain).

Lance 10 générations Gemini réelles à partir des fichiers
``scripts/textes_mesure/*.md``, mesure le temps, la source (ai/fallback) et
la validité du JSON, puis réécrit ``documentation/metriques_ia.md`` avec un
tableau et une synthèse. Aucune clé n'est affichée ni écrite dans le résultat.

Sécurité : ce script ne charge jamais automatiquement les clés présentes
dans ``backend/.env``. Une mesure réelle exige l'autorisation explicite
``--autorise-reel`` ; sans elle, le script s'arrête immédiatement, avant
tout import de la configuration et tout appel réseau.

Prérequis (après autorisation) : ``backend/.env`` avec une vraie
``GEMINI_API_KEY`` (``AI_PROVIDER`` est forcé à ``gemini`` par ce script).
Si la clé est absente, le script s'arrête proprement sans rien mesurer.

Usage (depuis le dossier backend/) :
    python scripts/mesurer_ia.py --autorise-reel
"""

import sys
import time
from pathlib import Path

BACKEND_DIR = Path(__file__).resolve().parent.parent
TEXTES_DIR = Path(__file__).resolve().parent / "textes_mesure"
RESULTAT = BACKEND_DIR.parent / "documentation" / "metriques_ia.md"
NB_TEXTES_ATTENDUS = 10


def _quiz_json_valide(questions: list[dict]) -> bool:
    """Mêmes règles que la validation du backend, sur les questions renvoyées."""
    if len(questions) != 5:
        return False
    for question in questions:
        if not question.get("statement") or not question.get("explanation"):
            return False
        if question.get("correct_label") not in ("A", "B", "C", "D"):
            return False
        advice = question.get("advice")
        if not advice or len(advice) > 300:
            return False
        if len(question.get("options") or []) != 4:
            return False
    return True


AUTORISATION = "--autorise-reel"


def main() -> int:
    # Garde-fou : sans autorisation explicite, on ne charge ni la
    # configuration (donc pas backend/.env) ni aucun client IA.
    if AUTORISATION not in sys.argv[1:]:
        print("Mesure réelle non autorisée : relancez avec --autorise-reel "
              "pour confirmer explicitement l'usage de la clé de backend/.env. "
              "Aucune configuration chargée, aucun appel effectué.")
        return 2

    sys.path.insert(0, str(BACKEND_DIR))

    from app.core.config import settings

    if not settings.gemini_api_key:
        print("Clé Gemini absente : renseignez GEMINI_API_KEY dans backend/.env, "
              "puis relancez ce script. Aucune mesure effectuée.")
        return 1

    fichiers = sorted(TEXTES_DIR.glob("*.md"))
    if len(fichiers) != NB_TEXTES_ATTENDUS:
        print(f"{NB_TEXTES_ATTENDUS} textes attendus dans {TEXTES_DIR}, "
              f"{len(fichiers)} trouvés : mesure interrompue.")
        return 1

    # Générations réelles demandées par le protocole de mesure.
    settings.ai_provider = "gemini"
    from app.services.quiz_service import TextTooShortError, generate_questions

    lignes: list[dict] = []
    for fichier in fichiers:
        texte = fichier.read_text(encoding="utf-8")
        debut = time.perf_counter()
        try:
            source, questions = generate_questions(texte)
            valide = _quiz_json_valide(questions)
        except TextTooShortError:
            source, valide = "erreur", False
        duree = time.perf_counter() - debut
        lignes.append({"texte": fichier.name, "duree": duree,
                       "source": source, "valide": valide})
        print(f"{fichier.name} : {duree:.1f} s, source={source}, JSON valide={valide}")

    nb_valides = sum(1 for ligne in lignes if ligne["valide"])
    nb_fallback = sum(1 for ligne in lignes if ligne["source"] == "fallback")
    durees = [ligne["duree"] for ligne in lignes]
    temps_moyen = sum(durees) / len(durees)

    tableau = "\n".join(
        f"| {ligne['texte']} | {ligne['duree']:.1f} s | {ligne['source']} | "
        f"{'oui' if ligne['valide'] else 'non'} |"
        for ligne in lignes
    )
    RESULTAT.write_text(
        "# Métriques IA — QuizMaster\n\n"
        "## Résultats (mesurés par scripts/mesurer_ia.py)\n\n"
        "| Texte | Temps | Source | JSON valide |\n"
        "|---|---|---|---|\n"
        f"{tableau}\n\n"
        "## Synthèse\n\n"
        f"- JSON valides : {nb_valides}/{len(lignes)}\n"
        f"- Taux de repli sur le secours : {nb_fallback}/{len(lignes)}\n"
        f"- Temps moyen de génération : {temps_moyen:.1f} s\n"
        f"- Temps maximal de génération : {max(durees):.1f} s\n",
        encoding="utf-8",
    )
    print(f"Résultats écrits dans {RESULTAT}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
