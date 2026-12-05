#import "../common/settings.typ": *
#import "lib.typ": *

#part("Arpeggiator and transfers")

#chapter("Arp header", l: "chap-arp-header")

An Arp header describes the arpeggiator of 1 sound. The block carries 20 useful bytes, or 23 bytes on
the wire, inside a 35-byte message.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Destination*], [*Message*], [*Address*]),
    [Edit buffer, Single], [`CMD_READ` / `DMP_DATA` type `00`], [`a2` = `08`, `a3` = `00`],
    [Edit buffer, part 1 to 4], [`CMD_READ` / `DMP_DATA` type `00`], [`a2` = `09` to `0C`, `a3` = `00`],
    [Stored Arp data], [`CMD_READ` / `DMP_DATA` type `03`], [Bank `01` to `02`, program `00` to `7F`],
    [Individual parameter], [`CMD_READ` / `DMP_DATA` type `10` to `14`], [14-bit parameter offset],
    [Name], [`CMD_READ` / `DMP_DATA` type `07`], [Bank `01` to `02`, program `00` to `7F`],
  ),
  caption: [The accesses to an Arp header],
)

The 20 bytes split into 10 arpeggiator parameters and a 10-character name.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 00`], [0], [`ArpPatch.Enable`], [Off/On],
    [`00 01`], [1], [`ArpPatch.ArpSrc_f`], [Off/On],
    [`00 02`], [2], [`ArpPatch.Bank`], [0-1],
    [`00 03`], [3], [`ArpPatch.Pattern`], [0-127],
    [`00 04`], [4], [`ArpData.ArpMode`], [0-2],
    [`00 05`], [5], [`ArpData.NoteOrder`], [0-4],
    [`00 06`], [6], [`ArpData.OctaveRange`], [-4 to +4],
    [`00 07`], [7], [`ArpData.BiPolar`], [Off/On],
    [`00 08`], [8], [`ArpData.LatchKeys`], [Off/On],
    [`00 09`], [9], [`ArpData.RootNote`], [0-127],
    [`00 0A`], [10], [`PatchName[0]`], [0-127],
    [`00 0B`], [11], [`PatchName[1]`], [0-127],
    [`00 0C`], [12], [`PatchName[2]`], [0-127],
    [`00 0D`], [13], [`PatchName[3]`], [0-127],
    [`00 0E`], [14], [`PatchName[4]`], [0-127],
    [`00 0F`], [15], [`PatchName[5]`], [0-127],
    [`00 10`], [16], [`PatchName[6]`], [0-127],
    [`00 11`], [17], [`PatchName[7]`], [0-127],
    [`00 12`], [18], [`PatchName[8]`], [0-127],
    [`00 13`], [19], [`PatchName[9]`], [0-127],
  ),
  caption: [The 20 bytes of an Arp header],
)

== The arpeggiator settings

`ArpPatch` selects the pattern and turns the arpeggiator on:

- `Enable` turns the arpeggiator on or off.
- `ArpSrc_f` selects the source of the arpeggiator.
- `Bank` selects the pattern bank, from `0` to `1`.
- `Pattern` selects the pattern, from `0` to `127`.

`ArpData` controls the playback:

- `ArpMode` selects the mode, from `0` to `2`.
- `NoteOrder` selects the order of the notes, from `0` to `4`.
- `OctaveRange` shifts the pattern, from `-4` to `+4`.
- `BiPolar` turns the bipolar mode on or off.
- `LatchKeys` turns the key latch on or off.
- `RootNote` sets the root note, from `0` to `127`.

The pattern itself is a separate 1024-byte block, described in #cref(<chap-arp-pattern>).

== The header inside a Single patch

The last 20 bytes of a Single patch are an Arp header. The block starts at offset `0x0132` of the
Single, with dump index `179`. To translate a field of the header into the Single patch, add
`0x0132` to its offset and `179` to its dump index.

#cref(<chap-single>) gives the position of the region in the Single block. A read of the header by
the selector `08` returns the same 20 bytes as the end of the Single block; the type `10` reads 1 of
its parameters.

== The name

`PatchName[0]` to `PatchName[9]` hold the 10 ASCII characters of the name. The name is space padded
and carried raw, without packing and without a checksum. The name message of type `07` reaches the
same characters through the bank and program of the Arp data.
