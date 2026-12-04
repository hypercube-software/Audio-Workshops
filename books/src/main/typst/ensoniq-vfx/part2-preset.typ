#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Preset layout", l: "chap-preset")

A preset is a performance of 3 programs with their volume, key zone, transpose, MIDI status and effect. It
holds 48 logical bytes:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offsets*], [*Size*], [*Content*]),
    [`0` to `10`], [11], [Track 0, the main program],
    [`11` to `21`], [11], [Track 1],
    [`22` to `32`], [11], [Track 2],
    [`33` to `35`], [3], [Status of the tracks, for the layering],
    [`36` to `46`], [11], [Effect of the preset],
    [`47`], [1], [Reserved],
  ),
  caption: [The blocks of a preset],
) <tab-preset-blocks>

== The mirror layout

After the MIDI decoding, the preset bytes are stored in *mirror* order: bit 7 and bit 0 are swapped, bit 6 and
bit 1, and so on. This is a bit reversal, not a complement, so a decoded byte is read with:

#nonum[
  ```text
  mirror(b) = ((b & 0x01) << 7) | ((b & 0x02) << 5) | ((b & 0x04) << 3) |
              ((b & 0x08) << 1) | ((b & 0x10) >> 1) | ((b & 0x20) >> 3) |
              ((b & 0x40) >> 5) | ((b & 0x80) >> 7)
  ```
]

The mirror applies to bytes `0` to `9` of each track and to the 11 bytes of the effect block. Byte `10` of a
track, the number of the internal program, is not mirrored.

The 3 status bytes at offsets `33` to `35` are not documented and are not mirrored. A host preserves them when
it dumps and loads a preset.

*The manual gives no reason for this layout.* It is the way the preset object is stored, and the dump preserves
it.

== A track

After the MIDI decoding and the mirror, a track shows these fields:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Byte*], [*Mask*], [*Fields*]),
    [`0`], [`vvvvvvvc`], [Volume, 7 bits (7 to 1), and bit 0 of the channel],
    [`1`], [`cccssttt`], [Channel, 3 bits (7 to 5); Status, 2 bits (4 to 3); Timbre, 3 bits (2 to 0)],
    [`2`], [`ttttxxxx`], [Timbre, 4 bits (7 to 4); Transpose, 4 bits (3 to 0)],
    [`3`], [`xxxxllll`], [Transpose, 4 bits (7 to 4); Low Key, 4 bits (3 to 0)],
    [`4`], [`lllhhhhh`], [Low Key, 3 bits (7 to 5); High Key, 5 bits (4 to 0)],
    [`5`], [`hhsssppp`], [High Key, 2 bits (7 to 6); Patch Select, 3 bits (5 to 3); MIDI Program, 3 bits (2 to 0)],
    [`6`], [`pppprrll`], [MIDI Program, 4 bits (7 to 4); Pressure Type, 2 bits (3 to 2); Release, 2 bits (1 to 0)],
    [`7`], [`llllllpp`], [Release, 6 bits (7 to 2); Pan, 2 bits (1 to 0)],
    [`8`], [`ppppppee`], [Pan, 6 bits (7 to 2); Effect Routing, 2 bits (1 to 0)],
    [`9`], [`esxxxxxx`], [Effect Routing, 1 bit (7); Sustain, 1 bit (6); 6 reserved bits],
    [`10`], [`iiiiiiii`], [Number of the internal program, `0` to `179`, not mirrored],
  ),
  caption: [The fields of a track],
) <tab-preset-track>

The masks are written from bit 7 on the left to bit 0 on the right, after the mirror. With `b0` to `b9` the
bytes `0` to `9` after the mirror and `b10` the raw byte 10, the fields rebuild as:

#nonum[
  ```text
  channel        = ((b0 & 0x01) << 3) | (b1 >> 5)
  status         = (b1 >> 3) & 0x03
  timbre         = ((b1 & 0x07) << 4) | (b2 >> 4)
  transpose      = ((b2 & 0x0F) << 4) | (b3 >> 4)
  low_key        = ((b3 & 0x0F) << 3) | (b4 >> 5)
  high_key       = ((b4 & 0x1F) << 2) | (b5 >> 6)
  patch_select   = (b5 >> 3) & 0x07
  midi_program   = ((b5 & 0x07) << 4) | (b6 >> 4)
  pressure_type  = (b6 >> 2) & 0x03
  release        = ((b6 & 0x03) << 6) | (b7 >> 2)
  pan            = ((b7 & 0x03) << 6) | (b8 >> 2)
  effect_routing = ((b8 & 0x03) << 1) | (b9 >> 7)
  sustain        = (b9 >> 6) & 0x01
  internal_prog  = b10
  ```
]

