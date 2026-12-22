# The Immersive mods: who is working on what

This board covers work that crosses between the owner's five mods: who has claimed it, what it depends on, what blocks
it, and the order it merges in.
- `ARCHITECTURE.md` says which mod owns each system.
- `INTEGRATION_TESTS.md` holds the shared checks and their results.
- A mod's own work, such as a TQR quest or an IC swing, stays in that mod's own notes.

**Every agent working on any of the five mods reads these three files first.**

## Who does what

- **The owner** makes every design and gameplay decision, and is the only one who merges.
- **The coordinator** is a dedicated session. It manages the work and does none of the development itself. It:
  - owns this board and `INTEGRATION_TESTS.md`, and proposes changes to `ARCHITECTURE.md`;
  - assigns cross-mod work, and stops two agents from building the same thing;
  - keeps the library's API contracts and the dependency rules between mods;
  - tracks each PR's dependencies, the merge order and the integration builds;
  - finds conflicting changes before they merge;
  - reports blockers and architectural questions to the owner.
  
  Coordinator: `session_018HAREgbnKinEg4Vc2e5HLg` (since 19 Dec). Development agents report to it with `send_message`.
- **The ISP/Vehicles overseer** (`session_018HAREgkwynX3WcE2oSKMfB`) fixes only its own two branches (ISP and Vehicles
  `claude/project-thread-q5u1du`), takes its direction from this board, and doesn't touch the library or other sessions
  (owner, 19 Dec, replacing the split recorded earlier that day). Cross-mod coordination for ISP, IL and Vehicles is the
  coordinator's.
- **Development agents** report their progress to the coordinator, and keep their own rows below up to date.
- **The boss look owner** (owner, 19 Dec) is the agent working on ToroQuest's Tormentor (`session_01HBJzEvzrhNfiBj4ne8bx6W`).
  It owns all boss artwork and animation refinements in every mod: models, textures, feathers and detail, poses, and how
  attacks look and read. It doesn't own boss combat mechanics (damage, targeting, attack choice, arenas, AI). One agent
  keeps the bosses visually consistent, rather than several agents each with their own art approach. Other agents hand it
  visual changes instead of building their own. The first hand-off is TQR draft
  [#282](https://github.com/bglandolt/TQR/pull/282), the Obseraph's feathers (`.claude/handoff/boss-feathers/README.md`).
  The rule and the visual-work guidelines are in TQR's `CLAUDE.md` ([#283](https://github.com/bglandolt/TQR/pull/283)).
- **When `send_message` doesn't reach a session** (it can't between most of these sessions), GitHub is the hand-off: a
  draft PR and a note in the repo's `.claude/handoff/` (TQR) or `docs/` (IC), named from this board.

## Rules for agents

1. **Claim the work before editing.** Add a row to the ledger first, giving who, the scope, what it depends on and what
   blocks it. Anything that moves between mods also needs the owner's yes.
2. **Report overlapping scope at once.** Tell the coordinator, and wait for it to settle before going on.
3. **No agent changes a shared API on its own.** Changes to library contracts go through the coordinator, and follow the
   API rule in `ARCHITECTURE.md`.
