#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Vocoder, Chorder and VocalTune", l: "chap-vocoder")

The MiniNova carries a 12-band vocoder, the VocalTune pitch processor and the Chorder. Their controls are split between block offsets `0x12A` to `0x144`, `0x1AA` to `0x1B1` and `0x1C6` to `0x1EF`.

== The vocoder

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x12A`], [`0x137`], [1], [Vocoder flags], [0], [0 to 1 each],
    [`0x12B`], [`0x138`], [1], [Vocoder Balance], [0], [0 to 127],
    [`0x12C`], [`0x139`], [1], [Vocoder Width], [0], [0 to 127],
    [`0x12D`], [`0x13A`], [1], [Vocoder Sibilance Level], [0], [0 to 127],
    [`0x12E`], [`0x13B`], [1], [Vocoder Spectrum Shift], [-64], [-64 to 63],
    [`0x12F`], [`0x13C`], [1], [Vocoder Spectrum Spread], [-64], [-64 to 63],
    [`0x13A`], [`0x147`], [1], [Level], [0], [0 to 127],
    [`0x13B`], [`0x148`], [1], [Carrier Level], [0], [0 to 127],
    [`0x13C`], [`0x149`], [1], [Modulator Level], [0], [0 to 127],
    [`0x13D`], [`0x14A`], [1], [Resonance], [0], [0 to 127],
    [`0x13E`], [`0x14B`], [1], [Decay], [0], [0 to 127],
    [`0x13F`], [`0x14C`], [1], [Gate Threshold], [-96], [-96 to 0],
    [`0x140`], [`0x14D`], [1], [Gate Release], [0], [0 to 127],
  ),
  caption: [The vocoder controls],
)

The vocoder byte at block `0x12A` holds the 5 flags of @fig-vocoder-flags.

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(3, fill: l_gray)[—],
      bits(1, fill: l_blue)[Src],
      bits(1, fill: l_green)[Mode],
      bits(1, fill: l_orange)[Frz],
      bits(1, fill: l_red)[Sib],
      bits(1, fill: l_purple)[On],
    ),
    (l_gray, [unused]),
    (l_blue, [Source: 0 Audio In, 1 VT Output]),
    (l_green, [Mode: 0 Normal, 1 All Max]),
    (l_orange, [Freeze]),
    (l_red, [Sibilance Type: 0 High Pass, 1 Noise]),
    (l_purple, [On]),
  ),
  caption: [The vocoder flags byte],
) <fig-vocoder-flags>

*Balance* selects the mix between the vocoder and the carrier: `0` to `63` favour the vocoder (`v64` to `v1`), `64` is `v0 c64` and `65` to `127` favour the carrier (`v1 c63` to `v0 m63`).

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x1C6`], [`0x1D3`], [1], [Spectrum Level 1], [0], [0 to 127],
    [`0x1C7`], [`0x1D4`], [1], [Spectrum Level 2], [0], [0 to 127],
    [`0x1C8`], [`0x1D5`], [1], [Spectrum Level 3], [0], [0 to 127],
    [`0x1C9`], [`0x1D6`], [1], [Spectrum Level 4], [0], [0 to 127],
    [`0x1CA`], [`0x1D7`], [1], [Spectrum Level 5], [0], [0 to 127],
    [`0x1CB`], [`0x1D8`], [1], [Spectrum Level 6], [0], [0 to 127],
    [`0x1CC`], [`0x1D9`], [1], [Spectrum Level 7], [0], [0 to 127],
    [`0x1CD`], [`0x1DA`], [1], [Spectrum Level 8], [0], [0 to 127],
    [`0x1CE`], [`0x1DB`], [1], [Spectrum Level 9], [0], [0 to 127],
    [`0x1CF`], [`0x1DC`], [1], [Spectrum Level 10], [0], [0 to 127],
    [`0x1D0`], [`0x1DD`], [1], [Spectrum Level 11], [0], [0 to 127],
    [`0x1D1`], [`0x1DE`], [1], [Spectrum Level 12], [0], [0 to 127],
    [`0x1D2`], [`0x1DF`], [1], [Spectrum Level 13], [0], [0 to 127],
    [`0x1D3`], [`0x1E0`], [1], [Spectrum Level 14], [0], [0 to 127],
    [`0x1D4`], [`0x1E1`], [1], [Spectrum Level 15], [0], [0 to 127],
    [`0x1D5`], [`0x1E2`], [1], [Spectrum Level 16], [0], [0 to 127],
    [`0x1D6`], [`0x1E3`], [1], [Spectrum Level 17], [0], [0 to 127],
    [`0x1D7`], [`0x1E4`], [1], [Spectrum Level 18], [0], [0 to 127],
    [`0x1D8`], [`0x1E5`], [1], [Spectrum Level 19], [0], [0 to 127],
    [`0x1D9`], [`0x1E6`], [1], [Spectrum Level 20], [0], [0 to 127],
    [`0x1DA`], [`0x1E7`], [1], [Spectrum Level 21], [0], [0 to 127],
    [`0x1DB`], [`0x1E8`], [1], [Spectrum Level 22], [0], [0 to 127],
    [`0x1DC`], [`0x1E9`], [1], [Spectrum Level 23], [0], [0 to 127],
    [`0x1DD`], [`0x1EA`], [1], [Spectrum Level 24], [0], [0 to 127],
    [`0x1DE`], [`0x1EB`], [1], [Spectrum Level 25], [0], [0 to 127],
    [`0x1DF`], [`0x1EC`], [1], [Spectrum Level 26], [0], [0 to 127],
    [`0x1E0`], [`0x1ED`], [1], [Spectrum Level 27], [0], [0 to 127],
    [`0x1E1`], [`0x1EE`], [1], [Spectrum Level 28], [0], [0 to 127],
    [`0x1E2`], [`0x1EF`], [1], [Spectrum Level 29], [0], [0 to 127],
    [`0x1E3`], [`0x1F0`], [1], [Spectrum Level 30], [0], [0 to 127],
    [`0x1E4`], [`0x1F1`], [1], [Spectrum Level 31], [0], [0 to 127],
    [`0x1E5`], [`0x1F2`], [1], [Spectrum Level 32], [0], [0 to 127],
  ),
  caption: [The 32 vocoder spectrum levels],
)

