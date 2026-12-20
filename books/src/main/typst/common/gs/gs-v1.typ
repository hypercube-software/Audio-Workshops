// =============================================================================
// Reusable GS v1 (SC-55 baseline) chapter: the full GS v1 protocol, parameter
// map, channel messages and legacy bulk dump.
//
// Not included by the Yamaha CS1x book: the CS1x only implements the subset in
// gs-core.typ. A book for a full GS v1 instrument includes gs-core.typ and this
// file. The [88] and [Pro] additions live in gs-sc88.typ and gs-sc88pro.typ.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#chapter("GS v1 Standard", l: "chap-gs-v1")

The GS v1 baseline is the reference of the Roland SC-55 (1991): the 16-part
sound source, the Capital and Variation voices, the drum sets, the MIDI channel
messages, the Reverb and Chorus units and the Model ID `42` parameter map.

== Message, addressing and checksum

#figure(
  frame(
    bytefield(
      bpr: 104,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[41],
      bytes(1, fill: l_blue)[dev],
      bytes(1, fill: l_gray)[42],
      bytes(1, fill: l_orange)[11 or 12],
      bytes(3, fill: l_green)[aa bb cc],
      bytes(3, fill: l_payload)[ss tt uu or dd…],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 41, model ID 42, F7]),
    (l_blue, [device ID dev, 00 to 1F, default 10]),
    (l_orange, [11 RQ1, 12 DT1]),
    (l_green, [start address, 3 bytes of 7 bits]),
    (l_payload, [RQ1 size 3 bytes, or DT1 data]),
    (l_purple, [checksum]),
  ),
  caption: [A GS RQ1 or DT1 message],
)

The Roland GS message uses manufacturer ID `41`, model ID `42`, device ID `00`
to `1F` (default `10`, broadcast `7F` for Universal messages) and command `11`
for RQ1 (Request Data 1) or `12` for DT1 (Data Set 1).

The 3-byte address and size are base-128 values: value = `aa × 128² + bb × 128
+ cc`. The checksum covers the address and the size (RQ1) or the address and the
data (DT1): `ck = (0x80 - ((sum & 0x7F))) & 0x7F`.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Command*], [*Role*], [*Message*]),
    [`RQ1`], [Read a parameter or a block], [`F0 41 <dev> 42 11 <addr 3> <size 3> <sum> F7`],
    [`DT1`], [Write a parameter or the answer to RQ1], [`F0 41 <dev> 42 12 <addr 3> <data…> <sum> F7`],
    [`GS Reset`], [Enter GS mode and reset the settings], [`F0 41 <dev> 42 12 40 00 7F 00 41 F7`],
    [`GM On`], [Reset to GM Level 1], [`F0 7E 7F 09 01 F7`],
    [`Master Volume`], [Universal Real-Time master volume], [`F0 7F 7F 04 01 ll mm F7`],
  ),
  caption: [The GS v1 commands],
)

*Nibblized data.* Parameters marked nibblized send 1 nibble per MIDI byte,
high nibble first: MASTER TUNE on 4 bytes, PITCH OFFSET FINE on 2 bytes and all
bulk dump data. The byte count doubles.

*Transfer rules.* Send 1 parameter per individual DT1; a multi-byte parameter is
sent whole in 1 message. An address marked with `#` is a continuation address
and cannot start a message. The SC-55 accepts up to 256 data bytes per DT1 and
asks for at least 20 ms between consecutive DT1 messages. GS Reset and GM System
On are followed by at least 50 ms of silence.

