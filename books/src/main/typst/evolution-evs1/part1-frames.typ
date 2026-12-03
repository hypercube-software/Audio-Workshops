#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI frames", l: "chap-frames")

Every EVS-1 message begins with the same 5 bytes: the SysEx start, the Evolution manufacturer ID `00 20 08` and the
product ID `01`. A sixth byte carries the command type and the device ID, then comes the body of the command, and
the frame ends with `F7`.

== Frame structure

#figure(
  frame(
    bytefield(
      bpr: 64,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 08],
      bytes(1, fill: l_gray)[01],
      bytes(1, fill: l_blue)[t n],
      bytes(1, fill: l_payload)[body…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 00 20 08, product 01]),
    (l_blue, [command type and device ID]),
    (l_payload, [body, at least 1 byte]),
  ),
  caption: [Structure of an EVS-1 frame],
) <fig-frame>

The offsets above the bytes are hexadecimal, like the offsets used in the text. The same 6 header bytes open every
frame; the body alone changes from one command to the next.

#kfigure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*Offset*], [*Size*], [*Field*]),
        [`0x00`], [1], [`F0`, start of SysEx],
        [`0x01`], [3], [`00 20 08`, the Evolution manufacturer ID],
        [`0x04`], [1], [`01`, the EVS-1 product ID],
        [`0x05`], [1], [Command type in bits 7-4, device ID in bits 3-0],
        [`0x06`], [n], [Body, its size depends on the command],
        [last], [1], [`F7`, end of SysEx],
    ),
    caption: [The fields of an EVS-1 frame],
)

== Command types

The high nibble of the byte at offset `0x05` holds 1 of 5 command types. The low nibble holds the device ID,
described below.

#kfigure(
    ptable(
        columns: (auto, auto, auto, 1fr),
        head([*Type*], [*Name*], [*Direction*], [*Role*]),
        [`0`], [Parameter Change], [host to EVS-1], [Write 1 parameter byte of a sound or a group],
        [`1`], [Bulk Dump], [both ways], [Carry a complete block],
        [`2`], [Bulk Request], [host to EVS-1], [Ask for a block, answered by a Bulk Dump],
        [`3`], [Remote Buttons], [host to EVS-1], [Press a front panel button],
        [`4`], [Error], [EVS-1 to host], [Report a refused Bulk Dump],
    ),
    caption: [The 5 command types],
)

The type sits in the high nibble of 1 byte, and the instrument acts on a frame only when both the type and the
device ID concern it.

== Device ID

Every frame carries a *device ID*, the SysEx address of the instrument. It selects which unit answers when several
EVS-1 share 1 MIDI cable.

The device ID is set on the instrument, and it travels in the low nibble of the byte at offset `0x05`#footnote[
The instrument interface uses the range `1` to `16`; the frame value is `0` to `15`.
]. The setting `0` is *OMNI*: the unit answers every device ID. A unit discards a frame addressed to another ID,
without an error frame.

The utility block stores the setting at offset `0x01`; #cref(<chap-utility>) lists the 7 settings.

== Real-time bytes

The instrument ignores every byte from `F8` to `FF`, so clock, start, stop, continue and active sensing may cross a
SysEx frame without changing it. A host can leave its clock running while it sends a block.

== One frame at a time

A frame ends at the first `F7` it meets. The instrument keeps no depth of nesting: a `F7` received in the middle of a
block closes the frame there, and the bytes after it belong to the next frame. A host sends its blocks one frame after
another, and each frame repeats the 5-byte prefix.
