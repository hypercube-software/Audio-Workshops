#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Effects", l: "chap-effects")

The ESP runs 1 of 22 effect types. A type selects a set of parameters, and the 8 parameter bytes of the program
hold their values. The type is a parameter from `0` to `21`, on page `29`, slots `0` and `1`; a host writes it
before the other parameters, because a change of type reloads the defaults.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Type*], [*Name*], [*Parameter set*]),
    [`0`], [`LARGE.HALL.REVRB`], [Hall Reverb],
    [`1`], [`ROOM.REVERB.1`], [Hall Reverb],
    [`2`], [`DYNAMIC.REVERB`], [Dynamic Reverb],
    [`3`], [`8-VOICE.CHORUS.1`], [Multi-Voice Chorus],
    [`4`], [`CHORUS+REVERB.1`], [Chorus and Reverb],
    [`5`], [`FLANGER+REVERB.1`], [Flanger and Reverb],
    [`6`], [`SMALL.HALL.REVRB`], [Hall Reverb],
    [`7`], [`ROOM.REVERB.2`], [Hall Reverb],
    [`8`], [`CHORUS+REVERB.2`], [Chorus and Reverb],
    [`9`], [`FLANGER+REVERB.2`], [Flanger and Reverb],
    [`10`], [`DELAY+REVERB.1`], [Delay and Reverb],
    [`11`], [`DELAY+REVERB.2`], [Delay and Reverb],
    [`12`], [`FLANGE+DLY+REV.1`], [Flanger, Delay, and Reverb],
    [`13`], [`FLANGE+DLY+REV.2`], [Flanger, Delay, and Reverb],
    [`14`], [`ROTO-SPKR+DELAY`], [Rotary Speaker Simulator],
    [`15`], [`CONCERT REVERB`], [Hall and Room Reverb],
    [`16`], [`WARM CHAMBER`], [Hall and Room Reverb],
    [`17`], [`GATED+ROOM.VERBS`], [Gated and Room Reverb],
    [`18`], [`DIRTY-ROTO+DELAY`], [Rotary Speaker Simulator with Distortion],
    [`19`], [`DYNAMIC.HALL`], [Dynamic Reverb],
    [`20`], [`8-VOICE.CHORUS.2`], [Multi-Voice Chorus],
    [`21`], [`DLY+FLANGE+HALL`], [Flanger, Delay, and Reverb],
  ),
  caption: [The 22 effect types],
) <tab-effect-types>

The tables below give, for each set, the pages and slots of the parameters. A row *undefined* names no
parameter. When a parameter admits several slots, the host uses the largest one.

The effect type is common to every set: page `29`, slots `0` and `1`, value `0` to `21`. The 2 mix levels are
FX1 on page `29`, slot `4`, and FX2 on page `29`, slot `5`.

== Hall Reverb

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2`], [`0` to `99`], [Decay time],
    [`29`], [`3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Reverb FX1 mix],
    [`29`], [`5`], [`0` to `127`], [Reverb FX2 mix],
    [`30`], [`0, 1`], [], [undefined],
    [`30`], [`2`], [`0` to `250`], [Pre-delay time],
    [`30`], [`3`], [], [undefined],
    [`30`], [`4, 5`], [`0` to `127`], [Early reflection],
    [`31`], [`0`], [], [undefined],
    [`31`], [`1, 2`], [`0` to `1`], [FX2 mode],
    [`31`], [`3`], [], [undefined],
    [`31`], [`4, 5`], [`0` to `99`], [High frequency damping],
  ),
  caption: [Hall Reverb],
) <tab-effect-hall>

== Dynamic Reverb

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2, 3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Reverb FX1 mix],
    [`29`], [`5`], [`0` to `127`], [Reverb FX2 mix],
    [`30`], [`0, 1`], [`-128` to `127`], [Decay modulation amount],
    [`30`], [`2`], [`0` to `250`], [Pre-delay time],
    [`30`], [`3`], [`0` to `11`], [Decay modulation source],
    [`30`], [`4, 5`], [`0` to `127`], [Early reflection],
    [`31`], [`0`], [], [undefined],
    [`31`], [`1, 2`], [`0` to `1`], [FX2 mode],
    [`31`], [`3`], [], [undefined],
    [`31`], [`4, 5`], [`0` to `99`], [High frequency damping],
  ),
  caption: [Dynamic Reverb],
) <tab-effect-dynamic>

