# The Immersive mods: shared checks and their results

The checks that cross between the mods, and what each has shown. Each mod's own test steps stay in that mod's docs, and
this file links to them. Evidence codes:
- **S:** source read;
- **C:** real Forge compile;
- **H:** unit tests;
- **R:** automated runtime test (the game run by an agent or a script);
- **G:** the owner's gameplay approval in game. An R never stands in for a G.

Only the owner records a **G**.

## In-between merge states

Before the owner merges a step of a cross-repo change, each `main` is built as it would stand after that step.

**Player forms.** The library is from PR #3 at a1254b3 (jar sha256 starting `bb85921fae442f6f`). IC `main` is at
296e2d0 and TQR `main` at d706708. Results:

| After merging | What each mod has | Result | Evidence | Checked |
|---|---|---|---|---|
| IL #3 | TQR `main`, IC `main` | Both build. Neither uses player forms yet, so nothing changes in game. | C | this session, 19 Dec |
| IL #3, then TQR #268 | TQR #268 (5e5ce9f), IC `main` | Both build. IC `main` gives no forms, and still draws its own keystone looks. TQR draws only forms that something gives, so nothing is drawn twice. TQR reaches IC only through `NpcCombat` and `ParticleBlood` by name, and #172 leaves both alone. | C, S | this session, 19 Dec |
| IL #3, TQR #268, then IC #172 | all three PRs (IC at b1584f4) | All build. IC draws no player look, so TQR draws each one once. | C, S | this session, 19 Dec |
| (out of order) IC #172 before TQR #268 | IC #172, TQR `main` | Nothing declares the keystones' looks, so the keystones with a look turn off and nothing is drawn twice. | S | this session, 19 Dec |

**Crowd control, and the centaur's rules moving to TQR** (19 Dec). The library is from branch
`claude/funny-davinci-rp9smr-crowd-control` at ad19ac1 (jar sha256 starting `cea7a0ffbea3b2d1`; the branch's later commit
changes only this file). TQR is from the same-named branch at 01766100 and IC at 9369c2e (2bedd4a since, docs only); TQR
`main` is at 832029d1 and IC `main` at 65c88ac. Every build below used that one jar.

| After merging | What each mod has | Result | Evidence | Checked |
|---|---|---|---|---|
| IL | TQR `main`, IC `main` | Both build. Nothing holds anyone, so nothing changes in game: the library's held-player rules and its click claim never apply. | C, S | this session, 19 Dec |
| IL, then TQR | TQR branch, IC `main` | Both build. TQR's pin, Sandworm jaws and sheep hold the player through the library; IC `main` doesn't ask, so its ability keys, bat form and dodge still fire while held, as they do today. Both mods set the centaur's speed on the same modifier id: IC `main` by Sylvan rank when it recalculates (login, respawn, a change of build), TQR by the body every tick, so when they disagree (a Sylvan who is a werewolf at night) TQR's value is back the next tick. Both refuse a centaur's mounting, IC `main` by rank: a Sylvan werewolf can't mount either, as today. | C, S | this session, 19 Dec |
| IL, TQR, then IC | all three branches | All build. IC's actives, bat form and Elenai dodge ask whether the player is held; the centaur's speed and mount refusal are TQR's alone, by the body. | C, S | this session, 19 Dec |
| (out of order) IC before TQR | IC branch, TQR `main` | Both build. IC asks, but TQR `main` holds nobody through the library, so nothing changes there. Nothing gives the centaur its speed or refuses its mounting until TQR merges: a Sylvan runs at normal speed and can ride a horse. | C, S | this session, 19 Dec |

**One library jar for every mod** (coordinator, 19 Dec). The library was built once at #3's head, fd0e278: the same code as
a1254b3, with only docs changed since. Its jar's sha256 starts `66314317cff8cb60`. Each mod below was then built with
`-PimmersiveLibraryDir` pointing at that one file. The jar's manifest stamps `Git-Commit`, so a rebuild at another commit
gives another hash: record the commit and the hash of the jar actually used.

| Mod | Branch (head) | Result | Evidence |
|---|---|---|---|
| IL | #3 (fd0e278) | built; `immersivelibrary-1.12.2-0.0.0-dev.jar`, `66314317cff8cb60` | C, H |
| ISP | `claude/project-thread-q5u1du` (bfc1144) | built; 221 tests, 0 failed | C, H |
| IC | #172 (76b5905; 8943e21 since, docs only) | built | C |
| IC | #174 (74f19f2) | built | C |
| TQR | #268 (9e6d01a) | built | C |
| Vehicles | n/a | doesn't use the library | n/a |

**Current: one library jar for every mod** (integration owner, 23 Dec). This replaces the two parallel tables of 23 Dec
(against 62c6678, jars `25dd2d24b1b0b5cf` and `982b7270e8a55ab4`), which agreed.

