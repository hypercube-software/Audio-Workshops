#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Tone and dynamics", l: "chap-tone-dynamics")

The equalizer, the tremolo, the insert effects and the decimator shape the tone of the channel strip.
The region covers the parameter offsets `0x0079` to `0x0093`, dump `121` to `147`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 79`], [122], [`HiLoEQ.LowFreq`], [0-127],
    [`00 7A`], [123], [`HiLoEQ.LowGain`], [0-127],
    [`00 7B`], [124], [`HiLoEQ.HighFreq`], [0-127],
    [`00 7C`], [125], [`HiLoEQ.HighGain`], [0-127],
    [`00 7D`], [126], [`Tremolo.Waveform`], [0-4],
    [`00 7E`], [127], [`Tremolo.Rate`], [0-127],
    [`00 7F`], [128], [`Tremolo.VolDepth`], [0-127],
  ),
  caption: [The equalizer, the effects and the decimator],
)

== The equalizer

`HiLoEQ` is a 2-band equalizer: a low frequency and gain, then a high frequency and gain. The 4
parameters are values from `0` to `127`.

== The tremolo

`Tremolo` has a waveform, a rate, a volume depth and a pan depth. The waveform is a value from `0` to
`4`; the 3 other parameters run from `0` to `127`.

== The insert effects

The channel strip carries 4 insert effects:

- `AutoWah` has a type, a cutoff, a resonance and a sensitivity.
- `Compressor` has an attack, a release, a threshold, a ratio and a gain.
- `Distortion` has a type, a depth, a pre-gain, a post-gain and a high cutoff.
- `BandPass` has a mid frequency, a mid gain and a mid quality.

`AutoWah.Type` is a value from `0` to `1` and `Distortion.Type` a value from `0` to `2`. The list of
types belongs to the instrument. `ChanStrip.FX_Type` selects the insert effect of the channel
strip, as described in #cref(<chap-filter-voice>).

== The decimator

`Reducer` reduces the bit depth and the sample rate:

- `Reducer.BitDepth` runs from `0` to `12`.
- `Reducer.SampleRate` runs from `0` to `127`.

The decimator is the last stage of this region. Its 2 parameters follow the band-pass filter.
