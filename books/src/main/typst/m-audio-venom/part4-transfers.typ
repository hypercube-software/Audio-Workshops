#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Block transfers", l: "chap-transfers")

A block dump is 1 message. The instrument does not fragment it, and the receiver does not
acknowledge it at the level of MIDI packets: it answers with 1 service message after the whole
message.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Name*], [*Code*], [*Role*]),
    [`MSG_ACK`], [`7F`], [The block arrived with the right length and checksum],
    [`MSG_NAK`], [`7E`], [The block is incorrect; the sender repeats it],
    [`MSG_CANCEL`], [`7D`], [The transfer is abandoned],
  ),
  caption: [The 3 service messages],
)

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
      bytes(3, fill: l_gray)[00 01 05],
      bytes(1, fill: l_gray)[21],
      bytes(1, fill: l_orange)[7F],
      bytes(1, fill: l_blue)[7F],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_orange, [7F device ID of the answer]),
    (l_blue, [7F command, ACK]),
  ),
  caption: [The ACK message],
)

The ACK message carries `7F` as its device ID, whatever the ID of the request. `MSG_NAK` and
`MSG_CANCEL` carry the device ID of the instrument and the same 8-byte frame around their command.

== The rules

A block dump follows this sequence:

- The sender sends the complete block in 1 `DMP_DATA` message.
- The receiver checks the length and the checksum. It answers `MSG_ACK` when both are correct.
- The receiver answers `MSG_NAK` when the message is incorrect. The sender sends the same block
  again.
- After 3 consecutive failures, or after 1 second without the expected message, the receiver sends
  `MSG_CANCEL`. The sender stops the transfer.

An individual parameter and a name are not acknowledged. A read is answered by a `DMP_DATA` message;
the instrument sends no ACK after the answer.

== The objects that fit in 1 message

The Single patch, the Multi, the Global block, the Effects block and the Arp header each fit in 1
message. The Arp pattern is the only block whose message is long enough to exercise the handshake:
1183 bytes, or 1171 wire bytes for the block.

#caveat[
  *Back up before a write.* A block write replaces the object at its destination, and
  `CMD_RESTORE` erases the user memory. Send a read of the object first, keep the answer, and test a
  write on a patch that you can lose.
]
