// Local static server for the site: serves the landing page at / and the
// Docsify app under /workshop/ without history fallback, so both entry points
// work like they do on GitHub Pages.
//
// Usage: npm start (PORT=3000 by default)

import { createReadStream, statSync } from "node:fs";
import http from "node:http";
import path from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = fileURLToPath(new URL("../docs", import.meta.url));
const PORT = Number(process.env.PORT || process.argv[2] || 3000);

const TYPES = {
    ".html": "text/html; charset=utf-8",
    ".css": "text/css; charset=utf-8",
    ".js": "text/javascript; charset=utf-8",
    ".mjs": "text/javascript; charset=utf-8",
    ".json": "application/json; charset=utf-8",
    ".md": "text/markdown; charset=utf-8",
    ".txt": "text/plain; charset=utf-8",
    ".svg": "image/svg+xml",
    ".webp": "image/webp",
    ".avif": "image/avif",
    ".png": "image/png",
    ".jpg": "image/jpeg",
    ".jpeg": "image/jpeg",
    ".gif": "image/gif",
    ".ico": "image/x-icon",
    ".pdf": "application/pdf",
    ".zip": "application/zip"
};

function send(response, status, message) {
    response.writeHead(status, { "Content-Type": "text/plain; charset=utf-8" });
    response.end(message + "\n");
}

const server = http.createServer((request, response) => {
    let urlPath;
    try {
        urlPath = decodeURIComponent((request.url || "/").split("?")[0]);
    } catch {
        send(response, 400, "Bad request");
        return;
    }

    const filePath = path.normalize(path.join(ROOT, urlPath));
    if (filePath !== ROOT && !filePath.startsWith(ROOT + path.sep)) {
        send(response, 403, "Forbidden");
        return;
    }

    let target = filePath;
    let stats;
    try {
        stats = statSync(target);
        if (stats.isDirectory()) {
            target = path.join(target, "index.html");
            stats = statSync(target);
        }
    } catch {
        send(response, 404, "Not found");
        return;
    }

    const type = TYPES[path.extname(target).toLowerCase()] || "application/octet-stream";
    const headers = {
        "Content-Type": type,
        "Content-Length": stats.size,
        "Cache-Control": "no-store"
    };

    const range = request.headers.range;
    if (range) {
        const match = /^bytes=(\d*)-(\d*)$/.exec(range);
        if (match) {
            let start = match[1] === "" ? null : Number(match[1]);
            let end = match[2] === "" ? null : Number(match[2]);
            if (start === null && end !== null) {
                start = Math.max(0, stats.size - end);
                end = stats.size - 1;
            } else {
                start = start ?? 0;
                end = Math.min(end ?? stats.size - 1, stats.size - 1);
            }
            if (start > end || start >= stats.size) {
                response.writeHead(416, { "Content-Range": `bytes */${stats.size}` });
                response.end();
                return;
            }
            response.writeHead(206, {
                ...headers,
                "Content-Length": end - start + 1,
                "Content-Range": `bytes ${start}-${end}/${stats.size}`,
                "Accept-Ranges": "bytes"
            });
            createReadStream(target, { start, end }).pipe(response);
            return;
        }
    }

    response.writeHead(200, { ...headers, "Accept-Ranges": "bytes" });
    createReadStream(target).pipe(response);
});

server.listen(PORT, () => {
    console.log(`Serving ${ROOT}`);
    console.log(`  Landing:  http://localhost:${PORT}/`);
    console.log(`  Workshop: http://localhost:${PORT}/workshop/`);
});
