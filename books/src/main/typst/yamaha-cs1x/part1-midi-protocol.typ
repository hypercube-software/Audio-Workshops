#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-midi-protocol")

The CS1x native protocol uses Yamaha manufacturer ID `43` and model ID `4B`. Every native message
starts with `F0 43`, the device number and the model ID `4B`, and ends with `F7`. The XG protocol
uses model ID `4C`; #cref(<chap-xg-protocol>) describes its messages and commands.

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
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[cn],
      bytes(1, fill: l_gray)[4B],
      bytes(1, fill: l_payload)[body…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4B, F7]),
    (l_blue, [command class c and device number n]),
    (l_payload, [count, address and data]),
  ),
  caption: [A CS1x native message],
)

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Byte offset*], [*Size*], [*Value*], [*Field*]),
    [`0`], [1], [`F0`], [Start of SysEx],
    [`1`], [1], [`43`], [Yamaha manufacturer ID],
    [`2`], [1], [`1n`, `0n`, `2n` or `3n`], [Device number `n` and message class],
    [`3`], [1], [`4B`], [CS1x native model ID],
    [`4` to `n-1`], [varies], [Depends on the message], [Count, address and data],
    [`n`], [1], [`F7`], [End of SysEx],
  ),
  caption: [The fields of a CS1x native message],
)

The *device number* is the SysEx address of the instrument. It selects which CS1x answers when
several share 1 MIDI cable. It is a value from `0` to `15` in the message, shown as `1` to `16` on
the panel. The CS1x System parameter "MIDI Device Number" at `0x500004` also offers `all` (`10`)
and `off` (`11`); the default is `all` (`10`). With `off`, the instrument accepts no SysEx bulk or
parameter message. The device number is not a MIDI channel: a SysEx message carries no MIDI channel
number in its header.

== The command byte

The byte at offset 2 selects the message class; the low nibble carries the device number `n`. This
guide names each command after the operation that it performs; the table is the reference of those
names.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Name*], [*Code*], [*Answer*], [*Role*]),
    [`CMD_PARAM`], [`1n 4B`], [—], [Write 1 parameter or a contiguous group of parameter bytes],
    [`DMP_BLOCK`], [`0n 4B`], [—], [Carry a block, as a write or as the answer to `CMD_QBLOCK`],
    [`CMD_QBLOCK`], [`2n 4B`], [`DMP_BLOCK`], [Read a block at a 3-byte address],
    [`CMD_QPARAM`], [`3n 4B`], [`CMD_PARAM`], [Read 1 parameter or a contiguous group of parameters],
  ),
  caption: [The CS1x native commands],
)

`CMD_PARAM` writes parameter data. It carries no byte count and no checksum; the length of the data
is the size of the addressed parameter, from 1 to 4 bytes.

`DMP_BLOCK` carries a block, either as a write or as the answer to a `CMD_QBLOCK` request. It
carries a 2-byte count, a 3-byte start address, the data and a checksum. The response to a native
`CMD_QBLOCK` is therefore a `DMP_BLOCK` message, and its first data byte is at offset 9 of the
message.

`CMD_QPARAM` requests the current value of 1 parameter or a contiguous group. The answer is a
`CMD_PARAM` message with the same address and the current data.

== Parameter Change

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
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_gray)[4B],
      bytes(3, fill: l_green)[aa aa aa],
      bytes(1, fill: l_payload)[dd…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4B]),
    (l_blue, [message class 1n and device number n]),
    (l_green, [address High, Mid, Low]),
    (l_payload, [parameter data, 1 to 4 bytes]),
  ),
  caption: [CMD_PARAM],
)

