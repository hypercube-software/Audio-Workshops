#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The algorithms", l: "chap-algorithms")

The 28 algorithms follow, in the order of the field. The official software editor names them; the table gives their
names, and the sections below keep the short code.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto),
    head([*Index*], [*Name*], [*Descriptor*], [*Phases*], [*Products*], [*Outputs*]),
    [`0`], [FM1 - Frequency modulation], [`386F`], [4], [3], [1],
    [`1`], [FM2 - Frequency modulation], [`38B7`], [4], [3], [1],
    [`2`], [FM3 - Frequency modulation], [`38FF`], [4], [2], [2],
    [`3`], [FM4 - Frequency modulation], [`3947`], [5], [2], [3],
    [`4`], [PM1 - Phase modulation], [`398F`], [4], [3], [1],
    [`5`], [PM2 - Phase modulation], [`39D7`], [4], [3], [1],
    [`6`], [PM3 - Phase modulation], [`3A1F`], [4], [2], [2],
    [`7`], [PM4 - Phase modulation], [`3A67`], [5], [2], [3],
    [`8`], [PMFM1 - Phase and frequency modulation], [`3AAF`], [4], [3], [1],
    [`9`], [PMFM2 - Phase and frequency modulation], [`3AF7`], [4], [3], [1],
    [`10`], [PMFM3 - Phase and frequency modulation], [`3B3F`], [4], [2], [2],
    [`11`], [PMFM4 - Phase and frequency modulation], [`3B87`], [5], [2], [3],
    [`12`], [Waves 1 - 3 parallel], [`3BCF`], [3], [0], [3],
    [`13`], [Waves 2 - FM, 2 into 1], [`3C17`], [3], [1], [2],
    [`14`], [Waves 3 - PM, 2 into 1], [`3C5F`], [3], [1], [2],
    [`15`], [Shaper 1 - 2 waveshapers], [`3CA7`], [4], [2], [2],
    [`16`], [Shaper 2 - FM into a waveshaper], [`3CEF`], [3], [2], [2],
    [`17`], [Shaper 3 - PM into a waveshaper], [`3D37`], [3], [2], [2],
    [`18`], [Formant], [`3D7F`], [3], [2], [2],
    [`19`], [Amplitude modulation], [`3DCB`], [4], [2], [2],
    [`20`], [Width modulation], [`3E13`], [2], [0], [2],
    [`21`], [Flutes], [`3E5F`], [4], [0], [4],
    [`22`], [Feedback 1], [`3EA7`], [2], [2], [2],
    [`23`], [Feedback 2], [`3EEF`], [2], [2], [2],
    [`24`], [Feedback + width modulation], [`3FDB`], [2], [1], [2],
    [`25`], [VOSIM], [`3F87`], [2], [2], [1],
    [`26`], [Phase modulation + noise], [`3F37`], [4], [3], [2],
    [`27`], [Phase modulation + feedback], [`4027`], [4], [3], [1],
  ),
  caption: [The 28 algorithms of the EVS-1],
)

== FM1

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/01-fm1.svg", width: 100%),
    caption: [FM1],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *FM1 - Frequency modulation.* A chain of 4 operators: OSC4 modulates OSC3, which modulates OSC2, which modulates OSC1. OSC4 feeds back on itself, and the output is taken after OSC1.

    Index `0`, descriptor `386F`: 4 phase loads, 3 products, 1 output; 3 frequency modulations; outputs: dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x7]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 0002 */ d->b = d->dram[0x6];                                       /* increment */
    /* 0003 */ d->dram[0x7] = d->a + d->b;                                /* phase += increment */
    /* 0004 */ d->y = d->dram[0xE]; d->x = d->wave;                       /* multiplier operands */

    /* 0005 */ d->a = d->dram[0x5]; set_phi(d, d->a);                     /* load the phase */
    /* 0006 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0007 */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 0008 */ d->a = d->dram[0x4];                                       /* increment */
    /* 0009 */ d->dram[0x5] = d->a + d->b;                                /* phase += increment + modulation */
    /* 000A */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;  /* multiplier operands */
    /* 000B */ d->a = d->dram[0xD];                                       /* increment */
    /* 000C */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */

    /* 000D */ d->a = d->dram[0x3]; set_phi(d, d->a);                     /* load the phase */
    /* 000E */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 000F */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 0010 */ d->a = d->dram[0x2];                                       /* increment */
    /* 0011 */ d->dram[0x3] = d->a + d->b;                                /* phase += increment + modulation */
    /* 0012 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;  /* multiplier operands */
    /* 0013 */ d->a = d->dram[0xB];                                       /* increment */
    /* 0014 */ d->dram[0xA] = d->a + d->b;                                /* accumulator + operand, +USP */

    /* 0015 */ d->a = d->dram[0x1]; set_phi(d, d->a);                     /* load the phase */
    /* 0016 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0017 */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 0018 */ d->a = d->dram[0x0];                                       /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                /* phase += increment + modulation */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;  /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                       /* increment */
    /* 001C */ d->dram[0x8] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001D */ d->acc += d->x * d->y;                                     /* output += X * Y */
```
]

== FM2

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/02-fm2.svg", width: 100%),
    caption: [FM2],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *FM2 - Frequency modulation.* OSC3 and OSC4 both modulate OSC2, and OSC2 modulates OSC1. 1 output.

    Index `1`, descriptor `38B7`: 4 phase loads, 3 products, 1 output; 2 frequency modulations; outputs: dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->a = d->dram[0x5]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 0001 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0002 */ d->dram[0x5] = d->a + d->b;                                /* phase += increment */
    /* 0003 */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;  /* multiplier operands */
    /* 0004 */ d->a = d->dram[0xD];                                       /* increment */
    /* 0005 */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */

    /* 0006 */ d->a = d->dram[0x7]; set_phi(d, d->a);                     /* load the phase */
    /* 0007 */ d->b = d->dram[0x6];                                       /* increment */
    /* 0008 */ d->dram[0x7] = d->a + d->b;                                /* phase += increment */
    /* 0009 */ d->a = d->x * d->y;                                        /* product X * Y */
    /* 000A */ d->y = d->dram[0xE]; d->x = d->wave;                       /* multiplier operands, +USP */
    /* 000C */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 000D */ d->b = d->a + d->b;                                        /* phase + modulation */

    /* 000E */ d->a = d->dram[0x3]; set_phi(d, d->a);                     /* load the phase */
    /* 000F */ d->b = d->a + d->b;                                        /* sum */
    /* 0010 */ d->a = d->dram[0x2];                                       /* increment */
    /* 0011 */ d->dram[0x3] = d->a + d->b;                                /* phase += increment + modulation */
    /* 0012 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;  /* multiplier operands */
    /* 0013 */ d->a = d->dram[0xB];                                       /* increment */
    /* 0014 */ d->dram[0xA] = d->a + d->b;                                /* accumulator + operand, +USP */

    /* 0015 */ d->a = d->dram[0x1]; set_phi(d, d->a);                     /* load the phase */
    /* 0016 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0017 */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 0018 */ d->a = d->dram[0x0];                                       /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                /* phase += increment + modulation */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;  /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                       /* increment */
    /* 001C */ d->dram[0x8] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001D */ d->acc += d->x * d->y;                                     /* output += X * Y */

    /* 1 remaining instruction(s) with no effect */
```
]

== FM3

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/03-fm3.svg", width: 100%),
    caption: [FM3],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *FM3 - Frequency modulation.* 2 pairs in parallel: OSC2 modulates OSC1, and OSC4 modulates OSC3. 2 outputs.

    Index `2`, descriptor `38FF`: 4 phase loads, 2 products, 2 outputs; 2 frequency modulations; outputs: dram[C] × phase 5, dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                         /* multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x7]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 0002 */ d->b = d->dram[0x6];                                         /* increment */
    /* 0003 */ d->dram[0x7] = d->a + d->b;                                  /* phase += increment */
    /* 0004 */ d->a = d->dram[0xE]; d->y = d->dram[0xE]; d->x = d->wave;    /* multiplier operands */

    /* 0005 */ d->a = d->dram[0x5]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 0006 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0007 */ d->b = d->a + d->b;                                          /* phase + modulation */
    /* 0008 */ d->a = d->dram[0x4];                                         /* increment */
    /* 0009 */ d->dram[0x5] = d->a + d->b;                                  /* phase += increment + modulation */
    /* 000A */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;    /* multiplier operands */
    /* 000B */ d->a = d->dram[0xD];                                         /* increment */
    /* 000C */ d->bus = d->a + d->b; d->b = d->bus; d->dram[0xC] = d->bus;  /* accumulator + operand, +USP */

    /* 000D */ d->a = d->dram[0x3]; set_phi(d, d->a); d->acc += d->x * d->y;  /* load the phase, output += X * Y, +USP */
    /* 000E */ d->b = d->dram[0x2];                                         /* increment */
    /* 000F */ d->dram[0x3] = d->a + d->b;                                  /* phase += increment */
    /* 0010 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;    /* multiplier operands */
    /* 0011 */ d->a = d->dram[0xB];                                         /* increment */
    /* 0012 */ d->bus = d->a + d->b; d->b = d->bus; d->dram[0xA] = d->bus;  /* accumulator + operand, +USP */

    /* 0013 */ d->a = d->dram[0x1]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 0014 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0015 */ d->b = d->a + d->b;                                          /* phase + modulation */
    /* 0016 */ d->a = d->dram[0x0];                                         /* increment */
    /* 0017 */ d->dram[0x1] = d->a + d->b;                                  /* phase += increment + modulation */
    /* 0018 */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;    /* multiplier operands */
    /* 0019 */ d->a = d->dram[0x9];                                         /* increment */
    /* 001A */ d->bus = d->a + d->b; d->b = d->bus; d->dram[0x8] = d->bus;  /* accumulator + operand, +USP */
    /* 001B */ d->acc += d->x * d->y;                                       /* output += X * Y */

    /* 2 remaining instruction(s) with no effect */
