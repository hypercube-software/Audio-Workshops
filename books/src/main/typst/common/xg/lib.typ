// =============================================================================
// Helpers shared by the reusable XG chapters and by the books that include them.
//
// The XG chapters live in common/xg so that several Yamaha books can reuse
// them. They import only this file and common/settings.typ; they never depend
// on a book directory.
// =============================================================================
#import "../settings.typ": *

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
#let cref(target) = context {
  let first-of(v) = if type(v) == array { v.first() } else { v }
  let chap = first-of(counter(heading).at(target))
  let pt = first-of(counter("part-counter").at(target))
  link(target, [Part #numbering("I", pt), chapter #chap])
}

// Legend of the coloured fields, set under the bytefield of a message figure.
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
  stroke: (left: 2.5pt + rgb("#1d7fc4")),
  body,
)

// 2 hexadecimal digits for a byte index.
#let hex2(i) = if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }

// The byte scale of a bytefield: 1 label per byte, from 00 to the last byte.
#let byte-ruler(count) = bitheader(
  marker: false,
  angle: 0deg,
  numbers: none,
  ..(range(count).map(i => (i * 8, text(size: 7pt, hex2(i)))).flatten()),
)
