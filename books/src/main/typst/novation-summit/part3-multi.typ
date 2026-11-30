#import "../common/settings.typ": *
#import "lib.typ": *

#part("The multi patch and the settings")

#chapter("Multi patch", l: "chap-multi")

A Multi patch holds 2 Single patches, called *Part A* and *Part B*, plus the fields that decide how the 2 parts share
the keyboard. The block is 1022 bytes. Part A occupies `0x000` to `0x1FF`; Part B starts at `0x200`. The Multi-specific
fields sit at the end of Part A, at `0x18B` to `0x19F`, inside the Part A area.

The Multi block is sent in a frame of 1039 bytes. The receiver keeps 1024 bytes: the 2 filler bytes at frame offset
`0x0E` followed by the 1022 bytes of the Multi patch. #cref(<chap-frames>) gives the frame layout.

== Layout

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Block*], [*Range*], [*Size*], [*Content*]),
    [*Part A*], [`0x000`–`0x1FF`], [512], [Part A total],
    [Single patch], [`0x000`–`0x18A`], [395], [Single patch fields, including the 5 part fields at `0x186`–`0x18A`],
    [Multi name], [`0x18B`–`0x19A`], [16], [Multi patch name],
    [Multi settings], [`0x19B`–`0x19F`], [5], [Octave A, Level A, Multi mode, Split point, Part control],
    [Reserved], [`0x1A0`–`0x1FF`], [96], [End of the Part A area],
    [*Part B*], [`0x200`–`0x3FD`], [510], [Part B total],
    [Single patch], [`0x200`–`0x38A`], [395], [Single patch fields, including the 5 part fields at `0x386`–`0x38A`],
    [Padding], [`0x38B`], [1], [Alignment byte before the Multi name field],
    [Multi name field], [`0x38C`–`0x39B`], [16], [Unused field; the Multi name is read from Part A],
    [Multi settings], [`0x39C`–`0x3A0`], [5], [Octave B, Level B, mode, split and part control; only Octave and Level are used],
    [Reserved], [`0x3A1`–`0x3FD`], [93], [End of the Part B area],
  ),
  caption: [The layout of a Multi patch],
)

Part A totals 512 bytes and Part B totals 510 bytes. The layout reads as 2 complete Single patch records, each with the
Multi settings in its tail. The Multi patch reads its name from Part A at `0x18B`; Part B has an unused name field at
`0x38C`, placed there by a padding byte at `0x38B`. The Multi settings are therefore duplicated in the 2 parts, not
stored in a third block between them.

== The Multi fields

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr, auto),
    head([*Field*], [*Part A*], [*Part B*], [*Init*], [*Range and meaning*], [*Used*]),
    [Multi name field], [`0x18B`–`0x19A`], [`0x38C`–`0x39B`], [spaces],
      [16 ASCII characters, padded with spaces; only Part A is used], [Part A],
    [Octave], [`0x19B`], [`0x39C`], [`40`], [`3E` to `42`; −2 to +2 octaves, `40` is 0], [Part A and B],
    [Level], [`0x19C`], [`0x39D`], [`7F`], [`00` to `7F`], [Part A and B],
    [Multi mode], [`0x19D`], [`0x39E`], [`02`], [`00` Layer, `01` Split, `02` Dual], [Part A],
    [Split point], [`0x19E`], [`0x39F`], [`3C`], [`00` to `7F`; MIDI note C-2 to G8, `3C` is C3], [Part A],
    [Part control], [`0x19F`], [`0x3A0`], [`00`], [`00` or `01`; the part enabled when the patch loads], [Part A],
  ),
  caption: [The Multi fields in Part A and Part B],
)

The *Multi name* at `0x18B` is the name of the Multi patch. It is the first field of the Multi settings block, at the
end of Part A. The Single patch names are at `0x000` for Part A and `0x200` for Part B; they label the 2 sounds. Part B
carries the Multi fields at the offsets shown, but the Multi patch reads only its *Octave* and *Level*. A tool that
copies a Multi patch preserves the other Part B bytes as they are. The 16-byte field at `0x38C` is an unused name field:
the Multi patch reads the name from Part A.

The Multi mode selects how the 2 parts respond to the keyboard:

- *Layer* plays both parts on the whole keyboard.
- *Split* assigns a part to each side of the split point.
- *Dual* is the second split arrangement of the instrument.

The owner's manual describes the 3 modes and their interaction with the MIDI channels. The protocol only carries the
mode value and the split point.

The 5 fields at `0x186` to `0x18A` are part of the Single patch block; #cref(<chap-layout>) describes them with the
rest of the patch. They are not extra Multi fields. #cref(<chap-remote>) lists the 5 controllers that reach them.

== The mode bytes of a Single patch

The 5 bytes at `0x19B` to `0x19F` are present in a Single patch too. In Single mode they stay at their factory values
`40 7F 00 3C 00`; a tool that edits a Single patch can leave them unchanged. When the patch loads as Part A of a Multi
patch, the same bytes are read as the octave, the level, the mode, the split point and the part control.