```
]

== FM4

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/04-fm4.svg", width: 100%),
    caption: [FM4],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *FM4 - Frequency modulation.* OSC4 modulates OSC3 and OSC2, and OSC2 modulates OSC1. 3 outputs (OSC1, OSC2, OSC3).

    Index `3`, descriptor `3947`: 5 phase loads, 2 products, 3 outputs; 2 frequency modulations; outputs: dram[C] × phase 5, dram[A] × phase 3, dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ set_phi(d, d->dram[0x7]);                                    /* load the phase, +USP */
    /* 0001 */ d->y = d->dram[0xF]; d->x = d->wave;                         /* multiplier operands, +USP */
    /* 0002 */ d->y = d->dram[0xE]; d->x = d->wave;                         /* multiplier operands */

    /* 0003 */ d->a = d->dram[0x5]; set_phi(d, d->a);                       /* load the phase */
    /* 0004 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0005 */ d->b = d->a + d->b;                                          /* phase + modulation */
    /* 0006 */ d->a = d->dram[0x4];                                         /* increment */
    /* 0007 */ d->dram[0x5] = d->a + d->b;                                  /* phase += increment + modulation */
    /* 0008 */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;    /* multiplier operands */
    /* 0009 */ d->a = d->dram[0xD];                                         /* increment */
    /* 000A */ d->dram[0xC] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 000B */ d->a = d->dram[0x7]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 000C */ d->b = d->dram[0x6]; d->acc += d->x * d->y;                  /* output += X * Y */
    /* 000D */ d->dram[0x7] = d->a + d->b;                                  /* phase += increment */
    /* 000E */ d->y = d->dram[0xE]; d->x = d->wave;                         /* multiplier operands */

    /* 000F */ d->a = d->dram[0x3]; set_phi(d, d->a);                       /* load the phase */
    /* 0010 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0011 */ d->b = d->a + d->b;                                          /* phase + modulation */
    /* 0012 */ d->a = d->dram[0x2];                                         /* increment */
    /* 0013 */ d->dram[0x3] = d->a + d->b;                                  /* phase += increment + modulation */
    /* 0014 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;    /* multiplier operands */
    /* 0015 */ d->a = d->dram[0xB];                                         /* increment */
    /* 0016 */ d->dram[0xA] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 0017 */ d->a = d->dram[0x1]; set_phi(d, d->a); d->acc += d->x * d->y;  /* load the phase, output += X * Y */
    /* 0018 */ d->b = d->dram[0x0];                                         /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                  /* phase += increment */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;    /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                         /* operand */
    /* 001D */ d->dram[0x8] = d->a + d->b; d->acc += d->x * d->y;           /* accumulator + operand, output += X * Y, +USP */

    /* 1 remaining instruction(s) with no effect */
```
]

== PM1

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/05-pm1.svg", width: 100%),
    caption: [PM1],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *PM1 - Phase modulation.* The chain of FM1, with the modulation entering the phase register instead of the accumulator: OSC4 → OSC3 → OSC2 → OSC1.

    Index `4`, descriptor `398F`: 4 phase loads, 3 products, 1 output; 3 phase modulations; outputs: dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x7]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 0002 */ d->b = d->dram[0x6];                                       /* increment */
    /* 0003 */ d->dram[0x7] = d->a + d->b;                                /* phase += increment */
    /* 0004 */ d->y = d->dram[0xE]; d->x = d->wave;                       /* multiplier operands */
    /* 0005 */ d->a = d->dram[0x5];                                       /* operand */
    /* 0006 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0007 */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0008 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0009 */ d->dram[0x5] = d->a + d->b;                                /* phase += increment */
    /* 000A */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;  /* multiplier operands */
    /* 000B */ d->a = d->dram[0xD];                                       /* increment */
    /* 000C */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 000D */ d->a = d->dram[0x3];                                       /* operand */
    /* 000E */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 000F */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0010 */ d->b = d->dram[0x2];                                       /* increment */
    /* 0011 */ d->dram[0x3] = d->a + d->b;                                /* phase += increment */
    /* 0012 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;  /* multiplier operands */
    /* 0013 */ d->a = d->dram[0xB];                                       /* increment */
    /* 0014 */ d->dram[0xA] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0015 */ d->a = d->dram[0x1];                                       /* operand */
    /* 0016 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0017 */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0018 */ d->b = d->dram[0x0];                                       /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                /* phase += increment */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;  /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                       /* increment */
    /* 001C */ d->dram[0x8] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001D */ d->acc += d->x * d->y;                                     /* output += X * Y */
```
]

== PM2

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/06-pm2.svg", width: 100%),
    caption: [PM2],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *PM2 - Phase modulation.* OSC3 and OSC4 modulate OSC2, and OSC2 modulates OSC1; phase modulation.

    Index `5`, descriptor `39D7`: 4 phase loads, 3 products, 1 output; 1 phase modulation and 1 frequency modulation; outputs: dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->a = d->dram[0x5]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 0001 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0002 */ d->dram[0x5] = d->a + d->b;                                /* phase += increment */
    /* 0003 */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;  /* multiplier operands */
    /* 0004 */ d->a = d->dram[0xD];                                       /* increment */
    /* 0005 */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */

    /* 0006 */ d->a = d->dram[0x7]; set_phi(d, d->a);                     /* load the phase */
    /* 0007 */ d->b = d->dram[0x6];                                       /* increment */
    /* 0008 */ d->dram[0x7] = d->a + d->b;                                /* phase += increment */
    /* 0009 */ d->a = d->x * d->y;                                        /* product X * Y */
    /* 000A */ d->y = d->dram[0xE]; d->x = d->wave;                       /* multiplier operands, +USP */
    /* 000C */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 000D */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 000E */ d->a = d->dram[0x3];                                       /* operand */
    /* 000F */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0010 */ d->b = d->dram[0x2];                                       /* increment */
    /* 0011 */ d->dram[0x3] = d->a + d->b;                                /* phase += increment */
    /* 0012 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;  /* multiplier operands */
    /* 0013 */ d->a = d->dram[0xB];                                       /* increment */
    /* 0014 */ d->dram[0xA] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0015 */ d->a = d->dram[0x1];                                       /* operand */
    /* 0016 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0017 */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0018 */ d->b = d->dram[0x0];                                       /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                /* phase += increment */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;  /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                       /* increment */
    /* 001C */ d->dram[0x8] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001D */ d->acc += d->x * d->y;                                     /* output += X * Y */

    /* 1 remaining instruction(s) with no effect */
```
]

== PM3

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/07-pm3.svg", width: 100%),
    caption: [PM3],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *PM3 - Phase modulation.* 2 pairs in parallel, OSC2 → OSC1 and OSC4 → OSC3; phase modulation.

    Index `6`, descriptor `3A1F`: 4 phase loads, 2 products, 2 outputs; 2 frequency modulations; outputs: dram[C] × phase 5, dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->a = d->dram[0x7]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 0001 */ d->b = d->dram[0x6];                                         /* operand */
    /* 0002 */ d->y = d->dram[0xE]; d->x = d->wave;                         /* multiplier operands, +USP */
    /* 0003 */ d->dram[0x7] = d->a + d->b;                                  /* phase += increment */
    /* 0004 */ d->a = d->x * d->y; d->b = d->x * d->y;                      /* product X * Y */
    /* 0005 */ d->b = d->a + d->b;                                          /* phase + modulation */
    /* 0006 */ d->a = d->dram[0x5];                                         /* operand */
    /* 0007 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0008 */ d->b = d->dram[0x4];                                         /* increment */
    /* 0009 */ d->dram[0x5] = d->a + d->b;                                  /* phase += increment */
    /* 000A */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;    /* multiplier operands */
    /* 000B */ d->a = d->dram[0xD];                                         /* increment */
    /* 000C */ d->dram[0xC] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 000D */ d->a = d->dram[0x3]; set_phi(d, d->a); d->acc += d->x * d->y;  /* load the phase, output += X * Y */
    /* 000E */ d->b = d->dram[0x2];                                         /* increment */
    /* 000F */ d->dram[0x3] = d->a + d->b;                                  /* phase += increment */
    /* 0010 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;    /* multiplier operands */
    /* 0011 */ d->a = d->dram[0xB];                                         /* increment */
    /* 0012 */ d->dram[0xA] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 0013 */ d->a = d->x * d->y; d->b = d->x * d->y;                      /* product X * Y */
    /* 0014 */ d->b = d->a + d->b;                                          /* phase + modulation */
    /* 0015 */ d->a = d->dram[0x1];                                         /* operand */
    /* 0016 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0017 */ d->b = d->dram[0x0];                                         /* increment */
    /* 0018 */ d->dram[0x1] = d->a + d->b;                                  /* phase += increment */
    /* 0019 */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;    /* multiplier operands */
    /* 001A */ d->a = d->dram[0x9];                                         /* increment */
    /* 001B */ d->dram[0x8] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 001C */ d->acc += d->x * d->y;                                       /* output += X * Y */

    /* 1 remaining instruction(s) with no effect */
