# Immersive Library

Shared pieces for the Immersive mods and ToroQuest Revamped (Minecraft 1.12.2, Forge 14.23.5).

Who owns what across the mods, who is working on what, and the shared checks: `ARCHITECTURE.md`, `DELEGATION.md` and
`INTEGRATION_TESTS.md`.

Mo' Bends is **optional** (`after:mobends`). Without it the library loads and every call works; with Mo' Bends
2.0.0-alpha.3 or later (CurseForge project 231347, file 9564840) on a client, Mo' Bends also draws the poses below. The
library touches Mo' Bends only on a client that has it, so a dedicated server never loads a Mo' Bends class. A mod whose
moves need Mo' Bends (ToroQuest Revamped, Immersive Combat) requires it itself; Immersive Spawning doesn't need it.

## Inventory tabs

Tabs down the right edge of the survival inventory, one per screen a mod opens from it. The library draws and stacks
them, keeps them on the inventory as the recipe book moves it, and shows their tooltips.

They look like ribbon bookmarks coming out from under the inventory, each with a swallowtail end: red, blue, green,
purple, amber and teal down the stack, then the same colours again. The mouse over a ribbon slides it further out, and
the recipe book's stays out while the book is open. **Ribbon Look** off in the config gives the plain tabs from before.
`tools/inventory-tabs/ribbons.py` draws `textures/gui/inventory_ribbons.png`, byte for byte; change its numbers and run it
to change the ribbons.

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
(Fog > Show Fog From Mods). Leaving a world or changing dimension clears every fog: a mod that wants its fog in the new
dimension asks again (on the server, from `PlayerChangedDimensionEvent`).

Since `FogApi.VERSION` 2 there are two more kinds of fog, and a way to read the finished colour:

```java
// Fog thicker than linear fog can show. Thickness is a place on one ramp: up to 0.5 the world's linear fog closes in
// to 48 blocks; from 0.5 it is exponential (EXP2) fog, until 1/16 of a thing is left at 21 blocks at 1.
FogApi.request("mymod:haunting", Fog.exponential(0x353638, 1.0F, 240).withNightShare(0.3F));
FogApi.request("mymod:haze", Fog.exponential(0x5e7a96, 0.6F, 240).withThickestSight(21.0F));

// Colour only: each channel becomes the fog's brightness times a multiplier (0-2), turned 0.45 of the way.
FogApi.request("mymod:eye", Fog.tint(0.95F, 0.72F, 1.25F, 0.45F, 40));

// The fog colour once every mod's tint has had its turn, for a sky renderer or particles to match (client).
float[] rgb = FogApi.finalColour();
```

