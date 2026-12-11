#import "../common/settings.typ": *
#import "lib.typ": *

#part("Voice mode")

#chapter("The voice block", l: "chap-voice")

A voice is the sound of 1 part. The `BULKDMP` #ident("LM  0012VE") carries it as 587 bytes.
The message is `F0 43 0n 7E 04 55 LM  0012VE <587 bytes> ck F7`.

The block also carries the hidden parameters, those with no `WPARAM` address: the tables mark them
■, and #cref(<chap-hidden>) gives their layout and their values.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*BULKDMP*], [*Content*], [*Data (N bytes)*], [*Payload size (10 + N)*]),
    [#ident("LM  0012VE")], [1 voice], [587 bytes], [597, sent as `04 55`],
    [#ident("LM  0012VC")], [64 voices in 16 sub-blocks], [2348 bytes per sub-block], [2358, sent as `12 36`, then 2348, sent as `12 2C`],
  ),
  caption: [The 2 voice dumps],
)

The payload size counts the 10-byte name (the identifier) and the data: `hh ll = 10 + N`. The
column *Data (N bytes)* gives `N` alone.

#figure(
  frame(
    bytefield(
      bpr: 160,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12], 152, [13],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[hh ll],
      bytes(10, fill: l_yellow)[#ident("LM  0012VE")],
      bytes(2, fill: l_payload)[data…],
      bytes(1, fill: l_purple)[ck],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device number]),
    (l_orange, [command]),
    (l_green, [payload size, 10 + N]),
    (l_yellow, [10-byte name]),
    (l_payload, [data, N bytes]),
    (l_purple, [checksum]),
  ),
  caption: [The payload size of a voice dump],
)

== The packed stream

The stream of a voice is a header, 4 element blocks and a footer. Elements A and C share 1
structure; B and D share the other.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Address*], [*Size*], [*Block*], [*Structure*]),
    [`000`], [`29`], [Header], [Voice common],
    [`01D`], [`27`], [Element A], [AWM],
    [`038`], [`2`], [Reserved], [],
    [`03A`], [`47`], [Element B], [FM],
    [`069`], [`2`], [Reserved], [],
    [`06B`], [`27`], [Element C], [AWM, same as A],
    [`086`], [`2`], [Reserved], [],
    [`088`], [`47`], [Element D], [FM, same as B],
    [`0B7`], [`2`], [Reserved], [],
    [`0B9`], [`402`], [Footer], [Speeds and the 50 steps],
  ),
  caption: [The 3 parts of the packed stream of a voice],
)

=== The header

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Address*], [*Size*], [*Field*], [*Description*]),
    [`000`], [`1`], [DRM 2/4], [Voice configuration: 2 or 4 elements],
    [`001`], [`1`], [EFFECT TYPE], [Effect type of the voice, @sec-effect-types],
    [`002`], [`1`], [EFFECT BALANCE], [Dry and effect balance],
    [`003`], [`9`], [Reserved], [],
    [`00C`], [`8`], [NAME 1–8], [8 ASCII characters of the voice name],
    [`014`], [`1`], [PITCH BEND R], [Pitch bend range],
    [`015`], [`1`], [AFTER TOUCH / PITCH WHEEL: LEV, PM, AM, TYP], [After touch and pitch wheel amounts],
    [`016`], [`2`], [AFTER PITCH], [After touch applied to the pitch],
    [`018`], [`1`], [EG DELAY RATE], [Delay before the common envelope starts],
    [`019`], [`2`], [COMMON ENV. ATTACK], [Attack rate of the common envelope],
    [`01B`], [`2`], [COMMON ENV. RELEASE], [Release rate of the common envelope],
  ),
  caption: [The header of the packed stream],
)

=== The AWM elements

