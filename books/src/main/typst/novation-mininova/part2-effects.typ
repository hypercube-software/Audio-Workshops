#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Effects", l: "chap-effects")

The MiniNova has 5 effect slots, an EQ, 2 compressors, 2 distortions, 2 delays, 2 reverbs, 4 chorus/phaser units and the Gator. The FX section occupies block offsets `0xD5` to `0x122`; the Gator is described in #cref(<chap-gator>).

== Routing and the 5 slots

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0xD5`], [`0xE2`], [1], [Routing], [0], [0 to 7],
    [`0xD6`], [`0xE3`], [1], [Feedback], [0], [0 to 127],
    [`0xD7`], [`0xE4`], [1], [FX1 Select], [0], [0 to 14],
    [`0xD8`], [`0xE5`], [1], [FX2 Select], [0], [0 to 14],
    [`0xD9`], [`0xE6`], [1], [FX3 Select], [0], [0 to 14],
    [`0xDA`], [`0xE7`], [1], [FX4 Select], [0], [0 to 14],
    [`0xDB`], [`0xE8`], [1], [FX5 Select], [0], [0 to 14],
    [`0xDC`], [`0xE9`], [1], [FX1 Level], [0], [0 to 127],
    [`0xDD`], [`0xEA`], [1], [FX2 Level], [0], [0 to 127],
    [`0xDE`], [`0xEB`], [1], [FX3 Level], [0], [0 to 127],
    [`0xDF`], [`0xEC`], [1], [FX4 Level], [0], [0 to 127],
    [`0xE0`], [`0xED`], [1], [FX5 Level], [0], [0 to 127],
  ),
  caption: [The FX routing, the 5 slots and their levels],
)

The *Routing* field selects 1 of 8 topologies:

#figure(
  kfigure(
    ptable(
      columns: (auto, auto),
      head([*Code*], [*Routing*]),
      [`0`], [`1+2+3+4+5`],
      [`1`], [`1->(2+3+4+5)`],
      [`2`], [`1->2->(3+4+5)`],
      [`3`], [`1->2->3->(4+5)`],
      [`4`], [`1->2->3->4->5`],
      [`5`], [`1->2+3+4+5`],
      [`6`], [`1->2->3+4+5`],
      [`7`], [`1->2->3->4+5`],
    ),
    caption: [The FX routing codes],
  ),
)

Each of the 5 slots selects an effect with the *Slot Select* field: `0` Bypass, `1` EQ, `2` Compressor 1, `3` Compressor 2, `4` Distortion 1, `5` Distortion 2, `6` Delay 1, `7` Delay 2, `8` Reverb 1, `9` Reverb 2, `10` to `13` Chorus/Phaser 1 to 4, `14` Gator. The *Slot Level* field sets the level of the slot. *Feedback* is the feedback of the global FX chain.

== EQ and compressors

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0xE1`], [`0xEE`], [1], [Bass Frequency], [0], [0 to 127],
    [`0xE2`], [`0xEF`], [1], [Bass Level], [-64], [-64 to 63],
    [`0xE3`], [`0xF0`], [1], [Mid Frequency], [0], [0 to 127],
    [`0xE4`], [`0xF1`], [1], [Mid Level], [-64], [-64 to 63],
    [`0xE5`], [`0xF2`], [1], [Treble Frequency], [0], [0 to 127],
    [`0xE6`], [`0xF3`], [1], [Treble Level], [-64], [-64 to 63],
    [`0xE7`], [`0xF4`], [1], [Ratio], [0], [0 to 127],
    [`0xE8`], [`0xF5`], [1], [Compressor 1 Threshold], [-60], [-60 to 0],
    [`0xE9`], [`0xF6`], [1], [Attack], [0], [0 to 127],
    [`0xEA`], [`0xF7`], [1], [Release], [0], [0 to 127],
    [`0xEB`], [`0xF8`], [1], [Hold], [0], [0 to 127],
    [`0xEC`], [`0xF9`], [1], [Gain], [0], [0 to 127],
    [`0xED`], [`0xFA`], [1], [Ratio], [0], [0 to 127],
    [`0xEE`], [`0xFB`], [1], [Compressor 2 Threshold], [-60], [-60 to 0],
    [`0xEF`], [`0xFC`], [1], [Attack], [0], [0 to 127],
    [`0xF0`], [`0xFD`], [1], [Release], [0], [0 to 127],
    [`0xF1`], [`0xFE`], [1], [Hold], [0], [0 to 127],
    [`0xF2`], [`0xFF`], [1], [Gain], [0], [0 to 127],
  ),
  caption: [The EQ and the 2 compressors],
)

The *EQ* has a frequency and a level for the bass, the mid and the treble.

Each compressor has a ratio, a threshold, an attack, a release, a hold and a gain.

