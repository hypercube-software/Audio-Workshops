#import "../common/settings.typ": *
#import "lib.typ": *

#part("Sampling")

#chapter("The sampler", l: "chap-sampling")

The TG-500 plays the samples stored in the wave RAM. CMD_SDS and the `0040SA` block carry a sample
to the instrument.

== CMD_SDS

CMD_SDS is the code of the *Sample Dump Standard*, a specification of MIDI that is independent of
Yamaha.

#caveat[
  CMD_SDS needs the wave RAM. A TG-500 without a SYEMB06 module has no RAM to receive the sample.
]

The sample number travels on 2 bytes, least significant first. The sample numbers go from 0 to 31; a
higher number is clamped to 31.

#frame(
  figure(
    stack(
      dir: ttb,
      spacing: 8pt,
      [Dump Request],
      bytefield(
        bpr: 56,
        bytes(1, fill: l_gray)[F0],
        bytes(1, fill: l_gray)[7E],
        bytes(1, fill: l_blue)[cc],
        bytes(1, fill: l_orange)[03],
        bytes(2, fill: l_purple)[ss ss],
        bytes(1, fill: l_gray)[F7],
      ),
      [ACK],
      bytefield(
        bpr: 48,
        bytes(1, fill: l_gray)[F0],
        bytes(1, fill: l_gray)[7E],
        bytes(1, fill: l_blue)[cc],
        bytes(1, fill: l_orange)[7F],
        bytes(1, fill: l_purple)[pp],
        bytes(1, fill: l_gray)[F7],
      ),
      [NAK],
      bytefield(
        bpr: 48,
        bytes(1, fill: l_gray)[F0],
        bytes(1, fill: l_gray)[7E],
        bytes(1, fill: l_blue)[cc],
        bytes(1, fill: l_orange)[7E],
        bytes(1, fill: l_purple)[pp],
        bytes(1, fill: l_gray)[F7],
      ),
      [Cancel],
      bytefield(
        bpr: 48,
        bytes(1, fill: l_gray)[F0],
        bytes(1, fill: l_gray)[7E],
        bytes(1, fill: l_blue)[cc],
        bytes(1, fill: l_orange)[7D],
        bytes(1, fill: l_purple)[pp],
        bytes(1, fill: l_gray)[F7],
      ),
      [Wait],
      bytefield(
        bpr: 48,
        bytes(1, fill: l_gray)[F0],
        bytes(1, fill: l_gray)[7E],
        bytes(1, fill: l_blue)[cc],
        bytes(1, fill: l_orange)[7C],
        bytes(1, fill: l_purple)[pp],
        bytes(1, fill: l_gray)[F7],
      ),
      [Data Packet],
      bytefield(
        bpr: 64,
        bytes(1, fill: l_gray)[F0],
        bytes(1, fill: l_gray)[7E],
        bytes(1, fill: l_blue)[cc],
        bytes(1, fill: l_orange)[02],
        bytes(1, fill: l_purple)[kk],
        bytes(1, fill: l_yellow)[…],
        bytes(1, fill: l_purple)[ll],
        bytes(1, fill: l_gray)[F7],
      ),
      [Dump Header],
      bytefield(
        bpr: 168,
        bytes(1, fill: l_gray)[F0],
        bytes(1, fill: l_gray)[7E],
        bytes(1, fill: l_blue)[cc],
        bytes(1, fill: l_orange)[01],
        bytes(2, fill: l_purple)[ss ss],
        bytes(1, fill: l_purple)[ee],
        bytes(3, fill: l_purple)[ff ff ff],
        bytes(3, fill: l_purple)[gg gg gg],
        bytes(3, fill: l_purple)[hh hh hh],
        bytes(3, fill: l_purple)[ii ii ii],
        bytes(1, fill: l_purple)[jj],
        bytes(1, fill: l_gray)[F7],
      ),
    ),
    caption: [CMD_SDS messages],
  ),
  (l_gray, [F0, 7E and F7]),
  (l_blue, [channel]),
  (l_orange, [message type]),
  (l_purple, [packet number, sample data and checksum]),
  (l_yellow, [120 data bytes]),
)

Each byte of the header is a MIDI byte: bit 7 is 0, and the 7 low bits carry the data. The sample
number is a 14-bit value on 2 MIDI bytes; the period, length and loop points are 21-bit values on 3
MIDI bytes. The fields send the least significant byte first.

