![The One Probe (TOP) Logo](https://media.forgecdn.net/avatars/41/170/635991514554675962.png)
# The One Probe (TOP) - Minecraft Mod
_More immersive alternative for WAILA_

## Fabric 26.1.2

This branch targets Minecraft 26.1.2, Fabric Loader 0.19.3 or newer, and Java 25.
Install the mod on both the client and server alongside **Fabric API** and
**Forge Config API Port 26.1.5 or newer**. Team Reborn Energy API is bundled.
The existing `theoneprobe-common.toml` and `theoneprobe-client.toml` configuration
format is preserved. Open the settings by using a probe or running `/top config`;
`/top need` opens the introduction note.

Build with a Java 25 JDK:

Install a Java 25 JDK before building. `gradle/gradle-daemon-jvm.properties`
selects Java 25 for Gradle itself, including when your shell defaults to Java 17.
The compiler toolchain alone does not select the JVM that loads Fabric Loom.
If Gradle cannot find your JDK, set `JAVA_HOME` to its installation directory:

```sh
export JAVA_HOME=/path/to/jdk-25
export PATH="$JAVA_HOME/bin:$PATH"
```

```sh
./gradlew build
./gradlew runClient
./gradlew runServer
```

The playable jar and the API jar are written to `build/libs/`.
Run `./gradlew runClientGameTest` to exercise client/server packet exchange,
chest inspection, fluid component serialization, the welcome note, and command
screens in a temporary singleplayer world. This requires a graphical display.
The test mod is kept in `src/gametest` and is excluded from the release jar.

### Workspace development

This checkout is the `26.1.2_fabric` backport of the 26.2 Fabric branch, with version `26.1.2-15.0.1-fabric`. It uses Fabric API `0.155.3+26.1.2` and Forge Config API Port `26.1.5`, matching `../Multi_fabric`.

Open `../Multi_fabric/build.gradle` for integrated development. Add `-PsourceLibraries` to include this sibling checkout as `:TheOneProbe` and use both library source projects. Default workspace runs use the pinned Jenkins library artifacts:

```sh
cd ../Multi_fabric
./gradlew -PsourceLibraries :TheOneProbe:build :TheOneProbe:gametestClasses :McJtyLib:build :workspace:classes
./gradlew -PsourceLibraries :TheOneProbe:runClientGameTest
./gradlew -PsourceLibraries :workspace:runClient
```

Standalone and integrated builds, access-widener validation, all four McJtyLib JUnit checks, and TOP's client game test passed on Minecraft 26.1.2. The client test exercises a real client and integrated server, including packet exchange, chest contents, fluid component serialization, the welcome note and both command screens.

Native Fabric transfer regression checks also passed with both McJtyLib and TOP loaded; the log confirms McJtyLib registered its TOP provider. Run them from `../Multi_fabric` with `./gradlew -PsourceLibraries -PtransferTests :McJtyLib:runTransferTest`.

The client game test also passed with McJtyLib and JEI added to its runtime through a temporary Gradle init script, confirming the combined client/server runtime and TOP addon registration.

### Fabric addons

Implement `mcjty.theoneprobe.api.TheOneProbePlugin` and declare its class in your
addon's `fabric.mod.json`:

```json
"entrypoints": {
  "theoneprobe": ["your.package.TopPlugin"]
}
```

```java
public final class TopPlugin implements TheOneProbePlugin {
    @Override
    public void register(ITheOneProbe probe) {
        probe.registerProvider(new YourProbeInfoProvider());
    }
}
```

This callback runs after built-in providers are registered. It replaces NeoForge
IMC `getTheOneProbe` messages; addons must be compiled for Fabric.
The fluid API now uses `mcjty.theoneprobe.api.FluidStack`, which holds a Fabric
`FluidVariant` and an amount in millibuckets. `tank` and `tankHandler` accept
Fabric `Storage<FluidVariant>` and convert Fabric's droplets to millibuckets
(81 droplets per mB). Inventories use Fabric Transfer API; energy uses
[Team Reborn Energy API](https://github.com/TechReborn/Energy).
Legacy Baubles, Tesla, and RedstoneFlux integrations are inactive on this branch.
NeoForge's saved player attachment data is not migrated when switching loaders.

## Introduction to The One Probe (TOP)

The One Probe (or TOP in short) is a more immersive version of WAILA. You don't get to see the information tooltip all the time but only when you have the probe in your hand (note that this mod can be configured to show the information all the time just like WAILA).

The purpose of this mod is to show on-screen information about the block you are looking at whenever you hold the probe in your hand (or off-hand). The mod itself will show basic information like the name of the block, the mod for the block and also the tool to use for harvesting the block. In addition this mod will also show the amount of RF energy that is stored in the block (if the block supports RF) and if you are sneaking it will also give a list of all items that are in the block if it is an inventory (like a chest).

This mod is very configurable so you can disable all the features mentioned above if they do not fit your playing style or modpack.

This mod also has a flexible API that other mods can use to add more information. Deep Resonance will use this mod to show information about the crystals and liquids. RFTools will also have support for this mod. The API can be found [here](https://github.com/McJty/TheOneProbe/tree/master/src/main/java/mcjty/theoneprobe/api).

***

## Maven

    repositories {
        maven { // TOP
            url "https://maven.k-4u.nl"
        }

    dependencies {
        implementation "mcjty.theoneprobe:theoneprobe:${top_version}"
    }

## Probe items in datapacks and mods

Add items to `theoneprobe:hasprobe` to enable the probe when worn in the head
slot. For compatibility with existing packs, the same tag still enables the
probe in either hand for items whose equipment slot is something other than the
head. Add items to `theoneprobe:hasprobe_hand` to enable the probe specifically
in either hand, including for helmets intended to work while held.
Use `data/theoneprobe/tags/item/hasprobe.json` or `hasprobe_hand.json` in a datapack.

For an individual stack, set `ProbeDataComponents.PROBE_HAND` or
`ProbeDataComponents.PROBE_HEAD` to `Unit.INSTANCE` for either hand or the head
slot respectively. The component IDs are `theoneprobe:probe_hand` and
`theoneprobe:probe_head`. For example, `/give @s minecraft:stick[theoneprobe:probe_hand={}]`
gives a stick that works as a probe while held.

## Hiding block overlays

Register a side-safe predicate with
`probe.registerBlockBlacklist((player, level, pos, state) -> ...)` to hide a
block's entire overlay when it returns `true`, including cached information,
break progress and the tooltip frame. The position and current state are supplied
for the targeted block in the world. For example:

```java
probe.registerBlockBlacklist((player, level, pos, state) ->
        state.is(YourModBlocks.CONTROL_PANEL) && !player.isCrouching());
```

Register during your common `TheOneProbePlugin` entrypoint on both physical sides.
Predicates are additive, run on the client before cache lookup or network requests
and on the server before information providers, and must not modify game state
or reference client-only classes. Registrations last for the API instance's
lifetime. The interface method has a no-op default for other API implementations.

## Hiding entity overlays

In your common `TheOneProbePlugin` entrypoint, register a side-safe predicate with
`probe.registerEntityBlacklist((player, entity) -> ...)`. Return `true` to hide an
entity's entire overlay, including cached information and the tooltip frame.
For example, a vehicle mod can hide its control-panel entities and the vehicle
currently ridden by the viewing player.

Predicates are additive and coexist with the configured entity blacklist. They
run on the client before cache lookup or network requests, and on the server
before information providers. Register on both physical sides and avoid client-only
classes or changes to game state in predicates. Registrations last for the API
instance's lifetime. Existing providers and display overrides keep working; the
new interface method has a no-op default for other API implementations.

## Licence

#### MIT

This mod is licenced under the MIT licence. To see the full terms of the licence click [here](https://github.com/McJty/TheOneProbe/blob/1.20/LICENCE).

#### Modpack Permission

You're free to use the mod in your modpack.

***

## Credits

- [McJty](https://twitter.com/McJty) - Project Owner

**Copyright © 2023 McJty**
