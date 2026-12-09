#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Voice parameters", l: "chap-elements")

Each element carries a tone parameter set and an envelope.

- *Elements A and C* are AWM generators with 1 oscillator.
- *Elements B and D* are FM generators with a modulator `M` and a carrier `C`.

The fields of this chapter travel in a `WPARAM`: group `00` for the voice common, group `02` for the
tone and group `03` for the EG. They also appear in the voice block: #cref(<chap-voice>) gives the
block, and #cref(<chap-hidden>) the fields that a `WPARAM` cannot reach.

#figure(
  frame(
    bytefield(
      bpr: 112,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[26],
      bytes(1, fill: l_green)[gg],
      bytes(1, fill: l_green)[ST],
      bytes(1, fill: l_green)[b],
      bytes(2, fill: l_purple)[F1 F2],
      bytes(2, fill: l_purple)[B1 B2],
      bytes(2, fill: l_red)[V1 V2],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device number]),
    (l_orange, [command]),
    (l_green, [group 02 or 03, subtype, element]),
    (l_purple, [address and sub-address]),
    (l_red, [14-bit value]),
  ),
  caption: [The `WPARAM` frame of an element parameter],
)

A `WPARAM` reaches a field of an element through 4 bytes:

- *`gg`*: group `02` for the tone, `03` for the EG.
- *`ST`*: subtype, which selects the field.
- *`b`*: element, `0` for A, `1` for B, `2` for C and `3` for D.
- *`F1 F2`*: address of the field inside the element.

Some ranges are inverted: `00` is the maximum and `7F` the minimum. The front panel shows 0
to 99; `VOLUME`, `TONE LEVEL`, `LFO RATE` and the envelope levels follow this rule.

== Parameters that reload a group

Two parameters do more than store their own value: they load a group of values into the element and
replace the fields that this group covers.

- *WAVE TYPE*: selecting a wave loads the data of that wave (the operator waveform, frequency and
  detune, and the element LFO, level and EG bytes). On B and D the write rewrites the wave number
  `03B` or `089` and the bytes `048`, `04A`, `04C`, `04E` and `052`–`054`; on A and C it can also
  touch the LFO byte `022`.
- *EG TYPE*: selecting an EG type loads the rates and levels of that envelope. The write rewrites the
  type byte `029` and the bytes `02C`, `02D`, `02F`, `031`–`033` and `036`.

The addresses are those of the packed stream, which a `BULKDMP` carries; #cref(<chap-voice>) gives the
block. A sequence that sets the wave or the EG type and then other fields sends the wave or the type
first, so that the fields written afterwards keep their value. A writer that wants custom values
sets them *AFTER* the wave or the type.

== The effect type <sec-effect>

The effect type is a voice common parameter, not an element parameter: it applies to the whole
voice. It is the byte `001` of the voice block. `BULKDMP` #ident("LM  0012VE") carries 1 voice; `BULKDMP`
#ident("LM  0012VC") carries 64 voices, each with its own effect type. A `WPARAM` sets it with group
`00`, subtype *ST* = `01`, `b` = `00`, `F1 F2` = `00 01`, `B1 B2` = `01 7F`;
#cref(<chap-frames>) gives the generic frame.

#figure(
  frame(
    bytefield(
      bpr: 112,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[26],
      bytes(1, fill: l_green)[00],
      bytes(1, fill: l_green)[01],
      bytes(1, fill: l_green)[00],
      bytes(2, fill: l_purple)[00 01],
      bytes(2, fill: l_purple)[01 7F],
      bytes(2, fill: l_red)[00 vv],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device number]),
    (l_orange, [command]),
    (l_green, [group 00, subtype 01, element 00]),
    (l_purple, [address 00 01, sub-address 01 7F]),
    (l_red, [value 00 vv]),
  ),
  caption: [The `WPARAM` frame of the effect type],
)

The 16 values are in @sec-effect-types.


== The AWM tone

