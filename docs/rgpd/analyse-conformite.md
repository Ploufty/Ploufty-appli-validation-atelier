# Foteli — Analyse de conformité RGPD (Éducation nationale)

> Document de travail à soumettre au **délégué à la protection des données (DPD) académique**.
> Il ne remplace pas son avis : en école primaire, c'est l'**IA-DASEN** qui est responsable des traitements, pas l'enseignant seul.

## 1. Le traitement en une phrase

Des élèves de maternelle photographient leurs productions d'ateliers sur une tablette ; chaque photo est rangée par élève, atelier et compétence du programme, pour le suivi des apprentissages par l'enseignant. **Tout reste sur la tablette**, sauf la sauvegarde chiffrée que l'enseignant crée lui-même : aucun serveur, aucun compte, aucune connexion Internet.

Mis à jour le 22/12/2026 d'après le code de la 0.11.0. Texte affiché dans l'appli : [`docs/mentions-legales.md`](../mentions-legales.md).

## 2. Ce qui est déjà conforme (points forts)

| Exigence RGPD | Dans Foteli |
|---|---|
| Minimisation (art. 5.1.c) | Prénom seulement : ni nom, ni date de naissance, ni adresse, ni contact des parents. |
| Pas de transfert, pas de sous-traitant (art. 28, 44) | L'appli n'a **pas la permission Internet** (vérifié à chaque compilation). Aucun service tiers, aucune publicité, aucune mesure d'audience. |
| Photos hors galerie | Appareil photo intégré : les photos ne vont jamais dans la galerie ni dans un cloud. |
| Métadonnées | Photos réencodées : ni modèle de tablette, ni position, ni date EXIF. |
| Sécurité (art. 32) | Espace enseignant protégé par PIN (empreinte PBKDF2, blocage progressif) ; captures d'écran interdites ; sauvegarde Android/Google désactivée ; données sur le stockage chiffré d'Android (utile seulement si la tablette a un code de verrouillage). |
| Sauvegarde | Fichier unique chiffré (AES-256), mot de passe gardé dans le coffre-fort de clés d'Android, emplacement choisi par l'enseignant. |
| Effacement (art. 17) | Suppression d'une photo, d'un élève (avec ses photos), d'un atelier, ou de toute la classe (« Tout effacer » ; les sauvegardes restent : § 7, point 3). |
| Transparence du code | Code source public : auditable par le DPD ou le RSSI. |

## 3. Ce qu'il faut encore faire

