#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

Every MiniNova message begins with the same 7 bytes: the SysEx start, the Novation manufacturer ID `00 20 29` and the product prefix `03 01 7F`. A 2-byte *command* field follows at offsets `0x07` and `0x08`: the *code* byte at `0x07` and the *subcode* byte at `0x08`. Then 4 *argument* bytes at `0x09` to `0x0C` follow. What sits between the arguments and `F7` depends on the command: some commands carry no payload, others carry a block, a checksum or the firmware update data.

== Message structure

#figure(
  frame(
    bytefield(
      bpr: 120,
      byte-ruler(15),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[cmd],
      bytes(4, fill: l_orange)[a0 a1 a2 a3],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command: code at 0x07, subcode at 0x08]),
    (l_orange, [4 arguments]),
    (l_payload, [payload, present when the command carries one]),
  ),
  caption: [A MiniNova message],
) <fig-frame>

The offsets above the bytes are hexadecimal positions in the message. A request is exactly 14 bytes: the 7-byte prefix, the 2-byte command, the 4 arguments and `F7`. A command that carries a block inserts its payload between the arguments and `F7`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Byte offset*], [*Size*], [*Value*], [*Field*]),
    [`0`], [1], [`F0`], [Start of SysEx],
    [`1` to `3`], [3], [`00 20 29`], [Novation / Focusrite manufacturer ID],
    [`4`], [1], [`03`], [Product type],
    [`5`], [1], [`01`], [Product number],
    [`6`], [1], [Device ID], [`7F`, or the identifier of the instrument],
    [`7`], [1], [Command code], [Selects the operation; see the command tables below],
    [`8`], [1], [Command subcode], [Command type and flags; see the command tables below],
    [`9` to `0C`], [4], [Arguments], [`a0` to `a3`; the meaning depends on the command],
    [`0D` to `n-2`], [n], [Payload], [The block or the checksum; its size depends on the command],
    [`n-1` or `0D`], [1], [`F7`], [End of SysEx],
  ),
  caption: [The fields of a message],
)

Every byte between `F0` and `F7` is a MIDI data byte, from `00` to `7F`. The instrument receives 7-bit bytes; values wider than 7 bits use the encodings of #cref(<chap-encodings>).

== The device ID

The *device ID* is the SysEx address of the instrument. It selects which MiniNova answers on a MIDI link. The value `7F` addresses every instrument and appears at offset `0x06` of every captured message. The MiniNova also accepts its own device identifier: a message with a device ID other than `7F` is accepted only when it equals the identifier of the instrument. The device ID has nothing to do with a MIDI channel.

== The commands

The 2-byte command field selects the operation: the high byte is the command code and the low byte is the subcode. This guide names each command after the operation that it performs; the table below is the reference of those names.

A command is identified by its code and the Chk bit of the subcode: `00` with Chk clear is `SEND_PATCH`, `00` with Chk set is `SEND_PATCH_CHECKSUM`; the same rule applies to `STORE_*` and `GET_*`. The `Chk` flag of the subcode (@fig-patch-command) selects the form: Chk 0 is the patch form, Chk 1 is the checksum form.

#figure(
  align(center, block(width: 88%, frame(
    bytefield(
      bpr: 16,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [07], 8, [08],
      ),
      bytes(1, fill: l_purple)[code],
      bits(6, fill: l_gray)[echoed],
      bits(1, fill: l_orange)[Chk],
      bits(1, fill: l_blue)[Bank],
    ),
    (l_purple, [command code at 0x07]),
    (l_gray, [echoed bits]),
    (l_orange, [Checksum form: 0 patch, 1 checksum]),
    (l_blue, [Bank select for STORE_PATCH: 0 current bank, 1 a2]),
  ))),
  caption: [The command field of patch commands],
) <fig-patch-command>

#figure(
  ptable(
    columns: (1.75fr, 0.4fr, 0.5fr, 1.75fr, 0.7fr, 1.55fr),
    head([*Name*], [*Code*], [*Chk*], [*Answer*], [*Payload*], [*Role*]),
    [`SEND_PATCH`], [`00`], [0], [none], [512 bytes], [Write a patch to the edit buffer],
    [`SEND_PATCH_CHECKSUM`], [`00`], [1], [none], [5 bytes], [Edit buffer checksum; answer to `GET_PATCH_CHECKSUM`; ignored as a write],
    [`STORE_PATCH`], [`01`], [0], [none], [512 bytes], [Write a patch to a bank and program slot],
    [`STORE_PATCH_CHECKSUM`], [`01`], [1], [none], [5 bytes], [Stored patch checksum; answer to `GET_STORED_PATCH_CHECKSUM`; ignored as a write],
    [`SEND_SETTINGS`], [`04`], [—], [none], [32 bytes], [Write the global settings block],
    [`SEND_BANK_CHECKSUM`], [`0A`], [—], [none], [5 bytes], [Bank checksum; emitted by `GET_BANK`, ignored when received],
    [`SEND_STATUS`], [`20`], [—], [none], [1 byte], [Device status; emitted by `GET_STATUS`, ignored when received],
    [`SEND_METADATA`], [`21`], [—], [none], [19 bytes], [Patch metadata: write to the edit buffer or answer to `GET_METADATA`],
    [`GET_PATCH`], [`40`], [0], [`SEND_PATCH`], [none], [Request the edit buffer patch],
    [`GET_PATCH_CHECKSUM`], [`40`], [1], [`SEND_PATCH_CHECKSUM`], [none], [Request the edit buffer checksum],
    [`GET_STORED_PATCH`], [`41`], [0], [`STORE_PATCH`], [none], [Request a stored patch],
    [`GET_STORED_PATCH_CHECKSUM`], [`41`], [1], [`STORE_PATCH_CHECKSUM`], [none], [Request a stored patch checksum],
    [`GET_SETTINGS`], [`44`], [—], [`SEND_SETTINGS`], [none], [Request the global settings],
    [`GET_BANK`], [`4A`], [—], [`STORE_PATCH` / `STORE_PATCH_CHECKSUM` / `SEND_BANK_CHECKSUM`], [none], [Request bank dumps, per-patch checksums or a bank checksum],
    [`GET_STATUS`], [`60`], [—], [`SEND_STATUS`], [none], [Request the device status],
    [`GET_METADATA`], [`61`], [—], [`SEND_METADATA`], [none], [Request the patch metadata],
    [`SET_PANEL`], [`62`], [—], [none], [none], [Set 1 UI indicator bit; the subcode 0 or 1 is the value],
  ),
  caption: [The commands of the MiniNova],
)

