// =============================================================================
// Helpers shared by the chapters of the TG-500 book.
//
// The tables follow the layout of the other books: a plain `table` with a grey
// header row, wrapped in a `figure` so that it gets a number, a caption and an
// entry in the list of tables.
//
// The parameter tables are dense, so they are set in a smaller font: `ptable`
// is a `table` whose body is set at 8.5pt (captions keep the size of the book).
// =============================================================================
#import "../common/settings.typ": *
#import "@preview/cetz:0.3.4": canvas, draw

// A light grey for a reserved payload, distinct from the grey of the fixed
// header. `l_gray` is darker; this one keeps the block visible without giving
// it the colour of a data field.
#let l_payload = gray.lighten(72%)

// The fill of an effect category.
#let cat-fill(cat) = if cat == [Through] { l_gray } else if cat == [Single] {
  l_blue
} else if cat == [Cascade] {
  l_orange
} else {
  l_purple
}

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

// A reference to a section of the same part: prints "section 4.2 The LFO".
#let sref(target, title) = context {
  let nums = counter(heading).at(target)
  let depth = if type(nums) == array { nums.len() } else { 1 }
  let fmt = if depth >= 3 { "1.1.1" } else if depth == 2 { "1.1" } else { "1" }
  let kind = if depth >= 3 { "subsection" } else if depth == 2 { "section" } else { "chapter" }
  link(target, [#kind #numbering(fmt, ..nums) #title])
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

// Callout used for a field whose meaning is not fully established, or for a
// write that damages the memory.
#let caveat(body) = block(
  width: 100%,
  inset: 8pt,
  radius: 3pt,
  fill: luma(245),
  stroke: (left: 2.5pt + rgb("#5b7fa6")),
  body,
)

// A byte as it travels in a MIDI message.
#let byte(v) = raw(v)

// A parameter number or an offset, written in the unit of the table.
#let par(v) = raw(v)

// 2 hexadecimal digits for a byte index.
#let hex2(i) = if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }

// The byte scale of a bytefield: 1 label per byte, from 00 to the last byte.
#let byte-ruler(count) = bitheader(
  marker: false,
  angle: 0deg,
  numbers: none,
  ..(range(count).map(i => (i * 8, text(size: 7pt, hex2(i)))).flatten()),
)

// A bitfield of `n` bytes: 1 cell per bit, with a bit scale from 8n-1 down to 0.
#let bitfield-bytes(n, ..cells) = bytefield(
  bpr: 8 * n,
  bitheader(
    marker: false,
    angle: 0deg,
    numbers: none,
    ..range(8 * n).map(i => (i, text(size: 7pt, str(8 * n - 1 - i)))).flatten(),
  ),
  ..cells,
)

// The left gutter of a block bytefield: the absolute offset of the first byte
// of each drawn row, in hexadecimal. The value `none` marks the row where the
// payload jumps to the end of the block; the gutter reads `…`.
#let row-offsets(..offsets) = offsets.pos().enumerate().map(((row, offset)) => {
  if offset == none {
    note(left, row: row)[…]
  } else {
    note(left, row: row)[#text(size: 7pt, hex2(offset))]
  }
})

// A box of an effect chain, and the arrow between 2 boxes.
#let fx-box(label, fill: l_gray) = box(
  fill: fill,
  stroke: 1pt + black,
  inset: (x: 6pt, y: 3pt),
)[#label]

#let fx-arrow() = box(width: 20pt, height: 14pt, {
  place(left + top, dx: 0pt, dy: 7pt, line(start: (0pt, 0pt), end: (20pt, 0pt), stroke: 1.2pt))
  place(left + top, dx: 15pt, dy: 4.5pt, polygon((0pt, 0pt), (5pt, 2.5pt), (0pt, 5pt), fill: black))
})

// A horizontal effect chain. A pair is a box `(label, fill)`; `none` is an arrow.
#let fx-chain(..items) = stack(
  dir: ltr,
  spacing: 0pt,
  ..items.pos().map(it => if it == none { fx-arrow() } else { fx-box(it.at(0), fill: it.at(1)) }),
)

// The parallel effect chain: 1 tone generator, split to the 2 effects, then merged.
#let fx-parallel() = canvas(length: 1pt, {
  import draw: *

  let y(v) = 56 - v
  let node(x1, y1, x2, y2, label, fill) = {
    rect((x1, y(y2)), (x2, y(y1)), fill: fill, stroke: 1pt + black)
    content(((x1 + x2) / 2, (y(y1) + y(y2)) / 2), text(size: 8.5pt)[#label])
  }

  node(0, 21, 32, 35, [Tone], l_gray)
  node(78, 3, 130, 17, [Effect 1], l_blue)
  node(78, 39, 130, 53, [Effect 2], l_green)
  node(190, 21, 226, 35, [Output], l_gray)

  line((32, y(28)), (50, y(28)), stroke: 1.2pt)
  line((50, y(28)), (50, y(10)), stroke: 1.2pt)
  line((50, y(10)), (73, y(10)), stroke: 1.2pt)
  line((50, y(28)), (50, y(46)), stroke: 1.2pt)
  line((50, y(46)), (73, y(46)), stroke: 1.2pt)

  line((130, y(10)), (170, y(10)), stroke: 1.2pt)
  line((170, y(10)), (170, y(28)), stroke: 1.2pt)
  line((130, y(46)), (170, y(46)), stroke: 1.2pt)
  line((170, y(46)), (170, y(28)), stroke: 1.2pt)
  line((170, y(28)), (185, y(28)), stroke: 1.2pt)

  line((73, y(10) + 2.5), (78, y(10)), (73, y(10) - 2.5), close: true, fill: black, stroke: none)
  line((73, y(46) + 2.5), (78, y(46)), (73, y(46) - 2.5), close: true, fill: black, stroke: none)
  line((185, y(28) + 2.5), (190, y(28)), (185, y(28) - 2.5), close: true, fill: black, stroke: none)
})

