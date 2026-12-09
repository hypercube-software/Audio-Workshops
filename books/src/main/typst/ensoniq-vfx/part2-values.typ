#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Enumerated values", l: "chap-values")

The parameters of #cref(<chap-parameters>) take a number. This chapter gives the name of each value. Unless a
section says otherwise, the order is the order of the display and of the name table of the instrument.

== Touch

Page `0`, slot `1`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`SOFT1`],
    [`1`], [`SOFT2`],
    [`2`], [`SOFT3`],
    [`3`], [`SOFT4`],
    [`4`], [`MED-1`],
    [`5`], [`MED-2`],
    [`6`], [`MED-3`],
    [`7`], [`MED-4`],
    [`8`], [`FIRM1`],
    [`9`], [`FIRM2`],
    [`10`], [`FIRM3`],
    [`11`], [`FIRM4`],
    [`12`], [`HARD1`],
    [`13`], [`HARD2`],
    [`14`], [`HARD3`],
    [`15`], [`HARD4`],
  ),
  caption: [The Touch curves],
) <tab-values-touch>

The 16 values form 4 groups of 4: `SOFT1` to `SOFT4`, `MED-1` to `MED-4`, `FIRM1` to `FIRM4` and `HARD1` to
`HARD4`, from the lightest to the stiffest touch.

== MIDI Mode

Page `3`, slot `3`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`OMNI`],
    [`1`], [`POLY`],
    [`2`], [`MULTI`],
    [`3`], [`MONO A`],
    [`4`], [`MONO B`],
  ),
  caption: [The MIDI modes],
) <tab-values-midi-mode>

== Pitch Table

Page `11`, slot `4` and page `1`, slot `5`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`SYSTEM`],
    [`1`], [`ALL-C4`],
    [`2`], [`CUSTOM`],
  ),
  caption: [The pitch tables],
) <tab-values-pitch-table>

== Filters

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Page*], [*Value*], [*Name*]),
    [`13`], [`0`], [`LO-PASS/2`],
    [`13`], [`1`], [`LO-PASS/3`],
    [`14`], [`0`], [`HI-PASS/2`],
    [`14`], [`1`], [`HI-PASS/1`],
    [`14`], [`2`], [`LO-PASS/2`],
    [`14`], [`3`], [`LO-PASS/1`],
  ),
  caption: [The filter types],
) <tab-values-filters>

== LFO waveshape

Page `19`, slot `1`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`TRIANGLE`],
    [`1`], [`SINE`],
    [`2`], [`SINE/TRI`],
    [`3`], [`POS/SIN`],
    [`4`], [`POS/TRI`],
    [`5`], [`SAWTOOTH`],
    [`6`], [`SQUARE`],
  ),
  caption: [The LFO waveshapes],
) <tab-values-lfo>

== Envelope Mode

Pages `22`, `25` and `28`, slot `3`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`NORMAL`],
    [`1`], [`FINISH`],
    [`2`], [`REPEAT`],
  ),
  caption: [The envelope modes],
) <tab-values-envelope-mode>

== Glide Mode

Page `12`, slot `3`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`NONE`],
    [`1`], [`PEDAL`],
    [`2`], [`MONO`],
    [`3`], [`LEGATO`],
    [`4`], [`TRIGGER`],
  ),
  caption: [The glide modes],
) <tab-values-glide>

== Output destination

Page `16`, slot `2`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`DRY`],
    [`1`], [`FX1`],
    [`2`], [`FX2`],
  ),
  caption: [The output destinations],
) <tab-values-output>

== Voice priority

Page `17`, slot `2`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`LO`],
    [`1`], [`MED`],
    [`2`], [`HI`],
  ),
  caption: [The voice priorities],
) <tab-values-priority>

== Delay multiplier

Page `5`, slot `3`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`X1`],
    [`1`], [`X2`],
    [`2`], [`X4`],
    [`3`], [`X8`],
  ),
  caption: [The delay multipliers],
) <tab-values-delay>

== Wave class

Page `7`, slot `1`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Class*]),
    [`0`], [`STRING-SOUND`],
    [`1`], [`BRASS-SOUND`],
    [`2`], [`BASS-SOUND`],
    [`3`], [`BREATH-SOUND`],
    [`4`], [`TUNED-PERCUS`],
    [`5`], [`PERCUSSION`],
    [`6`], [`TRANSWAVE`],
    [`7`], [`WAVEFORM`],
    [`8`], [`INHARMONIC`],
    [`9`], [`MULTI-WAVE`],
  ),
  caption: [The waveform classes],
) <tab-values-waveform-class>

== MIDI Program Change enable

Page `4`, slot `5`.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`OFF`],
    [`1`], [`ON`],
    [`2`], [`NEW`],
  ),
  caption: [The Program Change settings],
) <tab-values-prog-change>

== FS1 and FS2

Page `0`, slots `4` and `5`.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Value*], [*FS1*], [*FS2*]),
    [`0`], [`UNUSED`], [`SUSTAIN`],
    [`1`], [`SOSTENU`], [`PATCH R`],
    [`2`], [`PATCH L`], [—],
    [`3`], [`ADVANCE`], [—],
    [`4`], [undefined], [—],
  ),
  caption: [The footswitch configurations],
) <tab-values-footswitch>

== Effect values

The *FX2 mode* row of the effect tables:

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`NORMAL`],
    [`1`], [`STEREO.SEND`],
    [`2`], [`LEFT.WET/RIGHT.DRY`],
  ),
  caption: [The FX2 modes],
) <tab-values-fx2-mode>

The effect tables of #cref(<chap-effects>) give the range `0` to `1` for this row, and the manual lists the 3
names above. The third name is `LEFT.WET/RIGHT.DRY`.

The *Motor mode* row of the 2 rotary speaker sets:

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`CONTIN`],
    [`1`], [`SWITCH`],
    [`2`], [`TOGGLE`],
  ),
  caption: [The motor modes],
) <tab-values-motor>

The *Reverb high frequency cut switch* row:

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`OFF`],
    [`1`], [`ON`],
  ),
  caption: [The reverb high frequency cut switch],
) <tab-values-reverb-cut>

== Keyboard tracking curves
The keyboard tracking parameter uses 16 curves. An envelope exposes the first 10.

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [`0`], [`QUIKRISE`],
    [`1`], [`CONVEX-1`],
    [`2`], [`CONVEX-2`],
    [`3`], [`CONVEX-3`],
    [`4`], [`LINEAR`],
    [`5`], [`CONCAVE1`],
    [`6`], [`CONCAVE2`],
    [`7`], [`CONCAVE3`],
    [`8`], [`CONCAVE4`],
    [`9`], [`LATERISE`],
    [`10`], [`QUANT-32`],
    [`11`], [`QUANT-16`],
    [`12`], [`QUANT-08`],
    [`13`], [`QUANT-04`],
    [`14`], [`QUANT-02`],
    [`15`], [`SMOOTHER`],
  ),
  caption: [The keyboard tracking curves],
) <tab-values-curves>

== Modulation sources

The modulation source parameter uses the 16 values of #cref(<tab-mod-sources>), from `LFO` to `*OFF*`.
