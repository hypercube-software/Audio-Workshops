#import "../common/settings.typ": *
#import "lib.typ": *

#part("Multi mode")

#chapter("The multi block", l: "chap-multi")

A multi is the setup of the 16 parts. The message is
`F0 43 0n 7E 01 5A LM  0012ME <208 bytes> ck F7`. The `BULKDMP` #ident("LM  0012ME") carries 1 multi as 208 bytes; the
`BULKDMP` #ident("LM  0012MU") carries the 16 multis of the user memory, 3328 bytes.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*BULKDMP*], [*Content*], [*Data (N bytes)*], [*Payload size (10 + N)*]),
    [#ident("LM  0012ME")], [1 multi], [208 bytes], [218, sent as `01 5A`],
    [#ident("LM  0012MU")], [16 multis], [3328 bytes], [3338, sent as `1A 0A`],
  ),
  caption: [The 2 multi dumps],
)

The payload size counts the 10-byte name (the identifier) and the data: `hh ll = 10 + N`. The
column *Data (N bytes)* gives `N` alone.

== The packed stream

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Address*], [*Size*], [*Field*]),
    [`000`], [`1`], [EFFECT],
    [`001`], [`1`], [EFFECT BALANCE],
    [`002`], [`1`], [Reserved],
    [`003`], [`1`], [Reserved],
    [`004`], [`1`], [Reserved],
    [`005`], [`1`], [GROUP1 EFFECT SEND],
    [`006`], [`1`], [GROUP2 EFFECT SEND],
    [`007`], [`1`], [GRP2 1/2 / GRP1 1/2],
    [`008`], [`1`], [Reserved],
    [`009`], [`1`], [Reserved],
    [`00A`], [`1`], [Reserved],
    [`00B`], [`1`], [Reserved],
    [`00C`], [`1`], [Reserved],
    [`00D`], [`8`], [NAME 1–8],
    [`015`], [`1`], [ASSIGN MODE (ASIN)],
    [`016`], [`1`], [Reserved],
    [`017`], [`1`], [Reserved],
    [`018`], [`1`], [Reserved],
    [`019`], [`1`], [Reserved],
    [`01A`], [`1`], [Reserved],
    [`01B`], [`1`], [Reserved],
    [`01C`], [`1`], [Reserved],
    [`01D`], [`1`], [Reserved],
    [`01E`], [`1`], [Reserved],
    [`01F`], [`1`], [Reserved],
    [`020`], [`11`], [Channel 1],
    [`02B`], [`11`], [Channel 2],
    [`036`], [`11`], [Channel 3],
    [`041`], [`11`], [Channel 4],
    [`04C`], [`11`], [Channel 5],
    [`057`], [`11`], [Channel 6],
    [`062`], [`11`], [Channel 7],
    [`06D`], [`11`], [Channel 8],
    [`078`], [`11`], [Channel 9],
    [`083`], [`11`], [Channel 10],
    [`08E`], [`11`], [Channel 11],
    [`099`], [`11`], [Channel 12],
    [`0A4`], [`11`], [Channel 13],
    [`0AF`], [`11`], [Channel 14],
    [`0BA`], [`11`], [Channel 15],
    [`0C5`], [`11`], [Channel 16],
  ),
  caption: [The packed stream of a multi],
)

A channel's block, from channel 1 to channel 16, starts at `020 + 0x0B·(c−1)`. Its 11 bytes follow;
DETUNE and NOTE SHIFT are the 2-byte fields, which reach `80` in their negative values.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Offset*], [*Size*], [*Field*]),
    [`+0`], [`1`], [VSW: voice switch, and 1/2: send group],
    [`+1`], [`1`], [MED: voice memory],
    [`+2`], [`1`], [VOICE NUMBER],
    [`+3`], [`1`], [VOLUME],
    [`+4`], [`2`], [DETUNE],
    [`+6`], [`2`], [NOTE SHIFT],
    [`+8`], [`1`], [PAN],
    [`+9`], [`1`], [Reserved],
    [`+A`], [`1`], [Reserved],
  ),
  caption: [The 11 packed bytes of a channel],
)
