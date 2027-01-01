Checked 2027-01-01. The "latest" docs describe 26.1, not 26.3.

- SavedData: 1.21.1 uses save/load on CompoundTag with SavedData.Factory; 26.x uses SavedDataType with a Codec. NeoForge has no data fixers, so migrations are ours.
  https://docs.neoforged.net/docs/1.21.1/datastorage/saveddata , https://docs.neoforged.net/docs/datastorage/saveddata
- GameTests: 1.21.1 uses @GameTest annotations; 26.x uses registered test functions plus test_instance data.
  https://docs.neoforged.net/docs/1.21.1/misc/gametest , https://docs.neoforged.net/docs/misc/gametest
- GeckoLib (MIT): 4.9.6 for 1.21.1, 5.5.7 for 26.3 (https://api.modrinth.com/v2/project/geckolib/version). 4 and 5 are different major APIs.