```
]

== PM4

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/08-pm4.svg", width: 100%),
    caption: [PM4],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *PM4 - Phase modulation.* OSC4 modulates OSC3 and OSC2, and OSC2 modulates OSC1; phase modulation.

    Index `7`, descriptor `3A67`: 5 phase loads, 2 products, 3 outputs; 2 phase modulations; outputs: dram[C] × phase 5, dram[A] × phase 3, dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ set_phi(d, d->dram[0x7]);                                    /* load the phase, +USP */
    /* 0001 */ d->y = d->dram[0xF]; d->x = d->wave;                         /* multiplier operands, +USP */
    /* 0002 */ d->y = d->dram[0xE]; d->x = d->wave;                         /* multiplier operands */
    /* 0003 */ d->a = d->dram[0x5];                                         /* operand */
    /* 0004 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0005 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0006 */ d->b = d->dram[0x4];                                         /* increment */
    /* 0007 */ d->dram[0x5] = d->a + d->b;                                  /* phase += increment */
    /* 0008 */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;    /* multiplier operands */
    /* 0009 */ d->a = d->dram[0xD];                                         /* increment */
    /* 000A */ d->dram[0xC] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 000B */ d->a = d->dram[0x7]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 000C */ d->b = d->dram[0x6]; d->acc += d->x * d->y;                  /* output += X * Y */
    /* 000D */ d->dram[0x7] = d->a + d->b;                                  /* phase += increment */
    /* 000E */ d->y = d->dram[0xE]; d->x = d->wave;                         /* multiplier operands */
    /* 000F */ d->a = d->dram[0x3];                                         /* operand */
    /* 0010 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0011 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0012 */ d->b = d->dram[0x2];                                         /* increment */
    /* 0013 */ d->dram[0x3] = d->a + d->b;                                  /* phase += increment */
    /* 0014 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;    /* multiplier operands */
    /* 0015 */ d->a = d->dram[0xB];                                         /* increment */
    /* 0016 */ d->dram[0xA] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 0017 */ d->a = d->dram[0x1]; set_phi(d, d->a); d->acc += d->x * d->y;  /* load the phase, output += X * Y */
    /* 0018 */ d->b = d->dram[0x0];                                         /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                  /* phase += increment */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;    /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                         /* operand */
    /* 001D */ d->dram[0x8] = d->a + d->b; d->acc += d->x * d->y;           /* accumulator + operand, output += X * Y, +USP */

    /* 1 remaining instruction(s) with no effect */
```
]

== PMFM1

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/09-pmfm1.svg", width: 100%),
    caption: [PMFM1],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *PMFM1 - Phase and frequency modulation.* A chain of 4 operators: the first 2 stages modulate the phase, and the last one the frequency of the output operator.

    Index `8`, descriptor `3AAF`: 4 phase loads, 3 products, 1 output; 2 phase modulations and 1 frequency modulation; outputs: dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x7]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 0002 */ d->b = d->dram[0x6];                                       /* increment */
    /* 0003 */ d->dram[0x7] = d->a + d->b;                                /* phase += increment */
    /* 0004 */ d->y = d->dram[0xE]; d->x = d->wave;                       /* multiplier operands */
    /* 0005 */ d->a = d->dram[0x5];                                       /* operand */
    /* 0006 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0007 */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0008 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0009 */ d->dram[0x5] = d->a + d->b;                                /* phase += increment */
    /* 000A */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;  /* multiplier operands */
    /* 000B */ d->a = d->dram[0xD];                                       /* increment */
    /* 000C */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 000D */ d->a = d->dram[0x3];                                       /* operand */
    /* 000E */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 000F */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0010 */ d->b = d->dram[0x2];                                       /* increment */
    /* 0011 */ d->dram[0x3] = d->a + d->b;                                /* phase += increment */
    /* 0012 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;  /* multiplier operands */
    /* 0013 */ d->a = d->dram[0xB];                                       /* increment */
    /* 0014 */ d->dram[0xA] = d->a + d->b;                                /* accumulator + operand, +USP */

    /* 0015 */ d->a = d->dram[0x1]; set_phi(d, d->a);                     /* load the phase */
    /* 0016 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0017 */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 0018 */ d->a = d->dram[0x0];                                       /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                /* phase += increment + modulation */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;  /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                       /* increment */
    /* 001C */ d->dram[0x8] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001D */ d->acc += d->x * d->y;                                     /* output += X * Y */
```
]

== PMFM2

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/10-pmfm2.svg", width: 100%),
    caption: [PMFM2],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *PMFM2 - Phase and frequency modulation.* OSC3 and OSC4 modulate OSC2, and OSC2 modulates OSC1; both kinds of modulation are used (see the stages).

    Index `9`, descriptor `3AF7`: 4 phase loads, 3 products, 1 output; 2 frequency modulations; outputs: dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->a = d->dram[0x5]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 0001 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0002 */ d->dram[0x5] = d->a + d->b;                                /* phase += increment */
    /* 0003 */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;  /* multiplier operands */
    /* 0004 */ d->a = d->dram[0xD];                                       /* increment */
    /* 0005 */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */

    /* 0006 */ d->a = d->dram[0x7]; set_phi(d, d->a);                     /* load the phase */
    /* 0007 */ d->b = d->dram[0x6];                                       /* increment */
    /* 0008 */ d->dram[0x7] = d->a + d->b;                                /* phase += increment */
    /* 0009 */ d->a = d->x * d->y;                                        /* product X * Y */
    /* 000A */ d->y = d->dram[0xE]; d->x = d->wave;                       /* multiplier operands, +USP */
    /* 000C */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 000D */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 000E */ d->a = d->dram[0x3];                                       /* operand */
    /* 000F */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0010 */ d->b = d->dram[0x2];                                       /* increment */
    /* 0011 */ d->dram[0x3] = d->a + d->b;                                /* phase += increment */
    /* 0012 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;  /* multiplier operands */
    /* 0013 */ d->a = d->dram[0xB];                                       /* increment */
    /* 0014 */ d->dram[0xA] = d->a + d->b;                                /* accumulator + operand, +USP */

    /* 0015 */ d->a = d->dram[0x1]; set_phi(d, d->a);                     /* load the phase */
    /* 0016 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0017 */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 0018 */ d->a = d->dram[0x0];                                       /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                /* phase += increment + modulation */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;  /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                       /* increment */
    /* 001C */ d->dram[0x8] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001D */ d->acc += d->x * d->y;                                     /* output += X * Y */

    /* 1 remaining instruction(s) with no effect */
```
]

== PMFM3

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/11-pmfm3.svg", width: 100%),
    caption: [PMFM3],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *PMFM3 - Phase and frequency modulation.* 2 pairs in parallel, OSC2 → OSC1 and OSC4 → OSC3.

    Index `10`, descriptor `3B3F`: 4 phase loads, 2 products, 2 outputs; 2 frequency modulations; outputs: dram[C] × phase 5, dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                         /* multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x7]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 0002 */ d->b = d->dram[0x6];                                         /* increment */
    /* 0003 */ d->dram[0x7] = d->a + d->b;                                  /* phase += increment */
    /* 0004 */ d->a = d->dram[0xE]; d->y = d->dram[0xE]; d->x = d->wave;    /* multiplier operands */

    /* 0005 */ d->a = d->dram[0x5]; set_phi(d, d->a);                       /* load the phase */
    /* 0006 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0007 */ d->b = d->a + d->b;                                          /* phase + modulation */
    /* 0008 */ d->a = d->dram[0x4];                                         /* increment */
    /* 0009 */ d->dram[0x5] = d->a + d->b;                                  /* phase += increment + modulation */
    /* 000A */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;    /* multiplier operands */
    /* 000B */ d->a = d->dram[0xD];                                         /* increment */
    /* 000C */ d->dram[0xC] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 000D */ d->a = d->dram[0x3]; set_phi(d, d->a); d->acc += d->x * d->y;  /* load the phase, output += X * Y */
    /* 000E */ d->b = d->dram[0x2];                                         /* increment */
    /* 000F */ d->dram[0x3] = d->a + d->b;                                  /* phase += increment */
    /* 0010 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;    /* multiplier operands */
    /* 0011 */ d->a = d->dram[0xB];                                         /* increment */
    /* 0012 */ d->dram[0xA] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 0013 */ d->a = d->x * d->y; d->b = d->x * d->y;                      /* product X * Y */
    /* 0014 */ d->bus = d->a + d->b; d->a = d->bus; d->b = d->bus;          /* phase + modulation */
    /* 0015 */ d->b = d->a + d->b;                                          /* sum */
    /* 0016 */ d->a = d->dram[0x1];                                         /* operand */
    /* 0017 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0018 */ d->b = d->dram[0x0];                                         /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                  /* phase += increment */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;    /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                         /* increment */
    /* 001C */ d->dram[0x8] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 001D */ d->acc += d->x * d->y;                                       /* output += X * Y */
