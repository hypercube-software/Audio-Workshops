#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Multi parts", l: "chap-multi-parts")

A Multi part is a complete Single patch block. The Multi block names the Single patch of each part
and carries the part settings; the synthesis parameters live in the Single block.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Part*], [*Edit buffer*], [*Data type*], [*Stored Single*]),
    [Part 1], [`a2` = `03`], [`0B`], [`PartMap [PART1]` bank and program],
    [Part 2], [`a2` = `04`], [`0C`], [`PartMap [PART2]` bank and program],
    [Part 3], [`a2` = `05`], [`0D`], [`PartMap [PART3]` bank and program],
    [Part 4], [`a2` = `06`], [`0E`], [`PartMap [PART4]` bank and program],
  ),
  caption: [The Single block of each part],
)

A read of type `0B` to `0E` with a parameter offset reads 1 parameter of the part's Single block. A
read of type `00` with the selector `03` to `06` reads the whole block: 199 useful bytes, 228 wire
bytes.

The block of a part has the same map as the Single patch of #cref(<chap-single>). It carries the
envelopes, the oscillators, the LFOs, the modulation matrix, the filter, the voice settings, the tone
and dynamics, and the reverb and delay. The name of the part is the name inside that block.

== The 2 sources of a part setting

`MltParam.PartSrc_f [PARTn]` selects, for part `n`, where the channel strip, the transposition and
the arpeggiator settings come from:

- Bit 0 selects the source of the channel strip.
- Bit 1 selects the source of the transposition.
- Bit 2 selects the source of the arpeggiator.

The Multi can use its own setting for 1 group and borrow the setting of the Single patch for another.
#cref(<chap-multi>) gives the offset of the field.

#caveat[
  *The polarity of the 3 bits is not established.* The specification assigns 1 bit to each group but
  does not state which value selects the Multi setting and which value selects the Single patch. Test
  the 2 values on the instrument before a write that depends on the source.
]

== Reading and writing a part

A part is edited through its Single block:

- A read of type `0B` to `0E` or of the edit buffer selector `03` to `06` returns the working block.
- A write of the same address changes the part at once.
- A store of the part's sound is a stored Single block of type `01` sent to the bank and program of
  `PartMap`.

`CMD_STORE` stores the current Single edit buffer; it names no Multi part. The Multi block stores the
mapping and the part settings. The stored Single holds the synthesis parameters that the part plays.
