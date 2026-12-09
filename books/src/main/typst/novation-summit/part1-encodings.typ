#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Value encodings", l: "chap-encodings")

// The encoding figures of this guide: the value on 1 row, its MIDI bytes under
// it, the fixed bits of every MIDI byte in grey and the data bits in 2 colours.
// Both encodings keep data bits outside the low end of a MIDI byte, so each
// figure places its own fixed bits.
#let figure-body(value-cells, wire-cells, legend) = block[
  #set text(size: 8.5pt)
  #grid(
    columns: (auto, auto),
    column-gutter: 1em,
    row-gutter: 0.5em,
    align: (right + horizon, left + horizon),
    [*Value*],
    bytefield(bpr: value-cells.len(), ..value-cells),
    [*MIDI*],
    bytefield(bpr: wire-cells.len(), ..wire-cells),
  )
  #frame-legend(..legend)
]

// 8-bit value: bits 7 to 1 in the first byte, bit 0 in bit 6 of the second.
#let byte-figure(bit-string, caption: []) = {
  let d = bit-string.clusters()
  let value-cells = ()
  for (i, b) in d.enumerate() {
    value-cells.push(bits(1, fill: if i < 7 { l_blue } else { l_purple })[#b])
  }
  let wire-cells = (bits(1, fill: l_gray)[0],)
  for i in range(7) { wire-cells.push(bits(1, fill: l_blue)[#d.at(i)]) }
  wire-cells.push(bits(1, fill: l_gray)[0])
  wire-cells.push(bits(1, fill: l_purple)[#d.at(7)])
  for _ in range(6) { wire-cells.push(bits(1, fill: l_gray)[0]) }
  figure(
    figure-body(
      value-cells,
      wire-cells,
      ((l_blue, [bits 7 to 1]), (l_purple, [bit 0]), (l_gray, [fixed 0])),
    ),
    caption: caption,
  )
}

// 14-bit sample: bits 15 to 9 in the first byte, bits 8 to 2 in the second.
#let sample-figure(bit-string, caption: []) = {
  let d = bit-string.clusters()
  let value-cells = ()
  for (i, b) in d.enumerate() {
    let fill = if i < 7 { l_blue } else if i < 14 { l_purple } else { l_gray }
    value-cells.push(bits(1, fill: fill)[#b])
  }
  let wire-cells = (bits(1, fill: l_gray)[0],)
  for i in range(7) { wire-cells.push(bits(1, fill: l_blue)[#d.at(i)]) }
  wire-cells.push(bits(1, fill: l_gray)[0])
  for i in range(7, 14) { wire-cells.push(bits(1, fill: l_purple)[#d.at(i)]) }
  figure(
    figure-body(
      value-cells,
      wire-cells,
      ((l_blue, [bits 15 to 9]), (l_purple, [bits 8 to 2]), (l_gray, [fixed 0])),
    ),
    caption: caption,
  )
}

A MIDI data byte carries 7 bits. The Summit therefore uses 3 encodings for values wider than 7 bits:

- An 8-bit value is split over 2 bytes. The first byte holds the 7 high bits, the second holds the low bit.
- A 14-bit sample is split over 2 bytes. The first byte holds bits 15 to 9, the second bits 8 to 2.
- A value that the instrument displays as a number is sent as a 14-bit NRPN, outside the patch blocks.

This chapter is the reference of the first 2 encodings. #cref(<chap-remote>) describes the NRPN.

== 8-bit values

The 8-bit encoding carries a value from 0 to 255, or a signed value from −128 to +127. The 2 bytes are written `b0 b1`.

#nonum[
```
b0 = (value >> 1) & 0x7F
b1 = (value & 1) << 6
```
]

The decoder reverses the split:

#nonum[
```
value = (b0 << 1) | (b1 >> 6)
```
]

The low bit of the value goes to bit 6 of the second byte. For instance, the value `173` is `0xAD`:

#byte-figure("10101101", caption: [An 8-bit value and its 2 MIDI bytes])

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Value*], [*First byte*], [*Second byte*]),
    [`0`], [`00`], [`00`],
    [`1`], [`00`], [`40`],
    [`127`], [`3F`], [`40`],
    [`128`], [`40`], [`00`],
    [`173`], [`56`], [`40`],
    [`255`], [`7F`], [`40`],
  ),
  caption: [Examples of the 8-bit encoding],
)

A 2-byte field whose range is `0` to `255` uses the unsigned reading. A field whose range is `−128` to `+127` uses
the same encoding, and the value `0` is written `40 00`. A 1-byte field whose range is `−64` to `+63` keeps the same
centre convention: `0x40` is 0, `0x00` is −64 and `0x7F` is +63.

The `40 00` centre appears in many patch fields. For instance, the coarse tuning of an oscillator has `40 00` for 0,
and the first oscillator's coarse field is at patch offset `0x2F`. A reader must decode the pair before comparing it
with a display value.

== 14-bit samples

A user waveform carries 256 samples of 16 bits. Only the 14 high bits are significant: the 2 low bits are always zero. A
sample is transported over 2 bytes:

#nonum[
```
b0 = (sample >> 9) & 0x7F
b1 = (sample >> 2) & 0x7F
```
]

The decoder reconstructs a 16-bit word and reads it as a signed value:

#nonum[
```
u16    = (b0 << 9) | (b1 << 2)
sample = u16 read as a signed 16-bit integer
```
]

The value is always a multiple of 4 and lies between −32768 and 32764. In 14-bit units, the range is −8192 to 8191.
The figure draws the largest sample, `32764`:

#sample-figure("0111111111111100", caption: [A 14-bit sample and its 2 MIDI bytes])

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Sample*], [*First byte*], [*Second byte*]),
    [`0`], [`00`], [`00`],
    [`4`], [`00`], [`01`],
    [`−4`], [`7F`], [`7F`],
    [`32764`], [`3F`], [`7F`],
    [`−32768`], [`40`], [`00`],
  ),
  caption: [Examples of the 14-bit sample encoding],
)

The value is one cycle of a wavetable. The oscillator replays it at the frequency of the note, so the 256 samples
describe a waveform shape rather than a timed audio stream.

== The waveform block and its 2 halves

A user waveform is a wavetable of 5 frames, each frame a cycle of 256 samples. One `SEND_WAVE` message carries one frame of
one wavetable. Its 516-byte payload is:

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset in the payload*], [*Size*], [*Content*]),
    [`00`], [1], [Wavetable number `00` to `09`],
    [`01`], [1], [Slot `00` to `04`],
    [`02`], [2], [Control word, 14 bits],
    [`04`], [512], [256 samples, 2 bytes each],
  ),
  caption: [The 516-byte waveform payload],
)

