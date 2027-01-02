# Community building app (local only)

Upload buildings made with structure blocks, review them, and let the mod fetch the approved ones.

```
./run.sh        # http://127.0.0.1:8000
.venv/bin/python -m unittest
```

In game, set `communityUrl = "http://127.0.0.1:8000"` in the mod's server config; it fetches on server start and
keeps a copy in `config/villagesim/community`. Order one with `/villagesim village build <name>`.

## Before it is ever published
The app has no accounts and no rate limits; it refuses any request that is not for `localhost`. Publishing needs
accounts, a separate reviewer role, limits, HTTPS and backups first.
