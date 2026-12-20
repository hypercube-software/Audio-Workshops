// =============================================================================
// Reusable XG core chapters.
//
// This file carries the early XG subset implemented by the Yamaha CS1x: the
// XG frames and commands, the System and System Information blocks, Effect 1
// (Reverb, Chorus, Variation), the base Multi Part block, the base Drum Setup
// block and the XG channel messages. It contains no feature added by XG
// Specifications V1.32 or v2.00; those additions live in xg-v132.typ and
// xg-v200.typ and are included only by books that document them.
//
// A book includes this file after its own #part("XG") heading. It uses labels
// prefixed with chap-xg- so that they do not collide with book chapters.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#chapter("XG Protocol", l: "chap-xg-protocol")

The device enters XG mode with `CMD_XG_ON`, the message `F0 43 1n 4C 00 00 7E 00 F7`; it resets
its XG parameters after about 50 ms. On the CS1x, a `CMD_PARAM` at `0x500006` with data `01` also
selects XG mode. The XG protocol uses Yamaha manufacturer ID `43` and model ID `4C`. It addresses
the XG System, the 3 effect units, the 16 Multi Parts and the 2 Drum Setups with 3-byte addresses.
Every XG message starts with `F0 43`, the device number and the model ID `4C`, and ends with `F7`.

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
      bytes(1, fill: l_gray)[4C],
      bytes(1, fill: l_payload)[body…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4C, F7]),
    (l_blue, [command class c and device number n]),
    (l_payload, [count, address and data]),
  ),
  caption: [An XG message],
)

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Byte offset*], [*Size*], [*Value*], [*Field*]),
    [`0`], [1], [`F0`], [Start of SysEx],
    [`1`], [1], [`43`], [Yamaha manufacturer ID],
    [`2`], [1], [`1n`, `0n`, `2n` or `3n`], [Device number `n` and message class],
    [`3`], [1], [`4C`], [XG model ID],
    [`4` to `n-1`], [varies], [Depends on the message], [Count, address and data],
    [`n`], [1], [`F7`], [End of SysEx],
  ),
  caption: [The fields of an XG message],
)

The device number `n` runs from `0` to `15`, shown as `1` to `16` on the panel. A message addressed
to `all` uses the device number of the instrument or `0` on a sender that has no fixed device
number. The device number is not a MIDI channel.

== The command byte

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Name*], [*Code*], [*Answer*], [*Role*]),
    [`CMD_PARAM`], [`1n 4C`], [—], [Write 1 parameter or a contiguous group of parameters],
    [`DMP_BLOCK`], [`0n 4C`], [—], [Carry a block, as a write or as the answer to `CMD_QBLOCK`],
    [`CMD_QBLOCK`], [`2n 4C`], [`DMP_BLOCK`], [Read a block at a 3-byte address],
    [`CMD_QPARAM`], [`3n 4C`], [`CMD_PARAM`], [Read 1 parameter or a contiguous group of parameters],
    [`CMD_XG_ON`], [`1n 4C 00 00 7E 00`], [—], [Reset the tone generator to XG defaults],
    [`CMD_GM_ON`], [`F0 7E 7F 09 01 F7`], [-], [Select the GM configuration inside XG mode],
    [`CMD_MASTER_VOLUME`], [`F0 7F 7F 04 01 ll mm F7`], [—], [Set the MIDI Master Volume],
    [`CMD_MASTER_TUNE`], [`F0 43 1n 27 30 00 00 mm ll cc F7`], [—], [Set the MIDI Master Tuning],
  ),
  caption: [The XG commands],
)

`CMD_PARAM` writes parameter data at a 3-byte address. A parameter carried on 2 or 4 bytes is sent
in 1 message with all its bytes; sending only the high byte is not accepted. `DMP_BLOCK` carries a
block with a 2-byte byte count, a 3-byte start address, the data and a checksum.
The data begins at offset 9 of the message. The XG standard asks for about 10 ms between
consecutive bulk dumps; the CS1x Data List asks for more than 120 ms between the packets of a
split block.

`CMD_QBLOCK` reads a block at the given address and receives a `DMP_BLOCK` from that address.
`CMD_QPARAM` reads 1 parameter or a contiguous group and receives a `CMD_PARAM` message with its
current data. Both requests are optional in the XG standard; on the CS1x they answer for the
implemented blocks.

== Parameter Change and Bulk Dump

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
      bytes(1, fill: l_gray)[4C],
      bytes(3, fill: l_green)[aa aa aa],
      bytes(1, fill: l_payload)[dd…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4C]),
    (l_blue, [message class 1n and device number n]),
    (l_green, [address High, Mid, Low]),
    (l_payload, [parameter data, 1, 2 or 4 bytes]),
  ),
  caption: [XG CMD_PARAM],
)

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
      bytes(1, fill: l_gray)[4C],
      bytes(2, fill: l_orange)[bb bb],
      bytes(3, fill: l_green)[aa aa aa],
      bytes(1, fill: l_payload)[dd…],
      bytes(1, fill: l_purple)[cc],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4C]),
    (l_blue, [message class 0n and device number n]),
    (l_orange, [byte count MSB and LSB]),
    (l_green, [start address High, Mid, Low]),
    (l_payload, [block data, byte count bytes]),
    (l_purple, [checksum]),
  ),
  caption: [XG DMP_BLOCK],
)

The *byte count* is the `TOTAL SIZE` of the block, on 2 bytes. The
*checksum* is 1 byte: the lower 7 bits of the sum of the 2 count bytes, the 3 address bytes, the
data bytes and the checksum itself must be 0. The formula is
`checksum = (0x80 - ((sum of count, address and data) & 0x7F)) & 0x7F`.

For the XG System block at `0x000000` with the default data `00 04 00 00 7F 00 40` and byte count
`00 07`, the sum of the non-zero bytes is `0x07 + 0x04 + 0x7F + 0x40`; the checksum is
`-(0x07 + 0x04 + 0x7F + 0x40) & 0x7F = 0x36`. The full answer is `F0 43 00 4C 00 07 00 00 00 00
04 00 00 7F 00 40 36 F7`.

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
      bytes(1, fill: l_gray)[4C],
      bytes(3, fill: l_green)[aa aa aa],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4C]),
    (l_blue, [message class 2n and device number n]),
    (l_green, [start address High, Mid, Low]),
  ),
  caption: [XG CMD_QBLOCK],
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
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[3n],
      bytes(1, fill: l_gray)[4C],
      bytes(3, fill: l_green)[aa aa aa],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 43, model ID 4C]),
    (l_blue, [message class 3n and device number n]),
    (l_green, [address High, Mid, Low]),
  ),
  caption: [XG CMD_QPARAM],
)

== Resets and master messages