The structure applies to elements A and C. An offset is relative to the base of the element: `01D`
for A and `06B` for C; the address of a field is the base plus its offset.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    fill: (x, y) => {
      if y == 0 { luma(230) } else {
        let base = if y <= 9 { l_blue } else { l_orange }
        if x == 2 { base.lighten(35%) } else { base.lighten(80%) }
      }
    },
    head([*Offset*], [*Size*], [*Part*], [*Field*], [*Description*]),
    [`+00`], [`1`], [Element], [WAVE NO.], [Number of the wave played by the element],
    [`+01`], [`2`], [Element], [FREQUENCY SHIFT], [Pitch offset applied to the element],
    [`+03`], [`1`], [Element], [AFTER SNS / VELOCITY TYP], [After touch response and velocity curve],
    [`+04`], [`2`], [Element], [LFO TYP / LFO SPEED], [LFO shape and rate],
    [`+06`], [`2`], [Element], [LFO DELAY TIME], [Delay before the LFO starts],
    [`+08`], [`2`], [Element], [LFO DELAY RATE], [Fade-in rate of the LFO after the delay],
    [`+0A`], [`1`], [Element], [AM DEPTH■], [Tremolo depth of the LFO],
    [`+0B`], [`1`], [Element], [PM DEPTH■], [Vibrato depth of the LFO],
    [`+0C`], [`1`], [Element], [EG TYPE / PAN], [Envelope preset and stereo position],
    [`+0D`], [`1`], [Oscillator], [VOLUME], [Output level of the oscillator],
    [`+0E`], [`1`], [Oscillator], [DT2 / DT1■], [Coarse and fine detune],
    [`+0F`], [`2`], [Oscillator], [L/R SCALING / RATE SCALING], [Level and rate variation across the keyboard],
    [`+11`], [`1`], [Oscillator], [DLAY], [Delay before the envelope starts],
    [`+12`], [`1`], [Oscillator], [EG AR], [Attack rate],
    [`+13`], [`2`], [Oscillator], [EG D1R■], [Decay 1 rate and the maximum phase],
    [`+15`], [`1`], [Oscillator], [EG D2R], [Decay 2 rate],
    [`+16`], [`1`], [Oscillator], [EG RR], [Release rate],
    [`+17`], [`1`], [Oscillator], [EG IL], [Initial level],
    [`+18`], [`1`], [Oscillator], [EG AL], [Attack level],
    [`+19`], [`1`], [Oscillator], [EG D1L], [Decay 1 level],
    [`+1A`], [`1`], [Oscillator], [EG D2L], [Decay 2 level],
  ),
  caption: [The structure of the AWM elements A and C],
)

=== The FM elements

The structure applies to elements B and D. An offset is relative to the base of the element: `03A`
for B and `088` for D; the address of a field is the base plus its offset.

