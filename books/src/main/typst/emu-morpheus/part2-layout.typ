#import "../common/settings.typ": *
#import "lib.typ": *

#part("The preset")

#chapter("Preset layout", l: "chap-layout")

A preset is the complete sound of 1 layer pair: 2 waveforms, 2 filters, the 10 + 10 + 3 patchcords, the 2 LFOs, the 2
function generators and the Aux Env, in 278 words. The message that carries it also holds the name, the key range,
the crossfade settings and the 4 real-time controls.

#figure(
  frame(
    table(
      columns: (1fr,) * 8,
      stroke: 0.5pt,
      align: center + horizon,
      table.cell(fill: l_gray)[F0],
      table.cell(fill: l_gray)[18],
      table.cell(fill: l_gray)[0C],
      table.cell(fill: l_gray)[dd],
      table.cell(fill: l_gray)[01],
      table.cell(fill: l_gray)[01],
      table.cell(fill: l_gray)[ll],
      table.cell(fill: l_gray)[mm],
      table.cell(colspan: 8, fill: l_blue)[name, 12 words],
      table.cell(colspan: 8, fill: l_orange)[globals…],
      table.cell(colspan: 8, fill: l_green)[patchcords…],
      table.cell(colspan: 8, fill: l_purple)[the 2 layers],
      table.cell(fill: l_orange)[cs],
      table.cell(colspan: 7, fill: l_gray)[F7],
    ),
    (l_gray, [header]),
    (l_blue, [preset name, 24 bytes]),
    (l_orange, [globals and checksum]),
    (l_green, [modulation]),
    (l_purple, [the 2 layers]),
  ),
  caption: [A preset message],
  kind: image,
) <fig-preset-frame>

Word offset `n` starts at byte `8 + 2n` of the message. The name occupies words `0` to `11`, which is bytes `8` to
`31`; the second layer ends at word `277`, byte `562`; the checksum is byte `564` and `F7` is byte `565`.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*Word*], [*Words*], [*Content*], [*Bytes*]),
    [`0`], [`12`], [Preset name, 12 ASCII characters], [`8` to `31`],
    [`12`], [`1`], [Low Key, `0` to `127`], [`32`],
    [`13`], [`1`], [High Key, `0` to `127`], [`34`],
    [`14`], [`1`], [Bend Range, `0` to `13`, `13` = Global], [`36`],
    [`15`], [`1`], [Velocity Curve, `0` to `5`, `5` = Global], [`38`],
    [`16`], [`1`], [Keyboard Center, `0` to `127`], [`40`],
    [`17`], [`1`], [Tune Table, `0` to `5`], [`42`],
    [`18`], [`1`], [Mix Bus: Main, Sub1, FX A, FX B], [`44`],
    [`19`], [`1`], [Port Mode, `0` to `5`], [`46`],
    [`20`], [`1`], [X-Fade Mode: Off, XFade, XSwitch], [`48`],
    [`21`], [`1`], [X-Fade Direction: Primary to Secondary, or the reverse], [`50`],
    [`22`], [`1`], [X-Fade Balance, `0` to `127`], [`52`],
    [`23`], [`1`], [X-Fade Amount, `0` to `255`], [`54`],
    [`24`], [`1`], [X-Switch Point, `0` to `127`], [`56`],
    [`25`], [`30`], [10 note-on patchcords, 3 words each], [`58` to `117`],
    [`55`], [`30`], [10 real-time patchcords, 3 words each], [`118` to `177`],
    [`85`], [`3`], [3 footswitch destinations], [`178` to `183`],
    [`88`], [`5`], [Control A to D amounts, pressure amount], [`184` to `193`],
    [`93`], [`10`], [LFO 1 and LFO 2, 5 words each], [`194` to `213`],
    [`103`], [`49`], [Function Generator 1, amount and 8 segments], [`214` to `311`],
    [`152`], [`49`], [Function Generator 2, amount and 8 segments], [`312` to `409`],
    [`201`], [`7`], [Aux Env: Delay, Attack, Hold, Decay, Sustain, Release, Amount], [`410` to `423`],
    [`208`], [`35`], [Primary layer], [`424` to `493`],
    [`243`], [`35`], [Secondary layer], [`494` to `563`],
  ),
  caption: [The 278 words of a preset],
) <tab-preset-map>

The 2 layers are the subject of #cref(<chap-layers>); the patchcords, the LFOs and the function generators are the
subject of #cref(<chap-modulation>).

== The preset globals

The first 25 words are the settings shared by the 2 layers. They name the preset, bound it on the keyboard, select
its tuning table and its output, and set the way the 2 layers meet.

- *Low Key* and *Hi Key* bound the notes the preset answers. A preset that ignores part of the keyboard sets a
  narrower range.
- *Bend Range* is the pitch bend range in semitones. The value `13` follows the global bend setting.
- *Velocity Curve* selects the response to velocity. The value `5` follows the global curve.
- *Keyboard Center* is the reference point of keyboard modulation: a key above it gives a positive value, a key
  below it a negative value.
- *Tune Table* selects 1 of the 6 tuning tables of #cref(<chap-maps>).
- *Mix Bus* routes the preset to 1 of the 4 buses: Main, Sub1, FX A or FX B.
- *Port Mode* sets monophonic or polyphonic play, with a number of keys in poly mode.
- *X-Fade Mode* selects the way the 2 layers meet: *Off* disables the crossfade, *XFade* fades between the layers
  under a modulation source, and *XSwitch* selects the secondary layer when the source crosses X-Switch Point.
- *X-Fade Direction* sets the polarity: primary to secondary, or secondary to primary.
- *X-Fade Balance* sets the initial balance between the layers. The modulation adds to it, and `64` gives equal
  volume.
- *X-Fade Amount* sets the range over which the crossfade happens, and *X-Switch Point* the threshold of the
  switch, as a note number or a velocity.

The 4 *Control A* to *Control D* amounts are the depths applied to the patchcords whose source is the matching
control. The pressure amount does the same for monophonic pressure. The 4 controls are assigned to MIDI controllers
in the global settings, and their depth is set here, per preset.

== Preset references

A preset refers to 3 objects that live outside it:

- *Mix Bus* names the output bus of the preset. The effect of that bus is defined in the midimap, so a preset
  moved from 1 unit to the other keeps its bus and plays through the effect that the receiving unit has on it.
- *Waveform* names an index in the sample ROM. The index selects 1 waveform on the host unit, and the conversion maps it
  to the waveform of the other unit.
- *Filter Type* names an entry of the filter table. The frames of the filter live in ROM, so the ID is enough to
  reproduce the filter on any unit that holds the same table.

This separation is what makes a preset portable between the 2 machines: 276 of its 278 words describe settings
that both machines share, and only the 2 waveform indices depend on the ROM of the host.