The *Example* column gives a value of the parameter and the 2 bytes `V1 V2` that carry it. A value
above `7F` sets `V1` to a non-zero value, such as `80` → `01 00`; a negative value uses two's
complement on 7 bits, such as `−12` → `00 74`.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, 1fr, 1fr),
    head([*ST*], [*F1*], [*F2*], [*B1*], [*B2*], [*Parameter*], [*Range*], [*Example*]),
    [`00`], [`00`], [`00`], [`01`], [`7F`], [WAVE TYPE], [0–127], [`64` → `00 40`],
    [`01`], [`00`], [`01`], [`01`], [`7F`], [FREQUENCY SHIFT], [−12…+12], [`+12` → `00 0C` \ `−12` → `00 74`],
    [`05`], [`00`], [`02`], [`01`], [`0F`], [AFTER TOUCH SENSITIVITY], [−3…+3], [`+3` = `30` → `00 30` \ `−3` = `50` → `00 50`],
    [`04`], [`00`], [`02`], [`01`], [`70`], [VELOCITY SENSITIVITY], [−5…+5], [`+5` = `05` → `00 05` \ `−5` = `06` → `00 06`],
    [`07`], [`00`], [`03`], [`00`], [`1F`], [LFO TYPE],
      [
        - *`00`*: saw down
        - *`20`*: triangle
        - *`40`*: square
        - *`60`*: sample and hold
        - *`80`*: saw up
      ],
      [`80` → `01 00`],
    [`09`], [`00`], [`03`], [`01`], [`60`], [LFO SPEED], [`00`–`1F`], [`1F` → `00 1F`],
    [`08`], [`00`], [`04`], [`01`], [`7F`], [LFO DELAY], [0–127], [`7F` → `00 7F`],
    [`08`], [`00`], [`05`], [`01`], [`7F`], [LFO RATE], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
    [`07`], [`00`], [`06`], [`01`], [`70`], [LFO AM], [`00`–`0F`], [`0F` → `00 0F`],
    [`07`], [`00`], [`07`], [`01`], [`60`], [LFO PM], [`00`–`1F`], [`1F` → `00 1F`],
    [`03`], [`00`], [`08`], [`01`], [`78`], [PAN], [`00` left … `04` right], [`04` → `00 04`],
    [`02`], [`00`], [`09`], [`01`], [`7F`], [VOLUME], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
  ),
  caption: [The tone parameters of elements A and C],
)

== The AWM EG

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, 1fr, 1fr),
    head([*ST*], [*F1*], [*F2*], [*B1*], [*B2*], [*Parameter*], [*Range*], [*Example*]),
    [`00`], [`00`], [`08`], [`01`], [`0F`], [TYPE],
      [
        - *`00`*: user
        - *`10`*: preset
        - *`20`*: piano
        - *`30`*: guitar
        - *`40`*: pluck
        - *`50`*: brass
        - *`60`*: strings
        - *`70`*: organ
      ],
      [`40` → `00 40`],
    [`07`], [`00`], [`0B`], [`00`], [`0F`], [LEVEL SCALING], [`00` = 1 … `F0` = 16], [`F0` → `01 70`],
    [`08`], [`00`], [`0B`], [`01`], [`78`], [RATE SCALING], [`00` = 1 … `07` = 8], [`07` → `00 07`],
    [`01`], [`00`], [`0C`], [`00`], [`7F`], [DELAY ON/OFF], [`00` off; `80` on], [`80` → `01 00`],
    [`03`], [`00`], [`0C`], [`01`], [`40`], [ATTACK RATE], [0–99], [`40` → `00 40`],
    [`04`], [`00`], [`0D`], [`01`], [`40`], [DECAY1 RATE], [0–99], [`40` → `00 40`],
    [`05`], [`00`], [`0E`], [`01`], [`40`], [DECAY2 RATE], [0–99], [`40` → `00 40`],
    [`06`], [`00`], [`0F`], [`01`], [`40`], [RELEASE RATE], [0–99], [`40` → `00 40`],
    [`02`], [`00`], [`10`], [`01`], [`00`], [INITIAL LEVEL], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
    [`03`], [`00`], [`11`], [`01`], [`00`], [ATTACK LEVEL], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
    [`04`], [`00`], [`12`], [`01`], [`00`], [DECAY1 LEVEL], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
    [`05`], [`00`], [`13`], [`01`], [`00`], [DECAY2 LEVEL], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
  ),
  caption: [The EG parameters of elements A and C],
)

== The FM tone