The 2 operators of an FM element follow its common fields: the modulator, written `M` in the other
tables, then the carrier, written `C`. The 2 words name operators inside the element, not elements
of the voice.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    fill: (x, y) => {
      if y == 0 { luma(230) } else {
        let base = if y <= 10 { l_blue } else if y <= 24 { l_orange } else { l_green }
        if x == 2 { base.lighten(35%) } else { base.lighten(80%) }
      }
    },
    head([*Offset*], [*Size*], [*Part*], [*Field*], [*Description*]),
    [`+00`], [`2`], [Element], [WAVE NO.], [Number of the wave played by the element],
    [`+02`], [`2`], [Element], [FREQUENCY SHIFT], [Pitch offset applied to the element],
    [`+04`], [`1`], [Element], [AFTER SNS / VELOCITY TYP], [After touch response and velocity curve],
    [`+05`], [`2`], [Element], [LFO TYP / LFO SPEED], [LFO shape and rate],
    [`+07`], [`2`], [Element], [LFO DELAY TIME], [Delay before the LFO starts],
    [`+09`], [`2`], [Element], [LFO DELAY RATE], [Fade-in rate of the LFO after the delay],
    [`+0B`], [`1`], [Element], [AM DEPTH■], [Tremolo depth of the LFO],
    [`+0C`], [`1`], [Element], [PM DEPTH■], [Vibrato depth of the LFO],
    [`+0D`], [`1`], [Element], [EG TYPE / PAN], [Envelope preset and stereo position],
    [`+0E`], [`1`], [Element], [CONNECT / FEEDBACK■], [Algorithm (series or parallel) and feedback amount],
    [`+0F`], [`1`], [Modulator], [FIXED■], [Fixed-frequency flag of the modulator],
    [`+10`], [`1`], [Modulator], [WAVE / FREQUENCY■], [Waveform and frequency of the modulator],
    [`+11`], [`1`], [Modulator], [TONE LEVEL], [Output level of the modulator, its modulation index],
    [`+12`], [`1`], [Modulator], [DT2 / DT1■], [Coarse and fine detune],
    [`+13`], [`2`], [Modulator], [L.SCALING / RATE SCALING■], [Level and rate variation across the keyboard],
    [`+15`], [`1`], [Modulator], [DY], [Delay before the modulator envelope starts],
    [`+16`], [`1`], [Modulator], [EG AR], [Attack rate],
    [`+17`], [`2`], [Modulator], [EG D1R■], [Decay 1 rate and the maximum phase],
    [`+19`], [`1`], [Modulator], [EG D2R], [Decay 2 rate],
    [`+1A`], [`1`], [Modulator], [EG RR], [Release rate],
    [`+1B`], [`1`], [Modulator], [EG IL], [Initial level],
    [`+1C`], [`1`], [Modulator], [EG AL], [Attack level],
    [`+1D`], [`1`], [Modulator], [EG D1L], [Decay 1 level],
    [`+1E`], [`1`], [Modulator], [EG D2L], [Decay 2 level],
    [`+1F`], [`1`], [Carrier], [FIXED■], [Fixed-frequency flag of the carrier],
    [`+20`], [`1`], [Carrier], [WAVE / FREQUENCY■], [Waveform and frequency of the carrier],
    [`+21`], [`1`], [Carrier], [VOLUME], [Output level of the carrier],
    [`+22`], [`1`], [Carrier], [DT2 / DT1■], [Coarse and fine detune],
    [`+23`], [`2`], [Carrier], [L.SCALING / RATE SCALING■], [Level and rate variation across the keyboard],
    [`+25`], [`1`], [Carrier], [DY], [Delay before the carrier envelope starts],
    [`+26`], [`1`], [Carrier], [EG AR], [Attack rate],
    [`+27`], [`2`], [Carrier], [EG D1R■], [Decay 1 rate and the maximum phase],
    [`+29`], [`1`], [Carrier], [EG D2R], [Decay 2 rate],
    [`+2A`], [`1`], [Carrier], [EG RR], [Release rate],
    [`+2B`], [`1`], [Carrier], [EG IL], [Initial level],
    [`+2C`], [`1`], [Carrier], [EG AL], [Attack level],
    [`+2D`], [`1`], [Carrier], [EG D1L], [Decay 1 level],
    [`+2E`], [`1`], [Carrier], [EG D2L], [Decay 2 level],
  ),
  caption: [The structure of the FM elements B and D],
)

=== The footer

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Address*], [*Size*], [*Field*], [*Description*]),
    [`0B9`], [`1`], [LEVEL SPEED], [Speed at which the LEVEL trajectory is played],
    [`0BA`], [`1`], [DETUNE SPEED], [Speed at which the DETUNE trajectory is played],
    [`0BB`], [`200`], [LEVEL steps 1–50], [50 steps of 4 bytes: time, X and Y position],
    [`183`], [`200`], [DETUNE steps 1–50], [50 steps of 4 bytes: time, X and Y position],
  ),
  caption: [The footer of the packed stream],
)

Each step takes 4 bytes: the time on 2 bytes, then the X and the Y position on 1 byte each.

A field of size 2 can exceed `7F` and travels in the 2-byte form of #cref(<chap-frames>). The split
is fixed by position, independent of the value, so a voice is always 587 bytes in the stream.

== The 64-voice block