`CMD_XG_ON` is `F0 43 1n 4C 00 00 7E 00 F7`: address `0x00007E`, data `00`. It resets the tone
generator to XG mode and all XG parameters to their defaults, except the MIDI Master Tuning value.
The reset takes about 50 ms, so the next message waits for that delay.

`CMD_GM_ON` is `F0 7E 7F 09 01 F7`. It keeps XG mode and resets the XG parameters to the GM Level 1
defaults, with the same tuning rule and delay; the XG bank map remains available.

The All Parameter Reset at `0x00007F` with data `00` resets the parameters to their factory values.
The Drum Setup Reset at `0x00007D` with data `n` initializes 1 Drum Setup; `n` is the setup number
minus 1 (`00` for Setup 1 and `01` for Setup 2 on the CS1x).

`CMD_MASTER_VOLUME` is `F0 7F 7F 04 01 ll mm F7`; `mm` is the volume from `0` to `127`, and `ll`
is ignored. `CMD_MASTER_TUNE` is `F0 43 1n 27 30 00 00 mm ll cc F7`; `mm` and `ll` carry the tuning
value, and `n` and `cc` are ignored. The Data List gives T = M × 200/256 − 100 for the tuning; the
centre value is `40 00`. XG System On and GM On keep the last MIDI Master Tuning value.

== The XG address map

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Address*], [*Block*], [*Size*]),
    [`00 00 00`], [XG System], [`07`],
    [`00 00 7D`], [Drum Setup Reset], [1 data byte],
    [`00 00 7E`], [XG System On], [1 data byte],
    [`00 00 7F`], [All Parameter Reset], [1 data byte],
    [`01 00 00`], [System Information], [`10`],
    [`02 01 00`], [Effect 1 Reverb], [`0E`],
    [`02 01 10`], [Reverb Parameters 11–16], [`06`],
    [`02 01 20`], [Effect 1 Chorus], [`0F`],
    [`02 01 30`], [Chorus Parameters 11–16], [`06`],
    [`02 01 40`], [Effect 1 Variation], [`21`],
    [`02 01 70`], [Variation Parameters 11–16], [`06`],
    [`08 nn 00`], [Multi Part `nn` (`00` to `0F`)], [`29`],
    [`30 rr 00`], [Drum Setup 1, note `rr`], [`10`],
    [`31 rr 00`], [Drum Setup 2, note `rr`], [`10`],
  ),
  caption: [The XG blocks implemented by the CS1x],
)

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Block*], [*Request address*], [*Data size*], [*Response size*]),
    [XG System], [`00 00 00`], [`07`], [`12`],
    [System Information], [`01 00 00`], [`10`], [`1B`],
    [Effect 1 Reverb], [`02 01 00`], [`0E`], [`19`],
    [Reverb Parameters 11–16], [`02 01 10`], [`06`], [`11`],
    [Effect 1 Chorus], [`02 01 20`], [`0F`], [`1A`],
    [Chorus Parameters 11–16], [`02 01 30`], [`06`], [`11`],
    [Effect 1 Variation], [`02 01 40`], [`21`], [`2C`],
    [Variation Parameters 11–16], [`02 01 70`], [`06`], [`11`],
    [Multi Part `nn`], [`08 nn 00`], [`29`], [`34`],
    [Drum Setup 1 or 2, note `rr`], [`30 rr 00` or `31 rr 00`], [`10`], [`1B`],
  ),
  caption: [The XG block lengths],
)

All sizes are hexadecimal. The response size is the data size plus the 11 bytes of the `DMP_BLOCK`
overhead.

#chapter("XG System", l: "chap-xg-system")

The XG System block at `0x000000` holds the tuning, the master volume and the transpose of the tone
generator. The block is 7 bytes long; it is the block with the `00` to `06` offsets in the Data
List, whose printed total size of `6` is a misprint for 7 bytes.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`00`], [4], [Master Tune], [nibble-packed `00 00 00 00` to `00 07 0F 0F`; −102.4 to +102.3 cents; `00 04 00 00` = 0.0 cents], [`00 04 00 00`],
    [`04`], [1], [Master Volume], [`00` to `7F` = 0 to 127], [`7F`],
    [`05`], [1], [Not Used], [returns `00` on the CS1x], [`00`],
    [`06`], [1], [Transpose], [`28` to `58` = −24 to +24 semitones; `40` = 0], [`40`],
  ),
  caption: [The XG System block],
)

The block addresses `0x00007D`, `0x00007E` and `0x00007F` are command addresses, not fields of the
block: they carry Drum Setup Reset, XG System On and All Parameter Reset. #cref(<chap-xg-protocol>)
gives their messages.

The 4 bytes of *Master Tune* use nibble encoding: each byte carries 1 nibble in bits 3 to 0, and
the 4 nibbles give the 16-bit tuning value. XG System On and GM On keep the current tuning value.

#chapter("XG System Information", l: "chap-xg-information")

The System Information block at `0x010000` carries the model name of the tone generator. It is
read-only for a SysEx sender: the instrument sends it as a `DMP_BLOCK` answer to `CMD_QBLOCK` and
does not accept a write. The block is 16 bytes long (`0x10`); the answer is 27 bytes (`0x1B`).

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Parameter*]),
    [`00`], [14], [Model Name, 14 ASCII bytes `20` to `7F`, padded with spaces],
    [`0E`], [1], [Reserved, `00`],
    [`0F`], [1], [Reserved, `00`; the Data List labels this byte "XG Support Level", the CS1x returns `00`],
  ),
  caption: [The XG System Information block],
)

The CS1x returns the model name `CS1x` followed by 10 spaces. The Data List prints a Model Name
size of `0F` and places "XG Support Level" at offset `0F`; the instrument follows the 14-byte Model
Name and 2 reserved bytes of the XG standard.

#chapter("XG Effects", l: "chap-xg-effects")

Effect 1 has 3 independent units: Reverb, Chorus and Variation. Each unit has a 2-byte type code,
up to 16 parameters, a return level and a pan. The Variation unit can also send to the
Reverb and Chorus units and can run as a system effect or as an insertion effect on 1 Part.

== Reverb

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`02 01 00`], [2], [Reverb Type], [2-byte type code; see the Reverb type list], [`01 00`],
    [`02 01 02`], [10], [Reverb Parameter 1–10], [`00` to `7F`], [depends on type],
    [`02 01 0C`], [1], [Reverb Return], [`00` to `7F` = −∞ to +6 dB; `40` = 0 dB], [`40`],
    [`02 01 0D`], [1], [Reverb Pan], [`01` to `7F` = L63 to R63; `40` = centre], [`40`],
    [`02 01 10`], [6], [Reverb Parameter 11–16], [`00` to `7F`], [depends on type],
  ),
  caption: [The Reverb block],
)