The address is 3 bytes, from high to low: `aa aa aa`. The data follows the address with the size of
the parameter. A multi-byte parameter is sent in 1 message with all its bytes.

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
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_gray)[4B],
      bytes(3, fill: l_green)[aa aa aa],
      bytes(1, fill: l_payload)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4B]),
    (l_blue, [message class 1n and device number n]),
    (l_green, [address High, Mid, Low]),
    (l_payload, [parameter data]),
  ),
  caption: [Writing a 1-byte parameter with CMD_PARAM],
)

The example sets the Performance Receive Channel at `0x500000` to `0`: `F0 43 10 4B 50 00 00 00
F7`.

== Bulk Dump

#figure(
  frame(
    bytefield(
      bpr: 96,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_gray)[4B],
      bytes(2, fill: l_orange)[bb bb],
      bytes(3, fill: l_green)[aa aa aa],
      bytes(1, fill: l_payload)[dd…],
      bytes(1, fill: l_purple)[cc],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4B]),
    (l_blue, [message class 0n and device number n]),
    (l_orange, [byte count MSB and LSB]),
    (l_green, [start address High, Mid, Low]),
    (l_payload, [block data, byte count bytes]),
    (l_purple, [checksum]),
  ),
  caption: [DMP_BLOCK],
)

The *byte count* is 2 bytes, from `00 00` to `7F 7F`. It is the number of data
bytes, not the length of the message. The data begins at message offset 9. The *checksum* is 1 byte;
the message is followed by `F7`. The checksum rule is the Yamaha 7-bit checksum given in
#cref(<chap-xg-protocol>). The CS1x native and XG bulk messages use the same rule.

The maximum bulk packet is 513 bytes per message. A larger block is split into several messages,
with more than 120 ms between packets.

== Dump Request and Parameter Request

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
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[2n],
      bytes(1, fill: l_gray)[4B],
      bytes(3, fill: l_green)[aa aa aa],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4B]),
    (l_blue, [message class 2n and device number n]),
    (l_green, [start address High, Mid, Low]),
  ),
  caption: [CMD_QBLOCK],
)

`CMD_QBLOCK` is 8 bytes long and carries the 3-byte start address of a block. The answer is a
`DMP_BLOCK` message from the same address.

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
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[3n],
      bytes(1, fill: l_gray)[4B],
      bytes(3, fill: l_green)[aa aa aa],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4B]),
    (l_blue, [message class 3n and device number n]),
    (l_green, [address High, Mid, Low]),
  ),
  caption: [CMD_QPARAM],
)

`CMD_QPARAM` is also 8 bytes long. The answer is a `CMD_PARAM` message with the current data at the
same address. The Data List lists the blocks that answer the native requests: the CS1x System, the
User Performance Common and Layers, and the current Performance. The current Performance is ignored
in Multi mode.

== The native blocks and their lengths

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Block*], [*Request address*], [*Data size*], [*Response size*]),
    [CS1x System], [`50 00 00`], [`18`], [`23`],
    [Current Performance Common], [`60 00 00`], [`2E`], [`39`],
    [Current Performance Common FX], [`60 00 30`], [`17`], [`22`],
    [Current Performance Common CC], [`60 00 50`], [`09`], [`14`],
    [Current Performance Layer L], [`60 0L 00`], [`29`], [`34`],
    [User Performance Common], [`70 pp 00`], [`2E`], [`39`],
    [User Performance Common FX], [`70 pp 30`], [`15`], [`20`],
    [User Performance Common CC], [`70 pp 50`], [`09`], [`14`],
    [User Performance Layer L], [`71..74 pp 00`], [`29`], [`34`],
  ),
  caption: [The native blocks and their response sizes],
)

All sizes are hexadecimal. The response size is the data size plus the 11 bytes of the `DMP_BLOCK`
overhead, `F7` included. `L` is the Layer number from 1 to 4 and `pp` is the User Performance number
from `00` to `7F`.

== Universal and special messages

