#import "../common/settings.typ": *
#import "lib.typ": *

#part("Using the protocol")

#chapter("Example messages", l: "chap-examples")

#let b(v, c) = bytes(1, fill: c)[#v]

The examples below use channel 1, the value `00` of the device ID. The bytes appear as they travel on the cable:
the header and the final `F7` as they are, every data byte split on 2 nibbles.

== Discovering the unit

A Device Inquiry on channel 1:

#wireframe(
  (b("F0", l_gray), b("7E", l_orange), b("00", l_blue), b("06", l_orange), b("01", l_green), b("F7", l_gray)),
  6,
  [Device Inquiry],
  (l_gray, [F0, F7]),
  (l_orange, [7E, 06]),
  (l_blue, [device ID]),
  (l_green, [inquiry]),
)

The Identity Reply of an OS 2.30 unit:

#wireframe(
  (
    b("F0", l_gray), b("7E", l_orange), b("00", l_blue), b("06", l_orange), b("02", l_orange), b("0F", l_orange),
    b("05", l_gray), b("00", l_gray), b("00", l_gray), b("00", l_gray), b("00", l_gray), b("00", l_gray),
    b("02", l_green), b("1E", l_green), b("F7", l_gray),
  ),
  15,
  [Identity Reply],
  (l_gray, [F0, F7]),
  (l_orange, [7E, 06, 02, Ensoniq 0F]),
  (l_blue, [device ID]),
  (l_gray, [family, model, revision]),
  (l_green, [version]),
)

The same reply from an OS 2.10b unit ends with `02 0A` instead of `02 1E`.

== Pressing a button

Button 12 is the *Presets* button. The press, then the release:

#wireframe(
  (
    b("F0", l_gray), b("0F", l_gray), b("05", l_gray), b("00", l_gray), b("00", l_blue), b("00", l_orange),
    b("00", l_green), b("00", l_green), b("00", l_payload), b("0C", l_payload), b("F7", l_gray),
  ),
  11,
  [The press],
  (l_gray, [F0, manufacturer 0F, family 05 00, F7]),
  (l_blue, [device ID]),
  (l_orange, [type 00]),
  (l_green, [command 00]),
  (l_payload, [button 12]),
)

#wireframe(
  (
    b("F0", l_gray), b("0F", l_gray), b("05", l_gray), b("00", l_gray), b("00", l_blue), b("00", l_orange),
    b("00", l_green), b("00", l_green), b("06", l_payload), b("0C", l_payload), b("F7", l_gray),
  ),
  11,
  [The release],
  (l_gray, [F0, manufacturer 0F, family 05 00, F7]),
  (l_blue, [device ID]),
  (l_orange, [type 00]),
  (l_green, [command 00]),
  (l_payload, [button 108]),
)

The release carries `108`, the number of the button plus `96`. The 2 messages are sent 2 to 300 milliseconds
apart.

== Writing a parameter

The cutoff of filter 1, voice 0, page 13, slot 1, set to 0:

#wireframe(
  (
    b("F0", l_gray), b("0F", l_gray), b("05", l_gray), b("00", l_gray), b("00", l_blue), b("00", l_orange),
    b("00", l_green), b("01", l_green),
    b("00", l_payload), b("00", l_payload),
    b("00", l_payload), b("0D", l_payload),
    b("00", l_payload), b("01", l_payload),
    b("00", l_payload), b("00", l_payload),
    b("00", l_payload), b("00", l_payload),
    b("F7", l_gray),
  ),
  19,
  [Writing the filter 1 cutoff],
  (l_gray, [F0, manufacturer 0F, family 05 00, F7]),
  (l_blue, [device ID]),
  (l_orange, [type 00]),
  (l_green, [command 01]),
  (l_payload, [voice, page, slot and value]),
)

The 6 logical bytes of the payload are `01`, `00`, `0D`, `01`, `00`, `00`: the command, the voice, the page,
the slot and the 2 bytes of the value. The message is 19 bytes.

A write to an undefined slot, or a value outside the range, produces an `MSG_ERROR` message instead of an
acknowledgement.

== Requesting a dump

A single program:

#wireframe(
  (
    b("F0", l_gray), b("0F", l_gray), b("05", l_gray), b("00", l_gray), b("00", l_blue), b("00", l_orange),
    b("00", l_green), b("05", l_green), b("F7", l_gray),
  ),
  9,
  [Requesting 1 program],
  (l_gray, [F0, manufacturer 0F, family 05 00, F7]),
  (l_blue, [device ID]),
  (l_orange, [type 00]),
  (l_green, [command 05]),
)

The answer is a `DMP_PROGRAM` message of 1067 bytes. When the Compare LED is on, the answer carries the program
of the comparison buffer.

Every block, 3 messages:

#wireframe(
  (
    b("F0", l_gray), b("0F", l_gray), b("05", l_gray), b("00", l_gray), b("00", l_blue), b("00", l_orange),
    b("00", l_green), b("08", l_green), b("F7", l_gray),
  ),
  9,
  [Requesting the 3 blocks],
  (l_gray, [F0, manufacturer 0F, family 05 00, F7]),
  (l_blue, [device ID]),
  (l_orange, [type 00]),
  (l_green, [command 08]),
)

The answer is a `DMP_ALLPROG` message, then a `DMP_ALLPRESET` message, then a `DMP_TRACKS` message.

== Reading an `MSG_ERROR`

An invalid parameter number:

#wireframe(
  (
    b("F0", l_gray), b("0F", l_gray), b("05", l_gray), b("00", l_gray), b("00", l_blue), b("01", l_orange),
    b("00", l_payload), b("01", l_payload), b("F7", l_gray),
  ),
  9,
  [An invalid parameter number],
  (l_gray, [F0, manufacturer 0F, family 05 00, F7]),
  (l_blue, [device ID]),
  (l_orange, [type 01]),
  (l_payload, [error code 01]),
)

The type is `01` and the code is `01`, `INVALID PARAMETER NUMBER`. The code `02` names an invalid value and the
code `03` an unknown button.

== Poking a byte

The write of `0x00` at the documented address `0x002E0000`:

#wireframe(
  (
    b("F0", l_gray), b("0F", l_gray), b("05", l_gray), b("00", l_gray), b("00", l_blue), b("00", l_orange),
    b("00", l_green), b("04", l_green),
    b("00", l_payload), b("00", l_payload), b("02", l_payload), b("0E", l_payload),
    b("00", l_payload), b("00", l_payload), b("00", l_payload), b("00", l_payload),
    b("00", l_payload), b("00", l_payload),
    b("F7", l_gray),
  ),
  19,
  [Writing 1 byte],
  (l_gray, [F0, manufacturer 0F, family 05 00, F7]),
  (l_blue, [device ID]),
  (l_orange, [type 00]),
  (l_green, [command 04]),
  (l_payload, [address 4 bytes, then data]),
)

The 4 address bytes follow the command, then the data byte. Each of them is split on 2 nibbles, which gives the
`00 00`, `02 0E`, `00 00` and `00 00` groups of the message.

#caveat[
  *`CMD_POKE` writes the machine memory directly.* It reaches the sound RAM or the cartridge, with no
  protection. A wrong address can corrupt the memory or block the instrument.
]
