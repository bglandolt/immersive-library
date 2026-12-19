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
  
  Coordinator: not started yet. When it starts, it writes its session here.
- **Development agents** report their progress to the coordinator, and keep their own rows below up to date.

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

Shorthand used in the Agent column: **this session** is
`session_018HAREixezdmTVrMCKpYUA9`, the session that wrote this board.

| Work | Repo | Branch / PR | Agent | Scope | Depends on | Blocked by | Built against IL | Evidence |
|---|---|---|---|---|---|---|---|---|
| The board | IL | `claude/delegation-board` | this session, until the coordinator takes it | `ARCHITECTURE.md`, `DELEGATION.md`, `INTEGRATION_TESTS.md`, `CLAUDE.md` | none | owner's review | n/a | n/a |
| Board pointers | IC, TQR | `claude/delegation-board` in each | this session | one line in `CLAUDE.md` pointing here | the board | owner's review | n/a | n/a |
| Board pointers | ISP, Vehicles | none | their sessions, or the coordinator | the same line | the board | this session doesn't write to them | n/a | none |
| Player forms | IL | `claude/wonderful-tesla-t1jl40` ([#3](https://github.com/bglandolt/immersive-library/pull/3)) | this session | bodies, attachments, values, cues; one body per player, decided on the server | none | owner's review | itself (a1254b3, `bb85921fae442f6f`) | C, H (56 tests) |
| Player forms | TQR | `claude/wonderful-tesla-t1jl40` ([#268](https://github.com/bglandolt/TQR/pull/268)) | this session | draws every body (werewolf, sheep, centaur, wither skeleton, giant, shade, bat) and attachment (ears, wings, eyes) | IL #3 | IL #3 | a1254b3, `bb85921fae442f6f` | C; compile, integrity, server-side checks |
| Player forms | IC | `claude/wonderful-tesla-t1jl40` ([#172](https://github.com/bglandolt/immersivecombat-talent-update/pull/172)) | this session | keystones give their looks by name; IC draws no player look; keystones with a look are off without TQR | IL #3, TQR #268 | TQR #268 | a1254b3, `bb85921fae442f6f` | C; release compile; talent text check |
| Centaur as mounted | IC | on its way | this session | the centaur body counts as mounted for a lance's riding bonus, by IC's own check; no real mount | IC #172 | IC #172 | a1254b3 | none yet |
| Click claims | IL, IC, TQR | merged (IL `main`, IC #170, TQR #263) | none | struggle, then menu, then ability, then combat | none | none | n/a | C; P7 not run in game |
| Horde fog | ISP | `claude/project-thread-q5u1du` (bfc1144) | the ISP session (to confirm) | five spawning fixes, the cap on its own mobs, and fog through `FogApi` | none | owner's review | 41ac833 (scratch build, sha not recorded) | C, H (221 tests) |
| Toolchain | Vehicles | `claude/project-thread-q5u1du` (58b0c46; the toolchain commit is 97dada2) | the Vehicles session (to confirm) | ForgeGradle 3.0.197, `0.0.0-dev` | none | `gradlew` is committed without its executable bit | n/a (doesn't use IL) | C, H (51 tests, 1 skipped) |
| Audit of all five repos | all | none | the coordinator | every branch, open PR and handoff file: finished but unmerged work, overlaps, duplicate systems, reflection between the mods | none | none | n/a | none |
| Screen vignettes | IL, IC, TQR | none | unassigned | the library draws and stacks them; IC and TQR decide when each shows | the audit | the audit | n/a | none |
| TQR fog onto IL | IL, TQR | none | unassigned | the haunting sky, storm sign and corrupt sky drawn by IL's fog stack, so they stop fighting ISP's | the audit | the audit | n/a | none |
| Typed links | IL, IC, TQR, ISP | none | unassigned | one contract per group of links (NPC combat, curses, reputation, regions, effects), replacing the 35 lookups by name | the audit | the audit | n/a | none |
| Mo' Bends notes | IL, IC | none | unassigned | the shared part of IC's `docs/MO_BENDS.md` moves here; IC keeps the notes on its own swings | none | none | n/a | none |
| Vehicles conflicts | Vehicles, IL | none | unassigned | audit shared input, rendering, camera and movement against the other mods before anything moves | the audit | the audit | n/a | none |