The `BULKDMP` #ident("LM  0012VC") carries the whole user memory in 1 message: 64 voices in 16 sub-blocks of
4 voices.
A voice takes 587 bytes, so a sub-block carries 4 × 587 = 2348 data bytes.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Sub-block*], [*Identifier*], [*Voices*], [*Data (N bytes)*], [*Payload size (10 + N)*]),
    [`1`], [#ident("LM  0012VC")], [4], [2348], [2358],
    [`2` to `16`], [none], [4], [2348], [2348],
  ),
  caption: [The 16 sub-blocks of a `BULKDMP` #ident("LM  0012VC")],
)

The first sub-block adds the 10 identifier bytes to its 2348 data bytes, which gives 2358; the 15
following sub-blocks carry the data alone and keep 2348. The first sub-block carries 4 voices and
each of the 15 others 4 voices: 4 + 15 × 4 = 64 voices in all.

Each sub-block ends with 1 checksum, outside the payload size. The message ends with 1 `F7` after the
last checksum.

== The Hidden Parameters <chap-hidden>

The hidden parameters are the fields of the voice block that the protocol gives no `WPARAM` address: they are simply
inaccessible with a `WPARAM`. The voice block carries them, so a `BULKDMP` is the only way to read and
write them.

- The algorithm (`CONNECT` in the packed stream).
- The waveform and the frequency of each operator.
- The 2 detunes of each operator.
- The envelope scalings.
- The maximum point of the envelope.
- The LFO switches.

#block(
  inset: (left: 10pt),
  stroke: (left: 2pt + luma(160)),
)[
  _I don't understand why people call those parameters hidden, because the manual defines them. The
  manual has errors, though: some of its field positions are wrong, and this guide follows the
  instrument._
]

#caveat[
  The parameters of this section take a write through a `BULKDMP` #ident("LM  0012VE"), #ident("LM  0012VC") or
  #ident("PK  2203AE"). Their internal
  offsets fall outside the address ranges of groups `02` and `03`, so a `WPARAM` addressed there is
  ignored.
]

=== The encoding of an operator

Each operator has the same structure. Its frequency byte carries the fixed-frequency mode, the
waveform and the frequency:

#figure(
  block[
    #set text(size: 8.5pt)
    #grid(
      columns: (auto, auto),
      column-gutter: 1em,
      row-gutter: 0.5em,
      align: (right + horizon, left + horizon),
      [*Internal 03A*],
      bytefield(
        bpr: 8,
        bit-ruler(1),
        bits(1, fill: l_orange)[fixed],
        bits(3, fill: l_blue)[waveform],
        bits(4, fill: l_purple)[frequency],
      ),
      [*Stream 049 04A*],
      bytefield(
        bpr: 16,
        bit-ruler(2),
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_orange)[fixed],
        bits(1, fill: l_gray)[0],
        bits(3, fill: l_blue)[waveform],
        bits(4, fill: l_purple)[frequency],
      ),
    )
    #frame-legend((l_orange, [fixed frequency]), (l_blue, [waveform]), (l_purple, [frequency]), (l_gray, [fixed 0]))
  ],
  caption: [The operator byte and its 2 MIDI bytes],
)

The `fixed` flag gives the 4 frequency bits 2 meanings:

- *`fixed` on*: the bits set a frequency of their own; the operator no longer follows the note, so it
  sounds the same across the keyboard.
- *`fixed` off*: the bits are the frequency multiple of the note; the operator follows the keyboard.

Some sources call the *frequency ratio* the *harmonic*; this guide uses *frequency*.

The level of an operator is inverted: the value stored is `127 − level`. A level of 127 is stored as
`00`, and a level of 0 as `7F`.

The detune byte of an operator carries 2 fields:

#figure(
  frame(
    bytefield(
      bpr: 8,
        bit-ruler(1),
      bits(1, fill: l_gray)[0],
      bits(3, fill: l_orange)[DT2],
      bits(4, fill: l_purple)[DT1],
    ),
    (l_orange, [detune 2, 0–7]),
    (l_purple, [detune 1, 0–15]),
    (l_gray, [fixed 0]),
  ),
  caption: [The detune byte],
)

