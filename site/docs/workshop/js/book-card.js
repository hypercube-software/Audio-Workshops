// <book-card> draws the card used by every "Guide" or "Guides" section of the site: the
// cover of a book, its title, a short description and the download button.
//
// The element keeps the same light DOM as the HTML it replaces (.book,
// .book-cover, .book-description, .book-title, .book-download), so the styles
// of css/main.css apply unchanged.
//
//   <book-card
//     pdf="roland-se02-sysex-guide.pdf"
//     cover="assets/roland-se02-sysex-guide-cover.webp"
//     title="Roland SE-02 — Sysex Format Reference.">
//   The SysEx protocol of the SE-02: the RQ1/DT1 frames, the checksum…
//   </book-card>
//
// The text content of the element is the description. It is injected as HTML,
// so a description may use <code> for a frame name.
class BookCard extends HTMLElement {
    connectedCallback() {
        if (this.dataset.rendered) {
            return;
        }
        this.dataset.rendered = "1";

        const pdf = this.getAttribute("pdf") || "";
        const cover = this.getAttribute("cover") || "";
        const title = this.getAttribute("title") || "";
        const description = this.innerHTML.trim();

        const book = document.createElement("div");
        book.className = "book";

        const coverLink = document.createElement("a");
        coverLink.className = "book-cover";
        coverLink.href = pdf;
        coverLink.target = "_blank";
        coverLink.rel = "noopener noreferrer";
        coverLink.title = title;

        const image = document.createElement("img");
        image.src = cover;
        image.alt = title + " cover";
        coverLink.append(image);

        const body = document.createElement("div");
        body.className = "book-description";

        const heading = document.createElement("div");
        heading.className = "book-title";
        const strong = document.createElement("strong");
        strong.textContent = title;
        heading.append(strong);

        const paragraph = document.createElement("p");
        paragraph.innerHTML = description;

        const download = document.createElement("a");
        download.className = "book-download";
        download.href = pdf;
        download.target = "_blank";
        download.rel = "noopener noreferrer";
        download.append(downloadIcon(), document.createTextNode(" Download the PDF"));

        body.append(heading, paragraph, download);
        book.append(coverLink, body);
        this.replaceChildren(book);
    }
}

// The download icon, built in the SVG namespace so it needs no innerHTML.
function downloadIcon() {
    const svgNS = "http://www.w3.org/2000/svg";
    const svg = document.createElementNS(svgNS, "svg");
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("fill", "none");
    svg.setAttribute("stroke", "currentColor");
    svg.setAttribute("stroke-width", "2");
    svg.setAttribute("stroke-linecap", "round");
    svg.setAttribute("stroke-linejoin", "round");
    svg.setAttribute("aria-hidden", "true");

    const path = document.createElementNS(svgNS, "path");
    path.setAttribute("d", "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4");

    const polyline = document.createElementNS(svgNS, "polyline");
    polyline.setAttribute("points", "7 10 12 15 17 10");

    const line = document.createElementNS(svgNS, "line");
    line.setAttribute("x1", "12");
    line.setAttribute("y1", "15");
    line.setAttribute("x2", "12");
    line.setAttribute("y2", "3");

    svg.append(path, polyline, line);
    return svg;
}

customElements.define("book-card", BookCard);
