# Curios Fabric

**Curios Fabric** aims to replicate the Curios inventory experience from NeoForge on Fabric, for both players and developers. The project is split into two parts: core and compat.

Currently, development of both 1.20.1 and 1.21.1 has been completed.

## Core
<a href="https://www.curseforge.com/minecraft/mc-mods/curios-refabric"><img src="http://cf.way2muchnoise.eu/full_1744393_downloads.svg" alt="Curseforge Downloads"></a><a href="https://fabricmc.net/use/installer/"> <img src="https://img.shields.io/badge/mod%20loader-fabric-1F6FEB?style=flat-square" alt="Fabric"></a>

**Core**'s main function is to provide a series of APIs for developers to build on, along with a basic Curios inventory. You can think of it as a genuine, fully-fledged Curios API on Fabric.

![](https://www.gnu.org/graphics/lgplv3-88x31.png)As you can see, Core uses the **LGPLv3** license.

Core will support as many versions as possible while guaranteeing stability at the API level. All APIs planned for removal will be marked in advance with JetBrains annotations, allowing developers to migrate between versions smoothly.

You can read the [HOWtoUSE.md](https://github.com/FromtheArakiel/Curios-Fabric/blob/1.21.1/HOWtoUSE.md) for more information of the API.

## Compat
<a href="https://www.curseforge.com/minecraft/mc-mods/curios-fabric-compat"><img src="http://cf.way2muchnoise.eu/full_1874724_downloads.svg" alt="Curseforge Downloads"></a><a href="https://fabricmc.net/use/installer/"> <img src="https://img.shields.io/badge/mod%20loader-fabric-1F6FEB?style=flat-square" alt="Fabric"></a>

**Compat** provides compatibility features for players. It offers compatibility with the mainstream Curios-style inventory mods in the community, and at runtime it suppresses and absorbs the runtimes of the mods it's compatible with, so that what players ultimately get is a unified Curios inventory system.

![](https://www.gnu.org/graphics/gplv3-88x31.png)As you can see, yes, Compat uses the **GPLv3** license.

This means that referencing or forking the Compat part is subject to **stricter** constraints.Moreover, I don't **recommend** that addon mod authors develop their mods by depending on Compat, as its behavioral stability is not guaranteed. For players, all you need to do is load Core, Compat, the compatibility targets, and the excellent Curios-style mods you want to play with at the same time, and you'll get a truly unique gaming experience.

Compat **does not guarantee support for every version** — this means you may encounter situations where some Minecraft versions have Core but no Compat.

If you want to develop your own Compat, please use the extension points reserved at [common/extension/](https://github.com/FromtheArakiel/Curios-Fabric/tree/1.21.1/src/main/java/dev/arakiel/curiosfabric/common/extension). Looking forward to seeing your work!

## Q&A

Q:Can I include this mod in my modpack?

A:Of course. Whether it's Core or Compat, no special permission is required.

Q:Does this project accept external contributions?

A:Yes, and contributions are encouraged.

Q:How do I report an issue I've encountered?

A:Just open an [Issue](https://github.com/FromtheArakiel/Curios-Fabric/issues). I hope you have logs — if it's a crash, please include the crash log(You can use [mclo.gs](mclo.gs) to show me your log); if it's abnormal in-game behavior, I'd like your mod list and screenshots from in-game.

## Credits

Curios and its original API design were created by **C4 (TheIllusiveC4)**. Curios Fabric builds on that public API and gameplay model, and also acknowledges the Curios contributors, Trinkets maintainers, and the Fabric ecosystem projects that make compatibility work possible.

This project is maintained by **FromtheArakiel**.