The CS1x also receives and sends the universal messages and the special messages below.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Name*], [*Message*], [*Role*]),
    [`CMD_GM_ON`], [`F0 7E 7F 09 01 F7`], [GM System On; select the GM configuration inside XG mode],
    [`MSG_ID_REQ`], [`F0 7E 0n 06 01 F7`], [Identity Request],
    [`MSG_ID_REPLY`], [`F0 7E 7F 06 02 43 00 41 dd dd 00 00 00 vv F7`], [Identity Reply],
    [`CMD_MASTER_VOLUME`], [`F0 7F 7F 04 01 ll mm F7`], [MIDI Master Volume],
    [`CMD_MASTER_TUNE`], [`F0 43 1n 27 30 00 00 mm ll cc F7`], [MIDI Master Tuning],
    [`CMD_GS_ON`], [`F0 41 1n 42 12 40 00 7F 00 41 F7`], [Roland GS Reset; enters GS mode],
    [`MSG_ACTIVE_SENSE`], [`FE`], [Active Sensing],
  ),
  caption: [The universal and special messages],
)

`CMD_GM_ON` keeps the CS1x in XG mode and resets the XG parameters to the GM Level 1 values. The
reset takes about 50 ms, so a sender waits before the next message. #cref(<chap-modes>) lists the
GM configuration values.

The Identity Request is accepted whatever the device number setting. The Identity Reply carries
`10 02` in the 2 `dd` bytes for the CS1x, model bytes `00 41` after the Yamaha ID, and the TG
support level `01` in `vv`.

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_blue)[7E],
      bytes(1, fill: l_orange)[7F],
      bytes(1, fill: l_green)[06],
      bytes(1, fill: l_purple)[02],
      bytes(1, fill: l_gray)[43],
      bytes(2, fill: l_yellow)[00 41],
      bytes(2, fill: l_red)[10 02],
      bytes(3, fill: l_gray)[00 00 00],
      bytes(1, fill: l_blue)[01],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model and level bytes, F7]),
    (l_blue, [7E universal non-realtime, 01 TG support level = XG]),
    (l_orange, [7F device ID]),
    (l_green, [06 general information]),
    (l_purple, [02 Identity Reply]),
    (l_yellow, [00 41 model bytes]),
    (l_red, [dd dd device code 10 02]),
  ),
  caption: [The Identity Reply of the CS1x],
)

`CMD_MASTER_VOLUME` carries `ll` in byte 5, which the CS1x ignores, and `mm` in byte 6, the volume
from `0` to `127`. `CMD_MASTER_TUNE` carries `mm` and `ll`, the 2 bytes of the tuning value; `n` and
`cc` are ignored by the recipient. The Data List gives T = M × 200/256 − 100 for the tuning, with M
formed from `mm` and `ll`. The centre value is `40 00`.

`CMD_GS_ON` is the Roland GS Reset. It switches the CS1x to GS mode, its compatibility mode for
Roland GS. The message is a Roland DT1 with manufacturer ID `41`, model ID `42`, address `40 00 7F`,
data `00` and checksum `41`.

GS mode ends with:

- `CMD_XG_ON` or `CMD_GM_ON`;
- a `CMD_PARAM` at `0x500006`, with data `01` for XG mode or `03` for Performance mode;
- the PERFORMANCE or MULTI button.

`MSG_ACTIVE_SENSE` is sent about every 175 ms. If no MIDI data arrives for about 300 to 350 ms after
the last `FE`, the CS1x clears its receive buffer and applies All Sound Off, All Notes Off and Reset
All Controllers.

== The initial handshake

A tool reads the identity and the System block before it edits the instrument:

1. Send `MSG_ID_REQ` to confirm the model.
2. Read the CS1x System at `0x500000` with `CMD_QBLOCK`.
3. Read the current Performance blocks and the User Performance blocks as needed.

The instrument answers each `CMD_QBLOCK` with 1 `DMP_BLOCK`. The 2-byte count of the answer gives the
size of the block, and the first data byte follows the 3 address bytes at message offset 9.