```
]

== PMFM4

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/12-pmfm4.svg", width: 100%),
    caption: [PMFM4],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *PMFM4 - Phase and frequency modulation.* OSC4 modulates OSC3 and OSC2, and OSC2 modulates OSC1; phase, then frequency.

    Index `11`, descriptor `3B87`: 5 phase loads, 2 products, 3 outputs; 1 phase modulation and 1 frequency modulation; outputs: dram[C] × phase 5, dram[A] × phase 3, dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ set_phi(d, d->dram[0x7]);                                    /* load the phase, +USP */
    /* 0001 */ d->y = d->dram[0xF]; d->x = d->wave;                         /* multiplier operands, +USP */
    /* 0002 */ d->y = d->dram[0xE]; d->x = d->wave;                         /* multiplier operands */
    /* 0003 */ d->a = d->dram[0x5];                                         /* operand */
    /* 0004 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0005 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0006 */ d->b = d->dram[0x4];                                         /* increment */
    /* 0007 */ d->dram[0x5] = d->a + d->b;                                  /* phase += increment */
    /* 0008 */ d->b = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;    /* multiplier operands */
    /* 0009 */ d->a = d->dram[0xD];                                         /* increment */
    /* 000A */ d->dram[0xC] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 000B */ d->a = d->dram[0x7]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 000C */ d->b = d->dram[0x6]; d->acc += d->x * d->y;                  /* output += X * Y */
    /* 000D */ d->dram[0x7] = d->a + d->b;                                  /* phase += increment */
    /* 000E */ d->y = d->dram[0xE]; d->x = d->wave;                         /* multiplier operands */

    /* 000F */ d->a = d->dram[0x3]; set_phi(d, d->a);                       /* load the phase */
    /* 0010 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0011 */ d->b = d->a + d->b;                                          /* phase + modulation */
    /* 0012 */ d->a = d->dram[0x2];                                         /* increment */
    /* 0013 */ d->dram[0x3] = d->a + d->b;                                  /* phase += increment + modulation */
    /* 0014 */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;    /* multiplier operands */
    /* 0015 */ d->a = d->dram[0xB];                                         /* increment */
    /* 0016 */ d->dram[0xA] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 0017 */ d->a = d->dram[0x1]; set_phi(d, d->a); d->acc += d->x * d->y;  /* load the phase, output += X * Y */
    /* 0018 */ d->b = d->dram[0x0];                                         /* increment */
    /* 0019 */ d->dram[0x1] = d->a + d->b;                                  /* phase += increment */
    /* 001A */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;    /* multiplier operands */
    /* 001B */ d->a = d->dram[0x9];                                         /* operand */
    /* 001D */ d->dram[0x8] = d->a + d->b; d->acc += d->x * d->y;           /* accumulator + operand, output += X * Y, +USP */

    /* 1 remaining instruction(s) with no effect */
```
]

== WAVES 1

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/13-waves1.svg", width: 100%),
    caption: [WAVES 1],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Waves 1 - 3 parallel.* 3 independent oscillators in parallel, each one with a level and a waveform selector.

    Index `12`, descriptor `3BCF`: 3 phase loads, 0 products, 3 outputs; outputs: dram[2] × phase 1, dram[7] × phase 6, dram[C] × phase B.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `WAVESELECT`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;         /* multiplier operands, +USP */
    /* 0001 */ set_wf(d, d->dram[0x4]);                     /* waveform */

    /* 0002 */ d->a = d->dram[0x1]; set_phi(d, d->a);       /* load the phase */
    /* 0003 */ d->b = d->dram[0x0];                         /* increment */
    /* 0004 */ d->dram[0x1] = d->a + d->b;                  /* phase += increment */
    /* 0005 */ d->a = d->dram[0x2];                         /* operand */
    /* 0006 */ d->b = d->dram[0x3];                         /* increment */
    /* 0007 */ d->dram[0x2] = d->a + d->b;                  /* accumulator + operand, +USP */
    /* 0008 */ d->y = d->dram[0x2]; d->x = d->wave;         /* multiplier operands */
    /* 0009 */ set_wf(d, d->dram[0x9]);                     /* waveform */

    /* 000A */ d->a = d->dram[0x6]; set_phi(d, d->a);       /* load the phase */
    /* 000B */ d->b = d->dram[0x5]; d->acc += d->x * d->y;  /* output += X * Y */
    /* 000C */ d->dram[0x6] = d->a + d->b;                  /* phase += increment */
    /* 000D */ d->a = d->dram[0x7];                         /* operand */
    /* 000E */ d->b = d->dram[0x8];                         /* increment */
    /* 000F */ d->dram[0x7] = d->a + d->b;                  /* accumulator + operand, +USP */
    /* 0010 */ d->y = d->dram[0x7]; d->x = d->wave;         /* multiplier operands */
    /* 0011 */ set_wf(d, d->dram[0xE]);                     /* waveform */

    /* 0012 */ d->a = d->dram[0xB]; set_phi(d, d->a);       /* load the phase */
    /* 0013 */ d->b = d->dram[0xA]; d->acc += d->x * d->y;  /* output += X * Y */
    /* 0014 */ d->dram[0xB] = d->a + d->b;                  /* phase += increment */
    /* 0015 */ d->a = d->dram[0xC];                         /* operand */
    /* 0016 */ d->b = d->dram[0xD];                         /* increment */
    /* 0017 */ d->dram[0xC] = d->a + d->b;                  /* accumulator + operand, +USP */
    /* 0018 */ d->y = d->dram[0xC]; d->x = d->wave;         /* multiplier operands */
    /* 001B */ d->acc += d->x * d->y;                       /* output += X * Y */

    /* 4 remaining instruction(s) with no effect */
```
]

== WAVES 2

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/14-waves2.svg", width: 100%),
    caption: [WAVES 2],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Waves 2 - FM, 2 into 1.* An FM pair OSC2 → OSC1, plus OSC3 in parallel.

    Index `13`, descriptor `3C17`: 3 phase loads, 1 product, 2 outputs; 1 frequency modulation; outputs: dram[7] × phase 6, dram[C] × phase B.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `WAVESELECT`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;         /* multiplier operands, +USP */
    /* 0001 */ set_wf(d, d->dram[0x4]);                     /* waveform */

    /* 0002 */ d->a = d->dram[0x1]; set_phi(d, d->a);       /* load the phase */
    /* 0003 */ d->b = d->dram[0x0];                         /* increment */
    /* 0004 */ d->dram[0x1] = d->a + d->b;                  /* phase += increment */
    /* 0005 */ d->a = d->dram[0x2];                         /* operand */
    /* 0006 */ d->b = d->dram[0x3];                         /* increment */
    /* 0007 */ d->dram[0x2] = d->a + d->b;                  /* accumulator + operand, +USP */
    /* 0008 */ d->y = d->dram[0x2]; d->x = d->wave;         /* multiplier operands */
    /* 0009 */ set_wf(d, d->dram[0x9]);                     /* waveform */

    /* 000A */ d->a = d->dram[0x6]; set_phi(d, d->a);       /* load the phase */
    /* 000B */ d->b = d->x * d->y;                          /* product X * Y */
    /* 000C */ d->b = d->a + d->b;                          /* phase + modulation */
    /* 000D */ d->a = d->dram[0x5];                         /* increment */
    /* 000E */ d->dram[0x6] = d->a + d->b;                  /* phase += increment + modulation */
    /* 000F */ d->a = d->dram[0x7];                         /* operand */
    /* 0010 */ d->b = d->dram[0x8];                         /* increment */
    /* 0011 */ d->dram[0x7] = d->a + d->b;                  /* accumulator + operand, +USP */
    /* 0012 */ d->y = d->dram[0x7]; d->x = d->wave;         /* multiplier operands */
    /* 0013 */ set_wf(d, d->dram[0xE]);                     /* waveform */

    /* 0014 */ d->a = d->dram[0xB]; set_phi(d, d->a);       /* load the phase */
    /* 0015 */ d->b = d->dram[0xA]; d->acc += d->x * d->y;  /* output += X * Y */
    /* 0016 */ d->dram[0xB] = d->a + d->b;                  /* phase += increment */
    /* 0017 */ d->a = d->dram[0xC];                         /* operand */
    /* 0018 */ d->b = d->dram[0xD];                         /* increment */
    /* 0019 */ d->dram[0xC] = d->a + d->b;                  /* accumulator + operand, +USP */
    /* 001A */ d->y = d->dram[0xC]; d->x = d->wave;         /* multiplier operands */
    /* 001D */ d->acc += d->x * d->y;                       /* output += X * Y */

    /* 2 remaining instruction(s) with no effect */
```
]

== WAVES 3

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/15-waves3.svg", width: 100%),
    caption: [WAVES 3],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Waves 3 - PM, 2 into 1.* A PM pair OSC2 → OSC1, plus OSC3 in parallel.

    Index `14`, descriptor `3C5F`: 3 phase loads, 1 product, 2 outputs; 1 frequency modulation; outputs: dram[7] × phase 6, dram[C] × phase B.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `WAVESELECT`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ set_wf(d, d->dram[0x4]);                                   /* waveform */

    /* 0001 */ d->a = d->dram[0x1]; set_phi(d, d->a);                     /* load the phase */
    /* 0002 */ d->b = d->dram[0x0];                                       /* increment */
    /* 0003 */ d->dram[0x1] = d->a + d->b;                                /* phase += increment */
    /* 0004 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */
    /* 0007 */ d->y = d->dram[0x2]; d->x = d->wave;                       /* multiplier operands */
    /* 0008 */ set_wf(d, d->dram[0x9]);                                   /* waveform */
    /* 0009 */ d->a = d->x * d->y; d->b = d->x * d->y;                    /* product X * Y */
    /* 000A */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 000B */ d->a = d->dram[0x6];                                       /* operand */
    /* 000C */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 000D */ d->b = d->dram[0x5];                                       /* increment */
    /* 000E */ d->dram[0x6] = d->a + d->b;                                /* phase += increment */
    /* 000F */ d->a = d->dram[0x2];                                       /* operand */
    /* 0010 */ d->b = d->dram[0x3];                                       /* increment */
    /* 0011 */ d->dram[0x2] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0012 */ d->y = d->dram[0x7]; d->x = d->wave;                       /* multiplier operands */
    /* 0013 */ set_wf(d, d->dram[0xE]);                                   /* waveform */

    /* 0014 */ d->a = d->dram[0xB]; set_phi(d, d->a);                     /* load the phase */
    /* 0015 */ d->b = d->dram[0xA]; d->acc += d->x * d->y;                /* output += X * Y */
    /* 0016 */ d->dram[0xB] = d->a + d->b;                                /* phase += increment */
    /* 0017 */ d->a = d->dram[0x7];                                       /* operand */
    /* 0018 */ d->b = d->dram[0x8];                                       /* increment */
    /* 0019 */ d->dram[0x7] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001A */ d->a = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;  /* multiplier operands */
    /* 001B */ d->b = d->dram[0xD];                                       /* increment */
    /* 001C */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001D */ d->acc += d->x * d->y;                                     /* output += X * Y */

    /* 2 remaining instruction(s) with no effect */
