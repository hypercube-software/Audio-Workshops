#import "../common/settings.typ": *
#import "lib.typ": *

#part("The sound")

#chapter("Sound layout", l: "chap-sound-layout")

A sound is 138 bytes: a 10-character name, then 128 parameter bytes.

#kfigure(
    ptable(
        columns: (auto, auto, auto, 1fr),
        head([*Dump offset*], [*Size*], [*Content*], [*Access*]),
        [`00` to `09`], [10], [Name, ASCII `32-127`],
          [Bulk Dump, parameter numbers `00` to `13`],
        [`0A` to `89`], [128], [Parameters], [Bulk Dump, parameter numbers `14` to `27`],
    ),
    caption: [The 138 bytes of a sound],
)

The dump carries the name first. The manufacturer numbers the same record with the name at `0x80` to `0x89`, past the
128 parameter bytes; the 2 views describe the same 138 bytes.

The parameter numbers `00` to `13` of a Parameter Change write the name, and the numbers `14` to `27` write the
parameters. The tables of this part give both offsets:

- The *parameter offset* `oo` is the number that a Parameter Change carries.
- The *dump offset* is the position in the bulk block. It is the parameter offset plus `0x0A`.

== The parameter map

#figure(
    ptable(
        columns: (auto, auto, auto, auto, 1fr),
        head([*`oo`*], [*Dump*], [*Size*], [*Field*], [*Values*]),
        [`00`], [`0A`], [1], [Env1 step 1 rate], [bit 7 sustain, bits 6-0 rate `0-127`],
        [`01`], [`0B`], [1], [Env1 step 1 level], [bit 7 end of envelope, bits 6-0 level `0-127`],
        [`02` to `0B`], [`0C` to `15`], [10], [Env1 steps 2 to 6], [5 rate and level pairs],
        [`0C`], [`16`], [1], [Env1 node 1], [`0-15`],
        [`0D`], [`17`], [1], [Env1 depth 1], [`0-127`],
        [`0E`], [`18`], [1], [Env1 node 2], [`0-15`],
        [`0F`], [`19`], [1], [Env1 depth 2], [`0-127`],
        [`10` to `1F`], [`1A` to `29`], [16], [Env2], [same layout as Env1],
        [`20` to `2F`], [`2A` to `39`], [16], [Env3], [same layout as Env1],
        [`30` to `3F`], [`3A` to `49`], [16], [Env4], [same layout as Env1],
        [`40`], [`4A`], [1], [LFO1 waveform], [`0-8`, see #cref(<chap-lfos>)],
        [`41`], [`4B`], [1], [LFO1 delay], [`0-127`],
        [`42`], [`4C`], [1], [LFO1 rate], [`0-127`],
        [`43`], [`4D`], [1], [LFO1 node 1], [`0-15`],
        [`44`], [`4E`], [1], [LFO1 depth 1], [`0-127`],
        [`45`], [`4F`], [1], [LFO1 node 2], [`0-15`],
        [`46`], [`50`], [1], [LFO1 depth 2], [`0-127`],
        [`47` to `4D`], [`51` to `57`], [7], [LFO2], [same layout as LFO1],
        [`4E` to `51`], [`58` to `5B`], [4], [Modulation destinations], [node numbers `0-15`, 1 per slot],
        [`52` to `55`], [`5C` to `5F`], [4], [Key break], [`24-102`, 1 per slot],
        [`56` to `59`], [`60` to `63`], [4], [Key depth], [signed `-127` to `+127`, 1 per slot],
        [`5A` to `5D`], [`64` to `67`], [4], [Velocity depth], [signed `-127` to `+127`, 1 per slot],
        [`5E` to `61`], [`68` to `6B`], [4], [Aftertouch depth], [signed `-127` to `+127`, 1 per slot],
        [`62` to `65`], [`6C` to `6F`], [4], [Controller depth], [signed `-127` to `+127`, 1 per slot],
        [`66` to `69`], [`70` to `73`], [4], [Mod wheel depth], [signed `-127` to `+127`, 1 per slot],
        [`6A`], [`74`], [1], [Algorithm], [`0-27`, see #cref(<chap-nodes>)],
        [`6B`], [`75`], [1], [Transpose], [signed `-24` to `+24` semitones],
        [`6C` to `7F`], [`76` to `89`], [20], [Node parameters], [10 pairs, see #cref(<chap-nodes>)],
    ),
    caption: [The 128 parameter bytes of a sound],
)

The 128 bytes split in 3 groups, 1 per following chapter:

- The 4 envelopes take the first 64 bytes.
- The 2 LFOs and the modulation routing take the next 42.
- The nodes and the algorithm take the last 22.

== The name

A name is 10 ASCII codes from `32` to `127`. The sound 0 is named `Jump Brass`, and its 10 bytes are
`4A 75 6D 70 20 42 72 61 73 73`.

== Reading and writing

- *Reading* 1 sound is a One Sound request, answered by a 138-byte dump; #cref(<chap-bulk-dump>) gives the frame.
- *Writing* a sound is a sequence of Parameter Changes, 1 per byte; #cref(<chap-parameter-change>) gives the frames.
- A sound dumped back to the instrument is refused, with the error code `00`.

The 20 user sounds are the writable ones. A Parameter Change addresses the sounds `0` to `19` only; the factory sounds
`20` to `97` answer a request, and their parameter bytes stay outside the reach of a write.
