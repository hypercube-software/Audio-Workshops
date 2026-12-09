#import "../common/settings.typ": *
#import "lib.typ": *

// Colours of the functional groups of the Single patch. Each group has its own
// light tint; the legend above the region table gives the names. The tints are
// deliberately distinct so that 2 adjacent groups never read as one block.
#let region-colours = (
  identity: blue.lighten(58%),
  voice: green.lighten(58%),
  oscillator: orange.lighten(58%),
  mixer: yellow.lighten(52%),
  filter: purple.lighten(58%),
  envelope: red.lighten(75%),
  lfo: aqua.lighten(65%),
  effects: teal.lighten(55%),
  arp: fuchsia.lighten(50%),
  animate: lime.lighten(70%),
  modulation: olive.lighten(58%),
  patch: navy.lighten(80%),
  multi: gray.lighten(72%),
  reserved: luma(242),
)

#let region-items = (
  (region-colours.identity, [Identification]),
  (region-colours.voice, [Voice]),
  (region-colours.oscillator, [Oscillators]),
  (region-colours.mixer, [Mixer]),
  (region-colours.filter, [Filter]),
  (region-colours.envelope, [Envelopes]),
  (region-colours.lfo, [LFOs]),
  (region-colours.effects, [Effects]),
  (region-colours.arp, [Arpeggiator]),
  (region-colours.animate, [Animate]),
  (region-colours.modulation, [Modulation]),
  (region-colours.patch, [Patch parameters]),
  (region-colours.multi, [Multi fields]),
  (region-colours.reserved, [Reserved]),
)

#let region-legend = block(
  width: 100%,
  above: 6pt,
  below: 3pt,
  grid(
    columns: (1fr, 1fr, 1fr),
    column-gutter: 8pt,
    row-gutter: 4pt,
    ..region-items.map(item => box[
      #box(fill: item.at(0), width: 7pt, height: 7pt, radius: 1pt)
      #text(size: 8pt, item.at(1))
    ]),
  ),
)

// One key per body row of the region table, in order.
#let region-rows = (
  "identity", "identity", "identity", "identity", "identity",
  "voice",
  "oscillator", "oscillator",
  "mixer",
  "filter",
  "voice",
  "envelope",
  "lfo",
  "effects",
  "arp", "arp", "animate",
  "modulation",
  "lfo",
  "patch",
  "lfo",
  "envelope",
  "arp", "animate", "lfo",
  "multi", "multi", "multi",
  "reserved",
)

#part("The single patch")

#chapter("Patch layout", l: "chap-layout")

A Single patch is a block of 510 bytes. It contains the name, the voice settings, the 3 oscillators, the mixer, the
filter, the 3 envelopes, the 4 LFOs, the effects, the arpeggiator and the 2 modulation matrices. The block is sent in a
527-byte message; #cref(<chap-frames>) gives the message layout.

The offsets of this chapter are relative to the start of the patch block. To find a field in a complete message, add
`0x10` to its offset. To find it in the 512-byte internal record of the receiver, add 2: the record starts with the 2
filler bytes of the message.

== The regions of the patch

#region-legend

#figure(
  ptable(
    fill: (x, y) => if y == 0 { luma(230) } else { region-colours.at(region-rows.at(y - 1), default: none) },
    columns: (auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Content*], [*Chapter*]),
    [`0x000`], [16], [Patch name, ASCII], [@chap-layout],
    [`0x010`], [1], [Patch category], [@chap-layout],
    [`0x011`], [1], [Patch genre, unused], [@chap-layout],
    [`0x012`], [1], [Patch version], [@chap-layout],
    [`0x013`], [13], [Reserved], [@chap-layout],
    [`0x020`], [9], [Voice settings: mode, unison, glide, keyboard octave], [@chap-layout],
    [`0x029`], [5], [Oscillator common settings], [@chap-layout],
    [`0x02E`], [63], [Oscillators 1, 2 and 3, 21 bytes each], [@chap-oscillators],
    [`0x06D`], [14], [Mixer], [@chap-oscillators],
    [`0x07B`], [17], [Filter], [@chap-filter-envelopes],
    [`0x08C`], [4], [Voice pan and spread mode], [@chap-filter-envelopes],
    [`0x090`], [25], [Amp envelope, Mod envelope 1, Mod envelope 2], [@chap-filter-envelopes],
    [`0x0A9`], [28], [LFO 1 and LFO 2], [@chap-lfos],
    [`0x0C5`], [38], [Distortion, delay, reverb and chorus], [@chap-effects],
    [`0x0EB`], [2], [Clock], [@chap-arp],
    [`0x0ED`], [10], [Arpeggiator], [@chap-arp],
    [`0x0F7`], [2], [Animate holds], [@chap-animate],
    [`0x0F9`], [97], [Mod matrix selector, 16 mod slots, 4 FX mod slots, reserved slots], [@chap-modulation],
    [`0x15A`], [6], [LFO 3 and LFO 4 waveform and rate], [@chap-lfos],
    [`0x160`], [18], [Tuning table, dual filter, audio input, FM oscillators], [@chap-patch-params],
    [`0x172`], [3], [LFO 3/4 select and sync], [@chap-lfos],
    [`0x175`], [6], [Envelope loop and delay], [@chap-filter-envelopes],
    [`0x17B`], [1], [Arp chance], [@chap-arp],
    [`0x17C`], [4], [Animate envelopes], [@chap-animate],
    [`0x180`], [6], [LFO 3/4 phase, slew and fade], [@chap-lfos],
    [`0x186`], [5], [Multi-mode part fields, FW 2.1+], [@chap-layout],
    [`0x18B`], [16], [Multi patch name, unused in a Single patch], [#cref(<chap-multi>)],
    [`0x19B`], [5], [Multi mode bytes, unused in a Single patch], [#cref(<chap-multi>)],
    [`0x1A0`], [94], [Reserved], [@chap-layout],
  ),
  caption: [The regions of a Single patch],
)

