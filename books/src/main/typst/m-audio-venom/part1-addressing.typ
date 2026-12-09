#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Addressing and edit buffers", l: "chap-addressing")

The 3 address bytes of a message select the object and the position inside it. The first byte, the
*data type*, decides how the other 2 are read.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Message*], [*`a1`*], [*`a2` and `a3`*], [*Selection*]),
    [`CMD_READ` / `DMP_DATA`, block], [Data type], [Block selector or bank and program],
      [1 block or 1 stored patch],
    [`CMD_READ` / `DMP_DATA`, parameter], [Data type], [14-bit offset], [1 parameter],
    [`CMD_READ` / `DMP_DATA`, name], [Data type], [Bank and program], [1 name],
    [`CMD_RECALL` / `CMD_STORE`], [Object], [Bank and program], [1 stored object],
  ),
  caption: [The role of the 3 address bytes],
)

== The data type

The data type in `<a1>` selects the object and the form of the content.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*`a1`*], [*Type*], [*Addressing*]),
    [`00`], [Edit buffer dump], [`a2` selects the block, `a3` is `00`],
    [`01`], [Single patch dump], [`a2` bank `01` to `04`, `a3` program `00` to `7F`],
    [`02`], [Multi dump], [`a2` bank `01` to `02`, `a3` program `00` to `7F`],
    [`03`], [Arp data dump], [`a2` bank `01` to `02`, `a3` program `00` to `7F`],
    [`04`], [Arp pattern dump], [`a2` bank `01` to `02`, `a3` program `00` to `7F`],
    [`05`], [Single name], [`a2` bank `01` to `04`, `a3` program `00` to `7F`],
    [`06`], [Multi name], [`a2` bank `01` to `02`, `a3` program `00` to `7F`],
    [`07`], [Arp name], [`a2` bank `01` to `02`, `a3` program `00` to `7F`],
    [`08`], [Global parameter], [`a2` and `a3` carry a 14-bit offset],
    [`09`], [Single parameter], [`a2` and `a3` carry a 14-bit offset],
    [`0A`], [Multi parameter], [`a2` and `a3` carry a 14-bit offset],
    [`0B`], [Multi part 1 parameter], [`a2` and `a3` carry a 14-bit offset],
    [`0C`], [Multi part 2 parameter], [`a2` and `a3` carry a 14-bit offset],
    [`0D`], [Multi part 3 parameter], [`a2` and `a3` carry a 14-bit offset],
    [`0E`], [Multi part 4 parameter], [`a2` and `a3` carry a 14-bit offset],
    [`0F`], [Effects parameter], [`a2` and `a3` carry a 14-bit offset],
    [`10`], [Arp single parameter], [`a2` and `a3` carry a 14-bit offset],
    [`11`], [Arp part 1 parameter], [`a2` and `a3` carry a 14-bit offset],
    [`12`], [Arp part 2 parameter], [`a2` and `a3` carry a 14-bit offset],
    [`13`], [Arp part 3 parameter], [`a2` and `a3` carry a 14-bit offset],
    [`14`], [Arp part 4 parameter], [`a2` and `a3` carry a 14-bit offset],
    [`15`], [Internal control], [Internal data, not documented],
  ),
  caption: [The data type of a message],
)

The data types `01` to `04` and `05` to `07` address a stored object by its bank and program. The
data types `08` to `14` address 1 parameter by its 14-bit offset. The data type `00` addresses an
edit buffer block by its selector.

The data type `15` carries internal data. It is outside the protocol described in this guide.

== The edit buffer selectors

The edit buffer holds 18 blocks. A `CMD_READ` or a `DMP_DATA` with data type `00` selects 1 of them
with `<a2>`; `<a3>` is `00`.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*`a2`*], [*Edit buffer*], [*Useful bytes*], [*Wire bytes*]),
    [`00`], [Global], [20], [23],
    [`01`], [Single], [199], [228],
    [`02`], [Multi], [173], [198],
    [`03`], [Multi part 1], [199], [228],
    [`04`], [Multi part 2], [199], [228],
    [`05`], [Multi part 3], [199], [228],
    [`06`], [Multi part 4], [199], [228],
    [`07`], [Effects and mixer], [30], [35],
    [`08`], [Arp header of the Single], [20], [23],
    [`09`], [Arp header of part 1], [20], [23],
    [`0A`], [Arp header of part 2], [20], [23],
    [`0B`], [Arp header of part 3], [20], [23],
    [`0C`], [Arp header of part 4], [20], [23],
    [`0D`], [Arp pattern of the Single], [1024], [1171],
    [`0E`], [Arp pattern of part 1], [1024], [1171],
    [`0F`], [Arp pattern of part 2], [1024], [1171],
    [`10`], [Arp pattern of part 3], [1024], [1171],
    [`11`], [Arp pattern of part 4], [1024], [1171],
  ),
  caption: [The 18 edit buffer blocks],
)

The selectors `01` and `03` to `06` are Single blocks. The selector `01` is the sound of the
instrument in Single mode; the selectors `03` to `06` are the 4 parts of the Multi. The selectors
`08` to `0C` are Arp headers and `0D` to `11` are Arp patterns; #cref(<chap-arp-header>) gives their
content.

== The parameter offset

A parameter message carries a 14-bit offset on 2 bytes, most significant byte first. The offset is a
parameter identifier, not a position in the block: its space is sparse and its value can exceed the
size of the block.

#nonum[
```text
offset = a2 * 128 + a3
```
]

For instance, offset `0x0134` is sent as `01 34`. The parameter tables of this guide give the 2
bytes of the message next to the position of the same parameter in the block; the 2 columns are
independent. The encoding of the value is in #cref(<chap-encodings>).

== Banks and programs

The stored objects are numbered by a bank and a program.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Object*], [*Data type*], [*Banks*], [*Programs*], [*Total*]),
    [Single], [`01`], [A to D, `01` to `04`], [`00` to `7F`], [512],
    [Multi], [`02`], [A and B, `01` to `02`], [`00` to `7F`], [256],
    [Arp header], [`03`], [A and B, `01` to `02`], [`00` to `7F`], [256],
    [Arp pattern], [`04`], [A and B, `01` to `02`], [`00` to `7F`], [256],
  ),
  caption: [The banks of the Venom],
)

The bank letters run from A to D for the Single patches and from A to B for the Multis, the Arp
headers and the Arp patterns. The messages carry the 1-based number: `01` is bank A, `04` is bank D.

A data request with bank `00` asks for all patches of the selected type; a request with a bank and a
program asks for 1 object. A recall with bank `00` recalls no patch and changes the mode of the
instrument: `01` selects Single mode and `02` selects Multi mode.

`PartMap [PARTn].Bank` of a Multi uses a different numbering: it is 0-based, from `0` for bank A to
`3` for bank D. #cref(<chap-multi>) describes the field. A host that copies a bank number between a
message and a PartMap field converts between the 2 forms.

== Recall and store

`CMD_RECALL` and `CMD_STORE` use the 3 address bytes as an object, a bank and a program.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Command*], [*`a1`*], [*`a2`*], [*`a3`*]),
    [`CMD_RECALL`], [`01` Single, `02` Multi], [Bank `01` to `04` or `01` to `02`], [Program `00` to `7F`],
    [`CMD_STORE`], [`01` Single, `02` Multi], [Bank `01` to `04` or `01` to `02`], [Program `00` to `7F`],
  ),
  caption: [The address of a recall or a store],
)

A recall with bank `00` changes the mode without recalling a patch. A store with a bank outside the
range of the object, or a program outside `00` to `7F`, is rejected with `MSG_NAK`.
