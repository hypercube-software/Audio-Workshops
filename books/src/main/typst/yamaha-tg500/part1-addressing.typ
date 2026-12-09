#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Addressing and play modes", l: "chap-addressing")

A bulk is named by its 10-character identifier, and its destination by 2 bytes: the *memory type*
`tt` and the *memory number* `mm`. A parameter change is named by a table `TT`, a sub-group `s` and a
parameter `p`.

== The memory types

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Block*], [*Name*], [*`tt`*], [*`mm`*], [*Data bytes*]),
    [Normal voice], [`0065VC`], [`00` INT1, `03` INT2, `7F` edit], [0–62], [206],
    [Drum voice], [`0065DR`], [`00` INT1, `03` INT2, `7F` edit], [63], [675],
    [Performance], [`0065PF`], [`00` INT1, `7F` edit], [0–63], [256],
    [Multi], [`0065MU`], [`00` INT], [0–15], [254],
    [Setup], [`0066SY`], [`00`], [0], [288],
    [Sample], [`0040SA`], [`00`], [0–31], [Variable],
  ),
  caption: [The memory types of the blocks],
)

The drum voice occupies the memory number 63 of its bank, after the 63 normal voices. The multi uses
the memory type `00` and the numbers 0 to 15; the manual limits the range to 0 to 9, and the
instrument answers 16 multis.

== The banks

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Bank*], [*Content*], [*Bulk access*]),
    [INT1], [63 normal voices and 1 drum voice], [`tt` = `00`, `mm` = 0–62 and 63],
    [INT2], [63 normal voices and 1 drum voice], [`tt` = `03`, `mm` = 0–62 and 63],
    [PRESET1 and PRESET2], [252 factory voices], [A read-only selection],
    [CARD], [Card voices], [According to the card],
    [Normal-voice edit buffer], [The voice being edited], [`tt` = `7F`, `mm` = 0],
    [Drum edit buffer], [The drum kit being edited], [`tt` = `7F`, `mm` = 63],
  ),
  caption: [The voice banks],
)

The 2 edit buffers coexist. Selecting the drum (program change 63) loads the drum buffer without
overwriting the normal-voice buffer, and selecting a normal voice leaves the drum buffer in place. A
backup reads the 2 addresses; #cref(<chap-drum>) gives the reason.

A request for the drum edit buffer uses `tt` = `7F` and `mm` = `3F`. The dump returned carries
`7F 00` in its header, like the normal-voice buffer; the block name `LM  0065DR` identifies it. A
response filter therefore keys on the name, not on the memory number.

== The play modes

The instrument has 3 play modes.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Mode*], [*Content*], [*Polyphony*]),
    [Voice], [1 normal voice], [32 notes],
    [Performance], [4 voice layers], [Up to 64 notes],
    [Multi], [16 instruments], [Up to 64 notes],
  ),
  caption: [The 3 play modes],
)

A parameter change is accepted only when the table matches the current play mode:

- `TT` = `02` (normal voice) in *Voice* mode;
- `TT` = `01` (performance) in *Performance* mode;
- `TT` = `00` (multi) in *Multi* mode;
- `TT` = `03` (drum) in *Voice* mode, with the drum selected by program change 63.

The mode enters in 2 ways:

- Bank Select `00/00` then Program Change selects a voice and enters *Voice* mode.
- Bank Select `00/40` then Program Change selects a performance and enters *Performance* mode.
- Bank Select `00/56` then Program Change selects a multi but leaves the play mode unchanged. The
  PLAY MODE key, or the switch remote SW1, enters *Multi* mode.

The PLAY MODE key cycles the 3 modes. A press of the switch remote SW1 (table `08`, parameter 0)
does the same.

#caveat[
  A multi is auto-stored: the edits are written to the selected multi when the play mode is left.
  Save a multi dump before editing it.
]

== The program change mode

The *program change switch* of the Setup selects how a program change is interpreted.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Value*], [*Mode*], [*Effect*]),
    [0], [off], [Program change ignored],
    [1], [nrm], [The voice of the same number is selected],
    [2], [dr], [The drum voice is selected],
    [3], [tbl], [The program change table is used],
  ),
  caption: [The program change modes],
)


#cref(<chap-setup>) describes the table. In the `tbl` mode, the bank of an entry decides the object:
bank `00` and `03` select a voice, bank `40` a performance, bank `56` a multi. The voice and the
performance change the play mode; the multi does not.

== The 2 destinations of a block

- A *parameter change* writes the edit buffer of the current mode.
- A *bulk dump* writes the addressed memory. A dump with `tt` = `7F` writes an edit buffer; a dump
  with `tt` = `00` or `03` writes a stored memory.

The stored memory is protected while the *bulk protect switch* of the Setup is on. A write to a
protected memory is ignored.