The Reverb block at `0x020100` is 14 bytes long (`0x0E`). Its parameter block `0x020110` holds
parameters 11 to 16 in 6 bytes. The Data List prints the Return default as `60` and the range as
`0..96..127`, but the CS1x and the XG standard use `40` and the range `0..64..127`.

== Chorus

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`02 01 20`], [2], [Chorus Type], [2-byte type code; see the Chorus type list], [`41 00`],
    [`02 01 22`], [10], [Chorus Parameter 1–10], [`00` to `7F`], [depends on type],
    [`02 01 2C`], [1], [Chorus Return], [`00` to `7F` = −∞ to +6 dB; `40` = 0 dB], [`40`],
    [`02 01 2D`], [1], [Chorus Pan], [`01` to `7F` = L63 to R63; `40` = centre], [`40`],
    [`02 01 2E`], [1], [Send Chorus to Reverb], [`00` to `7F` = −∞ to +6 dB; `00` = off], [`00`],
    [`02 01 30`], [6], [Chorus Parameter 11–16], [`00` to `7F`], [depends on type],
  ),
  caption: [The Chorus block],
)

The Chorus block at `0x020120` is 15 bytes long (`0x0F`). Its parameter block `0x020130` holds
parameters 11 to 16 in 6 bytes.

== Variation

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`02 01 40`], [2], [Variation Type], [2-byte type code; see the Variation type list], [`05 00`],
    [`02 01 42`], [2], [Variation Parameter 1], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 44`], [2], [Variation Parameter 2], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 46`], [2], [Variation Parameter 3], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 48`], [2], [Variation Parameter 4], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 4A`], [2], [Variation Parameter 5], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 4C`], [2], [Variation Parameter 6], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 4E`], [2], [Variation Parameter 7], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 50`], [2], [Variation Parameter 8], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 52`], [2], [Variation Parameter 9], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 54`], [2], [Variation Parameter 10], [14-bit value; see the effect parameter list], [depends on type],
    [`02 01 56`], [1], [Variation Return], [`00` to `7F` = −∞ to +6 dB; `40` = 0 dB], [`40`],
    [`02 01 57`], [1], [Variation Pan], [`01` to `7F` = L63 to R63; `40` = centre], [`40`],
    [`02 01 58`], [1], [Send Variation to Reverb], [`00` to `7F` = −∞ to +6 dB; `00` = off], [`00`],
    [`02 01 59`], [1], [Send Variation to Chorus], [`00` to `7F` = −∞ to +6 dB; `00` = off], [`00`],
    [`02 01 5A`], [1], [Variation Connection], [`00` = insertion; `01` = system], [`00`],
    [`02 01 5B`], [1], [Variation Part], [`00` to `1F` = parts 1 to 32; `7F` = off], [`7F`],
    [`02 01 5C`], [1], [MW Variation Control Depth], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`02 01 5D`], [1], [Pitch Bend Variation Control Depth], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`02 01 5E`], [1], [Aftertouch Variation Control Depth], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`02 01 5F`], [1], [FC Variation Control Depth], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`02 01 60`], [1], [AC2 Variation Control Depth], [`01` to `7F` = −63 to +63; `40` = 0], [`40`],
    [`02 01 70`], [6], [Variation Parameter 11–16], [`00` to `7F`], [depends on type],
  ),
  caption: [The Variation block],
)

The Variation block at `0x020140` is 33 bytes long (`0x21`). The 10 Variation parameters are 2-byte
values. The option parameter block `0x020170` holds parameters 11 to 16 in 6 bytes.
In *insertion* mode, the Variation effect processes only its Part; in *system* mode it receives the
sends of all Parts, like the Reverb and Chorus units.

When an effect type changes, its parameters initialize to the defaults of the new type, except the
pan and the send levels. An unsupported type selects No Effect for a system effect or Thru for an
insertion effect.

== Reverb types

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*MIDI value*], [*Unpacked*], [*Type*]),
    [`00 00`], [`0x0000`], [No Effect],
    [`01 00`], [`0x0080`], [Rev Hall 1],
    [`01 01`], [`0x0081`], [Rev Hall 2],
    [`02 00`], [`0x0100`], [Rev Room 1],
    [`02 01`], [`0x0101`], [Rev Room 2],
    [`02 02`], [`0x0102`], [Rev Room 3],
    [`03 00`], [`0x0180`], [Rev Stage 1],
    [`03 01`], [`0x0181`], [Rev Stage 2],
    [`04 00`], [`0x0200`], [Rev Plate],
    [`10 00`], [`0x0800`], [Rev White Room],
    [`11 00`], [`0x0880`], [Rev Tunnel],
    [`13 00`], [`0x0980`], [Rev Basement],
  ),
  caption: [The Reverb types],
)

Values outside the list select No Effect. The Reverb type list has 11 effect types besides No
Effect.

== Chorus types

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*MIDI value*], [*Unpacked*], [*Type*]),
    [`00 00`], [`0x0000`], [No Effect],
    [`41 00`], [`0x2080`], [Chorus 1],
    [`41 01`], [`0x2081`], [Chorus 2],
    [`41 02`], [`0x2082`], [Chorus 3],
    [`41 08`], [`0x2088`], [Chorus 4],
    [`42 00`], [`0x2100`], [Celeste 1],
    [`42 01`], [`0x2101`], [Celeste 2],
    [`42 02`], [`0x2102`], [Celeste 3],
    [`42 08`], [`0x2108`], [Celeste 4],
    [`43 00`], [`0x2180`], [Flanger 1],
    [`43 01`], [`0x2181`], [Flanger 2],
    [`43 08`], [`0x2188`], [Flanger 3],
  ),
  caption: [The Chorus types],
)

Values outside the list select No Effect. Chorus 4, Celeste 4 and Flanger 3 are the stereo
variants. The Data List prints Flanger 3 under `43 02`; the Owner's Manual and the XG standard give
`43 08`.

== Variation types

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*MIDI value*], [*Unpacked*], [*Type*]),
    [`00 00`], [`0x0000`], [No Effect],
    [`01 00`], [`0x0080`], [Rev Hall 1],
    [`01 01`], [`0x0081`], [Rev Hall 2],
    [`02 00`], [`0x0100`], [Rev Room 1],
    [`02 01`], [`0x0101`], [Rev Room 2],
    [`02 02`], [`0x0102`], [Rev Room 3],
    [`03 00`], [`0x0180`], [Rev Stage 1],
    [`03 01`], [`0x0181`], [Rev Stage 2],
    [`04 00`], [`0x0200`], [Rev Plate],
    [`05 00`], [`0x0280`], [Delay L,C,R],
    [`06 00`], [`0x0300`], [Delay L,R],
    [`07 00`], [`0x0380`], [Echo],
    [`08 00`], [`0x0400`], [Cross Delay],
    [`09 00`], [`0x0480`], [Early Ref 1],
    [`09 01`], [`0x0481`], [Early Ref 2],
    [`0A 00`], [`0x0500`], [Gate Reverb],
    [`0B 00`], [`0x0580`], [Reverse Gate],
    [`14 00`], [`0x0A00`], [Rev Karaoke 1],
    [`14 01`], [`0x0A01`], [Rev Karaoke 2],
    [`14 02`], [`0x0A02`], [Rev Karaoke 3],
    [`40 00`], [`0x2000`], [Thru],
    [`41 00`], [`0x2080`], [Chorus 1],
    [`41 01`], [`0x2081`], [Chorus 2],
    [`41 02`], [`0x2082`], [Chorus 3],
    [`41 08`], [`0x2088`], [Chorus 4],
    [`42 00`], [`0x2100`], [Celeste 1],
    [`42 01`], [`0x2101`], [Celeste 2],
    [`42 02`], [`0x2102`], [Celeste 3],
    [`42 08`], [`0x2108`], [Celeste 4],
    [`43 00`], [`0x2180`], [Flanger 1],
    [`43 01`], [`0x2181`], [Flanger 2],
    [`43 08`], [`0x2188`], [Flanger 3],
    [`44 00`], [`0x2200`], [Symphonic],
    [`45 00`], [`0x2280`], [Rotary Speaker],
    [`46 00`], [`0x2300`], [Tremolo],
    [`47 00`], [`0x2380`], [Auto PAN],
    [`48 00`], [`0x2400`], [Phaser 1],
    [`48 08`], [`0x2408`], [Phaser 2],
    [`49 00`], [`0x2480`], [Distortion],
    [`4A 00`], [`0x2500`], [Overdrive],
    [`4B 00`], [`0x2580`], [Guitar Amp Simulator],
    [`4C 00`], [`0x2600`], [3 Band EQ],
    [`4D 00`], [`0x2680`], [2 Band EQ],
    [`4E 00`], [`0x2700`], [Auto Wah],
    [`4F 00`], [`0x2780`], [Thru],
    [`50 00` to `7F 7F`], [`0x2800` to `0x3FFF`], [Thru],
  ),
  caption: [The Variation types],
)

Values from `00 00` to `3F 7F` outside the list select No Effect as a system effect or Thru as an
insertion effect. Values from `40 00` to `7F 7F` outside the list select Thru. The Data List
places Phaser 2 under `48 01`; the Owner's Manual and the XG standard give `48 08`. The Data List
numbers the Variation types from `00` (No Effect) to `43` (Thru).

== Effect parameters

Parameters are numbered 1 to 16. For Reverb and Chorus, parameters 1 to 10 occupy offsets `+2` to
`+11` and parameters 11 to 16 occupy the separate 6-byte block. For Variation, parameters 1 to 10
occupy 2-byte values, and parameters 11 to 16 occupy the option block. A parameter
marked with a bullet is controllable by the ASSIGN 1 knob or the foot controller when assigned.

#figure(
  ptable(
    columns: (4.1cm, 1.1cm, 1fr, 1.35fr, auto),
    head([*Family*], [*N°*], [*Parameter name*], [*Parameter range*], [*MIDI value range*]),
    table.cell(rowspan: 10)[Hall 1, Hall 2, Room 1-3, Stage 1-2, Plate], [1], [Reverb Time], [0.3 to 30.0 s], [`00` to `45`],
    [2], [Diffusion], [0 to 10], [`00` to `0A`],
    [3], [Initial Delay], [0.1 to 99.3 ms], [`00` to `3F`],
    [4], [HPF Cutoff], [Thru to 8.0 kHz], [`00` to `34`],
    [5], [LPF Cutoff], [1.0 kHz to Thru], [`22` to `3C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [11], [Reverb Delay], [0 to 63], [`00` to `3F`],
    [12], [Density], [0 to 3], [`00` to `03`],
    [13], [Early/Rev Balance], [1 to 127], [`01` to `7F`],
    [15], [Feedback Level], [-63 to +63], [`01` to `7F`],
    table.cell(rowspan: 14)[White Room, Tunnel, Basement], [1], [Reverb Time], [0.3 to 30.0 s], [`00` to `45`],
    [2], [Diffusion], [0 to 10], [`00` to `0A`],
    [3], [Initial Delay], [0 to 63], [`00` to `3F`],
    [4], [HPF Cutoff], [Thru to 8.0 kHz], [`00` to `34`],
    [5], [LPF Cutoff], [1.0 kHz to Thru], [`22` to `3C`],
    [6], [Width], [0.5 to 10.2 m], [`00` to `25`],
    [7], [Height], [0.5 to 20.2 m], [`00` to `49`],
    [8], [Depth], [0.5 to 30.2 m], [`00` to `68`],
    [9], [Wall Vary], [0 to 30], [`00` to `1E`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [11], [Reverb Delay], [0 to 63], [`00` to `3F`],
    [12], [Density], [0 to 3], [`00` to `03`],
    [13], [Early/Rev Balance], [1 to 127], [`01` to `7F`],
    [15], [Feedback Level], [-63 to +63], [`01` to `7F`],
    table.cell(rowspan: 12)[Delay L,C,R], [1], [L Channel Delay], [0.1 to 715.0 ms], [`00 01` to `37 6E`],
    [2], [R Channel Delay], [0.1 to 715.0 ms], [`00 01` to `37 6E`],
    [3], [C Channel Delay], [0.1 to 715.0 ms], [`00 01` to `37 6E`],
    [4], [Feedback Delay], [0.1 to 715.0 ms], [`00 01` to `37 6E`],
    [5], [Feedback Level], [-63 to +63], [`01` to `7F`],
    [6], [C Channel Level], [0 to 127], [`00` to `7F`],
    [7], [High Damp], [0.1 to 1.0], [`01` to `0A`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    table.cell(rowspan: 11)[Delay L,R], [1], [L Channel Delay], [0.1 to 715.0 ms], [`00 01` to `37 6E`],
    [2], [R Channel Delay], [0.1 to 715.0 ms], [`00 01` to `37 6E`],
    [3], [Feedback Delay 1], [0.1 to 715.0 ms], [`00 01` to `37 6E`],
    [4], [Feedback Delay 2], [0.1 to 715.0 ms], [`00 01` to `37 6E`],
    [5], [Feedback Level], [-63 to +63], [`01` to `7F`],
    [6], [High Damp], [0.1 to 1.0], [`01` to `0A`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    table.cell(rowspan: 13)[Echo], [1], [L Channel Delay 1], [0.1 to 355.0 ms], [`00 01` to `1B 5E`],
    [2], [L Channel Feedback Level], [-63 to +63], [`01` to `7F`],
    [3], [R Channel Delay 1], [0.1 to 355.0 ms], [`00 01` to `1B 5E`],
    [4], [R Channel Feedback Level], [-63 to +63], [`01` to `7F`],
    [5], [High Damp], [0.1 to 1.0], [`01` to `0A`],
    [6], [L Channel Delay 2], [0.1 to 355.0 ms], [`00 01` to `1B 5E`],
    [7], [R Channel Delay 2], [0.1 to 355.0 ms], [`00 01` to `1B 5E`],
    [8], [Delay 2 Level], [0 to 127], [`00` to `7F`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    table.cell(rowspan: 10)[Cross Delay], [1], [L to R Delay], [0.1 to 355.0 ms], [`00 01` to `1B 5E`],
    [2], [R to L Delay], [0.1 to 355.0 ms], [`00 01` to `1B 5E`],
    [3], [Feedback Level], [-63 to +63], [`01` to `7F`],
    [4], [Input Select], [0 = L, 1 = R, 2 = L&R], [`00` to `02`],
    [5], [High Damp], [0.1 to 1.0], [`01` to `0A`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    table.cell(rowspan: 11)[Early Ref 1, Early Ref 2], [1], [Type], [0 = S-H, 1 = L-H, 2 = Rdm, 3 = Rvs, 4 = Plt, 5 = Spr], [`00` to `05`],
    [2], [Room Size], [0.1 to 7.0], [`00` to `2C`],
    [3], [Diffusion], [0 to 10], [`00` to `0A`],
    [4], [Initial Delay], [0.1 to 99.3 ms], [`00` to `3F`],
    [5], [Feedback Level], [-63 to +63], [`01` to `7F`],
    [6], [HPF Cutoff], [Thru to 8.0 kHz], [`00` to `34`],
    [7], [LPF Cutoff], [1.0 kHz to Thru], [`22` to `3C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [11], [Liveness], [0 to 10], [`00` to `0A`],
    [12], [Density], [0 to 3], [`00` to `03`],
    [13], [High Damp], [0.1 to 1.0], [`01` to `0A`],
    table.cell(rowspan: 11)[Gate Reverb, Reverse Gate], [1], [Type], [0 = Type A, 1 = Type B], [`00` to `01`],
    [2], [Room Size], [0.1 to 7.0], [`00` to `2C`],
    [3], [Diffusion], [0 to 10], [`00` to `0A`],
    [4], [Initial Delay], [0.1 to 99.3 ms], [`00` to `3F`],
    [5], [Feedback Level], [-63 to +63], [`01` to `7F`],
    [6], [HPF Cutoff], [Thru to 8.0 kHz], [`00` to `34`],
    [7], [LPF Cutoff], [1.0 kHz to Thru], [`22` to `3C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [11], [Liveness], [0 to 10], [`00` to `0A`],
    [12], [Density], [0 to 3], [`00` to `03`],
    [13], [High Damp], [0.1 to 1.0], [`01` to `0A`],
    table.cell(rowspan: 5)[Karaoke 1, 2, 3], [1], [Delay Time], [0 to 400.0 ms], [`00` to `7F`],
    [2], [Feedback Level], [-63 to +63], [`01` to `7F`],
    [3], [HPF Cutoff], [Thru to 8.0 kHz], [`00` to `34`],
    [4], [LPF Cutoff], [1.0 kHz to Thru], [`22` to `3C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    table.cell(rowspan: 10)[Chorus 1-4, Celeste 1-4], [1], [LFO Frequency], [0.00 to 39.7 Hz], [`00` to `7F`],
    [2], [LFO Pitch Modulation Depth], [0 to 127], [`00` to `7F`],
    [3], [Feedback Level], [-63 to +63], [`01` to `7F`],
    [4], [Delay Offset], [0.0 to 50.0 ms], [`00` to `7F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [15], [Input Mode], [0 = mono, 1 = stereo], [`00` to `01`],
    table.cell(rowspan: 10)[Flanger 1-3], [1], [LFO Frequency], [0.00 to 39.7 Hz], [`00` to `7F`],
    [2], [LFO Depth], [0 to 127], [`00` to `7F`],
    [3], [Feedback Level], [-63 to +63], [`01` to `7F`],
    [4], [Delay Offset], [0.0 to 6.3 ms], [`00` to `3F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [14], [LFO Phase Difference], [-180 to +180 degrees], [`04` to `7C`],
    table.cell(rowspan: 8)[Symphonic], [1], [LFO Frequency], [0.00 to 39.7 Hz], [`00` to `7F`],
    [2], [LFO Depth], [0 to 127], [`00` to `7F`],
    [3], [Delay Offset], [0.0 to 50.0 ms], [`00` to `7F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    table.cell(rowspan: 7)[Rotary Speaker], [1], [LFO Frequency •], [0.00 to 39.7 Hz], [`00` to `7F`],
    [2], [LFO Depth], [0 to 127], [`00` to `7F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    table.cell(rowspan: 9)[Tremolo], [1], [LFO Frequency •], [0.00 to 39.7 Hz], [`00` to `7F`],
    [2], [AM Depth], [0 to 127], [`00` to `7F`],
    [3], [PM Depth], [0 to 127], [`00` to `7F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    [14], [LFO Phase Difference], [-180 to +180 degrees], [`04` to `7C`],
    [15], [Input Mode], [0 = mono, 1 = stereo], [`00` to `01`],
    table.cell(rowspan: 9)[Auto PAN], [1], [LFO Frequency •], [0.00 to 39.7 Hz], [`00` to `7F`],
    [2], [L/R Depth], [0 to 127], [`00` to `7F`],
    [3], [F/R Depth], [0 to 127], [`00` to `7F`],
    [4], [Pan Direction], [0 = L↔R, 1 = L→R, 2 = L←R, 3 = Lturn, 4 = Rturn, 5 = L/R], [`00` to `05`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    table.cell(rowspan: 12)[Phaser 1, Phaser 2], [1], [LFO Frequency], [0.00 to 39.7 Hz], [`00` to `7F`],
    [2], [LFO Depth], [0 to 127], [`00` to `7F`],
    [3], [Phase Shift Offset], [0 to 127], [`00` to `7F`],
    [4], [Feedback Level], [-63 to +63], [`01` to `7F`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [11], [Stage], [6 to 10 for Phaser 1, 3 to 5 for Phaser 2], [`03` to `0A`],
    [12], [Diffusion], [0 = mono, 1 = stereo], [`00` to `01`],
    [13], [LFO Phase Difference (Phaser 2)], [-180 to +180 degrees], [`04` to `7C`],
    table.cell(rowspan: 10)[Distortion, Overdrive], [1], [Drive •], [0 to 127], [`00` to `7F`],
    [2], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [3], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [4], [LPF Cutoff], [1.0 kHz to Thru], [`22` to `3C`],
    [5], [Output Level], [0 to 127], [`00` to `7F`],
    [7], [EQ Mid Frequency], [500 Hz to 10.0 kHz], [`1C` to `36`],
    [8], [EQ Mid Gain], [-12 to +12 dB], [`34` to `4C`],
    [9], [EQ Mid Width], [1.0 to 12.0], [`0A` to `78`],
    [10], [Dry/Wet], [1 to 127], [`01` to `7F`],
    [11], [Edge], [0 to 127, mild to sharp], [`00` to `7F`],
    table.cell(rowspan: 6)[Guitar Amp Simulator], [1], [Drive •], [0 to 127], [`00` to `7F`],
    [2], [Amp Type], [0 = Off, 1 = Stack, 2 = Combo, 3 = Tube], [`00` to `03`],
    [3], [LPF Cutoff], [1.0 kHz to Thru], [`22` to `3C`],
    [4], [Output Level], [0 to 127], [`00` to `7F`],
    [10], [Dry/Wet], [1 to 127], [`01` to `7F`],
    [11], [Edge], [0 to 127, mild to sharp], [`00` to `7F`],
    table.cell(rowspan: 7)[3 Band EQ], [1], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [2], [EQ Mid Frequency], [500 Hz to 10.0 kHz], [`1C` to `36`],
    [3], [EQ Mid Gain], [-12 to +12 dB], [`34` to `4C`],
    [4], [EQ Mid Width], [1.0 to 12.0], [`0A` to `78`],
    [5], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    table.cell(rowspan: 4)[2 Band EQ], [1], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [2], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [3], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [4], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    table.cell(rowspan: 9)[Auto Wah], [1], [LFO Frequency], [0.00 to 39.7 Hz], [`00` to `7F`],
    [2], [LFO Depth], [0 to 127], [`00` to `7F`],
    [3], [Cutoff Frequency Offset •], [50 Hz to 14.0 kHz], [`00` to `7F`],
    [4], [Resonance], [1.0 to 12.0], [`0A` to `78`],
    [6], [EQ Low Frequency], [50 Hz to 2.0 kHz], [`08` to `28`],
    [7], [EQ Low Gain], [-12 to +12 dB], [`34` to `4C`],
    [8], [EQ High Frequency], [500 Hz to 16.0 kHz], [`1C` to `3A`],
    [9], [EQ High Gain], [-12 to +12 dB], [`34` to `4C`],
    [10], [Dry/Wet •], [1 to 127], [`01` to `7F`],
    [Thru], [—], [No parameters], [—], [—],
  ),
  caption: [The effect parameters of the CS1x],
)

The decode tables give these displayed values:

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Decode table*], [*MIDI value range*], [*Decoded value*]),
    [LFO Frequency], [`00` to `7F`], [0.00 to 39.7 Hz],
    [Modulation Delay Offset], [`00` to `7F`], [0.0 to 50.0 ms],
    [Reverb Time], [`00` to `45`], [0.3 to 30.0 s],
    [Delay Time, 200 ms scale], [`00` to `7F`], [0.1 to 200.0 ms],
    [Room Size], [`00` to `2C`], [0.1 to 7.0],
    [Karaoke Delay Time], [`00` to `7F`], [0.1 to 400.0 ms],
    [Reverb Width, Height and Depth], [`00` to `68`], [0.5 to 30.2 m],
    [Cutoff Frequency Offset], [`00` to `7F`], [50 Hz to 14.0 kHz],
  ),
  caption: [The decode tables],
)

The EQ Frequency values follow a 20-step-per-decade scale from 20 Hz to 20 kHz. For a decimal
MIDI value `n` from `0` to `60`, the nominal frequency is `f = 20 × 10^(n/20)` Hz; the CS1x displays
it rounded to the preferred values of the Data List. At the anchors, `00` selects Thru at 20 Hz,
`0E` gives 100 Hz, `22` gives 1.0 kHz, `34` gives 8.0 kHz, `3A` gives 16.0 kHz and `3C` selects Thru
at 20.0 kHz.


#chapter("XG Multi Part", l: "chap-xg-multipart")

The Multi Part block at `0x08nn00` holds the settings of Part `nn`, where `nn` runs from `00` to
`0F` for Parts 1 to 16. The block is 41 bytes long (`0x29`); a `DMP_BLOCK` answer is 52 bytes
(`0x34`). The CS1x implements the base block at offsets `00` to `28` and no extension block.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`00`], [1], [Element Reserve], [`00` to `20` = 0 to 32], [`00` on Part 10, `02` on the others],
    [`01`], [1], [Bank Select MSB], [`00` to `7F`], [`7F` on Part 10, `00` on the others],
    [`02`], [1], [Bank Select LSB], [`00` to `7F`], [`00`],
    [`03`], [1], [Program Number], [`00` to `7F` = programs 1 to 128], [`00`],
    [`04`], [1], [Receive Channel], [`00` to `0F` = channels 1 to 16; `7F` = off], [Part number],
    [`05`], [1], [Mono / Poly Mode], [`00` = mono; `01` = poly], [`01`],
    [`06`], [1], [Same Note Number Key On Assign], [`00` = single; `01` = multi; `02` = instrument for drum], [`00`],
    [`07`], [1], [Part Mode], [`00` to `02`; `00` = normal, drum part modes as printed], [`00` other than Part 10, `01` on Part 10],
    [`08`], [1], [Note Shift], [`28` to `58` = −24 to +24 semitones; `40` = 0], [`40`],
    [`09`], [2], [Detune], [nibble-packed; `08 00` = 0.0 Hz; range −12.8 to +12.7 Hz], [`08 00`],
    [`0B`], [1], [Volume], [`00` to `7F`], [`64`],
    [`0C`], [1], [Velocity Sense Depth], [`00` to `7F`], [`40`],
    [`0D`], [1], [Velocity Sense Offset], [`00` to `7F`], [`40`],
    [`0E`], [1], [Pan], [`00` = random; `01` to `7F` = L63 to R63; `40` = centre], [`40`],
    [`0F`], [1], [Note Limit Low], [`00` to `7F` = C-2 to G8], [`00`],
    [`10`], [1], [Note Limit High], [`00` to `7F` = C-2 to G8], [`7F`],
    [`11`], [1], [Dry Level], [`00` to `7F`], [`7F`],
    [`12`], [1], [Chorus Send], [`00` to `7F`], [`00`],
    [`13`], [1], [Reverb Send], [`00` to `7F`], [`28`],
    [`14`], [1], [Variation Send], [`00` to `7F`], [`00`],
    [`15`], [1], [Vibrato Rate], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`16`], [1], [Vibrato Depth], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`17`], [1], [Vibrato Delay], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`18`], [1], [Filter Cutoff Frequency], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`19`], [1], [Filter Resonance], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`1A`], [1], [EG Attack Time], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`1B`], [1], [EG Decay Time], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`1C`], [1], [EG Release Time], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`1D`], [1], [MW Pitch Control], [`28` to `58` = −24 to +24 semitones; `40` = 0], [`40`],
    [`1E`], [1], [MW Filter Control], [`00` to `7F` = −9600 to +9450 cents; `40` = 0], [`40`],
    [`1F`], [1], [MW Amplitude Control], [`00` to `7F` = −100 to +100%; `40` = 0], [`40`],
    [`20`], [1], [MW LFO Pitch Modulation Depth], [`00` to `7F`], [`0A`],
    [`21`], [1], [MW LFO Filter Modulation Depth], [`00` to `7F`], [`00`],
    [`22`], [1], [MW LFO Amplitude Modulation Depth], [`00` to `7F`], [`00`],
    [`23`], [1], [Bend Pitch Control], [`28` to `58` = −24 to +24 semitones; `40` = 0], [`42`],
    [`24`], [1], [Bend Filter Control], [`00` to `7F` = −9600 to +9450 cents; `40` = 0], [`40`],
    [`25`], [1], [Bend Amplitude Control], [`00` to `7F` = −100 to +100%; `40` = 0], [`40`],
    [`26`], [1], [Bend LFO Pitch Modulation Depth], [`00` to `7F`], [`00`],
    [`27`], [1], [Bend LFO Filter Modulation Depth], [`00` to `7F`], [`00`],
    [`28`], [1], [Bend LFO Amplitude Modulation Depth], [`00` to `7F`], [`00`],
  ),
  caption: [The XG Multi Part block],
)

