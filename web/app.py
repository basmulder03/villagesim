"""The community building app. Local only: it has no accounts, so it must not be reachable from elsewhere."""
import hashlib, html, json, os, pathlib, re, sqlite3
from contextlib import closing

from fastapi import FastAPI, File, Form, HTTPException, Request, UploadFile
from fastapi.responses import HTMLResponse, RedirectResponse, Response

import structure

LOCAL_HOSTS = {"127.0.0.1", "localhost", "testserver"}
NAME = re.compile(r"[a-z0-9_]{1,32}")
app = FastAPI(docs_url=None, redoc_url=None, openapi_url=None)


def database():
    folder = pathlib.Path(os.environ.get("VILLAGESIM_WEB_DATA", pathlib.Path(__file__).parent / "data"))
    folder.mkdir(parents=True, exist_ok=True)
    db = sqlite3.connect(folder / "buildings.db")
    db.row_factory = sqlite3.Row
    db.execute("CREATE TABLE IF NOT EXISTS building (name TEXT PRIMARY KEY, type TEXT, blueprint TEXT, "
               "data_version INTEGER, materials TEXT, approved INTEGER DEFAULT 0)")
    return db


@app.middleware("http")
async def only_local(request: Request, call_next):
    # The Host check stops DNS rebinding; the Origin check stops other websites posting to this one.
    host = request.headers.get("host", "")
    origin = request.headers.get("origin")
    if host.split(":")[0] not in LOCAL_HOSTS or request.method == "POST" and origin not in (None, f"http://{host}"):
        return Response("local use only", status_code=403)
    return await call_next(request)


def page(body):
    return HTMLResponse("<!doctype html><meta charset=utf-8><title>Village buildings</title>"
                        "<style>body{font-family:sans-serif;max-width:46em;margin:2em auto;padding:0 1em}"
                        "td,th{padding:.2em .8em;text-align:left}</style><h1>Village buildings</h1>" + body)


def button(name, action):
    return f"<form method=post action=/{action}/{name} style=display:inline><button>{action}</button></form>"


@app.get("/")
def home():
    with closing(database()) as db:
        rows = db.execute("SELECT * FROM building ORDER BY approved, name").fetchall()
    types = "".join(f"<option>{path.stem}</option>" for path in sorted(structure.REQUIREMENTS.glob("*.json")))
    listed = "".join(
        f"<tr><td>{html.escape(row['name'])}<td>{row['type']}<td>{'approved' if row['approved'] else 'in review'}"
        f"<td>{html.escape(', '.join(f'{n} {k.split(':')[1]}' for k, n in json.loads(row['materials']).items()))}"
        f"<td>{'' if row['approved'] else button(row['name'], 'approve')}{button(row['name'], 'delete')}"
        for row in rows)
    return page(
        f"<table><tr><th>Name<th>Type<th>State<th>Materials, top level<th></tr>{listed}</table>"
        "<h2>Upload</h2><p>One structure block file per level, lowest level first, all the same width and depth, "
        "with the door in the north wall.</p>"
        "<form method=post action=/upload enctype=multipart/form-data>"
        "<p>Name <input name=name pattern='[a-z0-9_]{1,32}' required>"
        f"<p>Type <select name=type>{types}</select>"
        "<p><input type=file name=levels accept=.nbt multiple required><p><button>Upload for review</button></form>")


@app.post("/upload")
def upload(name: str = Form(), type: str = Form(), levels: list[UploadFile] = File()):
    if not NAME.fullmatch(name):
        raise HTTPException(400, "name: small letters, digits and _, at most 32")
    try:
        # One byte over the limit is enough to know it is too large.
        made, version, materials = structure.blueprint(
            type, [level.file.read(structure.MAX_FILE + 1) for level in levels[:structure.MAX_LEVELS + 1]])
    except structure.Rejected as reason:
        raise HTTPException(400, str(reason))
    with closing(database()) as db, db:
        try:
            db.execute("INSERT INTO building (name, type, blueprint, data_version, materials) VALUES (?,?,?,?,?)",
                       (name, type, json.dumps(made), version, json.dumps(materials)))
        except sqlite3.IntegrityError:
            raise HTTPException(409, "that name is taken")
    return RedirectResponse("/", status_code=303)


@app.post("/{action}/{name}")
def review(action: str, name: str):
    queries = {"approve": "UPDATE building SET approved = 1 WHERE name = ?",
               "delete": "DELETE FROM building WHERE name = ?"}
    if action not in queries:
        raise HTTPException(404)
    with closing(database()) as db, db:
        if db.execute(queries[action], (name,)).rowcount == 0:
            raise HTTPException(404)
    return RedirectResponse("/", status_code=303)


@app.get("/manifest.json")
def manifest():
    with closing(database()) as db:
        rows = db.execute("SELECT * FROM building WHERE approved = 1 ORDER BY name").fetchall()
    return {"format": 1, "buildings": [
        {"name": row["name"], "type": row["type"], "data_version": row["data_version"],
         "sha256": hashlib.sha256(row["blueprint"].encode()).hexdigest()} for row in rows]}


@app.get("/blueprints/{name}.json")
def download(name: str):
    with closing(database()) as db:
        row = db.execute("SELECT blueprint FROM building WHERE name = ? AND approved = 1", (name,)).fetchone()
    if row is None:
        raise HTTPException(404)
    return Response(row["blueprint"], media_type="application/json")
