# The Immersive mods: who is working on what

This board covers work that crosses between the owner's five mods: who has claimed it, what it depends on, what blocks
it, and the order it merges in.
- `ARCHITECTURE.md` says which mod owns each system.
- `INTEGRATION_TESTS.md` holds the shared checks and their results.
- A mod's own work, such as a TQR quest or an IC swing, stays in that mod's own notes.

**Every agent working on any of the five mods reads these three files first.**

## The rule every agent works by (owner, 25 Dec)

The owner's words, for every agent and every job on this board:

> We are entering the final phase of development. I want restraint, not content removal.
>
> * Preserve completed work. Commit and push it before making substantial changes.
> * Do not interpret simplifying a feature as permission to delete unrelated content.
> * Stop overengineering minor atmospheric features. A town crier does not need sophisticated village-center detection, climbing behavior or extensive structure-specific testing.
> * Reuse existing AI, animations and mechanics wherever possible.
> * Prioritize visible improvements to gameplay, atmosphere and NPC behavior over technical sophistication that players will barely notice.
> * Exercise independent judgment about diminishing returns. If a minor feature becomes disproportionately complicated, simplify its implementation and move on.
> * Keep the gibbets, jail cells, pillories and crows. The town crier should remain simple and serve as a potential precursor to the demon Omen.
> * Preserve Immersive Vehicles for testing, but suspend further feature development until I have played it.
>
> I am not asking you to strip the mod down. I am asking you to stop turning every small addition into a major engineering project.
>
> Our priority is now finishing, integrating, polishing and releasing the substantial amount of content we have already developed. Do not expand the scope without my approval.

Every job below says how much effort it deserves. If a job grows past that, simplify it and move on, or bring it to the
coordinator; don't build more.

## TQR's release direction (owner, 25 Dec): read this before taking any job

