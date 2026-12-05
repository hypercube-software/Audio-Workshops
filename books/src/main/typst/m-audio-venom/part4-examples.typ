#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Complete messages", l: "chap-examples")

The messages below use device ID `7F`. A real device ID replaces `7F` in the same position. The
command names are those of #cref(<chap-frames>).

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Operation*], [*Name*], [*Length*]),
    [Read the Single edit buffer], [`CMD_READ`], [11],
    [Read 1 stored Single], [`CMD_READ`], [11],
    [Read 1 parameter], [`CMD_READ`], [11],
    [Write 1 parameter], [`DMP_DATA`], [13],
    [Write a name], [`DMP_DATA`], [21],
    [Recall a Single], [`CMD_RECALL`], [11],
    [Store a Multi], [`CMD_STORE`], [11],
    [Restore the factory defaults], [`CMD_RESTORE`], [8],
  ),
  caption: [The operations of this chapter],
)

== Read the Single edit buffer

Data type `00`, selector `01`, offset `00 00`.

#figure(
  frame(
    bytefield(
      bpr: 88,
      byte-ruler(11),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[01],
      bytes(3, fill: l_green)[00 01 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [01 read]),
    (l_green, [address]),
  ),
  caption: [Reading the Single edit buffer],
)

The instrument answers with 1 `DMP_DATA` message of type `00`, selector `01`, carrying the 199 useful
bytes of the block.

== Read a stored Single

Data type `01`, bank A (`01`), program `127` (`7F`).

#figure(
  frame(
    bytefield(
      bpr: 88,
      byte-ruler(11),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[01],
      bytes(3, fill: l_green)[01 01 7F],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [01 read]),
    (l_green, [type 01, bank A, program 127]),
  ),
  caption: [Reading a stored Single],
)

The answer is a `DMP_DATA` message of type `01` at the same bank and program, with the 199 useful
bytes of the stored patch.

== Read all Arp data

Data type `03`, bank `00`, program `00`.

#figure(
  frame(
    bytefield(
      bpr: 88,
      byte-ruler(11),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[01],
      bytes(3, fill: l_green)[03 00 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [01 read]),
    (l_green, [type 03, bank 00, program 00]),
  ),
  caption: [Reading all Arp data],
)

The instrument answers with the Arp data of the current sound.

== Read 1 parameter

Data type `0C` (Multi part 2), offset `0x0134`, sent as `01 34`.

#figure(
  frame(
    bytefield(
      bpr: 88,
      byte-ruler(11),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[01],
      bytes(3, fill: l_green)[0C 01 34],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [01 read]),
    (l_green, [type 0C, offset 01 34]),
  ),
  caption: [Reading 1 parameter],
)

The answer is a `DMP_DATA` message at the same address, with the 14-bit value on 2 bytes.

== Write 1 parameter

The same address, with the value `0x02FF` sent as `05 7F`.

#figure(
  frame(
    bytefield(
      bpr: 104,
      byte-ruler(13),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[02],
      bytes(3, fill: l_green)[0C 01 34],
      bytes(2, fill: l_yellow)[05 7F],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [02 write]),
    (l_green, [type 0C, offset 01 34]),
    (l_yellow, [14-bit value]),
  ),
  caption: [Writing 1 parameter],
)

The instrument changes the parameter of the Multi part 2 edit buffer. An individual parameter
message carries no checksum and receives no ACK.

== Write a name

Data type `05` (Single name), bank A, program `0`, the 10 characters `Venomous` and 2 spaces.

#figure(
  frame(
    bytefield(
      bpr: 168,
      byte-ruler(21),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[02],
      bytes(3, fill: l_green)[05 01 00],
      bytes(1, fill: l_yellow)[56],
      bytes(1, fill: l_yellow)[65],
      bytes(1, fill: l_yellow)[6E],
      bytes(1, fill: l_yellow)[6F],
      bytes(1, fill: l_yellow)[6D],
      bytes(1, fill: l_yellow)[6F],
      bytes(1, fill: l_yellow)[75],
      bytes(1, fill: l_yellow)[73],
      bytes(1, fill: l_yellow)[20],
      bytes(1, fill: l_yellow)[20],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [02 write]),
    (l_green, [type 05, bank A, program 0]),
    (l_yellow, [name, 10 ASCII bytes]),
  ),
  caption: [Writing a name],
)

