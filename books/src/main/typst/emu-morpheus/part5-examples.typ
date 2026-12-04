#import "../common/settings.typ": *
#import "lib.typ": *

#part("Examples")

#chapter("Common operations", l: "chap-examples")

This chapter collects the messages of the common operations. Every example uses device ID `00`, the factory setting,
and the product ID `0C`. A message from the Morpheus and the same message from the UltraProteus differ only by the waveform
words of a preset and by the checksum.

== Read a preset

The request takes the index of the preset on 2 words. `00 00` is the first RAM preset, `00 01` the first ROM preset.

#kfigure(
  ptable(
    columns: (auto, 1fr, auto),
    head([*Operation*], [*Message*], [*Index*]),
    [RAM preset 0], [`F0 18 0C 00 00 00 00 F7`], [`0`],
    [RAM preset 127], [`F0 18 0C 00 00 7F 00 F7`], [`127`],
    [ROM preset 0], [`F0 18 0C 00 00 00 01 F7`], [`128`],
    [Card preset 0], [`F0 18 0C 00 00 00 02 F7`], [`256`],
    [Whole ROM bank], [`F0 18 0C 00 00 01 08 F7`], [`0x0400 + 1`],
  ),
  caption: [Requests for presets],
) <tab-example-requests>

The answer of the first request, on an UltraProteus whose RAM slot 0 holds *Stereo Piano*:

#nonum[
  ```text
  F0 18 0C 00 01 01 00 00  53 00 74 00 65 00 72 00 65 00 6F 00
                           20 00 50 00 69 00 61 00 6E 00 6F 00 …
                           00 00 06 F7
  ```
]

The header is `F0 18 0C 00 01 01 00 00`: the `PRESET` message, version `01`, index `0`. The 24 bytes after it are the name,
1 character per word, then 554 more bytes of words, the checksum `06` and `F7`.

== Read and write 1 parameter

The parameter path addresses the edit buffer, not the stored preset (#cref(<chap-editing>)). The first character
of the name is on address 8192, the primary Morph on 8431 and the primary filter type on 8428.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Operation*], [*Message*], [*Meaning*]),
    [Read name char 0], [`F0 18 0C 00 02 00 40 F7`], [Address 8192],
    [Answer], [`F0 18 0C 00 03 00 40 53 00 F7`], [Character `S`, code `0x53`],
    [Set Morph to 64], [`F0 18 0C 00 03 6F 41 40 00 F7`], [Address 8431],
    [Set filter to 213], [`F0 18 0C 00 03 6C 41 55 01 F7`], [Address 8428],
    [Set low key to 36], [`F0 18 0C 00 03 0C 40 24 00 F7`], [Address 8204],
  ),
  caption: [Reads and writes on the parameter path],
) <tab-example-params>

The address of the low key is 8192 + 12 = 8204, which gives `pl = 0x0C` and `pm = 0x40`; the value 36 is `0x24`,
then `00`. A value above 127 sets the high byte: filter 213 is `0x55` then `01`.

== Save the edit buffer

The `SAVE` command writes the edit buffer to a slot. `bt` selects the object and `dn` the slot:

#kfigure(
  ptable(
    columns: (auto, 1fr, 1fr),
    head([*Object*], [*Message*], [*Effect*]),
    [Preset], [`F0 18 0C 00 22 00 7F F7`], [Save the preset buffer in RAM slot 127],
    [Hyperpreset], [`F0 18 0C 00 22 01 00 F7`], [Save the stack buffer in hyperpreset 0],
    [Midimap], [`F0 18 0C 00 22 02 00 F7`], [Save the midimap buffer in midimap 0],
  ),
  caption: [Saving the edit buffer],
) <tab-example-save>

== Read the other objects

#kfigure(
  ptable(
    columns: (auto, 1fr, 1fr),
    head([*Operation*], [*Request*], [*Answer*]),
    [Hyperpreset 0], [`F0 18 0C 00 44 00 00 F7`], [484 bytes, `HYPER`],
    [Midimap 0], [`F0 18 0C 00 46 00 00 F7`], [730 bytes, `MIDIMAP`],
    [Program map 0], [`F0 18 0C 00 06 00 F7`], [263 bytes, `PMAP`],
    [Tuning table], [`F0 18 0C 00 04 00 F7`], [263 bytes, `TUNE`],
    [Master settings], [`F0 18 0C 00 08 F7`], [2 `PARAM` messages],
    [Waveform list], [`F0 18 0C 00 0E F7`], [470 entries on the UltraProteus],
    [Filter list], [`F0 18 0C 00 56 F7`], [289 entries on the UltraProteus],
    [Preset list], [`F0 18 0C 00 12 F7`], [Names, `PLIST`],
    [Version], [`F0 18 0C 00 0A F7`], [`0B 02` then 3 revision bytes],
    [Configuration], [`F0 18 0C 00 0C F7`], [24 bytes, `CONFIG`],
  ),
  caption: [Requests for the other objects],
) <tab-example-objects>

The whole-bank requests are the long ones. A host that reads a bank reads until it has 128 messages of the expected
size, with a pause between them, rather than waiting for a single `F7`.

== Send a converted preset

A converted preset is a normal `PRESET` message: change words 208 and 243, recompute the checksum, send the message with
the index of the destination slot. The unit replaces the stored preset of that slot. To audition without writing,
send the same 278 words as 278 `PARAM` messages on addresses 8192 to 8469; the edit buffer then holds the preset, and
the *PRESET* menu plays it.