== Multi-Voice Chorus

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2, 3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Chorus FX1 mix],
    [`29`], [`5`], [`0` to `127`], [Chorus FX2 mix],
    [`30`], [`0`], [`0` to `99`], [Chorus rate],
    [`30`], [`1`], [`0` to `127`], [Chorus depth],
    [`30`], [`2`], [`0` to `100`], [Chorus delay time],
    [`30`], [`3`], [`-128` to `127`], [Chorus feedback],
    [`30`], [`4, 5`], [], [undefined],
    [`31`], [`0`], [], [undefined],
    [`31`], [`1, 2`], [`0` to `1`], [FX2 mode],
    [`31`], [`3` to `5`], [], [undefined],
  ),
  caption: [Multi-Voice Chorus],
) <tab-effect-chorus>

== Chorus and Reverb

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2, 3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Chorus FX1 to Reverb mix],
    [`29`], [`5`], [`0` to `127`], [Reverb FX2 mix],
    [`30`], [`0`], [`0` to `99`], [Chorus rate],
    [`30`], [`1`], [`0` to `127`], [Chorus depth],
    [`30`], [`2`], [`0` to `250`], [Chorus delay time],
    [`30`], [`3`], [`-128` to `127`], [Chorus rate modulation amount],
    [`30`], [`4`], [`-128` to `127`], [Chorus depth modulation amount],
    [`30`], [`5`], [`0` to `127`], [Chorus mix],
    [`31`], [`0, 1`], [`0` to `1`], [LFO waveshape],
    [`31`], [`2`], [`0` to `11`], [Chorus modulation source],
    [`31`], [`3`], [], [undefined],
    [`31`], [`4, 5`], [`0` to `1`], [Reverb high frequency cut switch],
  ),
  caption: [Chorus and Reverb],
) <tab-effect-chorus-reverb>

== Flanger and Reverb

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2, 3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Flanger FX1 to Reverb mix],
    [`29`], [`5`], [`0` to `127`], [Reverb FX2 mix],
    [`30`], [`0`], [`0` to `99`], [Flanger rate],
    [`30`], [`1`], [`0` to `127`], [Flanger minimum],
    [`30`], [`2`], [`0` to `127`], [Flanger maximum],
    [`30`], [`3`], [`0` to `11`], [Flanger rate modulation source],
    [`30`], [`4`], [`-128` to `127`], [Flanger minimum modulation amount],
    [`30`], [`5`], [`-128` to `127`], [Flanger maximum modulation amount],
    [`31`], [`0`], [`0` to `15`], [Flanger mix level],
    [`31`], [`1`], [], [undefined],
    [`31`], [`2`], [`-128` to `127`], [Flanger feedback],
    [`31`], [`3`], [], [undefined],
    [`31`], [`4, 5`], [`0` to `1`], [Reverb high frequency cut switch],
  ),
  caption: [Flanger and Reverb],
) <tab-effect-flanger-reverb>

== Delay and Reverb

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2, 3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Delay FX1 to Reverb mix],
    [`29`], [`5`], [`0` to `127`], [Reverb FX2 mix],
    [`30`], [`0`], [`0` to `250`], [Delay time],
    [`30`], [`1`], [`-128` to `127`], [Delay regeneration],
    [`30`], [`2`], [], [undefined],
    [`30`], [`3`], [`-128` to `127`], [Delay time modulation amount],
    [`30`], [`4`], [`-128` to `127`], [Delay regeneration modulation amount],
    [`30`], [`5`], [`0` to `127`], [Delay mix],
    [`31`], [`0, 1`], [], [undefined],
    [`31`], [`2`], [`0` to `11`], [Delay modulation source],
    [`31`], [`3`], [], [undefined],
    [`31`], [`4, 5`], [`0` to `1`], [Reverb high frequency cut switch],
  ),
  caption: [Delay and Reverb],
) <tab-effect-delay-reverb>

== Flanger, Delay, and Reverb

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2, 3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Flanger and Delay FX1 to Reverb mix],
    [`29`], [`5`], [`0` to `127`], [Reverb FX2 mix],
    [`30`], [`0`], [`0` to `99`], [Flanger rate],
    [`30`], [`1`], [`0` to `127`], [Flanger minimum],
    [`30`], [`2`], [`0` to `127`], [Flanger maximum],
    [`30`], [`3`], [`-128` to `127`], [Flanger feedback],
    [`30`], [`4, 5`], [], [undefined],
    [`31`], [`0`], [`0` to `200`], [Delay time],
    [`31`], [`1`], [`-128` to `127`], [Delay regeneration],
    [`31`], [`2`], [`0` to `127`], [Delay mix],
    [`31`], [`3`], [], [undefined],
    [`31`], [`4, 5`], [`0` to `1`], [Reverb high frequency cut switch],
  ),
  caption: [Flanger, Delay, and Reverb],
) <tab-effect-flanger-delay>

