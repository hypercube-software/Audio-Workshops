#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Parameter change", l: "chap-parameter-change")

The Parameter Change writes 1 logical byte of a user sound or of the current group. It is the write path of the
protocol: it changes the memory at once, it works with the memory protection on, and it answers nothing.

== Frame

#figure(
  frame(
    bytefield(
      bpr: 88,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 08],
      bytes(1, fill: l_gray)[01],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_green)[pp],
      bytes(1, fill: l_orange)[oo],
      bytes(1, fill: l_purple)[hh],
      bytes(1, fill: l_purple)[ll],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [type 0 and device ID]),
    (l_green, [parameter number]),
    (l_orange, [offset in the parameter]),
    (l_purple, [value, 2 nibbles]),
  ),
  caption: [A Parameter Change],
) <fig-parameter-change>

#kfigure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Offset*], [*Field*], [*Meaning*]),
        [`0x05`], [`0n`], [Type 0 and device ID `n`],
        [`0x06`], [`pp`], [Parameter number, see below],
        [`0x07`], [`oo`], [Offset inside the parameter, see below],
        [`0x08`], [`hh`], [High nibble of the value],
        [`0x09`], [`ll`], [Low nibble of the value],
    ),
    caption: [The arguments of a Parameter Change],
)

The value is `(hh << 4) | ll`, the same nibble pair as in a Bulk Dump. The frame below writes `J`, the ASCII code
`0x4A`, as the first character of the name of the sound 0:

#figure(
  frame(
    bytefield(
      bpr: 88,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 08],
      bytes(1, fill: l_gray)[01],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_green)[00],
      bytes(1, fill: l_orange)[00],
      bytes(1, fill: l_purple)[04],
      bytes(1, fill: l_purple)[0A],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [type 0, device ID 0]),
    (l_green, [parameter 00, the name of the sound 0]),
    (l_orange, [offset 00, the first character]),
    (l_purple, [value 04 0A, the character J]),
  ),
  caption: [Writing the first character of a sound name],
)

== Parameter numbers

The parameter number `pp` selects the object, and the offset `oo` the position inside it:

#figure(
    ptable(
        columns: (auto, auto, auto, 1fr),
        head([*`pp`*], [*Range*], [*`oo`*], [*Target*]),
        [`00` to `13`], [sound `pp`], [`0` to `9`], [Character `oo` of the sound name, ASCII `32-127`],
        [`14` to `27`], [sound `pp - 20`], [`0` to `127`], [Parameter byte `oo` of the sound,
          see #cref(<chap-sound-layout>)],
        [`28` to `2F`], [bank `pp - 40` of the current group], [`0` to `8`], [Field `oo` of that bank,
          see below],
        [`30`], [current group], [`0` to `9`], [Character `oo` of the group name],
        [`32`], [the group named by the value], [ignored], [Recall a stored group],
    ),
    caption: [The parameter numbers of the Parameter Change],
)

The 2 ranges address the same sound record: the first writes its 10 name bytes, the second its 128 parameter bytes.
The split follows the name at the head of the record; #cref(<chap-sound-layout>) gives the 138 bytes.

The ranges `28` to `2F` and `30` reach the *current group*: the group the instrument plays. A write there affects the
sound at once, and the Current Group dump (mode `07`) returns the edited bytes. The stored group, which a `mode 02`
dump returns, keeps its own bytes. #cref(<chap-groups>) describes the 2 versions of a group.

A frame with `pp` = `32` recalls a stored group: the `hh` and `ll` bytes hold the group number, from `0` to `19`, and
the offset is ignored.

=== The fields of a bank

The offsets `0` to `8` of the parameter numbers `28` to `2F` follow the order of the group block:

#kfigure(
    ptable(
        columns: (auto, auto),
        head([*`oo`*], [*Field*]),
        [`0`], [Sound number],
        [`1`], [MIDI channel],
        [`2`], [Volume],
        [`3`], [Pan],
        [`4`], [Modulation sources],
        [`5`], [Transpose],
        [`6`], [Detune],
        [`7`], [Split, low note],
        [`8`], [Split, high note],
    ),
    caption: [The 9 fields of 1 bank],
)

#cref(<chap-groups>) gives the range of every field.

== Writing a name

A name character is 1 logical byte, so its `hh` and `ll` bytes are the 2 halves of its ASCII code. The name of the
sound 0, `Jump Brass`, is the 10 codes `4A 75 6D 70 20 42 72 61 73 73`; 10 frames write it:

#figure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Offset*], [*Value*], [*Frame*]),
        [`00`], [`4A`], [`F0 00 20 08 01 00 00 00 04 0A F7`],
        [`01`], [`75`], [`F0 00 20 08 01 00 01 07 05 F7`],
        [`02`], [`6D`], [`F0 00 20 08 01 00 02 06 0D F7`],
        [`03`], [`70`], [`F0 00 20 08 01 00 03 07 00 F7`],
        [`04`], [`20`], [`F0 00 20 08 01 00 04 02 00 F7`],
    ),
    caption: [The first 5 characters of a sound name],
)

The remaining 5 characters follow the same pattern, with the offset from `05` to `09`. The parameter number `00`
names the sound 0; the sound 1 uses `01`, up to `13` for the sound 19.

== Behaviour

- *No answer.* The instrument sends nothing back, neither on success nor on failure.
- *No memory protection.* The frame writes a user sound even when the *Memory Protect* utility field holds `FF`.
- *No range check.* A parameter number outside the table, or an offset outside its range, produces no error frame.
- *Write path.* The Parameter Change is the way to change a sound: a sound dumped back to the unit is refused, as
  #cref(<chap-bulk-dump>) describes.

To verify a write, read the object back: a One Sound dump (mode `00`) for a sound, the Current Group dump (mode
`07`) for the current group.
