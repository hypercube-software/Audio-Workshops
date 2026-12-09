#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Parameter map", l: "chap-parameters")

The `CMD_PARAM` command of #cref(<chap-commands>) addresses 1 parameter with 3 numbers: the voice, the page and
the slot. The voice runs from `0` to `5`, the page from `0` to `38` and the slot from `0` to `5`.

A row marked *undefined* names no parameter. A host does not write it. When a parameter admits several slots,
the host uses the largest one: a row `4,5` is written on slot `5`.

The value is a 16-bit integer, big-endian. Its meaning and its range are those of the parameter. The
enumerated values are named in #cref(<chap-values>).

== Master

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*], [*Note*]),
    [`0`], [`0`], [`-128` to `127`], [Master Tune], [],
    [`0`], [`1`], [`0` to `15`], [Touch], [The 16 velocity curves],
    [`0`], [`2`], [`0` to `12`], [System Bend Range], [],
    [`0`], [`3`], [], [undefined], [],
    [`0`], [`4`], [`0` to `4`], [FS1 auxiliary footswitch configuration], [`UNUSED`, `SOSTENU`, `PATCH L`, `ADVANCE`],
    [`0`], [`5`], [`0` to `1`], [FS2 footswitch configuration], [`SUSTAIN`, `PATCH R`],
    [`1`], [`0`], [], [undefined], [],
    [`1`], [`1`], [`0` to `1`], [Slider mode], [`NORMAL`, `TIMBRE`],
    [`1`], [`2`], [`0` to `1`], [CV pedal configuration], [`VOL`, `MOD`],
    [`1`], [`3`], [], [undefined], [],
    [`1`], [`4`], [], [undefined], [],
    [`1`], [`5`], [`0` to `1`], [System pitch table], [`CUSTOM`, `NORMAL`],
    [`2`], [`0`], [`0` to `127`], [Maximum keyboard velocity], [],
    [`2`], [`1`], [`0` to `1`], [MIDI track naming], [Alternate slot 2],
    [`2`], [`2`], [`0` to `1`], [MIDI track naming], [Use slot 2],
    [`2`], [`3`], [`0` to `1`], [Voice muting], [Alternate slot 4],
    [`2`], [`4`], [`0` to `1`], [Voice muting], [Use slot 4],
    [`2`], [`5`], [`0` to `1`], [Keyboard naming], [],
  ),
  caption: [The Master pages],
) <tab-pages-master>

Page `2` was added in OS 2.00. The page numbers of the v2.10 manual already include the shift that the new page
introduced.

== MIDI Control and Program Control

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*], [*Note*]),
    [`3`], [`0`], [`0` to `15`], [MIDI base channel], [`0` = channel 1, `15` = channel 16],
    [`3`], [`1`], [], [undefined], [],
    [`3`], [`2`], [`0` to `1`], [MIDI send channel], [`BASE`, `TRACK`],
    [`3`], [`3`], [`0` to `4`], [MIDI mode], [`OMNI`, `POLY`, `MULTI`, `MONO A`, `MONO B`],
    [`3`], [`4`], [`0` to `2`], [MIDI transpose], [`SEND`, `RECV`, `BOTH`],
    [`3`], [`5`], [`0` to `95`], [External controller number], [`XCTRL`, `0` to `95`],
    [`4`], [`0`], [`0` to `1`], [MIDI loop switch], [`OFF`, `ON`],
    [`4`], [`1`], [`0` to `1`], [SysEx enable], [`OFF`, `ON`],
    [`4`], [`2`], [`0` to `1`], [Song Select enable], [`OFF`, `ON`],
    [`4`], [`3`], [], [undefined], [],
    [`4`], [`4`], [`0` to `1`], [Controllers enable], [`OFF`, `ON`],
    [`4`], [`5`], [`0` to `2`], [Program Change enable], [`OFF`, `ON`, `NEW`],
    [`5`], [`0`], [], [undefined], [],
    [`5`], [`1`], [`0` to `1`], [Pitch table enable], [],
    [`5`], [`2`], [`0` to `13`], [Program bend range], [`13` = global],
    [`5`], [`3`], [`0` to `3`], [Delay multiplier], [`X1`, `X2`, `X4`, `X8`],
    [`5`], [`4`], [`0` to `99`], [Program restrike], [],
    [`5`], [`5`], [`0` to `99`], [Program glide time], [],
  ),
  caption: [The MIDI Control and Program Control pages],
) <tab-pages-midi>

