from types import SimpleNamespace


def get_current_user():
    # Provisoire : un utilisateur fictif pour tester sans JWT
    return SimpleNamespace(id="00000000-0000-0000-0000-000000000001")