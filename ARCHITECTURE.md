# The Immersive mods: who owns what

This file records the lasting decisions: which mod owns each system, and the rules between the mods. Work in progress is
on `DELEGATION.md`, and shared test results are in `INTEGRATION_TESTS.md`. Only the owner changes an entry here, and each
entry gives its date.

**The principle: shared infrastructure, separate gameplay** (owner, 19 Dec):
- The library holds a mechanism when two mods would otherwise each build it and collide over it. It has no gameplay of
  its own.
- A system does not move here just because several mods touch it. It moves when there is a real integration problem to
  solve.
- For example, TQR draws the centaur, IC decides what the centaur is good at in a fight, and the library decides which
  body a player has.

## The mods

| Mod | Repository (default branch) | Requires | Owns |
|---|---|---|---|
| Immersive Library (IL) | `bglandolt/immersive-library` (`main`) | Forge; Mo' Bends optional | Shared mechanisms only |
| Immersive Combat (IC) | `bglandolt/immersivecombat-talent-update` (`main`) | IL, Mo' Bends, Elenai Dodge 2 | Combat rules (swings, hits, parries, weapons, NPC combat mechanics), talents and keystones (their rules, not their looks) |
| ToroQuest Revamped (TQR) | `bglandolt/tqr` (`main`) | IC, IL, Mo' Bends, GeckoLib | The living world: civilizations, provinces, reputation, quests, NPCs and followers, bosses, the curses, and every body or look a player is drawn in |
| Immersive Spawning (ISP) | `bglandolt/immersive-spawning` (`claude/stage-1-encounter-director`) | IL, for horde fog (on its pending branch); server side | Encounters, population, hordes, what spawns where and when |
| Immersive Vehicles | `bglandolt/immersive-vehicles` (`main`) | IL (crowd control, click claims) | Ships, airships and other moving structures |

**Never moves into the library** (owner, 18 Dec):
- talents, quests and dialogue;
- provincial reputation: the system stays in TQR, though other mods may ask about it through an interface;
- boss behaviour, follower recruitment and NPC combat tactics;
- population simulation;
- IC's combat rules.

## Who owns each system

| System | The library owns | The mods own |
|---|---|---|
| Fog | Drawing, combining and priority of fog from several sources, and the transitions between them | When fog starts and what it means: ISP's horde fog; TQR's haunting sky, storm sign and corrupt sky |
| Screen vignettes | Drawing, blending and priority of overlays from several sources | When an overlay shows and what it means: IC's status vision; TQR's danger, vampire, struggle and boss overlays |
| Mo' Bends | The shared hooks: poses, and stand-ins that take their player's poses | Each animation: TQR's NPC animation data, IC's first-person swings |
| Player forms | Which body each player has (one, decided on the server), syncing it, attachments, and a form's lifecycle | TQR declares and draws every body and attachment; IC's keystones and TQR's curses give them |
| Clicks | Which action gets a mouse click: struggle, then held, then menu, then ability, then combat | The actions themselves |
| Crowd control | Which players are held (`CrowdControl`, decided on the server), syncing it, and stopping a held player's movement, clicks, interactions and item keys for every mod | When a hold starts and ends (TQR's werewolf pin, Sandworm jaws, polymorph); each mod asks `isHeld` before an action of its own |
| NPC combat | Typed contracts only, when built | IC's mechanics; TQR's tactics |
| Spawning | Shared interfaces, only where needed | ISP's spawning director; TQR's encounters |
| Vehicles | Shared integration, only where needed, after an audit | Vehicle physics and movement |

**Gameplay follows the active body** (owner, 19 Dec):
- An advantage that comes with a form applies only while that form is the player's body (`PlayerForms.isBody`). A
  centaur polymorphed into a sheep keeps none of the centaur's combat advantages.
- A form never makes a real entity in the game's rules. For example, a centaur counts as mounted for a lance through IC's
  own check, but it is never riding anything, and gets no passenger, mount or dismount behaviour.

## Rules between the mods

- **No unnecessary text, in every mod** (owner, 23 Dec):
  - Agents don't add text the game doesn't need. No narration of what the player feels or what is happening to them (no
    "your blood runs hot and a curse runs through you"), no flavour lines, and no status lines for what the game can show
    with a sound, particles, movement or the state of the world. If it can't be shown, leave it out. Errors go to the log.
  - Text that does a job stays: guards', bandits' and other people's dialogue, notices, quest text, Immersive Combat's
    talent descriptions, item names and menus. Each mod's own rules on that text still apply.

- **API changes** (owner, 19 Dec):
  - While a migration is under way, a public class in `api` keeps working for every mod that uses it. Change it only by
    adding to it, and raise its `VERSION` by one.
  - Once every user has moved off the old part, a deliberate cleanup may remove it, given a row on the board and the
    owner's yes.
  - Shims and old paths are not kept forever.
- **Calls between the owner's own mods**:
  - Each typed link is a contract in the library. Each mod registers its side, and says what it does when the other mod
    is missing.
  - No reflection between the owner's own mods, and no circular dependencies.
  - The contract has a version, and an incompatible implementation is reported at startup.
  - Today there are still about 35 lookups by name; the "Typed links" row on the board tracks them.
- **One development setup** (owner, 18 Dec):
  - Every mod stays at `0.0.0-dev` and builds against the one local library jar (`../immersive-library/build/libs`, or
    `-PimmersiveLibraryDir=`).
  - Forge 1.12.2-14.23.5.2860, ForgeGradle 3.0.197, Gradle 4.9, the mappings snapshot_20171003 and Java 8 stay as they
    are.
  - No version ranges, release jars or version branches.
- **Mo' Bends** (owner, 19 Dec):
  - IC and TQR require it.
  - The shared integration notes (what Mo' Bends does to a player's drawing, and how a stand-in or attachment works with
    it) belong here. Each mod keeps the notes on its own animations.
  - Today the shared notes are in IC's `docs/MO_BENDS.md`; the "Mo' Bends notes" row on the board tracks the move.