The base channel travels as `0` to `15`, and the panel displays it from 1 to 16. The external controller takes
the number of a MIDI controller, so the value follows the range of CC numbers.

== Mod Mixer and Select Voice

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*], [*Note*]),
    [`6`], [`0`], [], [undefined], [],
    [`6`], [`1`], [`0` to `15`], [Mod Mixer source 1], [],
    [`6`], [`2`], [`0` to `15`], [Mod Mixer source 2], [],
    [`6`], [`3`], [], [undefined], [],
    [`6`], [`4`], [`0` to `15`], [Mod Mixer scaler], [],
    [`6`], [`5`], [`0` to `15`], [Mod Mixer shape], [],
    [`38`], [`0`], [`0` to `2`], [Voice 1 status], [`OFF`, `ON`, `SOLO`],
    [`38`], [`1`], [`0` to `2`], [Voice 2 status], [`OFF`, `ON`, `SOLO`],
    [`38`], [`2`], [`0` to `2`], [Voice 3 status], [`OFF`, `ON`, `SOLO`],
    [`38`], [`3`], [`0` to `2`], [Voice 4 status], [`OFF`, `ON`, `SOLO`],
    [`38`], [`4`], [`0` to `2`], [Voice 5 status], [`OFF`, `ON`, `SOLO`],
    [`38`], [`5`], [`0` to `2`], [Voice 6 status], [`OFF`, `ON`, `SOLO`],
  ),
  caption: [The Mod Mixer and Select Voice pages],
) <tab-pages-mixer>

Page `38` has no sub-page. Its 6 slots select the status of the 6 voices.

== Waveform

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*], [*Note*]),
    [`7`], [`0`], [`0` to `108`], [Wave name], [The number of the waveform],
    [`7`], [`1`], [`0` to `9`], [Wave class], [See #cref(<chap-waveforms>)],
    [`7`], [`2`], [`0` to `251`], [Delay time], [`251` = key up],
    [`7`], [`3`], [`0` to `127`], [Wave start], [Sampled classes],
    [`7`], [`4`], [`-127` to `127`], [Wave velocity start modulation], [Sampled classes],
    [`7`], [`5`], [`0` to `1`], [Wave direction], [`FORWARD`, `REVERSE`, sampled classes],
    [`8`], [`3`], [], [undefined], [],
    [`8`], [`4`], [`0` to `15`], [Wave modulation source], [`TRANSWAVE`, class 6],
    [`8`], [`5`], [`-127` to `127`], [Wave modulation amount], [`TRANSWAVE`, class 6],
    [`9`], [`3`], [], [undefined], [`WAVEFORM` and `INHARMONIC` classes],
    [`9`], [`4`], [], [undefined], [],
    [`9`], [`5`], [], [undefined], [],
    [`10`], [`3`], [`0` to `243`], [Loop waveform start], [`MULTI-WAVE`, class 9],
    [`10`], [`4`], [`1` to `243`], [Loop length], [`MULTI-WAVE`, class 9],
    [`10`], [`5`], [`0` to `1`], [Loop direction], [`FORWARD`, `REVERSE`],
  ),
  caption: [The Wave pages],
) <tab-pages-waveform>

The first 3 parameters, the name, the class and the delay, are always returned on page `7`. A host writes them
on the page that matches the waveform class:

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Class*], [*Page used for the write*]),
    [`0` to `5`, sampled waveforms], [`7`],
    [`6`, `TRANSWAVE`], [`8`],
    [`7` and `8`, `WAVEFORM` and `INHARMONIC`], [`9`],
    [`9`, `MULTI-WAVE`], [`10`],
  ),
  caption: [The write page of a waveform class],
) <tab-waveform-pages>

The class is written before the other parameters of the page: a change of class resets the slots that follow to
their default values. The slots that the class does not define are ignored.

