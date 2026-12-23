#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Patch metadata, status and panel control", l: "chap-metadata")

3 short messages complete the system messages: the patch metadata, the device status and the panel control write.

== Patch metadata

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[61 20],
      bytes(4, fill: l_orange)[00 00 bb pp],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_METADATA]),
    (l_orange, [arguments: a2 = bank, a3 = program]),
  ),
  caption: [The GET_METADATA request],
)

#figure(
  frame(
    bytefield(
      bpr: 120,
      byte-ruler(15),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[21 00],
      bytes(4, fill: l_orange)[09 04 a2 a3],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SEND_METADATA]),
    (l_orange, [arguments: a0 = 09, a1 = 04, a2 and a3 ignored on a write]),
    (l_payload, [19-byte payload]),
  ),
  caption: [The SEND_METADATA message],
)

`GET_METADATA` selects the edit buffer with `a2 = 00` and a bank A to C with `a2 = 01` to `03`; `a3` gives the program. `SEND_METADATA` is 33 bytes: the 13-byte prefix, the 19-byte payload and `F7`. The ellipsis field stands for the 19 payload bytes.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Message offset*], [*Size*], [*Field*], [*Meaning*]),
    [`0x0D` to `0x1C`], [16], [Patch name], [ASCII, space padded],
    [`0x1D`], [1], [Category], [0 to 14],
    [`0x1E`], [1], [Genre], [0 to 9],
    [`0x1F`], [1], [Chorder Transpose], [Patch block offset `0x142`],
  ),
  caption: [The payload of SEND_METADATA],
)

A captured response for bank A, program 0 carries the name `BassIsWet DC    `, category 2 and genre 3. A write to `SEND_METADATA` applies the name, the category and the genre to the edit buffer; the instrument ignores the `a2` and `a3` arguments and byte `0x1F`. The Chorder Transpose byte travels in the message because the instrument copies it from the patch block, and a write to it changes the edit buffer only through the patch block.

== Device status

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[60 20],
      bytes(4, fill: l_orange)[00 00 00 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_STATUS]),
    (l_orange, [arguments ignored]),
  ),
  caption: [The GET_STATUS request],
)

#figure(
  frame(
    bytefield(
      bpr: 120,
      byte-ruler(15),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[20 00],
      bytes(2, fill: l_orange)[09 04],
      bytes(1, fill: l_orange)[lock],
      bytes(1, fill: l_orange)[local],
      bytes(1, fill: l_green)[chan],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SEND_STATUS]),
    (l_orange, [arguments: 09 04, protection and local flags]),
    (l_green, [MIDI channel, 0 for channel 1]),
  ),
  caption: [The SEND_STATUS message],
)

`GET_STATUS` returns the 15-byte `SEND_STATUS` message. The message reports the protection state, the local state and the MIDI channel.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Message offset*], [*Size*], [*Value*], [*Meaning*]),
    [`0x08`], [1], [`00`], [Subcode],
    [`0x09`], [1], [`09`], [Protocol constant],
    [`0x0A`], [1], [`04`], [Protocol constant],
    [`0x0B`], [1], [Flag], [Protection state: 1 when Global Protect is On],
    [`0x0C`], [1], [Flag], [Local state: 1 when Local is On],
    [`0x0D`], [1], [0 to 15], [Global MIDI channel, 0 for channel 1],
  ),
  caption: [The fields of the SEND_STATUS message],
)

The bytes `0x09` and `0x0A` are always `09 04` in the response template. The version formula applied to them gives `0x01010104`, a protocol and model constant; it is not the firmware release. The release is reported by `GET_VERSION` in #cref(<chap-frames>).

== Panel control

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[62 value],
      bytes(4, fill: l_orange)[00 00 00 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SET_PANEL: subcode is the value]),
    (l_orange, [arguments: 00 00 00 00]),
  ),
  caption: [The SET_PANEL request],
)

The `SET_PANEL` request is 14 bytes. The subcode byte (`value`) carries a 1-bit value `00` or `01`. The command writes UI indicator bit 4 of the 256-bit UI and indicator state array. That array is shared by the 3-digit seven-segment display and the panel indicators; the element controlled by bit 4 is not identified. The write targets the UI indicator state array only.

#caveat[
  The physical element behind `SET_PANEL` is not established. The 2 values `0` and `1` change the indicator state; read the device status or the patch back to confirm that no other state changed.
]
