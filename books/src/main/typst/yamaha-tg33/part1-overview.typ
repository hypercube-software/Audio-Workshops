#import "../common/settings.typ": *
#import "lib.typ": *

#part("The instrument and its protocol")

#chapter("Overview", l: "chap-overview")

The Yamaha TG-33 is a hybrid tone generator of 1990: 4 elements per voice, 32 voices of polyphony
and 16 parts in MULTI mode. A and C are AWM elements, B and D are FM elements. The unit is a
desktop module of 2U, without a keyboard, driven by MIDI and by the vector joystick on its front
panel.

#figure(
  image("assets/tg33-front.jpg", width: 92%),
  caption: [The TG-33#footnote[Photo:
    #link("https://www.matrixsynth.com/2014/02/yamaha-tg33-fm-tone-generator.html")[MatrixSynth].]],
)

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Item*], [*Value*]),
    [Model], [Yamaha TG-33, tone generator],
    [Synthesis], [AWM and FM, 4 elements per voice],
    [Polyphony], [32 voices; 16 voices when every voice uses 4 elements],
    [Parts], [16 parts in MULTI mode],
    [Memories], [128 preset voices, 64 user voices, 16 user multis],
    [Vector], [joystick, LEVEL and DETUNE recording, 50 steps per axis pair],
    [Protocol], [Yamaha SysEx, manufacturer ID `43`],
    [Compatibility], [SY22 voices on reception],
  ),
  caption: [The TG-33 at a glance],
)

Each voice has a common section and 2 or 4 elements. The common section carries the name, the effect,
the pitch bend, the after touch and the common envelope. Each element carries a wave, an LFO, a pan,
a level, an envelope with 4 segments and, for B and D, a feedback path and 2 operators.

== The data model

