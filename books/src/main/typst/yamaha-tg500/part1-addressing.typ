#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Modes", l: "chap-addressing")

The TG-500 has 3 play modes.

== The play modes

The instrument has 3 play modes.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*Mode*], [*Content*], [*Playing*], [*Polyphony*]),
    [Voice], [1 voice], [The receive channel plays 1 voice over the whole keyboard], [32 notes],
    [Performance], [4 voice layers], [The 4 layers sound together on the receive channel], [Up to 64 notes],
    [Multi], [16 instruments], [Each instrument answers its own MIDI channel], [Up to 64 notes],
  ),
  caption: [The 3 play modes],
)

#figure(
  frame(
    bytefield(
      bpr: 88,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_green)[29],
      bytes(1, fill: l_orange)[TT],
      bytes(1, fill: l_red)[s],
      bytes(2, fill: l_purple)[param],
      bytes(2, fill: l_purple)[value],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and device number]),
    (l_green, [model ID]),
    (l_orange, [table]),
    (l_red, [sub-group]),
    (l_purple, [param and value, 14 bits each]),
  ),
  caption: [The table byte of CMD_PARAM],
)

CMD_PARAM is accepted only when the table matches the current play mode:

- `TT` = `02` (voice) in *Voice* mode;
- `TT` = `01` (performance) in *Performance* mode;
- `TT` = `00` (multi) in *Multi* mode;
- `TT` = `03` (drum) in *Voice* mode, with the drum selected by program change 63.

The mode enters in 2 ways:

- Bank Select `00/00` then Program Change selects a voice and enters *Voice* mode.
- Bank Select `00/40` then Program Change selects a performance and enters *Performance* mode.
- Bank Select `00/56` then Program Change selects a multi but leaves the play mode unchanged. The
  PLAY MODE button, or the SW1 parameter of CMD_SWITCH, enters *Multi* mode.

The PLAY MODE button cycles the 3 modes. A press of the SW1 parameter of CMD_SWITCH (table `08`, parameter 0)
does the same.

#caveat[
  A multi is auto-stored: the edits are written to the selected multi when the play mode is left.
  Save a CMD_BULK of the multi before editing it.
]

== The memory types

CMD_BULK names its content with the 10-character identifier and its destination with the 2 header
bytes *tt* and *mm*.

#figure(
  frame(
    bytefield(
      bpr: 280,
      byte-ruler(35),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[0n]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(2, fill: l_green)[size],
      bytes(1, fill: l_red)[#vlabel[4C]],
      bytes(1, fill: l_red)[#vlabel[4D]],
      bytes(1, fill: l_red)[#vlabel[20]],
      bytes(1, fill: l_red)[#vlabel[20]],
      bytes(6, fill: l_red)[name…],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[tt]],
      bytes(1, fill: l_purple)[#vlabel[mm]],
      bytes(1, fill: l_yellow)[#vlabel[…]],
      bytes(1, fill: l_gray)[#vlabel[cs]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size of the block, 14 bits]),
    (l_red, [identifier LM and the 6-character block name]),
    (l_payload, [14 reserved bytes, always zero]),
    (l_purple, [memory type and memory number]),
    (l_yellow, [data]),
  ),
  caption: [The destination of CMD_BULK],
)

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Block*], [*Name*], [*`tt`*], [*`mm`*], [*Data bytes*]),
    [Voice], [`0065VC`], [`00` INT1, `03` INT2, `7F` edit], [0–62], [206],
    [Drum voice], [`0065DR`], [`00` INT1, `03` INT2, `7F` edit], [63], [675],
    [Performance], [`0065PF`], [`00` INT1, `7F` edit], [0–63], [256],
    [Multi], [`0065MU`], [`00` INT], [0–15], [254],
    [Setup], [`0066SY`], [`00`], [0], [288],
    [Sample], [`0040SA`], [`00`], [0–31], [Variable],
  ),
  caption: [The memory types of the blocks],
)

The drum voice occupies the memory number 63 of its bank, after the 63 voices. The multi uses
the memory type `00` and the numbers 0 to 15; the manual limits the range to 0 to 9, and the
instrument answers 16 multis.

== The banks

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Bank*], [*Content*], [*Bulk access*]),
    [INT1], [63 voices and 1 drum voice], [`tt` = `00`, `mm` = 0–62 and 63],
    [INT2], [63 voices and 1 drum voice], [`tt` = `03`, `mm` = 0–62 and 63],
    [PRESET1 and PRESET2], [252 factory voices], [A read-only selection],
    [CARD], [Card voices], [According to the card],
    [Voice edit buffer], [The voice being edited], [`tt` = `7F`, `mm` = 0],
    [Drum edit buffer], [The drum kit being edited], [`tt` = `7F`, `mm` = 63],
  ),
  caption: [The voice banks],
)

The 2 edit buffers coexist. Selecting the drum (program change 63) loads the drum buffer without
overwriting the voice buffer, and selecting a voice leaves the drum buffer in place. A
backup reads the 2 addresses; #cref(<chap-drum>) gives the reason.

CMD_REQUEST for the drum edit buffer uses `tt` = `7F` and `mm` = `3F`. The CMD_BULK returned carries
`7F 00` in its header, like the voice buffer; the block name `LM  0065DR` identifies it. A
response filter therefore keys on the name, not on the memory number.

== The program change

The *program change switch* of the setup bulk selects how a program change is interpreted.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Value*], [*Setting*], [*Effect*]),
    [0], [off], [Program change ignored],
    [1], [nrm], [The voice of the same number is selected],
    [2], [dr], [The drum voice is selected],
    [3], [tbl], [The program change table is used],
  ),
  caption: [The program change switch],
)

#cref(<chap-setup>) describes the table. With the switch at `tbl`, the bank of an entry decides the
object: bank `00` and `03` select a voice, bank `40` a performance, bank `56` a multi. The voice and
the performance change the play mode; the multi does not.

== The 2 destinations of a block

- *CMD_PARAM* writes the edit buffer of the current mode.
- *CMD_BULK* writes the addressed memory. CMD_BULK with `tt` = `7F` writes an edit buffer, whereas
  CMD_BULK with `tt` = `00` or `03` writes a stored memory.

The stored memory is protected while the *bulk protect switch* of the setup bulk is on. A write to a
protected memory is ignored.
