// =============================================================================
// Reusable XG core chapters.
//
// This file carries the early XG subset shared by the Yamaha CS1x and CS2x:
// the XG frames and commands, the System and System Information blocks,
// Effect 1 (Reverb, Chorus, Variation), the base Multi Part block, the base
// Drum Setup block and the XG channel messages. Instrument-specific data
// (block lists, effect type lists, effect parameter tables, defaults) comes
// from a profile passed to `xg-core(profile)`, such as profile-cs1x.typ or
// profile-cs2x.typ. It contains no feature added by XG Specifications V1.32
// or v2.00 beyond what the instrument profile documents.
//
// A book imports `xg-core` and calls it after its own #part("XG") heading.
// It uses labels prefixed with chap-xg- so that they do not collide with book
// chapters.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#let xg-core(profile) = [
#chapter("XG Protocol", l: "chap-xg-protocol")

The device enters XG mode with `CMD_XG_ON`, the message `F0 43 1n 4C 00 00 7E 00 F7`; it resets
its XG parameters after about 50 ms. On the #profile.instrument-name, a `CMD_PARAM` at `0x500006` with data `01` also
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
consecutive bulk dumps; the Yamaha Data List asks for more than 120 ms between the packets of a
split block.

`CMD_QBLOCK` reads a block at the given address and receives a `DMP_BLOCK` from that address.
`CMD_QPARAM` reads 1 parameter or a contiguous group and receives a `CMD_PARAM` message with its
current data. Both requests are optional in the XG standard; on the #profile.instrument-name they
answer for the implemented blocks.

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
minus 1 (`00` for Setup 1 and `01` for Setup 2 on the #profile.instrument-name).

`CMD_MASTER_VOLUME` is `F0 7F 7F 04 01 ll mm F7`; `mm` is the volume from `0` to `127`, and `ll`
is ignored. `CMD_MASTER_TUNE` is `F0 43 1n 27 30 00 00 mm ll cc F7`; `mm` and `ll` carry the tuning
value, and `n` and `cc` are ignored. The Data List gives T = M × 200/256 − 100 for the tuning; the
centre value is `40 00`. XG System On and GM On keep the last MIDI Master Tuning value.

== The XG address map

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Address*], [*Block*], [*Size*]),
    ..profile.address-map.flatten(),
  ),
  caption: [The XG blocks implemented by the #profile.instrument-name],
)

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Block*], [*Request address*], [*Data size*], [*Response size*]),
    ..profile.block-lengths.flatten(),
  ),
  caption: [The XG block lengths],
)

All sizes are hexadecimal. The response size is the data size plus the 11 bytes of the `DMP_BLOCK`
overhead.

#chapter("XG System", l: "chap-xg-system")

The XG System block at `0x000000` holds the tuning, the master volume and the transpose of the tone
generator. #profile.xg-system-size-note

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`00`], [4], [Master Tune], [nibble-packed `00 00 00 00` to `00 07 0F 0F`; −102.4 to +102.3 cents; `00 04 00 00` = 0.0 cents], [`00 04 00 00`],
    [`04`], [1], [Master Volume], [`00` to `7F` = 0 to 127], [`7F`],
    [`05`], [1], [Not Used], [returns `00` on the #profile.instrument-name], [`00`],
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
    [`0F`], [1], [Reserved; the Data List labels this byte "XG Support Level"; the #profile.instrument-name returns #raw(profile.xg-level2)],
  ),
  caption: [The XG System Information block],
)

#profile.system-info-note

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
parameters 11 to 16 in 6 bytes. #profile.reverb-return-note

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
    [`02 01 5B`], [1], [Variation Part], [#profile.variation-part-range], [`7F`],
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
    ..profile.reverb-types.flatten(),
  ),
  caption: [The Reverb types],
)

Values outside the list select No Effect. The Reverb type list has #(int(profile.reverb-types.len() / 3) - 1) effect types besides No Effect.

== Chorus types

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*MIDI value*], [*Unpacked*], [*Type*]),
    ..profile.chorus-types.flatten(),
  ),
  caption: [The Chorus types],
)

#profile.chorus-note

== Variation types

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*MIDI value*], [*Unpacked*], [*Type*]),
    ..profile.variation-types.flatten(),
  ),
  caption: [The Variation types],
)

#profile.variation-note

== Effect parameters

#profile.effect-parameters

#chapter("XG Multi Part", l: "chap-xg-multipart")

The Multi Part block at `0x08nn00` holds the settings of Part `nn`, where `nn` runs from `00` to
`0F` for Parts 1 to 16. The block is 41 bytes long (`0x29`); a `DMP_BLOCK` answer is 52 bytes
(`0x34`). #profile.multipart-note

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`00`], [1], [Element Reserve], [#profile.element-reserve-range], [`00` on Part 10, `02` on the others],
    [`01`], [1], [Bank Select MSB], [`00` to `7F`], [`7F` on Part 10, `00` on the others],
    [`02`], [1], [Bank Select LSB], [`00` to `7F`], [`00`],
    [`03`], [1], [Program Number], [`00` to `7F` = programs 1 to 128], [`00`],
    [`04`], [1], [Receive Channel], [`00` to `0F` = channels 1 to 16; `7F` = off], [Part number],
    [`05`], [1], [Mono / Poly Mode], [`00` = mono; `01` = poly], [`01`],
    [`06`], [1], [Same Note Number Key On Assign], [`00` = single; `01` = multi; `02` = instrument for drum], [`00`],
    [`07`], [1], [Part Mode], [#profile.part-mode-range], [#profile.part-mode-default],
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

The *Part Mode* selects a normal part or a drum part. #profile.part-mode-note

When a drum voice is assigned to the Part, the following parameters are not effective on that Part:

#profile.drum-restrictions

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

The supported note range is `0D` to `5B` (13 to 91). #profile.drum-setup-note

Each Drum Setup parameter can be initialized by the Drum Setup Reset message at `0x00007D` with
data `n = 0` for Setup 1 or `n = 1` for Setup 2. XG System On and GM On initialize all Drum Setup
parameters.

#chapter("XG Channel Messages", l: "chap-xg-channel")

The #profile.instrument-name uses the XG core channel messages in XG mode. The messages apply to the MIDI channel of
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
    ..profile.nrpn-rows.flatten(),
  ),
  caption: [The XG NRPN parameters],
)

#profile.nrpn-note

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

#profile.reset-all-controllers

]
