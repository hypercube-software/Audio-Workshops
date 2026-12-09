#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Complete messages", l: "chap-examples")

The messages of this chapter are complete frames, ready to send on a MIDI port. The device number is
0, i.e. device 1, unless stated otherwise.

== A parameter change

The total level of a normal voice is the parameter 85, written `00 55` on the wire.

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
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_green)[29],
      bytes(1, fill: l_orange)[02],
      bytes(1, fill: l_red)[00],
      bytes(2, fill: l_purple)[00 55],
      bytes(2, fill: l_purple)[00 64],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [parameter change, device 1]),
    (l_green, [model ID]),
    (l_orange, [normal voice table]),
    (l_red, [voice sub-group]),
    (l_purple, [parameter 85 and value 100]),
  ),
  caption: [Writing the voice total level],
)

The same frame with the table `01`, the sub-group `01` and the parameter 2 writes the volume of layer
1 of a performance; with the table `00` and the sub-group `00`, the parameter 1 writes the effect mode
of a multi.

== Master tuning

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_green)[04],
      bytes(1, fill: l_orange)[40],
      bytes(1, fill: l_purple)[40],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [device 1]),
    (l_green, [master tuning]),
    (l_orange, [fixed]),
    (l_purple, [centre value 64]),
  ),
  caption: [The master tuning at its centre],
)

== The switch remote

The ENTER key is the switch 10. The value `40 7F` presses it.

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
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_green)[29],
      bytes(1, fill: l_orange)[08],
      bytes(1, fill: l_red)[00],
      bytes(2, fill: l_purple)[00 0A],
      bytes(2, fill: l_purple)[40 7F],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [device 1]),
    (l_green, [model ID]),
    (l_orange, [switch remote table]),
    (l_red, [fixed sub-group]),
    (l_purple, [switch 10, pressed]),
  ),
  caption: [Pressing ENTER],
)

The SW1 switch is the parameter 0. A press followed by a release advances the play mode.

== Reading a voice

#figure(
  frame(
    bytefield(
      bpr: 248,
      byte-ruler(31),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[20]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(10, fill: l_red)[LM  0065VC],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[7F]],
      bytes(1, fill: l_purple)[#vlabel[00]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [request, device 1]),
    (l_orange, [bulk marker]),
    (l_red, [normal voice identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [edit buffer and number 0]),
  ),
  caption: [Reading the normal-voice edit buffer],
)

The answer is the voice block of 206 bytes. Its header carries the size `01 68` and the same
identifier, and the checksum follows the data.

#figure(
  frame(
    bytefield(
      bpr: 280,
      byte-ruler(35),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[00]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(2, fill: l_green)[01 68],
      bytes(10, fill: l_red)[LM  0065VC],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[7F]],
      bytes(1, fill: l_purple)[#vlabel[00]],
      bytes(1, fill: l_yellow)[#vlabel[…]],
      bytes(1, fill: l_gray)[#vlabel[cs]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [bulk, device 1]),
    (l_orange, [bulk marker]),
    (l_green, [size 232]),
    (l_red, [normal voice identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [edit buffer and number 0]),
    (l_yellow, [206 voice bytes]),
  ),
  caption: [The normal voice answer],
)

A real block of INT1 number 0, named `SP Makro`, has the checksum `30`. The 206 bytes carry the
effect settings, the name, the wave, the envelopes and the filter of #cref(<chap-voice>).

== Reading the drum edit buffer

#figure(
  frame(
    bytefield(
      bpr: 248,
      byte-ruler(31),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[20]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(10, fill: l_red)[LM  0065DR],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[7F]],
      bytes(1, fill: l_purple)[#vlabel[3F]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [request, device 1]),
    (l_orange, [bulk marker]),
    (l_red, [drum voice identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [edit buffer and number 63]),
  ),
  caption: [Reading the drum edit buffer],
)

The answer is a block of 675 bytes. Its header carries `7F 00` in the memory fields, and the
identifier `0065DR` distinguishes it from the normal voice.

== The lengths of the frames

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Message*], [*Length*], [*Content*]),
    [Parameter change], [11], [The table, the sub-group, the parameter and the value],
    [Master tuning], [7], [The sub-tuning and the value],
    [Switch remote], [11], [The table, the switch and the value],
    [Bulk request], [31], [The identifier, the memory type and the number],
    [Normal voice bulk], [240], [206 data bytes],
    [Drum voice bulk], [709], [675 data bytes],
    [Performance bulk], [290], [256 data bytes],
    [Multi bulk], [288], [254 data bytes],
    [Setup bulk], [322], [288 data bytes],
  ),
  caption: [The lengths of the common messages],
)

