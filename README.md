# <sub><sub><sub><sub><img src="https://fromthearakiel.github.io/assets/curiosfabric/logo.png" width="64"></sub></sub></sub></sub> Curios Fabric

**Curios Fabric** aims to replicate the Curios inventory experience from (Neo)Forge on Fabric, for both players and developers. The project is split into two parts: Core and Compat.

## Core
[![CurseForge Downloads](http://cf.way2muchnoise.eu/full_1744393_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/curios-refabric) [![CurseForge Versions](https://cf.way2muchnoise.eu/versions/1744393.svg)](https://www.curseforge.com/minecraft/mc-mods/curios-refabric/files)

[![License](https://img.shields.io/badge/License-LGPLv3-green)](https://www.gnu.org/licenses/lgpl-3.0.txt) [![Mod Loader](https://img.shields.io/badge/mod%20loader-fabric-1F6FEB?style=flat-square)](https://fabricmc.net/use/installer/) [![Maven Central](https://img.shields.io/maven-central/v/io.github.fromthearakiel/curiosfabric)](https://central.sonatype.com/artifact/io.github.fromthearakiel/curiosfabric)

**Core**'s main function is to provide a series of APIs for developers to build on, along with a basic Curios inventory. You can think of it as a genuine, fully-fledged Curios API on Fabric.

[![LGPLv3 Logo](https://fromthearakiel.github.io/assets/license/logo/lgplv3.png)](https://www.gnu.org/licenses/lgpl-3.0.txt)As you can see, Core uses the **LGPLv3** license. 

Core will support as many versions as possible while guaranteeing stability at the API level. All APIs planned for removal will be marked in advance with JetBrains annotations, allowing developers to migrate between versions smoothly. You can read our [**Wiki**](https://github.com/FromtheArakiel/Curios-Fabric/wiki) for more information about the API.

Core requires [GeminiLib](https://www.curseforge.com/minecraft/mc-mods/geminilib) and [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) as dependencies.

## Compat
[![CurseForge Downloads](http://cf.way2muchnoise.eu/full_1874724_downloads.svg)](https://www.curseforge.com/minecraft/mc-mods/curios-fabric-compat) [![CurseForge Versions](https://cf.way2muchnoise.eu/versions/1874724.svg)](https://www.curseforge.com/minecraft/mc-mods/curios-fabric-compat/files)

[![License](https://img.shields.io/badge/License-GPLv3-red)](https://www.gnu.org/licenses/gpl-3.0.txt) [![Mod Loader](https://img.shields.io/badge/mod%20loader-fabric-1F6FEB?style=flat-square)](https://fabricmc.net/use/installer/)

**Compat** provides compatibility features for players. It offers compatibility with the mainstream Curios-style inventory mods in the community, and at runtime it suppresses and absorbs the runtimes of the mods it's compatible with, so that what players ultimately get is a unified Curios inventory system.

[![GPLv3 Logo](https://fromthearakiel.github.io/assets/license/logo/gplv3.png)](https://www.gnu.org/licenses/gpl-3.0.txt)As you can see, yes, Compat uses the **GPLv3** license. 

This means that referencing or forking the Compat part is subject to **stricter** constraints.

Moreover, I don't **recommend** that addon mod authors develop their mods by depending on Compat, as its behavioral stability is not guaranteed. For players, all you need to do is load Core, Compat, the compatibility targets, and the excellent Curios-style mods you want to play with at the same time, and you'll get a truly unique gaming experience.

Compat **does not guarantee support for every version** — this means you may encounter situations where some Minecraft versions have Core but no Compat.

If you want to develop your own Compat, please use the extension points reserved at [common/extension/](https://github.com/FromtheArakiel/Curios-Fabric/tree/1.21.1/src/main/java/dev/arakiel/curiosfabric/common/extension). Looking forward to seeing your work!

Compat requires Core as a dependency, obviously.

---

### **How Will It work?**

First of all, you need to know that **all compatibility modules require the original platform to be present**. 

For example, if you load Compat and Trinket at the same time, Compat will automatically enable its Trinket compatibility module. The specific effect is that Trinket's add-on modules, without needing recompilation, can enter CuriosFabric Core's curio system through the Compat bridge and work properly. 

The Compat compatibility for **Accessories** and **CuriosAPI** works the same way. However, in order for a (Neo)Forge mod like CuriosAPI to run properly on Fabric, you also need a (Neo)Forge-on-Fabric platform, such as [**Kilt**](https://www.curseforge.com/minecraft/mc-mods/kilt).

---

### **Version Support Plan**

You can find out about Compat's support status for other mods in the sheet below.

| Version | Curios API | Accessories | *Trinket |
|:---:|:---:|:---:|:---:|
| 1.20.1 | ✅ | ✅ | ✅ |
| 1.21.1 | ✅ | ✅ | ✅ |
| 26.x | **🚧** | **🚧** | **✅** |

- *Trinket means both the [Old Trinket](https://www.curseforge.com/minecraft/mc-mods/trinkets) by <u>EmilyPloszaj</u> (before Minecraft 26.1.2), and the [26.x port](https://www.curseforge.com/minecraft/mc-mods/trinkets-updated) by <u>Patbox</u> (at Minecraft 26.x)
- **🚧** means '**No plan now**', and **🏗️** means '**WIP**'.

## FAQ

Here are a few common questions along with my answers. If you have any other questions, feel free to ask.

- **Q: Will this mod support 26.3/26.4?**<br>**A:** Yes, it will, and it's currently in active development. However, we most likely won't backport it to a minor version like Minecraft 1.21.11.

- **Q: Can I include this mod in my modpack?**<br>**A:** Of course. Whether it's Core or Compat, no special permission is required.

- **Q: Does this project accept external contributions?**<br>**A:** Yes, and contributions are encouraged.

- **Q: I know the xxx project is doing something similar to yours—what do you think of the xxx project?**<br>**A:** Every developer's work has it own meaning. As for whose design is better—let's agree to disagree.

- **Q: Why hasn't this mod pulled in the xxx update from the upstream repository?**<br>**A:** CuriosFabric's internal implementation is vastly different from upstream's, so there may be some bugs — *ones that the upstream repository doesn't have but this repository does, and vice versa*. Therefore, this mod won't blindly follow every upstream update — unless there's an actual *API change*.

- **Q: How do I report an issue I've encountered?**<br>**A:** Just open an [Issue](https://github.com/FromtheArakiel/Curios-Fabric/issues). I hope you have logs — if it's a crash, please include the crash log (you can use [mclo.gs](mclo.gs) to show me your log); if it's abnormal in-game behavior, I'd like your mod list and screenshots from in-game.

## Gallery

![CompatClientShow](https://fromthearakiel.github.io/assets/curiosfabric/gallery/CompatClientShow.png)

<p align="center">(Take a look at Compat's final in-game UI.)</p>

---

![HowOrderGo.png](https://fromthearakiel.github.io/assets/curiosfabric/gallery/HowOrderGo.png)

<p align="center">(How will the slots line up?)</p>

## Pull dependencies

> It should be noted that only CuriosFabric Core has been uploaded to the Maven Central Repository.

```groovy
repositories {
    mavenCentral()
}
dependencies {
    modImplementation("io.github.fromthearakiel:curiosfabric:${curiosfabric_version}")
}
```

---

Since **GeminiLib** has not yet been uploaded to the Maven Central Repository, you can use CurseMaven or

```groovy
modCompileOnly("io.github.fromthearakiel:curiosfabric:${curiosfabric_version}:api@jar")
```
---

> Replace `${curiosfabric_version}` with the actual version of CuriosFabric you want to use.

## Credits

- Thanks to [TheIllusiveC4](https://github.com/TheIllusiveC4), who created the [Curios](https://github.com/TheIllusiveC4/Curios) mod, which provided a reference foundation for this mod.
- Thanks to [emilyploszaj](https://github.com/emilyploszaj), who created the [Trinkets](https://github.com/emilyploszaj/trinkets) mod, which brought the trinket slot system to the Fabric ecosystem.
- Thanks to [Blodhgarm](https://github.com/Dragon-Seeker), who created [αccessories](https://github.com/wisp-forest/accessories) and [αccessories Compatibility Layer](https://github.com/wisp-forest/accessories-compat-layer), which provided the implementation approach for a unified trinket slot system.
- Thanks to [BluSpring](https://github.com/BluSpring), who created the [Kilt](https://github.com/KiltMC/Kilt/tree/version/1.21.1) mod, which laid the foundation for running NeoForge mods on the Fabric platform.


