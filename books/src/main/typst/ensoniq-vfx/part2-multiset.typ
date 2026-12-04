#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Multi-Set", l: "chap-multiset")

The Multi-Set is the older form of the multitimbral setup. It holds 623 logical bytes: 12 tracks of 50 bytes,
12 status bytes and 11 effect bytes.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offsets*], [*Size*], [*Content*]),
    [`0` to `49`], [50], [Track 1],
    [`50` to `99`], [50], [Track 2],
    [`…`], [`…`], [`…`],
    [`550` to `599`], [50], [Track 12],
    [`600` to `611`], [12], [Status of the tracks],
    [`612` to `619`], [8], [Effect parameters 1 to 8],
    [`620`], [1], [FX1 mix],
    [`621`], [1], [FX2 mix],
    [`622`], [1], [Effect select],
  ),
  caption: [The blocks of a Multi-Set],
) <tab-multiset-blocks>

== A track

Each track is 50 bytes long. The offsets below are relative to the first byte of the track.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*]),
    [`0`], [4], [Program pointer, `NPPP`: number `0` to `179`, pointer on 24 bits],
    [`4`], [4], [Control block of the recording controllers],
    [`8`], [2], [Pitch wheel],
    [`10`], [2], [Modulation wheel],
    [`12`], [2], [Patch Select],
    [`14`], [2], [XCTRL],
    [`16`], [2], [CV pedal],
    [`18`], [2], [Volume],
    [`20`], [2], [Sustain pedal],
    [`22`], [2], [Sostenuto pedal],
    [`24`], [2], [Timbre],
    [`26`], [2], [Release],
    [`28`], [2], [Pressure],
    [`30`], [2], [Mix],
    [`32`], [2], [Mute status],
    [`34`], [2], [Last key],
    [`36`], [2], [Effect Routing override],
    [`38`], [1], [Patch Select override],
    [`39`], [1], [Sustain enable],
    [`40`], [2], [Key down list head],
    [`42`], [1], [MIDI channel],
    [`43`], [1], [MIDI program],
    [`44`], [1], [MIDI pressure type],
    [`45`], [1], [MIDI status],
    [`46`], [1], [Key Zone low],
    [`47`], [1], [Transpose],
    [`48`], [1], [Key Zone high],
    [`49`], [1], [Pan],
  ),
  caption: [The fields of a Multi-Set track],
) <tab-multiset-track>

The 4 bytes of the program pointer hold the program number `N`, from `0` to `179`, and a 24-bit pointer `P`.
The unit rebuilds the pointer from the program number when it receives the message; only `N` is significant
for a host. The odd bytes that the table does not name are left at `0`.

The *control block* at offset `4` records the state of the controllers of the track. It belongs to the live
state of the Multi, and a host that writes a track keeps it.

The decoded bytes of a *Multi-Set* are not mirrored. This is the difference with the *preset* blocks of
#cref(<chap-preset>).

== The status and the effect

The 12 bytes at offsets `600` to `611` hold the status of the 12 tracks. The 8 bytes at `612` to `619` hold
the effect parameters, and the 3 last bytes hold FX1 Mix, FX2 Mix and the effect select.
