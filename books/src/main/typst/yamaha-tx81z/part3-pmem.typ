#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("PMEM block", l: "chap-pmem")

PMEM is the stored form of a performance: 24 internal performances and 8 initial performances of 76
bytes each, i.e. 2442 bytes with the 10 characters of the header. The block travels with format `7E`
and the header `LM  8976PM`.

#figure(
  frame(
    bytefield(
      bpr: 112,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[13 0A],
      bytes(10, fill: l_red)[LM  8976PM],
      bytes(2432, fill: l_payload)[32 × 76 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [block format with an ASCII header]),
    (l_green, [size 2442, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [32 performances of 76 bytes]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The PMEM bulk],
)

The size is 2442 on the wire, written `13 0A`: 10 header bytes and 32 × 76 bytes.

== The instrument block

A performance is 8 instrument blocks of 8 bytes, then 12 common bytes. The instrument blocks start at
the offsets 0, 8, 16, 24, 32, 40, 48 and 56.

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

== The stored performance

The 76-byte stored form differs from the 110-byte PCED form: PCED carries 1 byte per parameter,
PMEM packs the fields and drops the parameters that the instrument derives. A tool that edits a
performance converts between the 2 forms.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Block*], [*Size*], [*Use*]),
    [PCED], [110 bytes], [The performance edit buffer, 1 byte per parameter],
    [PMEM], [76 bytes], [The 32 performances, bit fields],
  ),
  caption: [The 2 performance formats],
)


The 8 initial performances are read-only. A write to their 76-byte slot in the PMEM bulk is ignored;
the 24 internal performances accept a write when `MLOCK` is 0.
