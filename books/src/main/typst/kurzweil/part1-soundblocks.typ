#import "../common/settings.typ": *

#chapter("Sound blocks", l: "soundblocks")
#index("Sectioning")

A sound block (`SOUND_BLOCK`, type 134) describes the samples a key map can play. It does not carry the audio data itself: it carries the sample headers, and each header points into the sample RAM or the sound ROM.

== Sound block header

#figure(
  table(
    align: left,
    columns: (auto, auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Size*], [*Field*], [*Role*]),
    [0], [2], [`base`], [Base sound block, 0 when there is none],
    [2], [2], [`nsfh`], [Number of sample headers - 1],
    [4], [2], [`off`], [Offset of the sample data],
    [6], [1], [`sflags`], [Flags],
    [7], [1], [`unused`], [Reserved],
    [8], [2], [`copyID`], [Sound block this one was copied from, 0 when there is none],
    [10], [2], [`rfu`], [Reserved],
  ),
  caption: [Sound block header (`SBLK`)],
)

The `nsfh + 1` sample headers follow, each of 32 bytes.

== Sample file header

#figure(
  table(
    align: left,
    columns: (auto, auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Offset*], [*Size*], [*Field*], [*Role*]),
    [0], [1], [`rootk`], [Root key, as a MIDI note number],
    [1], [1], [`flags`], [Flags],
    [2], [1], [`amp1`], [Amplitude of the normal attack],
    [3], [1], [`amp2`], [Amplitude of the alternative attack],
    [4], [2], [`pitch`], [Pitch at the highest playback rate],
    [6], [2], [`nameOffset`], [Offset of the name, 0 when there is none],
    [8], [4], [`sos`], [Start of the normal span],
    [12], [4], [`alt`], [Start of the alternative (legato) span],
    [16], [4], [`los`], [Loop start],
    [20], [4], [`eos`], [End of the span],
    [24], [2], [`env1`], [Offset of the normal expansion envelope],
    [26], [2], [`env2`], [Offset of the alternative expansion envelope],
    [28], [4], [`srate`], [Sampling period, in nanoseconds],
  ),
  caption: [Sample file header (`SFH`)],
)

The `srate` field is a *period*, not a frequency:

$ "rate" = 10^9 / "srate" $

A value of `52083` gives 19 200 Hz. The factory banks also give 37 632 Hz, 38 401 Hz, 40 016 Hz and 48 001 Hz.

== Expansion envelopes

`env1` and `env2` are *offsets*, not data. They point into a common pool placed after all the sample headers:

$ "start of env1"[i] = ("SFH"[i] + "0x18") + "env1"[i] $
$ "start of env2"[i] = ("SFH"[i] + "0x1A") + "env2"[i] $

The pool is a list of 4-byte segments. A segment carries a signed 16-bit rate and a signed 16-bit level. An envelope is a variable list of segments, closed by a sentinel:
- The sentinel has `level = 0` and a strongly negative `rate`, around -500 to -800.
- A normal release also has `level = 0`, but its `rate` stays close to 0.
- The `rate` is therefore what marks the end of the list.

When `env2` is greater than `env1`, the two envelopes share their last segments: `env2` starts inside the list of `env1`. The pool is not a fixed table of 12-byte envelopes, so a reader follows the offsets and stops on the sentinel.

An empty envelope is made of 2 segments: `(0, 0)`, which is ignored, then the sentinel. A sound block without a useful sample can carry such an envelope.

The 68k side only resolves the 2 offsets. The DSP reads the segments, so the format does not define the time or amplitude scale of `rate` and `level`.

== The sample data

The sample headers live in the PRAM, but the audio data does not:
- *Sample RAM* holds the samples loaded from a file, up to 128 MB through the 3 SIMM sockets.
- *Sound ROM* holds the factory samples, in the 64 Mbit base ROM and the 32 Mbit piano ROM.

A `.K26` file can therefore contain sample headers without any audio data. The `sos`, `alt`, `los` and `eos` fields then point into the ROM, or into a sample that is absent from the file.