== Rotary Speaker Simulator

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2`], [`0` to `250`], [Delay time],
    [`29`], [`3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Rotating speaker FX1 to Delay mix],
    [`29`], [`5`], [`0` to `127`], [Delay FX2 mix],
    [`30`], [`0`], [`0` to `99`], [Rotor speed low],
    [`30`], [`1`], [`0` to `99`], [Rotor speed high],
    [`30`], [`2`], [`0` to `1`], [Lo-rotor switch],
    [`30`], [`3, 4`], [`0` to `11`], [Rotor speed modulation source],
    [`30`], [`5`], [`0` to `2`], [Motor mode],
    [`31`], [`0`], [`0` to `100`], [Feedback lag],
    [`31`], [`1`], [], [undefined],
    [`31`], [`2`], [`-128` to `127`], [Delay repeats],
    [`31`], [`3`], [`-128` to `127`], [Feedback lag amount],
    [`31`], [`4, 5`], [`0` to `127`], [Stereo width],
  ),
  caption: [Rotary Speaker Simulator],
) <tab-effect-rotary>

== Hall and Room Reverb

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2, 3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Reverb FX1 mix],
    [`29`], [`5`], [`0` to `127`], [Reverb FX2 mix],
    [`30`], [`0`], [], [undefined],
    [`30`], [`1`], [`0` to `127`], [Diffusion],
    [`30`], [`2`], [`0` to `250`], [Pre-delay time],
    [`30`], [`3, 4`], [`0` to `127`], [Early reflection level],
    [`30`], [`5`], [`0` to `200`], [Early reflection time],
    [`31`], [`0`], [], [undefined],
    [`31`], [`1, 2`], [`0` to `1`], [FX2 mode],
    [`31`], [`3`], [`-128` to `127`], [Low frequency decay],
    [`31`], [`4, 5`], [`0` to `99`], [High frequency damping],
  ),
  caption: [Hall and Room Reverb],
) <tab-effect-hall-room>

== Gated and Room Reverb

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2, 3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Reverb FX1 mix],
    [`29`], [`5`], [`0` to `127`], [Reverb FX2 mix],
    [`30`], [`0`], [`0` to `200`], [Gate time],
    [`30`], [`1`], [`0` to `100`], [Slope],
    [`30`], [`2`], [`0` to `127`], [Threshold],
    [`30`], [`3, 4`], [`0` to `200`], [Pre-delay time],
    [`30`], [`5`], [`0` to `200`], [Release time],
    [`31`], [`0`], [], [undefined],
    [`31`], [`1, 2`], [`0` to `250`], [Pre-delay time],
    [`31`], [`3`], [], [undefined],
    [`31`], [`4, 5`], [`0` to `99`], [High frequency damping],
  ),
  caption: [Gated and Room Reverb],
) <tab-effect-gated>

== Rotary Speaker Simulator with Distortion

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*]),
    [`29`], [`2`], [`0` to `250`], [Delay time],
    [`29`], [`3`], [], [undefined],
    [`29`], [`4`], [`0` to `127`], [Rotating speaker FX1 to Delay mix],
    [`29`], [`5`], [`0` to `127`], [Delay FX2 mix],
    [`30`], [`0`], [`0` to `99`], [Rotor speed low],
    [`30`], [`1`], [`0` to `99`], [Rotor speed high],
    [`30`], [`2`], [`0` to `15`], [Overdrive],
    [`30`], [`3, 4`], [`0` to `11`], [Rotor speed modulation source],
    [`30`], [`5`], [`0` to `2`], [Motor mode],
    [`31`], [`0`], [`0` to `100`], [Feedback lag],
    [`31`], [`1`], [], [undefined],
    [`31`], [`2`], [`-128` to `127`], [Delay repeats],
    [`31`], [`3`], [`-128` to `127`], [Feedback lag amount],
    [`31`], [`4, 5`], [`0` to `15`], [Low rotor volume],
  ),
  caption: [Rotary Speaker Simulator with Distortion],
) <tab-effect-rotary-distortion>

The values of the *FX2 mode*, *Motor mode* and *Reverb high frequency cut switch* rows are named in the tables
of #cref(<chap-values>).