=== The FM fields

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    fill: (x, y) => {
      if y == 0 { luma(230) } else if y == 1 { l_orange } else if y <= 7 { l_orange.lighten(80%) } else if y == 8 { l_green } else if y <= 14 { l_green.lighten(80%) } else if y == 15 { l_blue } else { l_blue.lighten(80%) }
    },
    head([*Parameter*], [*Values*], [*SY22 #ident("PK  2203AE")*], [*Native #ident("LM  0012VE")*], [*Internal image*]),
    table.cell(colspan: 5)[*Modulator*],
    [Fixed frequency], [`0` off; `1` on], [`03F` bit 0], [`049` bit 0], [`03A` bit 7],
    [Waveform], [`0`–`7`], [`040` bits 4–6], [`04A` bits 4–6], [`03A` bits 4–6],
    [Frequency], [`0`–`15`], [`040` bits 0–3], [`04A` bits 0–3], [`03A` bits 0–3],
    [Level], [`0`–`127`], [`041` = `127 − level`], [`04B` = `127 − level`], [`03B`],
    [Detune 2 / temperament], [`0`–`7`], [`042` bits 4–6], [`04C` bits 4–6], [`03C` bits 4–6],
    [Detune 1], [`0`–`15`], [`042` bits 0–3], [`04C` bits 0–3], [`03C` bits 0–3],
    table.cell(colspan: 5)[*Carrier*],
    [Fixed frequency], [`0` off; `1` on], [`04F` bit 0], [`059` bit 0], [`046` bit 7],
    [Waveform], [`0`–`7`], [`050` bits 4–6], [`05A` bits 4–6], [`046` bits 4–6],
    [Frequency], [`0`–`15`], [`050` bits 0–3], [`05A` bits 0–3], [`046` bits 0–3],
    [Level], [`0`–`127`], [`051` = `127 − level`], [`05B` = `127 − level`], [`047`],
    [Detune 2 / temperament], [`0`–`7`], [`052` bits 4–6], [`05C` bits 4–6], [`048` bits 4–6],
    [Detune 1], [`0`–`15`], [`052` bits 0–3], [`05C` bits 0–3], [`048` bits 0–3],
    table.cell(colspan: 5)[*Element, common to the modulator and the carrier*],
    [Pan], [`0` left . `4` right], [`03D` = `4 − pan`], [`047` = `pan`], [`038` = `pan`],
    [Algorithm], [`0` series; `1` parallel], [`03E` bits 4–6], [`048` bits 4–6], [`039` bits 4–6],
    [Feedback], [`0`–`7`], [`03E` bits 0–2], [`048` bits 0–2], [`039` bits 0–2],
    [Modulator: Level / rate scaling], [`LS` `0`–`15`; `RS` `0`–`7`], [`043`–`044`], [`04D`–`04E`], [`03D`],
    [Carrier: Level / rate scaling], [`LS` `0`–`15`; `RS` `0`–`7`], [`053`–`054`], [`05D`–`05E`], [`049`],
    [AM to carrier], [`0` off; `1` on], [`03B` bit 5], [`045` bit 5], [`036` bit 5],
    [AM to modulator], [`0` off; `1` on], [`03B` bit 4], [`045` bit 4], [`036` bit 4],
    [PM to carrier], [`0` off; `1` on], [`03C` bit 6], [`046` bit 6], [`037` bit 6],
    [PM to modulator], [`0` off; `1` on], [`03C` bit 5], [`046` bit 5], [`037` bit 5],
  ),
  caption: [The mapping of the FM fields],
)

The positions above are those of element B. The same structure applies to elements A, C and D, with
the offset of the last section; A and C carry the single-oscillator fields.

