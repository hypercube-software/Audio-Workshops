#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Waveform, pitch and controllers", l: "chap-wave-pitch")

The bytes 81 to 124 of the voice select the waveform, set the pitch and the level, and scale the
response to the controllers. The table gives the bulk offset and the CMD_PARAM address; 2
columns are independent, and a parameter without an address exists in the bulk only.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [81], [57], [1], [Wave card bank], [1–2],
    [82], [58], [2], [AWM card ID], [0–16383],
    [84], [60], [1], [MIDI Control 1 pitch modulation range], [0–127],
    [85], [61], [1], [MIDI Control 1 amplitude modulation range], [0–127],
    [86], [62], [1], [MIDI Control 1 frequency modulation range], [0–127],
    [87], [63], [2], [MIDI Control 1 cutoff range], [−127 to +127],
    [89], [64], [2], [MIDI Control 1 EG bias range], [−127 to +127],
    [91], [65], [1], [MIDI Control 2 pitch modulation range], [0–127],
    [92], [66], [1], [MIDI Control 2 amplitude modulation range], [0–127],
    [93], [67], [1], [MIDI Control 2 frequency modulation range], [0–127],
    [94], [68], [2], [MIDI Control 2 cutoff range], [−127 to +127],
    [96], [69], [2], [MIDI Control 2 EG bias range], [−127 to +127],
    [98], [70], [1], [After touch pitch modulation range], [0–127],
    [99], [71], [1], [After touch amplitude modulation range], [0–127],
    [100], [72], [1], [After touch frequency modulation range], [0–127],
    [101], [73], [2], [After touch cutoff range], [−127 to +127],
    [103], [74], [2], [After touch EG bias range], [−127 to +127],
    [105], [75], [2], [After touch pitch bend range], [−12 to +12],
    [107], [76], [2], [Poly after touch switch], [0 = channel, 1 = key],
    [109], [77], [1], [Pitch bend range], [0–12],
    [110], [78], [1], [Volume low limit], [0–127],
    [111], [79], [1], [MIDI Control 3 parameter], [0–75],
    [112], [80], [1], [MIDI Control 3 minimum], [0–100],
    [113], [81], [1], [MIDI Control 3 maximum], [0–100],
    [114], [82], [1], [MIDI Control 4 parameter], [0–75],
    [115], [83], [1], [MIDI Control 4 minimum], [0–100],
    [116], [84], [1], [MIDI Control 4 maximum], [0–100],
    [117], [85], [1], [Voice total level], [0–127],
    [118], [86], [1], [Effect send level], [0–127],
    [119], [87], [1], [Wave memory bank and reverse switch], [0 = Preset 1, 1 = Preset 2, 2 = card, 3 = internal],
    [120], [88], [2], [Wave number], [0–244],
    [122], [89], [2], [Fixed mode note or note shift], [C-2 to G8, or −64 to +63],
    [124], [90], [1], [Fine tune], [−63 to +63],
  ),
  caption: [The waveform, pitch and controller parameters],
)

== The waveform

The waveform field is 14 bits, encoded into 2 MIDI bytes.

- *Wave memory bank* (offset 119) selects Preset 1, Preset 2, the card or the internal wave RAM.
- *Wave number* (offset 120) selects the waveform in that bank.

The user manual numbers the waveforms from 1, while the protocol numbers them from 0. The table gives the
protocol range, 0 to 244. A tool converts the displayed number before it writes the waveform.

#figure(
  frame(
    bitfield-bytes(1,
      bits(2, fill: l_orange)[bank],
      bits(1, fill: l_green)[rev],
      bits(5, fill: l_gray)[—],
    ),
    (l_orange, [wave memory bank, bits 0–1: 0 = Preset 1, 1 = Preset 2, 2 = card, 3 = internal]),
    (l_green, [reverse switch, bit 2]),
    (l_gray, [reserved]),
  ),
  caption: [The byte 119 of the waveform],
)

The reverse switch plays the waveform backwards.

== The fixed frequency mode

#figure(
  frame(
    bitfield-bytes(1,
      bits(7, fill: l_purple)[note or shift],
      bits(1, fill: l_orange)[fix],
    ),
    (l_purple, [fixed note or note shift, bits 0–6]),
    (l_orange, [frequency fix switch, bit 7]),
  ),
  caption: [The byte 122 of the fixed frequency mode],
)

In the normal mode, the voice follows the MIDI note; in the fixed mode, it plays the note written in
the byte.

== The name and the level

The voice total level (parameter 85) scales the output of the whole voice. The effect send level
(parameter 86) sets the part of the sound sent to the effects. The *volume low limit* (parameter 78)
bounds the level that the volume controller can reach.
