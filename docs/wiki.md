# Wiki des fonctionnalités de Foteli

Prise en main pas à pas. Ce texte est aussi affiché dans l'appli : bouton « Aide » de l'espace enseignant.

**Sommaire**
1. [Installer et démarrer](#1-installer-et-démarrer)
2. [Entrer et sortir de l'espace enseignant](#2-entrer-et-sortir-de-lespace-enseignant)
3. [La classe : élèves et avatars](#3-la-classe--élèves-et-avatars)
4. [Les ateliers](#4-les-ateliers)
5. [La séance avec les enfants](#5-la-séance-avec-les-enfants)
6. [Le mode classe](#6-le-mode-classe)
7. [Les photos : suivi et tri](#7-les-photos--suivi-et-tri)
8. [Sauvegarder et restaurer](#8-sauvegarder-et-restaurer)
9. [Confidentialité et fin d'année](#9-confidentialité-et-fin-dannée)
10. [Problèmes fréquents](#10-problèmes-fréquents)

---

## 1. Installer et démarrer
- Télécharger Foteli depuis la tablette : [page des versions sur GitHub](https://github.com/Ploufty/Ploufty-appli-validation-atelier/releases/latest/download/foteli.apk) (détails : [installer et tester](installer-et-tester.md)).
- Premier lancement :
  1. **« Créer ma classe »** ;
  2. choisir un **code PIN** à 4 chiffres (les codes trop simples sont refusés) ;
  3. noter le **code de secours** à 8 chiffres et le ranger hors de la classe ;
  4. donner un **nom à la classe** ;
  5. autoriser l'**appareil photo**.
- Nouvelle tablette : choisir **« Restaurer une sauvegarde »** au lieu de « Créer ma classe » (voir § 8).

## 2. Entrer et sortir de l'espace enseignant
- **Entrer** : sur l'accueil des élèves, appui de 3 secondes dans le coin en haut à droite, puis le code PIN. Ce geste est expliqué une seule fois, au premier passage, et rien ne le signale aux enfants.
- **Sortir** : bouton jaune **« Donner aux enfants »** : il ouvre l'accueil des élèves et verrouille la tablette (voir § 6). Sans action, l'espace se referme seul après 5 minutes (désactivable dans Réglages › Pendant la classe).
- **PIN oublié** : « Code oublié ? » sous le clavier, puis le code de secours, puis un nouveau PIN.

## 3. La classe : élèves et avatars
- **Ajouter toute la classe d'un coup** : Élèves › « Ajouter des élèves », un prénom par ligne. Pour choisir tout de suite l'image d'un seul élève : « Un seul élève, avec son image ». Chaque élève reçoit un avatar différent.
![Les 32 avatars fournis](images/avatars.png)

- **Voir ses photos** : touchez sa carte, puis « Voir ses photos ».
- **Représentation d'un élève** : touchez sa carte, puis choisissez :
  - **un avatar** (32 fournis, ceux déjà donnés sont grisés) ;
  - **sa photo**, facultative : la prendre ou l'importer depuis la tablette. Privilégiez l'avatar, un visage est une donnée plus sensible ;
  - **son prénom en grand**, pour les élèves qui le reconnaissent.
- **Vos propres avatars** : Réglages › Avatars › « Ajouter des avatars ». Préparez des images PNG carrées, fond transparent. Un avatar non donné peut être retiré.
- **Supprimer un élève** : en bas de sa fiche, zone rouge. Il faut retaper son prénom, et ses photos sont effacées avec lui.

## 4. Les ateliers
- **Créer** : Ateliers › « Nouvel atelier », puis trois étapes sur le même écran :
  1. **Son nom** : « OK » sur le clavier le referme.
  2. **Ce que voient les enfants** : le mieux est de **photographier le modèle** à reproduire ; sinon, « Autre image » propose des illustrations. « L'enfant se photographie lui-même » utilise la caméra avant, pour une posture ou un mime.
  3. **Ce qu'ils apprennent** : tapez un mot, même un mot de la classe (« kapla », « perles », « peinture »), puis touchez une compétence pour l'ajouter ou la retirer. Sans rien taper, Foteli propose celles de vos autres ateliers. « Tout le programme » les parcourt par domaine, et le menu PS, MS, GS choisit les niveaux.
- **Enregistrer** : « Enregistrer et montrer aux enfants » (l'atelier apparaît tout de suite chez eux), ou « Garder caché » pour le préparer à l'avance. Les boutons sont en haut de l'écran (en bas sur un petit écran).
- **Supprimer** : dans l'atelier, bouton « ••• », puis retaper son nom. Ses photos sont effacées avec lui ; pour les garder, archivez plutôt l'atelier.
- **Quitter sans enregistrer** : si l'atelier a changé, Foteli demande confirmation avant de quitter l'éditeur. Seule la fermeture automatique (5 min sans action) ne demande rien.
- **Au quotidien** : les ateliers sont rangés en deux groupes, « Montrés aux enfants » et « Cachés pour l'instant ». L'interrupteur fait passer un atelier de l'un à l'autre ; « Tout cacher » en fin de séance.
- **Modifier** : touchez la carte de l'atelier.
- **Le bouton « ••• »** d'une carte : « Dupliquer » pour une variante (Puzzle 6 → Puzzle 12), « Garder comme modèle », « Archiver ».
- **Plus de 6 cartes montrées** : un avertissement s'affiche, parce que les cartes deviennent petites pour les enfants.
- **Archiver** un atelier terminé : il quitte la liste et n'est plus montré aux enfants, ses photos restent dans le suivi. Il se retrouve dans « Ateliers archivés » (bouton « Afficher ») ; « Désarchiver » ou « Enregistrer et montrer aux enfants » le fait revenir.
- **Modèles d'ateliers** : « Garder comme modèle » (bouton « ••• ») en garde une copie (titre, image, compétences, caméra) dans « Mes modèles d'ateliers ». « Créer l'atelier » en refait un atelier, à modifier puis montrer aux enfants : pratique d'une année sur l'autre. Les modèles ne sont jamais montrés aux enfants et sont inclus dans la sauvegarde.

## 5. La séance avec les enfants
1. L'enfant touche **son avatar**.
2. Il touche **la carte de son atelier**. Quatre images en haut montrent où il en est, et une coche verte marque les ateliers qu'il a déjà faits (il peut les refaire).
3. Il prend la photo avec l'un des **deux gros déclencheurs**. Si l'atelier a une **photo du modèle**, elle apparaît en transparence sur l'écran : l'enfant cadre sa réalisation de la même façon.
4. Il regarde sa photo : **✅** pour la garder, **↻** pour la refaire. Si la photo est **trop sombre** (lune) ou **floue**, un pictogramme jaune s'affiche et **↻** grossit doucement ; l'enfant peut quand même la garder.
5. Une grande coche verte s'affiche, puis l'appli revient à l'accueil.
- **Photo libre** (Réglages › Pendant la classe) : un bouton violet « Photo libre » ; les photos vont dans **Souvenirs**.
- **La lune qui dort** : aucun atelier montré et photo libre coupée, ou appareil photo non autorisé.
- **Sécurité** : 1 minute sans toucher ramène à l'accueil, et une photo non gardée est effacée.

## 6. Le mode classe
- **Avant la première fois** :
  1. mettre un code de verrouillage sur la tablette ;
  2. activer « Épinglage d'application » et « Demander le code avant de retirer l'épinglage » (Paramètres › Sécurité ; le chemin varie selon la marque).
- **Lancer** : « Donner aux enfants », puis confirmer la fenêtre d'Android. La première fois, Foteli demande si la tablette doit être verrouillée. Les boutons Accueil et Applis récentes sont bloqués.
- **Quitter** : espace enseignant (geste caché + PIN), puis « Déverrouiller ».
- **Sans verrouillage** : Réglages › Pendant la classe › désactiver « Verrouiller la tablette ».
- **Option** : écran toujours allumé pendant le mode classe (Réglages › Pendant la classe).

## 7. Les photos : suivi et tri
- **Tableau** : les élèves en lignes, les ateliers montrés en colonnes. « ✓ Voir la photo » ouvre la photo ; sinon, l'atelier est « à faire ». La case « Reste à faire » ne garde que les élèves qui n'ont pas tout fait.
- **Par atelier** : « 5/12 élèves sont passés », avec les filtres « Pas encore passés » et « Déjà passés ».
- **Par élève** : ses photos rangées par atelier, avec la date.
- **Périodes P1 à P5** : chaque photo est rangée dans la période en cours. Le menu « Toute l'année » (ou Période 1 à 5) filtre le suivi, les ateliers et les élèves. La période se déduit du mois (sept-oct P1, nov-déc P2, janv-févr P3, mars-avr P4, mai-juin P5) ; Réglages › Ma classe permet de la choisir si vos vacances tombent autrement.
- **Photo en grand** : élève, atelier, date et heure, compétences au moment de la photo. « Supprimer cette photo » se trouve dans la zone rouge.

## 8. Sauvegarder et restaurer
- **Première fois** : Réglages › Sauvegarde, choisir le **mot de passe de sauvegarde** (8 caractères minimum). Notez-le à côté du code de secours : sans lui, les sauvegardes sont illisibles.
- **Sauvegarder** : « Sauvegarder ma classe », puis choisir l'emplacement (clé USB, dossier de la tablette). Le fichier `.foteli` est chiffré et ne s'ouvre que dans Foteli.
- **Rappel** : une ligne s'affiche en haut de l'onglet Élèves après 14 jours sans sauvegarde. Foteli ne sauvegarde jamais tout seul.
- **Restaurer** : Réglages › Sauvegarde › « Restaurer », ou depuis l'écran de bienvenue d'une nouvelle tablette. Il faut le mot de passe, puis une confirmation, et tout est remplacé. Le PIN n'est jamais dans la sauvegarde.

## 9. Confidentialité et fin d'année
- **Réglages › Confidentialité** : ce qui est stocké, où, combien de temps, qui contacter.
- **Photos de plus d'un an** : un rappel s'affiche, avec un bouton pour les effacer.
- **Fin d'année** (juin à août) : un rappel propose de sauvegarder, puis de tout effacer (Réglages › « Tout effacer », taper EFFACER puis le PIN).
- **Démarches RGPD** : voir l'[analyse de conformité](rgpd/analyse-conformite.md) du projet.

## 10. Problèmes fréquents
- **Trop de codes PIN faux** : après 5 erreurs, l'accès est bloqué 1 minute, puis 5, puis 15. Le code de secours est bloqué aussi pendant ce délai.
- **L'appareil photo ne marche pas** : bandeau jaune de l'espace enseignant › « Autoriser l'appareil photo ».
- **Un enfant est sorti de l'appli** : utilisez le mode classe (§ 6).
- **Les photos sont-elles dans la galerie ?** Non, jamais. Elles restent dans l'espace privé de Foteli.
- **Foteli envoie-t-il quelque chose sur Internet ?** Non : l'appli n'a pas l'autorisation d'utiliser Internet.
- **Désinstaller Foteli efface tout** : sauvegardez avant. Tant que l'appli est en version de test, chaque mise à jour demande une désinstallation : sauvegardez, réinstallez, puis restaurez.
- **Mot de passe de sauvegarde perdu** : les anciennes sauvegardes sont illisibles. Choisissez un nouveau mot de passe (« Changer le mot de passe ») et refaites une sauvegarde.
- **PIN et code de secours perdus** : réinstallez Foteli, puis restaurez la dernière sauvegarde.
