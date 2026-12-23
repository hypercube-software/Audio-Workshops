#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Oscillators and mixer", l: "chap-oscillators")

The MiniNova has 3 oscillators per voice. Each oscillator occupies 10 bytes, at block offsets `0x21`, `0x2B` and `0x35`. The 3 blocks share the same fields; only their offsets change. The mixer follows the 3 blocks at `0x3F`, with the noise source and the FX wet level.

== The 3 oscillator blocks

An oscillator selects a waveform, interpolates the wavetables, sets the pulse width or wavetable index, and adds virtual sync, hardness, density, density detune, semitones, cents and pitch bend.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x21`], [`0x2E`], [1], [Wave], [0], [0 to 71],
    [`0x22`], [`0x2F`], [1], [Wave Table Interpolation], [0], [0 to 127],
    [`0x23`], [`0x30`], [1], [Pulse Width / Wave Table index], [0], [0 to 127],
    [`0x24`], [`0x31`], [1], [Virtual Sync], [0], [0 to 127],
    [`0x25`], [`0x32`], [1], [Hardness], [0], [0 to 127],
    [`0x26`], [`0x33`], [1], [Density], [0], [0 to 127],
    [`0x27`], [`0x34`], [1], [Density Detune], [0], [0 to 127],
    [`0x28`], [`0x35`], [1], [Semitones], [0], [0 to 127],
    [`0x29`], [`0x36`], [1], [Detune cents], [0], [0 to 127],
    [`0x2A`], [`0x37`], [1], [Pitch Wheel], [-64], [-12 to 12],
    [`0x2B`], [`0x38`], [1], [Wave], [0], [0 to 71],
    [`0x2C`], [`0x39`], [1], [Wave Table Interpolation], [0], [0 to 127],
    [`0x2D`], [`0x3A`], [1], [Pulse Width / Wave Table index], [0], [0 to 127],
    [`0x2E`], [`0x3B`], [1], [Virtual Sync], [0], [0 to 127],
    [`0x2F`], [`0x3C`], [1], [Hardness], [0], [0 to 127],
    [`0x30`], [`0x3D`], [1], [Density], [0], [0 to 127],
    [`0x31`], [`0x3E`], [1], [Density Detune], [0], [0 to 127],
    [`0x32`], [`0x3F`], [1], [Semitones], [0], [0 to 127],
    [`0x33`], [`0x40`], [1], [Detune cents], [0], [0 to 127],
    [`0x34`], [`0x41`], [1], [Pitch Wheel], [-64], [-12 to 12],
    [`0x35`], [`0x42`], [1], [Wave], [0], [0 to 71],
    [`0x36`], [`0x43`], [1], [Wave Table Interpolation], [0], [0 to 127],
    [`0x37`], [`0x44`], [1], [Pulse Width / Wave Table index], [0], [0 to 127],
    [`0x38`], [`0x45`], [1], [Virtual Sync], [0], [0 to 127],
    [`0x39`], [`0x46`], [1], [Hardness], [0], [0 to 127],
    [`0x3A`], [`0x47`], [1], [Density], [0], [0 to 127],
    [`0x3B`], [`0x48`], [1], [Density Detune], [0], [0 to 127],
    [`0x3C`], [`0x49`], [1], [Semitones], [0], [0 to 127],
    [`0x3D`], [`0x4A`], [1], [Detune cents], [0], [0 to 127],
    [`0x3E`], [`0x4B`], [1], [Pitch Wheel], [-64], [-12 to 12],
  ),
  caption: [The 3 oscillator blocks],
)

The *Wave* field selects 1 of the 72 waveforms of @sec-waveforms. The *Wave Table Interpolation* field blends the 9 waveforms of a wavetable. The *Pulse Width / Wave Table index* field sets the pulse width for a pulse waveform and the index of the 9 waveforms for a wavetable.

== The mixer and the noise source

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x3F`], [`0x4C`], [1], [Oscillator 1 Level], [0], [0 to 127],
    [`0x40`], [`0x4D`], [1], [Oscillator 2 Level], [0], [0 to 127],
    [`0x41`], [`0x4E`], [1], [Oscillator 3 Level], [0], [0 to 127],
    [`0x42`], [`0x4F`], [1], [Ring Modulator Level (Oscs. 1 \* 3)], [0], [0 to 127],
    [`0x43`], [`0x50`], [1], [Ring Modulator Level (Oscs. 2 \* 3)], [0], [0 to 127],
    [`0x44`], [`0x51`], [1], [Noise Source Level], [0], [0 to 127],
    [`0x45`], [`0x52`], [1], [Noise Source Type], [0], [0 to 3],
    [`0x46`], [`0x53`], [1], [Pre FX Level], [-64], [-12 to 18],
    [`0x47`], [`0x54`], [1], [Post FX Level], [-64], [-12 to 18],
    [`0x48`], [`0x55`], [1], [FX Wet Level], [0], [0 to 127],
  ),
  caption: [The mixer, the ring modulators, the noise and the FX levels],
)

The 3 oscillator levels, the 2 ring modulator levels and the noise level set the balance before the filters. The *Noise Type* selects 1 of 4 colours: `0` White, `1` High, `2` Band, `3` High Band.

The *FX Wet Level* is the wet level of the global effect chain; the controller list of #cref(<chap-remote>) also calls it "WetLevel" in the mixer.

The *Filter Routing* field that follows the mixer is described with the filters in #cref(<chap-filter-envelopes>).