A real track has these decoded bytes:

#nonum[
  ```text
  7F 00 00 E0 DD 20 2E C0 7F 02 83
  ```
]

After the MIDI decoding, and after the mirror of bytes `0` to `9`, the track gives (byte `10` read as it is):

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Field*], [*Value*]),
    [Volume], [127],
    [Channel], [0],
    [Status], [0],
    [Timbre], [0],
    [Transpose], [0],
    [Low Key], [61],
    [High Key], [108],
    [Patch Select], [0],
    [MIDI Program], [71],
    [Pressure Type], [1],
    [Release], [0],
    [Pan], [255],
    [Effect Routing], [4],
    [Sustain], [1],
    [Internal program], [131],
  ),
  caption: [The track of the example],
) <tab-track-example>

The value `255` of the Pan means *no override*: the track uses the pan of its program. The dumps of Track
Parameters carry this value.

The *Status*, *Pressure Type* and *Effect Routing* fields are enumerations. The manual does not give their
numeric values.

== The effect block

After the mirror, the 11 bytes of the effect carry the effect select, the 2 mixes and the 8 parameters:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Byte*], [*Mask*], [*Fields*]),
    [`0`], [`EEEEEEEH`], [Effect Select, 7 bits (7 to 1); high bit of FX1 Mix (0)],
    [`1`], [`MMMMMMMm`], [FX1 Mix, 6 bits (7 to 2); 2 high bits of FX2 Mix (1 to 0)],
    [`2`], [`mmmmm111`], [FX2 Mix, 5 bits (7 to 3); Parameter 1, 3 bits (2 to 0)],
    [`3`], [`11111222`], [Parameter 1, 5 bits (7 to 3); Parameter 2, 3 bits (2 to 0)],
    [`4`], [`22222333`], [Parameter 2, 5 bits (7 to 3); Parameter 3, 3 bits (2 to 0)],
    [`5`], [`33333444`], [Parameter 3, 5 bits (7 to 3); Parameter 4, 3 bits (2 to 0)],
    [`6`], [`44444555`], [Parameter 4, 5 bits (7 to 3); Parameter 5, 3 bits (2 to 0)],
    [`7`], [`55555666`], [Parameter 5, 5 bits (7 to 3); Parameter 6, 3 bits (2 to 0)],
    [`8`], [`66666777`], [Parameter 6, 5 bits (7 to 3); Parameter 7, 3 bits (2 to 0)],
    [`9`], [`77777888`], [Parameter 7, 5 bits (7 to 3); Parameter 8, 3 bits (2 to 0)],
    [`10`], [`88888xxx`], [Parameter 8, 5 bits (7 to 3); 3 reserved bits],
  ),
  caption: [The fields of the effect block],
) <tab-preset-effect>

The bits are written from the most significant on the left. The fields rebuild as:

#nonum[
  ```text
  fx1     = ((octet0 & 0x01) << 6) | (octet1 >> 2)
  fx2     = ((octet1 & 0x03) << 5) | (octet2 >> 3)
  param1  = ((octet2 & 0x07) << 5) | (octet3 >> 3)
  param2  = ((octet3 & 0x07) << 5) | (octet4 >> 3)
  ```
]

The same pattern gives parameters 3 to 8. The effect select uses 7 bits and runs from `0` to `21`; each mix
uses 7 bits and each parameter 8 bits.

A real effect block has these decoded bytes, before and after the mirror:

#nonum[
  ```text
  raw     E0 48 00 C0 0A 8A 09 81 09 00 05
  mirror  07 12 00 03 50 51 90 81 90 00 A0
  ```
]

The type is 3, `8-VOICE.CHORUS.1`. FX1 Mix is 68, FX2 Mix is 64, and the 8 parameters are 0, 106, 10, 50,
16, 50, 0 and 20.
