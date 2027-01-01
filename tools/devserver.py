"""A dev server for one Minecraft version, controlled over RCON on localhost. Run from the repository root."""
import contextlib, os, pathlib, re, signal, socket, struct, subprocess, sys, time

PORT, RCON_PORT, PASSWORD = 25598, 25599, "dev"


def _properties(path, values):
    text = path.read_text() if path.exists() else ""
    for key, value in values.items():
        text = re.sub(rf"(?m)^{re.escape(key)}=.*\n?", "", text) + f"{key}={value}\n"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text)


def _exchange(sock, ident, kind, body):
    payload = struct.pack("<ii", ident, kind) + body.encode() + b"\0\0"
    sock.sendall(struct.pack("<i", len(payload)) + payload)
    size = struct.unpack("<i", sock.recv(4, socket.MSG_WAITALL))[0]
    return sock.recv(size, socket.MSG_WAITALL)[8:-2].decode()


@contextlib.contextmanager
def running(version, level="world"):
    """Starts the server and yields a function that runs one command; stops the server cleanly afterwards."""
    _properties(pathlib.Path("run") / version / "server" / "server.properties", {
        "enable-rcon": "true", "rcon.password": PASSWORD, "rcon.port": RCON_PORT,
        "server-ip": "127.0.0.1", "server-port": PORT, "online-mode": "false", "white-list": "false",
        "spawn-protection": 0, "enforce-secure-profile": "false", "level-name": level})
    with socket.socket() as probe:
        if probe.connect_ex(("127.0.0.1", RCON_PORT)) == 0:
            sys.exit(f"port {RCON_PORT} is taken: a dev server is already running")
    server = subprocess.Popen(["./gradlew", f":{version}:runServer", "--console=plain", "-q"],
                              stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
    for _ in range(300):
        try:
            sock = socket.create_connection(("127.0.0.1", RCON_PORT), 5)
            break
        except OSError:
            time.sleep(1)
    else:
        os.killpg(server.pid, signal.SIGTERM)
        sys.exit("the server did not open RCON")
    _exchange(sock, 1, 3, PASSWORD)
    try:
        yield lambda command: _exchange(sock, 2, 2, command)
    finally:
        _exchange(sock, 3, 2, "stop")
        server.wait(timeout=120)
