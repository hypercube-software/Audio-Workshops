#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Effects", l: "chap-effects")

The TG-500 has 2 effect stages, driven by 2 DSPs. Each stage selects 1 of 90 effect types and holds 8
parameters whose meaning depends on that type.

== The effect mode

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Mode*]),
    [0], [Off],
    [1], [Serial: effect 1 feeds effect 2],
    [2], [Parallel: the 2 effects run side by side],
  ),
  caption: [The effect modes],
)


The type 0 is *Through*: it selects no effect and marks all 8 parameters as unused.

== The 91 types

#kfigure(
  ptable(
    columns: (auto, auto),
    head([*Value*], [*Category*]),
    [0], [Through],
    [1–30], [Single],
    [31–60], [Cascade],
    [61–90], [Dual],
  ),
  caption: [The 4 categories of effects],
)


A *Single* type runs 1 algorithm. A *Cascade* type chains 2 algorithms, such as a delay followed by
a reverb. A *Dual* type runs 2 algorithms in parallel, such as a flanger and a reverb.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Value*], [*Effect*], [*Category*]),
    [0], [Through], [Through],
    [1], [Rev. Hall 1], [Single],
    [2], [Rev. Hall 2], [Single],
    [3], [Rev. Room 1], [Single],
    [4], [Rev. Room 2], [Single],
    [5], [Rev. Room 3], [Single],
    [6], [Rev. Stage 1], [Single],
    [7], [Rev. Stage 2], [Single],
    [8], [Rev. Plate], [Single],
    [9], [Rev. White Room], [Single],
    [10], [Rev. Tunnel], [Single],
    [11], [Rev. Canyon], [Single],
    [12], [Rev. Basement], [Single],
    [13], [Early Ref 1], [Single],
    [14], [Early Ref 2], [Single],
    [15], [Gate Rev.], [Single],
    [16], [Reverse Gate], [Single],
    [17], [Delay L, R], [Single],
    [18], [Delay L, C, R], [Single],
    [19], [Stereo Echo], [Single],
    [20], [Pitch Change 1], [Single],
    [21], [Pitch Change 2], [Single],
    [22], [Pitch Change 3], [Single],
    [23], [Aural Exciter], [Single],
    [24], [EG Flanger], [Single],
    [25], [EG Chorus], [Single],
    [26], [EG Symphonic], [Single],
    [27], [EG Phaser], [Single],
    [28], [Rotary Speaker], [Single],
    [29], [Ring Modulator], [Single],
    [30], [Digital Filter Wah], [Single],
    [31], [Delay to Reverb], [Cascade],
    [32], [Echo to Reverb], [Cascade],
    [33], [Flanger to Reverb], [Cascade],
    [34], [Chorus to Reverb], [Cascade],
    [35], [Symphonic to Reverb], [Cascade],
    [36], [Phaser to Reverb], [Cascade],
    [37], [Pitch to Reverb], [Cascade],
    [38], [Exciter to Reverb], [Cascade],
    [39], [Distortion to Reverb], [Cascade],
    [40], [Pan to Reverb], [Cascade],
    [41], [Flanger to Delay], [Cascade],
    [42], [Chorus to Delay], [Cascade],
    [43], [Symphonic to Delay], [Cascade],
    [44], [Phaser to Delay], [Cascade],
    [45], [Pitch to Delay], [Cascade],
    [46], [Exciter to Delay], [Cascade],
    [47], [Distortion to Delay], [Cascade],
    [48], [Pan to Delay], [Cascade],
    [49], [Distortion to Echo], [Cascade],
    [50], [EQ to Reverb 1], [Cascade],
    [51], [EQ to Reverb 2], [Cascade],
    [52], [EQ to Early Ref], [Cascade],
    [53], [EQ to Delay], [Cascade],
    [54], [EQ to Echo], [Cascade],
    [55], [EQ to Flanger], [Cascade],
    [56], [EQ to Chorus], [Cascade],
    [57], [EQ to Symphonic], [Cascade],
    [58], [EQ to Phaser], [Cascade],
    [59], [EQ to Pitch], [Cascade],
    [60], [EQ to Pan], [Cascade],
    [61], [Hall and Plate], [Dual],
    [62], [Echo and Reverb], [Dual],
    [63], [Flanger and Reverb], [Dual],
    [64], [Chorus and Reverb], [Dual],
    [65], [Symphonic and Reverb], [Dual],
    [66], [Phaser and Reverb], [Dual],
    [67], [Pitch and Reverb], [Dual],
    [68], [Exciter and Reverb], [Dual],
    [69], [Distortion and Reverb], [Dual],
    [70], [Pan and Reverb], [Dual],
    [71], [Delay and Reverb], [Dual],
    [72], [Delay and Delay], [Dual],
    [73], [Flanger and Delay], [Dual],
    [74], [Chorus and Delay], [Dual],
    [75], [Symphonic and Delay], [Dual],
    [76], [Phaser and Delay], [Dual],
    [77], [Pitch and Delay], [Dual],
    [78], [Exciter and Delay], [Dual],
    [79], [Distortion and Delay], [Dual],
    [80], [Pan and Delay], [Dual],
    [81], [Flanger and Flanger], [Dual],
    [82], [Flanger and Chorus], [Dual],
    [83], [Flanger and Symphonic], [Dual],
    [84], [Flanger and Phaser], [Dual],
    [85], [Chorus and Chorus], [Dual],
    [86], [Chorus and Symphonic], [Dual],
    [87], [Chorus and Phaser], [Dual],
    [88], [Symphonic and Symphonic], [Dual],
    [89], [Symphonic and Phaser], [Dual],
    [90], [Phaser and Phaser], [Dual],
  ),
  caption: [The 91 effect types],
)