```
]

== SHAPER 1

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/16-shaper1.svg", width: 100%),
    caption: [SHAPER 1],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Shaper 1 - 2 waveshapers.* 2 independent paths OSC → AMP → waveshaper, with a waveform selector.

    Index `15`, descriptor `3CA7`: 4 phase loads, 2 products, 2 outputs; outputs: dram[5] × phase 3, dram[C] × phase A.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `OUT1`, `OUT2`, `SELECT WAVEFORM`, `WAVESHAPING IN`, `WAVESHAPING OUT`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->a = d->dram[0x2]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 0001 */ d->b = d->dram[0x1];                                       /* increment */
    /* 0002 */ d->dram[0x2] = d->a + d->b;                                /* phase += increment */
    /* 0003 */ d->a = d->dram[0x3]; d->y = d->dram[0x3]; d->x = d->wave;  /* multiplier operands */
    /* 0004 */ set_wf(d, d->dram[0x0]);                                   /* waveform */
    /* 0005 */ set_phi(d, d->x * d->y);                                   /* phase = product X * Y */
    /* 0006 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */
    /* 0007 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0008 */ d->dram[0x3] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0009 */ d->a = d->dram[0x5];                                       /* operand */
    /* 000A */ d->b = d->dram[0x6];                                       /* increment */
    /* 000B */ d->dram[0x5] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 000C */ d->y = d->dram[0x5]; d->x = d->wave;                       /* multiplier operands */

    /* 000D */ d->a = d->dram[0x9]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 000E */ d->b = d->dram[0x8];                                       /* increment */
    /* 000F */ d->dram[0x9] = d->a + d->b; d->acc += d->x * d->y;         /* phase += increment, output += X * Y */
    /* 0010 */ d->a = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;  /* multiplier operands */
    /* 0011 */ set_wf(d, d->dram[0x7]);                                   /* waveform */
    /* 0012 */ set_phi(d, d->x * d->y);                                   /* phase = product X * Y */
    /* 0013 */ d->b = d->dram[0xB];                                       /* increment */
    /* 0014 */ d->dram[0xA] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0015 */ d->a = d->dram[0xC];                                       /* operand */
    /* 0016 */ d->b = d->dram[0xD];                                       /* increment */
    /* 0017 */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0019 */ d->y = d->dram[0xC]; d->x = d->wave;                       /* multiplier operands */
    /* 001C */ d->acc += d->x * d->y;                                     /* output += X * Y */

    /* 4 remaining instruction(s) with no effect */
```
]

== SHAPER 2

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/17-shaper2.svg", width: 100%),
    caption: [SHAPER 2],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Shaper 2 - FM into a waveshaper.* An FM stack OSC2 → OSC1 whose output goes through a waveshaper.

    Index `16`, descriptor `3CEF`: 3 phase loads, 2 products, 2 outputs; 1 frequency modulation; outputs: dram[B] × phase A, dram[3] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `SELECT WAVEFORM`, `WAVESHAPING IN`, `WAVESHAPING OUT`, `WSIN`, `WSOUT`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x6]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 0002 */ d->b = d->dram[0x5];                                       /* increment */
    /* 0003 */ d->dram[0x6] = d->a + d->b;                                /* phase += increment */
    /* 0004 */ d->a = d->dram[0x7]; d->y = d->dram[0x7]; d->x = d->wave;  /* multiplier operands */
    /* 0005 */ d->b = d->dram[0x8];                                       /* increment */
    /* 0006 */ d->dram[0x7] = d->a + d->b;                                /* accumulator + operand, +USP */

    /* 0007 */ d->a = d->dram[0xA]; set_phi(d, d->a);                     /* load the phase */
    /* 0008 */ d->b = d->x * d->y;                                        /* product X * Y */
    /* 0009 */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 000A */ d->a = d->dram[0x9];                                       /* increment */
    /* 000B */ d->dram[0xA] = d->a + d->b;                                /* phase += increment + modulation */
    /* 000C */ d->a = d->dram[0xB]; d->y = d->dram[0xB]; d->x = d->wave;  /* multiplier operands */
    /* 000D */ d->b = d->dram[0xC];                                       /* increment */
    /* 000E */ d->dram[0xB] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 000F */ d->b = d->dram[0x2]; d->acc += d->x * d->y;                /* output += X * Y */
    /* 0010 */ d->a = d->dram[0x1]; d->y = d->dram[0x1]; d->x = d->wave;  /* multiplier operands */
    /* 0011 */ set_wf(d, d->dram[0x0]);                                   /* waveform */
    /* 0012 */ set_phi(d, d->x * d->y);                                   /* phase = product X * Y */
    /* 0013 */ d->dram[0x1] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0014 */ d->a = d->dram[0x3];                                       /* operand */
    /* 0015 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0016 */ d->dram[0x3] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0019 */ d->y = d->dram[0x3]; d->x = d->wave;                       /* multiplier operands */
    /* 001C */ d->acc += d->x * d->y;                                     /* output += X * Y */

    /* 5 remaining instruction(s) with no effect */
```
]

== SHAPER 3

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/18-shaper3.svg", width: 100%),
    caption: [SHAPER 3],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Shaper 3 - PM into a waveshaper.* A PM stack OSC2 → OSC1 whose output goes through a waveshaper.

    Index `17`, descriptor `3D37`: 3 phase loads, 2 products, 2 outputs; 1 frequency modulation; outputs: dram[B] × phase A, dram[3] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `SELECT WAVEFORM`, `WAVESHAPING IN`, `WAVESHAPING OUT`, `WSIN`, `WSOUT`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x6]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 0002 */ d->b = d->dram[0x5];                                       /* increment */
    /* 0003 */ d->dram[0x6] = d->a + d->b;                                /* phase += increment */
    /* 0004 */ d->a = d->dram[0x7]; d->y = d->dram[0x7]; d->x = d->wave;  /* multiplier operands */
    /* 0005 */ d->b = d->dram[0x8];                                       /* increment */
    /* 0006 */ d->dram[0x7] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0007 */ d->a = d->x * d->y; d->b = d->x * d->y;                    /* product X * Y */
    /* 0008 */ d->b = d->a + d->b;                                        /* phase + modulation */
    /* 0009 */ d->a = d->dram[0xA];                                       /* operand */
    /* 000A */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 000B */ d->b = d->dram[0x9];                                       /* increment */
    /* 000C */ d->dram[0xA] = d->a + d->b;                                /* phase += increment */
    /* 000D */ d->a = d->dram[0xB]; d->y = d->dram[0xB]; d->x = d->wave;  /* multiplier operands */
    /* 000E */ d->b = d->dram[0xC];                                       /* increment */
    /* 000F */ d->dram[0xB] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0010 */ d->b = d->dram[0x2]; d->acc += d->x * d->y;                /* output += X * Y */
    /* 0011 */ d->a = d->dram[0x1]; d->y = d->dram[0x1]; d->x = d->wave;  /* multiplier operands */
    /* 0012 */ set_wf(d, d->dram[0x0]);                                   /* waveform */
    /* 0013 */ set_phi(d, d->x * d->y);                                   /* phase = product X * Y */
    /* 0014 */ d->dram[0x1] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0015 */ d->a = d->dram[0x3];                                       /* operand */
    /* 0016 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0017 */ d->dram[0x3] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001A */ d->y = d->dram[0x3]; d->x = d->wave;                       /* multiplier operands */
    /* 001D */ d->acc += d->x * d->y;                                     /* output += X * Y */

    /* 4 remaining instruction(s) with no effect */
```
]

== FORMANT

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/19-formant.svg", width: 100%),
    caption: [FORMANT],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Formant.* OSC1 (waveform WAVE1, width WIDTH1) mixed with OSC2 by the ring modulator RING1, then AMP1.

    Index `18`, descriptor `3D7F`: 3 phase loads, 2 products, 2 outputs; 1 frequency modulation; outputs: dram[D] × phase 8, dram[D] × phase 8.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `RING1`, `WAVE1`, `WIDTH1`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0x0]; d->x = d->wave; set_wf(d, d->dram[0x0]);  /* waveform, multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x4]; set_phi(d, d->a);                       /* load the phase */
    /* 0002 */ d->b = d->dram[0x3];                                         /* increment */
    /* 0003 */ d->dram[0x4] = d->a + d->b;                                  /* phase += increment, +USP */
    /* 0004 */ d->a = d->dram[0xE]; d->b = d->dram[0xE];                    /* increment, +USP */
    /* 0005 */ d->dram[0x4] = d->a + d->b;                                  /* phase += increment, +USP */
    /* 0006 */ d->a = d->dram[0x2];                                         /* operand */
    /* 0007 */ d->b = d->dram[0x1];                                         /* increment */
    /* 0008 */ d->dram[0x2] = d->a + d->b;                                  /* accumulator + operand */
    /* 0009 */ d->b = 0; d->a = d->dram[0xE];                               /* B cleared, +USP */
    /* 000A */ d->dram[0x4] = d->a + d->b;                                  /* phase = operand, +USP */
    /* 000B */ d->a = d->dram[0x5]; d->y = d->dram[0x5]; d->x = d->wave;    /* multiplier operands */
    /* 000C */ d->b = d->dram[0x6];                                         /* increment */
    /* 000D */ d->dram[0x5] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 000E */ d->dram[0xD] = d->x * d->y;                                  /* product -> D-RAM */

    /* 000F */ d->a = d->dram[0xA]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 0010 */ d->b = d->dram[0x9];                                         /* operand */
    /* 0011 */ d->y = d->dram[0xB]; d->x = d->wave;                         /* multiplier operands */
    /* 0012 */ d->dram[0xA] = d->a + d->b;                                  /* phase += increment */
    /* 0013 */ d->a = d->x * d->y; d->b = d->x * d->y;                      /* product X * Y */
    /* 0014 */ d->b = d->a + d->b;                                          /* phase + modulation */
    /* 0015 */ d->a = d->dram[0x8];                                         /* operand */
    /* 0016 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0017 */ d->b = d->dram[0x7];                                         /* increment */
    /* 0018 */ d->dram[0x8] = d->a + d->b;                                  /* phase += increment */
    /* 0019 */ d->y = d->dram[0xD]; d->x = d->wave;                         /* multiplier operands */
    /* 001A */ d->a = d->dram[0xB];                                         /* operand */
    /* 001B */ d->b = d->dram[0xC];                                         /* increment */
    /* 001C */ d->dram[0xB] = d->a + d->b; d->acc += d->x * d->y;           /* accumulator + operand, output += X * Y, +USP */
    /* 001D */ d->acc += d->x * d->y;                                       /* output += X * Y */