Some FM fields have no `WPARAM` address. They are famously called *hidden parameters*. They live in
the voice block only; #cref(<chap-hidden>) gives the byte of each field.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, 1fr, 1fr),
    head([*ST*], [*F1*], [*F2*], [*B1*], [*B2*], [*Parameter*], [*Range*], [*Example*]),
    [`00`], [`00`], [`16`], [`01`], [`7F`], [WAVE TYPE], [0–255], [`80` → `01 00`],
    [`01`], [`00`], [`17`], [`01`], [`7F`], [FREQUENCY SHIFT], [−12…+12], [`+12` → `00 0C` \ `−12` → `00 74`],
    [`05`], [`00`], [`18`], [`01`], [`0F`], [AFTER TOUCH SENSITIVITY], [−3…+3], [`+3` = `30` → `00 30` \ `−3` = `50` → `00 50`],
    [`04`], [`00`], [`18`], [`01`], [`70`], [VELOCITY SENSITIVITY], [−5…+5], [`+5` = `05` → `00 05` \ `−5` = `06` → `00 06`],
    [`07`], [`00`], [`19`], [`00`], [`1F`], [LFO TYPE], [Same 5 shapes as A and C], [`80` → `01 00`],
    [`09`], [`00`], [`19`], [`01`], [`60`], [LFO SPEED], [`00`–`1F`], [`1F` → `00 1F`],
    [`08`], [`00`], [`1A`], [`01`], [`7F`], [LFO DELAY], [0–127], [`7F` → `00 7F`],
    [`08`], [`00`], [`1B`], [`01`], [`7F`], [LFO RATE], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
    [`07`], [`00`], [`1C`], [`01`], [`70`], [LFO AM], [`00`–`0F`], [`0F` → `00 0F`],
    [`07`], [`00`], [`1D`], [`01`], [`60`], [LFO PM], [`00`–`1F`], [`1F` → `00 1F`],
    [`03`], [`00`], [`1E`], [`01`], [`78`], [PAN], [`00` left … `04` right], [`04` → `00 04`],
    [`06`], [`00`], [`1F`], [`01`], [`78`], [FEEDBACK], [`00`–`07`], [`03` → `00 03`],
    [`06`], [`00`], [`21`], [`01`], [`7F`], [TONE LEVEL], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
    [`02`], [`00`], [`2D`], [`01`], [`7F`], [VOLUME], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
  ),
  caption: [The tone parameters of elements B and D],
)

The 2 sensitivity parameters use a code rather than a plain value.

- *After touch*: `code = (v mod 8) × 16`, with the positive remainder. `0` gives `00`, `+3` gives `30`,
  `−3` gives `50`.
- *Velocity*: `code = v` for `v` from 0 to +5, and `code = v + 11` for `v` from −5 to −1. `+5` gives
  `05`, `−5` gives `06`.

== The FM EG

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, 1fr, 1fr),
    head([*ST*], [*F1*], [*F2*], [*B1*], [*B2*], [*Parameter*], [*Range*], [*Example*]),
    [`00`], [`00`], [`1E`], [`01`], [`0F`], [TYPE], [Same 8 types as A and C], [`40` → `00 40`],
    [`07`], [`00`], [`2F`], [`00`], [`0F`], [LEVEL SCALING], [`00` = 1 … `F0` = 16], [`F0` → `01 70`],
    [`08`], [`00`], [`2F`], [`01`], [`78`], [RATE SCALING], [`00` = 1 … `07` = 8], [`07` → `00 07`],
    [`01`], [`00`], [`30`], [`00`], [`7F`], [DELAY ON/OFF], [`00` off; `80` on], [`80` → `01 00`],
    [`03`], [`00`], [`30`], [`01`], [`40`], [ATTACK RATE], [0–99], [`40` → `00 40`],
    [`04`], [`00`], [`31`], [`01`], [`40`], [DECAY1 RATE], [0–99], [`40` → `00 40`],
    [`05`], [`00`], [`32`], [`01`], [`40`], [DECAY2 RATE], [0–99], [`40` → `00 40`],
    [`06`], [`00`], [`33`], [`01`], [`40`], [RELEASE RATE], [0–99], [`40` → `00 40`],
    [`02`], [`00`], [`34`], [`01`], [`00`], [INITIAL LEVEL], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
    [`03`], [`00`], [`35`], [`01`], [`00`], [ATTACK LEVEL], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
    [`04`], [`00`], [`36`], [`01`], [`00`], [DECAY1 LEVEL], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
    [`05`], [`00`], [`37`], [`01`], [`00`], [DECAY2 LEVEL], [0–99 (inverted scale)], [`99` → `00 00` \ `0` → `00 7F`],
  ),
  caption: [The EG parameters of elements B and D],
)

The level scales count the segments of the envelope: `1` for the initial level and `16` for the
release. The rate scale multiplies the speed of the segment.

`DELAY ON/OFF` is a 14-bit value, not a byte: `80` is sent as `V1 = 1` and `V2 = 0`. On elements B
and D the same parameter writes the delay byte of the modulator and of the carrier, `04F` and `05F`
of the packed stream.

#caveat[
  The EG type stored in the bulk image combines the envelope type and the pan of the element in 1
  byte: bits 4 to 6 carry the type and bits 0 to 2 the pan. #cref(<chap-hidden>) gives the encoding.
]
