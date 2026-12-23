#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Value encodings", l: "chap-encodings")

Since MIDI imposes 7 bits of data on each byte of a SysEx message, the 8-bit data of the device must be encoded into 7-bit bytes. 2 methods are common:

- *Bit stream*: the 8 bits of each value are cut into a stream of 7-bit bytes, and bit 7 of every byte is `0`. The receiver needs a key that locates each value in the stream; the key depends on the manufacturer, often on the model.
- *Nibble*: each 8-bit value is expanded into 2 nibbles, and the nibbles form a stream that fills 7-bit bytes.

The MiniNova uses a direct transmission for its patch, settings and metadata blocks: every byte travels with bit 7 clear, as itself for a stored value from 0 to 127. It uses the bit stream method for the 32-byte blocks of the firmware update, and a 4+7+7+7+7 split for its 32-bit checksum words.

== The 7-bit bytes of the patch

A patch byte is stored as a value from 0 to 127, or from 0 to 126 when a 7-bit field is reserved. There is no packing and no checksum on the 526-byte patch message: the 512 bytes of the block follow the 2-byte command field and the 4 arguments byte for byte.

A field with a signed range uses an unsigned raw byte and a bias. For instance, the *Pre-Glide* field at block offset `0x17` stores `0x40` for `0`, `0x34` for `-12` and `0x4C` for `+12`:

#nonum[
```
displayed = raw - 64
raw       = displayed + 64
```
]

The *Keyboard Octave* field uses a signed 7-bit form: raw `0x7C` to `0x7F` reads `-4` to `-1`, and raw `0x00` to `0x04` reads `0` to `+4`.

Some fields share 1 byte. The byte is drawn as a bytefield with 1 cell per bit in the chapter that gives the field; the bit cells give the raw value. A bipolar field carries a bias in the table:

#nonum[
```
value = raw + bias
```
]

== 14-bit values

The *Clock BPM* field at block offsets `0x1B2` and `0x1B3` is a 14-bit unsigned value stored most significant byte first:

#nonum[
```
bpm = (b[0x1B2] << 7) | b[0x1B3]
b[0x1B2] = bpm >> 7
b[0x1B3] = bpm & 0x7F
```
]

A tempo of 120 BPM is `b[0x1B2] = 0`, `b[0x1B3] = 120` (`00 78`); 200 BPM is `01 48`; 129 BPM is `01 01`. The fields of the *Table upload* `UPLOAD_TABLE` use the opposite byte order: each 14-bit value is `byte_lo + (byte_hi << 7)`, low 7 bits first.

== The 32-bit checksum split

A per-patch checksum or a bank checksum is a 32-bit word carried in 5 MIDI bytes. The first byte carries the 4 high bits, then the next 4 bytes carry 7 bits each, most significant group first:

#nonum[
```
b0 = (v >> 28) & 0x0F
b1 = (v >> 21) & 0x7F
b2 = (v >> 14) & 0x7F
b3 = (v >>  7) & 0x7F
b4 =  v        & 0x7F
```
]

For instance, the stored patch A01 has checksum `0xE9E676C4`. Its 5 bytes are:

#encoding-figure(
  "11101001111001100111011011000100",
  (4, 7, 7, 7, 7),
  caption: [A 32-bit checksum and its 5 MIDI bytes],
)

The first byte holds the high nibble; the 4 following bytes hold the 4 low groups.

== The firmware update packing

A firmware update message carries 32 bytes in 37 7-bit bytes. The 7 low bits of each image byte are concatenated into a big-endian bit stream, and the stream is cut into 37 7-bit groups. The last group is padded with 3 bits at `0`. The decoder is:

#nonum[
```
def unpack32(septets):
    bits = 0
    count = 0
    out = bytearray()
    for b in septets:
        bits = (bits << 7) | (b & 0x7F)
        count += 7
        while count >= 8 and len(out) < 32:
            count -= 8
            out.append((bits >> count) & 0xFF)
    return bytes(out)
```
]

The final block `UPDATE_FINAL` carries the first 32 bytes of the image and the data blocks `UPDATE_DATA` carry the rest, in order. #cref(<chap-update>) gives the container.
