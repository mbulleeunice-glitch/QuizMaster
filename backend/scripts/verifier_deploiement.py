"""Vérification d'un déploiement QuizMaster : /health, /ready et /docs.

Usage :
    python scripts/verifier_deploiement.py https://<service>.onrender.com

Affiche seulement OK ou l'erreur rencontrée (statut HTTP / message réseau).
Aucun jeton ni clé n'est utilisé ni affiché. Le premier appel peut prendre
environ une minute si le service gratuit Render était en veille.
"""

import sys

import httpx

DELAI_SECONDES = 180  # couvre le réveil du service gratuit Render


def verifier(url_base: str) -> bool:
    url_base = url_base.rstrip("/")
    ok = True
    for chemin, etiquette in (("/health", "santé"), ("/ready", "base de données"), ("/docs", "documentation Swagger")):
        url = url_base + chemin
        try:
            reponse = httpx.get(url, timeout=DELAI_SECONDES)
        except httpx.HTTPError as exc:
            print(f"{etiquette} ({url}) : ERREUR réseau ({type(exc).__name__})")
            ok = False
            continue
        if reponse.status_code == 200:
            print(f"{etiquette} ({url}) : OK (HTTP 200)")
        else:
            print(f"{etiquette} ({url}) : ERREUR (HTTP {reponse.status_code})")
            ok = False
    return ok


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage : python scripts/verifier_deploiement.py <URL-du-service>")
        return 2
    if not verifier(sys.argv[1]):
        return 1
    print("Déploiement vérifié : OK")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