The regions overlap at the boundaries of the natural groups: the voice settings end at `0x28`, the oscillator common
settings start at `0x29`. The detailed tables of this part give the exact offset and size of every field.

== Name, category and version

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x000`], [16], [Patch name], [spaces], [16 ASCII characters, padded with spaces],
    [`0x010`], [1], [Patch category], [`00`], [`00` to `0E`; see @sec-categories],
    [`0x011`], [1], [Patch genre], [`00`], [`00` to `09`; kept for compatibility with other Novation instruments],
    [`0x012`], [1], [Patch version], [`01`], [`00` for a firmware 1.x patch, `01` for a firmware 2.x patch],
    [`0x013`], [13], [Reserved], [`00`], [Reserved, filled with zero],
  ),
  caption: [The name and the identification fields],
)

The category is a display label, independent of the sound and of the engine's patch selection. The genre is kept for
compatibility with the patch format of other Novation instruments.

The patch version is a format marker, independent of the running firmware. A patch written by firmware 2.x has `01` at
`0x12`; a tool that writes an old patch keeps `00`.

== Voice settings

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x020`], [1], [Voice mode], [`03`],
      [`00` Mono, `01` Mono LG, `02` Mono 2, `03` Poly, `04` Poly 2],
    [`0x021`], [1], [Voice unison], [`00`],
      [`00` to `04`; selects the number of unison voices, see the note below],
    [`0x022`], [1], [Unison detune], [`19`], [`00` to `7F`; the amount of detuning between the unison voices],
    [`0x023`], [1], [Unison spread], [`00`], [`00` to `7F`; how far the unison voices are spread in the stereo image],
    [`0x024`], [1], [Keyboard octave], [`40`], [`3D` to `43`; −3 to +3 octaves, `40` is 0],
    [`0x025`], [1], [Glide time], [`3C`], [`00` to `7F`; the glide time],
    [`0x026`], [1], [Pre-glide], [`40`], [`34` to `4C`; −12 to +12 semitones, `40` is 0],
    [`0x027`], [1], [Glide on], [`00`], [`00` off, `01` on],
    [`0x028`], [1], [Unknown], [`00`], [Unknown],
  ),
  caption: [The voice settings],
)

The voice mode selects how the 2 parts share the voices. *Mono* plays one note at a time. *Mono LG* and *Mono 2* are
the 2 monophonic variants of the instrument. *Poly* and *Poly 2* are the 2 polyphonic variants. The suffix is the
retrigger and voice-allocation behaviour described by the owner's manual.

The 5 stored values of the unison field select the voice count shown as 0, 1, 2, 3, 4 or 8 voices. A value of `00` is
off.

== Oscillator common settings

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x029`], [1], [Oscillator diverge], [`00`], [`00` to `7F`; the amount of divergence between the oscillators],
    [`0x02A`], [1], [Oscillator drift], [`00`], [`00` to `7F`; the amount of random drift],
    [`0x02B`], [1], [Noise low-pass], [`7F`], [`00` to `7F`; the cutoff of the noise filter, low-pass side],
    [`0x02C`], [1], [Noise high-pass], [`00`], [`00` to `7F`; the cutoff of the noise filter, high-pass side],
    [`0x02D`], [1], [Oscillator key sync], [`00`], [`00` off, `01` on; the oscillators restart at each note],
  ),
  caption: [The oscillator common settings],
)

The 2 noise filters shape the noise source that the mixer can add to the oscillators. The key sync field applies to the
3 oscillators together. #cref(<chap-oscillators>) describes the oscillators themselves.

== Multi-mode fields <sec-multi-fields>

The 5 bytes at `0x186` to `0x18A` are part of the Single patch block. They hold the part fields that the Multi patch
reads: Type, Output, Octave, Level and Split point.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x186`], [1], [Type], [`00`], [`00` to `02`],
    [`0x187`], [1], [Output], [`00`], [`00` to `01`],
    [`0x188`], [1], [Octave], [`00`], [`00` to `7F`],
    [`0x189`], [1], [Level], [`00`], [`00` to `7F`],
    [`0x18A`], [1], [Split point], [`00`], [`00` to `7F`],
  ),
  caption: [The Multi-mode fields of a Single patch],
)

These fields were introduced with firmware 2.1. #cref(<chap-remote>) lists the 5 controllers that reach them.

== Reserved bytes <sec-reserved>

The 94 bytes at `0x1A0` to `0x1FD` are reserved and filled with zero. They complete the 510-byte block.
