<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="images/scarabee-sceau-or.svg">
    <img src="images/scarabee-sceau-noir.svg" alt="Sceau du scarabée" width="128">
  </picture>
</p>

# Forteresse

Une porte devant la fenêtre. Elle t'avertit, elle ne t'enferme pas : c'est toujours toi qui décides. Forteresse dresse une herse devant les apps que tu choisis (Facebook, Instagram, peu importe) et t'aide à tenir **tes** résolutions.

- Aucun accès Internet, aucun compte, aucune pub
- Android 8 et plus
- Logiciel libre, licence GPL-3.0

**Télécharger :** prends `forteresse-0.4.0.apk` dans la dernière version, page [Releases](../../releases/latest).

## Installer (Samsung et Android récents)

1. Ouvre le fichier `.apk` et accepte l'installation depuis cette source. Si Samsung bloque : Paramètres > Sécurité et confidentialité > **Blocage automatique**, désactive-le le temps d'installer, puis remets-le.
2. Ouvre Forteresse, touche **Ouvrir Accessibilité**, puis active Forteresse dans les applications installées.
3. Si Android parle de **paramètre restreint** : infos de l'app > ⋮ > **Autoriser les paramètres restreints**, puis refais l'étape 2.

## Pourquoi l'accessibilité?

C'est le moyen fiable, sur Android, de savoir quelle app arrive à l'écran et de mettre une porte devant. Le service est déclaré avec `canRetrieveWindowContent="false"` : il ne peut pas lire l'écran. La seule permission demandée est celle des notifications. Sans la permission Internet, rien ne peut sortir du téléphone.

## Limites connues

- Désactiver le service ou désinstaller l'app ouvre tout. C'est une aide, pas une prison.
- Désinstaller efface les données : exporte tes stats avant.

## Code source

Le code source sera publié ici avec la version 0.5.0. La 0.4.0 affiche encore l'ancien nom d'auteur « Atelier DIY Dez » au bas de l'interface ; c'est corrigé en 0.5.0.

## Licence

Copyright (C) 2026 DEZ245. Logiciel libre sous **GNU GPL version 3 ou ultérieure** : tu peux l'utiliser, l'étudier, le modifier et le redistribuer, à condition de garder la même licence. Aucune garantie. Texte complet : [LICENSE](LICENSE).
