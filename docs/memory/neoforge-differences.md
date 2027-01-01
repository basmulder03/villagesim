Checked 2027-01-01. The "latest" docs describe 26.1, not 26.3.

- SavedData: 1.21.1 uses save/load on CompoundTag with SavedData.Factory; 26.x uses SavedDataType with a Codec. NeoForge has no data fixers, so migrations are ours.
  https://docs.neoforged.net/docs/1.21.1/datastorage/saveddata , https://docs.neoforged.net/docs/datastorage/saveddata
- GameTests: 1.21.1 uses @GameTest annotations; 26.x uses registered test functions plus test_instance data.
  https://docs.neoforged.net/docs/1.21.1/misc/gametest , https://docs.neoforged.net/docs/misc/gametest
- Animation: no GeckoLib (owner: no external dependencies). Vanilla AnimationDefinition plus our own controller.
- Loading saved data: both versions return null for an unparsable file. Never computeIfAbsent over an existing file; read with get and leave it alone (village/data/TagData).
- Only TagData and GameTests differ for storage; `ResourceLocation` -> `Identifier` is a Stonecutter replacement in build.gradle.kts (>=1.21.11).
- 26.3: DeferredHolder.getKey() is deprecated; command permission is Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).
