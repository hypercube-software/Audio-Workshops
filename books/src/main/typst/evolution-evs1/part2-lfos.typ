#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("LFOs", l: "chap-lfos")

A sound carries 2 LFOs of 7 bytes. Like an envelope, an LFO drives 2 modulation nodes: a node number selects the
target, and a depth sets the amount.

#figure(
    ptable(
        columns: (auto, auto, auto, auto, 1fr),
        head([*`oo`*], [*Dump*], [*Size*], [*Field*], [*Values*]),
        [`40`], [`4A`], [1], [LFO1 waveform], [`0-8`, see below],
        [`41`], [`4B`], [1], [LFO1 delay], [`0-127`],
        [`42`], [`4C`], [1], [LFO1 rate], [`0-127`],
        [`43`], [`4D`], [1], [LFO1 node 1], [`0-15`],
        [`44`], [`4E`], [1], [LFO1 depth 1], [`0-127`],
        [`45`], [`4F`], [1], [LFO1 node 2], [`0-15`],
        [`46`], [`50`], [1], [LFO1 depth 2], [`0-127`],
        [`47`], [`51`], [1], [LFO2 waveform], [`0-8`, as LFO1],
        [`48`], [`52`], [1], [LFO2 delay], [`0-127`],
        [`49`], [`53`], [1], [LFO2 rate], [`0-127`],
        [`4A`], [`54`], [1], [LFO2 node 1], [`0-15`],
        [`4B`], [`55`], [1], [LFO2 depth 1], [`0-127`],
        [`4C`], [`56`], [1], [LFO2 node 2], [`0-15`],
        [`4D`], [`57`], [1], [LFO2 depth 2], [`0-127`],
    ),
    caption: [The 2 LFOs of a sound],
)

The `delay` field holds a value from `0` to `127`, and the `rate` field the speed of the cycle on the same range. The
2 node and depth pairs follow the envelope model of #cref(<chap-envelopes>).

== The 9 waveforms

#kfigure(
    ptable(
        columns: (auto, auto),
        head([*Value*], [*Waveform*]),
        [`0`], [Sine],
        [`1`], [Triangle],
        [`2`], [Square],
        [`3`], [Saw, rising],
        [`4`], [Saw, falling],
        [`5`], [Trill, rising],
        [`6`], [Trill, 5 steps],
        [`7`], [Random, slow],
        [`8`], [Random, fast],
    ),
    caption: [The LFO waveforms],
)

The values `5` and `6` select the 2 trill shapes, and the values `7` and `8` the 2 random shapes.
