# Les protocoles TCP et IP

Le protocole IP (Internet Protocol) permet d'acheminer des paquets de données d'un ordinateur à un autre sur un réseau. Chaque machine connectée possède une adresse IP qui l'identifie de manière unique sur le réseau. Dans sa version IPv4, une adresse est codée sur 32 bits, soit quatre nombres compris entre 0 et 255 séparés par des points. La version IPv6 utilise 128 bits pour répondre au manque d'adresses IPv4.

Le protocole TCP, qui fonctionne au-dessus d'IP, garantit une transmission fiable et ordonnée des données. Avant d'envoyer des données, les deux machines établissent une connexion grâce à une poignée de main en trois étapes. TCP numérote les segments, demande confirmation de réception et retransmet ceux qui ont été perdus. Il contrôle aussi le débit d'envoi afin d'éviter la congestion du réseau.

À l'inverse, UDP est un protocole sans connexion : il envoie les données sans garantie de réception ni d'ordre. UDP est plus rapide et convient aux applications où la vitesse compte plus que la perfection, comme la diffusion vidéo ou la voix sur IP. Le choix entre TCP et UDP dépend donc des besoins de l'application : fiabilité pour TCP, rapidité pour UDP.
