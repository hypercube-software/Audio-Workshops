#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Reverb, delay and master", l: "chap-reverb-master")

The reverb, the delay, the mixer and the master EQ close the sound. The region covers the parameter
offsets `0x0114` to `0x0131`, dump `149` to `178`.

The same 30 parameters form the *Effects block*, selected by edit buffer selector `07`. In that
block the parameter offsets start at `0x0000`; add `0x0114` to reach the offset in the Single patch,
and `149` to reach its dump index.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`01 14`], [149], [`Aux1Reverb.Mode`], [Off/On],
    [`01 15`], [150], [`Aux1Reverb.Type`], [0-1],
    [`01 16`], [151], [`Aux1Reverb.Depth`], [0-127],
    [`01 17`], [152], [`Aux1Reverb.PreHP`], [0-127],
    [`01 18`], [153], [`Aux1Reverb.PreDelay`], [0-127],
    [`01 19`], [154], [`Aux1Reverb.HighDamp`], [0-127],
    [`01 1A`], [155], [`Aux1Reverb.Time`], [0-127],
    [`01 1B`], [156], [`Aux1Reverb.EchoFeedback`], [0-127],
    [`01 1C`], [157], [`Aux1Reverb.GateDelayTime`], [0-123],
    [`01 1D`], [158], [`Aux1Reverb.GateThresh`], [0-127],
    [`01 1E`], [159], [`Aux1Reverb.ToneGain`], [0-127],
    [`01 1F`], [160], [`Aux1Reverb.ToneFreq`], [0-127],
    [`01 20`], [161], [`Aux2Delay.Mode`], [Off/On],
    [`01 21`], [162], [`Aux2Delay.Type`], [0-4],
    [`01 22`], [163], [`Aux2Delay.Depth`], [0-127],
    [`01 23`], [164], [`Aux2Delay.ToAux1`], [0-127],
    [`01 24`], [165], [`Aux2Delay.PreHP`], [0-127],
    [`01 25`], [166], [`Aux2Delay.PreLP`], [0-127],
    [`01 26`], [167], [`Aux2Delay.Time`], [0-127],
    [`01 27`], [168], [`Aux2Delay.Feedback`], [0-127],
    [`01 28`], [169], [`Aux2Delay.HighDamp`], [0-127],
    [`01 29`], [170], [`Aux2Delay.LfoRate`], [0-123],
    [`01 2A`], [171], [`Aux2Delay.LfoDepth`], [0-127],
    [`01 2B`], [172], [`Mixer.ProgVolume`], [0-127],
    [`01 2C`], [173], [`MasterEQ.LowFreq`], [0-127],
    [`01 2D`], [174], [`MasterEQ.LowGain`], [0-127],
    [`01 2E`], [175], [`MasterEQ.MidFreq`], [0-127],
    [`01 2F`], [176], [`MasterEQ.MidGain`], [0-127],
    [`01 30`], [177], [`MasterEQ.HighFreq`], [0-127],
    [`01 31`], [178], [`MasterEQ.HighGain`], [0-127],
  ),
  caption: [The reverb, the delay, the mixer and the master EQ],
)

== The 2 auxiliary effects

`Aux1Reverb` and `Aux2Delay` are the 2 auxiliary effects of the channel strip. The 2 sends of
`ChanStrip` feed them.

`Aux1Reverb` has 12 parameters:

- `Mode` turns the reverb on or off.
- `Type` selects the reverb type.
- `Depth`, `PreHP`, `PreDelay`, `HighDamp`, `Time` and `EchoFeedback` shape the reverb.
- `GateDelayTime`, `GateThresh`, `ToneGain` and `ToneFreq` shape the gate and the tone.

`Aux2Delay` has 11 parameters:

- `Mode` turns the delay on or off.
- `Type` selects the delay type.
- `Depth`, `ToAux1`, `PreHP`, `PreLP`, `Time`, `Feedback` and `HighDamp` shape the delay.
- `LfoRate` and `LfoDepth` animate the delay.

`Aux1Reverb.GateDelayTime` and `Aux2Delay.LfoRate` end at `123`; the 2 parameters share that limit.

== The mixer and the master EQ

`Mixer.ProgVolume` sets the volume of the program. `MasterEQ` has 3 bands: a low, a mid and a high
frequency, each with its gain. The 6 parameters are values from `0` to `127`.

The master EQ follows the 2 auxiliary effects in the block. It is the last group of the Single patch
before the Arp header.