The instrument holds 3 kinds of block. A `BULKDMP` carries each of them as a message.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Block*], [*Size in the message*], [*BULKDMP*], [*Content*]),
    [Voice], [587 bytes], [#ident("LM  0012VE"), #ident("LM  0012VC")], [1 voice, or 64 voices in a `BULKDMP` #ident("LM  0012VC")],
    [Multi], [208 bytes], [#ident("LM  0012ME"), #ident("LM  0012MU")], [1 multi, or 16 multis in a `BULKDMP` #ident("LM  0012MU")],
    [System], [9 bytes], [#ident("LM  0012SY")], [Device number, channels, transpose, master tune],
  ),
  caption: [The blocks of the instrument],
)

- *Voice*: the sound of 1 part. The `BULKDMP` #ident("LM  0012VE") carries 1 voice; the `BULKDMP` #ident("LM  0012VC")
  carries 64 voices in 16 sub-blocks of 4 voices.
- *Multi*: the 16-part setup. The `BULKDMP` #ident("LM  0012ME") carries 1 multi of 208 bytes; the `BULKDMP`
  #ident("LM  0012MU") carries 16 multis, 3328 bytes in total.
- *System*: the settings that belong to the machine. The `BULKDMP` #ident("LM  0012SY") carries 9 bytes.

The TG-33 also accepts the voice blocks of the SY22, in a format of their own: #ident("PK  2203AE") carries
1 voice of 574 bytes, and #ident("PK  2203VM") carries 4 voices of 2296 bytes. The instrument converts them
to its native layout on reception. An SY22 multi block of 1504 bytes travels with a `BULKDMP`
#ident("PK  2203VM") and is ignored.

== Block and access

This guide describes each object in 2 forms:

- *The block*: the complete data, carried by a `BULKDMP`. The block chapter gives the frame, the
  size and the payload map.
- *The parameters*: 1 field at a time, written by a `WPARAM`. The parameter chapter gives the group,
  the subtype, the address and the value.

The instrument has 2 modes. *Voice mode* plays 1 voice, and *Multi mode* plays 16 parts. The system
block holds the settings shared by the 2 modes. This guide gives the block of a mode first, then its
parameters; a field with no `WPARAM` address appears in the block only.

== Scope

This guide covers the native protocol of the TG-33 and the 2 formats accepted on reception.

- *The message format*: the 6 commands `WPARAM`, `VMODE`, `SWITCH`, `BULKDMP`, `QBULKDMP` and `TEST`.
- *The voice block*: the packed stream, the elements, the oscillators, the operators and the vector.
- *The multi block*: the common settings and the 16 channel blocks.
- *The system block*: the channels and `EXCLUSIVE ON/OFF`.
- *The bulk types* and their sequence.
- *The SY22 conversion* and the FM parameters that only a bulk reaches.

This guide describes the protocol of the machine. The editing behaviour of the front panel and the
sound design of the factory voices belong to the user manual.

== Conventions

- *Sizes*: a voice takes 587 bytes in the message, a multi 208 bytes and the system block 9 bytes.
- *Stream address*: a byte's position in the packed stream, from `000` to `24A` for a voice and
  `000` to `0CF` for a multi. A stream address is written bare, on 3 hexadecimal digits.
- *Parameter address*: the 14-bit value carried by `F1 F2` in a `WPARAM`, from `00 00` to
  `7F 7F`. The tables give it as 2 bytes.
- *Sub-address*: the 14-bit value carried by `B1 B2`. It selects a field inside a parameter whose
  value shares its address, such as the after touch switches.
- *Value*: the 14-bit value carried by `V1 V2`, most often with `V1 = 0`. The tables give the range
  of the parameter; the receiver stores the value it receives.
- *Device number*: `n` in the byte `1n` of a `WPARAM` and `0n` of a `BULKDMP`, from `0` to `15`.
  The value `16` addresses every instrument.
- *Negative values*: a range that crosses zero, such as `-12` to `+12`, is coded in two's complement
  on 7 bits.
- *Byte values*: a byte of a message is written bare, such as `43` or `7E`. A value discussed as a
  number carries `0x`, such as `0x7F`.

== Abbreviations

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Abbreviation*], [*Full name*], [*Meaning*]),
    [`AM`], [Amplitude Modulation], [Modulation of the level of the oscillator or operator by the LFO, a tremolo],
    [`AR`], [Attack Rate], [Speed of the attack segment of the envelope],
    [`ASIN`], [assign mode], [Distribution of the 32 voices among the 16 parts],
    [`AWM`], [Advanced Wave Memory], [Sample-based synthesis of elements A and C],
    [`C`], [carrier], [Operator of an FM element that reaches the output],
    [`CDY`], [carrier delay], [Delay before the envelope of the carrier starts],
    [`D1L`], [Decay 1 Level], [Level reached at the end of the first decay],
    [`D1R`], [Decay 1 Rate], [Speed of the first decay],
    [`D2L`], [Decay 2 Level], [Level reached at the end of the second decay],
    [`D2R`], [Decay 2 Rate], [Speed of the second decay],
    [`DLAY`], [delay], [Delay before the envelope of the element starts],
    [`DT1`], [Detune 1], [Fine detune of an oscillator or operator, 0–15],
    [`DT2`], [Detune 2], [Coarse detune of an oscillator or operator, also called pitch scaling, 0–7],
    [`DY`], [delay], [Delay of an oscillator or operator, as in `MDY` and `CDY`],
    [`EG`], [Envelope Generator], [The 4-segment envelope: attack, decay 1, decay 2, release],
    [`ENV.`], [envelope], [Same as `EG`],
    [`FM`], [Frequency Modulation], [Synthesis of elements B and D],
    [`GRP1`, `GRP2`], [Group 1, Group 2], [The 2 effect send groups of the multi],
    [`IL`], [Initial Level], [Level at the start of the envelope],
    [`L/R`], [Left / Right], [The 2 sides of the stereo output],
    [`LEV`], [level], [Amount of a modulation or of a parameter],
    [`LFO`], [Low Frequency Oscillator], [Slow modulation source, applied to the level or to the phase],
    [`M`], [modulator], [Operator of an FM element that modulates the carrier],
    [`MED`], [voice memory], [Memory that holds the voice: internal, preset 1 or preset 2],
    [`PM`], [Phase Modulation], [Modulation of the phase or pitch of the oscillator or operator by the LFO, a vibrato],
    [`RR`], [Release Rate], [Speed of the release segment],
    [`SNS`], [sensitivity], [Response of an element to the after touch or to the velocity],
    [`TYP`], [type], [Selection of a mode or of a shape, such as the LFO or the envelope type],
    [`VSW`], [voice switch], [Active or inactive state of a part of the multi],
    [oscillator], [oscillator], [AWM generator of elements A and C, 1 per element],
    [operator], [FM operator], [Modulator or carrier of an FM element, 2 per element],
  ),
  caption: [The abbreviations of the protocol and of the synthesis],
)
