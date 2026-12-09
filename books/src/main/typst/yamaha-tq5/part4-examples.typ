#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Complete messages", l: "chap-examples")

The messages of this chapter are complete frames, ready to send on a MIDI port. The channel is 1, i.e.
`n = 0`, unless stated otherwise.

== Reading the voice

#figure(
  frame(
    bytefield(
      bpr: 40,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[20],
      bytes(1, fill: l_orange)[03],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [request on channel 1]),
    (l_orange, [VCED]),
  ),
  caption: [Request for the voice edit buffer],
) <fig-ex-request-vced>

The answer is the VCED bulk. Its header is fixed: the byte count is 93 and the format byte is `03`.

#figure(
  frame(
    bytefield(
      bpr: 72,
      bitheader(marker: false, angle: 0deg, numbers: none, ..range(9).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten()),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[03],
      bytes(2, fill: l_green)[00 5D],
      bytes(1, fill: l_payload)[93 bytes…],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [bulk on channel 1]),
    (l_orange, [VCED format]),
    (l_green, [byte count 93]),
    (l_payload, [the 93 voice bytes]),
    (l_purple, [checksum]),
  ),
  caption: [VCED answer],
) <fig-ex-vced>

== Reading the additional parameters

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[20],
      bytes(1, fill: l_orange)[7E],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [request on channel 1]),
    (l_orange, [universal request]),
    (l_red, [ACED name]),
  ),
  caption: [Request for the additional voice parameters],
) <fig-ex-request-aced>

The answer is the ACED block and then the VCED block. The ACED bulk of 41 bytes carries the 10 name
characters, the 23 parameters and the checksum.

#figure(
  frame(
    bytefield(
      bpr: 152,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 21],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(1, fill: l_yellow)[23 bytes…],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [bulk on channel 1]),
    (l_orange, [universal bulk]),
    (l_green, [byte count 33]),
    (l_red, [ACED name]),
    (l_yellow, [the 23 additional voice bytes]),
    (l_purple, [checksum]),
  ),
  caption: [ACED answer],
) <fig-ex-aced>

== The system setup

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[20],
      bytes(1, fill: l_orange)[7E],
      bytes(10, fill: l_red)[LM  8036S],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [request on channel 1]),
    (l_orange, [universal request]),
    (l_red, [system name]),
  ),
  caption: [Request for the system setup],
) <fig-ex-request-system>

The answer is the EFEDS block and the system block. The system block of 118 bytes carries the 100 bytes
of #cref(<chap-system>).

== The effect

#figure(
  frame(
    bytefield(
      bpr: 168,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11], 144, [12], 152, [13], 160, [14]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 0D],
      bytes(10, fill: l_red)[LM  8036EF],
      bytes(3, fill: l_yellow)[01 14 32],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [bulk on channel 1]),
    (l_orange, [universal bulk]),
    (l_green, [byte count 13]),
    (l_red, [effect name]),
    (l_yellow, [preset 1, time 20, balance 50]),
    (l_purple, [checksum]),
  ),
  caption: [Writing the effect],
) <fig-ex-effect>

== The sequence

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[20],
      bytes(1, fill: l_orange)[7E],
      bytes(10, fill: l_red)[LM  NSEQ],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [request on channel 1]),
    (l_orange, [universal request]),
    (l_red, [sequence name]),
  ),
  caption: [Request for the sequence],
) <fig-ex-request-nseq>

The answer is 1 NSEQ frame of 530 bytes for an empty sequence. The data is ASCII hexadecimal, in packets
of 512 characters.

== Writing 1 parameter

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_orange)[12],
      bytes(1, fill: l_purple)[00],
      bytes(1, fill: l_purple)[1F],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [parameter change on channel 1]),
    (l_orange, [VOICE type]),
    (l_purple, [parameter 0, the attack rate of OP4, and value 31]),
  ),
  caption: [Writing the attack rate of OP4],
) <fig-ex-param>

== The all-notes-off command

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_orange)[18],
      bytes(1, fill: l_purple)[5A],
      bytes(1, fill: l_purple)[00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command on channel 1]),
    (l_orange, [special command]),
    (l_purple, [parameter 90, data 0]),
  ),
  caption: [All notes off],
) <fig-ex-allnotes>
