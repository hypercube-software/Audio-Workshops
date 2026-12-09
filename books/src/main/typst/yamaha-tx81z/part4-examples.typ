#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Complete messages", l: "chap-examples")

The messages of this chapter are complete frames, ready to send on a MIDI port. The channel is 1,
i.e. `n` = 0, unless stated otherwise.

== Reading a voice

The request for the voice edit buffer is 5 bytes.

#figure(
  frame(
    bytefield(
      bpr: 40,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[20],
      bytes(1, fill: l_orange)[03],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [request on channel 1]),
    (l_orange, [VCED format]),
  ),
  caption: [Request for the voice edit buffer],
)

The answer is a VCED bulk. Its header is fixed: the size is always 93 and the format byte always
`03`.

#figure(
  frame(
    bytefield(
      bpr: 72,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        ..range(9).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten(),
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[03],
      bytes(2, fill: l_green)[00 5D],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [bulk on channel 1]),
    (l_orange, [VCED format]),
    (l_green, [size 93]),
    (l_payload, [the 93 voice bytes]),
    (l_purple, [checksum]),
  ),
  caption: [VCED answer],
)

The 93 bytes are the parameters 0 to 92 of #cref(<chap-vced>). The checksum covers them and nothing
else.

== Reading the additional voice parameters

The request is 15 bytes.

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[20],
      bytes(1, fill: l_orange)[7E],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [request on channel 1]),
    (l_orange, [named block]),
    (l_red, [ACED identifier]),
  ),
  caption: [Request for the ACED block],
)

The answer is the ACED bulk of 41 bytes: the 10 characters of the header, the 23 parameters and the
checksum.

#figure(
  frame(
    bytefield(
      bpr: 152,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        ..range(19).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten(),
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[00],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 21],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [bulk on channel 1]),
    (l_orange, [named block]),
    (l_green, [size 33]),
    (l_red, [ACED identifier]),
    (l_payload, [the 23 additional voice bytes]),
    (l_purple, [checksum]),
  ),
  caption: [ACED answer],
)

== Writing 1 parameter

The parameter changes are the shortest messages. The attack rate of OP4 is parameter 0 of VCED.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[10],
      bytes(1, fill: l_green)[12],
      bytes(1, fill: l_orange)[00],
      bytes(1, fill: l_purple)[1F],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [parameter change on channel 1]),
    (l_green, [VCED subgroup]),
    (l_orange, [parameter 0, the attack rate of OP4]),
    (l_purple, [value 31]),
  ),
  caption: [Writing the attack rate of OP4],
)

== The length of the frames

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Message*], [*Length*], [*Content*]),
    [Dump request, VCED or VMEM], [5], [The class, the channel and the format byte],
    [Dump request, named block], [15], [The class, the channel, `7E` and the 10-character header],
    [Parameter change], [7], [The class, the channel, the group, the parameter and the value],
    [Parameter change, system or effect], [8], [The same with the offset of the block],
    [Parameter change, micro-tuning or table], [9], [The same with a 14-bit value],
    [VCED bulk], [101], [93 bytes],
    [ACED bulk], [41], [10 header characters and 23 bytes],
    [System bulk], [45], [27 bytes],
    [Effect bulk], [73], [55 bytes],
    [Octave micro-tuning], [42], [24 bytes],
    [Full micro-tuning and program table], [274], [256 bytes],
    [VMEM bulk], [4104], [32 voices],
    [PMEM bulk], [2450], [32 performances],
  ),
  caption: [The lengths of the common messages],
)


The 2 bulks of 4096 and 2432 data bytes need a receive buffer of at least 4104 bytes. The instrument
accepts a single 274-byte message; #cref(<chap-cautions>) gives the reception limits.
