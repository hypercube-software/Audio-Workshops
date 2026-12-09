// =============================================================================
// Helpers shared by the chapters of the TG-33 book.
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
  let nums = counter(heading).at(target)
  let pt = first-of(counter("part-counter").at(target))
  if type(nums) == array and nums.len() > 1 {
    link(target, [Part #numbering("I", pt), section #numbering("1.1", nums.at(0), nums.at(1))])
  } else {
    link(target, [Part #numbering("I", pt), chapter #first-of(nums)])
  }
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
  stroke: (left: 2.5pt + rgb("#9D5BC4")),
  body,
)

// A byte as it travels in a MIDI message.
#let byte(v) = raw(v)

// A bulk identifier, kept on 1 line: `#ident("LM  0012VE")`.
#let ident(s) = box(raw(s))

// A 14-bit parameter offset, written as the 2 bytes of the address.
#let poff(v) = raw(v)

// A dump index, the position of a byte in the unpacked block.
#let idx(v) = raw(v)

// 2 hexadecimal digits for a byte index.
#let hex2(i) = if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }

// The bit scale of a bytefield: bits 7 to 0 above every byte.
#let bit-ruler(bytes) = bitheader(
  marker: false,
  angle: 0deg,
  numbers: none,
  ..(range(bytes * 8).map(i => (i, text(size: 7pt, str(7 - calc.rem(i, 8))))).flatten()),
)

// The byte scale of a bytefield: 1 label per byte, from 00 to the last byte.
#let byte-ruler(count) = bitheader(
  marker: false,
  angle: 0deg,
  numbers: none,
  ..(range(count).map(i => (i * 8, text(size: 7pt, hex2(i)))).flatten()),
)