The *Part Mode* selects a normal part or a drum part. The Data List prints the range `00` to `02`
and describes the drum modes as drum thru and drum 1–2; on a drum part, the Part Mode and the
Drum Setup select which drum setup plays.

When a drum voice is assigned to the Part, the following parameters are not effective on that Part:

- Bank Select LSB
- Amp EG
- Portamento
- Soft Pedal
- Mono / Poly
- Scale Tuning
- Pitch EG

#chapter("XG Drum Setup", l: "chap-xg-drum-setup")

The Drum Setup block at `0x30rr00` or `0x31rr00` holds the settings of 1 drum instrument of Setup 1
or Setup 2. The high byte of the address is `30` for Setup 1 (`n = 0`) and `31` for Setup 2
(`n = 1`); `rr` is the note number from `0D` to `5B` (13 to 91). The block is 16 bytes long
(`0x10`); a `DMP_BLOCK` answer is 27 bytes (`0x1B`).

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`00`], [1], [Pitch Coarse], [`00` to `7F` = −64 to +63; `40` = 0], [`00`],
    [`01`], [1], [Pitch Fine], [`00` to `7F` = −64 to +63 cents; `40` = 0], [`00`],
    [`02`], [1], [Level], [`00` to `7F`], [drum 1],
    [`03`], [1], [Alternate Group], [`00` = off; `01` to `7F`], [drum 1],
    [`04`], [1], [Pan], [`00` = random; `01` to `7F` = L63 to R63; `40` = centre], [drum 1],
    [`05`], [1], [Reverb Send Level], [`00` to `7F`], [drum 1],
    [`06`], [1], [Chorus Send Level], [`00` to `7F`], [drum 1],
    [`07`], [1], [Variation Send Level], [`00` to `7F`], [drum 1],
    [`08`], [1], [Key Assign], [`00` = single; `01` = multi], [drum 1],
    [`09`], [1], [Receive Note Off], [`00` or `01`; depends on the note], [drum 1],
    [`0A`], [1], [Receive Note On], [`00` = off; `01` = on], [drum 1],
    [`0B`], [1], [Filter Cutoff Frequency], [`00` to `7F` = −64 to +63; `40` = 0], [`00`],
    [`0C`], [1], [Filter Resonance], [`00` to `7F` = −64 to +63; `40` = 0], [`00`],
    [`0D`], [1], [EG Attack Rate], [`00` to `7F` = −64 to +63; `40` = 0], [`00`],
    [`0E`], [1], [EG Decay 1 Rate], [`00` to `7F` = −64 to +63; `40` = 0], [`00`],
    [`0F`], [1], [EG Decay 2 Rate], [`00` to `7F` = −64 to +63; `40` = 0], [`00`],
  ),
  caption: [The XG Drum Setup block],
)