== Channel messages

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*CC*], [*Name*], [*Range or effect*], [*Initial*]),
    [`0`], [Bank Select MSB], [`00` to `7F` = GS variation number], [`00`],
    [`1`], [Modulation], [Destination set by `40 2x 00` to `0A`], [`00`],
    [`5`], [Portamento Time], [`00` to `7F`], [`00`],
    [`6`], [Data Entry MSB], [Value of the selected RPN or NRPN], [—],
    [`7`], [Volume], [`00` to `7F` = part level], [`64`],
    [`10`], [Pan], [`00` to `40` to `7F` = L to C to R], [`40`],
    [`11`], [Expression], [`00` to `7F`], [`7F`],
    [`32`], [Bank Select LSB], [Ignored on GS v1 SC-55], [`00`],
    [`38`], [Data Entry LSB], [RPN 14-bit values; ignored for NRPN], [—],
    [`64`], [Hold 1], [`00` to `3F` off, `40` to `7F` on], [off],
    [`65`], [Portamento], [`00` to `3F` off, `40` to `7F` on], [off],
    [`66`], [Sostenuto], [`00` to `3F` off, `40` to `7F` on], [off],
    [`67`], [Soft Pedal], [`00` to `3F` off, `40` to `7F` on], [off],
    [`84`], [Portamento Control], [Source note `00` to `7F`], [—],
    [`91`], [Reverb Send Level], [`00` to `7F`], [`28`],
    [`93`], [Chorus Send Level], [`00` to `7F`], [`00`],
    [`98`], [NRPN LSB], [With CC 99], [—],
    [`99`], [NRPN MSB], [With CC 98], [—],
    [`100`], [RPN LSB], [With CC 101], [—],
    [`101`], [RPN MSB], [With CC 100], [—],
    [`120`], [All Sound Off], [Data `00`], [—],
    [`121`], [Reset All Controllers], [Data `00`], [—],
    [`123`], [All Notes Off], [Data `00`], [—],
    [`124`], [Omni Off], [Data `00`; same as All Notes Off], [—],
    [`125`], [Omni On], [Data `00`; same as All Notes Off], [—],
    [`126`], [Mono], [Third byte `00` to `10`; Mode 4], [—],
    [`127`], [Poly], [Data `00`; Mode 3], [—],
  ),
  caption: [The GS v1 Control Change messages],
)

The voice messages are Note Off (`8n kk vv` or `9n kk 00`), Note On (`9n kk
vv`, velocity `01` to `7F`), Polyphonic Key Pressure (`An kk vv`), Channel
Pressure (`Dn vv`), Pitch Bend (`En ll mm`, centre `40 00`) and Program Change
(`Cn pp`, programs 1 to 128). On a drum part, Program Change selects a drum set
only when Bank Select MSB is `00`.

=== NRPN

The NRPN sequence is `Bn 63 mm Bn 62 ll Bn 06 vv`. NRPN LSB data entry (CC 38)
is ignored. NRPN is received when `Rx. NRPN` is on: off at power-on and after GM
On, on after GS Reset. Set RPN Null after a value to prevent a later Data Entry
from changing the same parameter.

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*NRPN MSB*], [*NRPN LSB*], [*Parameter*], [*Data Entry value*]),
    [`01`], [`08`], [Vibrato Rate (relative)], [`0E`–`40`–`72`],
    [`01`], [`09`], [Vibrato Depth (relative)], [`0E`–`40`–`72`],
    [`01`], [`0A`], [Vibrato Delay (relative)], [`0E`–`40`–`72`],
    [`01`], [`20`], [TVF Cutoff Frequency (relative)], [`0E`–`40`–`72`],
    [`01`], [`21`], [TVF Resonance (relative)], [`0E`–`40`–`72`],
    [`01`], [`63`], [TVF and TVA Envelope Attack (relative)], [`0E`–`40`–`72`],
    [`01`], [`64`], [TVF and TVA Envelope Decay (relative)], [`0E`–`40`–`72`],
    [`01`], [`66`], [TVF and TVA Envelope Release (relative)], [`0E`–`40`–`72`],
    [`18`], [`rr`], [Drum Pitch Coarse (relative)], [`00`–`40`–`7F`],
    [`1A`], [`rr`], [Drum Level (absolute)], [`00`–`7F`],
    [`1C`], [`rr`], [Drum Panpot (absolute)], [`00` random; `01`–`40`–`7F`],
    [`1D`], [`rr`], [Drum Reverb Send (absolute)], [`00`–`7F`],
    [`1E`], [`rr`], [Drum Chorus Send (absolute)], [`00`–`7F`],
  ),
  caption: [The GS v1 NRPN parameters],
)

`rr` is the drum note number `00` to `7F`. The relative parameters change around
`40`; the absolute parameters replace the preset value.

=== RPN