The vocoder resamples the 32 *Spectrum Levels* from the microphone input with the `SpectrumResample` NRPN command `6:32`.

== Chorder

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x141`], [`0x14E`], [1], [Chorder On], [0], [0 to 1],
    [`0x142`], [`0x14F`], [1], [Transpose], [-64], [-11 to 11],
    [`0x1E6`], [`0x1F3`], [1], [Count], [0], [0 to 10],
    [`0x1E7`], [`0x1F4`], [1], [Key 2], [0], [0 to 127],
    [`0x1E8`], [`0x1F5`], [1], [Key 3], [0], [0 to 127],
    [`0x1E9`], [`0x1F6`], [1], [Key 4], [0], [0 to 127],
    [`0x1EA`], [`0x1F7`], [1], [Key 5], [0], [0 to 127],
    [`0x1EB`], [`0x1F8`], [1], [Key 6], [0], [0 to 127],
    [`0x1EC`], [`0x1F9`], [1], [Key 7], [0], [0 to 127],
    [`0x1ED`], [`0x1FA`], [1], [Key 8], [0], [0 to 127],
    [`0x1EE`], [`0x1FB`], [1], [Key 9], [0], [0 to 127],
    [`0x1EF`], [`0x1FC`], [1], [Key 10], [0], [0 to 127],
  ),
  caption: [The Chorder controls],
)

The *Chorder* plays a chord from a key. *On* enables the Chorder; *Transpose* is the semitone offset; *Count* sets the number of notes; *Key 2* to *Key 10* hold the semitone offset of each chord note from the root.

== VocalTune

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x143`], [`0x150`], [1], [Shift], [-64], [-24 to 24],
    [`0x144`], [`0x151`], [1], [Bend], [-64], [-24 to 24],
    [`0x1AA`], [`0x1B7`], [1], [VocalTune mode and insert], [0], [Mode 0 to 3, Insert 0 to 2],
    [`0x1AB`], [`0x1B8`], [1], [Scale Type], [0], [0 to 5],
    [`0x1AC`], [`0x1B9`], [1], [Scale Key], [0], [0 to 11],
    [`0x1AD`], [`0x1BA`], [1], [Correction Time], [0], [0 to 127],
    [`0x1AE`], [`0x1BB`], [1], [Level], [0], [0 to 127],
    [`0x1AF`], [`0x1BC`], [1], [Vibrato], [0], [0 to 127],
    [`0x1B0`], [`0x1BD`], [1], [Vibrato Mod Wheel], [0], [0 to 127],
    [`0x1B1`], [`0x1BE`], [1], [Vibrato Rate], [0], [0 to 127],
  ),
  caption: [The VocalTune controls],
)

The *Mode* and *Insert* fields share the byte at block `0x1AA` (@fig-vocaltune-mode). *Scale Type* selects `0` Played, `1` Chromatic, `2` Major, `3` Natural Minor, `4` Harmonic Minor, `5` Melodic Minor. *Scale Key* selects `0` to `11` from C to B.

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(3, fill: l_orange)[Insert],
      bits(3, fill: l_gray)[—],
      bits(2, fill: l_blue)[Mode],
    ),
    (l_orange, [Insert: 0 PreFilter, 1 PostFilter, 2 PreFx]),
    (l_gray, [unused]),
    (l_blue, [Mode: 0 Off, 1 Scale Correction, 2 KBCtrl, 3 Pitch]),
  ),
  caption: [The VocalTune mode byte],
) <fig-vocaltune-mode>

The packed NRPN controllers `1:123` carry the Mode and Insert fields with field codes, and `2:56` to `2:62` carry the remaining VocalTune fields; #cref(<chap-remote>) gives the complete controller table.
