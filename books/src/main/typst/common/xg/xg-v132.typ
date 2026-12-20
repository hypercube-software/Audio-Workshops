// =============================================================================
// Reusable XG additions of XG Specifications V1.32 (1998-10-19).
//
// Not included by the Yamaha CS1x book: the CS1x implements only the early core
// in xg-core.typ. A future book for an instrument that implements the V1.32
// blocks includes this file after xg-core.typ.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#chapter("XG Additions of V1.32", l: "chap-xg-v132")

The XG Specifications V1.32 (1998-10-19) define optional blocks and parameters beyond the early
XG core. They are all optional on a given instrument. This chapter lists the address blocks, the
parameters and the additional effect types.

== Drum Part Protect Mode

Address `0x000007` is 1 byte, `00` = off and `01` = on, default `01`. It applies to channel 10 only:
when on, the channel accepts only Bank Select MSB `7E` and `7F`; when off, it accepts any MSB. XG
System On initializes the parameter. The v2.00 chart no longer prints this row.

== Multi EQ

The optional Multi EQ block at `0x024000` is 21 bytes (`0x15`). It has 5 bands.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`00`], [1], [EQ Type], [`00` = Flat; `01` = Jazz; `02` = Pops; `03` = Rock; `04` = Concert], [`00`],
    [`01`], [1], [Band 1 Gain], [`34` to `4C` = −12 to +12 dB], [`40`],
    [`02`], [1], [Band 1 Frequency], [`04` to `28` = 32 Hz to 2 kHz], [`0C`],
    [`03`], [1], [Band 1 Q], [`01` to `78` = 0.1 to 12.0], [`07`],
    [`04`], [1], [Band 1 Shape], [`00` = shelving; `01` = peaking], [`00`],
    [`05`], [4], [Band 2 Gain, Frequency, Q, Shape], [gain `34`–`4C`; frequency `0E`–`36`; Q `01`–`78`; shape `00`–`01`], [`40 1C 07 00`],
    [`09`], [4], [Band 3 Gain, Frequency, Q, Shape], [gain `34`–`4C`; frequency `0E`–`36`; Q `01`–`78`; shape `00`–`01`], [`40 22 07 00`],
    [`0D`], [4], [Band 4 Gain, Frequency, Q, Shape], [gain `34`–`4C`; frequency `0E`–`36`; Q `01`–`78`; shape `00`–`01`], [`40 2E 07 00`],
    [`11`], [4], [Band 5 Gain, Frequency, Q, Shape], [gain `34`–`4C`; frequency `1C`–`3A`; Q `01`–`78`; shape `00`–`01`], [`40 34 07 00`],
  ),
  caption: [The Multi EQ block],
)

== Effect 2 and Insertion effects

The optional insertion effect block at `0x03nn00`, where `nn` is the insertion effect number,
carries 1 insertion effect. The base offsets are:

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Default*]),
    [`00`], [2], [Insertion Effect Type MSB / LSB], [`49 00` = Distortion],
    [`02`], [10], [Insertion Effect Parameters 1–10], [depends on type],
    [`0C`], [1], [Insertion Effect Part], [`7F` = off; `00`–`3F` = parts 1–64; `40`–`7E` = AD 1–63],
    [`0D`], [5], [MW, Bend, CAT, AC1, AC2 Insertion Control Depth], [`40` each],
    [`20`], [6], [Insertion Effect Parameters 11–16], [depends on type],
    [`30`], [20], [Insertion Effect Parameters 1–10 MSB / LSB], [depends on type],
  ),
  caption: [The insertion effect block],
)

An effect type that does not require MSB uses the byte parameters at offsets `02` to `0B`; a type
that requires MSB uses the MSB/LSB pairs at `30` to `42`. A bulk dump carries the byte parameters at
`02` to `0B` in all cases, and the receiver ignores them when the type requires MSB.

== Display Data

The optional Display Data blocks are:

- `0x060000`, size 32 bytes (`0x20`): 32 ASCII characters `20` to `7F`.
- `0x07vh00`, size 48 bytes (`0x30`): bitmap data 0 to 47, where `v` is the vertical extension `0`
  to `7` and `h` the horizontal extension `0` to `F`. Each byte carries 7 horizontal pixels, bit 6
  left to bit 0 right; data 32 to 47 use bits 6 and 5 only.

== Multi Part extensions

