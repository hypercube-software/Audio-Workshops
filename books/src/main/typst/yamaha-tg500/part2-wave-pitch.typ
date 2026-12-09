#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Wave, pitch and controllers", l: "chap-wave-pitch")

The bytes 81 to 124 of the normal voice select the wave, set the pitch and the level, and scale the
response to the controllers. The table gives the bulk offset and the parameter change address; 2
columns are independent, and a parameter without an address exists in the bulk only.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [81], [57], [Wave card bank], [1–2],
    [82–83], [58], [AWM card ID], [0–16383],
    [84], [60], [MIDI Control 1 pitch modulation range], [0–127],
    [85], [61], [MIDI Control 1 amplitude modulation range], [0–127],
    [86], [62], [MIDI Control 1 frequency modulation range], [0–127],
    [87–88], [63], [MIDI Control 1 cutoff range], [−127 to +127],
    [89–90], [64], [MIDI Control 1 EG bias range], [−127 to +127],
    [91], [65], [MIDI Control 2 pitch modulation range], [0–127],
    [92], [66], [MIDI Control 2 amplitude modulation range], [0–127],
    [93], [67], [MIDI Control 2 frequency modulation range], [0–127],
    [94–95], [68], [MIDI Control 2 cutoff range], [−127 to +127],
    [96–97], [69], [MIDI Control 2 EG bias range], [−127 to +127],
    [98], [70], [After touch pitch modulation range], [0–127],
    [99], [71], [After touch amplitude modulation range], [0–127],
    [100], [72], [After touch frequency modulation range], [0–127],
    [101–102], [73], [After touch cutoff range], [−127 to +127],
    [103–104], [74], [After touch EG bias range], [−127 to +127],
    [105–106], [75], [After touch pitch bend range], [−12 to +12],
    [107–108], [76], [Poly after touch switch], [Channel or key],
    [109], [77], [Pitch bend range], [0–12],
    [110], [78], [Volume low limit], [0–127],
    [111], [79], [MIDI Control 3 parameter], [0–75],
    [112], [80], [MIDI Control 3 minimum], [0–100],
    [113], [81], [MIDI Control 3 maximum], [0–100],
    [114], [82], [MIDI Control 4 parameter], [0–75],
    [115], [83], [MIDI Control 4 minimum], [0–100],
    [116], [84], [MIDI Control 4 maximum], [0–100],
    [117], [85], [Voice total level], [0–127],
    [118], [86], [Effect send level], [0–127],
    [119], [87], [Wave memory bank and reverse switch], [Preset 1, Preset 2, card, internal],
    [120–121], [88], [Wave number], [0–244],
    [122–123], [89], [Fixed mode note or note shift], [C-2 to G8, or −64 to +63],
    [124], [90], [Fine tune], [−63 to +63],
  ),
  caption: [The wave, pitch and controller parameters],
)

== The 2-byte parameters

A parameter shown with 2 offsets, such as the wave number or the cutoff range, is a 14-bit value on
2 bytes, high bits first. The 2 bytes are 1 parameter, not 2 independent parameters.

== The wave

The wave is selected by 2 fields:

- *Wave memory bank* (offset 119) selects Preset 1, Preset 2, the card or the internal wave RAM.
- *Wave number* (offsets 120 and 121) selects the wave in that bank.

The user manual numbers the waves from 1, while the protocol numbers them from 0. The table gives the
protocol range, 0 to 244. A tool converts the displayed number before it writes the wave.

The reverse switch occupies bit 2 of the bank byte. It plays the wave backwards.

== The fixed frequency mode

The offset 122 carries the fixed note or the note shift, and bit 7 of the same byte carries the
frequency fix switch. In the normal mode, the voice follows the MIDI note; in the fixed mode, it
plays the note written in the byte.

== The name and the level

The voice total level (parameter 85) scales the output of the whole voice. The effect send level
(parameter 86) sets the part of the sound sent to the effects. The *volume low limit* (parameter 78)
bounds the level that the volume controller can reach.