```
]

== AM

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/20-am.svg", width: 100%),
    caption: [AM],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Amplitude modulation.* OSC1 and OSC2 each pass through a ring modulator (RING1, RING2) and then an amplifier (AMP1, AMP2).

    Index `19`, descriptor `3DCB`: 4 phase loads, 2 products, 2 outputs; outputs: dram[F] × phase 4, dram[F] × phase B.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `RING1`, `RING2`, `WAVE1`, `WAVE2`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;         /* multiplier operands, +USP */
    /* 0001 */ set_wf(d, d->dram[0x0]);                     /* waveform */

    /* 0002 */ d->a = d->dram[0x2]; set_phi(d, d->a);       /* load the phase */
    /* 0003 */ d->b = d->dram[0x1];                         /* increment */
    /* 0004 */ d->dram[0x2] = d->a + d->b;                  /* phase += increment */
    /* 0005 */ d->a = d->dram[0x5];                         /* operand */
    /* 0006 */ d->b = d->dram[0x6];                         /* increment */
    /* 0007 */ d->dram[0x5] = d->a + d->b;                  /* accumulator + operand, +USP */
    /* 0008 */ d->y = d->a + d->b; d->x = d->wave;          /* multiplier operands */

    /* 0009 */ d->a = d->dram[0x4]; set_phi(d, d->a);       /* load the phase, +USP */
    /* 000A */ d->b = d->dram[0x3];                         /* increment */
    /* 000B */ d->dram[0x4] = d->a + d->b;                  /* phase += increment */
    /* 000C */ d->y = d->x * d->y; d->x = d->wave;          /* product -> Y, X = waveform */
    /* 000D */ set_wf(d, d->dram[0x7]);                     /* waveform */

    /* 000E */ d->a = d->dram[0x9]; set_phi(d, d->a);       /* load the phase */
    /* 000F */ d->b = d->dram[0x8]; d->acc += d->x * d->y;  /* output += X * Y */
    /* 0010 */ d->dram[0x9] = d->a + d->b;                  /* phase += increment */
    /* 0011 */ d->a = d->dram[0xC];                         /* operand */
    /* 0012 */ d->b = d->dram[0xD];                         /* increment */
    /* 0013 */ d->dram[0xC] = d->a + d->b;                  /* accumulator + operand, +USP */
    /* 0014 */ d->y = d->a + d->b; d->x = d->wave;          /* multiplier operands */

    /* 0015 */ d->a = d->dram[0xB]; set_phi(d, d->a);       /* load the phase, +USP */
    /* 0016 */ d->b = d->dram[0xA];                         /* increment */
    /* 0017 */ d->dram[0xB] = d->a + d->b;                  /* phase += increment */
    /* 0018 */ d->y = d->x * d->y; d->x = d->wave;          /* product -> Y, X = waveform */
    /* 001B */ d->acc += d->x * d->y;                       /* output += X * Y */

    /* 4 remaining instruction(s) with no effect */
```
]

== WIDTH MODULATION

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/21-widthmod.svg", width: 100%),
    caption: [WIDTH MODULATION],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Width modulation.* 2 paths: width → oscillator → waveshaper → amplifier.

    Index `20`, descriptor `3E13`: 2 phase loads, 0 products, 2 outputs; outputs: dram[5] × phase 4, dram[C] × phase B.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `SELECT WAVEFORM 2`, `WIDTH1`, `WIDTH2`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */
    /* 0001 */ set_wf(d, d->dram[0x0]);                                   /* waveform */

    /* 0002 */ d->a = d->dram[0x4]; set_phi(d, d->a);                     /* load the phase */
    /* 0003 */ d->b = d->dram[0x3];                                       /* increment */
    /* 0004 */ d->dram[0x4] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0005 */ d->a = d->dram[0xE]; d->b = d->dram[0xE];                  /* increment, +USP */
    /* 0006 */ d->dram[0x4] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0007 */ d->a = d->dram[0x2];                                       /* operand */
    /* 0008 */ d->b = d->dram[0x1];                                       /* increment */
    /* 0009 */ d->dram[0x2] = d->a + d->b;                                /* accumulator + operand */
    /* 000A */ d->b = 0; d->a = d->dram[0xE];                             /* B cleared, +USP */
    /* 000B */ d->dram[0x4] = d->a + d->b;                                /* phase = operand, +USP */
    /* 000C */ d->a = d->dram[0x5]; d->y = d->dram[0x5]; d->x = d->wave;  /* multiplier operands */
    /* 000D */ d->b = d->dram[0x6];                                       /* increment */
    /* 000E */ d->dram[0x5] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 000F */ set_wf(d, d->dram[0x7]); d->acc += d->x * d->y;            /* output += X * Y, waveform */

    /* 0010 */ d->a = d->dram[0xB]; set_phi(d, d->a);                     /* load the phase */
    /* 0011 */ d->b = d->dram[0xA];                                       /* increment */
    /* 0012 */ d->dram[0xB] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0013 */ d->a = d->dram[0xE]; d->b = d->dram[0xE];                  /* increment, +USP */
    /* 0014 */ d->dram[0xB] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0015 */ d->a = d->dram[0x9];                                       /* operand */
    /* 0016 */ d->b = d->dram[0x8];                                       /* increment */
    /* 0017 */ d->dram[0x9] = d->a + d->b;                                /* accumulator + operand */
    /* 0018 */ d->b = 0; d->a = d->dram[0xE];                             /* B cleared, +USP */
    /* 0019 */ d->dram[0xB] = d->a + d->b;                                /* phase = operand, +USP */
    /* 001A */ d->a = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;  /* multiplier operands */
    /* 001B */ d->b = d->dram[0xD];                                       /* increment */
    /* 001C */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001D */ d->acc += d->x * d->y;                                     /* output += X * Y */
```
]

== FLUTES

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/22-flutes.svg", width: 100%),
    caption: [FLUTES],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Flutes.* 4 independent oscillators in parallel, 1 level each.

    Index `21`, descriptor `3E5F`: 4 phase loads, 0 products, 4 outputs; outputs: dram[E] × phase 7, dram[C] × phase 5, dram[A] × phase 3, dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                         /* multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x7]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 0002 */ d->b = d->dram[0x6];                                         /* increment */
    /* 0003 */ d->dram[0x7] = d->a + d->b;                                  /* phase += increment */
    /* 0004 */ d->a = d->dram[0xE]; d->y = d->dram[0xE]; d->x = d->wave;    /* multiplier operands */

    /* 0005 */ d->a = d->dram[0x5]; set_phi(d, d->a);                       /* load the phase */
    /* 0006 */ d->b = d->dram[0x4];                                         /* increment */
    /* 0007 */ d->dram[0x5] = d->a + d->b; d->acc += d->x * d->y;           /* phase += increment, output += X * Y */
    /* 0008 */ d->a = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;    /* multiplier operands */
    /* 0009 */ d->b = d->dram[0xD];                                         /* increment */
    /* 000A */ d->dram[0xC] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 000B */ d->a = d->dram[0x3]; set_phi(d, d->a); d->acc += d->x * d->y;  /* load the phase, output += X * Y */
    /* 000C */ d->b = d->dram[0x2];                                         /* increment */
    /* 000D */ d->dram[0x3] = d->a + d->b;                                  /* phase += increment */
    /* 000E */ d->a = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;    /* multiplier operands */
    /* 000F */ d->b = d->dram[0xB];                                         /* increment */
    /* 0010 */ d->dram[0xA] = d->a + d->b;                                  /* accumulator + operand, +USP */

    /* 0011 */ d->a = d->dram[0x1]; set_phi(d, d->a); d->acc += d->x * d->y;  /* load the phase, output += X * Y */
    /* 0012 */ d->b = d->dram[0x0];                                         /* increment */
    /* 0013 */ d->dram[0x1] = d->a + d->b;                                  /* phase += increment */
    /* 0014 */ d->a = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;    /* multiplier operands */
    /* 0015 */ d->b = d->dram[0x9];                                         /* increment */
    /* 0016 */ d->dram[0x8] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 0017 */ d->acc += d->x * d->y;                                       /* output += X * Y */

    /* 6 remaining instruction(s) with no effect */
```
]