== Pitch and Pitch Mod

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*], [*Note*]),
    [`11`], [`0`], [`-4` to `4`], [Pitch octave], [],
    [`11`], [`1`], [`-12` to `12`], [Pitch semitone], [],
    [`11`], [`2`], [`-127` to `127`], [Pitch fine tune], [],
    [`11`], [`3`], [], [undefined], [],
    [`11`], [`4`], [`0` to `2`], [Pitch table type], [`SYSTEM`, `ALL-C4`, `CUSTOM`],
    [`11`], [`5`], [], [undefined], [],
    [`12`], [`0`], [], [undefined], [],
    [`12`], [`1`], [`0` to `15`], [Pitch modulation source], [],
    [`12`], [`2`], [`-99` to `99`], [Pitch modulation amount], [],
    [`12`], [`3`], [`0` to `4`], [Glide mode], [`NONE`, `PEDAL`, `MONO`, `LEGATO`, `TRIGGER`],
    [`12`], [`4`], [`-127` to `127`], [Pitch Env1 modulation amount], [],
    [`12`], [`5`], [`-127` to `127`], [Pitch LFO modulation amount], [],
  ),
  caption: [The Pitch and Pitch Mod pages],
) <tab-pages-pitch>

== Filters

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*], [*Note*]),
    [`13`], [`0`], [`0` to `1`], [Filter 1 type], [`LO-PASS/2`, `LO-PASS/3`],
    [`13`], [`1`], [`0` to `127`], [Filter 1 cutoff], [],
    [`13`], [`2`], [`-127` to `127`], [Filter 1 keyboard tracking], [],
    [`13`], [`3`], [`0` to `15`], [Filter 1 modulation source], [],
    [`13`], [`4`], [`-127` to `127`], [Filter 1 modulation amount], [],
    [`13`], [`5`], [`-127` to `127`], [Filter 1 Env2 modulation amount], [],
    [`14`], [`0`], [`0` to `3`], [Filter 2 type], [`HI-PASS/2`, `HI-PASS/1`, `LO-PASS/2`, `LO-PASS/1`],
    [`14`], [`1`], [`0` to `127`], [Filter 2 cutoff], [],
    [`14`], [`2`], [`-127` to `127`], [Filter 2 keyboard tracking], [],
    [`14`], [`3`], [`0` to `15`], [Filter 2 modulation source], [],
    [`14`], [`4`], [`-127` to `127`], [Filter 2 modulation amount], [],
    [`14`], [`5`], [`-127` to `127`], [Filter 2 Env2 modulation amount], [],
  ),
  caption: [The Filters pages],
) <tab-pages-filters>

Filter 1 is always low-pass, with 2 or 3 poles. Filter 2 is high-pass or low-pass, with 1 or 2 poles.

== Output

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*], [*Note*]),
    [`15`], [`0`], [`0` to `127`], [Volume], [],
    [`15`], [`1`], [`0` to `15`], [Volume modulation source], [],
    [`15`], [`2`], [`-127` to `127`], [Volume modulation amount], [],
    [`15`], [`3`], [`-128` to `127`], [Keyboard scaling amount], [`-128` = `ZONE`],
    [`15`], [`4`], [], [undefined], [],
    [`15`], [`5`], [`21` to `108`], [Scaling key range], [],
    [`16`], [`0`], [], [undefined], [],
    [`16`], [`1`], [], [undefined], [],
    [`16`], [`2`], [`0` to `2`], [Output destination], [`DRY`, `FX1`, `FX2`],
    [`16`], [`3`], [`0` to `127`], [Pan], [],
    [`16`], [`4`], [`0` to `15`], [Pan modulation source], [],
    [`16`], [`5`], [`-127` to `127`], [Pan modulation amount], [],
    [`17`], [`0`], [`0` to `1`], [Voice pre-gain switch], [],
    [`17`], [`1`], [], [undefined], [],
    [`17`], [`2`], [`0` to `2`], [Voice priority], [`LO`, `MED`, `HI`],
    [`17`], [`3`], [], [undefined], [],
    [`17`], [`4`], [], [undefined], [],
    [`17`], [`5`], [`-127` to `127`], [Voice velocity threshold], [],
  ),
  caption: [The Output pages],
) <tab-pages-output>

