"""Start a dev server, run commands, stop it. Usage: python3 tools/restart_check.py VERSION COMMAND..."""
import sys
import devserver

with devserver.running(sys.argv[1]) as run:
    for command in sys.argv[2:]:
        print(f"> {command}\n{run(command)}")
