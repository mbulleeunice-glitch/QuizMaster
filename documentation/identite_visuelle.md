# Identité visuelle — QuizMaster (AI Learning Experience)

## Direction artistique

QuizMaster se présente comme un produit EdTech premium : fond bleu nuit
profond, bleu électrique et cyan lumineux pour l'énergie, violet
technologique pour les surfaces de marque, blanc cassé et gris bleuté au
quotidien. Dégradés diagonaux sobres (nuit → électrique → violet), aucun
effet néon excessif. Modes clair et sombre harmonisés (DayNight).

## Icône et logo

- **Concept** : un **Q** stylisé — anneau cyan ouvert en bas à droite, queue
  courte recourbée — accompagné d'une étincelle blanche (intelligence) et de
  trois nœuds discrets sur l'anneau (connexions neuronales). Fond dégradé
  nuit→violet. Lisible en petite taille, aucune autre symbolique superflue.
- **Déclinaisons** : PNG legacy par densité (`mipmap-mdpi` → `xxxhdpi`,
  `ic_launcher`/`ic_launcher_round`) ; icône adaptative Android 8+
  (`mipmap-anydpi-v26`, premier plan vectoriel `@drawable/ic_launcher_foreground`
  dans la zone sûre, fond `@drawable/ic_launcher_background`) ; variante
  monochrome thématique Android 13+ (`mipmap-anydpi-v33` +
  `@drawable/ic_launcher_monochrome`).
- **Logo applicatif** (`@drawable/ic_logo_quizmaster`, fond transparent) :
  même Q, utilisé sur le splash, la connexion et l'inscription.

## Design system

Centralisé dans `res/values/` (et `values-night/`) :

- `colors.xml` : `qm_night`, `qm_electric`, `qm_cyan`, `qm_violet`,
  `qm_background`, `qm_surface`, `qm_surface_variant`, `qm_on_background`,
  `qm_on_surface_variant`, `qm_outline`, `qm_brand`, `qm_on_brand`, et les
  sémantiques `qm_success` / `qm_warning` / `qm_error` / `qm_neutral_dot`.
- `dimens.xml` : espacements (4→32 dp), rayons (8/14/20 dp + pill), textes,
  zones tactiles minimales 48 dp.
- `themes.xml` : `Theme.QuizMaster` (DayNight, sans barre d'action) et
  `Theme.QuizMaster.Splash` (fond dégradé).
- `styles.xml` : `QmTextTitle/Subtitle/Body/Caption`, `QmCard`,
  `QmButtonPrimary/Secondary`, `QmInput`.
- `drawable/` (+ `drawable-night/` pour `bg_card`) : `bg_gradient_brand`,
  `bg_card`, `bg_button_primary` (ripple), `bg_button_secondary`,
  `bg_input`, `bg_option_selector`, `bg_avatar`, icônes vectorielles
  (`ic_eye`, `ic_eye_off`, `ic_home_nav`, `ic_stats_nav`, `ic_profile_nav`,
  `ic_upload`) et le logo.

## Écrans

Splash (logo animé en fondu, signature « Learn smarter. Challenge
yourself. ») → connexion/inscription en carte (œil de visibilité du mot de
passe, progression visible pendant l'appel) → accueil en tableau de bord
(carte statut serveur, salutation + avatar, carte dégradée « Créer un quiz
avec l'IA », compteur de cours, liste en cartes, état vide) → quiz
(progression, propositions en cartes sélectionnables, confirmation avant
validation) → résultats (anneau `CircleScoreView`, correction en carte) →
statistiques/historique (cartes, état vide, cache signalé) → profil
(compte réel du backend, version, déconnexion). Navigation inférieure
partagée Accueil / Statistiques / Profil (`layout_bottom_nav`,
`BottomNav.bind`), l'indicateur de disponibilité étant inchangé dans son
comportement (`ServerHealthMonitor`/`ServerAvailability` non réécrits,
seule sa présentation dans la carte statut a été intégrée au design).
Génération IA : dialogue horodaté faisant défiler des étapes au présent,
sans jamais annoncer une étape terminée avant la réponse du serveur.
