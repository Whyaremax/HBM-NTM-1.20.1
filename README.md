# HBM NTM 1.20.1

A mod that ports 1.7.10 HBM to modern Forge and uhh, a more overpowered HBM mod
for 1.20.1. This is my personal build based on HBM Modernized. I also added back some
stuff like ITER, and maybe some dark humor.

## Download

Grab the mod JAR from [GitHub Releases](https://github.com/Whyaremax/HBM-NTM-1.20.1/releases)
and put it in your `mods` folder. Use **Minecraft 1.20.1**, **Forge 47.4.20 or
newer for 1.20.1**, and **Java 17**. Architectury is bundled.

This is a pre-release. Back up your world before trying it.

## Build from source

Install Git and JDK 17, then run the following commands.

```sh
git clone https://github.com/Whyaremax/HBM-NTM-1.20.1.git
cd HBM-NTM-1.20.1
./gradlew :1.20.1-forge:build
```

On Windows, run `gradlew.bat :1.20.1-forge:build` from Command Prompt. The mod
JAR is in `versions/1.20.1-forge/build/libs/`. Use the JAR without `-sources`
or `-javadoc` in its name.

## Credits and license

Just respect the original creators and the licenses and stuff. Credit to
[HBMTheBobcat and the original HBM contributors](https://github.com/HbmMods/Hbm-s-Nuclear-Tech-GIT),
[Raptor324 and the HBM Modernized team](https://github.com/Raptor324/HBM-Modernized),
and [Alcater and the Extended Edition team](https://github.com/Alcatergit/Hbm-s-Nuclear-Tech-GIT).

The Modernized code is [GPL-3.0](LICENSE). Original HBM code and reused assets
retain their applicable licenses, including [LGPL-3.0](LICENSE.LESSER).
See [Attribution](ATTRIBUTION.md) for the details.

Anyways, this is more like for myself. I just threw it out there. Idk, have fun.
