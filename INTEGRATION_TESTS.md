# The Immersive mods: shared checks and their results

The checks that cross between the mods, and what each has shown. Each mod's own test steps stay in that mod's docs, and
this file links to them. Evidence codes:
- **S:** source read;
- **C:** real Forge compile;
- **H:** headless or unit tests;
- **G:** in game.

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

**Fog**, once TQR's fog moves:

| Check | Result |
|---|---|
| ISP's horde fog and TQR's skies at once: one fog, mixed by priority, with no flicker | not run |
