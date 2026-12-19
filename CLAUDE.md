# Immersive Library: working notes

This is the shared library of the owner's Minecraft 1.12.2 Forge mods: Immersive Combat, ToroQuest Revamped, Immersive
Spawning and Immersive Vehicles.

**Read these three files first:**
- `ARCHITECTURE.md`: who owns what, and the rules between the mods;
- `DELEGATION.md`: who is working on what, the merge order, and the coordinator;
- `INTEGRATION_TESTS.md`: the shared checks and their results.

Claim your work on the ledger before editing, and keep your row up to date.

- **Shared infrastructure only.** The library holds a mechanism when two mods would otherwise each build it and collide
  over it. It is not a fifth gameplay mod. These stay in their own mods: talents, quests, dialogue, reputation, bosses,
  followers, NPC tactics and population.
- **API changes follow `ARCHITECTURE.md`.**
  - During a migration, only add to the API, and raise `VERSION` by one.
  - Once every user has moved, a deliberate cleanup is allowed, with the owner's yes.
  - Plain logic gets unit tests in `src/test`, and each system gets a README section.
- **One development setup.**
  - The version is always `0.0.0-dev`. There are no release jars or version branches.
  - Build with `JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64 ./gradlew build`. Every mod builds against `build/libs`.
  - After a change, rebuild every mod that uses the library, and record the library commit and jar sha256 on the board.
- **Agents don't run the game.** Say which checks ran, and what was not run in Minecraft.
