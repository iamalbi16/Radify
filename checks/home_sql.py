"""Run with Python 3. Uses the project's exported Room schema and SQL directly."""
import json
from pathlib import Path
import re
import sqlite3

app = Path(__file__).resolve().parents[1] / "app"
schema = max((app / "schemas").glob("*/*.json"), key=lambda p: int(p.stem))
db = sqlite3.connect(":memory:")
for table in json.loads(schema.read_text(encoding="utf8"))["database"]["entities"]:
    if table["tableName"] in ("song", "event", "listen", "song_artist_map", "recommendation_exclusion"):
        db.execute(table["createSql"].replace("${TABLE_NAME}", table["tableName"]))
        for index in table.get("indices", []):
            db.execute(index["createSql"].replace("${TABLE_NAME}", table["tableName"]))
src = (app / "src/main/java/com/dd3boh/outertune/db/RecommendationSql.kt").read_text(encoding="utf8")
eligible = re.search(r'const val LEARNED_FROM = "([^"]+)"', src).group(1)

def run(name, now=100000):
    sql = re.search(r'const val HOME_' + name + r' = """(.*?)"""', src, re.S).group(1)
    sql = sql.replace("$LEARNED_FROM", eligible)
    return [row[0] for row in db.execute(sql, {"now": now})]

def insert(table, **values):
    for _, name, typ, required, default, primary in db.execute(f"pragma table_info({table})"):
        if required and not primary and default is None and name not in values:
            values[name] = "" if typ == "TEXT" else 0
    columns = ",".join(f"`{x}`" for x in values)
    marks = ",".join("?" for _ in values)
    return db.execute(f"insert into {table} ({columns}) values ({marks})", list(values.values())).lastrowid

assert run("MOST_PLAYED") == []
assert run("ARTIST_PICKS") == []
for song, artist in (("short", "A"), ("long", "B"), ("other", "A"), ("hidden", "C"),
                     ("offline", "D"), ("favourite", "E"), ("new", "E"), ("blocked", "A"), ("gone", "G")):
    insert("song", id=song, title=song, inLibrary=1, isLocal=int(song in ("offline", "gone")),
           localPath="/Music/test.ogg" if song == "offline" else None, liked=int(song == "favourite"))
    insert("song_artist_map", songId=song, artistId=artist, position=0)
assert run("ARTIST_PICKS")[0] == "new"
assert run("MOST_PLAYED") == []
for key, times, seconds in (("short", 4, 40), ("long", 1, 600), ("hidden", 8, 500),
                            ("offline", 2, 100), ("blocked", 6, 400), ("gone", 12, 200)):
    for i in range(times):
        event = insert("event", songId=key, timestamp=10+i, playTime=seconds*1000)
        if key == "hidden":
            insert("listen", songId=key, sourceEventId=event, learn=0)
insert("recommendation_exclusion", kind=1, targetId="blocked", reason=5)
insert("recommendation_exclusion", kind=1, targetId="short", reason=1, expiresAt=20)
assert run("MOST_PLAYED") == ["short", "offline", "long"], run("MOST_PLAYED")
related = run("ARTIST_PICKS")
assert "other" in related and "new" in related and "hidden" not in related and "blocked" not in related
insert("event", songId="long", timestamp=8000, playTime=1000)
assert run("MOST_PLAYED") == ["short", "long", "offline"]
db.execute("delete from event")
assert run("MOST_PLAYED") == []
assert "other" not in run("ARTIST_PICKS")

# An incomplete scan can leave a library row with no usable path. Neither Home
# list should offer that local track, even if it has play history or a liked artist.
for key, path, library in (("blank", "", 1), ("spaces", "   ", 1), ("removed", "/Music/removed.ogg", None)):
    insert("song", id=key, title=key, isLocal=1, localPath=path, inLibrary=library)
    insert("song_artist_map", songId=key, artistId="E", position=0)
    insert("event", songId=key, timestamp=9000, playTime=45000)
assert run("MOST_PLAYED") == []
assert not {"blank", "spaces", "removed"}.intersection(run("ARTIST_PICKS"))

# A private replay cannot break a public tie, even on a track with both kinds of listen.
for key in ("short", "long"):
    insert("event", songId=key, timestamp=8000, playTime=45000)
private = insert("event", songId="short", timestamp=9500, playTime=45000)
insert("listen", songId="short", sourceEventId=private, learn=0)
assert run("MOST_PLAYED") == ["long", "short"]
insert("recommendation_exclusion", kind=1, targetId="long", reason=1, expiresAt=100001)
assert run("MOST_PLAYED") == ["short"]
assert run("MOST_PLAYED", now=100001) == ["long", "short"]

# Check the twenty-song cutoff and deterministic ordering at an exact tie.
for i in reversed(range(23)):
    key = f"tie-{i:02d}"
    insert("song", id=key, title=key, isLocal=0)
    insert("event", songId=key, timestamp=9900, playTime=45000)
assert run("MOST_PLAYED") == [f"tie-{i:02d}" for i in range(20)]
print("Home SQL checks passed on Room schema", schema.stem)