The value `-128` of the keyboard scaling amount enables the mode `ZONE`. The scaling key range holds the low
and the high key of the zone.

== LFO and Noise

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr, 1fr),
    head([*Page*], [*Slot*], [*Range*], [*Parameter*], [*Note*]),
    [`18`], [`0`], [`0` to `99`], [LFO rate], [],
    [`18`], [`1`], [`0` to `15`], [LFO rate modulation source], [],
    [`18`], [`2`], [`-127` to `127`], [LFO rate modulation amount], [],
    [`18`], [`3`], [`0` to `127`], [LFO depth], [],
    [`18`], [`4`], [`0` to `15`], [LFO depth modulation source], [],
    [`18`], [`5`], [`0` to `99`], [LFO delay], [],
    [`19`], [`0`], [], [undefined], [],
    [`19`], [`1`], [`0` to `6`], [LFO waveshape], [`TRIANGLE` to `SQUARE`],
    [`19`], [`2`], [`0` to `1`], [LFO restart switch], [],
    [`19`], [`3`], [], [undefined], [],
    [`19`], [`4`], [], [undefined], [],
    [`19`], [`5`], [`0` to `127`], [Noise source rate], [],
  ),
  caption: [The LFO and Noise pages],
) <tab-pages-lfo>

== Envelopes

Each envelope occupies 3 consecutive pages: the levels, the times and the control settings.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Envelope*], [*Levels*], [*Times*], [*Control*]),
    [Env1], [`20`], [`21`], [`22`],
    [Env2], [`23`], [`24`], [`25`],
    [Env3], [`26`], [`27`], [`28`],
  ),
  caption: [The pages of the 3 envelopes],
) <tab-envelope-pages>

The order of the fields is the same for the 3 envelopes.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr, 1fr),
    head([*Group*], [*Slot*], [*Parameter*], [*Range*]),
    [Levels], [`0`], [undefined], [],
    [Levels], [`1`], [Initial level], [`0` to `127`],
    [Levels], [`2`], [Peak level], [`0` to `127`],
    [Levels], [`3`], [Breakpoint 1 level], [`0` to `127`],
    [Levels], [`4`], [Breakpoint 2 level], [`0` to `127`],
    [Levels], [`5`], [Sustain level], [`0` to `127`],
    [Times], [`0`], [undefined], [],
    [Times], [`1`], [Attack time], [`0` to `99`],
    [Times], [`2`], [Decay 1 time], [`0` to `99`],
    [Times], [`3`], [Decay 2 time], [`0` to `99`],
    [Times], [`4`], [Decay 3 time], [`0` to `99`],
    [Times], [`5`], [Release time], [`-100` to `99`],
    [Control], [`0`], [Keyboard tracking], [`-127` to `127`],
    [Control], [`1`], [undefined], [],
    [Control], [`2`], [Velocity curve], [`0` to `9`],
    [Control], [`3`], [Mode], [`0` to `2`],
    [Control], [`4`], [Level velocity sensitivity], [`0` to `127`],
    [Control], [`5`], [Attack time velocity sensitivity], [`0` to `127`],
  ),
  caption: [The fields of an envelope],
) <tab-envelope-fields>

The velocity curve of an envelope exposes the first 10 tracking curves only. The 16 curves of the keyboard
tracking are listed in #cref(<chap-values>).

== Effect pages

The pages `29` to `31` depend on the effect type. The generic layout is:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Page*], [*Slot*], [*Role*]),
    [`29`], [`0, 1`], [Effect type, `0` to `21`],
    [`29`], [`2, 3`], [Parameters of the effect],
    [`29`], [`4`], [FX1 mix],
    [`29`], [`5`], [FX2 mix],
    [`30`], [`0` to `5`], [Parameters of the effect],
    [`31`], [`0` to `5`], [Parameters of the effect],
  ),
  caption: [The generic layout of the effect pages],
) <tab-effect-pages>

The effect type is written before the other parameters: a change of type reloads the default parameters.
#cref(<chap-effects>) gives the table of each type.
