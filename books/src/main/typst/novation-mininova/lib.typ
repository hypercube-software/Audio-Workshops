// =============================================================================
// Helpers shared by the chapters of the MiniNova book.
//
// The tables follow the layout of the other books: a plain `table` with a grey
// header row, wrapped in a `figure` so that it gets a number, a caption and an
// entry in the list of tables.
//
// The parameter and controller tables are dense, so they are set in a smaller
// font: `ptable` is a `table` whose body is set at 8.5pt (captions keep the
// size of the book).
// =============================================================================
#import "../common/settings.typ": *

// A light grey for an optional payload, distinct from the grey of the fixed
// header.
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
// table.
#let kfigure(..args) = align(center, block(breakable: false, figure(..args)))

// A reference to a chapter of *another part*. Chapter numbers restart in every
// part, so a plain `@chap-...` prints only the chapter number. This helper
// prints the part and the chapter, and stays clickable in the PDF.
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

// Callout used for a warning about a field or a command whose semantic is not
// fully established, or for a write that changes the memory.
#let caveat(body) = block(
  width: 100%,
  inset: 8pt,
  radius: 3pt,
  fill: luma(245),
  stroke: (left: 2.5pt + rgb("#1a7fa8")),
  body,
)

// A hexadecimal byte as it travels in a MIDI message.
#let byte(v) = raw(v)

// A block offset, relative to the start of the 512-byte block.
#let off(v) = raw(v)

// The byte scale of a bytefield: 1 label per byte, from 00 to the last byte.
#let hex2(i) = if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }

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

// A single-byte bitfield with its legend, ready for a figure.
#let bitfield(bytefield-body, ..fields) = align(center, block(width: 72%, frame(bytefield-body, ..fields)))

