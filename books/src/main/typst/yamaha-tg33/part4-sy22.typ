#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("SY22 voice compatibility", l: "chap-sy22")

The TG-33 accepts the voice blocks of the SY22 and of the SY35 and converts them to its native
layout. The 2 formats share the Yamaha manufacturer ID and the bulk command; their identifiers begin
with #ident("PK  2203") instead of #ident("LM  0012").

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*BULKDMP*], [*Content*], [*Data (N bytes)*], [*Payload size (10 + N)*], [*Content of the message*]),
    [#ident("PK  2203AE")], [1 voice], [574 bytes], [584, sent as `04 48`], [1 voice, expanded to the native layout],
    [#ident("PK  2203VM")], [4 voices per group], [2296 bytes], [2306, sent as `12 02`], [16 groups of 4 voices, then a
      multi block],
  ),
  caption: [The 2 SY22 dumps],
)

== The single voice

A `BULKDMP` #ident("PK  2203AE") carries 1 SY22 voice of 574 bytes in a message of 602 bytes. The instrument converts
it to the native voice, which the `QBULKDMP` #ident("LM  0012VE") reads back.

#figure(
  frame(
    bytefield(
      bpr: 176,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12], 152, [13], 160, [14], 168, [15],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[04 48],
      bytes(10, fill: l_yellow)[#ident("PK  2203AE")],
      bytes(4, fill: l_payload)[574 bytes…],
      bytes(1, fill: l_purple)[ck],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 43 Yamaha, F7]),
    (l_blue, [device number]),
    (l_orange, [bulk command]),
    (l_green, [payload size]),
    (l_yellow, [identifier]),
    (l_payload, [SY22 data]),
    (l_purple, [checksum]),
  ),
  caption: [A #ident("PK  2203AE") voice],
)

== The 64-voice block

A `BULKDMP` #ident("PK  2203VM") is 1 single SysEx message of 38 306 bytes: 16 groups of 4 voices, then a block of
1504 bytes of SY22 multi data.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Part*], [*Payload size (10 + N)*], [*Size*], [*Content*]),
    [Header], [—], [4], [`F0 43 0n 7E`],
    [First group], [`12 02` = 2306], [2309], [Identifier #ident("PK  2203VM"), 2296 bytes, checksum],
    [15 groups], [`11 78` = 2296], [34 485], [2296 bytes and 1 checksum each],
    [Multi], [`0B 60` = 1504], [1507], [1504 bytes and 1 checksum, read and ignored],
    [End], [—], [1], [`F7`],
  ),
  caption: [The framing of a `BULKDMP` #ident("PK  2203VM")],
)

The payload size of the first group counts the 10 identifier bytes; the payload sizes of the 15
following groups cover their 2296 data bytes. The multi block carries no identifier. The total of 38 306 bytes
leaves no trailing byte: `F7` follows the checksum of the multi block.

The TG-33 reads the multi block to keep the message aligned and discards its content. A converted
multi has no effect on the user multis.

== The conversion

The SY22 voice is 574 bytes where the native voice is 587. The difference comes from the positions
absent from the SY22 stream:

- The range `002`–`00B`, which the conversion jumps over.
- 4 pairs of destination positions that the conversion skips.

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*Position*], [*Processing*]),
    [`000`], [2 bytes read, without a write],
    [`001`], [1 byte read, written to `001`, then jump to `00C`; the effect type keeps its low 4
      bits],
    [`014`], [2 bytes read: the first, bit 0, goes to `000`; the second to `014`],
    [`02E`, `052`, `068`, `08C`], [No data read; 2 destination positions skipped],
    [`002`], [Absent from the SY22 stream; set to `40`, the centre of the effect balance],
    [`006`], [Absent from the SY22 stream; set to `7F`],
    [`022`, `038`, `05C`, `072`], [EG type and pan: the SY22 byte stores `4 − pan`, the native
      image stores `pan`, so the value is replaced by `4 − pan`],
    [`03D`, `049`], [Rate scaling: the low nibble is masked to 3 bits, 0–7],
    [Others], [1 or 2 bytes according to the pack positions of the native voice],
  ),
  caption: [The positions of the conversion],
)

After the loop the conversion reads 3 trailing bytes. The absent ranges and the trailing bytes give a
stream of 574 bytes where the native voice has 587.

=== The last vector step

The 2 paths differ on the last vector step.

- *#ident("PK  2203AE")*: the conversion forces the last LEVEL and DETUNE steps to `01 7F`, a time of 255 and the
  `End` marker.
- *#ident("PK  2203VM")*: the conversion copies the bytes of the stream, so a `BULKDMP` #ident("PK  2203VM") built from 64
  TG-33 voices reads back 64 voices identical to the source.

#caveat[
  The #ident("PK  2203AE") conversion sets the last vector step to `End`, while the #ident("PK  2203VM") path keeps the value of the
  stream. A voice that depends on the step 50 of its trajectory takes its final position from the
  path that carried it.
]

The conversion reproduces the native payload byte for byte: an SY22 voice sent to the instrument and
read back as a `BULKDMP` #ident("LM  0012VE") gives the same voice as the same parameters entered in the native format.
