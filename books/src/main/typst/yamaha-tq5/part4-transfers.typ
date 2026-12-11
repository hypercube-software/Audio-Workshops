#import "../common/settings.typ": *
#import "lib.typ": *

#part("Transfers")

#chapter("Bulk requests", l: "chap-transfers")

A request asks the instrument for 1 block or a chain of blocks. It names the block by its format byte or
by its 10-character name, and carries no size and no checksum.

== The VCED and VMEM requests

#figure(
  frame(
    bytefield(
      bpr: 40,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[2n],
      bytes(1, fill: l_orange)[ff],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [request and channel]),
    (l_orange, [format 03 VCED or 04 VMEM]),
  ),
  caption: [A VCED or VMEM request],
) <fig-request-direct>

The format byte selects the block. The answer is the corresponding bulk, sent on the transmit channel of
the instrument.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Request*], [*Block*], [*Length*]),
    [`F0 43 2n 03 F7`], [VCED], [101],
    [`F0 43 2n 04 F7`], [VMEM, 32 voices], [4104],
  ),
  caption: [The 2 direct requests],
) <tab-request-direct>

== The universal requests

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[2n],
      bytes(1, fill: l_orange)[7E],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [request and channel]),
    (l_orange, [universal request]),
    (l_red, [10-character name]),
  ),
  caption: [A universal request],
) <fig-request-universal>

The name is compared character by character. Only a few suffixes are accepted.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Name*], [*Answer*], [*Content*]),
    [`LM  8976AE`], [ACED, VCED], [The additional parameters and the voice],
    [`LM  8023AE`], [ACED2, ACED, VCED], [The after touch settings with the voice],
    [`LM  8036EF`], [EFEDS, ACED2, ACED, VCED], [The effect with the voice],
    [`LM  8036S`], [EFEDS, SYSTEM SETUP], [The effect and the system block],
    [`LM  NSEQ`], [NSEQ], [The sequence, in ASCII hexadecimal],
    [`LM  8036SQ`], [Song data], [The settings of the song, in sequencer mode only],
  ),
  caption: [The universal names and their answers],
) <tab-names>

The composite names return their blocks in the order of the table. A tool reads the messages until the
chain is complete: a request for `LM  8036EF` returns 4 messages.

Any other suffix is rejected without a response.

== The NSEQ request

The sequence is requested by the universal name `LM  NSEQ`. The direct request `F0 43 2n 0A F7` receives
no answer on the instrument.

The answer is a message of 530 bytes for an empty sequence, and more packets for a longer one. The sequence
is read with #cref(<chap-sequencer>) as a reference.

== The panel bulk

The complete 100-voice backup is not a single block. The panel bulk sends 4 VMEM messages, at the voices 0,
25, 50 and 75, each preceded by the 7-byte message `F0 43 1n 24 07 0n F7`. A tool that drives the panel
writes the same sequence of messages.

== The large messages

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Block*], [*Maximum length*]),
    [VCED], [101],
    [VMEM], [4104],
    [ACED], [41],
    [ACED2], [28],
    [EFEDS], [21],
    [System setup], [118],
    [NSEQ], [Variable],
    [Song data], [Variable],
  ),
  caption: [The length of the messages],
) <tab-message-lengths>

The VMEM of 4104 bytes is the largest regular message. The NSEQ message grows with the song, in packets of
256 binary bytes.

== The response filter

The instrument sends no error message and no acknowledgement. A request without an answer means 1 of 3
things:

- the channel of the request differs from the receive channel of the instrument;
- the universal name is not accepted;
- the instrument is busy, in sequencer mode or during a bulk transfer.