The RPN sequence is `Bn 65 mm Bn 64 ll Bn 06 vv [Bn 26 ll]`.

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*RPN MSB*], [*RPN LSB*], [*Parameter*], [*Data*]),
    [`00`], [`00`], [Pitch Bend Sensitivity], [`00`–`18` semitones; initial `02`],
    [`00`], [`01`], [Master Fine Tuning], [`00 00`–`40 00`–`7F 7F`, −100 to +100 cents],
    [`00`], [`02`], [Master Coarse Tuning], [`28`–`40`–`58`, −24 to +24 semitones],
    [`7F`], [`7F`], [RPN Null], [Unsets the selected RPN or NRPN],
  ),
  caption: [The GS v1 RPN parameters],
)

== Patch Common and effects

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Address*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`40 00 00`], [`00 00 04`], [Master Tune], [nibblized, −100.0 to +100.0 cents; `00 04 00 00` = 0], [`00 04 00 00`],
    [`40 00 04`], [`00 00 01`], [Master Volume], [`00` to `7F`], [`7F`],
    [`40 00 05`], [`00 00 01`], [Master Key Shift], [`28` to `58` = −24 to +24 semitones], [`40`],
    [`40 00 06`], [`00 00 01`], [Master Pan], [`01` to `7F`; `40` = centre], [`40`],
    [`40 00 7F`], [`00 00 01`], [GS Reset], [Data `00`], [—],
    [`40 01 00`], [`00 00 10`], [Patch Name], [16 ASCII characters `20` to `7F`], [—],
    [`40 01 10`], [`00 00 10`], [Partial Reserve], [16 bytes, sum at most `18`], [`02 06 02 02 02 02 02 02 02 02 00 00 00 00 00 00`],
    [`40 01 30`], [`00 00 01`], [Reverb Macro], [`00` Room 1, `01` Room 2, `02` Room 3, `03` Hall 1, `04` Hall 2, `05` Plate, `06` Delay, `07` Panning Delay], [`04`],
    [`40 01 31`], [`00 00 01`], [Reverb Character], [`00` to `07`], [`04`],
    [`40 01 32`], [`00 00 01`], [Reverb Pre-LPF], [`00` to `07`], [`00`],
    [`40 01 33`], [`00 00 01`], [Reverb Level], [`00` to `7F`], [`40`],
    [`40 01 34`], [`00 00 01`], [Reverb Time], [`00` to `7F`], [`40`],
    [`40 01 35`], [`00 00 01`], [Reverb Delay Feedback], [`00` to `7F`], [`00`],
    [`40 01 36`], [`00 00 01`], [Reverb Send Level to Chorus], [`00` to `7F`], [`00`],
    [`40 01 38`], [`00 00 01`], [Chorus Macro], [`00` Chorus 1, `01` Chorus 2, `02` Chorus 3, `03` Chorus 4, `04` Feedback Chorus, `05` Flanger, `06` Short Delay, `07` Short Delay FB], [`02`],
    [`40 01 39`], [`00 00 01`], [Chorus Pre-LPF], [`00` to `07`], [`00`],
    [`40 01 3A`], [`00 00 01`], [Chorus Level], [`00` to `7F`], [`40`],
    [`40 01 3B`], [`00 00 01`], [Chorus Feedback], [`00` to `7F`], [`08`],
    [`40 01 3C`], [`00 00 01`], [Chorus Delay], [`00` to `7F`], [`50`],
    [`40 01 3D`], [`00 00 01`], [Chorus Rate], [`00` to `7F`], [`03`],
    [`40 01 3E`], [`00 00 01`], [Chorus Depth], [`00` to `7F`], [`13`],
    [`40 01 3F`], [`00 00 01`], [Chorus Send Level to Reverb], [`00` to `7F`], [`00`],
  ),
  caption: [The GS v1 Patch Common and effects],
)

REVERB MACRO and CHORUS MACRO set their parameters to suitable values when
selected.

== Part parameters

