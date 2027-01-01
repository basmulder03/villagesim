"""Start a dev server, run commands over RCON, stop it cleanly. Usage: restart_check.py VERSION COMMAND..."""
import re, socket, struct, subprocess, sys, time, pathlib
version, commands = sys.argv[1], sys.argv[2:]
run = pathlib.Path("run") / version / "server"
props = run / "server.properties"
text = props.read_text() if props.exists() else ""
for key, value in {"enable-rcon": "true", "rcon.password": "dev", "rcon.port": "25599",
                   "server-ip": "127.0.0.1", "server-port": "25598"}.items():
    text = re.sub(rf"(?m)^{re.escape(key)}=.*\n?", "", text) + f"{key}={value}\n"
run.mkdir(parents=True, exist_ok=True); props.write_text(text)
server = subprocess.Popen(["./gradlew", f":{version}:runServer", "--console=plain", "-q"],
                          stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

def send(sock, ident, kind, body):
    payload = struct.pack("<ii", ident, kind) + body.encode() + b"\0\0"
    sock.sendall(struct.pack("<i", len(payload)) + payload)
    size = struct.unpack("<i", sock.recv(4, socket.MSG_WAITALL))[0]
    return sock.recv(size, socket.MSG_WAITALL)[8:-2].decode()

for _ in range(300):
    try:
        sock = socket.create_connection(("127.0.0.1", 25599), 5); break
    except OSError:
        time.sleep(1)
else:
    sys.exit("server did not open RCON")
send(sock, 1, 3, "dev")
for command in commands:
    print(f"> {command}\n{send(sock, 2, 2, command)}")
send(sock, 3, 2, "stop")
server.wait(timeout=120)
