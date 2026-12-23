#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("SysEx examples", l: "chap-examples")

This chapter gives complete messages for the operations that a librarian or an editor performs most often. Requests are 14 bytes unless the command is a firmware command. An ellipsis field in a message stands for the bytes omitted from the figure; the body gives their number.

== Read the current patch

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[40 21],
      bytes(4, fill: l_orange)[00 00 00 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_PATCH]),
    (l_orange, [arguments]),
  ),
  caption: [Reading the current patch],
)

The answer is a 526-byte `SEND_PATCH` message. Its 512-byte block starts at message offset `0x0D`.

== Read a stored patch

Bank A, program 0:

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[41 00],
      bytes(4, fill: l_orange)[00 00 01 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_STORED_PATCH]),
    (l_orange, [arguments: a2 = 01 bank A, a3 = 00 program 0]),
  ),
  caption: [Reading a stored patch],
)

The answer is a 526-byte `STORE_PATCH` message with the same bank and program. Bank `00` defaults to bank `01` in a `GET_STORED_PATCH` request.

== Read a per-patch checksum

Bank A, program 0:

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[41 02],
      bytes(4, fill: l_orange)[00 00 01 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_STORED_PATCH_CHECKSUM]),
    (l_orange, [arguments: a2 = 01 bank A, a3 = 00 program 0]),
  ),
  caption: [The GET_STORED_PATCH_CHECKSUM request],
)

The answer is the 19-byte `STORE_PATCH_CHECKSUM` message of stored patch A01; the checksum value is `0xE9E676C4`:

#figure(
  frame(
    bytefield(
      bpr: 152,
      byte-ruler(19),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[01 02],
      bytes(4, fill: l_orange)[09 04 01 00],
      bytes(5, fill: l_green)[0E 4F 19 6D 44],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command STORE_PATCH_CHECKSUM]),
    (l_orange, [arguments and slot]),
    (l_green, [checksum]),
  ),
  caption: [The STORE_PATCH_CHECKSUM message],
)

== Write the edit buffer

#figure(
  frame(
    bytefield(
      bpr: 136,
      byte-ruler(17),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[00 00],
      bytes(4, fill: l_orange)[09 04 00 00],
      bytes(2, fill: l_green)[00 2A],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SEND_PATCH]),
    (l_orange, [arguments: a0 = 09, a1 = 04]),
    (l_green, [block prefix 00 2A]),
    (l_payload, [510 bytes omitted]),
  ),
  caption: [Writing the edit buffer],
)

The message is 526 bytes. The ellipsis field stands for the 510 remaining bytes of the 512-byte block. The write is rejected when Global Protect is On.

== Store a patch

Store the edit buffer in bank C, program 127:

#figure(
  frame(
    bytefield(
      bpr: 136,
      byte-ruler(17),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[01 01],
      bytes(4, fill: l_orange)[09 04 03 7F],
      bytes(2, fill: l_green)[00 2A],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command STORE_PATCH]),
    (l_orange, [arguments: a2 = 03 bank C, a3 = 7F program 127]),
    (l_green, [block prefix 00 2A]),
    (l_payload, [510 bytes omitted]),
  ),
  caption: [Storing a patch],
)

Here the *Bank* flag of the subcode (@fig-patch-command) is set, so the destination bank is `a2 = 03`. With the bank flag clear, the write targets the current bank and ignores `a2`. The ellipsis field stands for the 510 remaining bytes of the block.

== Read the global settings

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[44 00],
      bytes(4, fill: l_orange)[00 00 00 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_SETTINGS]),
    (l_orange, [arguments ignored]),
  ),
  caption: [Reading the global settings],
)

The answer is a 46-byte `SEND_SETTINGS` message; the 32-byte settings block starts at message offset `0x0D`.

== Write the global settings

#figure(
  frame(
    bytefield(
      bpr: 136,
      byte-ruler(17),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[04 00],
      bytes(4, fill: l_orange)[09 04 00 00],
      bytes(2, fill: l_green)[09 04],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SEND_SETTINGS]),
    (l_orange, [arguments: a0 = 09]),
    (l_green, [settings prefix 09 04]),
    (l_payload, [30 bytes omitted]),
  ),
  caption: [Writing the global settings],
)

