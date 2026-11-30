#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Filter, voice and envelopes", l: "chap-filter-envelopes")

The filter section follows the mixer. The 3 envelopes follow the filter and the voice settings. The Summit has 1 filter
with 2 shapes, and 3 envelopes: the amp envelope, mod envelope 1 and mod envelope 2.

== The filter

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x7B`], [1], [Overdrive], [`00`], [`00` to `7F`; the drive before the filter],
    [`0x7C`], [1], [Post drive], [`00`], [`00` to `7F`; the drive after the filter],
    [`0x7D`], [1], [Slope], [`01`], [`00` 12 dB, `01` 24 dB],
    [`0x7E`], [1], [Shape], [`00`], [`00` low-pass, `01` band-pass, `02` high-pass, `03` dual],
    [`0x7F`], [1], [Key tracking], [`7F`], [`00` to `7F`; how much the cutoff follows the key],
    [`0x80`], [1], [Resonance], [`00`], [`00` to `7F`],
    [`0x81`], [2], [Frequency], [`7F 40`], [8-bit value; 0 to 255, the cutoff or the centre frequency],
    [`0x83`], [2], [LFO 1 > Filter], [`40 00`], [8-bit value; −128 to +127, `40 00` is 0],
    [`0x85`], [1], [Oscillator 3 > Filter], [`00`], [`00` to `7F`; the amount of filter modulation by oscillator 3],
    [`0x86`], [1], [Envelope select], [`01`], [`00` amp envelope, `01` mod envelope 1],
    [`0x87`], [1], [Amp envelope > Filter], [`40`], [−64 to +63, `40` is 0],
    [`0x88`], [1], [Mod envelope 1 > Filter], [`40`], [−64 to +63, `40` is 0],
    [`0x89`], [1], [Divergence], [`00`], [`00` to `7F`; the divergence of the filter between voices],
    [`0x8A`], [2], [Unknown], [`00 00`], [Unknown],
  ),
  caption: [The filter],
)

The filter envelope select chooses which envelope drives the cutoff. The 2 depth fields add the amp envelope and mod
envelope 1 to that modulation. The 2 filters of the dual shape share the cutoff and the resonance; *Filter frequency
separation*, at `0x164`, moves the second cutoff away from the first. #cref(<chap-patch-params>) describes the dual
shape.

== Voice pan and spread

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x8C`], [1], [Pan position], [`40`], [`00` right, `40` centre, `7F` left; introduced in FW 2.0],
    [`0x8D`], [1], [Spread mode], [`00`],
      [`00` Diverge, `01` Alternate, `02` Diverge 2, `03` NoteVal; introduced in FW 2.0],
    [`0x8E`], [2], [Unknown], [`00 00`], [Unknown],
  ),
  caption: [The voice pan and spread settings],
)

The pan position is a per-voice position. The spread mode decides how the voices are distributed around it:

- *Diverge* spreads the voices progressively.
- *Alternate* alternates the voices left and right.
- *Diverge 2* is the second divergence curve.
- *NoteVal* places the voice according to the note number.

== The 3 envelopes

The 3 envelopes share the same 8-byte structure. The amp envelope starts at `0x90`, mod envelope 1 at `0x99` and mod
envelope 2 at `0xA1`; the table gives each field at its offset relative to the start of a block. The mod envelope select
at `0x98` chooses the envelope that the panel knob edits: `00` is mod envelope 1 and `01` is mod envelope 2. Both
envelopes play the same notes.

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`00`], [1], [Attack], [`02`], [`00` to `7F`],
    [`01`], [1], [Decay], [`5A` / `4B`], [`00` to `7F`],
    [`02`], [1], [Sustain], [`7F` / `23`], [`00` to `7F`],
    [`03`], [1], [Release], [`28` / `2D`], [`00` to `7F`],
    [`04`], [1], [Velocity], [`40`], [−64 to +63, `40` is 0],
    [`05`], [1], [Trigger], [`00` / `01`], [`00` Legato, `01` Re-Trig],
    [`06`], [1], [Hold time], [`00`], [`00` to `7F`],
    [`07`], [1], [Repeats], [`7F`], [`01` to `7E` number of repeats, `7F` on],
  ),
  caption: [The 3 envelopes],
)

The *Init* column gives the factory patch value. Where 2 values are shown, the first is the amp envelope and the second
is the 2 mod envelopes. The amp envelope starts with a long decay and a full sustain; the mod envelopes start with a
shorter decay and a lower sustain.

The trigger field selects the behaviour of a new note while the previous one is still sounding: `00` keeps the legato
behaviour and `01` retriggers the envelope. The hold time freezes the envelope at its peak before the decay. The
repeats field repeats the envelope; `7F` repeats it indefinitely.

== Envelope loop and delay

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x175`], [1], [Amp envelope loop], [`00`], [`00` off, `01` on],
    [`0x176`], [1], [Mod envelope 1 loop], [`00`], [`00` off, `01` on],
    [`0x177`], [1], [Mod envelope 2 loop], [`00`], [`00` off, `01` on],
    [`0x178`], [1], [Amp envelope delay], [`00`], [`00` to `7F`; the delay before the attack],
    [`0x179`], [1], [Mod envelope 1 delay], [`00`], [`00` to `7F`],
    [`0x17A`], [1], [Mod envelope 2 delay], [`00`], [`00` to `7F`],
  ),
  caption: [The envelope loop and delay fields],
)

The loop fields were introduced with firmware 2.0. The delay is a waiting time before the attack starts. The 2 fields
are independent: an envelope can loop and still have a delay.

The envelope timing is also a modulation destination. The destinations *AEnv Del*, *AEnv Hld*, *AEnv Sus*, *MEnv1Del*,
*MEnv1Hld*, *MEnv1Sus*, *MEnv2Del*, *MEnv2Hld* and *MEnv2Sus* are listed in #cref(<chap-enumerations>).
