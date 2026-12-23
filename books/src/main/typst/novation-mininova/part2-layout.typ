#import "../common/settings.typ": *
#import "lib.typ": *

#part("The Single patch")

#chapter("Patch block layout", l: "chap-layout")

A Single patch is a block of 512 bytes. It contains the name, the category, the genre, the voice settings and the 479 bytes of preset parameters. The block travels in a 526-byte message; #cref(<chap-frames>) gives the message layout.

The offsets of this part are relative to the start of the *512-byte block*. To find a field in a complete message, add `0x0D` to its offset: the block starts at message offset `0x0D`, after the 7-byte header, the 2-byte command field and the 4 arguments. The block tables also give the message offset directly.

The block starts with the 2-byte prefix `00 2A`. A `SEND_PATCH` message carries this prefix. The prefix belongs to the block and counts in its 512 bytes.

#let block-regions = (
  (0x000, 0x013, blue.lighten(58%)),
  (0x014, 0x020, green.lighten(58%)),
  (0x021, 0x03E, orange.lighten(58%)),
  (0x03F, 0x048, yellow.lighten(48%)),
  (0x049, 0x05F, purple.lighten(58%)),
  (0x060, 0x060, luma(238)),
  (0x061, 0x062, lime.lighten(72%)),
  (0x063, 0x064, red.lighten(76%)),
  (0x065, 0x065, luma(238)),
  (0x066, 0x0B9, red.lighten(76%)),
  (0x0BA, 0x0D4, aqua.lighten(66%)),
  (0x0D5, 0x122, teal.lighten(58%)),
  (0x123, 0x129, fuchsia.lighten(56%)),
  (0x12A, 0x12F, rgb("#a8e6e6")),
  (0x130, 0x139, fuchsia.lighten(76%)),
  (0x13A, 0x140, rgb("#a8e6e6")),
  (0x141, 0x144, purple.lighten(76%)),
  (0x145, 0x1A9, olive.lighten(62%)),
  (0x1AA, 0x1B1, purple.lighten(76%)),
  (0x1B2, 0x1B3, fuchsia.lighten(76%)),
  (0x1B4, 0x1B5, luma(238)),
  (0x1B6, 0x1C5, fuchsia.lighten(56%)),
  (0x1C6, 0x1E5, rgb("#a8e6e6")),
  (0x1E6, 0x1EF, purple.lighten(76%)),
  (0x1F0, 0x1FF, gray.lighten(62%)),
)

#let block-fill(i) = {
  for (start, end, colour) in block-regions {
    if i >= start and i <= end { return colour }
  }
  luma(245)
}

#let block-legend = (
  (blue.lighten(58%), [Identification]),
  (green.lighten(58%), [Voice]),
  (orange.lighten(58%), [Oscillators]),
  (yellow.lighten(48%), [Mixer]),
  (purple.lighten(58%), [Filter and pan]),
  (lime.lighten(72%), [Animate]),
  (red.lighten(76%), [Envelopes]),
  (aqua.lighten(66%), [LFOs]),
  (teal.lighten(58%), [Effects]),
  (fuchsia.lighten(56%), [Gator]),
  (fuchsia.lighten(76%), [Arpeggiator and clock]),
  (rgb("#a8e6e6"), [Vocoder]),
  (purple.lighten(76%), [Chorder and VocalTune]),
  (olive.lighten(62%), [Modulation matrix]),
  (gray.lighten(62%), [Tweak slots]),
  (luma(238), [Unmapped or reserved]),
)

#let message-row(row) = {
  let cells = ()
  let last = if row == 32 { 13 } else { 16 }
  for col in range(last) {
    let m = row * 16 + col
    let b = m - 0x0D
    cells.push(bytes(1, fill: block-fill(b))[])
  }
  if row == 32 {
    cells.push(bytes(1, fill: l_gray)[F7])
    cells.push(bytes(2, fill: luma(250))[])
  }
  cells
}

#figure(
  frame(
    bytefield(
      bpr: 128,
      rows: 10pt,
      byte-ruler(16),
      ..row-offsets(..range(33).map(r => r * 16)),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[cmd],
      bytes(4, fill: l_orange)[a0 a1 a2 a3],
      bytes(2, fill: block-fill(0))[00 2A],
      bytes(1, fill: block-fill(2))[],
      ..range(1, 33).map(message-row).flatten(),
    ),
    ..block-legend,
  ),
  caption: [The SEND_PATCH message],
)

The 512-byte block starts at message offset `0x0D` and ends at `0x20C`, before `F7`.

