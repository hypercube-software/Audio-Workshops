#import "../common/settings.typ": *
#import "lib.typ": *

#part("Banks, midimaps and settings")

#chapter("Banks and program change", l: "chap-banks")

The 2 machines organise their memory in 5 *banks* of 128 slots. A bank is selected with 2 controller messages,
then a program change picks the slot. The SysEx requests use their own numbering, which follows the same banks.

== The 5 banks

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Bank*], [*`CC32`*], [*Programs*], [*Content*]),
    [`0`], [`0`], [`0` to `127`], [RAM presets],
    [`1`], [`1`], [`128` to `255`], [ROM presets],
    [`2`], [`2`], [`256` to `383`], [RAM hyperpresets],
    [`3`], [`3`], [`384` to `511`], [Card presets],
    [`4`], [`4`], [`512` to `639`], [Card hyperpresets],
  ),
  caption: [The 5 banks],
) <tab-banks>

The selection is:

#nonum[
  ```text
  Bn 00 00  20 bb  Cn pp
  ```
]

`CC0` is 0, `CC32` carries the bank number `bb`, and the program change `pp` carries the slot inside the bank. Each
channel of the midimap also has a *default bank*, which lets a channel reach its bank with a program change alone.

A card bank answers only when a card is inserted. Without a card, the unit ignores the requests of banks 3 and 4
and no answer arrives. A host waits for a timeout instead of an error message.

== Program numbers and SysEx indices

A program change and a SysEx request use 2 different numbering schemes. The program change selects a *bank* and a
*slot*; the SysEx request selects an *object* in a flat numbering:

- Presets: `0` to `127` RAM, `128` to `255` ROM, `256` to `383` card.
- Hyperpresets: `0` to `127` RAM, `128` to `255` card.

The conversion from a program number to a SysEx index is therefore:

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Bank*], [*Program*], [*Object*], [*SysEx index*]),
    [`0`], [`0` to `127`], [RAM preset], [Program],
    [`1`], [`128` to `255`], [ROM preset], [Program],
    [`2`], [`256` to `383`], [RAM hyperpreset], [Program - 256],
    [`3`], [`384` to `511`], [Card preset], [Program - 128],
    [`4`], [`512` to `639`], [Card hyperpreset], [Program - 384],
  ),
  caption: [From a program number to a SysEx index],
) <tab-program-index>

For the presets of banks 0 and 1, the program number and the index are the same. For a hyperpreset, the index
restarts at 0, and for a card preset it starts at 256.

== The whole-bank request

The `QPRESET`, `QHYPER` and `QMIDIMAP` requests accept a bank index on top of the slot index:

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Name*], [*Index*], [*Scope*], [*Answer*]),
    [`QPRESET`], [`0x0400 + n`], [128 presets], [128 messages of `PRESET`],
    [`QHYPER`], [`0x0400 + n`], [128 hyperpresets], [128 messages of `HYPER`],
    [`QMIDIMAP`], [`0x0400 + n`], [16 midimaps], [16 messages of `MIDIMAP`],
  ),
  caption: [The whole-bank requests],
) <tab-bank-request>

A host that asks for `F0 18 0C 00 00 01 08 F7` receives the 128 ROM presets, one message after another, with a pause
of about 100 ms recommended between them.

== The program change map

Four *program change maps* can rewrite the program numbers on reception. A map holds 128 entries, each one giving
the preset number a program change selects. The map acts only on bank 0 and only when it is on.

For a crawl, an editor or a conversion, keep the maps *Off*. A map that rewrites the program numbers makes the
correspondence between a slot and its program change differ from the table above, and a host that lists the
presets by program change then records the wrong names.

#caveat[
  The `QPRESET` command of the manual gives the card presets as indices 256 to 319 in its text, while the program table
  gives programs 384 to 511. The SysEx index of a card preset is `256 + slot`, which is the convention of the
  period dumps. The 2 forms describe the same slot; only the index written in the message matters.
]