// A row for an unmapped byte in the patch tables. The cells take a light grey
// fill so the row stands apart without hiding the text.
#let unmapped-row(block, message, size, description: none) = {
  let cells = (
    table.cell(fill: luma(242))[#raw(block)],
    table.cell(fill: luma(242))[#raw(message)],
    table.cell(fill: luma(242))[#size],
    table.cell(fill: luma(242))[Unmapped],
    table.cell(fill: luma(242))[0],
    table.cell(fill: luma(242))[—],
  )
  if description != none {
    cells.push(table.cell(fill: luma(242))[#description])
  }
  cells
}

// A row of the envelope table, tinted with the colour of its envelope.
#let envelope-row(index, block, message, field, bias, range, description: []) = {
  let colours = (
    rgb("#fbe0c6"),
    rgb("#d7e9ff"),
    rgb("#def2cc"),
    rgb("#f0dcfa"),
    rgb("#fff0c2"),
    rgb("#cdeff0"),
  )
  let colour = colours.at(index - 1)
  (
    table.cell(fill: colour)[#raw(block)],
    table.cell(fill: colour)[#raw(message)],
    table.cell(fill: colour)[1],
    table.cell(fill: colour)[#field],
    table.cell(fill: colour)[#bias],
    table.cell(fill: colour)[#range],
    table.cell(fill: colour)[#description],
  )
}


// A row of the modulation matrix table, tinted with the colour of its slot.
#let matrix-row(index, block, message, field, bias, range) = {
  let colours = (
    rgb("#f2d4d4"),
    rgb("#d4f2dd"),
    rgb("#e6d4f2"),
    rgb("#f2efd4"),
    rgb("#d4edf2"),
    rgb("#f2d4e4"),
    rgb("#dbf2d4"),
    rgb("#d5d4f2"),
    rgb("#f2ded4"),
    rgb("#d4f2e7"),
    rgb("#f0d4f2"),
    rgb("#ecf2d4"),
    rgb("#d4e3f2"),
    rgb("#f2d4da"),
    rgb("#d4f2d6"),
    rgb("#dfd4f2"),
    rgb("#f2e8d4"),
    rgb("#d4f2f1"),
    rgb("#f2d4eb"),
    rgb("#e2f2d4"),
  )
  let colour = colours.at(index - 1)
  (
    table.cell(fill: colour)[#raw(block)],
    table.cell(fill: colour)[#raw(message)],
    table.cell(fill: colour)[1],
    table.cell(fill: colour)[#field],
    table.cell(fill: colour)[#bias],
    table.cell(fill: colour)[#range],
  )
}


// A row of the Tweak table, tinted with the colour of its slot.
#let tweak-row(index, block, message, field, bias, range) = {
  let colours = (
    rgb("#f2d4d4"),
    rgb("#d4f2dd"),
    rgb("#e6d4f2"),
    rgb("#f2efd4"),
    rgb("#d4edf2"),
    rgb("#f2d4e4"),
    rgb("#dbf2d4"),
    rgb("#d5d4f2"),
  )
  let colour = colours.at(index - 1)
  (
    table.cell(fill: colour)[#raw(block)],
    table.cell(fill: colour)[#raw(message)],
    table.cell(fill: colour)[1],
    table.cell(fill: colour)[#field],
    table.cell(fill: colour)[#bias],
    table.cell(fill: colour)[#range],
  )
}

// The left gutter of a block bytefield: the absolute offset of the first byte
// of each drawn row, in hexadecimal, padded to 3 digits.
#let hex3(i) = {
  let s = upper(str(i, base: 16))
  if s.len() == 1 { "00" + s } else if s.len() == 2 { "0" + s } else { s }
}

#let row-offsets(..offsets) = offsets.pos().enumerate().map(((row, offset)) => {
  if offset == none {
    note(left, row: row)[…]
  } else {
    note(left, row: row)[#text(size: 7pt, hex3(offset))]
  }
})

// Pastel fill for a row of the CC and NRPN tables, keyed by the Category cell.
// The same family keeps the same colour across the tables: Envelope1 to
// Envelope6, ModMatrix1 to ModMatrix20, and so on.
#let cat-colors = (
  "Animate": rgb("#f2d2d2"),
  "Animate1": rgb("#f2d2d2"),
  "Animate2": rgb("#f2d2d2"),
  "Animate3": rgb("#f2d2d2"),
  "Animate4": rgb("#f2d2d2"),
  "Animate5": rgb("#f2d2d2"),
  "Animate6": rgb("#f2d2d2"),
  "Animate7": rgb("#f2d2d2"),
  "Animate8": rgb("#f2d2d2"),
  "Arp": rgb("#d2f2db"),
  "Arp1": rgb("#d2f2db"),
  "Arp2": rgb("#d2f2db"),
  "Arp3": rgb("#d2f2db"),
  "Arp4": rgb("#d2f2db"),
  "Arp5": rgb("#d2f2db"),
  "Arp6": rgb("#d2f2db"),
  "Arp7": rgb("#d2f2db"),
  "Arp8": rgb("#d2f2db"),
  "Chorder": rgb("#e4d2f2"),
  "Chorus 1": rgb("#f2eed2"),
  "Chorus 2": rgb("#f2eed2"),
  "Chorus 3": rgb("#f2eed2"),
  "Chorus 4": rgb("#f2eed2"),
  "Compressor 1": rgb("#d2ecf2"),
  "Compressor 2": rgb("#d2ecf2"),
  "Delay 1": rgb("#f2d2e3"),
  "Delay 2": rgb("#f2d2e3"),
  "Distortion 1": rgb("#daf2d2"),
  "Distortion 2": rgb("#daf2d2"),
  "EQ": rgb("#d3d2f2"),
  "Envelope": rgb("#f2dcd2"),
  "Envelope1": rgb("#f2dcd2"),
  "Envelope2": rgb("#f2dcd2"),
  "Envelope3": rgb("#f2dcd2"),
  "Envelope4": rgb("#f2dcd2"),
  "Envelope5": rgb("#f2dcd2"),
  "Envelope6": rgb("#f2dcd2"),
  "FX": rgb("#d2f2e6"),
  "FX1": rgb("#d2f2e6"),
  "FX2": rgb("#d2f2e6"),
  "FX3": rgb("#d2f2e6"),
  "FX4": rgb("#d2f2e6"),
  "FX5": rgb("#d2f2e6"),
  "Filter": rgb("#efd2f2"),
  "Filter1": rgb("#efd2f2"),
  "Filter2": rgb("#efd2f2"),
  "Gator": rgb("#ebf2d2"),
  "Global": rgb("#d2e2f2"),
  "LFO1": rgb("#f2d2d8"),
  "LFO2": rgb("#f2d2d8"),
  "LFO3": rgb("#f2d2d8"),
  "MIDI": rgb("#d2f2d4"),
  "Mixer": rgb("#ded2f2"),
  "ModMatrix1": rgb("#f2e7d2"),
  "ModMatrix10": rgb("#f2e7d2"),
  "ModMatrix11": rgb("#f2e7d2"),
  "ModMatrix12": rgb("#f2e7d2"),
  "ModMatrix13": rgb("#f2e7d2"),
  "ModMatrix14": rgb("#f2e7d2"),
  "ModMatrix15": rgb("#f2e7d2"),
  "ModMatrix16": rgb("#f2e7d2"),
  "ModMatrix17": rgb("#f2e7d2"),
  "ModMatrix18": rgb("#f2e7d2"),
  "ModMatrix19": rgb("#f2e7d2"),
  "ModMatrix2": rgb("#f2e7d2"),
  "ModMatrix20": rgb("#f2e7d2"),
  "ModMatrix3": rgb("#f2e7d2"),
  "ModMatrix4": rgb("#f2e7d2"),
  "ModMatrix5": rgb("#f2e7d2"),
  "ModMatrix6": rgb("#f2e7d2"),
  "ModMatrix7": rgb("#f2e7d2"),
  "ModMatrix8": rgb("#f2e7d2"),
  "ModMatrix9": rgb("#f2e7d2"),
  "Osc": rgb("#d2f2f1"),
  "Osc1": rgb("#d2f2f1"),
  "Osc123": rgb("#d2f2f1"),
  "Osc2": rgb("#d2f2f1"),
  "Osc3": rgb("#d2f2f1"),
  "Patch": rgb("#f2d2ea"),
  "Reverb 1": rgb("#e0f2d2"),
  "Reverb 2": rgb("#e0f2d2"),
  "Switches": rgb("#d2d7f2"),
  "Tweaks": rgb("#f2d6d2"),
  "VocalTune": rgb("#d2f2df"),
  "Vocoder": rgb("#e8d2f2"),
  "Voice": rgb("#f2f2d2"),
)

#let cat-fill(category) = cat-colors.at(category, default: luma(246))

// Table fill function: row 0 is the grey header, the other rows take the
// colour of their category.
#let row-fill(categories) = (x, y) => {
  if y == 0 { luma(230) } else { cat-fill(categories.at(y - 1)) }
}
