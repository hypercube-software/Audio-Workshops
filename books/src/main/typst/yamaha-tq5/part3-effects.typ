#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Effect block", l: "chap-effects")

The effect block is a universal block of 3 bytes. Its name is `LM  8036EF` and its byte count is
`00 0D`, for a frame of 21 bytes.

#figure(
  frame(
    bytefield(
      bpr: 152,
      bitheader(marker: false, angle: 0deg, numbers: none, ..range(19).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten()),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 0D],
      bytes(10, fill: l_red)[LM  8036EF],
      bytes(1, fill: l_yellow)[3 bytes…],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and channel]),
    (l_orange, [universal bulk]),
    (l_green, [byte count 13, name included]),
    (l_red, [effect name]),
    (l_yellow, [the 3 effect bytes]),
    (l_purple, [checksum, name included]),
  ),
  caption: [The effect bulk],
) <fig-effects>

== The 3 bytes

#kfigure(
  ptable(
    columns: (auto, 1fr, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`0`], [Effect Preset Number], [0-10],
    [`1`], [Effect Time], [0-40],
    [`2`], [Effect Balance], [0-99],
  ),
  caption: [The effect block],
) <tab-effects>

The preset 0 selects no effect; the presets 1 to 10 select an effect program. The protocol carries the
number of the program, not its name: the name belongs to the owner's manual.

The time sets the duration or the rate of the effect, and the balance sets the part of the sound sent to
it. The 3 bytes belong to the sound, not to the voice: a change of voice keeps them.

== The write

The effect has no parameter change. The only way to change it is to write the EFEDS block.

#figure(
  frame(
    bytefield(
      bpr: 168,
      bitheader(marker: false, angle: 0deg, numbers: none, ..range(21).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten()),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 0D],
      bytes(10, fill: l_red)[LM  8036EF],
      bytes(3, fill: l_yellow)[01 14 32],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [bulk on channel 1]),
    (l_orange, [universal bulk]),
    (l_green, [byte count 13]),
    (l_red, [effect name]),
    (l_yellow, [preset 1, time 20, balance 50]),
    (l_purple, [checksum]),
  ),
  caption: [Writing the effect],
) <fig-effects-write>

The frame carries the 3 bytes, then the checksum of the name and the data. The block is replaced when the
checksum is valid.

== The composite request

A request for the name `LM  8036EF` returns a chain of 4 blocks: the effect, ACED2, ACED and VCED. The
effect is therefore read together with the voice it belongs to. A request for `LM  8036S` returns the
effect and the system setup, without the voice.

#cref(<chap-transfers>) gives the frames and the order of the chain.
