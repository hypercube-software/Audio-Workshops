#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("PMEM block", l: "chap-pmem")

PMEM is a performance's stored form: 24 internal performances and 8 initial performances of 76
bytes each, i.e. 2442 bytes with the header's 10 characters. The memory block travels with format `7E`
and the header `LM  8976PM`.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, none, 0x990),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[13 0A],
      bytes(10, fill: l_red)[#"LM  8976PM"],
      bytes(48, fill: l_payload)[… 2432 bytes …],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
      bytes(14)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [memory block format with an ASCII header]),
    (l_green, [size 2442, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [32 performances of 76 bytes]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The PMEM bulk],
)

The message is 2450 bytes.

The 76 bytes of a performance split in 2 parts:

#figure(
  grid(
    columns: (64fr, 12fr),
    stroke: 0.5pt,
    fill: (_, _) => l_payload,
    inset: 6pt,
    align: center + horizon,
    [instruments], [common],
  ),
  caption: [The 76 bytes of a performance],
)

== The instrument block

A performance is 8 instrument blocks of 8 bytes, then 12 common bytes. The instrument blocks start at
the offsets *0*, *8*, *16*, *24*, *32*, *40*, *48* and *56*.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Field*], [*Bits*], [*Range*]),
    [`+0`], [Output Assign], [6–5], [0–3],
    [`+0`], [Voice Number MSB], [4], [0–1],
    [`+0`], [Maximum Notes], [3–0], [0–8],
    [`+1`], [Voice Number], [6–0], [0–127],
    [`+2`], [LFO Select], [6–5], [0–3],
    [`+2`], [Receive Channel], [4–0], [0–16],
    [`+3`], [Low Note Limit], [6–0], [0–127],
    [`+4`], [High Note Limit], [6–0], [0–127],
    [`+5`], [Detune], [3–0], [0–14, centre 7],
    [`+6`], [Micro Tune Enable], [6], [0–1],
    [`+6`], [Note Shift], [5–0], [0–48, centre 24],
    [`+7`], [Volume], [6–0], [0–99],
  ),
  caption: [The 8 bytes of an instrument],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(2, fill: l_green)[OUT],
      bits(1, fill: l_blue)[MSB],
      bits(4, fill: l_orange)[NOTES],
    ),
    (l_gray, [fixed 0]),
    (l_green, [Output Assign]),
    (l_blue, [Voice Number MSB]),
    (l_orange, [Maximum Notes]),
  ))),
  caption: [The output assign, voice number and notes fields],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(2, fill: l_green)[LFO],
      bits(5, fill: l_blue)[RCV CH],
    ),
    (l_gray, [fixed 0]),
    (l_green, [LFO Select]),
    (l_blue, [Receive Channel]),
  ))),
  caption: [The LFO select and receive channel fields],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(4, fill: l_gray)[0],
      bits(4, fill: l_green)[DETUNE],
    ),
    (l_gray, [fixed 0]),
    (l_green, [Detune]),
  ))),
  caption: [The detune field],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(1, fill: l_green)[MT],
      bits(6, fill: l_blue)[NOTE SHIFT],
    ),
    (l_gray, [fixed 0]),
    (l_green, [Micro Tune Enable]),
    (l_blue, [Note Shift]),
  ))),
  caption: [The micro tune and note shift fields],
)

The complete voice number is `MSB << 7 | Voice Number`. The output assignment uses the same codes as
the PCED block: 0 off, 1 output I, 2 output II, 3 both.

== The common bytes

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Field*], [*Bits*], [*Range*]),
    [64], [Micro Tune Table `MTBL`], [3–0], [0–12],
    [65], [Key `KEY`], [6–3], [0–11],
    [65], [Effect Select `EFSEL`], [2–1], [0–3],
    [65], [Assign Mode `ASMODE`], [0], [0–1],
    [66–75], [Performance Name, characters 1–10], [6–0], [32–127, ASCII],
  ),
  caption: [The common bytes of a performance],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(4, fill: l_gray)[0],
      bits(4, fill: l_green)[MTBL],
    ),
    (l_gray, [fixed 0]),
    (l_green, [Micro Tune Table]),
  ))),
  caption: [The micro tune table field],
)

#figure(
  align(center, block(width: 60%, frame(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(4, fill: l_green)[KEY],
      bits(2, fill: l_blue)[EFSEL],
      bits(1, fill: l_orange)[ASMODE],
    ),
    (l_gray, [fixed 0]),
    (l_green, [Key]),
    (l_blue, [Effect Select]),
    (l_orange, [Assign Mode]),
  ))),
  caption: [The key, effect select and assign mode fields],
)

== The stored performance

The 76-byte stored form differs from the 110-byte PCED form: PCED carries 1 byte per parameter,
PMEM packs the fields and drops the parameters that the instrument derives. A tool that edits a
performance converts between the 2 forms.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Memory block*], [*Size*], [*Use*]),
    [PCED], [110 bytes], [The performance edit buffer, 1 byte per parameter],
    [PMEM], [76 bytes], [The 32 performances, bit fields],
  ),
  caption: [The 2 performance formats],
)


The 8 initial performances are read-only. A write to their 76-byte slot in the PMEM bulk is ignored;
the 24 internal performances accept a write when `MLOCK` is 0.
