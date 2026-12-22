# Foteli — le projet en bref

## Pourquoi
En maternelle, garder la trace des réalisations d'ateliers (puzzles, constructions, graphisme…) prend du temps à l'enseignant. **Foteli** laisse les élèves de 4-5 ans, qui ne lisent pas, photographier eux-mêmes leur réalisation. Chaque photo est rangée automatiquement par élève, atelier et compétence du programme du cycle 1. L'enseignant voit d'un coup d'œil qui est passé à quel atelier, et peut ensuite exploiter les photos pour le suivi des apprentissages.

## Les principes (non négociables)
- **Simplicité côté enfant** : 4 touchers, aucun texte à lire, grosses cartes, repères fixes.
- **Local d'abord** : tout reste sur la tablette. Ni compte, ni cloud, ni publicité, ni statistiques.
- **Vie privée dès la conception** : prénom seulement, photos hors galerie, sans métadonnées.
- **Pratique pour l'adulte** : un minimum de gestes, des réglages clairs, aucune suppression sans confirmation explicite.

## Qui a fait quoi
| Apports de l'enseignant (porteur du projet) | Développement (Claude, assistant de code) |
|---|---|
| Le besoin, le cahier des charges et ses principes | La traduction du cahier des charges en parcours, données et choix techniques (`docs/v0/`) |
| Les décisions à chaque étape (périmètre, ergonomie, priorités) | Le code de l'application Android (Kotlin, Jetpack Compose) |
| Le référentiel de compétences et le programme 2025 | L'intégration du référentiel (493 compétences) et la recherche avec les mots de la classe |
| Les 32 avatars dessinés (planche : [`images/avatars.png`](images/avatars.png)) | Leur intégration et l'ajout d'avatars depuis la tablette |
| La palette « Lagon sobre », les tests sur tablette, les retours d'usage | Les écrans, l'accessibilité, les tests automatiques, la fabrication de l'APK |
| L'exigence RGPD et Éducation nationale | L'analyse de conformité (`docs/rgpd/`) et les ajouts de confidentialité |

## Ce que fait l'appli aujourd'hui (version 0.8)
- **Côté enfant** : choisir son avatar, son atelier, prendre la photo, la garder ✅ ou la refaire ↻, bravo. Mode libre « Souvenirs ».
- **Côté enseignant** :
  - classe (avatars, photos d'élèves, ajout groupé) ;
  - ateliers (recherche de compétences, photo du modèle, activer, dupliquer) ;
  - photos (tableau de suivi, qui est passé, tri) ;
  - sauvegarde chiffrée et restauration ;
  - mode classe ;
  - aide intégrée.

Le détail est dans le **wiki** : [`docs/wiki.md`](wiki.md).

## Sécurité
| Risque | Protection |
|---|---|
| Fuite de données par Internet | L'appli **n'a pas la permission Internet**. C'est vérifié automatiquement à chaque compilation. |
| Photos visibles par d'autres applis | Photos dans l'espace privé de l'appli, jamais dans la galerie ; captures d'écran interdites dans l'appli. |
| Enfant qui entre dans l'espace enseignant | Geste caché de 3 s + code PIN. Le PIN n'est stocké que sous forme d'empreinte. Blocage de 1, puis 5, puis 15 minutes après 5 erreurs. |
| Enfant qui sort de l'appli | « Mode classe » : épinglage d'écran d'Android. |
| Code PIN oublié | Code de secours de 8 chiffres, à garder hors de la classe. |
| Tablette perdue ou cassée | Sauvegarde dans un seul fichier, **chiffré** (AES-256), avec un mot de passe gardé dans le coffre-fort de clés d'Android. |
| Fichier de sauvegarde piégé | Lecture contrôlée : noms de fichiers vérifiés, chaque bloc authentifié. |
| Copie de l'appli à Google | La sauvegarde automatique d'Android est désactivée. |
| APK modifiée | APK fabriquée uniquement par GitHub Actions, à partir du code public. Signature par une clé gardée dans les secrets du dépôt (à configurer). |

## RGPD
Voir [`docs/rgpd/analyse-conformite.md`](rgpd/analyse-conformite.md).
- **Responsable du traitement** : l'IA-DASEN ; à faire valider par le DPD académique.
- **Base légale** : mission d'intérêt public, à confirmer par le DPD ; autorisation des parents pour toute photo où un enfant est reconnaissable.
- **Familles** : un modèle de note d'information est fourni.
- **Mentions légales** : [`docs/mentions-legales.md`](mentions-legales.md), affichées dans Réglages › Confidentialité.
- **Dans l'appli** : panneau « Confidentialité », effacement des photos de plus d'un an, rappel de fin d'année.

## Technique
- **Android 13+**, Kotlin, Jetpack Compose, Room (base locale), CameraX.
- **Dépendances** : uniquement des bibliothèques Google/AndroidX. Polices Fredoka et Atkinson Hyperlegible, sous licence libre OFL.
- **Fabrication** : GitHub Actions compile, lance les tests, vérifie l'absence d'accès Internet, publie l'APK et des captures sur la page Releases.
- **Code** : public, tous droits réservés (`LICENSE`).

## Et ensuite
Plan de route dans [`docs/a-faire.md`](a-faire.md) :
- 0.9 fiabilité ;
- 0.10 repère de cadrage et détection du flou ;
- 0.11 modèles d'ateliers et périodes ;
- 0.12 « Je raconte » ;
- 0.13 planches d'export.
