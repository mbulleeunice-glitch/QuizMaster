"""Le script de mesure ne doit jamais utiliser une clé sans autorisation explicite."""

import subprocess
import sys
from pathlib import Path

BACKEND_DIR = Path(__file__).resolve().parents[1]
SCRIPT = BACKEND_DIR / "scripts" / "mesurer_ia.py"


def test_mesurer_sans_autorisation_ne_charge_rien():
    result = subprocess.run(
        [sys.executable, str(SCRIPT)],
        capture_output=True, text=True, timeout=60, cwd=BACKEND_DIR,
    )
    assert result.returncode == 2
    assert "--autorise-reel" in result.stdout
    assert "Aucune configuration chargée" in result.stdout