The supported note range is `0D` to `5B` (13 to 91). The example rows of the Data List go from
`30 18 00` (note 24) to `3F 54 00` (note 84); the parameter table and the hardware use `0D` to
`5B`.

Each Drum Setup parameter can be initialized by the Drum Setup Reset message at `0x00007D` with
data `n = 0` for Setup 1 or `n = 1` for Setup 2. XG System On and GM On initialize all Drum Setup
parameters.

#chapter("XG Channel Messages", l: "chap-xg-channel")

The CS1x uses the XG core channel messages in XG mode. The messages apply to the MIDI channel of
the receiving Part; a Part in Receive Channel `off` ignores them.

== Voice messages

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Kind*], [*Message*], [*Role*]),
    [Note Off], [`8n kk vv`], [Release note `kk`; velocity ignored],
    [Note On / Off], [`9n kk vv`], [Velocity 1–127 starts the note; velocity 0 releases it],
    [Pitch Bend], [`En ll mm`], [7-bit LSB and MSB; centre `40 00`],
    [Channel Aftertouch], [`Dn vv`], [Channel pressure, 0–127],
    [Polyphonic Aftertouch], [`An kk vv`], [Per-note pressure, 0–127],
    [Program Change], [`Cn pp`], [Select a voice or drum kit, 0–127],
  ),
  caption: [The XG voice messages],
)

