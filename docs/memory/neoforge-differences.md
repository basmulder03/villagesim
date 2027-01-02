Checked 2027-01-01. The "latest" docs describe 26.1, not 26.3.

- SavedData: 1.21.1 uses save/load on CompoundTag with SavedData.Factory; 26.x uses SavedDataType with a Codec. NeoForge has no data fixers, so migrations are ours.
  https://docs.neoforged.net/docs/1.21.1/datastorage/saveddata , https://docs.neoforged.net/docs/datastorage/saveddata
- GameTests: 1.21.1 uses @GameTest annotations; 26.x uses registered test functions plus test_instance data.
  https://docs.neoforged.net/docs/1.21.1/misc/gametest , https://docs.neoforged.net/docs/misc/gametest
- Animation: no GeckoLib (owner: no external dependencies). Vanilla AnimationDefinition plus our own controller.
- Loading saved data: both versions return null for an unparsable file. Never computeIfAbsent over an existing file; read with get and leave it alone (village/data/TagData).
- Only TagData and GameTests differ for storage; `ResourceLocation` -> `Identifier` is a Stonecutter replacement in build.gradle.kts (>=1.21.11).
- 26.3: DeferredHolder.getKey() is deprecated; command permission is Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).
- Debug view: 26.3 draws with net.minecraft.gizmos from ClientTickEvent.Post; 1.21.1 uses RenderLevelStageEvent. New systems add a layer with `DebugLayers.register` (server side only). Verified on screen 2027-01-01.
- Dev server for a real client needs online-mode=false and white-list=false (26.3 whitelists by default); tools/devserver.py does this.
- 26.3 deprecates FriendlyByteBuf.readEnum/writeEnum.
- The 26.x world upgrade deletes DIM1/data and DIM-1/data and does not move mod files. Keep mod saved data in the world's root data folder, dimension stored in the record (verified by tools/persistence_check.py, 2027-01-01).
- Saved data must tell "missing" from "unreadable" before writing an aggregate file (index), or a damaged file gets overwritten.
- Unit tests cannot load `net.minecraft.world.level.Level` (needs the mod loader); build the ResourceKey instead.
- Entities: 26.3 uses ValueInput/ValueOutput, EntitySpawnReason, EntityTypes, npc.villager.Villager, render states; config type SERVER is SYNCED. Animation stays shared (animation/Poses), models and renderers are per-version shells (client/).
- Wardrobe (owner request 2027-01-01): clothes are separate texture layers (tools/gen_textures.py) listed per theme in data/villagesim/wardrobe/<theme>.json; job themes are new files. Villagers keep their picks.
- GameTests: keep test entities inside the structure, or they may land in a chunk that does not tick (flaky).
- Goals: a running goal can be ticked once after its work is done, before canContinueToUse; tick() must cope. Only a live run showed this (tools/view_check.py work|guard).
- 26.3: HopperBlockEntity.getContainerAt is deprecated (use block entities); BlockPos.withinBoxByManhattanDistance replaces findClosestMatch/withinManhattan(x,y,z).
- Block data: add to BLOCKS in tools/gen_data.py; per-version formats (recipes) go to versions/<v>/src/generated.
- Break event: BreakBlockEvent on 26.3, BlockEvent.BreakEvent on 1.21.1. FakePlayerFactory drives place/break/command GameTests.
- Client checks: view_check.py uses a fresh `view-check` world and ops Dev (debug layers are operator only).
- Owner decision (2027-01-01): every building, town hall included, is registered by a token on the wall beside a door (not TekTopia's item frame). New type: BuildingType + data/villagesim/building/<id>.json + TOKENS in tools/gen_data.py + lang.
- A block diagonal from another gets no neighbour update; tokens only fall with their wall, a missing door turns them red.
- 1.21.1 RenderStateShard.NO_DEPTH_TEST does not disable depth testing; call RenderSystem.disableDepthTest around endBatch. 26.3: Gizmos ... setAlwaysOnTop().
- CubeListBuilder addBox(..., texScaleU, texScaleV) multiplies the sheet size: a huge scale with texOffs multiplied by it makes a box sample one texel (solid-colour accessories).
- GameTest scenes: anchor them inside the structure's chunk (placement is random) and clear leftover test villages first, or one miss cascades into many failures. Run `runGameTestServer` repeatedly after adding a test: the grid layout shifts.
