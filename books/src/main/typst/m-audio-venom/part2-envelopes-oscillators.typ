#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Envelopes and oscillators", l: "chap-envelopes-oscillators")

The region carries the 3 envelopes, the settings shared by the oscillators and the 3 oscillators
themselves. It covers the parameter offsets `0x0004` to `0x0024`, dump `4` to `37`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 04`], [4], [`Envelope [ENV1].Attack`], [0-127],
    [`00 05`], [5], [`Envelope [ENV1].Hold`], [0-127],
    [`00 06`], [6], [`Envelope [ENV1].Decay`], [0-127],
    [`00 07`], [7], [`Envelope [ENV1].Sustain`], [0-127],
    [`00 08`], [8], [`Envelope [ENV1].Release`], [0-127],
    [`00 09`], [9], [`Envelope [ENV2].Attack`], [0-127],
    [`00 0A`], [10], [`Envelope [ENV2].Hold`], [0-127],
    [`00 0B`], [11], [`Envelope [ENV2].Decay`], [0-127],
    [`00 0C`], [12], [`Envelope [ENV2].Sustain`], [0-127],
    [`00 0D`], [13], [`Envelope [ENV2].Release`], [0-127],
    [`00 0E`], [14], [`Envelope [ENV3].Attack`], [0-127],
    [`00 0F`], [15], [`Envelope [ENV3].Hold`], [0-127],
    [`00 10`], [16], [`Envelope [ENV3].Decay`], [0-127],
    [`00 11`], [17], [`Envelope [ENV3].Sustain`], [0-127],
    [`00 12`], [18], [`Envelope [ENV3].Release`], [0-127],
    [`00 13`], [19], [`OscMisc.StartMod`], [0-127],
    [`00 14`], [20], [`OscMisc.OscDrift`], [0-127],
    [`00 15`], [21], [`OscMisc.BendRange`], [0-127],
    [`00 16`], [22], [`OscMisc.RingMod`], [0-127],
    [`00 17`], [23], [`OscMisc.FM_Level`], [0-127],
    [`00 18`], [24], [`OscMisc.OscFlags`], [0-127],
    [`00 19`], [25], [`OscMisc.WaveShapeWidth`], [0-127],
    [`00 1A`], [26], [`Oscillator [OSC1].Waveform`], [0-127],
    [`00 1B`], [27], [`Oscillator [OSC1].CoarseTune`], [0-127],
    [`00 1C`], [28], [`Oscillator [OSC1].FineTune`], [0-127],
    [`00 1D`], [30], [`Oscillator [OSC2].Waveform`], [0-127],
    [`00 1E`], [31], [`Oscillator [OSC2].CoarseTune`], [0-127],
    [`00 1F`], [32], [`Oscillator [OSC2].FineTune`], [0-127],
    [`00 20`], [33], [`PreMixer.Boost`], [0-127],
    [`00 21`], [34], [`Oscillator [OSC3].Waveform`], [0-127],
    [`00 22`], [35], [`Oscillator [OSC3].CoarseTune`], [0-127],
    [`00 23`], [36], [`Oscillator [OSC3].FineTune`], [0-127],
    [`00 24`], [37], [`Reserved.Data2`], [0-127],
  ),
  caption: [The envelopes and the oscillators],
)

== The 3 envelopes

Each envelope has 5 stages: Attack, Hold, Decay, Sustain and Release. The Hold stage sits between the
Attack and the Decay, so an envelope can rise, rest, fall and rest again before the note is released.

The 3 envelopes share the same parameter layout:

- `Envelope [ENV1]` starts at offset `0x0004`.
- `Envelope [ENV2]` starts at offset `0x0009`.
- `Envelope [ENV3]` starts at offset `0x000E`.

Each stage is a value from `0` to `127`. The envelopes are modulation sources; the modulation matrix
of #cref(<chap-lfos-modulation>) chooses their destinations.

== The oscillator settings

`OscMisc` groups the settings that apply to the oscillator section as a whole:

- `StartMod` varies the start phase of the waveform at each note.
- `OscDrift` adds a random frequency drift to the oscillators.
- `BendRange` sets the range of the pitch bend.
- `RingMod` sets the amount of ring modulation.
- `FM_Level` sets the amount of frequency modulation.
- `OscFlags` is a bit field; the specification does not assign a meaning to each bit.
- `WaveShapeWidth` sets the width of the waveshaper of oscillator 1.

`Oscillator [OSC1]`, `Oscillator [OSC2]` and `Oscillator [OSC3]` each carry a waveform, a coarse tune
and a fine tune. The waveform is a value from `0` to `127`; the list of waveforms belongs to the
instrument.

`PreMixer.Boost` sets the level before the filter. The 3 oscillator volumes are in
#cref(<chap-filter-voice>).

Offset `0x0024`, dump `37`, is `Reserved.Data2`. The byte is part of the block and its value is
carried, but the specification gives no meaning to it.

== Reading the table

The 2 offset columns of the oscillator section show the discontinuity of the block: offset `0x001C`
is at dump `28`, and offset `0x001D` is at dump `30`. Dump index `29` is the reserved byte of the
block, described in #cref(<chap-single>).

A parameter message with data type `09` and the offset of a field reads or writes that field alone.
A block message carries the whole region and its checksum.