The `a0` argument must be `09`. The ellipsis field stands for the 30 remaining bytes of the 32-byte settings block. The block is saved after reception.

== Read the patch metadata

Stored patch A01:

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[61 20],
      bytes(4, fill: l_orange)[00 00 01 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_METADATA]),
    (l_orange, [arguments: a2 = 01 bank A, a3 = 00 program 0]),
  ),
  caption: [Reading the metadata],
)

The answer is a 33-byte `SEND_METADATA` message. For the edit buffer, send `GET_METADATA` with `a2 = 00` and `a3 = 00`.

== Write the patch metadata

Rename the edit buffer:

#figure(
  frame(
    bytefield(
      bpr: 120,
      byte-ruler(15),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[21 00],
      bytes(4, fill: l_orange)[09 04 00 00],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SEND_METADATA]),
    (l_orange, [arguments: a0 = 09, a1 = 04]),
    (l_payload, [19 bytes omitted]),
  ),
  caption: [Writing the metadata],
)

The ellipsis field stands for the 19 bytes of the metadata payload: the 16-character name `MetaTest`, the category 14, the genre 9 and the Chorder Transpose byte. The name, category and genre are applied to the edit buffer.

== Read the device status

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
  caption: [Reading the device status],
)

The answer is a 15-byte `SEND_STATUS` message. For instance, a unit with protection off, local On and channel 1 answers with protection `0`, local `1` and channel `0`; #cref(<chap-metadata>) gives the fields.

== Read a bank

Bank A:

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[4A 20],
      bytes(4, fill: l_orange)[00 00 01 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_BANK]),
    (l_orange, [arguments: a2 = 01 bank A]),
  ),
  caption: [Reading a bank],
)

The answer is 128 `STORE_PATCH` messages, program `00` to `7F`, 67 328 bytes in total. For all 3 banks, send `GET_BANK` with subcode `21`; the answer is 384 messages (201 984 bytes).

== Read a bank checksum

Bank A:

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[4A 27],
      bytes(4, fill: l_orange)[00 00 01 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_BANK: subcode 27 bank checksum]),
    (l_orange, [arguments: a2 = 01 bank A]),
  ),
  caption: [Reading a bank checksum],
)

The answer is the 19-byte `SEND_BANK_CHECKSUM` message for bank A; the checksum value is `0xB6FD1BFB`:

#figure(
  frame(
    bytefield(
      bpr: 152,
      byte-ruler(19),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[0A 27],
      bytes(4, fill: l_orange)[09 04 01 00],
      bytes(5, fill: l_green)[0B 37 74 37 7B],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SEND_BANK_CHECKSUM]),
    (l_orange, [arguments: a0 = 09, a1 = 04, a2 = 01 bank A, a3 = 00]),
    (l_green, [checksum]),
  ),
  caption: [The bank checksum],
)

== Set a panel indicator bit

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[62 01],
      bytes(4, fill: l_orange)[00 00 00 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SET_PANEL: subcode 01]),
    (l_orange, [arguments: 00 00 00 00]),
  ),
  caption: [Setting a panel indicator bit],
)

The request sets UI indicator bit 4; the device status is unchanged.

== Query the version

#figure(
  frame(
    bytefield(
      bpr: 56,
      byte-ruler(7),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(1, fill: l_gray)[00],
      bytes(1, fill: l_blue)[70],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 00, F7]),
    (l_blue, [selector 70]),
  ),
  caption: [Querying the version],
)

The answer is a 19-byte `GET_VERSION` message; @fig-version gives the message layout and its 5 nibble bytes per word. A unit running OS 1.1.6.9 answers words `0x1001` and `0x1169`.

== Send the firmware update header

#figure(
  frame(
    bytefield(
      bpr: 120,
      byte-ruler(15),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(1, fill: l_gray)[00],
      bytes(1, fill: l_blue)[71],
      bytes(8, fill: l_orange)[00 1E 00 00 01 02 07 04],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 00, F7]),
    (l_blue, [selector 71]),
    (l_orange, [header and version 1.2.7.4]),
  ),
  caption: [Sending the update header],
)

The 4 last digits are the version of the image, 1.2.7.4. The header is 15 bytes; it arms the bootloader update mode and resets the instrument. Send it only as part of a firmware update.
