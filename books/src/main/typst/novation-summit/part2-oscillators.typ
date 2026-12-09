#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Oscillators and mixer", l: "chap-oscillators")

The Summit has 3 oscillators. Each one occupies 21 bytes, at `0x2E`, `0x43` and `0x58`. The fields are the same in
the 3 blocks; only their offset changes. The table gives each field at its offset relative to the start of a block.

== The 3 oscillator blocks

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`00`], [1], [Range], [`40`], [`00` to `7F`; the octave range of the oscillator],
    [`01`], [2], [Coarse], [`40 00`], [8-bit value; −128 to +127 semitones, `40 00` is 0],
    [`03`], [2], [Fine], [`40 00`], [8-bit value; −100 to +100 cents, `40 00` is 0],
    [`05`], [1], [ModEnv 2 > Pitch], [`40`], [−64 to +63, `40` is 0],
    [`06`], [2], [LFO 2 > Pitch], [`40 00`], [8-bit value; −127 to +127, `40 00` is 0],
    [`08`], [1], [Waveform], [`02`], [`00` Sine, `01` Triangle, `02` Saw, `03` Square, `04` More],
    [`09`], [1], [Waveform More], [`04`], [`04` to `49`; the wavetable selected by *More* (`04` to `3F` built-in, `40` to `49` user), see @sec-wavetables],
    [`0A`], [1], [Shape source], [`00`], [`00` to `02`; the modulation source that drives the shape],
    [`0B`], [1], [Manual shape], [`40`], [−64 to +63, `40` is 0],
    [`0C`], [1], [ModEnv 1 > Shape], [`40`], [−64 to +63, `40` is 0],
    [`0D`], [1], [LFO 1 > Shape], [`40`], [−64 to +63, `40` is 0],
    [`0E`], [1], [VSync], [`00`], [`00` to `7F`; the amount of VSync],
    [`0F`], [1], [Saw density], [`00`], [`00` to `7F`; the density of the saw waveform],
    [`10`], [1], [Saw density detune], [`00`], [`00` to `7F`; the detuning of the saw density],
    [`11`], [1], [Fixed note], [`00`], [`00` off, `01` to `58` select a key of the 88-key range],
    [`12`], [1], [Bend range], [`4C`], [`28` to `58`; −24 to +24 semitones, `40` is 0, default +12],
    [`13`], [2], [Unknown], [`00 00`], [Unknown],
  ),
  caption: [The 3 oscillator blocks],
)

The 2 bytes at relative offset `0x13` have no entry in the firmware parameter descriptors, the NRPN/CC list or the
editor parameter list. They complete the 21-byte block, and the evidence points to reserved padding. A definitive
answer needs dumps of several patches: bytes that stay `00 00` across patches are reserved.

== Coarse and fine

The coarse and fine fields use the 8-bit encoding of #cref(<chap-encodings>). The stored value is the encoded pair; the
display shows the decoded number:

- *Coarse* covers the 8-bit range of the parameter. `40 00` is 0, `00 00` is −128 semitones and `7F 40` is +127.
- *Fine* covers −100 to +100 cents. `40 00` is 0.

The 2 low bits of a sample belong to the sample encoding. Here the pair is a plain 8-bit value split over 2 MIDI
bytes.

== The mixer

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x6D`], [2], [Oscillator 1 level], [`7F 40`], [8-bit value; 0 to 255],
    [`0x6F`], [2], [Oscillator 2 level], [`00 00`], [8-bit value; 0 to 255],
    [`0x71`], [2], [Oscillator 3 level], [`00 00`], [8-bit value; 0 to 255],
    [`0x73`], [2], [Ring modulator level], [`00 00`], [8-bit value; the ring inputs are oscillator 1 and oscillator 2],
    [`0x75`], [2], [Noise level], [`00 00`], [8-bit value; 0 to 255],
    [`0x77`], [1], [Patch level], [`40`], [`00` to `7F`],
    [`0x78`], [1], [VCA gain], [`7F`], [`00` to `7F`; the overall gain of the synth engine],
    [`0x79`], [1], [FX global dry level], [`7F`], [`00` to `7F`],
    [`0x7A`], [1], [FX global wet level], [`7F`], [`00` to `7F`],
  ),
  caption: [The mixer],
)

The 5 level fields are 8-bit values, so their default `7F 40` is 255. The patch level, the VCA gain and the 2 global FX
levels are 7-bit values from 0 to 127. The dry and wet levels apply to the global effect chain as a whole; the 3
time-domain effects have their own level fields.
