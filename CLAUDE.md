# Immersive Library: working notes

The shared library of the owner's Minecraft 1.12.2 Forge mods (Immersive Combat, ToroQuest Revamped, Immersive
Spawning). **Read `DELEGATION.md` first:** what the library owns, what is moving into it, who works on what, and the
order changes merge in. Keep your row in its ledger true.

- **Only ever add to the API.** A public class in `api` is never changed, only added to, and its `VERSION` goes up by
  one. Plain logic gets unit tests in `src/test`; each system gets a README section.
- **One development setup.** Version `0.0.0-dev`; no release jars or version branches. Build with
  `JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64 ./gradlew build`; every mod builds against `build/libs`. After a change,
  rebuild every mod that uses the library.
- **No gameplay here.** The library holds mechanisms two mods would otherwise each build and collide over. Talents,
  quests, dialogue, reputation, bosses, followers, NPC tactics and population stay in their mods.
- **Nothing here is run in game by agents.** Say which checks ran.
