#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Performance Layers", l: "chap-perf-layers")

A Performance has 4 Layers. The Layer structure is 45 bytes long (`0x2D`), offsets `00` to `2C`; a
`DMP_BLOCK` answer is 56 bytes (`0x38`). It is used at the 3 addresses of #cref(<chap-perf-map>):

- Current Performance Layer `L` at `60 0L 00`, where `L` is the Layer number from 1 to 4
  (`0x600100` to `0x600400`) in the edit buffer;
- User Performance Layer `L` of Bank 1 at `71..74 pp 00`;
- User Performance Layer `L` of Bank 2 at `79..7C pp 00`, where `pp` is the User Performance number
  from `00` to `7F`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`00`], [1], [Voice Bank Number MSB], [`00` to `7F`], [`00`],
    [`01`], [1], [Voice Bank Number LSB], [`00` to `7F`], [`00`],
    [`02`], [1], [Voice Number], [`00` to `7F` = programs 1 to 128], [`00`],
    [`03`], [1], [Play Mode], [`00` = mono; `01` = poly], [`01`],
    [`04`], [1], [Note Shift], [`28` to `58` = −24 to +24 semitones; `40` = 0], [`40`],
    [`05`], [2], [Detune], [`00` to `FF` per byte, nibble-packed; `08 00` = 0.0 Hz; range −12.8 to +12.7 Hz], [`08 00`],
    [`07`], [1], [Volume], [`00` to `7F` = 0 to 127], [`64`],
    [`08`], [1], [Velocity Sense Depth], [`00` to `7F`], [`40`],
    [`09`], [1], [Velocity Sense Offset], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`0A`], [1], [Pan], [`00` = random; `01` to `7F` = L63 to R63; `40` = centre], [`40`],
    [`0B`], [1], [Note Limit Low], [`00` to `7F` = C-2 to G8], [`00`],
    [`0C`], [1], [Note Limit High], [`00` to `7F` = C-2 to G8], [`7F`],
    [`0D`], [1], [Chorus Send], [`00` to `7F`], [`00`],
    [`0E`], [1], [Reverb Send], [`00` to `7F`], [`28`],
    [`0F`], [1], [Variation Send], [`00` = off; `01` to `7F` = on], [`7F`],
    [`10`], [1], [LFO Key Sync], [`00` = free run; `01` = retrigger; `02` = off], [`02`],
    [`11`], [1], [Filter Cutoff Frequency], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`12`], [1], [Filter Resonance], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`13`], [1], [Amp EG Attack Time], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`14`], [1], [Amp EG Decay Time], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`15`], [1], [Amp EG Release Time], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`16`], [1], [Receive Note (Mute)], [`00` = off; `01` = on], [`01`],
    [`17`], [1], [Pitch EG Initial Level], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`18`], [1], [Pitch EG Attack Time], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`19`], [1], [Pitch EG Release Time], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`1A`], [1], [Pitch EG Release Level], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`1B`], [1], [Velocity Limit Low], [`01` to `7F`], [`01`],
    [`1C`], [1], [Velocity Limit High], [`01` to `7F`], [`7F`],
    [`1D`], [1], [Amp EG Sustain Level], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`1E`], [1], [LFO Speed], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`1F`], [1], [LFO Wave], [`00` = saw; `01` = triangle; `02` = sample and hold; `03` = off], [`03`],
    [`20`], [1], [LFO Amplitude Modulation Depth], [`21` to `5F` = −31 to +31; `40` = 0], [`40`],
    [`21`], [1], [LFO Pitch Modulation Depth], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`22`], [1], [LFO Filter Modulation Depth], [`31` to `4F` = −15 to +15; `40` = 0], [`40`],
    [`23`], [1], [Filter EG Attack Time], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`24`], [1], [Filter EG Decay Time], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`25`], [1], [Filter EG Sustain Level], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`26`], [1], [Filter EG Release Time], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`27`], [1], [Pitch EG Attack Level], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`28`], [1], [Pitch EG Decay Time], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`29`], [1], [EQ Bass Gain], [`00` to `7F` = −12 to +12 dB; `40` = 0], [`40`],
    [`2A`], [1], [EQ Treble Gain], [`00` to `7F` = −12 to +12 dB; `40` = 0], [`40`],
    [`2B`], [1], [EQ Bass Frequency], [`04` to `28` = 32 Hz to 2.0 kHz], [`0C`],
    [`2C`], [1], [EQ Treble Frequency], [`1C` to `3A` = 500 Hz to 16.0 kHz], [`36`],
  ),
  caption: [A Performance Layer],
)

The *Voice Bank Number MSB* and *LSB* take the same values as Bank Select CC0 and CC32; the *Voice
Number* is the Program Change of the voice, from `00` to `7F` for display numbers 1 to 128. The
*Detune* pair uses the nibble encoding of #cref(<chap-encodings>): the default `08 00` carries the
nibbles `8` and `0`, or 0.0 Hz.

The *LFO Wave* selects the shape of the Layer LFO. The *LFO Key Sync* byte controls the restart of
the LFO at note-on. The *Amplitude Modulation Depth*, *Pitch Modulation Depth* and *Filter
Modulation Depth* scale the LFO on their 3 targets.

The *EQ Bass Gain*, *EQ Treble Gain*, *EQ Bass Frequency* and *EQ Treble Frequency* form the 2-band
EQ of the Layer; the Data List marks it as programmable from an external editor.