`LS` is the level scaling: bits 7 to 4 of the byte, 0 to 15. `RS` is the rate scaling: bits 2 to 0,
0 to 7. The 2 values share the byte and stay distinct.

#figure(
  block[
    #set text(size: 8.5pt)
    #grid(
      columns: (auto, auto),
      column-gutter: 1em,
      row-gutter: 0.5em,
      align: (right + horizon, left + horizon),
      [*Internal 03D*],
      bytefield(
        bpr: 8,
        bit-ruler(1),
        bits(1, fill: l_blue)[LS3],
        bits(1, fill: l_blue)[LS2],
        bits(1, fill: l_blue)[LS1],
        bits(1, fill: l_blue)[LS0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_purple)[RS2],
        bits(1, fill: l_purple)[RS1],
        bits(1, fill: l_purple)[RS0],
      ),
      [*Stream 04D 04E*],
      bytefield(
        bpr: 16,
        bit-ruler(2),
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_blue)[LS3],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_blue)[LS2],
        bits(1, fill: l_blue)[LS1],
        bits(1, fill: l_blue)[LS0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_purple)[RS2],
        bits(1, fill: l_purple)[RS1],
        bits(1, fill: l_purple)[RS0],
      ),
    )
    #frame-legend((l_blue, [level scaling]), (l_purple, [rate scaling]), (l_gray, [fixed 0]))
  ],
  caption: [The scaling byte and its 2 MIDI bytes],
)

=== The CONNECT / FEEDBACK byte

The byte sits at `039` in the internal image, `048` in the native stream and `03E` in the SY22
stream. It carries the algorithm of the element and its feedback:

#figure(
  frame(
    bytefield(
      bpr: 8,
        bit-ruler(1),
      bits(1, fill: l_gray)[0],
      bits(3, fill: l_orange)[algorithm],
      bits(1, fill: l_gray)[0],
      bits(3, fill: l_blue)[feedback],
    ),
    (l_orange, [algorithm, 0 series or 1 parallel]),
    (l_blue, [feedback, 0–7]),
    (l_gray, [fixed 0]),
  ),
  caption: [The CONNECT / FEEDBACK byte],
)

=== The envelope maximum

The `EG D1R` field of each element also carries the maximum point of its envelope: the *phase* whose
level is the strongest.

#figure(
  block[
    #set text(size: 8.5pt)
    #grid(
      columns: (auto, auto),
      column-gutter: 1em,
      row-gutter: 0.5em,
      align: (right + horizon, left + horizon),
      [*Internal 03F*],
      bytefield(
        bpr: 8,
        bit-ruler(1),
        bits(2, fill: l_orange)[phase],
        bits(6, fill: l_blue)[63 − D1R],
      ),
      [*Stream 051 052*],
      bytefield(
        bpr: 16,
        bit-ruler(2),
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_orange)[phase],
        bits(1, fill: l_gray)[0],
        bits(1, fill: l_orange)[phase],
        bits(6, fill: l_blue)[63 − D1R],
      ),
    )
    #frame-legend((l_orange, [maximum phase]), (l_blue, [delay rate, 63 − D1R]), (l_gray, [fixed 0]))
  ],
  caption: [The EG D1R field and its 2 MIDI bytes],
)

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Code*], [*Phase at the maximum*]),
    [`0`], [Initial],
    [`1`], [Attack],
    [`2`], [Decay 1],
    [`3`], [Decay 2],
  ),
  caption: [The envelope maximum],
)

The code follows from the 4 levels: bit 7 is set when the maximum is Decay 1 or Decay 2, and bit 6
when it is Attack or Decay 2.

#caveat[
  The code of the maximum point derives from the 4 envelope levels. A raw bulk write that sets it to
  a phase which contradicts the levels can silence the voice, so a writer recomputes it after every
  change of a level.
]

The maximum of the modulator of element B sits at `047`–`048` in the SY22 stream, `051`–`052` in the
native stream and `03F` in the internal image. The maximum of its carrier sits at `057`–`058`,
`061`–`062` and `04B`. The same scheme applies to A, C and D.