A request is answered by the message named in the *Answer* column. The answer uses the corresponding send command and never repeats the request code: for instance, `GET_PATCH` returns a `SEND_PATCH` message and `GET_PATCH_CHECKSUM` returns a `SEND_PATCH_CHECKSUM` message. The same command may be used as a write or as an answer to a request; the command field and the payload tell the operation.

For the patch commands, the *Bank* flag of @fig-patch-command selects the destination bank of `STORE_PATCH` between the current bank and `a2`; the other bits of the subcode are echoed in the answer. The checksum write commands (`SEND_PATCH_CHECKSUM`, `STORE_PATCH_CHECKSUM`) are ignored when received.

The dispatcher ignores `SEND_BANK_CHECKSUM` and `SEND_STATUS` when they arrive from a controller; they exist as response commands only. It also ignores every command absent from the table.

== Firmware commands

#figure(
  frame(
    bytefield(
      bpr: 64,
      byte-ruler(8),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(1, fill: l_gray)[00],
      bytes(1, fill: l_blue)[sel],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 00, F7]),
    (l_blue, [selector at 0x05]),
    (l_payload, [payload, present when the command carries one]),
  ),
  caption: [A firmware command],
) <fig-firmware-frame>

The firmware commands are reserved for firmware updates and are dangerous. `UPDATE_HEADER` arms the update flag and resets into the bootloader; `UPDATE_DATA` and `UPDATE_FINAL` are handled only by the bootloader in update mode. `GET_VERSION` and `UPLOAD_TABLE` are handled by the running application.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Name*], [*Selector*], [*Answer*], [*Payload*], [*Role*]),
    [`GET_VERSION`], [`70`], [`GET_VERSION`], [none], [Read the boot/PW word and the OS word],
    [`UPDATE_HEADER`], [`71`], [none], [8 bytes], [Arm the update flag and reset into the bootloader],
    [`UPDATE_DATA`], [`72`], [none], [37 septets], [Carry a 32-byte block of the firmware image],
    [`UPDATE_FINAL`], [`73`], [none], [37 septets], [Carry the first 32 bytes of the image],
    [`UPLOAD_TABLE`], [`74`], [none], [256 bytes], [Load 128 14-bit values into a RAM table],
  ),
  caption: [The firmware commands],
)

#caveat[
  These commands reprogram the firmware. Use them only for a firmware update, with a valid image, and send `UPDATE_DATA` and `UPDATE_FINAL` only after the instrument has restarted in update mode. A wrong image or an interrupted transfer can leave the instrument in its bootloader.
]

#cref(<chap-update>) describes the firmware update container and the version answer.

== Version query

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
    (l_blue, [selector 70]),
  ),
  caption: [The GET_VERSION request],
)

The MiniNova ignores the standard Universal Identity Request. `GET_VERSION` plays that role. The request is 7 bytes.

The answer is 19 bytes. It carries 2 words of 5 nibble bytes each, most significant nibble first:

#figure(
  frame(
    bytefield(
      bpr: 152,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(4, fill: l_gray)[00 20 29 00],
      bytes(1, fill: l_blue)[70],
      bytes(5, fill: l_orange)[w1…],
      bytes(5, fill: l_green)[w2…],
      bytes(2, fill: l_gray)[0E 01],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [selector 70]),
    (l_orange, [boot/PW word, 5 nibble bytes]),
    (l_green, [OS word, 5 nibble bytes]),
  ),
  caption: [The answer to GET_VERSION],
) <fig-version>

The nibble bytes are binary values `00` to `0F`, 1 per nibble. Each word reads as a 5-nibble number: the first response is `0x1001` and the second `0x1169`. The image of firmware 1.2.7.4 carries the OS word `0x1274`.

== State changes

A send, store or settings command changes the instrument state and sends no message back. To verify a write, request the object back and compare it with what was sent. The same rule applies to a bank operation and to a panel control write: read the patch or the status back to confirm the result.

The checksum form of a patch write has no effect: the instrument rejects every write message with the Chk bit of @fig-patch-command set. #cref(<chap-checksums>) gives the checksum messages and the bank operations.