Program Change is latched with the preceding Bank Select CC0 and CC32. A new Bank Select pair takes
effect only when the following Program Change arrives. Channel 10 defaults to the rhythm part; the
other channels default to Bank Select MSB `00`, LSB `00`, program `00` (display 1).

== Bank Select and the Control Change messages

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*CC*], [*Name*], [*Range or effect*], [*Default*]),
    [`0`], [Bank Select MSB], [`00` = normal; `40` = SFX; `7E` = SFX kit; `7F` = rhythm kit], [`00`],
    [`1`], [Modulation], [0–127; targets set by the MW part parameters], [`00`],
    [`5`], [Portamento Time], [0–127], [`00`],
    [`6`], [Data Entry MSB], [0–127; RPN and NRPN value], [—],
    [`7`], [Main Volume], [0–127], [`64`],
    [`10`], [Panpot], [0–127; L63 to R63], [`40`],
    [`11`], [Expression], [0–127], [`7F`],
    [`16`], [General Purpose 1 / Foot Controller], [0–127], [—],
    [`32`], [Bank Select LSB], [0–127; variation bank], [`00`],
    [`38`], [Data Entry LSB], [0–127; fine tune and drum value], [—],
    [`64`], [Sustain (Hold 1)], [`00` to `3F` = off, `40` to `7F` = on], [`00`],
    [`65`], [Portamento Switch], [`00` to `3F` = off, `40` to `7F` = on], [`00`],
    [`66`], [Sostenuto], [`00` to `3F` = off, `40` to `7F` = on], [`00`],
    [`67`], [Soft Pedal], [`00` to `3F` = off, `40` to `7F` = on], [`00`],
    [`71`], [Harmonic Content], [0 = −64, 64 = 0, 127 = +63], [`40`],
    [`72`], [Release Time], [0 = −64, 64 = 0, 127 = +63], [`40`],
    [`73`], [Attack Time], [0 = −64, 64 = 0, 127 = +63], [`40`],
    [`74`], [Brightness], [0 = −64, 64 = 0, 127 = +63], [`40`],
    [`84`], [Portamento Control], [Source key number 0–127], [`40`],
    [`91`], [Reverb Send], [0–127], [`28`],
    [`93`], [Chorus Send], [0–127], [`00`],
    [`94`], [Variation Send], [0–127; effective when Variation Connection is System], [`00`],
    [`96`], [Data Increment], [Data ignored], [—],
    [`97`], [Data Decrement], [Data ignored], [—],
    [`98`], [NRPN LSB], [0–127], [—],
    [`99`], [NRPN MSB], [0–127], [—],
    [`100`], [RPN LSB], [0–127], [—],
    [`101`], [RPN MSB], [0–127], [—],
    [`120`], [All Sound Off], [Data 0], [—],
    [`121`], [Reset All Controllers], [Data 0], [—],
    [`123`], [All Notes Off], [Data 0], [—],
    [`124`], [Omni Mode Off], [Data 0], [—],
    [`125`], [Omni Mode On], [Data 0], [—],
    [`126`], [Mono Mode], [Third byte 0–16 → Mode 4], [—],
    [`127`], [Poly Mode], [Data 0 → Mode 3], [—],
  ),
  caption: [The XG Control Change numbers],
)

