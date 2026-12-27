# La construire, la tester, la publier

[English](../DEVELOPMENT.md) · **Français** · [Retour au README](../../README.fr.md)

À chaque envoi sur `main`, GitHub Actions ([`build.yml`](../../.github/workflows/build.yml)) lance les tests, construit l'APK, prend les captures d'écran, publie les nouvelles versions et met le site à jour.

Pour faire la même chose sur votre machine, il faut un JDK 17 ou plus récent et le SDK Android, avec son chemin dans `ANDROID_HOME` ou dans `local.properties` (`sdk.dir=…`). Gradle télécharge les parties du SDK qui manquent si ses licences ont été acceptées.

```sh
./gradlew :app:testDebugUnitTest    # tests
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Un APK construit chez vous a la clé de débogage : Android refuse de l'installer par-dessus celui qui est publié.

## La publier

La version est dans `version.properties`. Augmentez les deux nombres et envoyez sur `main` : si les tests passent, GitHub signe l'APK et le publie dans les Releases. Une version déjà publiée n'est pas touchée.

Il faut deux secrets dans le dépôt : `SIGNING_KEY` (`base64 -w0 signing/coucou.keystore`) et `SIGNING_KEY_PASSWORD` (le contenu de `signing/keystore.pass`). Sans eux, GitHub ne construit qu'un APK de test. Gardez une copie du dossier `signing/` et ne le publiez jamais : les mises à jour doivent être signées avec la même clé.

## Les captures d'écran et le site

Les captures ne sont pas dans le dépôt. GitHub installe l'appli sur trois émulateurs Android en même temps. Les deux premiers, un pour l'anglais et un pour le français, la remplissent de compteurs inventés, posent les widgets sur l'écran d'accueil et photographient le résultat. Le troisième vérifie qu'un widget peut changer de compteur, que les widgets suivent la langue de l'appli, qu'ils changent à minuit, après avoir avancé l'horloge à 23 h 59, et que l'APK à publier s'installe et s'ouvre. Si une étape échoue, rien n'est publié, et les fichiers `screenshots-…` de l'exécution montrent ce qu'il y avait à l'écran.

- `tools/screenshots.py` : les compteurs de démonstration, et une fonction par image. Si vous changez un bouton ou un titre dans l'appli, changez-le aussi là.
- `PicturesTest.kt` : dessine chaque style à toutes les tailles avec le code graphique d'Android, vérifie que les mots se lisent bien, et fait les images des styles pour le site et les README. Le fichier `pictures` de l'exécution les contient toutes, à regarder après avoir changé un dessin.
- `tools/site.sh` : assemble le site à partir de `site/`, de ces images et des captures.
- `docs/icon.svg` : l'icône, pour le site et les README. L'appli a le même dessin dans `app/src/main/res/drawable/ic_launcher_*.xml` : changez-les ensemble.

## Ce qui se trouve où

L'appli est écrite en Kotlin avec Jetpack Compose. Un widget est une image dessinée par l'appli, et l'appli montre ces mêmes dessins plutôt qu'une imitation.

| Dans `app/src/main/java/app/coucou/` | |
|---|---|
| `Counter.kt` | de quoi est fait un compteur |
| `Reading.kt` | le calendrier : ce que dit un compteur un jour donné, sans les mots |
| `Words.kt` | la même chose en une phrase, en français ou en anglais |
| `CounterWidget.kt` | affiche les widgets, les pose, les change à minuit |
| `Store.kt` | enregistre les compteurs, et celui que montre chaque widget |
| `draw/Pen.kt` | ce que les styles ont en commun : les couleurs, et des textes qui tiennent dans leur place |
| `draw/Style.kt` | la liste des styles, chacun dans son fichier à côté |
| `draw/Dial.kt`, `draw/Thin.kt` | ce qu'ont en commun les styles ronds, et ceux qui n'ont pas de fond |
| `ui/` | les deux écrans : tous les compteurs, et un compteur |
