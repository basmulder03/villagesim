import gzip, hashlib, os, struct, tempfile, unittest

from fastapi.testclient import TestClient

import app, structure


def tag(value):
    """(tag id, payload) of a value, enough to write test structures."""
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        return 8, struct.pack(">H", len(value)) + value.encode()
    if isinstance(value, list):
        parts = [tag(item) for item in value]
        return 9, struct.pack(">bi", parts[0][0] if parts else 0, len(parts)) + b"".join(p for _, p in parts)
    body = b""
    for key, item in value.items():
        kind, payload = tag(item)
        body += struct.pack(">b", kind) + tag(key)[1] + payload
    return 10, body + b"\0"


def house(extra="minecraft:oak_planks"):
    palette = [{"Name": "minecraft:oak_door", "Properties": {"half": "lower", "facing": "south"}},
               {"Name": "minecraft:red_bed", "Properties": {"part": "foot"}}, {"Name": "minecraft:torch"},
               {"Name": extra}, {"Name": "minecraft:air"}]
    blocks = [{"pos": [x, 0, z], "state": state} for state, x, z in ((0, 1, 0), (1, 1, 1), (2, 2, 1), (3, 0, 0), (4, 0, 1))]
    root = {"DataVersion": 3955, "size": [3, 1, 2], "palette": palette, "blocks": blocks}
    return gzip.compress(b"\x0a\0\0" + tag(root)[1])


class AppTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        os.environ["VILLAGESIM_WEB_DATA"] = folder.name
        self.client = TestClient(app.app)

    def upload(self, data, name="hut", **kwargs):
        return self.client.post("/upload", data={"name": name, "type": "home"},
                                files=[("levels", ("a.nbt", data))], follow_redirects=False, **kwargs)

    def test_only_approved_buildings_are_published(self):
        self.assertEqual(303, self.upload(house()).status_code)
        self.assertEqual([], self.client.get("/manifest.json").json()["buildings"])
        self.assertEqual(404, self.client.get("/blueprints/hut.json").status_code)
        self.client.post("/approve/hut")
        entry = self.client.get("/manifest.json").json()["buildings"][0]
        file = self.client.get("/blueprints/hut.json")
        self.assertEqual(entry["sha256"], hashlib.sha256(file.content).hexdigest())
        made = file.json()
        rows = made["levels"][0][0]
        # Front row first: the door in the middle, a plank beside it and nothing known at the end.
        self.assertEqual("minecraft:oak_door[facing=south,half=lower]", made["palette"][rows[0][1]])
        self.assertEqual(" ", rows[0][2])
        self.assertEqual(".", rows[1][0])

    def test_bad_uploads_are_refused(self):
        for data in (b"junk", house("minecraft:command_block"), gzip.compress(b"\0" * (structure.MAX_NBT + 1))):
            self.assertEqual(400, self.upload(data).status_code)
        self.assertEqual(400, self.upload(house(), name="../x").status_code)

    def test_both_palette_spellings_are_read(self):
        newer = gzip.decompress(house()).replace(b"\x00\x04Name", b"\x00\x02id").replace(
            b"\x00\x0aProperties", b"\x00\x0aproperties")
        self.assertEqual(303, self.upload(gzip.compress(newer)).status_code)

    def test_other_sites_cannot_post_or_rebind(self):
        self.assertEqual(403, self.upload(house(), headers={"origin": "http://evil.example"}).status_code)
        self.assertEqual(403, self.client.get("/", headers={"host": "evil.example"}).status_code)


if __name__ == "__main__":
    unittest.main()