The payload carries 2 interleaved halves: for `i` from 0 to 127, sample `i` comes first, then sample `i + 128`.

#figure(
  ptable(
    columns: (auto, auto),
    head([*Offset in the payload*], [*Sample*]),
    [`04 + 4i`, `05 + 4i`], [`sample[i]`],
    [`06 + 4i`, `07 + 4i`], [`sample[i + 128]`],
  ),
  caption: [The interleaving of the 256 samples],
)

The engine stores the 256 samples linearly after reception. Only the transport is interleaved. A tool that writes a
waveform must interleave the 2 halves; a tool that reads a waveform must put them back in order.

#nonum[
```
encode a waveform (516-byte block):
  out = WT# byte
  out += slot byte
  out += control word, 2 bytes
  for i from 0 to 127:
    out += encode(sample[i])
    out += encode(sample[i + 128])
  return out                       # 516 bytes

decode a waveform (516-byte block):
  wt   = payload[0]
  slot = payload[1]
  control = decode(payload[2], payload[3])
  for i from 0 to 127:
    sample[i]       = decode(payload[4 + 4i], payload[5 + 4i])
    sample[i + 128] = decode(payload[6 + 4i], payload[7 + 4i])
```
]

The 2 low bits of every sample are zero. A reader that keeps them as they are reproduces the original waveform; a reader
that shifts the 14 significant bits into a 16-bit sample must shift them back by 2.

== The control word

The 2 bytes at payload offset `02` form a 16-bit word. Bits 0 and 1 are zero; bits 2 to 15 hold 7 fields of 2 bits:

#figure(
  bytefield(
    bpr: 16,
    bitheader(
      marker: false,
      angle: 0deg,
      numbers: none,
      0, [0], 2, [2], 4, [4], 6, [6], 8, [8], 10, [10], 12, [12], 14, [14],
    ),
    bits(2, fill: l_gray)[00],
    bits(2, fill: l_blue)[F1],
    bits(2, fill: l_green)[F2],
    bits(2, fill: l_orange)[F3],
    bits(2, fill: l_purple)[F4],
    bits(2, fill: l_red)[F5],
    bits(2, fill: l_yellow)[F6],
    bits(2, fill: l_blue)[F7],
  ),
  caption: [The 16 bits of the control word],
)

Each `SEND_WAVE` message carries one control word. The firmware stores the word with the message and reads it as 7 fields
of 2 bits, with `(control >> 2(n + 1)) & 3` for field `n`. Each field holds a value from 0 to 3. The fields take part
in the selection and morphing of the 5 frames of the wavetable. The extraction is established; the individual role of
each field remains to be established.

A tool that copies a waveform preserves the control word. A tool that creates a waveform writes a value that reproduces the
frame selection it needs.

== Positions and counters

A patch offset, a size and a bank number are positions or counters. They travel as ordinary 7-bit bytes; the 8-bit
encoding applies to parameter values. For instance, the 510-byte length of a Single patch is fixed by the message
layout, and the bank at `0x0C` is a single byte from `0x01` to `0x04`.