=== The envelope type

The `EG TYPE / PAN` byte of an element carries the envelope type and the pan.

#figure(
  frame(
    bytefield(
      bpr: 8,
        bit-ruler(1),
      bits(1, fill: l_gray)[0],
      bits(3, fill: l_orange)[type],
      bits(1, fill: l_gray)[0],
      bits(3, fill: l_blue)[pan],
    ),
    (l_orange, [envelope type]),
    (l_blue, [pan]),
    (l_gray, [fixed 0]),
  ),
  caption: [The EG TYPE / PAN byte],
)

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Value*], [*EG type*]),
    [`0`], [User],
    [`1`], [Preset],
    [`2`], [Piano],
    [`3`], [Guitar],
    [`4`], [Pluck],
    [`5`], [Brass],
    [`6`], [Strings],
    [`7`], [Organ],
  ),
  caption: [The 8 envelope types],
)

This field is the same as the `TYPE` parameter of group `03`, subtype *ST* = `00`, at address `08` for A and
C and `1E` for B and D, with a value of type × 16.

The byte sits at `021` in the SY22 stream, `029` in the native stream and `022` in the internal image
for element A; at `03D`, `047` and `038` for B; at `06B`, `077` and `05C` for C; and at `087`, `095`
and `072` for D.

=== The 4 element offsets

The #ident("PK  2203AE") to #ident("LM  0012VE") change follows a constant offset per element, which grows by 2 from
one element to the next.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Element*], [*Offset*], [*Sources*], [*Pan, LM / internal*], [*Detune, LM / internal*]),
    [A], [`+0x08`], [1 oscillator], [`029` / `022`], [`02B` / `024`],
    [B], [`+0x0A`], [2 operators], [`047` / `038`], [M `04C` / `03C`, C `05C` / `048`],
    [C], [`+0x0C`], [1 oscillator], [`077` / `05C`], [`079` / `05E`],
    [D], [`+0x0E`], [2 operators], [`095` / `072`], [M `09A` / `076`, C `0AA`],
  ),
  caption: [The offset of each element],
)

Elements A and C carry 1 oscillator; B and D carry a modulator and a carrier. The offset is the same
for every field of an element.

=== The LFO switches and the depths

#cref(<chap-voice>) gives these 2 bytes as the `AM DEPTH` and `PM DEPTH` rows, at offset `+0B` and
`+0C` of an FM element. They carry the depth of the LFO on their low bits and the 2 switches of the
element:

#figure(
  block[
    #set text(size: 8.5pt)
    #grid(
      columns: (auto, auto),
      column-gutter: 1em,
      row-gutter: 0.5em,
      align: (right + horizon, left + horizon),
      [*AM 036*],
      bytefield(
        bpr: 8,
        bit-ruler(1),
        bits(2, fill: l_gray)[—],
        bits(1, fill: l_purple)[car],
        bits(1, fill: l_blue)[mod],
        bits(4, fill: l_orange)[depth],
      ),
      [*PM 037*],
      bytefield(
        bpr: 8,
        bit-ruler(1),
        bits(1, fill: l_gray)[—],
        bits(1, fill: l_purple)[car],
        bits(1, fill: l_blue)[mod],
        bits(5, fill: l_orange)[depth],
      ),
    )
    #frame-legend((l_orange, [depth]), (l_blue, [to modulator]), (l_purple, [to carrier]), (l_gray, [unused]))
  ],
  caption: [The AM and PM bytes],
)

Every switch is active high: `1` assigns the LFO to the operator.

== Reading and writing

The `QBULKDMP` #ident("LM  0012VE") returns 1 voice; the `QBULKDMP` #ident("LM  0012VC") returns the 64 voices of
the user memory. The same
messages sent to the instrument write the block they carry.

The bulk stream is the interface of the voice for a program that copies blocks: the same bytes sent
back to the instrument write the same voice. #cref(<chap-elements>) gives the `WPARAM` that edits
1 field.
