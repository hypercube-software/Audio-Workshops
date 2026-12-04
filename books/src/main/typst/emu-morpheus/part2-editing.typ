#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Editing with parameters", l: "chap-editing")

The `QPRESET` and `QHYPER` requests move whole objects. For an editor, the 2 machines also offer a parameter path:
`QPARAM` and `PARAM` read and write 1 parameter of the *edit buffer*, without touching the stored memory.

== The 2 commands

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Name*], [*Direction*], [*Message*], [*Role*]),
    [`QPARAM`], [host to unit], [`F0 18 0C dd 02 pl pm F7`], [Ask for 1 parameter],
    [`PARAM`], [unit to host], [`F0 18 0C dd 03 pl pm vl vm F7`], [The answer, 10 bytes],
    [`PARAM`], [host to unit], [`F0 18 0C dd 03 pl pm vl vm F7`], [Write 1 parameter],
  ),
  caption: [The parameter commands],
)

The parameter number is split on 2 bytes: `pl` holds the low 7 bits and `pm` the high bits. The value is a 14-bit
word, `vl` then `vm`, in the encoding of #cref(<chap-encodings>). The `PARAM` message has no checksum.

== The 5 address ranges

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Range*], [*Count*], [*Object*]),
    [`0` to `128`], [`129`], [Proteus parameters, kept for compatibility],
    [`256` to `326`], [`71`], [Global settings],
    [`2048` to `2407`], [`360`], [Current midimap],
    [`8192` to `8469`], [`278`], [Current preset],
    [`8704` to `8940`], [`237`], [Current hyperpreset],
  ),
  caption: [The address ranges of the parameter path],
) <tab-addresses>

An object starts at its base and follows the word offsets of Part II:

#nonum[
  ```text
  preset      address = 8192 + word offset
  hyperpreset address = 8704 + word offset
  midimap     address = 2048 + word offset
  globals     address = 256  + word offset
  ```
]

The 2 bytes of the address are then:

#nonum[
  ```text
  pl = address & 0x7F
  pm = address >> 7
  ```
]

== Reading a preset

A host that wants the whole preset reads 278 parameters, from address 8192 to 8469. It can also read 1 field. The
first character of the name is address 8192:

#nonum[
  ```text
  Request : F0 18 0C 00 02 00 40 F7
  Answer  : F0 18 0C 00 03 00 40 53 00 F7
  ```
]

The answer carries `53 00`, the word of the character `S`. The next character is address 8193, `01 40`, and so on
to address 8203 for the twelfth character. A reader rebuilds the name from the 12 low bytes.

The same path reads the filter type of the primary layer, at address 8192 + 236 = 8428:

#nonum[
  ```text
  Request : F0 18 0C 00 02 6C 41 F7      (8428 & 0x7F = 6C, 8428 >> 7 = 41)
  ```
]

== Writing a preset

A write uses the same address and adds the value. Setting the primary Morph, word 239, address 8431, to `64`:

#nonum[
  ```text
  F0 18 0C 00 03 6F 41 40 00 F7
  ```
]

Setting the primary filter type, word 236, address 8428, to filter 213: the value `213` is `0x55` then `01`.

#nonum[
  ```text
  F0 18 0C 00 03 6C 41 55 01 F7
  ```
]

An editor that writes a whole preset sends 278 messages of 10 bytes, about 2.8 kB, and the unit keeps them in the
edit buffer. The preset in memory keeps its old values until the edit buffer is saved.

== Hearing the edit buffer

The edit buffer is a separate copy of the preset. A write is audible only when the front panel shows the matching
menu:

- The *main screen* plays the stored preset. The edit buffer stays silent there, and the display keeps the name of
  the stored preset.
- The *PRESET* menu, LED on, plays the edit buffer of the preset.
- The *HYPER* menu plays the edit buffer of the hyperpreset, the *MIDIMAP* menu that of the midimap.

The global parameter 326, *Compare Mode*, adds a second condition. When it is On, a SysEx write is audible only
while the matching menu is displayed. The manual recommends *Off* for an external editor. A host that writes
parameters and hears nothing reads them back correctly: the write succeeded, the unit is simply not playing the
edit buffer.

== Saving the edit buffer

The `SAVE` command, *Write Buffer*, stores the edit buffer in a slot. It is the SysEx equivalent of the *SAVE TO*
screen of each menu:

#nonum[
  ```text
  F0 18 0C dd 22 bt dn F7
  ```
]

- `bt` is the type: `0` preset, `1` stack or hyperpreset, `2` midimap.
- `dn` is the destination slot, from `0` to the maximum of the type.

The write is ignored when the destination is a ROM slot or a protected card. A RAM slot accepts it.

#caveat[
  *Save the RAM first.* A bank or a parameter session that goes wrong overwrites the presets of the unit, and the
  factory content is then only recoverable from a SysEx file. Dump the RAM with the `QPRESET` request before any
  session, and keep that file outside the machine.
]

== The scratch numbers

The edit buffer is attached to a slot number, which the global settings report:

- Parameter 321, *Scratch Preset*, is the preset number the edit buffer belongs to.
- Parameter 322, *Scratch Stack*, is the hyperpreset number.

An editor reads them after a program change to know which preset it is editing. They also change when the front
panel selects another preset, which discards the edit buffer of the previous one.
