# Foteli — Analyse de conformité RGPD (Éducation nationale)

> Document de travail à soumettre au **délégué à la protection des données (DPD) académique**.
> Il ne remplace pas son avis : en école primaire, c'est l'**IA-DASEN** qui est responsable des traitements, pas l'enseignant seul.

## 1. Le traitement en une phrase

Des élèves de maternelle photographient leurs productions d'ateliers sur une tablette ; chaque photo est rangée par élève, atelier et compétence du programme, pour le suivi des apprentissages par l'enseignant. **Tout reste sur la tablette** : aucun serveur, aucun compte, aucune connexion Internet.

## 2. Ce qui est déjà conforme (points forts)

| Exigence RGPD | Dans Foteli |
|---|---|
| Minimisation (art. 5.1.c) | Prénom seulement : ni nom, ni date de naissance, ni adresse, ni contact des parents. |
| Pas de transfert, pas de sous-traitant (art. 28, 44) | L'appli n'a **pas la permission Internet** (vérifié à chaque compilation). Aucun service tiers, aucune publicité, aucune mesure d'audience. |
| Photos hors galerie | Appareil photo intégré : les photos ne vont jamais dans la galerie ni dans un cloud. |
| Métadonnées | Photos réencodées : ni modèle de tablette, ni position, ni date EXIF. |
| Sécurité (art. 32) | Espace enseignant protégé par PIN (empreinte PBKDF2, blocage progressif) ; captures d'écran interdites ; sauvegarde Android/Google désactivée ; données chiffrées par Android quand la tablette est verrouillée. |
| Sauvegarde | Fichier unique chiffré (AES-256), mot de passe gardé dans le coffre-fort de clés d'Android, emplacement choisi par l'enseignant. |
| Effacement (art. 17) | Suppression d'une photo, d'un élève (avec ses photos), d'un atelier, ou de toute la classe (« Tout effacer »). |
| Transparence du code | Code source public : auditable par le DPD ou le RSSI. |

## 3. Ce qu'il faut encore faire

### A. Démarches administratives (hors appli)
1. **Inscription au registre des traitements** de l'académie, via le DPD académique (fiche ci-dessous, § 5).
2. **Analyse d'impact (AIPD)** : à faire valider par le DPD. Les élèves sont des personnes vulnérables (critère CNIL) ; un second critère (évaluation des apprentissages, photos de visages) peut la rendre obligatoire. Ce document en fournit la base.
3. **Information des familles** (art. 13) : note remise aux parents en début d'année (modèle § 6). Base légale : mission d'intérêt public d'enseignement (art. 6.1.e), **pas de consentement nécessaire** pour un usage pédagogique interne sans diffusion.
4. **Droit à l'image** : une autorisation parentale n'est requise que pour une **diffusion** (blog, ENT, exposition). Foteli ne diffuse rien ; l'export futur (PDF) devra le rappeler.
5. **Validation de l'installation** : une APK installée hors Play Store sur une tablette de l'école peut nécessiter l'accord du RSSI ou de la collectivité propriétaire de la tablette.

### B. Évolutions de l'appli recommandées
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
| Conservation trop longue | Moyenne | « Tout effacer » | R1 |
| Diffusion non autorisée d'images | Moyenne | Aucune fonction de partage | Rappel dans l'export futur |

## 5. Fiche pour le registre des traitements (à remplir avec le DPD)

- **Nom** : Foteli — suivi photographique des ateliers en maternelle.
- **Responsable** : IA-DASEN de … (pour l'école …). **Utilisateur** : enseignant(e) de la classe.
- **Finalité** : suivi des apprentissages et des compétences du cycle 1 à partir des productions d'élèves.
- **Base légale** : mission d'intérêt public (art. 6.1.e RGPD, Code de l'éducation).
- **Personnes concernées** : élèves de la classe.
- **Données** : prénom, avatar ou photo de l'élève (facultative), photos de productions, date et heure, compétences du programme associées.
- **Destinataires** : l'enseignant(e) de la classe uniquement.
- **Transferts hors UE** : aucun. **Sous-traitant** : aucun (logiciel local, sans serveur).
- **Durée de conservation** : année scolaire en cours, au plus la durée du cycle 1 ; effacement en fin d'année (« Tout effacer »).
- **Sécurité** : voir § 2.

## 6. Modèle de note d'information aux familles

> Cette année, la classe utilise **Foteli**, une application installée sur la tablette de la classe. Les enfants y photographient eux-mêmes leurs réalisations d'ateliers (puzzles, constructions, dessins…), pour que l'enseignant(e) suive leurs progrès.
> - Seuls le **prénom** de votre enfant et les **photos de ses réalisations** sont enregistrés.
> - Les photos **restent sur la tablette** : elles ne sont ni publiées, ni envoyées sur Internet, ni partagées.
> - Elles sont **effacées en fin d'année scolaire**.
> - Vous pouvez demander à les consulter ou à les faire effacer auprès de l'enseignant(e).
> - Responsable du traitement : IA-DASEN de … ; délégué à la protection des données : … (coordonnées du DPD académique).
