#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Envelopes, filter and LFO", l: "chap-envelope-filter")

The bytes 125 to 205 hold the pitch envelope, the LFO, the amplitude envelope and the filter with its
envelope.

== The pitch envelope

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [126], [92], [Rate 1], [0–63],
    [127], [93], [Rate 2], [0–63],
    [128], [94], [Rate 3], [0–63],
    [129], [95], [Release rate 1], [0–63],
    [130], [96], [Level 0], [−63 to +63],
    [131], [97], [Level 1], [−63 to +63],
    [132], [98], [Level 2], [−63 to +63],
    [133], [99], [Level 3], [−63 to +63],
    [134], [100], [Release level 1], [−63 to +63],
    [135], [101], [Rate scaling], [−7 to +7],
    [136–137], [102], [Velocity sensitivity], [−7 to +7],
  ),
  caption: [The pitch envelope],
)

The rate scaling and the range share the byte 135: the low nibble carries the scaling, the bits 4 and
5 the range. The velocity sensitivity shares the 2-byte parameter 102 with the rate velocity
sensitivity.

== The LFO

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [138], [—], [Type for quick edit], [User, vibrato, tremolo, wow],
    [139], [104], [Speed], [0–99],
    [140], [105], [Delay time], [0–99],
    [141], [106], [Pitch modulation depth], [0–127],
    [142], [107], [Amplitude modulation depth], [0–127],
    [143], [108], [Frequency modulation depth], [0–127],
    [144], [109], [Wave], [Triangle to sample and hold],
    [145], [110], [Phase], [0–180],
    [146], [111], [Speed velocity sensitivity and random sensitivity], [−7 to +7, 0–7],
    [147], [112], [Speed key scaling], [−7 to +7],
  ),
  caption: [The LFO],
)

The field *type for quick edit* selects the page of the Quick Edit mode. It exists in the bulk only.

== The amplitude envelope

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [148], [—], [Type for quick edit], [0–21],
    [149], [114], [Rate scaling], [−7 to +7],
    [150], [115], [Rate 1 or hold time], [0–63],
    [151], [116], [Rate 2], [0–63],
    [152], [117], [Rate 3], [0–63],
    [153], [118], [Rate 4], [0–63],
    [154], [119], [Release rate], [0–63],
    [155], [120], [Level 2], [0–63],
    [156], [121], [Level 3], [0–63],
    [157], [122], [Level scaling break point 1], [C-2 to G8],
    [158], [123], [Level scaling break point 2], [C-2 to G8],
    [159], [124], [Level scaling break point 3], [C-2 to G8],
    [160], [125], [Level scaling break point 4], [C-2 to G8],
    [161–162], [126], [Level scaling level 1], [−127 to +127],
    [163–164], [127], [Level scaling level 2], [−127 to +127],
    [165–166], [128], [Level scaling level 3], [−127 to +127],
    [167–168], [129], [Level scaling level 4], [−127 to +127],
    [169–170], [130], [Velocity sensitivity and rate velocity sensitivity], [−7 to +7],
  ),
  caption: [The amplitude envelope],
)

The byte 149 also carries the envelope mode in its bit 6: *attack* or *hold*. In the hold mode, the
first rate becomes a hold time.

== The filter

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [171], [—], [Filter type for quick edit], [0–16],
    [172], [132], [Filter type], [Through to LPF 12],
    [173], [133], [Resonance, LPF only], [0–99],
    [174], [134], [Velocity sensitivity], [−63 to +63],
    [176], [136], [Attack rate velocity sensitivity], [−63 to +63],
    [178], [138], [Filter cutoff band width], [0–127],
    [179], [139], [Cutoff frequency], [0–127],
  ),
  caption: [The filter],
)

The filter type occupies the bits 0 to 2 of the byte 172, the velocity sensitivity type the bit 3 and
the filter control source the bit 5. The type selects the slope, from *Through* to *LPF 12*.

== The filter envelope

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Parameter*], [*Range*]),
    [180], [140], [Rate 1], [0–63],
    [181], [141], [Rate 2], [0–63],
    [182], [142], [Rate 3], [0–63],
    [183], [143], [Rate 4], [0–63],
    [184], [144], [Release rate 1], [0–63],
    [185], [145], [Release rate 2], [0–63],
    [186], [146], [Level 0], [−63 to +63],
    [187], [147], [Level 1], [−63 to +63],
    [188], [148], [Level 2], [−63 to +63],
    [189], [149], [Level 3], [−63 to +63],
    [190], [150], [Level 4], [−63 to +63],
    [191], [151], [Release level 1], [−63 to +63],
    [192], [152], [Release level 2], [−63 to +63],
    [193], [153], [Rate scaling], [−7 to +7],
    [194], [154], [Cutoff scaling break point 1], [C-2 to G8],
    [195], [155], [Cutoff scaling break point 2], [C-2 to G8],
    [196], [156], [Cutoff scaling break point 3], [C-2 to G8],
    [197], [157], [Cutoff scaling break point 4], [C-2 to G8],
    [198–199], [158], [Cutoff scaling frequency 1], [−127 to +127],
    [200–201], [159], [Cutoff scaling frequency 2], [−127 to +127],
    [202–203], [160], [Cutoff scaling frequency 3], [−127 to +127],
    [204–205], [161], [Cutoff scaling frequency 4], [−127 to +127],
  ),
  caption: [The filter envelope],
)

The displayed ranges `−63 to +63` and `−127 to +127` are the values of the panel. The stored byte is
often offset: the fine tune, for instance, stores 64 for 0. A tool applies the offset of the
parameter before it compares or displays a value.
