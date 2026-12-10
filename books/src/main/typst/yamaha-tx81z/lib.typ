// =============================================================================
// Helpers shared by the chapters of the TX-81z book.
//
// The tables follow the layout of the other books: a plain `table` with a grey
// header row, wrapped in a `figure` so that it gets a number, a caption and an
// entry in the list of tables.
//
// The parameter tables are dense, so they are set in a smaller font: `ptable`
// is a `table` whose body is set at 8.5pt (captions keep the size of the book).
// =============================================================================
#import "../common/settings.typ": *

// A light grey for a reserved payload, distinct from the grey of the fixed
// header. `l_gray` is darker; this one keeps the block visible without giving
// it the colour of a data field.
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
  stroke: (left: 2.5pt + rgb("#d02040")),
  body,
)

// A byte as it travels in a MIDI message.
#let byte(v) = raw(v)

// A parameter number, written as the byte of the message.
#let par(v) = raw(v)

// A block offset, a byte's position in a stored block.
#let off(v) = raw(v)

// 2 hexadecimal digits for a byte index.
#let hex2(i) = if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }

// The byte scale of a bytefield: 1 label per byte, from 00 to the last byte.
#let byte-ruler(count) = bitheader(
  marker: false,
  angle: 0deg,
  numbers: none,
  ..(range(count).map(i => (i * 8, text(size: 7pt, hex2(i)))).flatten()),
)

// The bit scale of a 1-byte bitfield, from bit 7 to bit 0.
#let bit-scale(..args) = bitheader(
  marker: false,
  angle: 0deg,
  numbers: none,
  0, [7], 1, [6], 2, [5], 3, [4], 4, [3], 5, [2], 6, [1], 7, [0],
  ..args,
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