The Bank Select MSB values of the XG core are `00` for normal voices, `40` for SFX voices, `7E`
for SFX kits and `7F` for rhythm kits. The LSB selects the variation bank for melody voices. A
drum kit is selected with MSB `7F` and LSB `00`; the Program Change selects the kit. An SFX kit is
selected with MSB `7E`, LSB `00`, and its Program Change. An unsupported kit leaves the previous
kit active.

== NRPN

The NRPN sequence is `Bn 63 qq Bn 62 pp Bn 06 mm`: NRPN MSB, LSB, then Data Entry MSB. Signed
offsets are centred on `40` (0). `rr` is the drum instrument note number from `0D` to `5B`.

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*NRPN MSB*], [*NRPN LSB*], [*Parameter*], [*Data range*]),
    [`01`], [`08`], [Vibrato Rate], [`00`–`40`–`7F`],
    [`01`], [`09`], [Vibrato Depth], [`00`–`40`–`7F`],
    [`01`], [`0A`], [Vibrato Delay], [`00`–`40`–`7F`],
    [`01`], [`20`], [Filter Cutoff Frequency], [`00`–`40`–`7F`],
    [`01`], [`21`], [Filter Resonance], [`00`–`40`–`7F`],
    [`01`], [`63`], [EG Attack Time], [`00`–`40`–`7F`],
    [`01`], [`64`], [EG Decay Time], [`00`–`40`–`7F`],
    [`01`], [`66`], [EG Release Time], [`00`–`40`–`7F`],
    [`14`], [`rr`], [Drum Filter Cutoff Frequency], [`00`–`40`–`7F`],
    [`15`], [`rr`], [Drum Filter Resonance], [`00`–`40`–`7F`],
    [`16`], [`rr`], [Drum EG Attack Rate], [`00`–`40`–`7F`],
    [`17`], [`rr`], [Drum EG Decay Rate], [`00`–`40`–`7F`],
    [`18`], [`rr`], [Drum Pitch Coarse], [`00`–`40`–`7F`],
    [`19`], [`rr`], [Drum Pitch Fine], [`00`–`40`–`7F`],
    [`1A`], [`rr`], [Drum Level], [`00`–`7F`],
    [`1C`], [`rr`], [Drum Pan], [`00` = random; `01`–`40`–`7F`],
    [`1D`], [`rr`], [Drum Reverb Send], [`00`–`7F`],
    [`1E`], [`rr`], [Drum Chorus Send], [`00`–`7F`],
    [`1F`], [`rr`], [Drum Variation Send], [`00`–`7F`],
  ),
  caption: [The XG NRPN parameters],
)