== FEEDBACK 1

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/23-feedback1.svg", width: 100%),
    caption: [FEEDBACK 1],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Feedback 1.* 2 oscillators, each one feeding back on its own phase.

    Index `22`, descriptor `3EA7`: 2 phase loads, 2 products, 2 outputs; 1 phase modulation; outputs: dram[3] × phase 2, dram[B] × phase A.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `FB1`, `FB2`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                /* multiplier operands, +USP */
    /* 0001 */ set_wf(d, d->dram[0x0]);                            /* waveform */
    /* 0002 */ d->a = d->dram[0x2];                                /* operand */
    /* 0003 */ d->b = d->dram[0x7];                                /* operand */
    /* 0004 */ set_phi(d, d->a + d->b);                            /* phase + modulation */
    /* 0005 */ d->b = d->dram[0x1];                                /* increment */
    /* 0006 */ d->dram[0x2] = d->a + d->b;                         /* phase += increment */
    /* 0007 */ d->a = d->dram[0x3];                                /* operand */
    /* 0008 */ d->b = d->dram[0x4];                                /* increment */
    /* 0009 */ d->dram[0x3] = d->a + d->b;                         /* accumulator + operand, +USP */
    /* 000A */ d->a = d->dram[0xA];                                /* operand */
    /* 000B */ d->y = d->dram[0x5]; d->x = d->wave;                /* multiplier operands */
    /* 000C */ d->b = d->dram[0xE];                                /* operand */
    /* 000D */ d->dram[0x7] = d->x * d->y;                         /* product -> D-RAM */
    /* 000E */ d->y = d->dram[0x3]; d->x = d->wave;                /* multiplier operands */
    /* 000F */ set_wf(d, d->dram[0x8]);                            /* waveform */
    /* 0010 */ set_phi(d, d->a + d->b);                            /* phase + modulation */
    /* 0011 */ d->b = d->dram[0x9]; d->acc += d->x * d->y;         /* output += X * Y */
    /* 0012 */ d->dram[0xA] = d->a + d->b;                         /* phase += increment */
    /* 0013 */ d->a = d->dram[0xB];                                /* operand */
    /* 0014 */ d->b = d->dram[0xC];                                /* increment */
    /* 0015 */ d->dram[0xB] = d->a + d->b;                         /* accumulator + operand, +USP */
    /* 0017 */ d->y = d->dram[0xD]; d->x = d->wave;                /* multiplier operands */
    /* 0019 */ d->dram[0xE] = d->x * d->y;                         /* product -> D-RAM */
    /* 001A */ d->y = d->dram[0xB]; d->x = d->wave;                /* multiplier operands */
    /* 001B */ d->a = d->dram[0x5];                                /* operand */
    /* 001C */ d->b = d->dram[0x6];                                /* increment */
    /* 001D */ d->dram[0x5] = d->a + d->b; d->acc += d->x * d->y;  /* accumulator + operand, output += X * Y, +USP */

    /* 2 remaining instruction(s) with no effect */
```
]

== FEEDBACK 2

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/24-feedback2.svg", width: 100%),
    caption: [FEEDBACK 2],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Feedback 2.* 2 oscillators with crossed feedback.

    Index `23`, descriptor `3EEF`: 2 phase loads, 2 products, 2 outputs; 1 phase modulation; outputs: dram[3] × phase 2, dram[B] × phase A.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `FB1`, `FB2`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */
    /* 0001 */ set_wf(d, d->dram[0x0]);                                   /* waveform */
    /* 0002 */ d->a = d->dram[0x2];                                       /* operand */
    /* 0003 */ d->b = d->dram[0xE];                                       /* operand */
    /* 0004 */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0005 */ d->b = d->dram[0x1];                                       /* increment */
    /* 0006 */ d->dram[0x2] = d->a + d->b;                                /* phase += increment */
    /* 0007 */ d->a = d->dram[0x3];                                       /* operand */
    /* 0008 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0009 */ d->dram[0x3] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 000A */ d->a = d->dram[0xA];                                       /* operand */
    /* 000B */ d->y = d->dram[0x5]; d->x = d->wave;                       /* multiplier operands */
    /* 000C */ d->b = d->dram[0x7];                                       /* operand */
    /* 000D */ d->dram[0x7] = d->x * d->y;                                /* product -> D-RAM */
    /* 000E */ d->y = d->dram[0x3]; d->x = d->wave;                       /* multiplier operands */
    /* 000F */ set_wf(d, d->dram[0x8]);                                   /* waveform */
    /* 0010 */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0011 */ d->b = d->dram[0x9]; d->acc += d->x * d->y;                /* output += X * Y */
    /* 0012 */ d->dram[0xA] = d->a + d->b;                                /* phase += increment */
    /* 0013 */ d->a = d->dram[0xB];                                       /* operand */
    /* 0014 */ d->b = d->dram[0xC];                                       /* increment */
    /* 0015 */ d->dram[0xB] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0017 */ d->a = d->dram[0xD]; d->y = d->dram[0xD]; d->x = d->wave;  /* multiplier operands */
    /* 0019 */ d->dram[0xE] = d->x * d->y;                                /* product -> D-RAM */
    /* 001A */ d->y = d->dram[0xB]; d->x = d->wave;                       /* multiplier operands */
    /* 001B */ d->a = d->dram[0x5];                                       /* operand */
    /* 001C */ d->b = d->dram[0x6];                                       /* increment */
    /* 001D */ d->dram[0x5] = d->a + d->b; d->acc += d->x * d->y;         /* accumulator + operand, output += X * Y, +USP */

    /* 2 remaining instruction(s) with no effect */
```
]

== FB + WIDTH MOD

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/25-fbwidthmod.svg", width: 100%),
    caption: [FB + WIDTH MOD],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Feedback + width modulation.* OSC1 feeds back on itself; OSC2 uses width modulation.

    Index `24`, descriptor `3FDB`: 2 phase loads, 1 product, 2 outputs; outputs: dram[3] × phase 2, dram[C] × phase B.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `FB1`, `WAVE1`, `WAVE2`, `WIDTH2`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */
    /* 0001 */ set_wf(d, d->dram[0x0]);                                   /* waveform */
    /* 0002 */ d->a = d->dram[0x2];                                       /* operand */
    /* 0003 */ d->b = d->dram[0x6];                                       /* operand */
    /* 0004 */ set_phi(d, d->a + d->b);                                   /* phase + modulation */
    /* 0005 */ d->b = d->dram[0x1];                                       /* increment */
    /* 0006 */ d->dram[0x2] = d->a + d->b;                                /* phase += increment */
    /* 0007 */ d->a = d->dram[0x3];                                       /* operand */
    /* 0008 */ d->b = d->dram[0x4];                                       /* increment */
    /* 0009 */ d->dram[0x3] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 000A */ d->y = d->dram[0x5]; d->x = d->wave;                       /* multiplier operands */
    /* 000C */ d->dram[0x6] = d->x * d->y;                                /* product -> D-RAM */
    /* 000D */ d->y = d->dram[0x3]; d->x = d->wave;                       /* multiplier operands */
    /* 000E */ set_wf(d, d->dram[0x7]);                                   /* waveform */

    /* 000F */ d->a = d->dram[0xB]; set_phi(d, d->a);                     /* load the phase */
    /* 0010 */ d->b = d->dram[0xA]; d->acc += d->x * d->y;                /* output += X * Y */
    /* 0011 */ d->dram[0xB] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0012 */ d->a = d->dram[0xE]; d->b = d->dram[0xE];                  /* increment, +USP */
    /* 0013 */ d->dram[0xB] = d->a + d->b;                                /* phase += increment, +USP */
    /* 0014 */ d->a = d->dram[0x9];                                       /* operand */
    /* 0015 */ d->b = d->dram[0x8];                                       /* increment */
    /* 0016 */ d->dram[0x9] = d->a + d->b;                                /* accumulator + operand */
    /* 0017 */ d->b = 0; d->a = d->dram[0xE];                             /* B cleared, +USP */
    /* 0018 */ d->dram[0xB] = d->a + d->b;                                /* phase = operand, +USP */
    /* 0019 */ d->a = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;  /* multiplier operands */
    /* 001A */ d->b = d->dram[0xD];                                       /* increment */
    /* 001B */ d->dram[0xC] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001C */ d->acc += d->x * d->y;                                     /* output += X * Y */

    /* 2 remaining instruction(s) with no effect */
