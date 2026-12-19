[![title-banner](https://bluecolored.de/paste/BluemapBanner.png)](https://bluemap.bluecolored.de/)

<div align="center">

create **3D**-maps of your Minecraft worlds and display them in your browser  
**>> [DEMO MAP](https://bluecolored.de/bluemap) <<**


[![GitHub issues](https://img.shields.io/github/issues-raw/BlueMap-Minecraft/BlueMap)](https://github.com/orgs/BlueMap-Minecraft/projects/2)
[![GitHub all releases](https://img.shields.io/github/downloads/BlueMap-Minecraft/BlueMap/total)](https://github.com/BlueMap-Minecraft/BlueMap/releases)
[![GitHub release (latest by date)](https://img.shields.io/github/v/release/BlueMap-Minecraft/BlueMap)](https://github.com/BlueMap-Minecraft/BlueMap/releases/latest)
[![Discord](https://img.shields.io/discord/665868367416131594?label=discord)](https://discord.gg/zmkyJa3)

</div>

<br>
<br>

> [!NOTE]
> **This fork backports the latest BlueMap (5.31) to Minecraft 1.19.2 / Forge 43.3.x**, made for the
> [Valhelsia 5](https://www.curseforge.com/minecraft/modpacks/valhelsia-5) modpack (5.3.0, Forge 43.3.8).
> See [Backport to Minecraft 1.19.2](#backport-to-minecraft-1192) below.

## Backport to Minecraft 1.19.2

### Download
There are no releases of this fork. Every push builds the jars in GitHub Actions:

1. Open the latest successful [CI run](https://github.com/Retried/BlueMap/actions/workflows/build.yml?query=branch%3Amaster)
   (you need to be signed in to GitHub to download artifacts).
2. Download the **artifacts** zip at the bottom of the run and take `bluemap-*-forge.jar` (the mod) or
   `bluemap-*-cli.jar` (the standalone tool).

### Install
1. Put `bluemap-*-forge.jar` into the server's `mods` folder. BlueMap is server side only, players don't need it.
2. Start the server once; BlueMap writes its config to `config/bluemap/`. Set `accept-download: true` in
   `config/bluemap/core.conf` (BlueMap downloads the Minecraft client jar for the textures) and restart.
3. The map is served on port `8100` (`config/bluemap/webserver.conf`).

Keep `scan-for-mod-resources: true` (the default) so BlueMap reads the textures and models of the other mods.

### What is different from upstream BlueMap
- Only the `forge` (Minecraft 1.19.2, Forge `[43,)`) and `cli` implementations are built.
- All code (API, core, common and the vendored [BlueNBT](https://github.com/BlueMap-Minecraft/BlueNBT) /
  [BlueCommands](https://github.com/TBlueF/BlueCommands) libraries in `/libs`) is compiled for **Java 17**
  (Java 21+ language features were rewritten).
- The forge jar is re-obfuscated to SRG names, as Forge 1.19.2 requires at runtime.
- Dimension types are taken from the running server, so dimensions of mods that register their dimension types in
  code (e.g. Blue Skies' Everbright and Everdawn) get their real height and lighting instead of an overworld fallback.

### Add-ons
- [fb-bluemap-compat](https://github.com/Retried/fb-bluemap-compat) (branch `bluemap-5.31`): draws FramedBlocks blocks
  in their shape and camo, plus Create's copycats, OBJ and curved tracks, contraptions and display boards. Its CI
  builds both its own jar and this BlueMap jar.

### Build
Needs JDK 25 (Gradle runs on it); ForgeGradle downloads JDK 8 and 17 on its own if they are not installed.

```
./gradlew release
```

The jars end up in `build/release/` (`bluemap-*-forge.jar`, `bluemap-*-cli.jar`).

### Keeping up with upstream
When merging a newer upstream BlueMap, check for Java 21+ features (pattern matching `switch`, unnamed `_`
variables, `List.getFirst()/getLast()`, `Math.clamp`, virtual threads): they break the Java 17 build.

## What is BlueMap
BlueMap is a program that reads your Minecraft world files and generates not only a map, but also 3D-models of the whole surface.
With the web-app you then can look at those in your browser and basically view the world as if you were ingame! 
Or just look at it from far away to get an overview.

[![screenshot](https://bluecolored.de/paste/BlueMapScreenshot.jpg?2)](https://bluecolored.de/bluemap)

BlueMap comes as a Spigot/Paper or Sponge Plugin, as a Fabric or Forge-Mod and you can also use BlueMap without any Server
from the Command-Line as a standalone tool.

If installed as a Plugin/Mod, BlueMap **renders asynchronously** to your MinecraftServer-Thread. 
This means at no time it will block your server-thread directly. 
So as long as your CPU is not fully utilized, your server should not be slowed down while BlueMap is rendering.


## Using BlueMap
You can download upstream BlueMap from [here](https://github.com/BlueMap-Minecraft/BlueMap/releases) (for this 1.19.2 backport see [Download](#download) above).  
Read the [installation instructions](https://bluemap.bluecolored.de/wiki/getting-started/Installation.html) to get started!

Here you can see how many servers are using BlueMap:

[![BlueMap Graph](https://metrics.bluecolored.de/bluemap/graph.php?1)](https://metrics.bluecolored.de/)

## Development
### Clone
If you have git installed, simply use the command `git clone --recursive https://github.com/BlueMap-Minecraft/BlueMap.git` to clone BlueMap.

### Build
In order to build BlueMap you simply need to run the `./gradlew release` command in BlueMap's root directory.
You can find the compiled JAR files in `./build/release`.

### Issues
You found a bug, have another issue?  
First, make sure it's not on your end, if you are unsure you can always ask about it in our [Discord](https://bluecolo.red/map-discord).  
If you are sure it's a bug on BlueMap's end, you can create an issue [here](https://github.com/BlueMap-Minecraft/BlueMap/issues).
Make sure to follow the [contributing guidelines](.github/CONTRIBUTING.md) when creating an issue.

### Contributing
See the [contributing guidelines](.github/CONTRIBUTING.md).

## Links
**TODO-List:** https://github.com/orgs/BlueMap-Minecraft/projects/2  
**Wiki:** https://bluecolo.red/map-wiki  
**Discord:** https://bluecolo.red/map-discord  
**Reddit:** https://www.reddit.com/r/BlueMap  

---

[![JetBrainsLogo](https://bluemap.bluecolored.de/assets/jetbrains.svg)](https://www.jetbrains.com/?from=BlueMap)<br>
<br>
Special thanks to [JetBrains](https://www.jetbrains.com/?from=BlueMap) for giving out an OpenSource-Licence for BlueMap development!
