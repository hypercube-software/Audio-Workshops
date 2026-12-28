// Landing page script: reads the static site configuration (config/config.json)
// and renders the Midi Preset Manager release links. It never contacts the
// GitHub API at runtime; updating config.json and pushing the site is enough.

const CONFIG_URL = "config/config.json";

const ICONS = {
    windows:
        '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">'
        + '<path d="M3 5.5 10.3 4.5v7.2H3V5.5Zm8.3-1.15L21 3v8.7h-9.7V4.35ZM3 12.7h7.3v7.2L3 18.9v-6.2Zm8.3 0H21V21l-9.7-1.35V12.7Z"/>'
        + "</svg>",
    macos:
        '<svg viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">'
        + '<path d="M16.4 12.7c0-2.3 1.9-3.4 2-3.5-1.1-1.6-2.8-1.8-3.4-1.8-1.4-.1-2.7.8-3.4.8-.7 0-1.8-.8-3-.8-1.5 0-3 .9-3.8 2.3-1.6 2.8-.4 7 1.2 9.3.8 1.1 1.7 2.3 2.9 2.3 1.2 0 1.6-.8 3.1-.8 1.4 0 1.8.8 3.1.7 1.3 0 2.1-1.1 2.9-2.2.9-1.3 1.3-2.5 1.3-2.6-.1 0-2.9-1.1-2.9-3.7ZM14.1 5.9c.7-.8 1.1-1.9 1-3-1 .1-2.2.7-2.9 1.5-.6.7-1.2 1.9-1 3 1.1.1 2.2-.6 2.9-1.5Z"/>'
        + "</svg>",
    other:
        '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" '
        + 'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'
        + '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>'
        + '<polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/></svg>'
};

function iconFor(platform) {
    const name = String(platform || "").toLowerCase();
    const markup = name.includes("windows")
        ? ICONS.windows
        : name.includes("mac") ? ICONS.macos : ICONS.other;
    const wrapper = document.createElement("span");
    wrapper.className = "download-icon";
    wrapper.innerHTML = markup;
    return wrapper;
}

function formatDate(isoDate) {
    if (!isoDate) {
        return "";
    }
    const parts = String(isoDate).split("-");
    if (parts.length !== 3) {
        return String(isoDate);
    }
    const date = new Date(Date.UTC(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2])));
    if (Number.isNaN(date.getTime())) {
        return String(isoDate);
    }
    return new Intl.DateTimeFormat("en-GB", {
        day: "numeric",
        month: "short",
        year: "numeric",
        timeZone: "UTC"
    }).format(date);
}

function renderMeta(release) {
    const meta = document.getElementById("release-meta");
    if (!meta) {
        return;
    }
    meta.textContent = "";
    if (release.version) {
        const version = document.createElement("strong");
        version.textContent = "Latest release: v" + release.version;
        meta.append(version);
    }
    const date = formatDate(release.date);
    if (date) {
        meta.append(document.createTextNode(" — " + date));
    }
}

function renderDownloads(downloads) {
    const container = document.getElementById("mpm-downloads");
    if (!container || !Array.isArray(downloads) || downloads.length === 0) {
        return;
    }
    const fragment = document.createDocumentFragment();
    for (const item of downloads) {
        if (!item || !item.url) {
            continue;
        }
        const link = document.createElement("a");
        link.className = "download-card";
        link.href = item.url;
        link.target = "_blank";
        link.rel = "noopener noreferrer";

        const platform = document.createElement("span");
        platform.className = "download-platform";
        platform.textContent = item.label || item.platform || "Download";

        const file = document.createElement("span");
        file.className = "download-file";
        file.textContent = item.file || item.url;

        const action = document.createElement("span");
        action.className = "download-action";
        action.textContent = "Download →";

        link.append(iconFor(item.platform), platform, file, action);
        fragment.append(link);
    }
    container.replaceChildren(fragment);
}

async function loadConfig() {
    const response = await fetch(CONFIG_URL, { cache: "no-store" });
    if (!response.ok) {
        throw new Error("Cannot load " + CONFIG_URL + ": HTTP " + response.status);
    }
    return response.json();
}

document.addEventListener("DOMContentLoaded", async () => {
    const meta = document.getElementById("release-meta");
    try {
        const config = await loadConfig();
        const release = config && config.release;
        if (!release) {
            throw new Error("Missing release section in " + CONFIG_URL);
        }
        renderMeta(release);
        renderDownloads(release.downloads);
        const releaseLink = document.getElementById("release-link");
        if (releaseLink && release.url) {
            releaseLink.href = release.url;
        }
    } catch (error) {
        console.error(error);
        if (meta) {
            meta.textContent = "Latest release information is unavailable.";
        }
        const releaseLink = document.getElementById("release-link");
        if (releaseLink) {
            releaseLink.href = "https://github.com/hypercube-software/Audio-Workshops/releases/latest";
        }
    }
});
