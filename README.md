# Cap VAE

Appli Android pour se motiver à écrire le livret 2 (dossier de validation) de la VAE du
**diplôme d'État de préparateur en pharmacie hospitalière** (arrêté du 31 juillet 2024).
Gratuite, sans compte ni serveur : toutes les données restent sur le téléphone.

## Ce qu'elle fait

- **Pilou**, la mascotte (une gélule rose) : il accueille, félicite et motive en bulles de BD, fait la fête
  à chaque niveau et se met en scène au travail (délivrance, ZAC, radiopharmacie, stérilisation…) à chaque
  compétence terminée. Il tourne aussi sur ses postes (commandes, dispensation globale, nominative contrôlée,
  EHPAD, rétrocession). Sa bulle s'écrit lettre à lettre, avec de petites vibrations (désactivables), et il
  change de phrase au hasard. 12 tenues aux couleurs de vrais médicaments (par molécule), et des accessoires.
- **Point de départ** : au premier lancement, l'appli lit le livret Word (ou on coche à la main) pour tenir
  compte de ce qui est déjà écrit. Les objectifs, l'XP et les gélules partent de là.
- **Objectifs de la semaine** proposés selon ce qui reste à écrire et la date de dépôt visée
  (avec 2 semaines gardées pour la relecture), ajustables : séances d'écriture, exemples à rédiger,
  idées de situations à noter, relecture, défi bonus.
- **Séances d'écriture** minutées (25 min, sprint de 10 min ou libre) sur l'exemple suggéré (le plus avancé,
  puis le suivant dans l'ordre du livret), avec les questions officielles de la compétence à cocher une à une.
- **Lecture du livret Word** : l'appli relit le modèle officiel (.docx) rempli, repère le projet et les
  23 cadres « Exemple » des 13 compétences, et compte les caractères de chacun (limite de 1 500).
  Le fichier se choisit dans le téléphone (OneDrive, Drive, stockage) ou s'envoie par « Partager ».
- **Parcours** calé sur le livret : 5 domaines, 13 compétences avec la question Oui/Non du livret, les exemples
  demandés (radiopharmaceutique, reconstitution d'anticancéreux…), la consigne et les questions officielles de
  chaque exemple. Un anneau autour du livret montre la progression globale sur chaque écran.
- **Après l'écriture** : 4 étapes (finaliser, rassembler les pièces, déposer sur l'espace ASP, préparer le jury),
  chacune avec ses tâches, ses dates et ses notes (qui a relu…).
- **Carnet** : entraînement à l'entretien avec le jury (questions par compétence écrites à la main, chrono de
  2 minutes, « à l'aise » ou « à revoir ») et idées de situations notées au fil de l'eau.
- **Gamification** : XP et niveaux qui débloquent des articles, série de semaines validées, jokers,
  près de 60 badges (livret, écriture, régularité, fun, et des secrets dont certains lus dans le texte du Word).
- **Boutique** : des **gélules** gagnées en écrivant achètent des tenues et accessoires pour Pilou, des titres,
  des icônes d'appli, des fiches conseils et des jokers.
- **Rappels** : au plus 3 par semaine (lundi, jeudi soir en cas de retard, dimanche si la semaine n'est pas validée).
- **Mises à jour** depuis les versions publiées sur GitHub (tags `vX.Y.Z`) : l'appli propose la
  nouvelle version et l'installe après confirmation d'Android.

## Installer

Télécharger l'APK de la dernière version dans les [Releases](https://github.com/itdaboyz/cap-vae/releases/latest) et l'ouvrir sur le téléphone
(autoriser l'installation depuis le navigateur ou le gestionnaire de fichiers). Les versions suivantes se
proposent dans l'appli.

## Versions

Les versions sont calculées toutes seules (SemVer) à partir des messages de commit au format
[Conventional Commits](https://www.conventionalcommits.org/fr/) depuis le dernier tag `vX.Y.Z` :

| Message | Effet |
|---|---|
| `feat: …` | version mineure (0.1.0 → 0.2.0) |
| `fix: …`, `perf: …` | correctif (0.1.0 → 0.1.1) |
| `feat!: …` ou `BREAKING CHANGE:` | version majeure (mineure tant qu'on est en 0.x) |
| `docs`, `test`, `ci`, `chore`, `build`, `style`, `refactor` | pas de nouvelle version |

Les PR étant fusionnées en *squash*, c'est leur **titre** qui compte : le workflow vérifie qu'il respecte ce format.
À chaque fusion sur `main`, le workflow *Cap VAE* lance les tests, construit l'APK signé, crée le tag et la
version GitHub avec les notes tirées des commits ; l'appli la propose ensuite en mise à jour.
`scripts/version.sh` donne la prochaine version en local.

La signature utilise deux secrets du dépôt : `CAP_VAE_KEYSTORE_B64` (keystore PKCS12 en base64, alias `capvae`)
et `CAP_VAE_KEYSTORE_PASSWORD`. Toujours garder la même clé, sinon Android refuse la mise à jour.

## Développer

```
./gradlew testDebugUnitTest assembleDebug
# Aperçus des écrans (Robolectric) dans app/build/apercus :
./gradlew testDebugUnitTest -Papercus -Proborazzi.test.record=true --tests '*ApercuTest*'
```

Kotlin, Jetpack Compose (Material 3), kotlinx.serialization, WorkManager. Android 8 minimum.
Pilou est dessiné en SVG (petit moteur maison dans `ui/pilou`), les bulles utilisent la police
[Comic Neue](https://github.com/crozynski/comicneue) (SIL Open Font License 1.1).
