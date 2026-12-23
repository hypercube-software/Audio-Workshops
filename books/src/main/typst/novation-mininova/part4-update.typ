#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Firmware update", l: "chap-update")

The firmware commands are dangerous and reserved for firmware updates. `UPDATE_HEADER` arms the update flag and resets into the bootloader; `UPDATE_DATA` and `UPDATE_FINAL` are handled only by the bootloader in update mode. `GET_VERSION` and `UPLOAD_TABLE` are handled by the running application.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Selector*], [*Name*], [*Message*], [*Role*]),
    [`70`], [`GET_VERSION`], [7 / 19], [Version query and answer, 2 words of 5 nibbles and `0E 01`],
    [`71`], [`UPDATE_HEADER`], [15], [8-byte header: `00 1E 00 00` and 4 version digits],
    [`72`], [`UPDATE_DATA`], [44], [37 septets carrying 32 bytes of the image],
    [`73`], [`UPDATE_FINAL`], [44], [37 septets carrying the first 32 bytes of the image],
    [`74`], [`UPLOAD_TABLE`], [264], [Selector byte and 128 14-bit values],
  ),
  caption: [The firmware commands],
)

== The update header

#figure(
  frame(
    bytefield(
      bpr: 120,
      byte-ruler(15),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(1, fill: l_gray)[00],
      bytes(1, fill: l_blue)[71],
      bytes(8, fill: l_orange)[00 1E 00 00 v1 v2 v3 v4],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 00, F7]),
    (l_blue, [selector 71]),
    (l_orange, [header and version digits]),
  ),
  caption: [The UPDATE_HEADER message],
)

`UPDATE_HEADER` is 15 bytes.

Bytes `0x06` and `0x07` must be `00` and `1E`. Bytes `0x0A` to `0x0D` are the 4 decimal digits of the version, 1 digit per byte: `01 02 07 04` reads 1.2.7.4. On reception the instrument sets the update flag and resets the processor into the bootloader. The header was never sent to a device in the preparation of this guide.

#caveat[
  These are firmware update commands and are dangerous. A firmware update replaces the main flash. Verify the image and its version before sending `UPDATE_HEADER`, and send `UPDATE_DATA` and `UPDATE_FINAL` only after the instrument has restarted in update mode. A wrong image or an interrupted transfer can leave the instrument in its bootloader.
]

== The image blocks

#figure(
  frame(
    bytefield(
      bpr: 64,
      byte-ruler(8),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(1, fill: l_gray)[00],
      bytes(1, fill: l_blue)[72],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 00, F7]),
    (l_blue, [selector 72 or 73]),
    (l_payload, [37 septets omitted]),
  ),
  caption: [The UPDATE_DATA and UPDATE_FINAL messages],
)

`UPDATE_DATA` and `UPDATE_FINAL` are 44 bytes each: the 5-byte prefix, the selector, 37 septets and `F7`. Each 37-septet body carries 32 image bytes using the bit stream packing of #cref(<chap-encodings>).

The ellipsis field stands for the 37 septets (32 image bytes). The final block uses `UPDATE_FINAL`; it carries the first 32 bytes of the image, followed by the data blocks in order:

#nonum[
```
image = unpack32(final_0x73) + concat(unpack32(block_0x72) ...)
```
]

The update file `mininova_release_app_1274_and_boot_8003.syx` contains 1 `UPDATE_HEADER` message, 3 853 `UPDATE_DATA` messages and 1 `UPDATE_FINAL` message. The decoded image is 123 328 bytes, loaded at `0x08003800`, with SHA-256 digest `ea43c8869be7ca9e9dc36f9d54ac0b99cff688e7588f387bf592565d9a7d3131`.

== The version query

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
  caption: [The GET_VERSION request],
)

`GET_VERSION` is a 7-byte request.

The 19-byte answer has 2 words of 5 nibble bytes; @fig-version gives the message layout. The first word is the boot/PW version, the second the OS version. The final bytes `0E 01` are constant in the captured responses; their meaning is not established. A unit running OS 1.1.6.9 answers words `0x1001` and `0x1169`; the image 1274 carries the OS word `0x1274`.

== The table upload

#figure(
  frame(
    bytefield(
      bpr: 72,
      byte-ruler(9),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(1, fill: l_gray)[00],
      bytes(1, fill: l_blue)[74],
      bytes(1, fill: l_orange)[sel],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 00, F7]),
    (l_blue, [selector 74]),
    (l_orange, [table selector]),
    (l_payload, [256 bytes omitted]),
  ),
  caption: [The UPLOAD_TABLE message],
)

`UPLOAD_TABLE` is accepted only at the exact length of 264 bytes.

The ellipsis field stands for the 256 payload bytes (128 14-bit values). The `sel` byte at `0x06` selects 1 of the 2 128-word RAM tables (`00` table 0, a value other than `00` selects table 1). Each value occupies 2 bytes: `value = byte_lo + (byte_hi << 7)`, a 14-bit little-endian 7-bit pair stored as a 16-bit word. The instrument copies the 128 words into the selected table and marks it valid. The 2 tables are read by a binary-search lookup routine over flash tables; their role is not established. This message is documented for completeness and was never sent to a device.
