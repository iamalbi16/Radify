"""Radify's optional loopback example. Serve only a private, explicitly listed FLAC library."""
import argparse
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlsplit
import json
import re
import secrets


def catalog(path):
    root = path.resolve().parent
    result = {}
    for i, song in enumerate(json.loads(path.read_text(encoding="utf-8"))):
        location = (root / song["file"]).resolve()
        if root not in location.parents or not location.is_file():
            raise ValueError("Files must be in the catalog directory or below it.")
        with location.open("rb") as src:
            if src.read(4) != b"fLaC":
                raise ValueError("Only native FLAC files can be listed.")
        row = dict(id=str(i), title=song["title"], artist=song["artist"],
                   album=song.get("album", ""), duration=int(song.get("duration", 0)), format="FLAC")
        result[str(i)] = (row, location)
    return result


def handler(items, token):
    class Handler(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"
        timeout = 30

        def log_message(self, *args):
            pass  # the request path contains the secret
        def document(self, obj):
            body = json.dumps(obj, ensure_ascii=False).encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def do_GET(self):
            uri = urlsplit(self.path)
            parts = uri.path.strip("/").split("/")
            if len(parts) < 2 or not secrets.compare_digest(parts[0].encode(), token.encode()):
                return self.send_error(404)
            resource = parts[1]
            if resource == "manifest.json":
                return self.document(dict(id="private.flac", name="My FLAC library",
                    resources=["search", "stream"], allowDownloads=False))
            if resource == "search":
                title = parse_qs(uri.query).get("title", [""])[0].strip().casefold()
                return self.document({"tracks": [r for r, _ in items.values()
                    if title and r["title"].strip().casefold() == title][:48]})
            if len(parts) != 3 or parts[2] not in items:
                return self.send_error(404)
            if resource == "stream":
                return self.document({"url": "/" + token + "/audio/" + parts[2], "codec": "flac"})
            if resource != "audio":
                return self.send_error(404)
            path = items[parts[2]][1]
            total = path.stat().st_size
            start, end = 0, total - 1
            region = self.headers.get("Range")
            if region:
                bounds = re.fullmatch(r"bytes=(\d+)-(\d*)", region)
                if not bounds:
                    return self.send_error(416)
                start = int(bounds[1])
                if bounds[2]:
                    end = min(end, int(bounds[2]))
                if start > end:
                    return self.send_error(416)
            self.send_response(206 if region else 200)
            if region:
                self.send_header("Content-Range", f"bytes {start}-{end}/{total}")
            self.send_header("Accept-Ranges", "bytes")
            self.send_header("Content-Type", "audio/flac")
            self.send_header("Content-Length", str(end - start + 1))
            self.end_headers()
            with path.open("rb") as src:
                src.seek(start)
                left = end - start + 1
                while left > 0:
                    data = src.read(min(65536, left))
                    if not data:
                        break
                    self.wfile.write(data)
                    left -= len(data)
    return Handler


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("catalog", type=Path)
    parser.add_argument("--port", type=int, default=8765)
    args = parser.parse_args()
    secret = secrets.token_urlsafe(32)
    with ThreadingHTTPServer(("127.0.0.1", args.port), handler(catalog(args.catalog), secret)) as server:
        print("Behind your private HTTPS proxy, use this path for this session", "/" + secret + "/manifest.json")
        server.serve_forever()