`x` is the part block: `0` = Part 10, `1` to `9` = Parts 1 to 9, `A` to `F` =
Parts 11 to 16.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Address*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`40 1x 00`], [`00 00 02`], [Tone Number], [CC0 variation number, then Program Change], [`00 00`],
    [`40 1x 02`], [`00 00 01`], [Rx. Channel], [`00` to `0F` = channels 1 to 16; `10` = off], [Part number],
    [`40 1x 03`], [`00 00 01`], [Rx. Pitch Bend], [`00` off / `01` on], [`01`],
    [`40 1x 04`], [`00 00 01`], [Rx. Channel Pressure], [`00` off / `01` on], [`01`],
    [`40 1x 05`], [`00 00 01`], [Rx. Program Change], [`00` off / `01` on], [`01`],
    [`40 1x 06`], [`00 00 01`], [Rx. Control Change], [`00` off / `01` on], [`01`],
    [`40 1x 07`], [`00 00 01`], [Rx. Poly Pressure], [`00` off / `01` on], [`01`],
    [`40 1x 08`], [`00 00 01`], [Rx. Note Message], [`00` off / `01` on], [`01`],
    [`40 1x 09`], [`00 00 01`], [Rx. RPN], [`00` off / `01` on], [`01`],
    [`40 1x 0A`], [`00 00 01`], [Rx. NRPN], [`00` off / `01` on], [`01`],
    [`40 1x 0B`], [`00 00 01`], [Rx. Modulation], [`00` off / `01` on], [`01`],
    [`40 1x 0C`], [`00 00 01`], [Rx. Volume], [`00` off / `01` on], [`01`],
    [`40 1x 0D`], [`00 00 01`], [Rx. Panpot], [`00` off / `01` on], [`01`],
    [`40 1x 0E`], [`00 00 01`], [Rx. Expression], [`00` off / `01` on], [`01`],
    [`40 1x 0F`], [`00 00 01`], [Rx. Hold 1], [`00` off / `01` on], [`01`],
    [`40 1x 10`], [`00 00 01`], [Rx. Portamento], [`00` off / `01` on], [`01`],
    [`40 1x 11`], [`00 00 01`], [Rx. Sostenuto], [`00` off / `01` on], [`01`],
    [`40 1x 12`], [`00 00 01`], [Rx. Soft Pedal], [`00` off / `01` on], [`01`],
    [`40 1x 13`], [`00 00 01`], [Mono / Poly Mode], [`00` mono / `01` poly], [`01`],
    [`40 1x 14`], [`00 00 01`], [Assign Mode], [`00` single, `01` limited multi, `02` full multi], [`00` on Part 10, `01` on the others],
    [`40 1x 15`], [`00 00 01`], [Use for Rhythm Part], [`00` off, `01` MAP1, `02` MAP2], [`01` on Part 10, `00` on the others],
    [`40 1x 16`], [`00 00 01`], [Pitch Key Shift], [`28` to `58` = −24 to +24 semitones], [`40`],
    [`40 1x 19`], [`00 00 01`], [Part Level], [`00` to `7F`], [`64`],
    [`40 1x 1A`], [`00 00 01`], [Velocity Sense Depth], [`00` to `7F`], [`40`],
    [`40 1x 1B`], [`00 00 01`], [Velocity Sense Offset], [`00` to `7F`], [`40`],
    [`40 1x 1C`], [`00 00 01`], [Part Panpot], [`00` random; `01`–`40`–`7F` = L–C–R], [`40`],
    [`40 1x 1D`], [`00 00 01`], [Keyboard Range Low], [`00` to `7F`], [`00`],
    [`40 1x 1E`], [`00 00 01`], [Keyboard Range High], [`00` to `7F`], [`7F`],
    [`40 1x 1F`], [`00 00 01`], [CC1 Controller Number], [`00` to `7F`], [`10`],
    [`40 1x 20`], [`00 00 01`], [CC2 Controller Number], [`00` to `7F`], [`11`],
    [`40 1x 21`], [`00 00 01`], [Chorus Send Level], [`00` to `7F`], [`00`],
    [`40 1x 22`], [`00 00 01`], [Reverb Send Level], [`00` to `7F`], [`28`],
    [`40 1x 30`], [`00 00 01`], [Tone Modify 1 — Vibrato Rate], [`0E`–`40`–`72`], [`40`],
    [`40 1x 31`], [`00 00 01`], [Tone Modify 2 — Vibrato Depth], [`0E`–`40`–`72`], [`40`],
    [`40 1x 32`], [`00 00 01`], [Tone Modify 3 — TVF Cutoff], [`0E`–`40`–`72`], [`40`],
    [`40 1x 33`], [`00 00 01`], [Tone Modify 4 — TVF Resonance], [`0E`–`40`–`72`], [`40`],
    [`40 1x 34`], [`00 00 01`], [Tone Modify 5 — TVF and TVA Attack], [`0E`–`40`–`72`], [`40`],
    [`40 1x 35`], [`00 00 01`], [Tone Modify 6 — TVF and TVA Decay], [`0E`–`40`–`72`], [`40`],
    [`40 1x 36`], [`00 00 01`], [Tone Modify 7 — TVF and TVA Release], [`0E`–`40`–`72`], [`40`],
    [`40 1x 37`], [`00 00 01`], [Tone Modify 8 — Vibrato Delay], [`0E`–`40`–`72`], [`40`],
    [`40 1x 40`], [`00 00 0C`], [Scale Tuning C to B], [12 bytes, −64 to +63 cents; `40` = 0], [`40` × 12],
  ),
  caption: [The GS v1 part parameters],
)

