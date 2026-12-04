#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Track Parameters", l: "chap-tracks")

The Track Parameters are the multitimbral setup used from OS 2.00. The message holds 287 logical bytes: 12
tracks of 22 bytes, 12 status bytes and 11 effect bytes.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offsets*], [*Size*], [*Content*]),
    [`0` to `263`], [264], [12 tracks of 22 bytes],
    [`264` to `275`], [12], [Status of the tracks],
    [`276` to `283`], [8], [Effect parameters 1 to 8],
    [`284`], [1], [FX1 mix],
    [`285`], [1], [FX2 mix],
    [`286`], [1], [Effect select],
  ),
  caption: [The blocks of a Track Parameters message],
) <tab-tracks-blocks>

== A track

Each track is 22 bytes long. The offsets below are relative to the first byte of the track.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*]),
    [`0`], [4], [Program number and 24-bit pointer, `NPPP`],
    [`4`], [2], [Timbre],
    [`6`], [2], [Release],
    [`8`], [2], [Mix],
    [`10`], [1], [Effect Routing override],
    [`11`], [1], [Unused, left at `0`],
    [`12`], [1], [Patch Select override],
    [`13`], [1], [Sustain enable],
    [`14`], [1], [MIDI channel],
    [`15`], [1], [MIDI program],
    [`16`], [1], [MIDI pressure type],
    [`17`], [1], [MIDI status],
    [`18`], [1], [Key Zone low],
    [`19`], [1], [Transpose],
    [`20`], [1], [Key Zone high],
    [`21`], [1], [Pan],
  ),
  caption: [The fields of a Track Parameters track],
) <tab-tracks-track>

The 4 bytes of the program pointer hold the program number `N` and a 24-bit pointer `P`, as in the Multi-Set.
The unit rebuilds the pointer from the program number when it receives the message; only `N` is significant
for a host.

The decoded bytes of a Track Parameters message are not mirrored.

== The 287 bytes

The 12 tracks take 264 bytes. The 12 status bytes and the 11 effect bytes bring the total to 287. The encoding
doubles the 287 bytes and adds 7 bytes of framing, which gives 581 bytes on the wire.

The manual gives 294 bytes for this message, which corresponds to 595 bytes on the wire. The 287-byte structure
is the one the unit answers and accepts, so a host that follows the manual length sends 14 bytes too many.

#caveat[
  *Count the Track Parameters on 287 bytes.* A message built on the manual length carries 7 extra logical
  bytes after the effect select. The unit reads them as part of the next message, and the effect of the setup
  may be lost. Use the table above, then check the total of 581 bytes.
]

== The difference with the Multi-Set

The Multi-Set of #cref(<chap-multiset>) carries 50 bytes per track; the Track Parameters carry 22. The shorter
form keeps the program, the timbre, the release, the mix, the effect routing, the MIDI settings and the key
zone. The live controller states and the key down list of the Multi-Set have no field in the Track Parameters.

The 2 messages describe the same 12 tracks. A unit before OS 2.00 sends the Multi-Set, a unit from OS 2.00
sends the Track Parameters, and a recent unit still accepts a Multi-Set on reception.