The optional Multi Part extension blocks complete the base block at `0x08nn00` with receive
filters, scale tuning, controller assignments, portamento, pitch EG, velocity limits and EQ/HPF.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Address range*], [*Size*], [*Parameters*]),
    [`08 nn 30`–`40`], [17], [Receive filters: pitch bend, channel aftertouch, program change, control change, poly aftertouch, note, RPN, NRPN, modulation, volume, pan, expression, hold 1, portamento, sostenuto, soft pedal, bank select (`00` off, `01` on)],
    [`08 nn 41`–`4C`], [12], [Scale tuning C to B, −64 to +63 cents, default `40`],
    [`08 nn 4D`–`52`], [6], [Channel aftertouch pitch, filter, amplitude and LFO depths],
    [`08 nn 53`–`58`], [6], [Polyphonic aftertouch pitch, filter, amplitude and LFO depths],
    [`08 nn 59`–`5F`], [7], [AC1 controller number (`10`) and pitch, filter, amplitude and LFO depths],
    [`08 nn 60`–`66`], [7], [AC2 controller number (`11`) and pitch, filter, amplitude and LFO depths],
    [`08 nn 67`–`68`], [2], [Portamento switch and time],
    [`08 nn 69`–`6C`], [4], [Pitch EG initial level, attack time, release level and release time],
    [`08 nn 6D`–`6E`], [2], [Velocity limit low and high],
    [`08 nn 70`–`73`], [4], [Bend pitch low control, filter EG depth, EQ bass and treble],
    [`08 nn 74`–`7F`], [12], [EQ mid-bass, mid-treble, frequencies, Q and shapes],
    [`0A nn 10`], [1], [Output select `00`–`67`: stereo 1–8, individual 1+2 to 63+64, individual 1 to 64],
    [`0A nn 20`–`27`], [8], [HPF cutoff and resonance, then 6 HPF control depths],
  ),
  caption: [The Multi Part extension blocks],
)

== AD Part and VL part

The optional AD Part blocks are `10 pp xx` (AD part number `pp` from `00` to `3F`), with a block at
`10 pp 00` of size `15` hex, an extension at `10 pp 30` of size `31` hex and configuration blocks
at `11 pp 00` and `11 pp 01`. The optional VL Multi Part at `09 nn 00` is size `17` hex; it holds
monophonic VL parameters.

== Drum Setup extensions

The base Drum Setup block at `3nrr00` has optional extensions:

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Address range*], [*Size*], [*Parameters*]),
    [`3n rr 20`–`2D`], [`0F`], [EQ bass/treble gain, mid-bass/mid-treble, frequencies, Q and shapes],
    [`3n rr 40`], [1], [Output select],
    [`3n rr 50`–`51`], [2], [HPF cutoff and resonance],
    [`3n rr 60`–`61`], [2], [Velocity pitch sense and velocity LPF cutoff sense],
    [`3n rr 70`–`73`], [4], [Source drum kit MSB, LSB, program and note,
      to replace an instrument in a kit],
  ),
  caption: [The Drum Setup extension blocks],
)

== Additional effect types

XG V1.32 adds optional effect types beyond the early effect map:

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*MIDI value*], [*Unpacked*], [*Type*]),
    [`12 00`], [`0x0900`], [Reverb Canyon],
    [`49 01`], [`0x2481`], [Distortion + Compressor],
    [`4E 01`], [`0x2701`], [Auto Wah + Distortion],
    [`4E 02`], [`0x2702`], [Auto Wah + Overdrive],
    [`50 00`], [`0x2800`], [Pitch Change],
    [`50 01`], [`0x2801`], [Pitch Change 2],
    [`51 00`], [`0x2880`], [Aural Exciter],
    [`52 00`], [`0x2900`], [Touch Wah 1],
    [`52 01`], [`0x2901`], [Touch Wah + Distortion],
    [`52 02`], [`0x2902`], [Touch Wah + Overdrive],
    [`52 08`], [`0x2908`], [Touch Wah 2],
    [`53 00`], [`0x2980`], [Compressor],
    [`54 00`], [`0x2A00`], [Noise Gate],
    [`55 00`], [`0x2A80`], [Voice Cancel],
    [`56 00`], [`0x2B00`], [2-Way Rotary Speaker],
    [`57 00`], [`0x2B80`], [Ensemble Detune],
    [`58 00`], [`0x2C00`], [Ambience],
    [`5D 00`], [`0x2E80`], [Talking Modulator],
    [`5E 00`], [`0x2F00`], [Lo-Fi],
    [`5F 00`], [`0x2F80`], [Distortion + Delay],
    [`5F 01`], [`0x2F81`], [Overdrive + Delay],
    [`60 00`], [`0x3000`], [Compressor + Distortion + Delay],
    [`60 01`], [`0x3001`], [Compressor + Overdrive + Delay],
    [`61 00`], [`0x3080`], [Wah + Distortion + Delay],
    [`61 01`], [`0x3081`], [Wah + Overdrive + Delay],
  ),
  caption: [The optional V1.32 effect types],
)

The parameter lists of these types are in Attached Chart 2 of XG Specifications V1.32; the decode
tables are in Attached Chart 3. v2.00 expands the parameter tables to 21 tables.
