#import "../common/settings.typ": *
#import "lib.typ": *

#part("Examples")

#chapter("Common operations", l: "chap-examples")

This chapter collects the messages of the common operations. Every example uses device ID `00`, the factory setting,
and the product ID `0C`. A message from the Morpheus and the same message from the UltraProteus differ only by the waveform
words of a preset and by the checksum.

== Read a preset

`QPRESET` asks for 1 preset. The 2 bytes after the command are its index, and the unit answers with a `PRESET` message:

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("dd", l_blue), ("00", l_orange),
      ("ll", l_purple), ("mm", l_purple), ("F7", l_gray)),
  ),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command]), (l_purple, [index]),
  ),
  caption: [The preset request],
)

Only the index changes from one request to the next:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Preset*], [*`ll mm`*], [*Index*]),
    [RAM preset 0], [`00 00`], [`0`],
    [RAM preset 127], [`7F 00`], [`127`],
    [ROM preset 0], [`00 01`], [`128`],
    [Card preset 0], [`00 02`], [`256`],
    [Whole ROM bank], [`01 08`], [`0x0400 + 1`],
  ),
  caption: [The index of each preset],
) <tab-example-requests>

The answer of the first request, on an UltraProteus whose RAM slot 0 holds *Stereo Piano*:

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("00", l_blue), ("01", l_orange),
      ("01", l_payload), ("00", l_payload), ("00", l_payload), ("53", l_purple), ("00", l_purple),
      ("74", l_purple), ("00", l_purple), ("65", l_purple), ("00", l_purple), ("…", l_purple),
      ("06", l_orange), ("F7", l_gray)),
  ),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command and checksum]),
    (l_payload, [version and index]), (l_purple, [name, 1 character per word, then the body]),
  ),
  caption: [The Stereo Piano preset of the RAM bank],
)

The header is `F0 18 0C 00 01 01 00 00`: the `PRESET` message, version `01`, index `0`. The 24 bytes after it are the name,
1 character per word, then 554 more bytes of words, the checksum `06` and `F7`.

== Read and write 1 parameter

The messages are the 2 of #cref(<chap-editing>), @fig-edit-param, recalled here: `QPARAM` to read and `PARAM` to write, with
the address on `pl pm` and the value on `vl vm`.

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("dd", l_blue), ("02", l_orange),
      ("pl", l_purple), ("pm", l_purple), ("F7", l_gray)),
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("dd", l_blue), ("03", l_orange),
      ("pl", l_purple), ("pm", l_purple), ("vl", l_payload), ("vm", l_payload), ("F7", l_gray)),
  ),
  labels: ([QPARAM], [PARAM]),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command]),
    (l_purple, [address]), (l_payload, [value]),
  ),
  caption: [The 2 parameter messages],
)

Only those 4 bytes change:

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Operation*], [*`pl pm`*], [*`vl vm`*], [*Meaning*]),
    [Read name char 0], [`00 40`], [—], [Address 8192],
    [Read name char 0, answer], [`00 40`], [`53 00`], [Character `S`, code `0x53`],
    [Set Morph to 64], [`6F 41`], [`40 00`], [Address 8431],
    [Set filter to 213], [`6C 41`], [`55 01`], [Address 8428],
    [Set low key to 36], [`0C 40`], [`24 00`], [Address 8204],
  ),
  caption: [The address and the value of each operation],
) <tab-example-params>

The address of the low key is 8192 + 12 = 8204, which gives `pl = 0x0C` and `pm = 0x40`; the value 36 is `0x24`,
then `00`. A value above 127 sets the high byte: filter 213 is `0x55` then `01`.

== Save the edit buffer

`SAVE` is the message of #cref(<chap-editing>), @fig-edit-save, recalled here. `bt` selects the object and `dn` the slot:

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("dd", l_blue), ("22", l_orange),
      ("bt", l_payload), ("dn", l_payload), ("F7", l_gray)),
  ),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command]),
    (l_payload, [buffer and slot]),
  ),
  caption: [Saving the edit buffer],
)

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Object*], [*`bt`*], [*`dn`*], [*Effect*]),
    [Preset], [`00`], [`7F`], [Save the preset buffer in RAM slot 127],
    [Hyperpreset], [`01`], [`00`], [Save the stack buffer in hyperpreset 0],
    [Midimap], [`02`], [`00`], [Save the midimap buffer in midimap 0],
  ),
  caption: [The buffer and the slot of each save],
) <tab-example-save>

== Read the other objects

Each object has its own command, and the arguments follow it:

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("dd", l_blue), ("cc", l_orange),
      ("arg…", l_purple), ("F7", l_gray)),
  ),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command]),
    (l_purple, [arguments, none to 2 bytes]),
  ),
  caption: [The request of an object],
)

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Object*], [*Command*], [*Arguments*], [*Answer*]),
    [Hyperpreset 0], [`44`], [`00 00`], [484 bytes, `HYPER`],
    [Midimap 0], [`46`], [`00 00`], [730 bytes, `MIDIMAP`],
    [Program map 0], [`06`], [`00`], [263 bytes, `PMAP`],
    [Tuning table], [`04`], [`00`], [263 bytes, `TUNE`],
    [Master settings], [`08`], [none], [2 `PARAM` messages],
    [Waveform list], [`0E`], [none], [470 entries on the UltraProteus],
    [Filter list], [`56`], [none], [289 entries on the UltraProteus],
    [Preset list], [`12`], [none], [Names, `PLIST`],
    [Version], [`0A`], [none], [`0B 02` then 3 revision bytes],
    [Configuration], [`0C`], [none], [24 bytes, `CONFIG`],
  ),
  caption: [The command and the arguments of each object],
) <tab-example-objects>

The whole-bank requests are the long ones. A host that reads a bank reads until it has 128 messages of the expected
size, with a pause between them, rather than waiting for a single `F7`.

== Send a converted preset

A converted preset is a normal `PRESET` message: change words 208 and 243, recompute the checksum, send the message with
the index of the destination slot. The unit replaces the stored preset of that slot. To audition without writing,
send the same 278 words as 278 `PARAM` messages on addresses 8192 to 8469; the edit buffer then holds the preset, and
the *PRESET* menu plays it.
