#import "../common/settings.typ": *
#import "lib.typ": *

#part("Front panel and examples")

#chapter("Front panel LEDs", l: "chap-leds")

The LEDs block describes what the front panel displays: the selected bank or utility page, and the 3 digits of the
display. It is 4 logical bytes, and the instrument emits it as the answer to a request.

#kfigure(
    ptable(
        columns: (auto, auto, auto, 1fr),
        head([*Offset*], [*Size*], [*Field*], [*Meaning*]),
        [`00`], [1], [Bank/Util and position],
          [Bits 7-4 select Bank/Util, bits 3-0 the position],
        [`01`], [1], [Left digit], [The segment mask of the digit],
        [`02`], [1], [Centre digit], [The segment mask of the digit],
        [`03`], [1], [Right digit], [The segment mask of the digit],
    ),
    caption: [The 4 bytes of the LEDs block],
)

== The segments

A digit byte holds 1 bit per segment, from bit 7 to bit 0:

#kfigure(
    ptable(
        columns: (auto, auto, auto, auto, auto, auto, auto, auto),
        head([*Bit 7*], [*6*], [*5*], [*4*], [*3*], [*2*], [*1*], [*0*]),
        [`h`], [`g`], [`f`], [`e`], [`d`], [`c`], [`b`], [`a`],
    ),
    caption: [The 8 segments of a digit byte],
)

A byte of `3F` lights the segments `a` to `f`, which draws a `0`. A byte of `06` lights the segments `b` and `c`, which
draws a `1`. A byte of `00` lights nothing and leaves the digit blank.

== A LEDs block

The LEDs answer of the examples holds the 4 logical bytes `10 06 00 3F`:

- *Bank/Util and position* `10`: Bank/Util `1`, position `0`.
- *Left digit* `06`: a `1`.
- *Centre digit* `00`: a blank digit.
- *Right digit* `3F`: a `0`.

The block reports the display; a host reads it to follow the front panel.
