#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

Every message of the VFX begins with the same 6 bytes: the SysEx start, the Ensoniq manufacturer ID `0F`, the
family ID `05 00`, the model ID `00 00`, the device ID and a type byte. The body of the message follows, then a
single `F7`.

#figure(
  frame(
    bytefield(
      bpr: 72,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07], 64, [08],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[0F],
      bytes(1, fill: l_gray)[05],
      bytes(1, fill: l_gray)[00],
      bytes(1, fill: l_blue)[ch],
      bytes(1, fill: l_orange)[type],
      bytes(2, fill: l_payload)[body…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 0F, family 05 00, model 00 00]),
    (l_blue, [device ID]),
    (l_orange, [type]),
    (l_payload, [body, its size depends on the type]),
  ),
  caption: [Structure of a message],
) <fig-frame>

== The header

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Value*], [*Field*]),
    [`0`], [1], [`F0`], [Start of SysEx],
    [`1`], [1], [`0F`], [Ensoniq manufacturer ID],
    [`2`], [1], [`05`], [Family ID, least significant byte],
    [`3`], [1], [`00`], [Family ID, most significant byte, and model ID],
    [`4`], [1], [Device ID], [`00` to `0F`, the base channel],
    [`5`], [1], [Type], [See the table below],
    [`6`], [n], [Body], [Its size and meaning depend on the type],
    [last], [1], [`F7`], [End of SysEx],
  ),
  caption: [The fields of a message],
) <tab-header>

The family ID is the pair `05 00`: `05` is the least significant byte and `00` the most significant byte. The
model ID is `00 00`. The 2 pairs of bytes identify the VFX family on the cable.

The 6 header bytes are not nibble-ised: they travel as they are written.

== The device ID

The *device ID* is the value that selects the unit on the cable. On the VFX it is the *base channel*, set from
1 to 16 at the front panel and carried as `00` to `0F` on the wire. A message addressed to another value is
ignored by the unit.

The device ID is a byte of the message. It selects the machine, and it stays independent of the channels that
carry the notes, the controllers and the program changes.

== The type byte

The type byte selects the kind of content. It is the only byte, with the 5 before it, that the nibble encoding
leaves alone.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Type*], [*Message*], [*Content*]),
    [`00`], [Command], [A command of #cref(<chap-commands>)],
    [`01`], [`MSG_ERROR`], [An error code of #cref(<chap-commands>)],
    [`02`], [`DMP_PROGRAM`], [1 program of 530 bytes],
    [`03`], [`DMP_ALLPROG`], [60 programs, 31800 bytes],
    [`04`], [`DMP_PRESET`], [1 preset of 48 bytes],
    [`05`], [`DMP_ALLPRESET`], [20 presets, 960 bytes],
    [`06`], [`DMP_MULTISET`], [12 tracks, 623 bytes, the older format],
    [`0B`], [`DMP_TRACKS`], [12 tracks, 287 bytes, from OS 2.00],
  ),
  caption: [The type byte],
) <tab-types>

== The nibble encoding

Every *logical byte*, the 8-bit value that the machine holds, travels as 2 MIDI bytes:

#encoding-figure(
  "00101110",
  (4, 4),
  caption: [A logical byte and its 2 MIDI bytes],
)

The 2 wire bytes are always in `0x00` to `0x0F`, so no data byte can be mistaken for a MIDI status byte. The
rule applies to every data byte, including the command of a command message, the parameter numbers and the
values. A negative logical byte is written in two's complement on 8 bits, then split the same way: `-1` is
`0xFF`, sent `0F 0F`.

A logical byte `0x00` is transmitted `00 00`. It is never omitted: 1 missing byte shifts the whole message.

The 2 header bytes that carry the device ID and the type are not data bytes, and the final `F7` is not either.
They travel as they are.

== The size on the wire

The encoding doubles the data and adds 7 bytes of framing: the 6 header bytes and the final `F7`. A program of
530 bytes produces 1067 bytes on the cable. A bank of 60 programs produces 63607 bytes.

A message carries no length field and no checksum. The receiver knows the size from the type byte, and the
first `F7` closes the message.

#caveat[
  *The message has no checksum.* A message truncated by a cable fault stays a valid message for the unit, which
  reads it as a shorter content. Keep the file dumps of the banks outside the machine, and compare a dump with
  its source before writing it back.
]

== Universal messages

The VFX answers the standard Device Inquiry and sends an Identity Reply. These 2 messages are not part of the
proprietary protocol: they use the Non-Real Time universal header `F0 7E`.

=== Device Inquiry

#wireframe(
  (
    bytes(1, fill: l_gray)[F0],
    bytes(1, fill: l_gray)[7E],
    bytes(1, fill: l_blue)[ch],
    bytes(1, fill: l_orange)[06],
    bytes(1, fill: l_orange)[01],
    bytes(1, fill: l_gray)[F7],
  ),
  6,
  [The Device Inquiry],
  (l_gray, [F0, 7E and F7]),
  (l_blue, [channel, or 7F for a broadcast]),
  (l_orange, [06 01, General Information, Device Inquiry]),
)

The channel byte may be the base channel of the unit or `7F`, the broadcast value. The unit answers with an
Identity Reply on its base channel.

=== Identity Reply

#wireframe(
  (
    bytes(1, fill: l_gray)[F0],
    bytes(1, fill: l_gray)[7E],
    bytes(1, fill: l_blue)[ch],
    bytes(1, fill: l_orange)[06],
    bytes(1, fill: l_orange)[02],
    bytes(1, fill: l_purple)[0F],
    bytes(1, fill: l_purple)[05],
    bytes(1, fill: l_purple)[00],
    bytes(1, fill: l_purple)[00],
    bytes(1, fill: l_purple)[00],
    bytes(1, fill: l_purple)[00],
    bytes(1, fill: l_purple)[00],
    bytes(1, fill: l_green)[maj],
    bytes(1, fill: l_green)[min],
    bytes(1, fill: l_gray)[F7],
  ),
  15,
  [The Identity Reply],
  (l_gray, [F0, 7E and F7]),
  (l_blue, [channel]),
  (l_orange, [06 02, Device ID Reply]),
  (l_purple, [0F: Ensoniq; 05 00: family; 00 00: model; 00 00: revision, unused]),
  (l_green, [version, major then minor]),
)


The minor version is a decimal fraction. OS 2.30 sends `maj = 02` and `min = 1E`, the hexadecimal form of 30.
OS 2.10b sends `02` and `0A`. An inquiry on channel 1 of an OS 2.30 unit therefore answers with `ch = 00`, `maj = 02` and
`min = 1E`.

== Reading a message

A message ends at the first `F7` it meets. The unit keeps no depth of nesting: a `F7` received in the middle of
a block closes the message there, and the bytes that follow belong to the next message. A host sends its blocks
1 message after another, and each message repeats the 6-byte header.

The unit ignores the real-time bytes `F8` to `FF` inside a message, except `F7`, so a clock or an active
sensing message may cross a block without changing it.
