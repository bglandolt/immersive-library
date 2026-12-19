# The Immersive mods: who owns what, what is moving, and how it lands

The one board for work that crosses between the owner's mods. Every agent working on any of them reads this first and
keeps its row true. A mod's own work (a TQR quest, an IC swing) stays in that mod's own notes; this board holds only what
touches more than one mod or moves something into this library.

**Coordinator:** not assigned yet (the owner's call). Whoever it is holds this board: hands out workstreams, keeps the
ledger true, checks the merge order of each cross-repo change, and asks the owner when two workstreams touch the same
thing. Until then the owner coordinates, and each session updates its own row.

## The mods

| Mod | Repository (default branch) | Requires | Owns |
|---|---|---|---|
| Immersive Library (IL) | `bglandolt/immersive-library` (`main`) | Forge; Mo' Bends optional | Shared mechanisms only, no gameplay of its own: what two mods would otherwise each do and collide over |
| Immersive Combat (IC) | `bglandolt/immersivecombat-talent-update` (`main`) | IL, Mo' Bends, Elenai Dodge 2 | Combat rules (swings, hits, parries, NPC combat through `NpcCombat`), talents and keystones (their rules, not their looks) |
| ToroQuest Revamped (TQR) | `bglandolt/tqr` (`main`) | IC, IL, Mo' Bends, GeckoLib | Villages, provinces, reputation, quests, NPCs, bosses, the curses, and every body or look a player is drawn in |
| Immersive Spawning (ISP) | `bglandolt/immersive-spawning` (`claude/stage-1-encounter-director`) | IL, for horde fog (on its pending branch); server side | What spawns where and when |
| Immersive Vehicles | `bglandolt/immersive-vehicles` (`main`) | Forge only | Moving structures, boats, blimps |

**Never moves into the library** (owner, 18 Dec): talents, quests, dialogue, provincial reputation (other mods may ask
about it through an interface; the system stays in TQR), boss behaviour, follower recruitment, NPC combat tactics,
population simulation. IC's combat rules stay IC's too.

## What the library owns, and what is moving into it

| System | In IL | Used by | State |
|---|---|---|---|
| Inventory tabs | `client.tabs` | IC (talents), TQR (quest log) | On `main`. |
| Fog and fog faces | `api.Fog`, `FogApi`, `FogFaces` | ISP (horde fog) | On `main`. TQR still writes fog itself (haunting sky, storm sign, corrupt sky): candidates to move onto IL's fog stack, so ISP's and TQR's fog stop fighting. Not audited. |
| Mo' Bends poses | `api.Poses`, `client.mobends` | IL's stand-ins (so TQR's forms) | On `main`. Mo' Bends is required by IC and TQR (it draws the player in third person). |
| Click claims | `client.input.ClickClaims` | IC (leaves claimed clicks alone), TQR (struggle, follower selector, bite) | Merged in all three (IL `main`, IC #170, TQR #263). Game test P7 not run. |
| Player forms | `api.PlayerForms`, `client.forms.StandIns` | TQR draws every body and attachment; IC's keystones give them by name | On the `claude/wonderful-tesla-t1jl40` PRs (below). Not run in game. |
| Screen vignettes | not yet | IC `StatusVision`; TQR `DangerVignette`, `VampireOverlay`, the werewolf pin and Sandworm swallow struggles, boss stares | The owner wants them in IL. Needs a source audit first: what each draws, when, and how they stack. Not built. |
| Typed links | not yet | the 35 lookups by name between IC, TQR and ISP | Next in the agreed scope: one interface per link group in IL (NPC combat, curses, reputation, regions, effects), each mod registering its side, versioned and checked at startup. Not started. |

**Mo' Bends:** what is shared is the library's poses and stand-ins (a stand-in takes its player's library poses, so
Mo' Bends animates the werewolf, the wither skeleton and the bat as it animates the player). TQR's animation data for
its NPCs (`assets/toroquest/bends`) stays TQR's; IC's first-person swings stay IC's. IC's `docs/MO_BENDS.md` is the
reference for what Mo' Bends does to a player's drawing; its table of looks now describes TQR's `form` package. Moving
that file here as the shared reference is open (the owner's call).

## How a change lands

1. **A row first.** Anything that moves between mods, or into the library, gets a row in the ledger below before code is
   written, with the owner's go-ahead for what moves.
2. **The library is only added to.** A public class in `api` is never changed, only added to, and its `VERSION` goes up
   by one. Plain logic gets unit tests (`src/test`). The README gets a section.
3. **One development setup** (owner, 18 Dec). Every mod stays at `0.0.0-dev` and builds against the one local library jar
   (`../immersive-library/build/libs`, or `-PimmersiveLibraryDir=`). No version ranges, release jars or version branches.
   When the library changes, rebuild it, then every mod that uses it.
4. **Merge order across repos.** The library first, then the mod that provides the thing (declares or draws it), then
   the mod that uses it. Each step must leave every `main` building and working. For the player forms: IL, then TQR, then IC
   (IC's keystones turn off where nothing declares their looks).
5. **The owner merges.** Before asking: bring the branch up to date with its `main` (merge, never rebase or force-push),
   build it, read the diff against `main`. Each repo's own rules apply in it (IC's and TQR's `CLAUDE.md`, TQR's handoff
   files).
6. **The game test is the owner's.** Agents build and check; none claims a result in Minecraft. Every report says which
   checks ran and what was not run in game. Evidence in the ledger: **S** source read, **C** real Forge compile, **H**
   headless or unit tests, **G** in game.

## Ledger

Update your row in place when you start, push and finish. Newest state only; history is in Git.

| Workstream | Repo | Branch / PR | State | Next | Evidence |
|---|---|---|---|---|---|
| Player forms | IL | `claude/wonderful-tesla-t1jl40` ([#3](https://github.com/bglandolt/immersive-library/pull/3)) | bodies, attachments, values, cues; one body per player decided on the server | owner's review; merges first | C, H (56 tests) |
| Player forms | TQR | `claude/wonderful-tesla-t1jl40` ([#268](https://github.com/bglandolt/TQR/pull/268)) | draws every body (werewolf, sheep, centaur, wither skeleton, giant, shade, bat) and attachment (ears, wings, eyes); up to date with `main` | merges after IL | C; compile, integrity, server-side checks |
| Player forms | IC | `claude/wonderful-tesla-t1jl40` ([#172](https://github.com/bglandolt/immersivecombat-talent-update/pull/172)) | keystones give their looks by name; IC draws no player look; keystones with a look off without TQR | merges after TQR | C; release compile; talent text check |
| Click claims | IL, IC, TQR | merged | struggle, then menu, then ability, then combat | P7 in game (owner) | C |
| Horde fog | ISP | `claude/project-thread-q5u1du` bfc1144 | five spawning fixes and the own-mobs cap; fog through IL's `FogApi` | owner's review | C, H (221 tests), against IL 41ac833 |
| Toolchain | Vehicles | `claude/project-thread-q5u1du` 58b0c46 (97dada2 the toolchain commit) | ForgeGradle 3.0.197, `0.0.0-dev`; `gradlew` committed without its executable bit | fix the bit; owner's review | C, H (51 tests, 1 skipped) |
| Screen vignettes | IL, IC, TQR | none | wanted in IL (owner) | source audit | none |
| TQR fog onto IL | IL, TQR | none | candidate | source audit | none |
| Typed links | IL, IC, TQR, ISP | none | next in scope | design the interfaces | none |
| Mo' Bends reference doc | IL, IC | none | `docs/MO_BENDS.md` in IC | the owner's call on moving it here | none |
