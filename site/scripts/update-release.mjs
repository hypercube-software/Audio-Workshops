// Updates site/docs/config/config.json from a GitHub release of this repository.
//
// Usage:
//   npm run update-release            # use the latest release
//   npm run update-release -- v1.0.0  # use a specific tag
//
// Set GITHUB_TOKEN to avoid the anonymous API rate limit. The script only reads
// the release metadata; it rewrites the local configuration file, which the user
// reviews and commits.

import { writeFile } from "node:fs/promises";
import { fileURLToPath } from "node:url";

const REPO = "hypercube-software/Audio-Workshops";
const CONFIG_PATH = fileURLToPath(new URL("../docs/config/config.json", import.meta.url));

const PLATFORMS = [
    { platform: "windows-x64", label: "Windows x64", suffix: "windows-x64.exe" },
    { platform: "macos-arm64", label: "macOS · Apple Silicon", suffix: "macos-arm64.dmg" },
    { platform: "macos-intel", label: "macOS · Intel", suffix: "macos-intel.dmg" }
];

function fail(message) {
    console.error("Error: " + message);
    process.exit(1);
}

async function fetchRelease(tag) {
    const endpoint = tag
        ? `https://api.github.com/repos/${REPO}/releases/tags/${encodeURIComponent(tag)}`
        : `https://api.github.com/repos/${REPO}/releases/latest`;
    const headers = {
        Accept: "application/vnd.github+json",
        "User-Agent": "Audio-Workshops-site-updater"
    };
    if (process.env.GITHUB_TOKEN) {
        headers.Authorization = "Bearer " + process.env.GITHUB_TOKEN;
    }
    const response = await fetch(endpoint, { headers });
    if (!response.ok) {
        const body = await response.text();
        fail(`GitHub API returned HTTP ${response.status} for ${endpoint}\n${body}`);
    }
    return response.json();
}

function buildConfig(release) {
    const tag = release.tag_name;
    const version = tag.replace(/^v/, "");
    const assets = new Map((release.assets || []).map((asset) => [asset.name, asset.browser_download_url]));
    const downloads = [];
    for (const item of PLATFORMS) {
        const file = `midi-preset-manager-${version}-${item.suffix}`;
        const url = assets.get(file);
        if (!url) {
            fail(`Release ${tag} has no asset named ${file}`);
        }
        downloads.push({ platform: item.platform, label: item.label, file, url });
    }
    return {
        release: {
            tag,
            version,
            date: (release.published_at || "").slice(0, 10),
            url: release.html_url,
            downloads
        }
    };
}

const requested = process.argv[2];
const tag = requested ? (requested.startsWith("v") ? requested : "v" + requested) : undefined;

const release = await fetchRelease(tag);
const config = buildConfig(release);
await writeFile(CONFIG_PATH, JSON.stringify(config, null, 2) + "\n", "utf8");

console.log(`Updated ${CONFIG_PATH}`);
console.log(`Release ${config.release.tag} (${config.release.date})`);
for (const download of config.release.downloads) {
    console.log(`  ${download.label}: ${download.file}`);
}
