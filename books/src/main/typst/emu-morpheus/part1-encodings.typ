#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Value encodings", l: "chap-encodings")

Every parameter of a preset, a hyperpreset or a midimap is a *signed 14-bit word* carried on 2 MIDI bytes. The 4
fixed header bytes, the command and the object index are ordinary bytes; everything after them is a sequence of
words.

== The 14-bit word

A word travels *LSB first*: the low 7 bits in 1 byte, then the high 7 bits in the next byte. Both bytes stay below
`80`, which is what SysEx requires.

#figure(
  frame(
    block(width: 34%, bytefield(
      bpr: 16,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01],
      ),
      bytes(1, fill: l_blue)[lsb],
      bytes(1, fill: l_orange)[msb],
    )),
    (l_blue, [bits 0 to 6]),
    (l_orange, [bits 7 to 13]),
  ),
  caption: [A 14-bit word on 2 MIDI bytes],
) <fig-word>

The 2 formulas are:

#nonum[
  ```text
  lsb = value mod 128
  msb = (value div 128) mod 128

  raw   = msb * 128 + lsb
  value = raw - 16384   if raw >= 8192
          raw           otherwise
  ```
]

The `mod 128` of the second line is what keeps the most significant bit out of the byte: 14 bits need 2 bytes of
7 bits, so bits 0 to 6 go to the first byte and bits 7 to 13 to the second.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Value*], [*`lsb`*], [*`msb`*]),
    [`0`], [`00`], [`00`],
    [`1`], [`01`], [`00`],
    [`127`], [`7F`], [`00`],
    [`128`], [`00`], [`01`],
    [`8191`], [`7F`], [`3F`],
    [`-1`], [`7F`], [`7F`],
    [`-127`], [`01`], [`7F`],
    [`-8192`], [`00`], [`40`],
  ),
  caption: [Examples of the word encoding],
)

A negative value is stored in two's complement on 14 bits: `-1` is `16383`, which gives `7F 7F`, and `-8192` is
`8192`, which gives `00 40`. The tables of Part II give the sign of each field; the encoding is the same
everywhere.

== Names

A name is a run of 12 words, 1 character per word. The character code sits in the low 7 bits and the high 7 bits
are `0`, so 1 character takes 2 bytes of the message:

#figure(
  frame(
    bytefield(
      bpr: 48,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 16, [02], 32, [04],
      ),
      bytes(1, fill: l_blue)[53],
      bytes(1, fill: l_payload)[00],
      bytes(1, fill: l_blue)[74],
      bytes(1, fill: l_payload)[00],
      bytes(1, fill: l_blue)[65],
      bytes(1, fill: l_payload)[00],
    ),
    (l_blue, [ASCII character]),
    (l_payload, [zero, the high bits of the word]),
  ),
  caption: [The first 3 characters of the name `Ste…`],
) <fig-name>

A name of 12 characters fills all 12 words, with no terminator. A shorter name is padded with spaces, code
`0x20`, so the 12 words are always present. #cref(<chap-layout>) gives the offsets of the name in each object.

This name encoding is the reason a generic `STRING` reader fails on these machines: the 12 characters are not contiguous.
A tool reads 1 byte every 2 bytes, starting at the first word, and stops at the first `00`.

== The checksum

The checksum of a preset, a hyperpreset or a midimap is the sum of the data bytes modulo 128. The *data bytes* are
all the bytes that follow the 8-byte header and precede the checksum itself.

#figure(
  frame(
    table(
      columns: (1fr,) * 8,
      stroke: 0.5pt,
      align: center + horizon,
      table.cell(fill: l_gray)[F0],
      table.cell(fill: l_gray)[18],
      table.cell(fill: l_gray)[0C],
      table.cell(fill: l_gray)[dd],
      table.cell(fill: l_gray)[01],
      table.cell(fill: l_gray)[vv],
      table.cell(fill: l_gray)[ll],
      table.cell(fill: l_gray)[mm],
      table.cell(colspan: 6, fill: l_payload)[278 words…],
      table.cell(fill: l_orange)[cs],
      table.cell(fill: l_gray)[F7],
    ),
    (l_gray, [header, not summed]),
    (l_payload, [data, summed]),
    (l_orange, [checksum]),
  ),
  caption: [The range of the checksum],
  kind: image,
) <fig-checksum>

#nonum[
  ```text
  cs = 0
  for i = 8 to len - 2:  cs = (cs + msg[i]) & 0x7F
  assert msg[len - 2] == cs
  ```
]

The checksum starts at the first data byte, so the version byte and the object index stay outside the sum. A
preset re-addressed to another slot keeps its 278 words and changes only `ll mm`, which leaves its checksum
valid.

Three messages carry no checksum: `PARAM`, `TUNE` and `PMAP`. They are short or fixed, and the unit reads them without a trailing sum.

== No decoding key

Some manufacturers pack an 8-bit memory image into 7-bit bytes, 8 bytes of MIDI for 7 bytes of memory, and the
host unpacks it with a *decoding key*, a permutation of the 56 bits. The 2 E-mu machines use no such packing.

The reason is visible in the size of a preset:

- The 278 words are 556 bytes of data, and `566 = 8 + 556 + 1 + 1`, which accounts for the header, the checksum
  and `F7` with nothing left over.
- A packed image of 556 bytes would need 635 bytes on the wire, and the message would not end on a word boundary.
- The value ranges need the 14 bits: a Function Generator segment time reaches 4095, which no 8-bit cell holds.
- The name follows the same rule: it is the first 12 words of the preset, each one holding 1 ASCII code.

A decoding key would give at best 4 contiguous characters per block of 8 bytes, then 3 padding bytes, and the
pattern would repeat every 7 bytes. No permutation of the bits makes the 12 characters contiguous.

== The sizes

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Object*], [*Name*], [*Words*], [*Message*], [*Checksum*]),
    [Preset], [`QPRESET` / `PRESET`], [`278`], [`566`], [1 byte after the 556 data bytes],
    [Hyperpreset], [`QHYPER` / `HYPER`], [`237`], [`484`], [1 byte after the 474 data bytes],
    [Midimap], [`QMIDIMAP` / `MIDIMAP`], [`360`], [`730`], [1 byte after the 720 data bytes],
    [Program map], [`QPMAP` / `PMAP`], [`128`], [`263`], [None],
    [Tuning table], [`QTUNE` / `TUNE`], [`128`], [`263`], [None],
  ),
  caption: [The message of each object],
) <tab-sizes>

The *version* byte `vv` is `01` for a preset and a hyperpreset, and the object index follows it. The `TUNE` and `PMAP` answers begin with their 1-byte argument and end directly with `F7`.

The list answers (`WLIST`, `PLIST`, `HLIST`, `MLIST`, `ELIST`, `FLIST`) announce their length inside the message, so their size varies
with the number of entries: a host reads until `F7` instead of expecting a fixed length.
