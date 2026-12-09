#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

Every message of the Venom begins with the same 5 bytes: the SysEx start, the M-Audio manufacturer
ID `00 01 05` and the device class `21`. A device ID and a command follow, then 3 address bytes. The
body of the command comes next, and the message ends with `F7`.

#figure(
  frame(
    bytefield(
      bpr: 112,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_blue)[dd],
      bytes(1, fill: l_orange)[cc],
      bytes(3, fill: l_green)[a1 a2 a3],
      bytes(2, fill: l_payload)[data…],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 00 01 05, device class 21]),
    (l_blue, [device ID]),
    (l_orange, [command]),
    (l_green, [address]),
    (l_payload, [data, its size depends on the command]),
    (l_purple, [checksum, present on block dumps]),
  ),
  caption: [A Venom message],
) <fig-frame>

The offsets above the bytes are hexadecimal positions in the message. The address is present on the
commands that carry data. The 5 service commands `CMD_VERSION`, `CMD_RESTORE`, `MSG_CANCEL`,
`MSG_NAK` and `MSG_ACK` carry no address: the command is followed directly by `F7`, or by the ASCII
version string for `CMD_VERSION`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Byte offset*], [*Size*], [*Value*], [*Field*]),
    [`0`], [1], [`F0`], [Start of SysEx],
    [`1` to `3`], [3], [`00 01 05`], [M-Audio / Avid manufacturer ID],
    [`4`], [1], [`21`], [Device class of the Venom],
    [`5`], [1], [Device ID], [`00` to `7F`; `7F` addresses every instrument],
    [`6`], [1], [Command], [See the command table below],
    [`7` to `9`], [3], [Address], [Data type and parameter offset, or object and program],
    [`0A` to `n-2`], [n], [Data], [Its size and meaning depend on the command],
    [`n-1`], [1], [Checksum], [Present on block dumps only],
    [`n`], [1], [`F7`], [End of SysEx],
  ),
  caption: [The fields of a message],
)

Every byte between `F0` and `F7` is a MIDI data byte, from `00` to `7F`. A byte of the body that
carries 8 bits is split or packed as described in #cref(<chap-encodings>).

== The device ID

The *device ID* is the SysEx address of the instrument. It selects which Venom answers when several
share 1 MIDI cable. It is a byte of the message, from `00` to `7F`, and it has nothing to do with a
MIDI channel: a message can carry a device ID on any channel, and a channel message never carries
one.

The value `7F` addresses every instrument. The Identity Reply of the Venom carries `7F` as its
device ID, whatever the ID of the request.

== The commands

The command byte selects the operation. This guide names each command after the operation that it
performs; this table is the only place where the code appears.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Name*], [*Code*], [*Answer*], [*Role*]),
    [`CMD_VERSION`], [`00`], [`CMD_VERSION`], [Read the firmware version as an ASCII string],
    [`CMD_READ`], [`01`], [`DMP_DATA`], [Read a block, 1 parameter or 1 name],
    [`DMP_DATA`], [`02`], [—], [Carry a block, 1 parameter or 1 name, as a write or as an answer],
    [`CMD_RECALL`], [`05`], [`MSG_ACK` / `MSG_NAK`], [Recall a stored Single or Multi],
    [`CMD_STORE`], [`06`], [`MSG_ACK` / `MSG_NAK`], [Store the edit buffer in a bank and program],
    [`CMD_RESTORE`], [`09`], [`MSG_ACK`], [Restore the factory defaults],
    [`MSG_CANCEL`], [`7D`], [—], [Abandon a transfer],
    [`MSG_NAK`], [`7E`], [—], [Report a bad message; the sender repeats it],
    [`MSG_ACK`], [`7F`], [—], [Report a good message; the sender continues],
  ),
  caption: [The commands of the Venom],
)

`CMD_VERSION` carries no address and asks for the version string. The answer repeats the command
and carries the string as ASCII characters, without a checksum. Firmware 1.15.4-3904 answers
`venom 1.15.4-3904 by pmaresh`.