- An exponential fog's colour turns as far as its thickness (`withColourShare` changes that); `withNightShare` sets
  how dark its colour is at night (default 0.2, the sky's own).
- Past halfway the library draws the fog in Forge's `FogDensity` event and cancels it. Every other fog, linear ones
  too, is folded into that density (a linear fog counts as the density that leaves 2% where it ends), so a horde's fog
  still closes in under a haunting.
- Ask here rather than cancelling `FogDensity` yourself. Forge 1.12.2 (`EntityRenderer.setupFog`) skips vanilla's
  fog and `RenderFogEvent` whenever `FogDensity` is cancelled, which drops every linear fog drawn there. The library
  also folds its fogs into a `FogDensity` another mod cancelled, only ever thicker, but only one of them can set the
  fog's mode.
- A server can send these fogs too; a client with an older library draws them as plain linear fog.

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
  is gone or dead, when a player respawns or changes dimension, and all of them on leaving a world.
- Only a pose's own key stops it: no mod can stop another's, except by interrupting it under these rules.

**Between players**: a pose started on the server goes to every player tracking the entity whose client has the
library (a few bytes each start and stop). A player who comes near later is sent the poses still playing, part way
through: the ones every other client shows, by the rules above (not one that was interrupted or blocked). Nothing is sent from clients.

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

The library has one network channel (`immersivelibrary`: fog, poses, player forms, then crowd control holds); anyone can still join a server with or without it.

## Click claims

Which mod a press of the attack or use mouse button belongs to, decided in one place. A mod registers a claimant with a
rank on the client during loading. Each press in game (no screen open) is offered to the claimants, highest rank first.
The first one that claims it acts on it, the press is cancelled, and no other claimant is asked. A press nobody claims
goes on to vanilla and every other mod as before. Releases are never claimed.

Ranks: `STRUGGLE` (300, a player held fast), `HELD` (250, the library's own: a player held by crowd control, below),
`MENU` (200, a selector open in the world), `ABILITY` (100, a click that fires an ability on what is aimed at). A mod that acts on every click, as a combat mod does, doesn't register: it leaves
a press alone when `ClickClaims.isClaimed(event)` says another mod took it. The log lists every claimant when the game
starts.

```java
ClickClaims.register("mymod:struggle", ClickClaims.STRUGGLE, (mc, button) -> {
    if ( !heldFast(mc.player) ) return false;
    struggle(mc);
    return true;
});
```

Keys too (`ClickClaims.VERSION` 2), for a claimant that asks: register with `keys` true, and a key bound to attack or
use is offered to it in the same order of ranks. A key press claimed is spent before vanilla reads it (the binding let
go and its queued presses read). Forge's `KeyInputEvent` can't be cancelled, so a mod that acts on every key press
itself asks `ClickClaims.isClaimed(keyEvent)`. A claimant registered without `keys` is asked about the mouse only, as
before, so a mod that still handles keys itself isn't asked twice about one press; when it moves its keys here, it
deletes its own key handler. The library's `HELD` claimant asks for keys.

```java
ClickClaims.register("mymod:bite", ClickClaims.ABILITY, (mc, button) -> bite(mc, button), true);

@SubscribeEvent(priority = EventPriority.LOW)
public void onKey(InputEvent.KeyInputEvent event) {
    if ( ClickClaims.isClaimed(event) ) return;  // another mod's claim took it
    ...
}
```

## Player forms

What body each player is drawn in, decided in one place (`api.PlayerForms`). The mod that draws a form declares it on
both sides in pre-init, and says whether it keeps the player's own model (a centaur's rider) or replaces it with a
stand-in (a wither skeleton, a werewolf, a sheep). Any mod gives a player a form on the server, from a source of its own
(a keystone, a curse, a spell) and at a priority, and takes it back when the reason ends. The giver doesn't need the
drawing mod: a form nobody declared is never anyone's body, so the player is drawn as themselves.

Priorities: `LOOK` (100, a body the player chose: a keystone's), `TRANSFORMATION` (200, a change that comes over them:
a werewolf at night, a bat form), `IMPOSED` (300, done to them: a polymorph). The player's body is the declared form with
the highest priority they have, the one given first when two are level. The server decides it and sends each player's
forms to the player and everyone who sees them; each client works out the same body. Each form's drawing draws only
while `PlayerForms.isBody(player, form)`, and its rules (what the body can hold, ride, how it moves) apply only then.
`keepsModel(player)` says whether the player's own model is drawn, which is when what a mod adds to it (ears, wings,
eyes) is drawn and works. `PlayerFormEvent` is posted on both sides when a player's body changes. The log lists every
form when the game starts.

```java
// The drawing mod, both sides, pre-init
PlayerForms.declare("toroquest", "centaur", true);
// Any mod, on the server
PlayerForms.give(player, "toroquest:centaur", "bettercombat:keystone", PlayerForms.LOOK);
PlayerForms.take(player, "toroquest:centaur", "bettercombat:keystone");
// The drawing, client
if ( !PlayerForms.isBody(player, "toroquest:centaur") ) return;
```

