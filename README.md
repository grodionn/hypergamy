# <img src="art/icon.png" width="72" align="absmiddle" alt=""> Hypergamy

A Minecraft meme mod. It adds one item, `hypergamy`: a leaflet with the hypergamy chart. Point it at a monster and right-click. The monster reads it, falls to its knees, bursts into tears, takes out a pistol and shoots itself.

[Русский](README.ru.md) · [Releases](https://github.com/grodionn/hypergamy/releases)

> Dark slapstick humour: blocky cartoon violence, no blood. The mod is about Minecraft monsters and nothing else.

![A warden and a wither skeleton cry on their knees and then hold the pistol to the temple](art/scene.jpg)

## Using it
- Get the leaflet from the `hypergamy` creative tab, with `/give @s hypergamy:hypergamy`, or craft it from paper, pink dye and light blue dye (shapeless).
- Look at a monster up to 48 blocks away, with no wall in between, and right-click. Your hand turns the leaflet towards it.
- Monsters with arms use their own hand. For those without, the pistol does the job by itself.
- The pistol is part of the scene, so there is no pistol item.

## Which monsters react
Every hostile mob, vanilla or modded, and every creature from a horror mod. The mod recognises horror mods by words such as "horror", "dweller" or "SCP" in their id or name, and by a list of known mods.

## Downloads
Every combination in this table has its own jar. Install it on the server and on every client.

| Minecraft | Fabric (needs Fabric API) | Forge | NeoForge |
|---|---|---|---|
| 1.20.1 | yes | yes | yes |
| 1.21.1 | yes | yes | yes |
| 26.1.2 | yes | yes | yes |
| 26.2 | yes | yes | yes |
| 26.3 | yes | yes | yes |

## Settings
`config/hypergamy.json` is read when the game starts.

| Key | Default | What it does |
|---|---|---|
| `sightRange` | 48 | how far a monster can read the leaflet, 2 to 64 blocks |
| `onlyHorrorMods` | false | only monsters of horror mods react |
| `announce` | true | shows "... found out about hypergamy" above the hotbar |
| `extraMobs` | [] | more creatures: `"mod:mob"`, or a whole mod as `"mod:*"` |
| `excludedMobs` | [] | creatures that stay calm, written the same way |

Data packs can do the same with the entity type tags `hypergamy:horror_mobs` and `hypergamy:immune`.

## Building
You need JDK 21 for 1.20.1 and 1.21.1, and JDK 25 for 26.x.

```sh
./gradle8/gradlew -p ports/fabric-1.20.1 build
./gradle9/gradlew -p ports/neoforge-26.3 build
```

The jar appears in `ports/<port>/build/libs`. Shared code is in `src/main`, version-specific code in the other `src` folders. `python art/make_art.py` draws the pictures again (Windows, Pillow).

The mod was developed with AI assistance. Licence: [MIT](LICENSE).