`CMD_READ` carries a data type in `<a1>` and a parameter offset or a bank and program in `<a2>` and
`<a3>`. Its answer is 1 `DMP_DATA` message at the same address. `DMP_DATA` carries a block, a
14-bit value or an ASCII name, depending on `<a1>`; #cref(<chap-addressing>) gives the data type of
each object. The same `DMP_DATA` message sent to the instrument writes the object: a block received
from a read can be sent back unchanged.

`CMD_RECALL` and `CMD_STORE` name an object in `<a1>`, a bank in `<a2>` and a program in `<a3>`. The
object is `01` for a Single and `02` for a Multi. The bank is 1-based, from `01`, and the program
runs from `00` to `7F`. A recall with bank `00` changes the mode of the instrument and recalls no
patch. A store replaces the object at the named destination; the instrument answers `MSG_NAK` when
the destination is read-only.

`CMD_RESTORE` carries no address. It erases the user memory and restores the factory settings; the
instrument answers `MSG_ACK`.

`MSG_ACK`, `MSG_NAK` and `MSG_CANCEL` belong to the transfer handshake. #cref(<chap-transfers>)
describes them.

== Message lengths

The length of a message follows from the command and from the size of its body.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Message*], [*Length*], [*Content*]),
    [Command without address], [8], [`F0`, manufacturer, class, device ID, command, `F7`],
    [Command with address], [11], [The same with the 3 address bytes],
    [Individual parameter], [13], [The same with a 14-bit value on 2 bytes],
    [Name], [21], [The same with 10 ASCII characters],
    [Global block], [35], [20 useful bytes, 23 wire bytes],
    [Effects block], [47], [30 useful bytes, 35 wire bytes],
    [Arp header], [35], [20 useful bytes, 23 wire bytes],
    [Single patch], [240], [199 useful bytes, 228 wire bytes],
    [Multi], [210], [173 useful bytes, 198 wire bytes],
    [Arp pattern], [1183], [1024 useful bytes, 1171 wire bytes],
  ),
  caption: [The length of the common messages],
)

A name carries no checksum, so its length is 1 byte less than the formula of a block. An Arp pattern
is the longest message of the instrument; a receive buffer of 1200 bytes holds it.

== Identity

The standard MIDI identity request is answered by the Venom.

#figure(
  frame(
    bytefield(
      bpr: 48,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_blue)[7E],
      bytes(1, fill: l_orange)[dd],
      bytes(1, fill: l_green)[06],
      bytes(1, fill: l_purple)[01],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [7E universal non-realtime]),
    (l_orange, [device ID]),
    (l_green, [06 general information]),
    (l_purple, [01 identity request]),
  ),
  caption: [Identity request],
)

The request carries 6 bytes: `7E` selects Universal Non-Realtime SysEx, `06` selects the General
Information sub-ID and `01` selects the Identity Request.

#figure(
  frame(
    bytefield(
      bpr: 136,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_blue)[7E],
      bytes(1, fill: l_orange)[7F],
      bytes(1, fill: l_green)[06],
      bytes(1, fill: l_purple)[02],
      bytes(3, fill: l_green)[00 01 05],
      bytes(2, fill: l_yellow)[63 0E],
      bytes(2, fill: l_gray)[04 41],
      bytes(4, fill: l_red)[31 31 35 34],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [7E universal non-realtime]),
    (l_orange, [7F device ID]),
    (l_green, [06 general information, 00 01 05 M-Audio]),
    (l_purple, [02 identity reply]),
    (l_yellow, [63 0E family]),
    (l_gray, [04 41 member]),
    (l_red, [31 31 35 34 revision]),
  ),
  caption: [Identity answer],
)

The answer repeats the Universal prefix, changes the sub-ID to `02` (Identity Reply), then carries
the manufacturer ID, the family, the member and the revision.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Byte*], [*Value*], [*Meaning*]),
    [`08` to `09`], [`63 0E`], [Family `0x0E63`, least significant byte first],
    [`0A` to `0B`], [`04 41`], [Member `0x4104`, least significant byte first],
    [`0C` to `0F`], [`31 31 35 34`], [Revision as 4 ASCII characters, `1154` for 1.15.4],
  ),
  caption: [The identity fields],
)

The revision is an ASCII string, not an integer. The 4 characters `1154` read as version `1.15.4`.
The identity answer is a Universal SysEx message, outside the Venom prefix and checksum rules.