NRPN MSB `14` to `1F` are effective only on a drum Part. Send the Null NRPN (`7F 7F`) after a
parameter to avoid a later Data Entry from changing the same parameter.

== RPN

The RPN sequence is `Bn 65 qq Bn 64 pp Bn 06 mm [Bn 26 ll]`: RPN MSB, LSB, Data Entry MSB and
optional Data Entry LSB.

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*RPN MSB*], [*RPN LSB*], [*Parameter*], [*Data range*]),
    [`00`], [`00`], [Pitch Bend Sensitivity], [`00`–`18` = 0–24 semitones; default `02`],
    [`00`], [`01`], [Fine Tune], [`00`–`40`–`7F`; default `40 00`],
    [`00`], [`02`], [Coarse Tune], [`00`–`40`–`7F`; default `40 00`],
    [`7F`], [`7F`], [RPN Null / Reset], [Cancels the RPN number],
  ),
  caption: [The XG RPN parameters],
)

== Reset All Controllers and mode messages

Reset All Controllers (`Bn 79 00`) resets Pitch Bend, Aftertouch, Modulation, Expression, Sustain,
Sostenuto, Soft Pedal, Portamento Control and the RPN assignment. In Multi mode it resets the
listed controllers; in Performance mode it resets the controllers of the Part to the Performance
values. Volume, Pan, effect sends and the NRPN values are not reset.

All Sound Off (`Bn 78 00`) mutes the channel sound. All Notes Off (`Bn 7B 00`) releases the notes
whose Hold 1 and Sostenuto are off. Omni Off and Omni On (`7C` and `7D`) act as All Notes Off. Mono
(`7E`) and Poly (`7F`) also apply All Sound Off; Mode 4 for Mono with a count from 0 to 16, and
Mode 3 for Poly. An Active Sensing timeout applies All Sound Off, All Notes Off and Reset All
Controllers.