The 10 characters follow the address directly, without packing and without a checksum. The name
message writes the name of the stored Single at bank A, program `0`.

== Recall a stored Single

Object `01` (Single), bank D (`04`), program `15` (`0F`).

#figure(
  frame(
    bytefield(
      bpr: 88,
      byte-ruler(11),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[05],
      bytes(3, fill: l_green)[01 04 0F],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [05 recall]),
    (l_green, [Single, bank D, program 15]),
  ),
  caption: [Recalling a stored Single],
)

The instrument recalls the patch and answers `MSG_ACK`, or `MSG_NAK` when the recall fails.

== Store a Multi

Object `02` (Multi), bank B (`02`), program `40` (`28`).

#figure(
  frame(
    bytefield(
      bpr: 88,
      byte-ruler(11),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[06],
      bytes(3, fill: l_green)[02 02 28],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [06 store]),
    (l_green, [Multi, bank B, program 40]),
  ),
  caption: [Storing a Multi],
)

The instrument writes the Multi edit buffer to bank B, program `40`, and answers `MSG_ACK` or
`MSG_NAK`.

== Restore the factory defaults

#figure(
  frame(
    bytefield(
      bpr: 64,
      byte-ruler(8),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[09],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [09 restore]),
  ),
  caption: [Restoring the factory defaults],
)

The command erases the user memory and restores the factory settings. The instrument answers
`MSG_ACK`.

== The ACK message

#figure(
  frame(
    bytefield(
      bpr: 64,
      byte-ruler(8),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[7F],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [7F device ID]),
    (l_orange, [7F ACK]),
  ),
  caption: [The ACK message],
)

The ACK carries `7F` as its device ID and no checksum. #cref(<chap-transfers>) describes the other 2
service messages.

== A Single dump

A Single dump is 1 `DMP_DATA` message of 240 bytes. The figure gives its head and the omitted
payload; the tail and the name are in the description below.

#figure(
  frame(
    bytefield(
      bpr: 136,
      byte-ruler(17),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[02],
      bytes(3, fill: l_green)[01 01 00],
      bytes(4, fill: l_yellow)[00 7F 0C 02],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_red)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [02 write]),
    (l_green, [type 01, bank A, program 0]),
    (l_yellow, [first data bytes]),
    (l_payload, [224 data bytes omitted]),
    (l_red, [checksum]),
  ),
  caption: [A Single dump],
)

The message is 240 bytes. The 228 wire bytes of the block are reduced to the first 4 bytes and an
ellipsis in the figure; 224 data bytes are omitted. The tail of the block carries the name
`Venomous  ` at dump `189` to `198`, and the checksum sits before `F7`.

== A Multi dump

A Multi dump is 1 `DMP_DATA` message of 210 bytes. The figure gives its head and the omitted
payload; the tail and the name are in the description below.

#figure(
  frame(
    bytefield(
      bpr: 136,
      byte-ruler(17),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_orange)[02],
      bytes(3, fill: l_green)[02 01 00],
      bytes(4, fill: l_yellow)[00 00 00 00],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_red)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer, class]),
    (l_blue, [device ID]),
    (l_orange, [02 write]),
    (l_green, [type 02, bank A, program 0]),
    (l_yellow, [first data bytes]),
    (l_payload, [194 data bytes omitted]),
    (l_red, [checksum]),
  ),
  caption: [A Multi dump],
)

The message is 210 bytes. The 198 wire bytes of the block are reduced to the first 4 bytes and an
ellipsis in the figure; 194 data bytes are omitted. The tail of the block carries the name
`Stingray  ` at dump `163` to `172`.

== The identity answer

#figure(
  frame(
    bytefield(
      bpr: 136,
      byte-ruler(17),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_blue)[7E],
      bytes(1, fill: l_orange)[7F],
      bytes(1, fill: l_green)[06],
      bytes(1, fill: l_purple)[02],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(2, fill: l_yellow)[63 0E],
      bytes(2, fill: l_gray)[04 41],
      bytes(4, fill: l_red)[31 31 35 34],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [7E universal non-realtime]),
    (l_orange, [7F device ID]),
    (l_green, [06 general information]),
    (l_purple, [02 identity reply]),
    (l_yellow, [63 0E family]),
    (l_gray, [04 41 member]),
    (l_red, [31 31 35 34 revision]),
  ),
  caption: [The identity answer],
)

The revision `31 31 35 34` is the ASCII string `1154`, which reads as version 1.15.4.
