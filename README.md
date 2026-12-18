# Immersive Library

Shared pieces for the Immersive mods and ToroQuest Revamped (Minecraft 1.12.2, Forge 14.23.5).

Mo' Bends is **optional** (`after:mobends`). Without it the library loads and every call works; with Mo' Bends
2.0.0-alpha.3 or later (CurseForge project 231347, file 9564840) on a client, Mo' Bends also draws the poses below. The
library touches Mo' Bends only on a client that has it, so a dedicated server never loads a Mo' Bends class. A mod whose
moves need Mo' Bends (ToroQuest Revamped, Immersive Combat) requires it itself; Immersive Spawning doesn't need it.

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

## Poses

Poses a mod puts players and mobs in. The library holds the shared part only: which entity is in which pose, how far
each has faded in, the rules for poses that meet on one body part, and sending them to every player who can see the
entity. Each mod keeps its own moves: the animation JSON (or its own drawing) and when a move starts.

```java
// Pre-init, both sides, the same on both: the parts it moves, its priority, its longest hold (0: until stopped).
Poses.declare("mymod", "lunge", PoseParts.UPPER, Poses.ACTION, 40);
// When the move starts and ends. On the client: this client only (the player's own move, at once).
// On the server: sent to every player who can see the entity, and to the entity itself if it is a player.
Poses.start(entity, "mymod", "lunge", 3);  // fade in over 3 ticks
Poses.stop(entity, "mymod", "lunge", 5);   // fade out over 5 ticks
// On the server, for a move the player's own client already posed: everyone else.
Poses.startForOthers(player, "mymod", "lunge", 3);
```

**When poses meet** (one entity, one body part):

- Poses on different parts (`PoseParts`: head, body, right arm, left arm, legs) play together.
- A pose can't start over a higher-priority pose on a part it moves (`Poses.AMBIENT` 100 < `ACTION` 200 < `REACTION`
  300). It interrupts the same or lower priority there, whichever mod's; the newest start wins a tie.
- An interrupted pose fades out over the ticks the new one takes to fade in, so on every part the weights add up to at
  most 1: a cross-fade, never two poses pulling one bone at full strength.
- A pose with a longest hold stops by itself, so a lost stop can't leave an entity stuck. Poses go when their entity
  is gone or dead, and all of them on leaving a world.
- Only a pose's own key stops it: no mod can stop another's, except by interrupting it under these rules.

**Between players**: a pose started on the server goes to every player tracking the entity whose client has the
library (a few bytes each start and stop). A player who comes near later is sent the poses still playing, part way
through. Nothing is sent from clients.

**Drawing**: with Mo' Bends, animators read `{"mymod:lunge": []}` (how far in, 0-1) and `{"mymod:lunge_ticks": []}`
(ticks since it started), on any living entity, players included. To pose the player, put an extension in the mod's
resources, `assets/mymod/bends/extensions/lunge.json`:

```json
{"formatVersion": 2, "id": "mymod:lunge", "type": "mobends:player", "animator": "mymod:bends/animators/lunge.json"}
```

and in that animator, a layer that falls through while `{"mymod:lunge": []}` is 0 and poses the bones while it isn't
(Mo' Bends' `misc/kumo-format.md`, *Extensions*); use the weight as the layer's mix, so the cross-fade above is what
the player sees. Without Mo' Bends, `Poses.weight` reads the same number for a mod's own drawing. `Poses` is only ever
added to, never changed. Players can turn poses off in the config (Poses > Show Poses From Mods).

## Fog faces

Faces that come out of the fog: the drawing, fading and movement, for any mod's fog. The mod keeps its pictures and
decides when a face comes. A face comes out of the fog as it nears, drifts toward the viewer's eyes, and dissolves at
the end of its life, when it comes too near, or when looked at; it is half see-through and greyed by the fog.

```java
// Pre-init, client: textures under assets/mymod/textures/, put on the block atlas by the library.
FogFaces.declareSprites("mymod:particle/face_0", "mymod:particle/face_1");
// When a face should come (client): at the edge of sight, in the open, with a clear line from the eyes.
if (FogFaces.count("mymod:ghosts") == 0)
    FogFaces.spawn(FogFace.of("mymod:ghosts", "mymod:particle/face_0", "mymod:particle/face_1")
            .size(3.6F, 4.8F).maxAlpha(0.5F).dissolve(6.0D, 10.0F, 30));
```

By default a face fades with the library's fog (`FogApi`); a mod with fog of its own passes its thickness
(`.strength(() -> myFog.thickness())`). At most 8 faces are out at once. Players can turn faces off in the config
(Fog > Show Fog Faces).

The library has one network channel (`immersivelibrary`: fog, then poses); anyone can still join a server with or without it.

## Click claims

Which mod a press of the attack or use mouse button belongs to, decided in one place. A mod registers a claimant with a
rank on the client during loading. Each press in game (no screen open) is offered to the claimants, highest rank first.
The first one that claims it acts on it, the press is cancelled, and no other claimant is asked. A press nobody claims
goes on to vanilla and every other mod as before. Releases are never claimed.

Ranks: `STRUGGLE` (300, a player held fast), `MENU` (200, a selector open in the world), `ABILITY` (100, a click that
fires an ability on what is aimed at). A mod that acts on every click, as a combat mod does, doesn't register: it leaves
a press alone when `ClickClaims.isClaimed(event)` says another mod took it. The log lists every claimant when the game
starts.

```java
ClickClaims.register("mymod:struggle", ClickClaims.STRUGGLE, (mc, button) -> {
    if ( !heldFast(mc.player) ) return false;
    struggle(mc);
    return true;
});
```

Only mouse buttons: a key bound to attack or use on the keyboard stays each mod's own.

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
    implementation fg.deobf('bglandolt:immersivelibrary:1.2.0-SNAPSHOT')
}
```

Building: Java 8, `./gradlew build` (also runs the fog, fog face and pose tests); the jar is `build/libs/immersivelibrary-1.12.2-<version>.jar`.

While Immersive Combat, ToroQuest Revamped and Immersive Spawning are developed together, the library has one development
version, `1.2.0-SNAPSHOT`, and no separate releases. Its jar in `releases/` is replaced as work lands, and its manifest's
`Git-Commit` names the commit it was built from (`unzip -p <jar> META-INF/MANIFEST.MF`). Two things follow:
- Gradle keeps a jar it has fetched from `releases/` and doesn't look for a newer one under the same version, so a mod
  picks up a replaced jar only when built with `--refresh-dependencies`.
- A `-SNAPSHOT` sorts before its release, so a mod requires `immersivelibrary@[1.1.0,)` or `@[1.2.0-SNAPSHOT,)`, never
  `@[1.2.0,)`, which would refuse this jar.

The jars of the earlier versions (1.0.0 to 1.0.2) stay in `releases/`: builds pin a version.

The tab art is a placeholder.