#figure(
  block[
    #set text(size: 8.5pt)
    #grid(
      columns: (auto, auto),
      column-gutter: 1em,
      row-gutter: 0.5em,
      align: (right + horizon, left + horizon),
      [*85*],
      bytefield(
        bpr: 14,
        .."0000000".clusters().map(d => bits(1, fill: l_blue)[#d]),
        .."1010101".clusters().map(d => bits(1, fill: l_purple)[#d]),
      ),
      [*MIDI*],
      bytefield(
        bpr: 16,
        bits(1, fill: l_gray)[0],
        .."1010101".clusters().map(d => bits(1, fill: l_purple)[#d]),
        bits(1, fill: l_gray)[0],
        .."0000000".clusters().map(d => bits(1, fill: l_blue)[#d]),
      ),
    )
    #block(
      width: 100%,
      above: 5pt,
      text(size: 8pt, {
        box(fill: l_blue, width: 7pt, height: 7pt, radius: 1pt)
        [ bits 13 to 7 · ]
        box(fill: l_purple, width: 7pt, height: 7pt, radius: 1pt)
        [ bits 6 to 0 · ]
        box(fill: l_gray, width: 7pt, height: 7pt, radius: 1pt)
        [ fixed 0 ]
      }),
    )
  ],
  caption: [A 14-bit value and its 2 MIDI bytes, low byte first],
)

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Field*], [*Role*]),
    [`cc`], [Channel],
    [`ss ss`], [Sample number, least significant first],
    [`ee`], [Sample format, 8 or 16 bits],
    [`ff ff ff`], [Sample period, least significant first],
    [`gg gg gg`], [Length, least significant first],
    [`hh hh hh`], [Loop start, least significant first],
    [`ii ii ii`], [Loop end, least significant first],
    [`jj`], [Loop type: 0 normal, 1 alternating, `7F` off],
  ),
  caption: [The fields of CMD_SDS header],
)


The `pp` byte of ACK, NAK, Cancel and Wait is the packet number. A data packet carries the packet
number `kk`, 120 data bytes and a checksum `ll` that is the XOR of `7E`, `cc`, `02`, `kk` and the 120
data bytes.

== The `0040SA` block

The sample is also available as the `0040SA` block, in the format of the SY99. Its size depends on the
sample. The memory number runs from 0 to 31. The size and the checksum follow the rule of CMD_BULK;
#cref(<chap-transfers>) gives the formula for `L` data bytes.

#figure(
  frame(
    bytefield(
      bpr: 280,
      byte-ruler(35),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[0n]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(2, fill: l_green)[size],
      bytes(1, fill: l_red)[#vlabel[4C]],
      bytes(1, fill: l_red)[#vlabel[4D]],
      bytes(1, fill: l_red)[#vlabel[20]],
      bytes(1, fill: l_red)[#vlabel[20]],
      bytes(6, fill: l_red)[0040SA],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[tt]],
      bytes(1, fill: l_purple)[#vlabel[mm]],
      bytes(1, fill: l_yellow)[#vlabel[…]],
      bytes(1, fill: l_gray)[#vlabel[cs]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size of the block, 14 bits]),
    (l_red, [identifier LM and the 6-character block name]),
    (l_payload, [14 reserved bytes, always zero]),
    (l_purple, [memory type and number]),
    (l_yellow, [sample data, variable length]),
  ),
  caption: [The 0040SA block],
)

The wave RAM receives the samples from the WAVEFORM2 slot or from CMD_SDS. The samples loaded
there are B waveforms.

#chapter("The Sector101 modules", l: "chap-sector101")

The TG-500 has 2 expansion slots for SYEMB06 modules; #cref(<chap-hardware>) gives the 2 sizes of the
wave RAM. Sector101 produces a non-volatile version of the module. A single module goes in slot 1,
nearest the edge of the unit; 2 modules fill both slots.

#figure(
  image("assets/sector101-syemb06.jpg", width: 60%),
  caption: [The Sector101 SYEMB06 module above its slot#footnote[Photo: #link("https://blog.sector101.co.uk/2019/10/04/tg500-sample-tutorial-for-syemb06-expansion/")[Sector101].]],
)

The modules extend *Engine B*, the second 32-note generation unit. The user samples and the 64 user
waveforms belong to Engine B; the preset waveforms stay in the wave ROM. A sample copied from a
waveform card in slot 1 therefore does not reach the sample memory, which is connected to Engine B.

The sample memory holds 64 sample slots, numbered 0 to 63. CMD_SDS writes each received sample to the
next free slot. The 64 user waveforms, numbered I000 to I063, select the samples: a waveform uses 1
sample or a series of consecutive samples over a key range. The same sample cannot belong to 2
waveforms.

The instrument cannot delete 1 sample: the wave memory is initialized as a whole. Sector101 gives the
front-panel procedure and the sample files in its tutorial.#footnote[#link("https://blog.sector101.co.uk/2019/10/04/tg500-sample-tutorial-for-syemb06-expansion/")[Sector101, TG500 Sample Tutorial for SYEMB06 Expansion].]
