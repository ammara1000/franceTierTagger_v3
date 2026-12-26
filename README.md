<p align="center">
  <img src="src/main/resources/assets/francetiers_tagger/icon.png" width="100" alt="Icône FranceTiersTagger">
</p>

<h1 align="center">FranceTiersTagger</h1>

<p align="center">
  Mod Fabric client-side qui affiche les tiers PvP <a href="https://francetiers.fr">FranceTiers</a> au-dessus de la tête des joueurs, en jeu.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.21.11%20%7C%2026.1%20%E2%86%92%2026.3-62b47a?logo=minecraft&logoColor=white" alt="Minecraft 1.21.11 et 26.1 à 26.3">
  <img src="https://img.shields.io/badge/loader-Fabric-e0b040?logo=fabric&logoColor=white" alt="Fabric">
  <img src="https://img.shields.io/badge/license-MIT-blue" alt="License MIT">
  <img src="https://img.shields.io/modrinth/dt/francetierstagger?logo=modrinth&label=t%C3%A9l%C3%A9chargements&color=1bd96a" alt="Téléchargements Modrinth">
</p>

<p align="center">
  <a href="https://modrinth.com/mod/francetierstagger">Modrinth</a> ·
  <a href="https://discord.gg/S88xZgmzm2">Discord</a>
</p>

---

![Aperçu en jeu](https://cdn.modrinth.com/data/cached_images/cfd0486c772997eb9d3f7582a35f9b19a1a0a20b_0.webp)

## Fonctionnalités

- Affiche automatiquement le tier FranceTiers de chaque joueur au-dessus de sa tête
- **Nouveau** : Affichage du tier directement dans la Tab List (position modifiable via ModMenu)
- **Nouveau** : Icônes de gamemode dynamiques avec des couleurs selon le tier (Tier 5 = Fer, Tier 4 = Or, Tier 3 = Émeraude, Tier 2 = Diamant, Tier 1 = Netherite)
- `/francetiers <pseudo>` (ou `/frtl <pseudo>`) : Ouvre une interface 2D détaillée pour voir les tiers du joueur et son skin
- **Nouveau** : Support de Sub-FranceTiers (OGV, Trident, DiamondVanilla, Speed, Bed, Bow, Elytra, SpearMace, Cart, Creeper, Manhunt, Shieldless, Debuff), à activer dans la configuration (`/frtl config`)
- Filtre par gamemode (Crystal, Sword, UHC, Pot, NethPot, SMP, Axe, DiaSMP, Mace) via un raccourci clavier
- Effets de particules cosmiques pour les joueurs de très haut niveau (Haut Tiers)
- 100% client-side, aucune installation nécessaire côté serveur

## Installation

1. [Fabric Loader](https://fabricmc.net/use/) pour Minecraft **1.21.11**, **26.1.x**, **26.2** ou **26.3** (Java 25 requis à partir de Minecraft 26.1)
2. [Fabric API](https://modrinth.com/mod/fabric-api)
3. Télécharger la version du mod correspondant à ta version de Minecraft sur [Modrinth](https://modrinth.com/mod/francetierstagger) et le placer dans le dossier `mods`

## Commandes

Le mod utilise la commande principale `/francetiers` ou l'alias `/frtl` :

- `/frtl` : Affiche ton propre profil FranceTiers (ouvre l'interface 2D).
- `/frtl show <pseudo>` : Affiche le profil FranceTiers d'un autre joueur.
- `/frtl refresh <pseudo>` : Force la mise à jour immédiate du profil d'un joueur (bypasse le délai).
- `/frtl config` : Ouvre le menu de configuration du mod.

## Compilation

```bash
git clone https://github.com/ammara1000/franceTierTagger_v3.git
cd franceTierTagger_v3
./gradlew build
```

Le jar est généré dans `build/libs/`.

## Crédits

- Développement : Axxio et Amara
- Certaines textures : MRpinguin

## Licence

MIT — voir [LICENSE](LICENSE).
