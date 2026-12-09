// =============================================================================
// Helpers shared by the chapters of the Venom book.
//
// The tables follow the layout of the other books: a plain `table` with a grey
// header row, wrapped in a `figure` so that it gets a number, a caption and an
// entry in the list of tables.
//
// The parameter tables are dense, so they are set in a smaller font: `ptable`
// is a `table` whose body is set at 8.5pt (captions keep the size of the book).
// =============================================================================
#import "../common/settings.typ": *

// A light grey for an optional payload, distinct from the grey of the fixed
// header. `l_gray` is darker; this one keeps the payload visible without
// giving it the colour of a data field.
#let l_payload = gray.lighten(72%)

// A parameter table. Same arguments as `table`.
#let ptable(..args) = {
  let named = args.named()
  let fill = named.at("fill", default: (x, y) => if y == 0 { luma(230) })
  let rest = named.pairs().filter(p => p.first() != "fill").to-dict()
  text(size: 8.5pt, {
    set par(justify: false)
    table(
      align: left,
      fill: fill,
      stroke: 0.5pt,
      ..rest,
      ..args.pos(),
    )
  })
}

// Header row of a `ptable`.
#let head(..cells) = table.header(..cells)

// Figures are breakable by default, which lets a long table run over several
// pages. `kfigure` is for the small tables whose caption must stay with the
// table: the block around the figure is not breakable, so both go to the next
// page together.
#let kfigure(..args) = align(center, block(breakable: false, figure(..args)))

// A reference to a chapter of *another part*.
//
// Chapter numbers restart in every part, so a plain `@chap-...` prints
// "Chapter 2" and says nothing about which part it is in. This helper prints
// the part and the chapter, and stays clickable in the PDF.
#let cref(target) = context {
  let first-of(v) = if type(v) == array { v.first() } else { v }
  let chap = first-of(counter(heading).at(target))
  let pt = first-of(counter("part-counter").at(target))
  link(target, [Part #numbering("I", pt), chapter #chap])
}

// Legend of the coloured fields, set under the bytefield of a message figure.
//
// Each argument is a pair: a fill colour and the name of the field.
//   #frame-legend((l_blue, [command]), (l_green, [argument]))
#let frame-legend(..fields) = block(
  width: 100%,
  above: 5pt,
  text(
    size: 8pt,
    for (i, (fill, name)) in fields.pos().enumerate() {
      if i > 0 [ · ]
      box(fill: fill, width: 7pt, height: 7pt, radius: 1pt)
      [ #name ]
    },
  ),
)

// A bytefield with its legend, ready for a `figure`.
#let frame(figure, ..fields) = [
  #figure
  #frame-legend(..fields)
]

// Callout used for a warning about a field or a command whose meaning is not
// fully established, or for a write that damages the memory.
#let caveat(body) = block(
  width: 100%,
  inset: 8pt,
  radius: 3pt,
  fill: luma(245),
  stroke: (left: 2.5pt + rgb("#d97a24")),
  body,
)

// Bits 7 to 0 above a byte of a bytefield.
#let bit-ruler() = bitheader(
  marker: false,
  angle: 0deg,
  numbers: none,
  ..(range(8).map(i => (i, text(size: 7pt, str(7 - i)))).flatten()),
)

// 7 pastels that stay distinct side by side, in the order of the 7 bytes of a
// group. The 7 hues are far enough apart to be told apart in print, and light
// enough to carry black text.
#let group-colours = (
  rgb("#FF949D"),
  rgb("#FFB866"),
  rgb("#FFFF73"),
  rgb("#8DEB99"),
  rgb("#8CECFF"),
  rgb("#9EABFF"),
  rgb("#EFADFF"),
)

// The 8-to-7 packing of a block dump: 1 row per MIDI byte, each row with its
// ruler and its named bits. The first row carries the bit 7 (D7) of the 7
// memory bytes of the group; each of the 7 following rows carries the 7 low
// bits of 1 memory byte. A memory byte and its bit 7 share 1 colour, so the
// first row is read at a glance. The bit 7 of every MIDI byte is grey: the
// stream is 7-bit.
#let block-encoding-figure(
  caption: [],
  fills: group-colours,
) = {
  let n = 7
  let fill-of(k) = fills.at(k)
  // The first row: bit 7 fixed, then the bit 7 (D7) of each memory byte.
  let key-cells = (bits(1, fill: l_gray)[0],)
  for k in range(n) {
    key-cells.push(bits(1, fill: fill-of(k))[D7])
  }
  let rows = ([*D7*], bytefield(bpr: 8, bit-ruler(), ..key-cells))
  // 1 data row per byte: bit 7 fixed, then the 7 low bits.
  for k in range(n) {
    let cells = (bits(1, fill: l_gray)[0],)
    for j in (6, 5, 4, 3, 2, 1, 0) {
      cells.push(bits(1, fill: fill-of(k))[D#j])
    }
    rows.push(([#(k + 1)], bytefield(bpr: 8, ..cells)))
  }
  let legend-items = ((l_blue, [same colour: 1 memory byte]), (l_gray, [fixed 0]))
  figure(
    block[
      #set text(size: 8.5pt)
      #grid(
        columns: (auto, auto),
        column-gutter: 1em,
        row-gutter: 0.3em,
        align: (right + horizon, left + horizon),
        ..rows.flatten(),
      )
      #block(
        width: 100%,
        above: 5pt,
        text(size: 8pt, {
          for (i, (fill, name)) in legend-items.enumerate() {
            if i > 0 [ · ]
            box(fill: fill, width: 7pt, height: 7pt, radius: 1pt)
            [ #name ]
          }
        }),
      )
    ],
    caption: caption,
  )
}
// A byte as it travels in a MIDI message.
#let byte(v) = raw(v)

// A 14-bit parameter offset, written as the 2 bytes of the address.
#let poff(v) = raw(v)

// A dump index, the position of a byte in the unpacked block.
#let idx(v) = raw(v)

// 2 hexadecimal digits for a byte index.
#let hex2(i) = if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }

// The byte scale of a bytefield: 1 label per byte, from 00 to the last byte.
#let byte-ruler(count) = bitheader(
  marker: false,
  angle: 0deg,
  numbers: none,
  ..(range(count).map(i => (i * 8, text(size: 7pt, hex2(i)))).flatten()),
)
