<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="images/scarabee-sceau-or.svg">
    <img src="images/scarabee-sceau-noir.svg" alt="Sceau du scarabée" width="128">
  </picture>
</p>

# Forteresse et Volière

Une porte devant la fenêtre. Elle t'avertit, elle ne t'enferme pas : c'est toujours toi qui décides. Forteresse dresse une herse devant les apps que tu choisis (Facebook, Instagram, peu importe) et t'aide à tenir **tes** résolutions.

- Nombre d'ouvertures par jour et minutes par ouverture, app par app
- Objectif de temps par jour, statistiques hebdomadaires, export CSV
- Séries, badges, et une récompense que tu te promets toi-même
- Aucun accès Internet, aucun compte, aucune pub. Licence GPL-3.0-or-later
- Android 8 et plus

## Versions

| App | Version | Statut | Télécharger |
|---|---|---|---|
| **Forteresse** | 0.4.0 | Stable | [forteresse-0.4.0.apk](https://github.com/dez245-hub/forteresse/releases/download/V0.4.0/forteresse-0.4.0.apk) |
| **Volière** | 0.5.0 | Version d'essai | Page [Releases](../../releases) |

> **Volière 0.5.0 est une version d'essai.** Elle peut se tromper ou planter. Android 8 et plus seulement, ne s'installe pas sur iPhone. Ne mets pas la même app derrière Forteresse et Volière à la fois. Cet APK d'essai affiche encore l'ancien nom d'auteur « Atelier DIY Dez » ; c'est corrigé dans le code ci-dessous.

Le code de ce dépôt est celui de la 0.5.0, pour les deux styles. Forteresse 0.5.0 n'est pas encore publiée.

## Deux styles, un seul code

| Style | Univers | Les barreaux |
|---|---|---|
| **Forteresse** | Pierre, os et lettres gothiques | Une herse |
| **Volière** | Planche d'encyclopédie, oiseaux et feuillage | Une cage; les badges sont des oiseaux du Québec à colorier |

Ce sont deux apps séparées : on peut installer l'une, l'autre ou les deux. Mais ne mets pas la même app derrière les deux à la fois.

Pour créer ton propre style, copie un dossier de `styles/`, change le `PAQUET` dans `style.conf`, les mots, les couleurs et le dessin, puis lance `./compiler.sh ton-style`.

## Installer (Samsung et Android récents)

1. Ouvre le fichier `.apk` et accepte l'installation depuis cette source. Si Samsung bloque : Paramètres > Sécurité et confidentialité > **Blocage automatique**, désactive-le le temps d'installer, puis remets-le.
2. Ouvre Forteresse, touche **Ouvrir Accessibilité**, puis active Forteresse dans les applications installées.
3. Si Android parle de **paramètre restreint** : infos de l'app > ⋮ > **Autoriser les paramètres restreints**, puis refais l'étape 2.

## Comment ça marche

| Situation | Ce qui se passe |
|---|---|
| Tu ouvres une app à porte | La herse montre combien d'ouvertures il reste. Tu renonces, ou tu ouvres après quelques secondes |
| Tu sors de l'app ou tu éteins l'écran, et tu reviens en moins de 2 min | Tu finis la même séance, avec les minutes qu'il restait (réglable; à zéro, sortir met fin à la séance) |
| Tu reviens plus tard | La séance est finie. Il faut une autre ouverture |
| Un appel entre, ou une fenêtre du système s'affiche | La séance est en pause |
| Il reste 1 minute | Petit avertissement |
| Temps écoulé, ou plus d'ouvertures | La porte revient. Tu arrêtes là, ou tu passes quand même : une séance de plus, notée dans le rapport |
| Tu assouplis une règle le jour même | Avec le verrou, ça attend à demain |

Une journée est **tenue** si le total des apps à porte reste sous ton objectif et que tu n'es pas passé quand même. Les jours où Forteresse ne tournait pas ne comptent ni pour ni contre toi.

## Pourquoi l'accessibilité?

C'est le moyen fiable, sur Android, de savoir quelle app arrive à l'écran et de mettre une porte devant. Le service est déclaré avec `canRetrieveWindowContent="false"` : il ne peut pas lire l'écran. Et sans la permission Internet, rien ne peut sortir du téléphone.

## Limites connues

- Écran partagé et image dans l'image : seule l'app active est comptée.
- Facebook dans le navigateur n'est pas Facebook l'app : mets une porte au navigateur au besoin.
- Désactiver le service ou désinstaller l'app ouvre tout. C'est une aide, pas une prison.
- Désinstaller efface les données : exporte ton CSV avant.

## Compiler

Sur Ubuntu ou Debian, sans Android Studio ni Gradle :

```
sudo apt install default-jdk-headless aapt apksigner zipalign dalvik-exchange libandroid-23-java libandroid-json-org-java
./tester.sh
./compiler.sh
```

`compiler.sh` signe avec `cle/forteresse.jks` (il en crée une si elle manque). Garde ta clé en lieu sûr et ne la publie jamais : sans la même clé, une mise à jour ne s'installe pas par-dessus l'ancienne. Augmente `versionCode` à chaque version.

## Le code

| Fichier | Rôle |
|---|---|
| `src/…/Moteur.java` | Règles, séances, stats, récompenses. Aucun Android dedans, tout est testé |
| `src/…/Garde.java` | Service qui voit quelle app est à l'avant et compte le temps |
| `src/…/Porte.java` | L'écran qui se présente devant l'app |
| `src/…/MainActivity.java`, `assets/index.html` | L'interface |
| `src/…/Bulletin.java` | Les bravos en notification |
| `styles/*/` | Pour chaque style : couleurs, vocabulaire (`Mots.java`, `style.js`), dessin (`Dessin.java`, `planches.js`), icône et polices |
| `styles/voliere/dessins.py` | Source des oiseaux et du feuillage; régénère les images |

Polices, toutes sous SIL Open Font License (textes dans `styles/*/assets/`) : UnifrakturCook, IM Fell Double Pica (Igino Marini), Alegreya (Juan Pablo del Peral).

## Licence

Copyright (C) 2026 DEZ245. Logiciel libre sous **GNU GPL version 3 ou ultérieure** : tu peux l'utiliser, l'étudier, le modifier et le redistribuer, à condition de garder la même licence. Aucune garantie. Texte complet : [LICENSE](LICENSE). L'emblème Athanor (`assets/athanor.png`) s'affiche au bas de l'onglet des portes, avec l'auteur et la licence.
