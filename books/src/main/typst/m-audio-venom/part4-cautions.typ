#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Cautions", l: "chap-cautions")

The protocol has a small number of rules that a wrong implementation breaks without an explicit
error. The sections below group them by subject.

#caveat[
  *A write replaces data.* A block write replaces the object at its destination, and
  `CMD_RESTORE` erases the user memory. Read and keep the object before a write, and test on a patch
  that you can lose.
]

== The checksum and the encodings

- The checksum starts at the command. It covers the command, the 3 address bytes, the data and the
  checksum itself.
- The manufacturer prefix, the device class and the device ID are outside the checksum.
- An individual parameter uses a 14-bit value on 2 bytes, most significant byte first.
- A block uses the 8-to-7 packing, not the 14-bit encoding.
- A name is raw ASCII. It uses neither packing nor checksum.

A checksum error or a wrong length makes the receiver answer `MSG_NAK`; the sender repeats the
message.

== The sizes

- The Single block has 199 useful bytes. Dump index `29` is reserved; the block is not 198 bytes.
- The Global block has 20 useful bytes. Dump index `19` is reserved; the block is not 19 bytes.
- The Arp pattern has 1024 useful bytes and 1171 wire bytes.
- The longest message is the Arp pattern, at 1183 bytes. A receive buffer of 1200 bytes holds it.

A Multi part is a complete Single block of 199 useful bytes, not a subset of the Multi.

== The banks

- The bank of a message is 1-based: `01` is bank A, `04` is bank D.
- `PartMap [PARTn].Bank` is 0-based: `0` is bank A, `3` is bank D.
- `SglParam.SaveBank` runs from `0` to `3` for a Single and from `0` to `1` for a Multi.
- A request with bank `00` asks for all patches; a recall with bank `00` changes the mode and
  recalls no patch.

== The service messages

- `MSG_ACK` has code `7F`; `MSG_NAK` has code `7E`.
- The ACK message carries `7F` as its device ID.
- An individual parameter and a name receive no ACK.

== The data type `15`

Data type `15` carries internal data whose format the specification does not describe. A host that
meets it leaves it alone.

== The device ID

Device ID `7F` addresses every instrument. The Identity Reply of the Venom carries `7F` whatever the
ID of the request. The device ID is not a MIDI channel.

== The mode and the patch selection

The mode of the instrument and the selection of a patch are not SysEx parameters. A host uses
`CMD_RECALL` to recall a patch and to change the mode, and `CMD_STORE` to store the edit buffer.