== The regions of the patch

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*Block offset*], [*Size*], [*Content*], [*Chapter*]),
    [`0x000`], [2], [Prefix `00 2A`], [@chap-layout],
    [`0x002`], [16], [Patch name, ASCII, space padded], [@chap-layout],
    [`0x012`], [1], [Patch category], [@chap-layout],
    [`0x013`], [1], [Patch genre], [@chap-layout],
    [`0x014`], [13], [Voice block: reserved byte, polyphony, portamento, octave, unison, vibrato, drift, phase, fixed note], [@chap-layout],
    [`0x021`], [30], [Oscillators 1, 2 and 3, 10 bytes each], [@chap-oscillators],
    [`0x03F`], [10], [Mixer, ring modulators, noise, pre-FX and post-FX levels], [@chap-oscillators],
    [`0x049`], [19], [Filter routing, balance, link bits, filters 1 and 2], [@chap-filter-envelopes],
    [`0x05C`], [4], [Pan position, rate, sync and modulation depth], [@chap-filter-envelopes],
    [`0x060`], [1], [Unmapped byte], [@chap-layout],
    [`0x061`], [2], [Animate 1 to 8 bits], [@chap-tweaks],
    [`0x063`], [2], [Envelope trigger bits and Envelope Track Note], [@chap-filter-envelopes],
    [`0x065`], [1], [Unmapped byte], [@chap-layout],
    [`0x066`], [84], [Envelopes 1 to 6, 14 bytes each], [@chap-filter-envelopes],
    [`0x0BA`], [27], [LFO 1, 2 and 3, 9 bytes each], [@chap-lfos],
    [`0x0D5`], [78], [FX routing, 5 slots, EQ, compressors, distortion, delay, reverb, chorus], [@chap-effects],
    [`0x123`], [7], [Gator flags, sync, mode, edge slew, hold, LR delay], [@chap-gator],
    [`0x12A`], [6], [Vocoder switches, balance, width, sibilance, shift and spread], [@chap-vocoder],
    [`0x130`], [10], [Arpeggiator flags, octaves, sync, gate, mode, pattern, swing, length and steps], [@chap-arp],
    [`0x13A`], [7], [Vocoder level, carrier, modulator, resonance, decay, gate threshold and release], [@chap-vocoder],
    [`0x141`], [2], [Chorder on and transpose], [@chap-vocoder],
    [`0x143`], [2], [VocalTune shift and bend], [@chap-vocoder],
    [`0x145`], [101], [Modulation matrix selector and 20 slots of 5 bytes], [@chap-modulation],
    [`0x1AA`], [8], [VocalTune mode, routing, scale, correction, level and vibrato], [@chap-vocoder],
    [`0x1B2`], [2], [Clock BPM, 14-bit pair], [@chap-arp],
    [`0x1B4`], [2], [Unmapped bytes], [@chap-layout],
    [`0x1B6`], [16], [Gator step levels, 2 fields per byte], [@chap-gator],
    [`0x1C6`], [32], [Vocoder spectrum levels 1 to 32], [@chap-vocoder],
    [`0x1E6`], [10], [Chorder count and key 2 to key 10], [@chap-vocoder],
    [`0x1F0`], [16], [8 Tweak slots, select and value], [@chap-tweaks],
  ),
  caption: [The regions of a Single patch],
)

The table covers the 512 bytes of the block. The detailed tables of Part II give the offset and the range of every field; a field that shares its byte with other fields is drawn as a bytefield in its chapter. The *Size* of a field is 1 byte unless the table gives 2 or more.

== Header and voice block

The name is padded with spaces; a `00` byte ends the name, and the bytes after it are not significant.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x02`], [`0x0F`], [16], [Name], [0], [16 ASCII characters],
    [`0x12`], [`0x1F`], [1], [Category], [0], [0 to 14],
    [`0x13`], [`0x20`], [1], [Genre], [0], [0 to 9],
    [`0x14`], [`0x21`], [1], [Unknown (reserved)], [0], [0 to 5 (observed)],
    [`0x15`], [`0x22`], [1], [Polyphony Mode], [0], [0 to 4],
    [`0x16`], [`0x23`], [1], [Portamento Time], [0], [0 to 127],
    [`0x17`], [`0x24`], [1], [Pre-Glide], [-64], [-12 to 12],
    [`0x18`], [`0x25`], [1], [Portamento Mode], [0], [0 to 1],
    [`0x19`], [`0x26`], [1], [Keyboard Octave], [0], [-4 to 4],
    [`0x1A`], [`0x27`], [1], [Unison Voices], [0], [0 to 4],
    [`0x1B`], [`0x28`], [1], [Unison Detune], [0], [0 to 127],
    [`0x1C`], [`0x29`], [1], [Vibrato Rate], [0], [0 to 127],
    [`0x1D`], [`0x2A`], [1], [Vibrato Depth], [0], [0 to 127],
    [`0x1E`], [`0x2B`], [1], [Oscillator Drift], [0], [0 to 127],
    [`0x1F`], [`0x2C`], [1], [Oscillator Phase], [0], [0 to 120],
    [`0x20`], [`0x2D`], [1], [Single Fixed Note], [0], [0 to 127 (0 = off)],
  ),
  caption: [The header and voice block of a Single patch],
)

The *voice-reserved* byte is writable; its role is not established. The *Keyboard Octave* field uses the signed 7-bit form of #cref(<chap-encodings>).

The *category* and the *genre* are metadata: the same values travel in the patch block and in the 33-byte patch metadata message. #cref(<chap-metadata>) gives the metadata message.

== Unmapped bytes

The map leaves 9 bytes without a named parameter. They are block offsets `0x60`, `0x65`, `0xBD`, `0xC6`, `0xCF`, `0x126`, `0x136`, `0x1B4` and `0x1B5`. The 3 bytes inside the LFO blocks (`0xBD`, `0xC6`, `0xCF`) and the byte at `0x126` inside the Gator block complete a regular stride; the 2 bytes at `0x1B4` and `0x1B5` sit between Clock BPM and the Gator step levels. The factory patches keep most of them at `0`. A tool that edits a patch preserves their value when it writes the block back.
