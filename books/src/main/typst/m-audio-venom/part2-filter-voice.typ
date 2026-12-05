#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Filter and voice", l: "chap-filter-voice")

The glide, the filter, the voice settings and the channel strip shape the sound after the
oscillators. The chapter covers the offsets `0x0000` and `0x0001`, then `0x0064` to `0x0078`.

== Glide

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 00`], [0], [`SglParam.GlideMode`], [0-127],
    [`00 01`], [1], [`SglParam.GlideTime`], [0-127],
  ),
  caption: [The 2 glide parameters],
)

`GlideMode` selects the behaviour of the glide and `GlideTime` its duration. The 2 fields are at the
start of the block, before the envelopes.

== Filter, voice and channel strip

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 64`], [101], [`PreMixer.OscVolume [OSC1]`], [0-127],
    [`00 65`], [102], [`PreMixer.OscVolume [OSC2]`], [0-127],
    [`00 66`], [103], [`PreMixer.OscVolume [OSC3]`], [0-127],
    [`00 67`], [104], [`PreMixer.ExtInVolume`], [0-127],
    [`00 68`], [105], [`PreMixer.ExtInSource`], [0-6],
    [`00 69`], [106], [`Filter.Type`], [0-7],
    [`00 6A`], [107], [`Filter.Cutoff High`], [0-127],
    [`00 6B`], [108], [`Filter.Cutoff Low`], [0-127],
    [`00 6C`], [109], [`Filter.Resonance`], [0-127],
    [`00 6D`], [110], [`Transpose.CoarseTune`], [0-127],
    [`00 6E`], [111], [`Transpose.FineTune`], [0-127],
    [`00 6F`], [112], [`Transpose.VoiceMode`], [0-1],
    [`00 70`], [113], [`Transpose.UnisonMode`], [Off/On],
    [`00 71`], [114], [`Transpose.UnisonCount`], [2-12],
    [`00 72`], [115], [`Transpose.UnisonDetune`], [0-127],
    [`00 73`], [116], [`ChanStrip.Volume`], [0-127],
    [`00 74`], [117], [`ChanStrip.Pan`], [0-127],
    [`00 75`], [118], [`ChanStrip.Direct`], [0-127],
    [`00 76`], [119], [`ChanStrip.Aux1Send`], [0-127],
    [`00 77`], [120], [`ChanStrip.Aux2Send`], [0-127],
    [`00 78`], [121], [`ChanStrip.FX_Type`], [0-5],
  ),
  caption: [The filter, the voice and the channel strip],
)

The region has 5 groups:

- `PreMixer` sets the volume of the 3 oscillators, the volume of the external input and the source
  of the external input.
- `Filter` selects the type, the cutoff and the resonance. The cutoff is exposed as 2 parameters,
  `Filter.Cutoff High` and `Filter.Cutoff Low`.
- `Transpose` sets the coarse and fine tune, the voice mode and the 3 unison settings.
- `ChanStrip` sets the volume, the pan, the direct level and the 2 auxiliary sends.
- `ChanStrip.FX_Type` selects the insert effect of the channel strip.

`Filter.Type` and `ChanStrip.FX_Type` are indexes. The specification gives their encoded ranges;
the list of filter types and insert effects belongs to the instrument.

`Transpose.UnisonCount` runs from `2` to `12`. The 2 unison parameters apply when
`Transpose.UnisonMode` is on.