```
]

== VOSIM

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/26-vosim.svg", width: 100%),
    caption: [VOSIM],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *VOSIM.* Voice simulation: a train of pulses, each with a width and a decay. OSC1 sets the width with WIDTH1 and the decay with DECAY1; the output level is AMP1.

    Index `25`, descriptor `3F87`: 2 phase loads, 2 products, 1 output; outputs: dram[A] × phase 9.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `DECAY1`, `WIDTH1`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave;                       /* multiplier operands, +USP */
    /* 0001 */ d->a = d->dram[0x1];                                       /* operand */
    /* 0002 */ d->b = d->dram[0x0];                                       /* increment */
    /* 0003 */ d->dram[0x1] = d->a + d->b;                                /* accumulator + operand */
    /* 0004 */ d->b = 0; d->a = d->dram[0x6];                             /* B cleared, +USP */
    /* 0005 */ d->dram[0x5] = d->a + d->b;                                /* phase = operand, +USP */
    /* 0006 */ d->b = d->dram[0x6];                                       /* increment */
    /* 0007 */ d->dram[0x7] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0008 */ d->b = d->dram[0x3];                                       /* increment */
    /* 0009 */ d->dram[0x8] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 000A */ d->b = d->dram[0x4];                                       /* increment */
    /* 000B */ d->dram[0x9] = d->a + d->b;                                /* phase += increment, +USP */

    /* 000C */ d->a = d->dram[0x5]; set_phi(d, d->a);                     /* load the phase, +USP */
    /* 000D */ d->b = d->dram[0x2];                                       /* increment */
    /* 000E */ d->dram[0x5] = d->a + d->b;                                /* phase += increment */
    /* 000F */ d->a = d->dram[0x9]; d->b = d->dram[0x9];                  /* increment, +USP */
    /* 0010 */ d->b = 0; d->dram[0x9] = d->a + d->b;                      /* copy A (B cleared) */
    /* 0011 */ d->dram[0x7] = d->a + d->b;                                /* copy A, +USP */
    /* 0012 */ d->dram[0x8] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 0013 */ d->y = d->dram[0x7]; d->x = d->wave;                       /* multiplier operands */
    /* 0014 */ d->b = d->dram[0xB];                                       /* operand */
    /* 0015 */ d->y = d->x * d->y; d->x = d->wave;                        /* product -> Y, X = waveform */
    /* 0016 */ set_wf(d, d->dram[0xF]);                                   /* waveform */
    /* 0017 */ set_phi(d, d->x * d->y);                                   /* phase = product X * Y */
    /* 0018 */ d->a = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;  /* multiplier operands */
    /* 0019 */ d->dram[0xA] = d->a + d->b;                                /* accumulator + operand, +USP */
    /* 001A */ d->b = d->dram[0x7];                                       /* operand */
    /* 001B */ d->a = d->dram[0x8];                                       /* increment */
    /* 001C */ d->dram[0x7] = d->a + d->b; d->acc += d->x * d->y;         /* accumulator + operand, output += X * Y, +USP */

    /* 1 remaining instruction(s) with no effect */
```
]

== PM + NOISE

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/27-pmnoise.svg", width: 100%),
    caption: [PM + NOISE],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Phase modulation + noise.* A filtered noise source (NOISE → AMP3 → low-pass) added to a phase modulation stack (OSC2 → OSC1).

    Index `26`, descriptor `3F37`: 4 phase loads, 3 products, 2 outputs; 1 frequency modulation; outputs: dram[9] × phase C, dram[2] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`Extra 1`], [`7C`], [`86`], [Value 1],
      [`Extra 1`], [`7D`], [`87`], [Value 2],
      [`Extra 2`], [`7E`], [`88`], [Value 1],
      [`Extra 2`], [`7F`], [`89`], [Value 2],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
    The diagram adds `CUTOFF`, `LP FILTER`, `NOISE`; they share the 2 extra pairs.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->y = d->dram[0xF]; d->x = d->wave; set_wf(d, d->dram[0xF]);  /* waveform, multiplier operands, +USP */

    /* 0001 */ d->a = d->dram[0x8]; d->b = d->dram[0x8]; set_phi(d, d->a);  /* load the phase */
    /* 0002 */ d->y = d->dram[0xA]; d->x = d->wave;                         /* multiplier operands */
    /* 0003 */ d->a = d->a + d->b;                                          /* sum */
    /* 0004 */ d->dram[0x8] = d->a + d->b;                                  /* phase += increment */
    /* 0005 */ d->a = d->x * d->y;                                          /* product X * Y */

    /* 0006 */ set_phi(d, d->dram[0xC]);                                    /* load the phase */
    /* 0007 */ d->y = d->dram[0xB]; d->x = d->wave;                         /* multiplier operands */
    /* 0009 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 000A */ d->y = d->dram[0x9]; d->x = d->wave;                         /* multiplier operands */
    /* 000B */ d->dram[0xC] = d->a + d->b;                                  /* phase += increment */

    /* 000C */ d->a = d->dram[0x5]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 000D */ d->b = d->dram[0x4];                                         /* increment */
    /* 000E */ d->dram[0x5] = d->a + d->b; d->acc += d->x * d->y;           /* phase += increment, output += X * Y */
    /* 000F */ d->a = d->dram[0x6]; d->y = d->dram[0x6]; d->x = d->wave;    /* multiplier operands */
    /* 0010 */ d->b = d->dram[0x7];                                         /* increment */
    /* 0011 */ d->dram[0x6] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 0012 */ d->a = d->x * d->y; d->b = d->x * d->y;                      /* product X * Y */
    /* 0013 */ d->bus = d->a + d->b; d->a = d->bus; d->b = d->bus;          /* phase + modulation */
    /* 0014 */ d->b = d->a + d->b;                                          /* sum */
    /* 0015 */ d->a = d->dram[0x1];                                         /* operand */
    /* 0016 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0017 */ d->b = d->dram[0x0];                                         /* increment */
    /* 0018 */ d->dram[0x1] = d->a + d->b;                                  /* phase += increment */
    /* 0019 */ d->a = d->dram[0x2]; d->y = d->dram[0x2]; d->x = d->wave;    /* multiplier operands */
    /* 001A */ d->b = d->dram[0x3];                                         /* increment */
    /* 001B */ d->dram[0x2] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 001C */ d->acc += d->x * d->y;                                       /* output += X * Y */

    /* 2 remaining instruction(s) with no effect */
```
]

== PMFB

#grid(
  columns: (34%, 66%),
  align(top, figure(
    image("assets/algorithms/28-pmfb.svg", width: 100%),
    caption: [PMFB],
  )),
  pad(left: 2.8em)[
    #algosub[Description]

    *Phase modulation + feedback.* 4 operators in a cascade, with feedback on the last stage.

    Index `27`, descriptor `4027`: 4 phase loads, 3 products, 1 output; 1 phase modulation and 1 frequency modulation; outputs: dram[8] × phase 1.

    #algosub[Nodes]

    #ptable(
      columns: (auto, auto, auto, 1fr),
      head([*Node*], [*`oo`*], [*Dump*], [*Field*]),
      [`OSC1`], [`6C`], [`76`], [Detune, signed],
      [`OSC1`], [`6D`], [`77`], [Detone around `0x40`],
      [`OSC2`], [`6E`], [`78`], [Detune, signed],
      [`OSC2`], [`6F`], [`79`], [Detone around `0x40`],
      [`OSC3`], [`70`], [`7A`], [Detune, signed],
      [`OSC3`], [`71`], [`7B`], [Detone around `0x40`],
      [`OSC4`], [`72`], [`7C`], [Detune, signed],
      [`OSC4`], [`73`], [`7D`], [Detone around `0x40`],
      [`AMP1`], [`74`], [`7E`], [Level],
      [`AMP1`], [`75`], [`7F`], [Flag `00` or `FF`],
      [`AMP2`], [`76`], [`80`], [Level],
      [`AMP2`], [`77`], [`81`], [Flag `00` or `FF`],
      [`AMP3`], [`78`], [`82`], [Level],
      [`AMP3`], [`79`], [`83`], [Flag `00` or `FF`],
      [`AMP4`], [`7A`], [`84`], [Level],
      [`AMP4`], [`7B`], [`85`], [Flag `00` or `FF`],
    )

    `oo` is the parameter offset of a Parameter Change, `Dump` the offset in a One Sound dump.
  ],
)

#algosub[Pseudo code]

#cblock[
```c
    /* 0000 */ d->a = d->dram[0x5]; set_phi(d, d->a);                       /* load the phase, +USP */
    /* 0001 */ d->b = d->dram[0x4];                                         /* increment */
    /* 0002 */ d->dram[0x5] = d->a + d->b;                                  /* phase += increment */
    /* 0003 */ d->a = d->dram[0xC]; d->y = d->dram[0xC]; d->x = d->wave;    /* multiplier operands, +USP */
    /* 0004 */ d->a = d->dram[0x3];                                         /* operand */
    /* 0005 */ d->b = d->dram[0x2];                                         /* increment */
    /* 0006 */ d->bus = d->a + d->b; d->a = d->bus; d->dram[0x3] = d->bus;  /* accumulator + operand */
    /* 0007 */ d->b = d->x * d->y;                                          /* product X * Y */
    /* 0008 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0009 */ d->a = d->dram[0xB];                                         /* operand */
    /* 000A */ d->b = d->dram[0xA]; d->y = d->dram[0xA]; d->x = d->wave;    /* multiplier operands */
    /* 000B */ d->dram[0xA] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 000C */ d->b = d->dram[0xD];                                         /* operand */
    /* 000D */ d->a = d->x * d->y;                                          /* product X * Y */
    /* 000E */ d->bus = d->a + d->b; d->a = d->bus; d->b = d->bus;          /* phase + modulation */
    /* 000F */ d->b = d->a + d->b;                                          /* sum */
    /* 0010 */ d->a = d->dram[0x1];                                         /* operand */
    /* 0011 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 0012 */ d->b = d->dram[0x0];                                         /* increment */
    /* 0013 */ d->dram[0x1] = d->a + d->b;                                  /* phase += increment */
    /* 0014 */ d->b = d->dram[0x8]; d->y = d->dram[0x8]; d->x = d->wave;    /* multiplier operands */
    /* 0015 */ d->a = d->dram[0x9];                                         /* increment */
    /* 0016 */ d->dram[0x8] = d->a + d->b;                                  /* accumulator + operand, +USP */
    /* 0017 */ d->a = d->dram[0x7]; d->acc += d->x * d->y;                  /* output += X * Y */
    /* 0018 */ d->b = d->dram[0xD];                                         /* operand */
    /* 0019 */ set_phi(d, d->a + d->b);                                     /* phase + modulation */
    /* 001A */ d->b = d->dram[0x6];                                         /* operand */
    /* 001B */ d->y = d->dram[0xE]; d->x = d->wave;                         /* multiplier operands, +USP */
    /* 001C */ d->dram[0x7] = d->a + d->b;                                  /* phase += increment */
    /* 001D */ d->dram[0xD] = d->x * d->y;                                  /* product -> D-RAM */
```
]

