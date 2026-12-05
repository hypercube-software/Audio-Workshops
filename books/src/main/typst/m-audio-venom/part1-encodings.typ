#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Value encodings", l: "chap-encodings")

The Venom carries 3 kinds of content over the 7-bit channel of MIDI: a block of 8-bit bytes, a
14-bit value and an ASCII name. Each has its own encoding.

== Block dumps: 8 bits to 7 bits

A block dump transports bytes of 8 bits. The sending side groups them by 7 and turns each group into
8 MIDI bytes: 1 byte of high bits, then the 7 bytes with their high bit cleared.

#nonum[
```text
useful : b0 b1 b2 b3 b4 b5 b6          (7 bytes, 8 bits each)
wire   : m  c0 c1 c2 c3 c4 c5 c6       (8 bytes, 7 bits each)

m  = ((b0 >> 7) << 6) | ((b1 >> 7) << 5) | ... | ((b6 >> 7) << 0)
ck = bk & 0x7F
```
]

The first byte `m` carries the high bits of the 7 useful bytes, from the first byte in bit 6 to the
last byte in bit 0. The following bytes carry the low 7 bits of each useful byte, in the same order.

A last group can be partial. For `n` useful bytes, only the `n` first bits of `m` carry a high bit;
the remaining bits are zero. The receiver knows the size of the block, so it reads `n` useful bytes
from the group.

The size of a block on the wire follows from the number of useful bytes:

#nonum[
```text
wire = N + ceil(N / 7)
```
]

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Block*], [*Useful bytes*], [*Wire bytes*]),
    [Global], [20], [23],
    [Single], [199], [228],
    [Multi], [173], [198],
    [Multi part], [199], [228],
    [Effects], [30], [35],
    [Arp header], [20], [23],
    [Arp pattern], [1024], [1171],
  ),
  caption: [The size of each block on the wire],
)

== The checksum

A block dump ends with a checksum. The sum starts at the command and covers the command, the 3
address bytes and every data byte.

#nonum[
```text
sum = cmd + a1 + a2 + a3 + data[0] + ... + data[n-1]
cs  = (0x80 - (sum & 0x7F)) & 0x7F        (0x80 becomes 0)
```
]

The manufacturer prefix, the device class and the device ID are outside the sum. The receiver adds
the same bytes and the checksum; the total modulo 128 is zero when the message is intact.

For instance, a block dump whose command and address sum to `0x02`, with data bytes at zero, ends
with `7E`: `0x80 - 0x02 = 0x7E`.

The checksum exists on the block dumps only: the data types `00` to `04` of a `DMP_DATA` message. An
individual parameter, a name and a command without data carry no checksum.

== Individual parameters: 14 bits on 2 bytes

An individual parameter carries a 14-bit value on 2 MIDI bytes, most significant byte first.

#nonum[
```text
value = data0 * 128 + data1
```
]

The parameter offset uses the same encoding in the 2 address bytes:

#nonum[
```text
offset = a2 * 128 + a3
```
]

For instance, offset `0x0134` is sent as `01 34`. The value `0x02FF` is sent as `05 7F`.

An individual parameter message carries no packing and no checksum. Its length is 13 bytes.

== On/Off fields

A field marked *Off/On* in a parameter table is a byte, not a flag of 1 bit. The value `0` to `63`
selects Off and the value `64` to `127` selects On. The instrument accepts the full range, so a
reader that compares a stored value with `0` tests the Off state only; a writer sends `0` or `127`.

== Names

A name is an ASCII string of 10 characters at most. The instrument completes a shorter name with
spaces (`0x20`). The characters travel raw, without packing and without a checksum; `F7` ends the
message.

The Single patch, the Multi and the Arp header each carry a name. A name message names the object by
its bank and program, and carries the characters directly.

== Which encoding for which content

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Content*], [*7-bit form*], [*Checksum*], [*Data type*]),
    [Block], [8-to-7 packing], [Yes], [`00` to `04`],
    [Individual parameter], [14-bit value on 2 bytes], [No], [`08` to `14`],
    [Name], [ASCII, space padded], [No], [`05` to `07`],
    [Service command], [None or ASCII], [No], [`00`, `09`, `7D` to `7F`],
  ),
  caption: [The encoding of each kind of content],
)
