# Nettoyage assisté par Claude

Boucle de travail entre le jeu et Claude (dans une conversation) :

1. **En jeu** : `/rebirth ClScan <pos1> <pos2> [consigne]` (ou sur la sélection `/rebirth lisser pos1|pos2`).
   Le scan est écrit dans `<instance>/rebirth-scans/scan-AAAAMMJJ-HHMMSS.rbscan` (chemin cliquable pour le copier).
   La consigne est libre : « symétrique sur z, garder le côté nord », « ne pas toucher au hangar »…
2. **Avec Claude** : envoyer le fichier `.rbscan`. Claude lance `clean.py analyse`, regarde les vues et les coupes,
   règle les étapes (`clean.py plan … --seal --band --smooth --mirror --keep`), vérifie les coupes avant/après,
   puis rend un fichier `plan-….rbplan` accompagné du rapport.
3. **En jeu** : déposer le `.rbplan` dans `rebirth-scans/`, puis `/rebirth ClClean <pos1> <pos2>` sur une première
   zone. Aperçu en particules (rouge retiré, vert posé), `/rebirth ClClean appliquer`, `/rebirth ClClean annuler`.
   On peut appliquer le plan morceau par morceau (chaque zone vérifiée avant de passer à la suivante).
   `/rebirth ClClean rapport` affiche le rapport complet, `/rebirth ClClean plans` liste les fichiers.

## Étapes de `clean.py plan`

| Étape | Effet | Réglage |
|---|---|---|
| Extérieur | Air atteint par une boule de rayon `--seal` : portes et hangars plus étroits que 2×seal+1 ne comptent pas comme extérieur. Arrêt si l'extérieur entre dans le vaisseau. | `--seal 3` |
| Coque lissée | Distance signée du volume, flou gaussien, re-voxelisation : marches en trop et trous de surface corrigés, silhouette gardée. | `--smooth 1.0`, `--bias` |
| Un bloc d'épaisseur | Seule la couche touchant l'extérieur reste (étanche par construction) ; la matière en trop côté intérieur, jusqu'à `--band` blocs, est retirée. Les sols et cloisons sont prolongés jusqu'à la coque ; une bosse qui deviendrait une poche d'air fermée reste pleine (signalée). | `--band 4` |
| Symétrie | Plan détecté (ou `--plane`), moitié `--keep min|max` recopiée en miroir, blocs orientés retournés. | `--mirror x|z` |
| Pics et débris | Jamais si le bloc sépare l'extérieur d'un air intérieur. | `--debris 16` |

Jamais touchés : blocs à entité, blocs non pleins, liquides. Le mod revérifie au moment d'appliquer : un bloc à entité
ou un bloc modifié entre-temps est laissé tel quel.

## Formats

- `.rbscan` : gzip( `RBSCAN1\n` + int32 BE longueur + en-tête JSON + RLE `(varint id, varint longueur)` ),
  cases dans l'ordre x, puis z, puis y. En-tête : `id, note, dim, min[x,y,z], size[x,y,z], palette[], full[], blockEntity[], rooms[]`.
- `.rbplan` : gzip( `RBPLAN1\n` + int32 BE longueur + en-tête JSON + `count` × (int32 x, int32 y, int32 z, varint palette) ).
  En-tête : `format, scan, dim, title, report[], palette[], count`. `palette[0]` = air.

Les anneaux construits en sections pivotées (dimension cachée) ne sont pas dans le scan : les scanner depuis `/rebirth section goto`.