== Distortion, delay, reverb and chorus

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0xF3`], [`0x100`], [1], [Type], [0], [0 to 6],
    [`0xF4`], [`0x101`], [1], [Compensation], [0], [0 to 127],
    [`0xF5`], [`0x102`], [1], [Level], [-60], [-12 to 18],
    [`0xF6`], [`0x103`], [1], [Type], [0], [0 to 6],
    [`0xF7`], [`0x104`], [1], [Compensation], [0], [0 to 127],
    [`0xF8`], [`0x105`], [1], [Level], [-60], [-12 to 18],
  ),
  caption: [The 2 distortions],
)

The 2 distortions select 1 of the 7 types of @sec-drive-types and add a compensation and an output level.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0xF9`], [`0x106`], [1], [Time], [0], [0 to 127],
    [`0xFA`], [`0x107`], [1], [Sync], [0], [0 to 35],
    [`0xFB`], [`0x108`], [1], [Feedback], [0], [0 to 127],
    [`0xFC`], [`0x109`], [1], [Width], [0], [0 to 127],
    [`0xFD`], [`0x10A`], [1], [LR Ratio], [0], [0 to 12],
    [`0xFE`], [`0x10B`], [1], [Slew Rate], [0], [0 to 127],
    [`0xFF`], [`0x10C`], [1], [Time], [0], [0 to 127],
    [`0x100`], [`0x10D`], [1], [Sync], [0], [0 to 35],
    [`0x101`], [`0x10E`], [1], [Feedback], [0], [0 to 127],
    [`0x102`], [`0x10F`], [1], [Width], [0], [0 to 127],
    [`0x103`], [`0x110`], [1], [LR Ratio], [0], [0 to 12],
    [`0x104`], [`0x111`], [1], [Slew Rate], [0], [0 to 127],
  ),
  caption: [The 2 delays],
)

Each delay has a time, a sync time, a feedback, a width, an L/R ratio and a slew rate. The sync time follows @sec-sync-values; the L/R ratio selects 1 of 13 values:

#figure(
  kfigure(
    ptable(
      columns: (auto, auto),
      head([*Code*], [*Ratio*]),
      [`0`], [`L 1:1 R`], [`1`], [`L 4:3 R`], [`2`], [`L 3:4 R`],
      [`3`], [`L 3:2 R`], [`4`], [`L 2:3 R`], [`5`], [`L 2:1 R`],
      [`6`], [`L 1:2 R`], [`7`], [`L 3:1 R`], [`8`], [`L 1:3 R`],
      [`9`], [`L 4:1 R`], [`10`], [`L 1:4 R`], [`11`], [`1/OFF`], [`12`], [`OFF/1`],
    ),
    caption: [The delay L/R ratios],
  ),
)

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x105`], [`0x112`], [1], [Type], [0], [0 to 5],
    [`0x106`], [`0x113`], [1], [Decay], [0], [0 to 127],
    [`0x107`], [`0x114`], [1], [Damping], [0], [0 to 127],
    [`0x108`], [`0x115`], [1], [Type], [0], [0 to 5],
    [`0x109`], [`0x116`], [1], [Decay], [0], [0 to 127],
    [`0x10A`], [`0x117`], [1], [Damping], [0], [0 to 127],
    [`0x10B`], [`0x118`], [1], [Type], [0], [0 to 1],
    [`0x10C`], [`0x119`], [1], [Rate], [0], [0 to 127],
    [`0x10D`], [`0x11A`], [1], [Rate Sync], [0], [0 to 35],
    [`0x10E`], [`0x11B`], [1], [Feedback], [-64], [-64 to 63],
    [`0x10F`], [`0x11C`], [1], [Mod Depth], [0], [0 to 127],
    [`0x110`], [`0x11D`], [1], [Delay], [0], [0 to 127],
    [`0x111`], [`0x11E`], [1], [Type], [0], [0 to 1],
    [`0x112`], [`0x11F`], [1], [Rate], [0], [0 to 127],
    [`0x113`], [`0x120`], [1], [Rate Sync], [0], [0 to 35],
    [`0x114`], [`0x121`], [1], [Feedback], [-64], [-64 to 63],
    [`0x115`], [`0x122`], [1], [Mod Depth], [0], [0 to 127],
    [`0x116`], [`0x123`], [1], [Delay], [0], [0 to 127],
    [`0x117`], [`0x124`], [1], [Type], [0], [0 to 1],
    [`0x118`], [`0x125`], [1], [Rate], [0], [0 to 127],
    [`0x119`], [`0x126`], [1], [Rate Sync], [0], [0 to 35],
    [`0x11A`], [`0x127`], [1], [Feedback], [-64], [-64 to 63],
    [`0x11B`], [`0x128`], [1], [Mod Depth], [0], [0 to 127],
    [`0x11C`], [`0x129`], [1], [Delay], [0], [0 to 127],
    [`0x11D`], [`0x12A`], [1], [Type], [0], [0 to 1],
    [`0x11E`], [`0x12B`], [1], [Rate], [0], [0 to 127],
    [`0x11F`], [`0x12C`], [1], [Rate Sync], [0], [0 to 35],
    [`0x120`], [`0x12D`], [1], [Feedback], [-64], [-64 to 63],
    [`0x121`], [`0x12E`], [1], [Mod Depth], [0], [0 to 127],
    [`0x122`], [`0x12F`], [1], [Delay], [0], [0 to 127],
  ),
  caption: [The 2 reverbs and the 4 chorus/phaser units],
)

Each *Reverb* selects 1 of 6 types: `0` Chamber, `1` Small Room, `2` Large Room, `3` Small Hall, `4` Large Hall, `5` Great Hall, followed by a decay and a damping. Each *Chorus/Phaser* selects `0` Phaser or `1` Chorus, then a rate, a rate sync, a feedback, a modulation depth and a delay.