The library was built once at `main` a4aec68 (85 tests, 0 failed). Its jar's sha256 starts `cf24d303f6816549`. ForgeGradle's
shared cache of the remapped library (`deobf_dependencies/bglandolt/immersivelibrary/0.0.0-dev...`) was emptied first,
since every build is named `0.0.0-dev` and a stale copy would go unnoticed. Each mod was then built with
`-PimmersiveLibraryDir` pointing at that one file, and both hashes were taken after every build:

| Mod | Head | Result | Input jar | Remapped jar it compiled against | Evidence |
|---|---|---|---|---|---|
| IC | `main` d0013f2 | built; no unit tests | `cf24d303f6816549` | `ab6993a63adf7e9d` | C |
| IC | #181 (b717505) | built; 6 tests, 0 failed | `cf24d303f6816549` | `ab6993a63adf7e9d` | C, H |
| TQR | `main` 3e16342 | built; no unit tests | `cf24d303f6816549` | `ab6993a63adf7e9d` | C |
| ISP | `main` 0cfe295 | built; 235 tests, 0 failed | `cf24d303f6816549` | `ab6993a63adf7e9d` | C, H |
| Vehicles | `main` 4eaf30b | built; 146 tests, 0 failed, 1 skipped | `cf24d303f6816549` | `ab6993a63adf7e9d` | C, H |

Both jars name `Git-Commit: a4aec68`. The hashes are identical across all mods. A rebuild of the library gives a new hash
(the manifest is stamped each time), so a mod's result counts only with the hash it was built against.

**Merged 23 Dec: IL #20, ISP #11, Vehicles #16** (integration owner). Built before merging, each PR containing its base's tip. The library built once at IL #20's head 3ad09ac
(86 tests, 0 failed), jar `55af84f90f5cbf9b`; the remapped-library cache emptied first. Every build used that one file, and the
remapped copy hashed `1cd63d61a345a47e` after each:

| Mod | Head | Result | Evidence |
|---|---|---|---|
| IC | `main` d0013f2; #181 (b717505) | both built; #181 6 tests, 0 failed | C, H |
| TQR | `main` 41a2e46 | built; no unit tests | C |
| ISP | #11 (000c435) | built; 235 tests, 0 failed | C, H |
| Vehicles | #16 (f6b8ce6, then ca35a10 once a commit was added) | both built; 147 tests, 0 failed, 1 skipped; hashes unchanged | C, H |

## In game (the owner's)

Results are recorded as "not run", or as the date and what was seen.

**Click claims** (IC `docs/PLAYTEST_HANDOFF.md` P7):

| Check | Result |
|---|---|
| TQR's struggle, follower selector and bite each take their click, and IC swings on any other click | not run |

**Player forms** (IC `docs/PLAYTEST_HANDOFF.md` P8, TQR `docs/TESTING_COMMANDS.md` "Player forms"):

| Check | Result |
|---|---|
| Each keystone's look is drawn once, by TQR, and Mo' Bends animates it | not run |
| Without TQR, a learned keystone with a look is off, and leaves no attributes or abilities behind (S: every effect reads its rank through `TalentRules.rank`, which reads 0, and IC recalculates its attribute modifiers from that rank) | not run |
| Overlapping transformations: a werewolf at night over a centaur; a sheep over a giant; Vampwither's bat form | not run |
| A polymorphed centaur keeps none of the centaur's combat advantages | not run |
| Death, respawn, reconnecting and changing dimension each keep the right body | not run |
| A second player sees the same body and attachments | not run |
| The Dread Knight's ghost, and the wing beat on an air jump | not run |
| TQR's werewolf knockdown on a player whose body is the centaur or the titan: the pose is applied round the body, not instead of it | not run |

**Centaur as mounted** (IC #174; IC `docs/PLAYTEST_HANDOFF.md` P9):

| Check | Result |
|---|---|
| A centaur with a lance gets the riding bonus, scaled by its speed as a rider's is | not run |
| The bonus goes when the centaur isn't the player's body (a sheep or werewolf over it) | not run |
| A centaur never counts as riding anything else: abilities still work, and there are no mount or dismount effects | not run |

**Crowd control** (TQR `docs/TESTING_COMMANDS.md` "Held"; IC `docs/PLAYTEST_HANDOFF.md` P10):

| Check | Result |
|---|---|
| Pinned, swallowed or a sheep: no walking, clicks (struggle clicks still count), interactions, inventory, hotbar, swap or drop; looking, chat and the menu stay free | not run |
| A hold started mid-action stops it: eating, drawing a bow, an open chest | not run |
| Held, no TQR key (howl, change, bite, follower orders) and no IC ability, bat form or Elenai dodge fires; freed, all work at once | not run |
| Never stuck: the holder removed without letting go, death, logging out | not run |
| The centaur runs faster and refuses to mount only while its body is the centaur | not run |

**Fog**, once TQR's fog moves:

| Check | Result |
|---|---|
| ISP's horde fog and TQR's skies at once: one fog, mixed by priority, with no flicker | not run |
