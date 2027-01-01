<div align="center">

<img src="branding/banner.gif" alt="Arborwright: someone raises a staff, a see-through tree appears in front of them, and a click makes it real" width="100%">

### Trees like a builder made them. From any sapling.

[![Build](https://github.com/ISenseHostility/Arborwright/actions/workflows/build.yml/badge.svg)](https://github.com/ISenseHostility/Arborwright/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-86c040?labelColor=0d1b33)](LICENSE)
![Works on Fabric, Forge and NeoForge](https://img.shields.io/badge/loaders-Fabric_%7C_Forge_%7C_NeoForge-4db4f2?labelColor=0d1b33)
![Needed on both client and server](https://img.shields.io/badge/side-client_%2B_server-f9a035?labelColor=0d1b33)

![Minecraft 1.20.1 LTS](https://img.shields.io/badge/1.20.1-LTS-3fc55e?labelColor=0d1b33)
![Minecraft 1.21.1 LTS](https://img.shields.io/badge/1.21.1-LTS-3fc55e?labelColor=0d1b33)
![Minecraft 26.x LTS](https://img.shields.io/badge/26.x-LTS-3fc55e?labelColor=0d1b33)

[**How it works**](#how-it-works) · [**The trees**](#the-trees) · [**Recipes**](#recipes) · [**Good to know**](#good-to-know) · [**Download**](#versions) · [**Build it**](#building-from-source)

</div>

<img src="branding/divider.gif" alt="" width="100%">

Willows with curtains of leaves down to the water, slender spruces, gnarled bare trees, maples in every color of autumn. Arborwright grows them from the saplings you already have: with a special bone meal early on, and later with a staff that shows you the tree before you place it.

No two trees are the same. Each one is grown from scratch, branch by branch.

## How it works

<table>
<tr>
<td width="50%"><img src="branding/verdant-bone-meal.gif" alt="A handful of glowing bone meal turns a small sapling into a big cherry tree" width="100%"></td>
<td><h3>Early on: Verdant Bone Meal</h3>Plant a sapling, use Verdant Bone Meal on it, and it grows into a big, handcrafted-looking tree of its kind. Which shape you get is a surprise, and now and then it's a giant.</td>
</tr>
<tr>
<td><img src="branding/staff.gif" alt="A see-through tree changes its shape and turns until a click makes it real" width="100%"></td>
<td><h3>Late in the game: the Arborwright's Staff</h3>Load it with saplings, pick a tree from the menu, and see a see-through preview right where it will stand. Turn it, reshuffle its branches, and click to place it.</td>
</tr>
<tr>
<td><img src="branding/autumn.gif" alt="Red, orange and golden maples dropping leaves" width="100%"></td>
<td><h3>New trees: willow and maple</h3>Two saplings that Minecraft doesn't have, with leaves of their own: hanging strands for the willow, and red, orange and gold for the maple.</td>
</tr>
</table>

And this is what it looks like in the game. Every tree here was placed with the staff:

![A lake with two big willows, a cherry tree, orange and red maples, a golden poplar and spruces. Below: a see-through weeping cherry in front of someone with the staff, and the menu with the shapes of the cherry](docs/preview.png)

### Using the staff

| | |
|---|---|
| **Right-click** | Places the tree that you see. Without a picked tree, it opens the menu |
| **Sneak + right-click** | Opens the menu: pick a tree, load saplings, take them out |
| **Sneak + scroll** | Goes through the shapes of this kind |
| <kbd>R</kbd> | Turns the tree |
| <kbd>G</kbd> | Reshuffles it: the same shape with other branches |
| <kbd>Z</kbd> | Takes the last tree back, sapling included, up to five trees |

Every tree costs one sapling. The staff holds 256 of each kind, and uses the ones in your inventory when it's out of them. You can also right-click it with saplings in your inventory, like a bundle. In creative mode, trees are free. The keys can be changed under Options > Controls.

Blocks that don't fit show up in red in the preview. They are left out, so a tree never breaks your buildings.

After placing a tree, the preview stays out of the way until you aim somewhere else, so you can have a good look at it.

<img src="branding/divider.gif" alt="" width="100%">

## The trees

**18 kinds with 6 or 7 shapes each: 115 in total.** These are drawn from the same code that grows them in the game.

![One tree of each of the 18 kinds](docs/trees.png)

<details>
<summary><b>Show all 115</b></summary>

![All shapes of all kinds](docs/gallery.png)

</details>

- Poplars came with Minecraft 26.3, and pale oaks aren't in 1.20.1 and 1.21.1 yet. So those two versions have 16 kinds, and 26.1 and 26.2 have 17.
- Mushrooms and Nether fungi count as trees too.
- Saplings from other mods work if their mod names its blocks the usual way, such as `redwood_sapling`, `redwood_log` and `redwood_leaves`. They get six shapes made from their own wood and leaves.

## Recipes

| | |
|---|---|
| **Verdant Bone Meal** (4) | 4 bone meal and an emerald, in any arrangement |
| **Arborwright's Staff** | An eye of ender top right, a netherite ingot in the middle, a blaze rod bottom left, and Verdant Bone Meal above and to the right of the ingot |
| **Willow Sapling** | An oak sapling and 2 vines |
| **Maple Sapling** | A birch sapling, red dye and orange dye |

Willow and maple leaves drop their saplings, just like other leaves.

## Good to know

- A sapling that doesn't have enough room keeps waiting, and the Verdant Bone Meal isn't used up.
- On everything other than saplings, Verdant Bone Meal works like normal bone meal.
- Without the special bone meal, willow and maple saplings grow into the same trees over time, but never into the giant ones.
- The trees are made of normal logs and leaves. Cut one down and its leaves wither as usual, except for the ones more than 6 blocks away from any wood.
- Trees respect spawn protection and the world border.
- The staff can place a tree up to 48 blocks away.

## Versions

**LTS** means long-term support: these are the Minecraft versions that keep getting updates.

| Minecraft | | Fabric | Forge | NeoForge | Java |
|---|---|:---:|:---:|:---:|:---:|
| **1.20.1** | ![LTS](https://img.shields.io/badge/-LTS-3fc55e) | ✅ | ✅ | ✅ use the Forge file | 17 |
| **1.21.1** | ![LTS](https://img.shields.io/badge/-LTS-3fc55e) | ✅ | ✅ | ✅ | 21 |
| **26.x** (26.1 to 26.4.1) | ![LTS](https://img.shields.io/badge/-LTS-3fc55e) | ✅ | ✅ | ✅ | 25 |

For 26.x there is one file per Minecraft version, so 26.3 has its own. Put the one for your loader and Minecraft version in your `mods` folder. In multiplayer, the server and every player need it. On Fabric you also need [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api).

## Building from source

Needs JDK 25 to start. Gradle downloads JDK 17 and 21 itself if you don't have them.

```bash
./gradlew build
```

That builds all 17 jars and puts them in `dist/`. To build or play just one:

```bash
./gradlew :fabric-1.21.1:build
```

```bash
./gradlew :neoforge-26.4.1:runClient
```

<details>
<summary><b>How the project is laid out</b></summary>

```
common/                             the mod itself, shared by every jar
common/.../arborwright/tree/        the trees, in plain Java without any Minecraft in it
versions/<line>/common              what is different in those Minecraft versions
versions/<line>/<loader>            the entry point and metadata for one loader
versions/26.x/common-since-26.3     only for some of them, also with -before-
branding/                           the pixel art, and the script that draws it
tools/                              draws pictures of the trees without starting the game
targets.json                        which jar runs on what
```

</details>

<details>
<summary><b>Adding a tree</b></summary>

All trees are listed in `TreeCatalog.java`. A new shape is one line there, a name in `en_us.json`, and a picture for the menu:

```bash
javac -d build/pictures common/src/main/java/io/github/isensehostility/arborwright/tree/*.java tools/TreePictures.java
```

```bash
java -cp build/pictures TreePictures icons minecraft-client.jar common/src/main/resources/assets/arborwright/textures/gui/tree
```

With `sheet` in place of `icons`, it draws every shape of a kind side by side, which helps with fine-tuning.

</details>

<details>
<summary><b>Testing</b></summary>

A real server of any supported version, with the finished jar in its `mods` folder. GitHub does this for every version and loader after each push:

```bash
python3 scripts/smoke_test.py neoforge 1.21.1
```

The real game on a real server, played with the mouse and keyboard, with screenshots. Needs Linux with Xvfb, xdotool and ImageMagick:

```bash
python3 scripts/client_test.py neoforge 1.21.1
```

</details>

<details>
<summary><b>Publishing to CurseForge</b></summary>

1. Create an API token at [CurseForge > API tokens](https://legacy.curseforge.com/account/api-tokens).
2. On GitHub, under **Settings > Secrets and variables > Actions**, add the token as the secret `CURSEFORGE_TOKEN`, and the project's ID as the variable `CURSEFORGE_PROJECT_ID`.
3. Go to **Actions > Publish to CurseForge > Run workflow**. Tick the dry run box to see what would be uploaded first.

The workflow builds and tests everything before it uploads. The version number comes from `mod_version` in `gradle.properties`, and what's new from [`CHANGELOG.md`](CHANGELOG.md). The project page text is in [`docs/curseforge.html`](docs/curseforge.html).

</details>

## License

[MIT](LICENSE) © ISenseHostility

<img src="branding/divider.gif" alt="" width="100%">