What is added to the player's own model (ears, wings, glowing eyes) is an attachment: declared with
`declareAttachment`, given and taken on the server with `attach` and `detach`, never a body, and as many at once as
the player is given. Its drawing draws while `PlayerForms.wears(player, attachment)`: given, and on the player's own
model. A form or attachment can carry a value (`give(player, form, source, priority, value)`, read with
`value(player, form)`: how big a giant is). A client can cue a moment in a player's drawing (`PlayerForms.cue(player,
"modid:name")`, a wing beat); the drawing mod hears it as a `PlayerFormCueEvent`.

```java
PlayerForms.declareAttachment("toroquest", "elf_ears");               // the drawing mod, both sides
PlayerForms.attach(player, "toroquest:elf_ears", "bettercombat:keystone"); // any mod, server
if ( !PlayerForms.wears(player, "toroquest:elf_ears") ) return;       // the drawing, client
```

`client.forms.StandIns` keeps each player's stand-in for a form (made the first time, made again in a new world, dropped
when the player leaves the form or the world closes), copies the player's pose onto it (`copyPose`, or its parts
`copyPlace`, `copyTurn`, `copyLimbs`; and `copySwing`, `copyActiveHand`, `copyMotion`, `copyEquipment`), and has it take
the player's poses (`Poses.poseAs`), so Mo' Bends poses the stand-in as the player's own moves pose the player.
`PlayerForms.ghost(player, ticks)` and `isGhost` (client) mark a player drawn pale and see-through, whatever their
body: each form's drawing honours it.

## Crowd control

Players held so they can take no action, decided in one place (`api.CrowdControl`): pinned by a werewolf, swallowed by
a Sandworm, turned into a sheep, frozen in ice. A mod holds a player on the server, from a source of its own and for a
number of ticks, and lets go when the reason ends. Held again before the ticks run out, the hold goes on, so a mod
holding while something lasts holds again each tick for a few ticks (`CrowdControl.RENEWED`), and a hold whose maker
is gone without letting go lapses on its own instead of leaving the player stuck. Death and leaving the server end
every hold.

While any hold lasts, the library stops, for every mod at once: walking, strafing, jumping, sneaking, and steering or
leaving a mount; the attack and use clicks (claimed at `ClickClaims.HELD`, after a struggle's claim, so a hold the
player struggles out of still gets its clicks); attacking, using an item, and using or breaking a block or a creature
(cancelled first, on the client and on the server); the inventory, hotbar, swap-hands, pick-block and drop keys, and
the mouse wheel. As a hold starts, whatever the hands were doing stops (no bow left drawn, no food finished) and an
open inventory or container closes. Looking around, chat and the pause menu stay free. A mod may still move a held
body itself (a sheep that wanders): the library zeroes movement before other mods hear of it.

Each mod asks `CrowdControl.isHeld(player)` before an action of its own (an ability key, a leap, a dodge): a held
player takes none. On a client it is known only for that client's own player. Rooted but free to act (buried to the
neck and digging out) is not a hold: that mod keeps the player's feet itself.

```java
// A mod, on the server
CrowdControl.hold(player, "toroquest:pin", CrowdControl.RENEWED);   // each tick while pinned
CrowdControl.hold(player, "mymod:ice", 60);                         // three seconds, once
CrowdControl.release(player, "toroquest:pin");
// Any mod, either side, before an action of its own
if ( CrowdControl.isHeld(player) ) return;
```

## Using it in a build

The owner's mods are developed together in one fixed setup, and each is built against one local jar of this library:
the one built in a clone of this repository next to the mod's own.

```
immersive-library/               ./gradlew build  ->  build/libs/immersivelibrary-1.12.2-0.0.0-dev.jar
immersivecombat-talent-update/   built against that jar
tqr/                             built against that jar
immersive-spawning/              built against that jar
```

```groovy
repositories {
    // Immersive Library: the jar built in the clone next to this one, or in the folder given with -PimmersiveLibraryDir=...
    ivy {
        url = file(findProperty('immersiveLibraryDir') ?: '../immersive-library/build/libs').toURI()
        layout 'pattern', { artifact '[module]-1.12.2-[revision].[ext]' }
        metadataSources { artifact() }
    }
}
dependencies {
    implementation fg.deobf('bglandolt:immersivelibrary:0.0.0-dev')
}
```

The setup:
- **One permanent version,** `0.0.0-dev`, for every one of the owner's mods until a public release. Git commits track
  changes. The jar's manifest names the commit it was built from (`Git-Commit`, with `-dirty` when the tree had changes
  not committed): `unzip -p <jar> META-INF/MANIFEST.MF`.
- **No version ranges between the owner's mods:** a mod requires `required-after:immersivelibrary`, with no `@[...]`.
  `0.0.0-dev` sorts below every release, so a range such as `@[1.1.0,)` would refuse it.
- **When the library changes,** build it (`./gradlew build`), then rebuild every mod that uses it. A mod picks up the new
  jar on its next build: Gradle doesn't cache a jar from a local folder, and ForgeGradle redoes its readable-names copy
  when the jar changes.
- **No releases and no version branches.** The old 1.0.0 to 1.0.2 jars left the repository on 25 Dec (no build named
  them; Git's history keeps them).
- **Fixed:** Forge 1.12.2-14.23.5.2860, ForgeGradle 3.0.197, Gradle 4.9 (the wrapper), mappings snapshot
  20171003-1.12, Java 8, and every outside mod at an exact file.

Building: Java 8, `./gradlew build` (also runs the fog, fog face, pose, player form and crowd control tests).

