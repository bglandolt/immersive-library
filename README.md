# Immersive Library

Shared pieces for the Immersive mods and ToroQuest Revamped (Minecraft 1.12.2, Forge 14.23.5).

**Requires Mo' Bends 2.0.0-alpha.3 or later** on client and server (`required-after:mobends@[2.0.0-alpha.3,)`, CurseForge
project 231347, file 9564840), the same as ToroQuest Revamped and Immersive Combat.

## Inventory tabs

Tabs down the right edge of the survival inventory, one per screen a mod opens from it. The library draws and stacks
them, keeps them on the inventory as the recipe book moves it, and shows their tooltips.

Built in: the **recipe book** (vanilla's button beside the crafting grid is hidden while this tab shows) and the
**advancements**. ToroQuest Revamped adds the quest log, Immersive Combat the talents.

`config/immersivelibrary.cfg` (or the mod list's Config button) reorders and hides tabs by id. The log lists every
tab's id when the game starts.

With JEI installed, its item list keeps clear of the tabs.

A mod adds a tab on the client during loading:

```java
InventoryTabs.register(new InventoryTab("mymod:journal", 10) {
    public void drawIcon(Minecraft mc, int x, int y, boolean hovered) { /* 20x18 */ }
    public List<String> tooltip(Minecraft mc) { return Collections.singletonList("Journal"); }
    public void click(Minecraft mc) { /* open the screen */ }
});
```

## Fog

Fog that several mods can ask for at once without clashing. Each caller picks a source id and asks for fog under it;
asking again changes that fog, releasing fades it out. The thickest fog sets how far a player sees, colours are
averaged, and nothing one source does touches another's. Drawn with Forge's fog events only, in open air only (never
under water, in lava or while blind), and it never makes the fog thinner than it already is.

```java
// Server side: sent to that one player, if their client has the library (FogApi.canSee).
FogApi.request(player, "mymod:storm", Fog.of(0x8a9a7b, 0.9F, 100)); // colour, thickness 0-1, fade-in ticks
FogApi.release(player, "mymod:storm", -1);                          // fade out over the fog's own fade time

// Client side, for client-only effects (main thread):
FogApi.request("mymod:storm", Fog.of(0x8a9a7b, 0.5F, 60));
FogApi.release("mymod:storm", 40);
```

The colour is the fog's colour in full daylight and dims with the daylight. Thickness 0.9 leaves about 25 blocks of
sight at 12 chunks. `FogApi` is only ever added to, never changed. Players can turn it off in the config
(Fog > Show Fog From Mods).

## Poses (Mo' Bends)

Poses a mod puts players and mobs in, which Mo' Bends draws. The library holds no animations: a mod declares a pose,
starts and stops it on entities on the client, and ships its own Mo' Bends JSON that reads it.

```java
// Pre-init, both sides: Mo' Bends reads the names when it starts.
Poses.declare("mymod", "lunge");
// Client main thread, when the entity starts or ends the move (however the mod already learns that):
Poses.start(entity, "mymod", "lunge", 3);  // fade in over 3 ticks
Poses.stop(entity, "mymod", "lunge", 5);   // fade out over 5 ticks
```

Mo' Bends animators read `{"mymod:lunge": []}` (how far in, 0-1) and `{"mymod:lunge_ticks": []}` (ticks since it
started), on any living entity, players included. To pose the player, put an extension in the mod's resources,
`assets/mymod/bends/extensions/lunge.json`:

```json
{"formatVersion": 2, "id": "mymod:lunge", "type": "mobends:player", "animator": "mymod:bends/animators/lunge.json"}
```

and in that animator, a layer that falls through while `{"mymod:lunge": []}` is 0 and poses the bones while it isn't
(Mo' Bends' `misc/kumo-format.md`, *Extensions*). `Poses` is only ever added to, never changed. Players can turn poses
off in the config (Poses > Show Poses From Mods). The library sends nothing over the network for poses.

The library has one network channel (`immersivelibrary`); anyone can still join a server with or without it.

## Using it in a build

Each version's jar is kept in `releases/` (so a build can fetch it with no account or token):

```groovy
repositories {
    ivy {
        url = 'https://raw.githubusercontent.com/bglandolt/immersive-library/main/releases/'
        layout 'pattern', { artifact '[module]-1.12.2-[revision].[ext]' }
        metadataSources { artifact() }
    }
}
dependencies {
    implementation fg.deobf('bglandolt:immersivelibrary:1.2.0')
}
```

Building: Java 8, `./gradlew build` (also runs the fog and pose tests); the jar is `build/libs/immersivelibrary-1.12.2-<version>.jar`. A new version: raise `version`
in `build.gradle` and `VERSION` in `ImmersiveLibrary`, build, and add the jar to `releases/` (never replace an old one: builds pin a version).

The tab art is a placeholder.
