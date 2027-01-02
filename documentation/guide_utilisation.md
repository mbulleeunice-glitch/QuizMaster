# Guide d'utilisation — QuizMaster (étudiant)

> En production, l'application se connecte au backend Render en HTTPS
> (`https://quizmaster-backend.onrender.com/api/v1/`). En développement, la
> version debug se connecte à l'émulateur (`http://10.0.2.2:8000/api/v1/`).

## 0. L'indicateur de serveur (en haut de l'accueil)

Une pastille et un texte indiquent l'état du serveur : **vert**
« Serveur opérationnel », **orange** « Réveil du serveur en cours... »
(avec le temps écoulé : le serveur gratuit se réveille en environ une
minute), **rouge** « Serveur indisponible », **gris** « Vérification... »
ou « Pas de connexion Internet » (qui concerne votre appareil, pas le
serveur). Toucher la zone relance une vérification. Détail technique :
`documentation/disponibilite_serveur.md`.

## 1. Créer un compte et se connecter

Ouvrez l'application, touchez « Créer un compte », saisissez nom, e-mail et
mot de passe (8 caractères minimum), puis connectez-vous avec le même e-mail.
Si l'e-mail existe déjà ou si le mot de passe est incorrect, le message
affiché explique le problème ; un jeton expiré renvoie automatiquement à la
connexion.

## 2. Importer un cours

Depuis l'accueil, « Importer un cours » puis choisissez un fichier **PDF,
DOCX ou Markdown de 5 Mo maximum**. Erreurs possibles :

- format différent → « format non pris en charge » (415) ;
- fichier > 5 Mo → message « trop volumineux » (413) ;
- document sans texte exploitable → message de validation (422).

## 3. Générer et passer un quiz

Touchez un cours de la liste : l'application demande la génération de
5 questions. **La première requête peut prendre environ une minute** si le
serveur gratuit était en veille : un message l'indique, patientez, ne fermez
pas l'application. Si l'IA est indisponible, un quiz de secours complet est
proposé à la place (mention discrète en haut de l'écran) : vous pouvez
toujours réviser. Choisissez une proposition A à D pour chaque question,
« Suivant », puis « Valider et voir le résultat ».

## 4. Résultats

L'écran affiche le score, le total et le pourcentage, la correction de chaque
question (bonne réponse et explication) et, pour les questions fausses
uniquement, un conseil de révision.

## 5. Historique et statistiques

« Historique et statistiques » (accueil ou écran de résultat) : nombre de
tentatives, moyenne, meilleur score et historique des quiz. Hors connexion,
le dernier relevé enregistré sur l'appareil est affiché avec la mention
« données affichées depuis le cache local » ; le bouton « Réessayer » relance
la synchronisation.

## 6. Mode hors connexion : ce qui fonctionne sans Internet

Disponible hors connexion : l'**historique et les statistiques déjà
enregistrés** sur l'appareil (cache SQLite local, toujours signalés par la
mention « données affichées depuis le cache local »). Nécessite Internet :
l'inscription, la connexion, l'import de cours, la génération de quiz, la
soumission et toute synchronisation. Un résultat uniquement local n'est
jamais présenté comme synchronisé avec le serveur ; le bouton
« Réessayer » relance la synchronisation dès que le réseau revient.

## 7. Si le serveur met du temps à répondre

1. Attendez jusqu'à environ une minute (réveil du serveur gratuit).
2. Vérifiez votre connexion Internet.
3. Réessayez avec le bouton proposé : vos réponses saisies dans un quiz sont
   conservées sur l'écran tant que l'envoi n'a pas réussi.
