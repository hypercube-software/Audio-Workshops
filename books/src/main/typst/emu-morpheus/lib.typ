// =============================================================================
// Helpers shared by the chapters of the Morpheus / UltraProteus book.
//
// The tables follow the layout of the other books: a plain `table` with a grey
// header row, wrapped in a `figure` so that it gets a number, a caption and an
// entry in the list of tables.
//
// `ptable` sets the body at 8.5pt, which the dense offset tables need.
// =============================================================================
#import "../common/settings.typ": *

// A light grey for the variable part of a message, distinct from the grey of the
// fixed header.
#let l_payload = gray.lighten(72%)

// A parameter table. Same arguments as `table`.
#let ptable(..args) = {
  let named = args.named()
  let fill = named.at("fill", default: (x, y) => if y == 0 { luma(230) })
  let rest = named.pairs().filter(p => p.first() != "fill").to-dict()
  text(size: 8.5pt, table(
    align: left,
    fill: fill,
    stroke: 0.5pt,
    ..rest,
    ..args.pos(),
  ))
}

// Header row of a `ptable`.
#let head(..cells) = table.header(..cells)

// Figures are breakable by default, which is what lets a long table run over
// several pages. `kfigure` is for the small tables whose caption must stay
// with the table: the block around the figure is not breakable.
#let kfigure(..args) = align(center, block(breakable: false, figure(..args)))

// A reference to a chapter of another part. Chapter numbers restart in every
// part, so a plain `@chap-...` says nothing about which part it is in.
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

// Callout used for a behaviour that damages the sound memory, or for a point
// the book states with a reservation.
#let caveat(body) = block(
  width: 100%,
  inset: 8pt,
  radius: 3pt,
  fill: luma(245),
  stroke: (left: 2.5pt + rgb("#5656ff")),
  body,
)

// A signed value stored in the 14-bit word encoding.
#let s14(v) = raw(str(v))
