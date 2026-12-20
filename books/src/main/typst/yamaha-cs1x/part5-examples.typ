#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Complete messages", l: "chap-examples")

The examples below use device number `n = 0`. A real sender replaces `n` with the device number of
its CS1x, or uses the value that corresponds to the `all` setting.

== Selecting a mode

Set Performance mode with a `CMD_PARAM` at `0x500006` and data `03`:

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
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_gray)[4B],
      bytes(3, fill: l_green)[50 00 06],
      bytes(1, fill: l_payload)[03],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43, 4B, F7]),
    (l_blue, [1n 4B with n = 0]),
    (l_green, [address 500006]),
    (l_payload, [Sound Module Mode = 03]),
  ),
  caption: [Setting Performance mode],
)

Enter XG mode with `CMD_XG_ON`:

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
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_gray)[4C],
      bytes(3, fill: l_green)[00 00 7E],
      bytes(1, fill: l_payload)[00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43, 4C, F7]),
    (l_blue, [1n 4C with n = 0]),
    (l_green, [XG System On address]),
    (l_payload, [data 00]),
  ),
  caption: [CMD_XG_ON],
)

== Reading and writing a block

Read the CS1x System with `CMD_QBLOCK` at `0x500000`:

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
      bytes(1, fill: l_blue)[20],
      bytes(1, fill: l_gray)[4B],
      bytes(3, fill: l_green)[50 00 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43, 4B, F7]),
    (l_blue, [2n 4B with n = 0]),
    (l_green, [CS1x System address]),
  ),
  caption: [Reading the CS1x System],
)

The answer is a `DMP_BLOCK` from `0x500000` with byte count `00 18`, 24 data bytes and the checksum
`61`. Its first data byte is at offset 9.

Read the Common block of User Performance 1 with `CMD_QBLOCK` at `0x700000`:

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
      bytes(1, fill: l_blue)[20],
      bytes(1, fill: l_gray)[4B],
      bytes(3, fill: l_green)[70 00 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43, 4B, F7]),
    (l_blue, [2n 4B with n = 0]),
    (l_green, [User Performance 1 Common address]),
  ),
  caption: [Reading a User Performance Common block],
)

Read the XG System with `CMD_QBLOCK` at `0x000000`:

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
      bytes(1, fill: l_blue)[20],
      bytes(1, fill: l_gray)[4C],
      bytes(3, fill: l_green)[00 00 00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43, 4C, F7]),
    (l_blue, [2n 4C with n = 0]),
    (l_green, [XG System address]),
  ),
  caption: [Reading the XG System],
)

The answer is 18 bytes long:

#figure(
  frame(
    bytefield(
      bpr: 144,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_gray)[4C],
      bytes(2, fill: l_orange)[00 07],
      bytes(3, fill: l_green)[00 00 00],
      bytes(7, fill: l_payload)[00 04 00 00 7F 00 40],
      bytes(1, fill: l_purple)[36],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43, 4C, F7]),
    (l_blue, [0n 4C with n = 0]),
    (l_orange, [byte count 7]),
    (l_green, [XG System address]),
    (l_payload, [data 7 bytes]),
    (l_purple, [checksum 36]),
  ),
  caption: [The XG System answer],
)

Set the XG Master Volume at `0x000004` to 127 with `CMD_PARAM`:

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
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_gray)[4C],
      bytes(3, fill: l_green)[00 00 04],
      bytes(1, fill: l_payload)[7F],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43, 4C, F7]),
    (l_blue, [1n 4C with n = 0]),
    (l_green, [Master Volume address]),
    (l_payload, [volume 127]),
  ),
  caption: [Setting the XG Master Volume],
)

== Asking the identity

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
      bytes(1, fill: l_orange)[7F],
      bytes(1, fill: l_green)[06],
      bytes(1, fill: l_purple)[01],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, F7]),
    (l_blue, [7E universal non-realtime]),
    (l_orange, [7F device ID]),
    (l_green, [06 general information]),
    (l_purple, [01 Identity Request]),
  ),
  caption: [MSG_ID_REQ],
)

The CS1x answers with `MSG_ID_REPLY`: `F0 7E 7F 06 02 43 00 41 10 02 00 00 00 01 F7`.