The 6 source groups of the control-change matrix start at `40 2x 00`, `10`,
`20`, `30`, `40` and `50` for Modulation, Bend, Channel Pressure, Poly Pressure,
CC1 and CC2. Each group holds 11 destinations: Pitch Control, TVF Cutoff,
Amplitude, LFO1 Rate, LFO1 Pitch, LFO1 TVF, LFO1 TVA, LFO2 Rate, LFO2 Pitch,
LFO2 TVF and LFO2 TVA.

== Drum setup

`m` is the drum map (`0` = MAP1, `1` = MAP2); `rr` is the drum note `00` to `7F`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Address*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`41 m0 00`], [`00 00 0C`], [Drum Map Name], [12 ASCII characters], [—],
    [`41 m1 rr`], [`00 00 01`], [Play Note Number], [`00` to `7F`], [—],
    [`41 m2 rr`], [`00 00 01`], [Level], [`00` to `7F`], [—],
    [`41 m3 rr`], [`00 00 01`], [Assign Group Number], [`00` none, `01` to `7F`], [—],
    [`41 m4 rr`], [`00 00 01`], [Panpot], [`00` random; `01`–`40`–`7F` = L–C–R], [—],
    [`41 m5 rr`], [`00 00 01`], [Reverb Send Level], [`00` to `7F`], [—],
    [`41 m6 rr`], [`00 00 01`], [Chorus Send Level], [`00` to `7F`], [—],
    [`41 m7 rr`], [`00 00 01`], [Rx. Note Off], [`00` off / `01` on], [—],
    [`41 m8 rr`], [`00 00 01`], [Rx. Note On], [`00` off / `01` on], [—],
  ),
  caption: [The GS v1 drum setup],
)

== Information and legacy bulk dump

The Information block at `40 30 00` is a read-only 32-byte ASCII string
(`00 00 20` bytes). The SC-55 example begins `GS Standard VER=1.11`.

The SC-55 bulk dump uses the RQ1 message with the `48` and `49` block addresses;
the data is nibblized and sent in packets of at most 128 MIDI bytes.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Block*], [*Address*], [*Size*], [*Description*]),
    [PATCH ALL], [`48 00 00`], [`00 1D 00`], [Common and 16 parts, 29 packets],
    [PATCH COMMON], [`48 00 00`], [`00 01 00`], [64 bytes, 1 packet],
    [PATCH PART], [`48 01 00` to `48 1C 7F`], [`00 01 60`], [1 part, 2 packets],
    [DRUM MAP PARAMETERS], [`49 m0 00` to `49 mD 7F`], [`00 02 00`], [128 notes per parameter],
    [DRUM MAP NAME], [`49 mE 00`], [`00 00 18`], [12 ASCII characters],
  ),
  caption: [The GS v1 legacy bulk blocks],
)

== Voice selection and drum sets

Program Change 1 to 128 selects the 128 Capital tones. Bank Select MSB carries
the GS variation number (0 = Capital tone, 1 to 126 = variations). The SC-55
drum sets are selected by Program Change on a drum part with Bank Select MSB
`00`.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*PC*], [*Name*], [*Map*]),
    [1], [STANDARD], [SC-55],
    [9], [ROOM], [SC-55],
    [17], [POWER], [SC-55],
    [25], [ELECTRONIC], [SC-55],
    [26], [TR-808], [SC-55],
    [33], [JAZZ], [SC-55],
    [41], [BRUSH], [SC-55],
    [49], [ORCHESTRA], [SC-55],
    [57], [SFX], [SC-55],
    [128], [CM-64/32L], [SC-55],
  ),
  caption: [The GS v1 drum sets],
)