The manual gives the displayed name, the range and the unit of each of the 8 parameters of a type. A
parameter marked *QE* is editable in Quick Edit mode; the marking plays no role in the protocol.

== The parameter slots

The 8 parameters of a stage occupy fixed slots:

- effect 1: `13, 17, 21, 25, 27, 29, 31, 33`;
- effect 2: `39, 43, 47, 51, 53, 55, 57, 59`.

The effect type permutes the parameter number and the slot. The identity order is `1 2 3 4 5 6 7 8`.
For a type of another class, parameter 1 goes to the slot written at the first position of that
class. The same permutation applies to both stages.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Class*], [*Order p1 to p8*], [*Types*]),
    [P01], [`1 2 3 4 5 6 7 8`], [1–12, 18, 31–40, 50–52, 61–64, 66–71],
    [P02], [`1 5 2 6 3 7 4 8`], [81–90],
    [P03], [`3 4 5 6 1 2 7 8`], [30, 45, 47, 49, 53–54, 77, 79],
    [P04], [`3 4 5 6 1 7 2 8`], [24–27, 57],
    [P05], [`1 5 2 6 3 4 7 8`], [41–42, 44, 73],
    [P06], [`5 1 6 7 2 3 4 8`], [13–16],
    [P07], [`2 3 4 5 1 6 7 8`], [55–56, 58],
    [P08], [`1 4 5 6 2 3 7 8`], [74, 76],
    [P09], [`4 1 5 6 2 3 7 8`], [48, 80],
    [P10], [`4 5 6 1 2 3 7 8`], [46, 78],
    [P11], [`1 2 0 4 5 6 7 8`], [65],
    [P12], [`1 2 3 4 0 0 0 0`], [23],
    [P13], [`1 2 3 4 5 6 7 0`], [28],
    [P14], [`1 2 3 5 4 6 7 8`], [17],
    [P15], [`1 2 5 3 4 6 7 8`], [19],
    [P16], [`1 2 5 6 3 4 7 8`], [72],
    [P17], [`1 4 0 6 2 3 7 8`], [75],
    [P18], [`1 5 0 6 3 4 7 8`], [43],
    [P19], [`2 3 4 5 6 1 7 8`], [60],
    [P20], [`2 3 4 5 6 7 1 8`], [22],
    [P21], [`3 4 1 5 6 7 2 8`], [21],
    [P22], [`4 1 2 5 3 6 7 8`], [29],
    [P23], [`4 5 6 7 1 2 3 8`], [59],
    [P24], [`5 1 2 6 3 4 7 8`], [20],
  ),
  caption: [The 24 permutations],
)

A `0` marks a parameter that the type does not use. The mapping depends on the type, not on the
block: the normal voice, the drum voice, the performance and the multi share it.

== The parameter change

The parameter `n` of a stage is written by the address `9 + n` for stage 1 (10 to 17) and `19 + n` for
stage 2 (20 to 27). The value is normalized to 0 to 127 and clamped to the stored maximum `M` of the
parameter:

```text
stored = min(v, M)
```

The clamp is not a rescale. For instance, *High* (display range 0.1 to 1.5) has `M` = 14: a received
127 stores 14. A time or a frequency is stored as a table index, so `M` is not the displayed value in
milliseconds or kilohertz.

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    head([*Parameter*], [*Display range*], [*Stored maximum*]),
    [Density], [0–4], [4],
    [Diffusion], [0–10], [10],
    [High], [0.1–1.5], [14],
    [Rev. Time], [0.3–30.0 s], [69],
    [Mod. Freq], [0.1–40.0 Hz], [127],
    [FB Gain], [−99 to +99 %], [127],
  ),
  caption: [Examples of stored maximum],
)


The stored-to-display mapping is not documented by the MIDI data format. A tool that edits an effect
keeps the raw byte and displays the value through the table of the owner's manual.
