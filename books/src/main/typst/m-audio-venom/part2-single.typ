#import "../common/settings.typ": *
#import "lib.typ": *

#part("The Single patch")

#chapter("Single patch block", l: "chap-single")

A Single patch is the sound of 1 part. The block carries 199 useful bytes, or 228 bytes on the wire
after the 8-to-7 packing, inside a 240-byte message.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Destination*], [*Message*], [*Address*]),
    [Edit buffer], [`CMD_READ` / `DMP_DATA` type `00`], [`a2` = `01`, `a3` = `00`],
    [Stored bank], [`CMD_READ` / `DMP_DATA` type `01`], [Bank `01` to `04`, program `00` to `7F`],
    [Individual parameter], [`CMD_READ` / `DMP_DATA` type `09`], [14-bit parameter offset],
    [Name], [`CMD_READ` / `DMP_DATA` type `05`], [Bank `01` to `04`, program `00` to `7F`],
  ),
  caption: [The 4 accesses to a Single patch],
)

The block is a packed sequence of bytes. Its position in the sequence is the *dump index*, from `0`
to `198`. The *parameter offset* is a separate identifier, used by an individual read or write; its
space runs from `0x0000` to `0x0145` and is sparse. The parameter tables give both columns.

== The start of the block

The first 4 bytes hold the glide and the location of the last store.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 00`], [0], [`SglParam.GlideMode`], [0-127],
    [`00 01`], [1], [`SglParam.GlideTime`], [0-127],
    [`00 02`], [2], [`SglParam.SaveBank`], [0-3],
    [`00 03`], [3], [`SglParam.SavePatch`], [0-127],
  ),
  caption: [The glide and the save location],
)

`SglParam.GlideMode` selects the glide mode and `SglParam.GlideTime` its time. #cref(<chap-filter-voice>)
describes the 2 parameters with the voice settings.

`SglParam.SaveBank` and `SglParam.SavePatch` give the location of the last store: the bank from `0` to
`3` for a Single, and the program from `0` to `127`. A Multi uses `0` and `1` for its 2 banks. The
stored location is not the location of the edit buffer; a store through `CMD_STORE` writes the edit
buffer to the bank and program named by the command.

== The map of the block

The 199 bytes form 7 regions; the table names the chapter that describes each one.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Content*], [*Chapter*]),
    [`00 00` to `00 03`], [`0` to `3`], [Glide and save location],
      [This chapter and Filter and voice],
    [`00 04` to `00 24`], [`4` to `37`], [Envelopes, oscillators, pre-mixer],
      [Envelopes and oscillators],
    [`00 25` to `00 63`], [`38` to `100`], [LFOs and modulation matrix],
      [LFOs and the modulation matrix],
    [`00 64` to `00 78`], [`101` to `120`], [Pre-mixer volumes, filter, voice, channel strip],
      [Filter and voice],
    [`00 79` to `00 93`], [`121` to `147`], [EQ, tremolo, insert effects, decimator],
      [Tone and dynamics],
    [`01 14` to `01 31`], [`149` to `178`], [Reverb, delay, mixer, master EQ],
      [Reverb, delay and master],
    [`01 32` to `01 45`], [`179` to `198`], [Arp header and name], [#cref(<chap-arp-header>)],
  ),
  caption: [The regions of the Single patch],
)

The 2 columns are not a translation of each other. For instance, the reserved byte at dump index
`29` sits between the bytes of offset `0x001C` and `0x001D`. The modulation matrix is stored by route,
while its offsets are grouped by source, destination and scaling. The dump index of each parameter
is in its chapter's table.

The offsets from `0x0094` to `0x0113` carry no documented parameter. The map goes from the decimator
at `0x0093` to the reverb at `0x0114`.

== The reserved byte

Dump index `29` is reserved. It is part of the 199 bytes of the block, and its value is not a
parameter. A reader keeps it when it copies a block; a writer sends the value it received.

The parameter table of #cref(<chap-envelopes-oscillators>) shows the gap: the offset `0x001C` is at
dump `28`, and the next offset `0x001D` is at dump `30`.

== The name

The name of the patch is the last field of the block: the 10 ASCII characters at offset `0x013C` to
`0x0145`, dump `189` to `198`. The same 10 bytes are the name field of the Arp header, at offset
`0x000A` to `0x0013` of that block.

The name is also reachable as a name message, data type `05`, addressed by bank and program. The
characters are ASCII, space padded and carried raw, as described in #cref(<chap-encodings>).

== Reading and writing

A read of the edit buffer names data type `00` and selector `01`; a read of a stored patch names
data type `01`, its bank and its program. The answer is a `DMP_DATA` message with the same address
and the 228 wire bytes of the block.

A write sends the same `DMP_DATA` message to the instrument. The instrument checks the length and
the checksum, applies the block, and answers `MSG_ACK` or `MSG_NAK`. #cref(<chap-transfers>) gives
the handshake rules.

An individual parameter uses data type `09` and the 14-bit offset of the parameter. The message
carries the 14-bit value and no checksum; it changes 1 parameter of the edit buffer.