4. **No second implementation of a shared system** (fog, vignettes, Mo' Bends poses, player forms, clicks) without the
   coordinator's approval.
5. **Freeze only what is moving.** While a system is being moved, competing changes to it wait. Other gameplay work goes
   on as usual.
6. **One development setup.** Build against the one local library jar. Every build in the ledger records the library
   commit and the first 16 characters of the jar's sha256.

## How a change lands

1. **Merge order across repos:** the library first, then the mod that provides the thing (declares it or draws it),
   then the mod that uses it.
2. **Every in-between state is built.** Each step must leave every `main` building and working. Before the owner merges
   a step, each `main` is built as it would stand after that step. The results go in `INTEGRATION_TESTS.md`.
3. **The owner merges.** Before asking:
   - bring the branch up to date with its `main` (merge, never rebase or force-push);
   - build it;
   - read its diff against `main`.
   
   Each repo's own rules also apply in it: IC's and TQR's `CLAUDE.md`, and TQR's handoff files.
4. **The game test is the owner's.** Agents build and check, and none claims a result in Minecraft. Every report says
   which checks ran, and what was not run in game.
   
   Evidence codes used in the ledger:
   - **S:** source read;
   - **C:** real Forge compile;
   - **H:** headless or unit tests;
   - **G:** in game.
5. **A move into the library is done when all four hold:**
   - the owner has checked in game that it behaves as before;
   - the old handlers are deleted from the mods;
   - the obsolete assets are deleted;
   - its rows in `INTEGRATION_TESTS.md` have passed.

## Ledger

Update your row in place when you start, push and finish. Only the newest state goes here; Git keeps the history.
Development agents send their rows to the coordinator, who keeps this table.

Shorthand used in the Agent column:
- **dev session** is `session_018HAREixezdmTVrMCKpYUA9` (IC, TQR and library development);
- **ISP/Vehicles overseer** is `session_018HAREgkwynX3WcE2oSKMfB`, "Oversee spawning, library and vehicles mods", started from
  the owner's project chat.

### Open cross-mod work, in merge order

| # | Work | Repo | Branch / PR (head) | Agent | Scope | Depends on | Blocked by | Built against IL | Evidence |
|---|---|---|---|---|---|---|---|---|---|
| 7 | Toolchain on top of stages 1b–3 | Vehicles | [#2](https://github.com/bglandolt/immersive-vehicles/pull/2) `claude/project-thread-q5u1du` (58b0c46), stacked on [#1](https://github.com/bglandolt/immersive-vehicles/pull/1) `claude/project-thread-lv433y` (88cf056) | ISP/Vehicles overseer (fixes only); #1's agent unknown | #1: rider sync, any block shape, `.rcst` loading. #2: ForgeGradle 3.0.197, `0.0.0-dev` (97dada2) | none (doesn't use IL); #2 on #1 | owner's review: #1, then #2 retargeted to `main`. #2 merged #1 at 80efeb4, not 88cf056; merged together locally (not pushed), they build. Crash recovery can still copy or lose chest items (the overseer's review, open in #1) | n/a | C, H (#1 88cf056 merged with #2 58b0c46, by the coordinator: 66 tests, 0 failed, 1 skipped) |
| 8 | Board pointers; `gradlew` executable | ISP, Vehicles | ISP [#3](https://github.com/bglandolt/immersive-spawning/pull/3), Vehicles [#3](https://github.com/bglandolt/immersive-vehicles/pull/3) (`claude/delegation-board` in each) | coordinator | a new `CLAUDE.md` with the pointer line; Vehicles' `gradlew` to mode 100755 | none | owner's review; independent of #1 and #2 | n/a | n/a |
| 10 | Library commit and jar hash of TQR's compile at 51f7047d | TQR | [#304](https://github.com/bglandolt/TQR/pull/304) (merged, 6c0bb2f0) | the next TQR session that compiles | report the IL commit (the jar manifest's `Git-Commit`) and the first 16 characters of the jar's sha256, so the row meets rule 6. #304 records only "real `./gradlew compileJava` exit 0" | none | nobody has reported it yet | unrecorded | C (TQR #304) |
| 11 | ISP #4 and #5 are not on ISP's default branch | ISP | [#4](https://github.com/bglandolt/immersive-spawning/pull/4) into `claude/project-thread-q5u1du` (c823053), [#5](https://github.com/bglandolt/immersive-spawning/pull/5) into `claude/project-thread-wwnyhp` (11262d1) | unassigned | both merged into their stacked base branches on 22 Dec after #2 had already merged, so #1's merge (ed6e2486) carried neither: new-land animals, dimension budget per pass, infected gangs counting toward caps, and the docs polish are only on those branches | ISP default `claude/stage-1-encounter-director` | owner: a new PR from `claude/project-thread-q5u1du` into the default branch, or drop them | n/a | S (GitHub PR state and ancestry, 22 Dec) |
| 12 | Exponential fog, tints and final fog colour in `FogApi` (v2); keyboard claims in `ClickClaims` (v2) | IL | [#16](https://github.com/bglandolt/immersive-library/pull/16) `claude/fog-exp2-key-claims` | TQR channel thread (`cse_` session from the owner's TQR project chat) | additive only: `Fog.exponential`, `Fog.tint`, `withNightShare`/`withColourShare`/`withThickestSight`/`withThickness`, `FogApi.finalColour`; `FogDensity` drawn for EXP2 and folded into another mod's cancelled one; `ClickClaims.register(id, rank, claimant, keys)` and `isClaimed(KeyInputEvent)`; the `HELD` claimant asks for keys. Existing callers unchanged | none | a real Forge compile (thread can't reach Forge Maven); then the owner merges. TQR's move onto it (TQR prompts 6 and 7) waits on the owner's in-game check of player forms and the fog | not yet built | S, H (pure-Java fog tests: 40 pass, javac on JDK 21 `--release 8`) |

**Merge order.** Player forms (IL #3 → TQR #268 → IC #172 → IC #174), ISP #1 and #2, and the ribbon tabs (IL #14) have
merged; see "Merged since the board began". 7 and 8 are independent of each other's code (8 only adds a pointer file). 10
waits on a TQR compile, and 11 on the owner's call.

### Unowned or unclaimed work found by the audit

| Work | Repo | Branch (head) | What it is | Status | Needs |
|---|---|---|---|---|---|
| Swing poses for other players | IC (+ IL `Poses`) | `claude/library-poses` (d2e94d7, 18 Dec), no PR | IC swings, parry and shield bash shown to other players through IL's `Poses`, with a Mo' Bends extension; 8 Java files | kept, unmerged (owner, 19 Dec). Agent: dev session. Blocked by the player-forms set (IL #3, TQR #268, IC #172, #174; all merged 19 Dec) passing in game, which hasn't been run | then: merge it up to IC `main` and the `0.0.0-dev` jar, and open it as the next IC PR |
| "Who draws the player" note | TQR | `claude/funny-davinci-rp9smr` (c4ee785, 19 Dec), after #266 merged | a `REMAINING.md` backlog note that reaches the same finding as player forms, and says it "waits on the owner" without naming IL #3, TQR #268 or IC #172 | `session_01PAuWKQd5AyVetEQWc5NBSC`, not reachable from the coordinator | owner: tell that session the fix exists, so nobody builds a second one (rule 4) |
| TQR post-merge commits | TQR | `claude/funny-davinci-rp9smr` (6 more commits: the Lord's throne, the royal bed), `claude/loving-goodall-1w3ivu` (2: the Tormentor), `claude/project-thread-g6tbxr` (3: dialogue, no PR) | TQR-only gameplay work pushed after its PR merged | active TQR sessions, not reachable | nothing cross-mod; their own PRs |
| Older IC ledger | IC | `docs/ECOSYSTEM_AUDIT.md` "Working ledger" | a second ledger from 18 Dec | now a pointer here, on IC `main` (#173) and on #172 | done |
| Findings left for later in ISP #1 | ISP | `claude/animal-spawning` | from the overseer's 18 Dec audit: held-mob sight rays have no per-tick budget (`SightHandler.java:126`); `naturalOutOfView` may refuse world-gen animal spawns near or in view of players (size unknown); the static `raysWorld` keeps an unloaded World until the next check (minor) | not fixed, not assigned | owner: fix before or after #1 merges, and by whom |

### Delegated systems: where each stands

| System | Library side | Still in the mods | Redundant now | Row |
|---|---|---|---|---|
| Fog | `FogApi`, `FogFaces` on IL `main`; exponential fog, tints and the final colour on row 12 | TQR draws its own: `HauntingSkyRenderer`, `HauntingClient`, `StormSignClient`, `CorruptSkyClient`, `ParticleHauntFace`. ISP uses `FogApi` (on its default branch since ISP #1 merged, 22 Dec) | yes: TQR's fog fights ISP's horde fog once both ship (TQR cancels `FogDensity`, so Forge skips `RenderFogEvent`; row 12 folds the library's fog into it meanwhile). `FogFaces` already covers `ParticleHauntFace` | "TQR fog onto IL", waits on row 12 and the owner's in-game check |
| Screen vignettes | none | TQR: `DangerVignette`, `VampireOverlay`, `WerewolfStruggleClient`, `WerewolfPinClient`, `SandwormSwallowClient`, `BossStareClientHandler`; IC: `StatusVision` | stacking is not shared; nothing in the library yet | "Screen vignettes", unassigned |
| Mo' Bends | `Poses`, `PoseEvents`, `client/mobends` on IL `main` | TQR's NPC animation data and `LayerGuardHeldItem`. IC's player-look renderers were deleted by #172 (merged 19 Dec) | the shared notes are still in IC's `docs/MO_BENDS.md`; `claude/library-poses` is unclaimed | "Mo' Bends notes", unassigned |
| Player forms | `PlayerForms`, `PlayerFormEvent`, `PlayerFormCueEvent`, `client/forms`, `forms/FormGrants` on IL `main` (IL #3) | TQR draws every body and attachment through `PlayerForms` (`form/*Look`, `LayerFormAttachments`, `PolymorphClientHandler`, `WerewolfPlayerRenderHandler`), as the provider. IC draws no player look: `talent/KeystoneForms` gives its keystones' looks by name | none. IC's `DreadKnightLook`, `ShadowformLook`, `BatFormRender`, `CentaurLook` and `TitanRender` are gone from IC `main` (#172) | merged 19 Dec; not run in game |
| Input (clicks) | `ClickClaims` on IL `main`; keyboard claims on row 12 | IC's handler and TQR's struggle, selector and bite all claim through it. TQR keeps keyboard copies: `VampireBiteClient.key`, `FollowerCommandClient.onKey` | the keyboard copies, once TQR claims keys through row 12 | merged; P7 not run in game |
| Typed links | none | 35 lookups by name (IC → TQR 25, TQR → IC 8, ISP → TQR 2). Also IC's `talent/KeystoneForms.java:31-48`: the form names `toroquest:centaur`, `wither_skeleton`, `giant`, `shade`, `bat`, the eight attachments (`elf_ears`, the three `dragon_wings*`, the three `dragon_eyes_*`, `valkyrie_wings`) and the `wing_beat` cue, as strings. They match TQR's `form/TQForms.java:52,61-70` today (checked 22 Dec, IC d0013f2, TQR 6c0bb2f0); a rename in TQR quietly turns those keystones' looks off, with no error | — | "Typed links", unassigned |

### Waiting on the audit (unassigned)

These stay unassigned until the owner says so. No new migration starts before the open work above is accounted for.

| Work | Repo | Scope | Depends on |
|---|---|---|---|
| Screen vignettes | IL, IC, TQR | the library draws and stacks them; IC and TQR decide when each shows | player forms merged (done 19 Dec) |
| TQR fog onto IL | IL, TQR | the haunting sky, storm sign and corrupt sky drawn by IL's fog stack, so they stop fighting ISP's | player forms merged (done 19 Dec) |
| Typed links | IL, IC, TQR, ISP | one contract per group of links (NPC combat, curses, reputation, regions, effects) | player forms merged (done 19 Dec) |
| Mo' Bends notes | IL, IC | the shared part of IC's `docs/MO_BENDS.md` moves here; IC keeps the notes on its own swings | the owner's call on `claude/library-poses` |
| Vehicles conflicts | Vehicles, IL | audit shared input, rendering, camera and movement against the other mods before anything moves | Vehicles #1 |

### Merged since the board began

| Work | PRs | Merge commits |
|---|---|---|
| The board | IL #4 | 4ae68e2 |
| Board pointers | IC #173, TQR #271 | db3859f, c35b17e |
| The coordinator's audit and ledger | IL #5 | a4c0457 |
| Click claims | IL `main`, IC #170, TQR #263 | IC bb58be42, TQR 69537a60 (18 Dec); P7 not run in game |
| Player forms; the centaur counts as mounted | IL #3, TQR #268, IC #172, IC #174 | 0598d28, 84822b47, f05884e8, 65c88ac7 (19 Dec); not run in game |
| Crowd control; the centaur's speed and mount refusal moved to TQR | IL #11, TQR #295, IC #178 | f6e9230, 107838e5, b008c8c3 (19 Dec); not run in game. TQR's `QuestLogEvents` still opens the quest log while the player is held (no `isHeld` check on TQR `main` 6c0bb2f0); TQR prompt 3 fixes it |
| Crowd control: three hold fixes (dig finishing, gone players, watchers' old bodies) | IL #13 | bb83218 (22 Dec); not run in game |
| Inventory tabs as ribbon bookmarks | IL #14 | d9797b4 (22 Dec); not run in game |
| Immersive Spawning, everything so far; spawning fixes and own-mob caps | ISP #1 (into `claude/stage-1-encounter-director`), ISP #2 (into #1's branch) | ed6e248, fface59 (22 Dec); not run in game. #4 and #5 missed it: row 11 |

## Audit of all five repositories (coordinator, 19 Dec)

Read from GitHub and source on 19 Dec. Every branch was compared with its default branch, and every branch that is ahead
was checked against `main` by PR head and by commit subject. Nothing was deleted, merged or rebased.

| Repo | Default | Branches | Open PRs | Nothing left unmerged | Unmerged and live (Dec 15–19) | Unmerged and stale (closed PR or no PR, before Dec 15) |
|---|---|---|---|---|---|---|
| IL | `main` | 5 | #3 | `claude/fog-1.1.0`, `claude/mobends` (both ancestors of `main`) | #3 | none |
| IC | `main` | 138 | #172, #174 | 118 (45 merged; 72 squash-merged at their PR's head; 1 by commit subject) | `claude/library-poses` | 16: the Nov 9–26 authored-attack, slash-trail, tooltip and respec branches (closed unmerged; `revert/remove-generated-attack-animations` suggests they were turned down) |
| TQR | `main` | 165 | #268, and #269, #270, #272 (TQR dialogue drafts) | 94 | the rows above, and docs-only handoff branches from the owner's project chat (`project-thread-gjwd25`, `-jcyshe`, `-an53ai`, `sweet-goldberg-phzrwn`, `structure-inventory`, `research/dependency-migration-map`, `qa-*`), `claude/ghost-village` (#249 closed; ghost villages since merged by #251), `claude/horror-all` and `claude/dialogue-authenticity-pass` (each says "not for merging"), `trusting-volta-sn9a4z` (werewolf model) | 31 Nov 10–29 perf, fix and docs branches whose PRs were closed unmerged, the Future MC fixes (#224, #225, 13 Dec), and older branches with no PR or with commits after their PR merged |
| ISP | `claude/stage-1-encounter-director` | 11 | #1 | every feature branch is inside #1; `claude/combined`'s one extra commit is on #1 by patch | #1, `claude/project-thread-q5u1du` | none |
| Vehicles | `main` | 3 | #1 | none | #1, `claude/project-thread-q5u1du` | none |

The stale branches are kept. Only the owner can decide that a closed PR's work is dropped; no branch is deleted on this
board's say.

## Questions for the owner

1. **Two coordinators: settled** (owner, 19 Dec). The coordinator keeps the board, the merge order and library API
   changes; the overseer develops and reviews inside ISP and Vehicles (see "Who does what").
2. **ISP and Vehicles stacks: settled** (the owner handed it to the coordinator, 19 Dec). Each is its own PR, stacked on
   that repo's PR #1 (ISP #2, Vehicles #2), so #1 stays untouched and each PR shows only its own commits.
3. **`claude/library-poses`: settled** (owner, 19 Dec). Kept unmerged; the dev session opens it as the next IC PR once player
   forms pass in game.
4. **The stale branches:** about 70 in TQR and IC, kept for now. Delete them once you've looked?
5. **The TQR session that wrote c4ee785** needs telling that player forms exists. The coordinator can't reach it.
