# Journal des changements de contrat d'API

## 2027-01-01 — `advice` dans la correction, `BAD_REQUEST` documenté

- `POST /quizzes/{id}/submit` : chaque correction reçoit un champ `advice`
  (conseil de révision, une phrase, 300 caractères maximum). Il est présent
  uniquement pour les questions fausses et vaut `null` pour les bonnes
  réponses. Aucun `advice` n'est exposé par `generate` ni par `GET /quizzes/{id}`,
  et la bonne réponse n'y apparaît toujours pas.
- La génération exige désormais un `advice` non vide par question dans la
  sortie de l'IA (prompt `quiz_v2`) ; à défaut, la validation échoue et le
  quiz de secours prend le relais.
- Le code `BAD_REQUEST` (400, route `submit`) est ajouté au tableau des codes
  métier du contrat (il était déjà renvoyé par le backend).

## 2026-12-30 — Code métier du 400 sur `POST /api/v1/quizzes/{id}/submit`

**Proposition à MBULE : ajouter BAD_REQUEST (400) au contrat d'API pour la soumission incomplète.**

### Contexte

`documentation/contrats_api.md` impose bien un **400** lorsque la soumission est
incomplète ou incohérente, mais le tableau « Codes métier utilisés » ne définit
aucun code pour le 400 : `VALIDATION_ERROR` y est explicitement réservé au **422**
(« Corps de requête invalide »). Le backend renvoyait donc un 400 portant le code
`VALIDATION_ERROR`, ce qui contredit la table du contrat.

### Changement appliqué

| | Avant | Après |
|---|---|---|
| HTTP | 400 | 400 (inchangé) |
| `code` | `VALIDATION_ERROR` | `BAD_REQUEST` |
| `detail` | « Nombre de réponses incorrect », etc. | inchangé |

`BAD_REQUEST` est la valeur que `app/core/errors.py` associe déjà au 400 dans sa
table `STATUS_CODES` : le backend ne fait que s'y conformer. Aucun autre code ni
aucune autre route n'a été modifié (le 422 `VALIDATION_ERROR` de la génération et
de l'extraction reste tel quel).

### Impact

- `tests/test_quizzes_submit.py::test_submit_incomplete_answers_is_400` mis à jour.
- Le client Android doit lire `code == "BAD_REQUEST"` pour ce cas précis.
