# Immersive Library

Shared pieces for the Immersive mods and ToroQuest Revamped (Minecraft 1.12.2, Forge 14.23.5).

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
    implementation fg.deobf('bglandolt:immersivelibrary:1.1.0')
}
```

Building: Java 8, `./gradlew build`; the jar is `build/libs/immersivelibrary-1.12.2-<version>.jar`. A new version: raise `version`
in `build.gradle` and `VERSION` in `ImmersiveLibrary`, build, and add the jar to `releases/` (never replace an old one: builds pin a version).

The tab art is a placeholder.
