#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Utility settings", l: "chap-utility")

The utility block holds the 7 global settings of the instrument. It is the only block that a host writes with a Bulk
Dump: the 7 bytes apply as soon as the frame is received.

#figure(
    ptable(
        columns: (auto, auto, auto, 1fr),
        head([*Offset*], [*Field*], [*Values*], [*Meaning*]),
        [`00`], [Controller Change], [`2-121`], [The control change number of the controller source],
        [`01`], [Device ID], [`0-16`], [`0` = filter off (OMNI), `1-16` = the device ID of the unit],
        [`02`], [Memory Protect], [`00` or `FF`], [`00` = off, `FF` = on],
        [`03`], [MIDI Filter], [6 bits], [The messages the instrument receives, see below],
        [`04`], [Master Tune], [signed `-19` to `+19`], [The tuning of the whole instrument],
        [`05`], [Pitch Bend Range], [`0-12`], [The range in semitones, `0` = off],
        [`06`], [Key Mode], [`0-4`], [The keyboard mode, see below],
    ),
    caption: [The 7 utility settings],
)

== The MIDI filter

The filter at offset `0x03` enables the MIDI messages that the instrument receives. A bit set to 1 lets the message
through:

#kfigure(
    ptable(
        columns: (auto, auto),
        head([*Bit*], [*Message*]),
        [`5`], [System Exclusive],
        [`4`], [Pitch bend],
        [`3`], [Aftertouch],
        [`2`], [Controller],
        [`1`], [Program Change],
        [`0`], [Velocity],
    ),
    caption: [The MIDI filter bits],
)

== The key mode

#kfigure(
    ptable(
        columns: (auto, auto),
        head([*Value*], [*Key mode*]),
        [`0`], [Ln1],
        [`1`], [Ln2],
        [`2`], [Fn1],
        [`3`], [Fn2],
        [`4`], [CAS],
    ),
    caption: [The 5 key modes],
)

== A utility block

The utility answer holds 7 logical bytes, `06 00 FF 3F 00 01 00`, and each byte is 1 setting:

- *Controller Change* `06`: control change 6 is the controller source.
- *Device ID* `00`: the filter is off, so the unit answers every device ID (OMNI).
- *Memory Protect* `FF`: the protection is on.
- *MIDI Filter* `3F`: velocity, Program Change, controller, aftertouch, pitch bend and SysEx are received.
- *Master Tune* `00`: no offset.
- *Pitch Bend Range* `01`: 1 semitone.
- *Key Mode* `00`: Ln1.

== The device ID

The *Device ID* field sets the SysEx address of the unit; #cref(<chap-frames>) describes the address and the OMNI
setting. A write applies at once: after a write of `03`, the unit answers only the frames addressed to the device
ID `2`.

== The memory protection

The *Memory Protect* field reports the protection of the sound memory: `FF` turns it on and `00` turns it off. A
received sound dump is refused whatever the field holds, with the error code `00`, and a Parameter Change writes the
sound memory in both cases; #cref(<chap-bulk-dump>) and #cref(<chap-parameter-change>) give the 2 frames.