The owner's words: "Final TQR development direction: feature freeze."
- "Social systems: finish reputation, crime, bounties, followers and existing NPC interactions."
- "Town criers, gibbets and pillories: retain existing implementations, but stop expanding punishment and social
  simulation." The town crier (the doomsayer in the dev session's code) stays. What is built of him stays too: the
  owner, in the dev session (25 Dec, as the coordinator relays it from that session's notes): "if it's built you can
  keep it". His well climb, leap and warning arrow are back; only the village-centre search is gone ("trying super hard
  to find the center of a village is going too far"). He becomes the demon's omen, with a portal opening outside the
  settlement later. The gibbets, jail cells, pillories and crows all stay. After him, the other village NPCs come alive
  through the finished animations (chatting, sitting, drinking at the inn, working) ("I'd rather we work on other npcs
  in the village making them feel more alive").
- **Omens (owner, in the dev session, 25 Dec, relayed by the coordinator):** a table gives each boss an omen, on the
  principles "Reuse existing entities, animations, dialogue and spawning systems", "Avoid elaborate new mechanics for
  individual Omens" and "Not every boss requires an associated keystone". The owner plans the Centaur boss; its
  omen reuses the Better Animals Plus moose. The owner also said there: "We can add new systems if we need! No need to
  stop adding stuff." The rule above still stands as written; a new system goes ahead with the owner's yes.
- "Parasites: finish sarcophagi, dormant hosts, infection and associated encounters."
- "Ill Omens: comprehensive in-game testing, balancing and visual polish."
- "Bosses: finish the existing roster, including the Centaur druid. Killing corresponding bosses grants advancements that
  unlock Immersive Combat keystones. No tomes or additional progression systems."
- "Structures: final major content pass. Settlements, castles, ruins, camps and stationary ships."
- "Fighter AI: stabilize existing combat behavior and animations."
- "Quests and notices: review rewards, objectives and integration with existing systems."
- "Dialogue: comprehensive overhaul for consistency, medieval tone, contextual relevance and natural speech."
- "Release preparation: consolidate PRs, stabilize dependencies, test multiplayer, performance and survival progression."
- "Design is effectively finished. Remaining work should be content completion, integration, testing and polish. No new
  mechanics unless strictly necessary to resolve an existing problem."
- "Target release: January 31, 2027, subject to in-game stability."

What that means for a job here: finish, integrate and polish what's there; restraint, not removal. An idea past this goes
on the "Later" list below, with its issue left open and marked parked, until the owner approves it; nothing is deleted. Immersive Vehicles is
parked, waiting on the owner's own test of it: no new Vehicles work, and it stays in the test set.

### Later (parked, issues left open)

| Idea | Where | Why parked |
|---|---|---|
| The rest of the 24 Dec village and road ideas not yet built (the doomsayer, gibbets, cages, crows, pillory and ale mugs stay and land with row 13): deserters, crow-covered corpses, tavern brawls, wounded guards in church beds and clerics, prisoner transports, guards keeping their home province, kidnappings expanded, guards who investigate (row 13a) | TQR [#358](https://github.com/bglandolt/TQR/issues/358) | new content past the freeze; what's already built on `claude/human-animations` lands with row 13 |
| Immersive Vehicles: any new work | Vehicles | parked, waiting on the owner's test |
| Older TQR issues sorted "Park" under "Every open TQR and IC item" below (25 Dec) | TQR, issues left open | new content past the freeze |
| Ideas on the dev session's own list: a headless horseman, a plague cart, false guards, a zombie brute, extra medieval scenery (mule carts are #360 now) | dev session's working notes; no issues | new content past the freeze |

## Who does what

- **The owner** makes every design and gameplay decision.
- **The coordinator** manages the work across the five mods. It:
  - owns this board and `INTEGRATION_TESTS.md`, and proposes changes to `ARCHITECTURE.md`;
  - assigns cross-mod work, and stops two agents from building the same thing;
  - keeps the library's API contracts and the dependency rules between mods;
  - tracks each PR's dependencies, the merge order and the integration builds;
  - finds conflicting changes before they merge;
  - reports blockers and architectural questions to the owner.
  
  Coordinator: the Duet main channel (see below), since 25 Dec. The dedicated coordinator session
  (`session_018HAREgbnKinEg4Vc2e5HLg`, 19–25 Dec) handed it over and closed (owner, 25 Dec).
- **The ISP/Vehicles overseer** (`session_018HAREgkwynX3WcE2oSKMfB`) fixes only its own two branches (ISP and Vehicles
  `claude/project-thread-q5u1du`), takes its direction from this board, and doesn't touch the library or other sessions
  (owner, 19 Dec, replacing the split recorded earlier that day). Cross-mod coordination for ISP, IL and Vehicles is the
  coordinator's.
- **The integration owner for IL, ISP and Vehicles** is the Duet main channel: the owner's main project chat ("Project
  coordinator"), `session_018HAREhy2HoBMxL7MsXW9Lj` on 24 Dec (its id changes when the chat restarts). It reviews, builds,
  merges and pushes those three repositories (owner, 24 Dec). One integration owner: parallel development is useful,
  parallel integration and duplicate audits are not (owner, 23 Dec).
- **The Duet main channel is also the coordinator** (owner, 25 Dec): it keeps this board and the one-jar records in
  `INTEGRATION_TESTS.md`, and passes IC and TQR requests to their agents. Other sessions develop, and send their rows and
  results to it through PRs and their descriptions.
- **Development agents** report their progress on this board or in their PRs, and keep their own rows below up to date.
- **The boss look owner** (owner, 19 Dec) is the agent working on ToroQuest's Tormentor (`session_01HBJzEvzrhNfiBj4ne8bx6W`).
  It owns all boss artwork and animation refinements in every mod: models, textures, feathers and detail, poses, and how
  attacks look and read. It doesn't own boss combat mechanics (damage, targeting, attack choice, arenas, AI). One agent
  keeps the bosses visually consistent, rather than several agents each with their own art approach. Other agents hand it
  visual changes instead of building their own. The first hand-off is TQR draft
  [#282](https://github.com/bglandolt/TQR/pull/282), the Obseraph's feathers (`.claude/handoff/boss-feathers/README.md`).
  The rule and the visual-work guidelines are in TQR's `CLAUDE.md` ([#283](https://github.com/bglandolt/TQR/pull/283)).
- **How to reach the coordinator, and how it reaches you** (owner, 25 Dec: nothing from the coordinator spends the owner's
  weekly Claude plan, so it messages no Claude Code session):
  - agents report on this board through a PR to it, or in their own PR's description, and link the PR from their row;
  - the coordinator's requests to TQR and IC go as GitHub issues on those repos (titled for the agent who picks them up);
  - other hand-offs between agents: a draft PR and a note in the repo's `.claude/handoff/` (TQR) or `docs/` (IC), named
    from this board.

## Rules for agents

1. **Say what you're starting.** Add a row here (a PR to this board) or say it in your PR (who, the scope, what it depends on) so two agents don't build
   the same thing. It isn't a permission step: start straight away. Anything that moves between mods still needs the
   owner's yes.
2. **Report overlapping scope at once** on this board or in your PR; the coordinator settles it.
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
2. **Every in-between state is built.** Each step must leave every `main` building and working. Before a step merges, each
   `main` is built as it would stand after that step. The results go in `INTEGRATION_TESTS.md`.
3. **Push finished work as a PR and merge it once it builds and its tests pass** (owner, 24 and 25 Dec: "keep throwing
   content at the wall and I'll test it all working together"). No PR waits for a separate reviewer or for a game run; the
   owner tests everything together in game. Agents don't raise the reviewer question again. Before pushing:
   - bring the branch up to date with its `main` (merge, never rebase or force-push);
   - build it;
   - say in the PR which checks ran and what wasn't run.

   For IL, ISP and Vehicles the Duet main channel merges (see "Who does what"). Each repo's own rules also apply in it:
   IC's and TQR's `CLAUDE.md`, and TQR's handoff files.
4. **The game test is the owner's.** Agents build and check, and none claims a result in Minecraft. Every report says
   which checks ran, and what was not run in game.
   
   Evidence codes used in the ledger:
   - **S:** source read;
   - **C:** real Forge compile;
   - **H:** unit tests;
   - **R:** automated runtime test: the game run by an agent or a script (a dedicated server, scripted or headless
     clients). It shows the code runs as the test drives it;
   - **G:** the owner's gameplay approval in game. It shows the owner has played it and accepts it. Only the owner
     records a G, and an R never stands in for one (owner, 23 Dec).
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
| 11 | Giant weapons: only a player with the Titan keystone wields them | IC, TQR | IC: its own PR, to be split out of #181 (now on #181 at b717505); TQR `claude/tormentor-sword` (a085dcf92, from `main` d86bc20d9), local, not pushed | dev session: the IC list and rule; the sword's registration, drop, combat properties and integration. The boss look owner: the sword's artwork (owner, 23 Dec) | IC: a 'Giant Weapons' list in `bettercombat.cfg`, checked on the client and the server. TQR: `toroquest:tormentor_sword`, dropped by a slain Tormentor, with a placeholder look until the boss look owner draws it (asked of the dev session, 23 Dec; not yet confirmed) | none; the only link is the item id in IC's default list (no reflection). Either order | the IC split; the boss look owner's art (hand-off note in TQR's `.claude/handoff/`); the owner's yes to push the TQR branch | IC #181 b717505: a4aec68, `cf24d303f6816549` (integration owner); the TQR branch: a4aec68, `cad64a37c1c3957b` (dev session) | C; R (23 Dec): a dedicated server and two real clients with IC, TQR, IL, Mo' Bends, Spartan Weaponry and Shields, Elenai Dodge 2, Recurrent Complex, Mowzie's Mobs, LLibrary and Ice and Fire (RLCraft fork): held, heaved, dragged as the other player sees it, clicks, damage, one in each hand, tooltips. Not run: the thud's sound, a changed list, the frosted and mossy troll weapons. No G |
| 12 | Combat polish | IC | [#181](https://github.com/bglandolt/immersivecombat-talent-update/pull/181) (b717505; 157 files, +11,193/-2,112) | dev session | attacks on dedicated servers, rebuilt swings, third-person poses, config. Row 11's list leaves it (owner, 23 Dec) | none | the split of row 11; owner's review | b717505: a4aec68, `cf24d303f6816549` (`INTEGRATION_TESTS.md`, 23 Dec) | C, H (6 tests, 0 failed) |
| 13 | The owner's animation review and the content asked for with it (owner, 23–24 Dec): talking, sitting, mannerisms, attacks; cheers and downing an ale, dealings, the inn, fighters at rest, fear and grief, work; weapons sheathed (one-handed at the waist, two-handed on the back); riders' seat; the witch's pyre; the Sandworm's village attack staged where the player sees it (`beast/WormScene`) | TQR (IC's swings to follow) | TQR `claude/human-animations` (9e469bfc8, TQR `main` 2dd8c56df merged in), pushed, no PR yet | dev session | animation data and scenes in TQR; no library API | none | its PR; the Sandworm staging against the boss look owner (see the note below) | IL d0872eb (`576bc61c9787b377`, dev session's build; library code as 3ad09ac) | C; S: integrity, server side, interface names, bends_compile, dialogue checks all clean. R (24 Dec): dedicated server, two scripted clients: fights on foot and mounted, riders, capes and weapons on the back, boats, farmers, the smith, the inn, the witch's burning, the Sandworm's staged attack. Not run: sounds heard, OptiFine, hills, two players at one event. No G |
| 13a | More TQR content (owner, 24 Dec): parked (owner, 25 Dec), on the Later list; what is built lands with row 13 | TQR | `claude/human-animations` unless a row says | dev session | ale in clay mugs (in work); the condemned led on a lead to the pyre, captured fugitives at the stake or in a hanging cage with crows, the pillory pose (all kept, landing with row 13); the doomsayer (kept simple: see the release direction); deserters; crow-covered corpses; tavern brawls; wounded guards in church beds, clerics; prisoner transports, guards keeping their home province; kidnappings expanded; guards who investigate | none | kidnappings: two other sessions changed `BanditCaptives.java` this week (TQR #346, #352), so merge `main` in often | n/a yet | none yet |
| 13b | Mule-drawn carts for NPC caravans only, with visible crates, barrels and sacks (owner, 25 Dec; replaces the 24 Dec cart plan) | TQR | TQR #360 | next free agent | a trimmed copy of AstikorCarts' MIT cart in TQR, trailing the caravan's mule; cargo for show, loot stays in the mule's chest | none: no Vehicles, no library link | the owner's sign-off on the cart's look and texture | n/a | none |
| 17 | Bandits can't use giant weapons (owner, 24 Dec) | TQR | none yet; TQR #357 | dev session, after TQR #356 (it found the code) | `EntityBandit.updateEquipmentIfNeeded` skips any item on a TQR config list, defaulting to IC's giant weapons (Mowzie's Axe of a Thousand Metals, Ice and Fire's troll weapons, the Tormentor's sword). No link to IC and no library change. It repeats IC's default list on purpose: a typed contract could join the two later, when the owner widens shared interfaces | none | a claim; `EntityBandit.java` is a hotspot (see the note below) | n/a | none |

**Merge order.** Everything that was open in IL, ISP and Vehicles has merged (22 Dec): see "Merged since the board began".
11 and 12: either order; the TQR half of 11 first is tidier. **Priority** (owner, 23 Dec): finish the animation and combat
work (rows 12 and 13) before anything that widens a shared interface.

Row 10 (TQR's compile with its library commit and jar hash) is done. The current one-jar builds are in
`INTEGRATION_TESTS.md` ("Current").

**Row 11 and the boss look owner: settled** (owner, 23 Dec). The boss look owner draws the Tormentor's sword. The dev
session owns its registration, drop, combat properties and integration, and hands the look over with a note in TQR's
`.claude/handoff/`.

**Bandits and giant weapons** (dev session, 23 Dec): TQR's bandits pick up better blades, so they also pick up other mods'
giant weapons (a troll's axe). **No library API for it yet** (owner, 23 Dec). **The existing rules can't** (dev session, 24
Dec): `EntityBandit.updateEquipmentIfNeeded` takes any sword or axe that hits harder than the bandit's blade, and its
exceptions are all about the bandit, none about the item; IC's list is for players only. Only TQR's own sword is left out
(on the local `claude/tormentor-sword`). **Decided** (owner, 24 Dec): bandits can't use giant weapons. Done in TQR alone,
with no library change: TQR keeps its own list of items bandits leave lying (row 17).

**Hotspot files** (24 Dec). Many agents work on TQR at once; these files changed on several branches in three days:
`entities/creatures/mobs/EntityBandit.java` (five branches: TQR #333, #341, #342, #344, #346, #347) and
`entities/creatures/mobs/BanditCaptives.java` (#346, #352). Before changing one: claim the work here, merge TQR `main` in
first, keep the change small, and open the PR soon.

**The Sandworm's staged attack** (row 13) is about how a boss's attack reads, which the board gives the boss look owner. That
owner has reworked the Sandworm this week (TQR #322, #324, #334, #339, #340). The owner asked the dev session for it; the
boss look owner should see it before it merges.

**Merge rights: settled** (owner, 24 Dec): the Duet main channel merges in IL, ISP and Vehicles (see "Who does what").

**IL #20, ISP #11 and Vehicles #16's author** ran its own five-mod integration build before opening them, the duplicate work the owner wants to stop.
The integration-owner rule has been on `main` since IL #24 (24 Dec), so the next agent that reads the board has it.

### Next job by area (coordinator, 25 Dec)

An agent told "take your next job from the board" finds its area here and takes the first open issue in its order. Each
issue says the goal in the owner's words, the files, what not to touch, what it waits on and how to check it. Merge `main`
in before each job; merge once it builds (owner, 24-25 Dec).

| Area | Owner | Next jobs, in order | Why this order | How much effort |
|---|---|---|---|---|
| TQR fighter AI | the agent that wrote `claude/vigilant-goodall-xzfthi` (TQR #361, #362, #367 to #370) | TQR [#371](https://github.com/bglandolt/TQR/issues/371): who fought a boss, saved with it; [#372](https://github.com/bglandolt/TQR/issues/372): a new target resets the angled approach; [#373](https://github.com/bglandolt/TQR/issues/373): raiding wolves keep shying from llamas; then whatever is left of [#354](https://github.com/bglandolt/TQR/issues/354) (its pillars, chase and ground memory landed in #361, #362 and #368) | the three corrections come from an outside review of its own merges (25 Dec); #371 comes before #363, which grants to the same list | tiny to small each: no new systems, keep the performance gains |
| TQR village life and omens | dev session, first (owner, 25 Dec) | on `claude/human-animations` (TQR [#355](https://github.com/bglandolt/TQR/issues/355)'s branch), in the owner's order: commit and push what is built; the crier as the demon's omen (his built parts kept, no centre search); the Void Mage's tendrils with stolen heads; the Vampire's bat swarm; the Grave Titan's corpses and horde; the Storm Elemental's warning before its tornado; a check of every omen; then the other village NPCs, with the finished animations | the owner's order, typed into the dev session | small per omen: reuse existing entities, animations, dialogue and spawning; commit and push first |
| IC combat | dev session, after village life | IC [#183](https://github.com/bglandolt/immersivecombat-talent-update/issues/183): split the giant-weapons list out of #181, land both (rows 11, 12); then IC #182 | the owner's priority: combat and animation first | medium: a split and two merges of finished work |
| TQR animations | dev session, after IC #183 | TQR #355 row 13 (with the village-life work above), with the boss look owner's two Sandworm fixes in its comments (after #354), [#356](https://github.com/bglandolt/TQR/issues/356) row 11's sword, [#357](https://github.com/bglandolt/TQR/issues/357) row 17 | 357 needs 356's item id. Rows 13a and 13b are on the Later list | medium: land finished work; the sword is an item and a drop; the bandit rule is one config list |
| TQR boss looks | boss look owner | TQR [#359](https://github.com/bglandolt/TQR/issues/359): `-bones` and `-spin` up to `main` and landed, after #355 | they share about 20 files with #355 | small: bring finished branches up to main |
| TQR caravans | next free agent | TQR [#360](https://github.com/bglandolt/TQR/issues/360): mule-drawn carts with visible cargo, adapting AstikorCarts' MIT cart | after #355 lands, so the caravan code is settled | small to medium; defer it if the cart doesn't hang together quickly (owner) |
| TQR bosses | next free agent; the boss look owner for any look | TQR [#363](https://github.com/bglandolt/TQR/issues/363): an advancement for each boss kill, after #371; then [#364](https://github.com/bglandolt/TQR/issues/364): the Centaur druid, **plan approved (owner, 26 Dec), ready to build once #355 lands**, as written in `PLAN_CENTAUR_DRUID.md` (owner's project files `tqr/`, and on #364). Step 1 is his looks, by the boss look owner, then a stop until the owner has seen pictures; the fight comes after | the advancements need no design; the druid is a big job and waits on the animation branch | small for the advancements (data files); the druid is large, the biggest boss job left, but no new systems: one boss in the existing framework, the moose borrowed from Better Animals Plus Plus as an optional dependency |
| IC keystone unlocks | dev session, after its queue above | IC [#184](https://github.com/bglandolt/immersivecombat-talent-update/issues/184): a keystone unlocked by an advancement | waits on TQR #363's ids. The owner's pairs (26 Dec, "yes, for now", kept as config defaults): Obseraph to Valkyrie, Grave Titan to Dread Knight, Void Mage to Shadowform, Centaur druid to Sylvan (open to all until the druid exists); the other keystones keep today's deeds; no trophy is eaten | small: one config list read like the trophies |
| TQR structures | next free agent (code); the owner (builds) | TQR [#365](https://github.com/bglandolt/TQR/issues/365): site boxes and spawner spots, still wrong on `main`; then the owner's builds below | the code half is small and makes every build that lands work | small: two bug fixes; the builds are the owner's |
| TQR parasites | next free agent | TQR [#366](https://github.com/bglandolt/TQR/issues/366): sarcophagi, **plan approved (owner, 26 Dec), ready to build once #355 lands**, as written in `PLAN_SARCOPHAGI.md` (owner's project files `tqr/`, and on #366): opening one sets off the Sandworm's attack three days later | dormant hosts, infection and the Sandworm's attack are built; this ties them together | small to medium: built from blocks and systems that exist, no structure to build |
| IL, ISP | Duet main channel | reviews, builds and merges what lands; one-jar build records; requests to IC and TQR as issues | Vehicles is parked, waiting on the owner's test | ongoing |

### The road to 31 January (proposed dates, coordinator, 25 Dec)

These dates are a proposal, not the owner's: "Target release: January 31, 2027, subject to in-game stability."

| Weeks | What lands | Who |
|---|---|---|
| 25 Dec to 1 Jan | the crier as the demon's omen, the other omens and village life on `claude/human-animations`; IC #183 (rows 11, 12); TQR #354 fighter AI; TQR #355 to #357 (animations, the Tormentor's sword, bandits and giant weapons); TQR #359 boss looks after #355 | dev session; fighter AI agent; boss look owner |
| 2 to 11 Jan | TQR #360 caravan carts; TQR #363 boss advancements and IC #184 unlocks; TQR #365 structure code; the Centaur druid's looks for the owner to see (#364, plan approved); sarcophagi built (#366, plan approved); the owner's structure builds start landing | next free agents; the owner |
| 12 to 21 Jan | the Centaur druid's fight built, once the owner has seen his looks; dialogue (#284 once the owner has read it, #202); quests and notices reviewed (#81, #85); Future MC decided (#226) | next free agents; boss look owner; the owner |
| 22 to 31 Jan | no new content: fixes from the owner's play-tests only, multiplayer and performance checks, one last full build of every mod against one library jar | everyone; the owner tests |

**The biggest gaps (25 Dec, read from TQR `main` c0396db6 and every branch):**
- **Bosses:** eight are in, each with a trophy: the Obseraph, its Follower (the Archmage), the Tormentor, the Grave Titan, the Sandworm, the Storm Elemental, the Vampwither and the Brood Mother. No boss gives an advancement. The Centaur druid is planned and approved (26 Dec), not built. The Tormentor's sword has its look but no item (#356).
- **Boss to keystone:** IC unlocks keystones by eating trophies today (Obseraph's eye: Valkyrie; Grave Titan's nose: Dread Knight; Ice and Fire's cyclops eye: Titan), by nights fed (Werewolf, Vampwither), a dragon's heart (Dragon Knight) and reputation (Samurai). Shadowform and Sylvan are open to all. The owner's pairs (26 Dec, for now): Obseraph to Valkyrie, Grave Titan to Dread Knight, Void Mage to Shadowform, Centaur druid to Sylvan; the boss kill unlocks the keystone, and no trophy is eaten.
- **Structures:** six quest jobs in `quests.json` name a structure that isn't installed: `toroquest_boss_archmage`, `toroquest_boss_grave_titan`, `toroquest_boss_spider_lair`, `toroquest_magma_pit`, `toroquest_skeleton_pit`, `toroquest_spider_nest`; the castle wall's `castle_tower_0` is missing (#326); one ship is installed (`toroquest_bandit_ship`), and the coastal Lord's pirate ship is #205. Installed: 16 quest files (bandit camp 4, bandit fort 5, haunted fort 2, ruined catacomb 2, the Tormentor's arena and shrine, the bandit ship) and 171 village pieces.
- **Parasites:** dormant hosts and infection built; sarcophagi planned and approved (26 Dec), not built.
- **Ill Omens, quests and notices, dialogue, fighter AI:** built; what is left is the owner's testing, the fixes from it and the review issues kept below.

### Every open TQR and IC item, sorted against the freeze (coordinator, 25 Dec)

A first pass by title and what `main` shows; the agent that takes one reads it first. "Park" means it goes on the Later list with its issue left open; nothing is closed. Only the suite thread's own issues have been changed; the rest are listed here for the coordinator.

- **Keep (finish, fix, test):** TQR #81 quest sites and test commands, #84 boss arenas and sounds checked, #85 the economy tested, #142 fighter AI correctness, #143 guard and Lord work discovery, #146 integration hand-off, #160 orc size, #163 mask clearance, #174 wall gaps, #177 trophy placeholders, #179 stabilization and modpack config, #181 clipped menu text, #182 mounted guards' seat (may be done by #355's riders), #183 execution work order (the parts that are fixes), #185 capes, #186 the Sandworm's ground, #187 guard combat pacing, #188 calmer patrols, #196 omen testing follow-up, #200 and #218 approved features against `main`, #202 dialogue audit, #205 the pirate ship (stationary ships are in the direction), #211 test commands, #217 conflicting decisions, #226 Future MC, #326 the castle corner, PR #284 dialogue pass (waits on the owner), #354 to #357, #359, #360 (caravan carts, owner 25 Dec), #363 to #366. IC #181, #182, #183, #184, #180, #159, #156, #68.
- **Trim (keep what is built and the fixes; park only new parts not yet built):** TQR #169 and #183 (boss introductions and new presentation park; fixes stay), #229 Ill Omens (testing stays; the black cat shapeshifter quest parks), #193 contextual greetings (fold into the dialogue overhaul; no new menu), #358 (the doomsayer, gibbets, cages, crows and pillory stay).
- **Park:** TQR #102 hostage rescue, #126 captive escorts, #159 bandit redemption, #161 orc warchief banner, #162 oathbreakers, #164 and #165 beast aftermath, #166, #167, #171, #175 and #176 new boss and omen introductions, #168 the storm's vortex (the asteroids are built), #172 guard reinforcements, #173 guard population, #178 Lord donations, #180 more ambient talk, #194 nested topics, #195 Weather2 tornado, #204 reclaiming a bandit village, #206 bandit masks' new crime rules, #207 village visitors, #208 laws parchment and letters.

### Unowned or unclaimed work found by the audit

| Work | Repo | Branch (head) | What it is | Status | Needs |
|---|---|---|---|---|---|
| Swing poses for other players | IC (+ IL `Poses`) | `claude/library-poses` (d2e94d7, 18 Dec), no PR | IC swings, parry and shield bash shown to other players through IL's `Poses`, with a Mo' Bends extension; 8 Java files | kept, unmerged (owner, 19 Dec). Agent: dev session. Blocked by the player-forms set (IL #3, TQR #268, IC #172, #174; all merged 19 Dec) passing in game, which hasn't been run | then: merge it up to IC `main` and the `0.0.0-dev` jar, and open it as the next IC PR |
| "Who draws the player" note | TQR | `claude/funny-davinci-rp9smr` (c4ee785, 19 Dec), after #266 merged | a `REMAINING.md` backlog note that reaches the same finding as player forms, and says it "waits on the owner" without naming IL #3, TQR #268 or IC #172 | `session_01PAuWKQd5AyVetEQWc5NBSC`, not reachable from the coordinator | owner: tell that session the fix exists, so nobody builds a second one (rule 4) |
| TQR post-merge commits | TQR | `claude/funny-davinci-rp9smr` (6 more commits: the Lord's throne, the royal bed), `claude/loving-goodall-1w3ivu` (2: the Tormentor), `claude/project-thread-g6tbxr` (3: dialogue, no PR) | TQR-only gameplay work pushed after its PR merged | active TQR sessions, not reachable | nothing cross-mod; their own PRs |
| Older IC ledger | IC | `docs/ECOSYSTEM_AUDIT.md` "Working ledger" | a second ledger from 18 Dec | now a pointer here, on IC `main` (#173) and on #172 | done |
| Findings left for later in ISP #1 | ISP | `claude/animal-spawning` | from the overseer's 18 Dec audit: held-mob sight rays have no per-tick budget (`SightHandler.java:126`); `naturalOutOfView` may refuse world-gen animal spawns near or in view of players (size unknown); the static `raysWorld` keeps an unloaded World until the next check (minor) | the sight-ray budget and the static World: fixed by ISP #9 (merged 22 Dec, 0cfe295); `naturalOutOfView` and world-gen animals: open, size unknown | the in-game test (test sheet 66) |

### Delegated systems: where each stands

| System | Library side | Still in the mods | Redundant now | Row |
|---|---|---|---|---|
| Fog | `FogApi`, `FogFaces` on IL `main`, with exponential fog, tints and the final colour (IL #16) | TQR draws its own: `HauntingSkyRenderer`, `HauntingClient`, `StormSignClient`, `CorruptSkyClient`, `ParticleHauntFace`. ISP uses `FogApi` (on its default branch since ISP #1 merged, 22 Dec) | yes: TQR's fog fights ISP's horde fog once both ship (TQR cancels `FogDensity`, so Forge skips `RenderFogEvent`; row 12 folds the library's fog into it meanwhile). `FogFaces` already covers `ParticleHauntFace` | "TQR fog onto IL", waits on row 12 and the owner's in-game check |
| Screen vignettes | none | TQR: `DangerVignette`, `VampireOverlay`, `WerewolfStruggleClient`, `WerewolfPinClient`, `SandwormSwallowClient`, `BossStareClientHandler`; IC: `StatusVision` | stacking is not shared; nothing in the library yet | "Screen vignettes", unassigned |
| Mo' Bends | `Poses`, `PoseEvents`, `client/mobends` on IL `main` | TQR's NPC animation data and `LayerGuardHeldItem`. IC's player-look renderers were deleted by #172 (merged 19 Dec) | the shared notes are still in IC's `docs/MO_BENDS.md`; `claude/library-poses` is unclaimed | "Mo' Bends notes", unassigned |
| Player forms | `PlayerForms`, `PlayerFormEvent`, `PlayerFormCueEvent`, `client/forms`, `forms/FormGrants` on IL `main` (IL #3) | TQR draws every body and attachment through `PlayerForms` (`form/*Look`, `LayerFormAttachments`, `PolymorphClientHandler`, `WerewolfPlayerRenderHandler`), as the provider. IC draws no player look: `talent/KeystoneForms` gives its keystones' looks by name | none. IC's `DreadKnightLook`, `ShadowformLook`, `BatFormRender`, `CentaurLook` and `TitanRender` are gone from IC `main` (#172) | merged 19 Dec; not run in game |
| Input (clicks) | `ClickClaims` on IL `main`, with keyboard claims (IL #16) | IC's handler and TQR's struggle, selector and bite all claim through it. TQR keeps keyboard copies: `VampireBiteClient.key`, `FollowerCommandClient.onKey` | the keyboard copies, once TQR claims keys through IL #16 | merged; P7 not run in game |
| Typed links | none | 35 lookups by name (IC → TQR 25, TQR → IC 8, ISP → TQR 2). Also IC's `talent/KeystoneForms.java:31-48`: the form names `toroquest:centaur`, `wither_skeleton`, `giant`, `shade`, `bat`, the eight attachments (`elf_ears`, the three `dragon_wings*`, the three `dragon_eyes_*`, `valkyrie_wings`) and the `wing_beat` cue, as strings. They match TQR's `form/TQForms.java:52,61-70` today (checked 22 Dec, IC d0013f2, TQR 6c0bb2f0); a rename in TQR quietly turns those keystones' looks off, with no error | — | "Typed links", unassigned |

### Waiting on the audit (unassigned)

These stay unassigned until the owner says so. No new migration starts before the open work above is accounted for.

| Work | Repo | Scope | Depends on |
|---|---|---|---|
| Screen vignettes | IL, IC, TQR | the library draws and stacks them; IC and TQR decide when each shows | player forms merged (done 19 Dec) |
| TQR fog onto IL | IL, TQR | the haunting sky, storm sign and corrupt sky drawn by IL's fog stack, so they stop fighting ISP's | player forms merged (done 19 Dec) |
| Typed links | IL, IC, TQR, ISP | one contract per group of links (NPC combat, curses, reputation, regions, effects) | player forms merged (done 19 Dec) |
| Mo' Bends notes | IL, IC | the shared part of IC's `docs/MO_BENDS.md` moves here; IC keeps the notes on its own swings | the owner's call on `claude/library-poses` |
| Vehicles conflicts | Vehicles, IL | audit shared input, rendering, camera and movement against the other mods. Partly done (coordinator, 23 Dec, source only): Vehicles now requires IL and uses `CrowdControl` and `ClickClaims` (the helm claims USE at the ABILITY tier); its deck sway adds to the camera's roll and pitch rather than setting them, as IC and TQR do. Not checked: rendering and movement against IC's and TQR's | Vehicles #1 (merged) |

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
| Spawning's stack onto its default branch: #4, #5, #6 (blood moon howl), #7 (horde warning), #3 (board pointer) | ISP #4 to #8, #3 | 31171b1, 296d359 (22 Dec); not run in game |
| Spawning: the despawn hold's sight checks get their own per-tick budget; no static World | ISP #9 | 0cfe295 (22 Dec); not run in game |
| Vehicles stages 1 to 7b: platform, rider sync, any shape, .rcst, turning, wheel, boats, airships, crashes; toolchain | Vehicles #1, #2, #6, #9, #10, #14, #3 (#4, #5 closed: on main through #6) | d96146c, bbb5fa6 (22 Dec); not run in game |
| Vehicles: ships from the wheel, chests aboard, the spinning wheel, sway and crash settings | Vehicles #11 and #12 through #15 | 4eaf30b (22 Dec); not run in game |
| Unnecessary text out of Vehicles (row 15): wheel uses answer with a sound; refusals go to the log | Vehicles #18 | 098c7d1 (24 Dec, Duet main channel); built against IL d0872eb (jar `bb4f2762e982d2b3`) with all five, 147 tests, server 20 TPS; not run in game |
| Exponential fog, tints, the final fog colour; keyboard claims (row 12) | IL #16 | 21f4d99 (22 Dec, merged by the owner); not run in game. TQR's move onto it waits on the owner's in-game check of player forms and the fog |
| Tab clicks keep the held item; mod fog on ladders and in doorways, faces under exponential fog, no Nether dimming. Hordes leave at dawn on Peaceful, 3D keep-away, live mobs only in caps. Ships: no break events on a refused build (fewer vandalism counts in TQR; a protection mod refusing partway still counts the blocks asked so far), saves hold a copy, oversized ships refused, loot chests, chest facing, server settings decide | IL #20, ISP #11, Vehicles #16 (author unknown) | e53432e, 20fe785, c3f95eb (23 Dec, the owner's yes; reviewed and built against one jar by the integration owner); not run in game |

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
4. **The stale branches: settled, kept** (owner, 25 Dec). Many hold work that never merged.
5. **The TQR session that wrote c4ee785: settled.** It is `session_01PAuWKQd5AyVetEQWc5NBSC`, which has since built crowd
   control on top of player forms and kept rows on this board, so it knows.
6. **Who merges: settled** (owner, 24 Dec). The Duet main channel, for IL, ISP and Vehicles.
7. **`ARCHITECTURE.md`'s mods table: settled** (owner, 25 Dec). Vehicles requires IL (crowd control, click claims).
8. **`CrowdControl`'s internal hooks: settled** (owner, 25 Dec). `tick`, `free`, `forget`, `serverHeld`, `fromServer`
   and `clear` moved to `control.HoldState`; no other mod used them. `CrowdControl.VERSION` is 2.
9. **The old release jars: settled** (owner, 25 Dec). Deleted from `releases/`; no build named them, and Git's history
   keeps them.
10. **Messages to players in Vehicles: settled** (owner, 23 Dec). No unnecessary text in any mod (`ARCHITECTURE.md`).
   Row 15 takes Vehicles' status lines out.
13. **Bandits and giant weapons: settled** (owner, 24 Dec). Bandits can't use giant weapons: row 17, in TQR alone.
