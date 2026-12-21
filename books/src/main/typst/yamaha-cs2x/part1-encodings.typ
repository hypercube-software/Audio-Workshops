#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Value encodings", l: "chap-encodings")

Since MIDI imposes 7 bits of data on each byte of a SysEx message, the 8-bit data of the device must
be encoded into 7-bit bytes. A SysEx message carries its address and data as bytes from `00` to
`7F`; bit 7 of every byte is `0` and cannot carry device data.

2 methods exist:

- *Bit stream*: the 8 bits of each value are cut into a stream of 7-bit bytes, and bit 7 of every
  byte is `0`. The receiver needs a key that locates each value in the stream; the key depends on
  the manufacturer, often on the model.
- *Nibble*: each 8-bit value is expanded into 2 nibbles, and the nibbles form a stream that fills
  7-bit bytes.

The CS2x uses plain 7-bit bytes for values whose range fits in 7 bits, 2-byte MSB/LSB pairs for
14-bit values, and the nibble method for 2 fields:

- *Plain 7-bit bytes* carry every parameter whose range fits in 7 bits, from `00` to `7F`. These
  bytes travel as-is in a `CMD_PARAM` or a `DMP_BLOCK` message.
- *MSB/LSB pairs* carry 14-bit values on 2 bytes, high byte first: value = MSB × 128 + LSB. The
  Arpeggiator Tempo, the effect type codes and the Variation parameters use this form.
- *Nibbles* carry the Layer Detune on 2 bytes, the XG Multi Part Detune on 2 bytes and the XG
  Master Tune on 4 bytes. Each nibble occupies bits 3 to 0 of its own 7-bit byte; bits 6 to 4 are
  `0`.

A 14-bit value is split into 2 groups of 7 bits: bits 13 to 7 travel in the first MIDI byte (MSB),
and bits 6 to 0 in the second (LSB). The top bit of each MIDI byte is fixed to `0`.

#encoding-figure(
  "00000001100101",
  (7, 7),
  caption: [A 14-bit value and its 2 MIDI bytes],
)

For instance, the default Arpeggiator Tempo `00 65` carries the bits above: MSB `00`, LSB `65`,
raw value 101, or 140 BPM.

#encoding-figure(
  "10001100",
  (4, 4),
  caption: [A byte and its 2 MIDI bytes],
)

For a nibble-encoded byte, the high nibble goes in the first MIDI byte and the low nibble in the
second MIDI byte. For the 16-bit Master Tune, each of the 4 nibbles occupies 1 byte.

#encoding-figure(
  "0000010000000000",
  (4, 4, 4, 4),
  caption: [A 16-bit value and its 4 MIDI bytes],
)

== Examples

- The Layer *Detune* at offsets `05` and `06` of a Layer uses 2 bytes. The default `08 00` carries
  the nibbles `8` and `0`, the centre value 0.0 Hz. The Data List describes the range as −12.8 to
  +12.7 Hz.
- The XG Multi Part *Detune* at offsets `09` and `0A` of the Multi Part uses 2 bytes. The default
  `08 00` carries the nibbles `8` and `0`, the centre value 0.0 Hz.
- The XG *Master Tune* at offsets `00` to `03` of the XG System uses 4 bytes. The default
  `00 04 00 00` carries the nibbles `0`, `4`, `0`, `0`, the centre value 0.0 cents. The Data List
  describes the range as −102.4 to +102.3 cents.
- The 3 *address bytes* of a CS2x native message are plain 7-bit bytes. Address `0x500006` travels
  as `50 00 06`; address `0x600040` travels as `60 00 40`.
- A *value* from `0` to `127` travels as 1 byte. The XG *Master Volume* at `0x000004` set to 127
  travels as `7F`; the same byte `7F` also encodes the off value of the *Variation Part*.
- The *Arpeggiator Tempo* at offsets `2F` and `30` is a 14-bit value: the default `00 65` is MSB
  `00` and LSB `65`, value 101, or 140 BPM.
- An *effect type* is a 2-byte MSB/LSB code, not a nibble field: `41 00` is Chorus 1. The
  *Variation parameters* are 14-bit MSB/LSB values as well.

== Checksums

A bulk message carries a checksum that covers the byte count, the address and the data. The
checksum is the lower 7 bits of the sum of the 2 count bytes, the 3 address bytes, the data bytes
and the checksum itself, and that sum must be 0. #cref(<chap-xg-protocol>) gives the formula and a
worked example.