### A. Démarches administratives (hors appli)
1. **Inscription au registre des traitements** de l'académie, via le DPD académique (fiche ci-dessous, § 5).
2. **Analyse d'impact (AIPD)** : à faire valider par le DPD. Les élèves sont des personnes vulnérables (critère CNIL) ; un second critère (évaluation des apprentissages, photos de visages) peut la rendre obligatoire. La CNIL la demande dès que deux de ses neuf critères sont remplis : la considérer comme probable. Ce document en fournit la base.
3. **Information des familles** (art. 13) : note remise aux parents en début d'année (modèle § 6). Base légale : mission d'intérêt public d'enseignement (art. 6.1.e), donc pas de consentement au sens du RGPD ; le DPD confirme. Le droit à l'image est une question distincte (point 4).
4. **Droit à l'image** : la circulaire n° 2003-091 demande l'autorisation expresse des parents pour **toute prise de vue** d'un élève, pas seulement pour une diffusion. Faire signer une autorisation avant d'utiliser la photo d'élève, la caméra avant ou le mode libre. Une photo de la réalisation seule, sans enfant reconnaissable, n'est pas concernée. Une **diffusion** (blog, ENT, exposition) demande une autorisation qui la prévoit. *(Corrige la version précédente, qui limitait l'autorisation à la diffusion.)*
5. **Validation de l'installation** : une APK installée hors Play Store sur une tablette de l'école peut nécessiter l'accord du RSSI ou de la collectivité propriétaire de la tablette.

### B. Évolutions de l'appli recommandées
R1, R2 et R4 sont faites. Les points relevés dans la 0.11 sont au § 7.

| # | Évolution | Pourquoi | Priorité |
|---|---|---|---|
| R1 | **Durée de conservation** : rappel de fin d'année scolaire (« Tout effacer ou sauvegarder ? ») et proposition d'effacer les photos de plus de 12 mois | Limitation de la conservation (art. 5.1.e) | Haute |
| R2 | **Écran « Confidentialité »** dans Réglages : ce qui est stocké, où, combien de temps, qui contacter | Transparence (art. 12-13) | Haute |
| R3 | **Export des données d'un élève** (ses photos et compétences) pour répondre à une demande d'accès d'une famille | Droit d'accès (art. 15) | Moyenne (avec l'export PDF) |
| R4 | **Photo de l'élève comme représentation** : la marquer comme facultative, avatar par défaut, rappel « privilégiez un avatar » | Minimisation : un visage est plus sensible qu'un avatar | Haute (texte seulement) |
| R5 | **Visages d'autres enfants** sur les photos libres (Souvenirs) : rappel à l'enseignant de trier ; floutage (FACEPRIVACY) plus tard | Minimisation | Moyenne |
| R6 | **Mode classe et PIN obligatoires** en classe : le rappeler dans l'aide | Sécurité | Basse (documentation) |

## 4. Risques et mesures (base de l'AIPD)

| Risque | Gravité | Mesures en place | Mesure restante |
|---|---|---|---|
| Tablette perdue ou volée | Élevée (photos d'enfants) | Données privées de l'appli, chiffrement Android si la tablette a un code, PIN Foteli | Imposer un code de verrouillage sur la tablette (procédure mode classe) |
| Enfant qui accède à l'espace enseignant | Faible | Geste caché + PIN + blocage | — |
| Fichier de sauvegarde égaré | Moyenne | Chiffré AES-256, mot de passe | Conseiller une clé USB rangée à l'école |
| Conservation trop longue | Moyenne | « Tout effacer », rappels de fin d'année et à un an | Supprimer aussi les fichiers de sauvegarde (procédure) |
| Diffusion non autorisée d'images | Moyenne | Aucune fonction de partage | Rappel dans l'export futur |

## 5. Fiche pour le registre des traitements (à remplir avec le DPD)

- **Nom** : Foteli — suivi photographique des ateliers en maternelle.
- **Responsable** : IA-DASEN de … (pour l'école …). **Utilisateur** : enseignant(e) de la classe.
- **Finalité** : suivi des apprentissages et des compétences du cycle 1 à partir des productions d'élèves.
- **Base légale** : mission d'intérêt public (art. 6.1.e RGPD, Code de l'éducation).
- **Personnes concernées** : élèves de la classe.
- **Données** : prénom, nom de la classe, avatar ou photo de l'élève (facultative), photos de productions, date et heure, compétences du programme associées.
- **Destinataires** : l'enseignant(e) de la classe uniquement.
- **Transferts hors UE** : aucun. **Sous-traitant** : aucun (logiciel local, sans serveur).
- **Durée de conservation** : année scolaire en cours, au plus la durée du cycle 1 ; effacement en fin d'année (« Tout effacer »).
- **Sécurité** : voir § 2.

## 6. Modèle de note d'information aux familles

À compléter et à faire valider par le DPD avant distribution. Les mentions suivent l'article 13 du RGPD.

> **Foteli, l'application photo de la classe**
>
> Cette année, la classe utilise **Foteli**, une application installée sur la tablette de la classe. Les enfants y photographient eux-mêmes leurs réalisations d'ateliers (puzzles, constructions, dessins…), pour que l'enseignant(e) suive leurs apprentissages.
> - **Données** : le prénom de votre enfant, un avatar (ou sa photo si vous l'autorisez), les photos de ses réalisations, leur date et les compétences travaillées.
> - **Où** : sur la tablette de la classe, et dans une sauvegarde chiffrée conservée par l'école. Rien n'est publié ni envoyé sur Internet.
> - **Qui y a accès** : l'enseignant(e) de la classe.
> - **Durée** : l'année scolaire ; tout est effacé au plus tard le dernier jour de l'année scolaire.
> - **Base légale** : mission d'intérêt public d'enseignement (article 6.1.e du RGPD).
> - **Vos droits** : voir, corriger ou faire effacer ces données, en limiter l'usage, ou vous opposer à leur utilisation pour une raison liée à la situation de votre enfant. Adressez-vous à l'enseignant(e) ou à la direction de l'école.
> - **Responsable du traitement** : IA-DASEN de …, adresse … . **Délégué à la protection des données** : … (adresse électronique du DPD académique).
> - **Réclamation** : CNIL, www.cnil.fr.
>
> **Photos où mon enfant est reconnaissable** (usage dans la classe seulement, aucune diffusion) :
> ☐ j'autorise ☐ je n'autorise pas. Un refus ne change rien aux activités de l'enfant : il aura un avatar et seules ses réalisations seront photographiées.
>
> Nom de l'enfant : … Date : … Signature du ou des responsables légaux : …

## 7. Points d'attention relevés dans la 0.11

### Dans l'appli
| # | Constat (vérifié dans le code) | Amélioration | Priorité |
|---|---|---|---|
| 1 | Dans la 0.11.0, une sauvegarde ouverte mais non restaurée laisse ses photos **déchiffrées** dans le cache privé de l'appli (`cacheDir/restauration`). | **Corrigé** pour la version suivante : effacées en quittant l'écran et au démarrage. | Fait, à tester |
| 2 | Dans la 0.11.0, « Tout effacer » ne supprime ni les **avatars ajoutés** (qui peuvent être des photos d'enfants) ni le nom de la classe. | **Corrigé** pour la version suivante. | Fait, à tester |
| 3 | Les fichiers de sauvegarde survivent à l'effacement et contiennent toute la classe. | **Averti** dans la zone rouge ; leur suppression reste à faire par l'enseignant. | Fait, à tester |
| 4 | Le sélecteur de fichiers d'Android peut proposer un **cloud** (Drive…) comme emplacement de sauvegarde. | Avertir avant d'enregistrer : clé USB ou ordinateur de l'école. | Moyenne |
| 5 | Répondre à une demande d'accès : pas d'export des photos d'un élève. | R3, avec les planches. | Moyenne |
| 6 | Rien ne vérifie que la tablette a un code de verrouillage. | Rappel dans Réglages. | Moyenne |
| 7 | Une photo d'élève importée depuis la galerie y reste après l'import. | Conseiller de la supprimer, ou de la prendre dans Foteli. | Basse |

### Hors de l'appli
| # | À faire | Qui |
|---|---|---|
| 8 | Consulter le DPD académique **avant** l'usage avec de vrais élèves : registre, AIPD, base légale. | Etienne et la direction de l'école |
| 9 | Remettre la note du § 6 et recueillir les autorisations d'image. | École |
| 10 | Ajouter la clé de signature dans GitHub : sans elle, chaque mise à jour oblige à désinstaller, donc à perdre les données. | Etienne |
| 11 | Avant « Je raconte » (audio) : refaire cette analyse, la voix étant une nouvelle donnée. | Projet |

## 8. Informations à compléter
- Éditeur (décidé le 22/12/2026) : rester sous le nom « Ploufty », tant que l'appli est non professionnelle. La LCEN (art. 1-1) permet à un éditeur **non professionnel** de ne publier que son hébergeur, si celui-ci connaît son identité.
- **Reste à fournir avant diffusion** : adresse électronique de contact, créée pour Foteli (elle sera publique).
- École, département (IA-DASEN) et son adresse, adresse du DPD académique : à remplir dans la note (§ 6) avant de la distribuer.
- École privée : le responsable du traitement n'est pas l'IA-DASEN ; à préciser avec l'établissement.

## 9. Sources
- RGPD, articles 13, 17, 20 et 21 : https://www.cnil.fr/fr/reglement-europeen-protection-donnees/chapitre3
- AIPD, critères de la CNIL : https://www.cnil.fr/fr/ce-quil-faut-savoir-sur-lanalyse-dimpact-relative-la-protection-des-donnees-aipd
- DASEN responsable dans le premier degré, consultation du DPD : https://eduscol.education.gouv.fr/4935/delegues-la-protection-des-donnees-dpd
- Conseils aux enseignants : https://education.gouv.fr/RGPD
- Photographie d'élèves, circulaire n° 2003-091 (BO n° 24 du 12 juin 2003) : https://www.education.gouv.fr/bo/2003/24/MENE0301227C.htm
- Image d'un élève, réponse de la CNIL : https://www.cnil.fr/fr/cnil-direct/question/mon-enfant-ete-pris-en-photo-lecole-puis-je-mopposer-lutilisation-de-son-image
- LCEN, article 1-1 : https://www.legifrance.gouv.fr/loda/id/JORFTEXT000000801164/
