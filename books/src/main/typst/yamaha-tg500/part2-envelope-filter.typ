#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Envelopes, filter and LFO", l: "chap-envelope-filter")

The bytes 125 to 205 hold the pitch envelope, the LFO, the amplitude envelope and the filter with its
envelope.

== The pitch envelope

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [126], [92], [1], [Rate 1], [0–63],
    [127], [93], [1], [Rate 2], [0–63],
    [128], [94], [1], [Rate 3], [0–63],
    [129], [95], [1], [Release rate 1], [0–63],
    [130], [96], [1], [Level 0], [−63 to +63],
    [131], [97], [1], [Level 1], [−63 to +63],
    [132], [98], [1], [Level 2], [−63 to +63],
    [133], [99], [1], [Level 3], [−63 to +63],
    [134], [100], [1], [Release level 1], [−63 to +63],
    [135], [101], [1], [Rate scaling], [−7 to +7],
    [136], [102], [2], [Velocity sensitivity], [−7 to +7],
  ),
  caption: [The pitch envelope],
)

#figure(
  frame(
    bitfield-bytes(1,
      bits(4, fill: l_purple)[rate scaling],
      bits(2, fill: l_orange)[range],
      bits(1, fill: l_green)[loop],
      bits(1, fill: l_gray)[—],
    ),
    (l_purple, [rate scaling, bits 0–3]),
    (l_orange, [range, bits 4–5: 1/12, 1/2, 1, 2]),
    (l_green, [loop switch, bit 6]),
    (l_gray, [reserved]),
  ),
  caption: [The byte 135 of the pitch envelope],
)

The velocity sensitivity shares the 14-bit parameter 102 with the rate velocity sensitivity.

== The LFO <sec-lfo>

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [138], [N/A], [1], [Type for quick edit], [0 = user, 1 = vibrato, 2 = tremolo, 3 = wow],
    [139], [104], [1], [Speed], [0–99],
    [140], [105], [1], [Delay time], [0–99],
    [141], [106], [1], [Pitch modulation depth], [0–127],
    [142], [107], [1], [Amplitude modulation depth], [0–127],
    [143], [108], [1], [Frequency modulation depth], [0–127],
    [144], [109], [1], [Wave], list(
      [*0*: triangle.],
      [*1*: downward sawtooth.],
      [*2*: upward sawtooth.],
      [*3*: square.],
      [*4*: sine.],
      [*5*: sample and hold.],
    ),
    [145], [110], [1], [Phase], [0–180],
    [146], [111], [1], [Speed velocity sensitivity and random sensitivity], [−7 to +7, 0–7],
    [147], [112], [1], [Speed key scaling], [−7 to +7],
  ),
  caption: [The LFO],
)

#figure(
  frame(
    bitfield-bytes(1,
      bits(4, fill: l_purple)[velocity],
      bits(3, fill: l_orange)[random],
      bits(1, fill: l_gray)[—],
    ),
    (l_purple, [speed velocity sensitivity, bits 0–3]),
    (l_orange, [random sensitivity, bits 4–6]),
    (l_gray, [reserved]),
  ),
  caption: [The byte 146 of the LFO],
)

The field *type for quick edit* selects the page of the Quick Edit mode. It exists in the bulk only.
See #sref(<sec-qe-mod>, [Modulation (offset 138)]) for its 4 values.

== The amplitude envelope <sec-aeg>

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [148], [N/A], [1], [Type for quick edit], [0–21],
    [149], [114], [1], [Rate scaling], [−7 to +7],
    [150], [115], [1], [Rate 1 or hold time], [0–63],
    [151], [116], [1], [Rate 2], [0–63],
    [152], [117], [1], [Rate 3], [0–63],
    [153], [118], [1], [Rate 4], [0–63],
    [154], [119], [1], [Release rate], [0–63],
    [155], [120], [1], [Level 2], [0–63],
    [156], [121], [1], [Level 3], [0–63],
    [157], [122], [1], [Level scaling break point 1], [C-2 to G8],
    [158], [123], [1], [Level scaling break point 2], [C-2 to G8],
    [159], [124], [1], [Level scaling break point 3], [C-2 to G8],
    [160], [125], [1], [Level scaling break point 4], [C-2 to G8],
    [161], [126], [2], [Level scaling level 1], [−127 to +127],
    [163], [127], [2], [Level scaling level 2], [−127 to +127],
    [165], [128], [2], [Level scaling level 3], [−127 to +127],
    [167], [129], [2], [Level scaling level 4], [−127 to +127],
    [169], [130], [2], [Velocity sensitivity and rate velocity sensitivity], [−7 to +7],
  ),
  caption: [The amplitude envelope],
)

#figure(
  frame(
    bitfield-bytes(2,
      bits(4, fill: l_purple)[velocity],
      bits(4, fill: l_orange)[rate],
      bits(8, fill: l_gray)[—],
    ),
    (l_purple, [velocity sensitivity, bits 0–3]),
    (l_orange, [rate velocity sensitivity, bits 4–7]),
    (l_gray, [reserved, bits 8–15]),
  ),
  caption: [The 2 bytes 169–170 of the amplitude envelope],
)

The field *type for quick edit* selects the page of the Quick Edit mode. It exists in the bulk only.
See #sref(<sec-qe-env>, [Envelope (offset 148)]) for its 22 values.

The byte 149 also carries the envelope mode in its bit 6:

#figure(
  frame(
    bytefield(
      bpr: 8,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [7], 1, [6], 2, [5], 3, [4], 4, [3], 5, [2], 6, [1], 7, [0],
      ),
      bits(4, fill: l_purple)[rate scaling],
      bits(2, fill: l_gray)[—],
      bits(1, fill: l_orange)[mode],
      bits(1, fill: l_gray)[—],
    ),
    (l_purple, [rate scaling, bits 0–3]),
    (l_orange, [mode, bit 6: attack or hold]),
    (l_gray, [reserved]),
  ),
  caption: [The byte 149 of the amplitude envelope],
)

In the hold mode, the first rate becomes a hold time.

== The filter <sec-filter>

The *Param* column gives the decimal `CMD_PARAM` parameter address. For instance the cutoff frequency
is parameter 139, carried as `01 0B` (1 × 128 + 11), not as a single `8B` byte.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [171], [N/A], [1], [Filter type for quick edit], [0-15],
    [172], [132], [1], [Filter type], list(
      [*0*: THRU.],
      [*1*: LPF, 24 dB/octave.],
      [*2*: HPF.],
      [*3*: BPF.],
      [*4*: BEF.],
      [*5*: LP12, 12 dB/octave.],
    ),
    [173], [133], [1], [Resonance, LPF only], [0–99],
    [174], [134], [1], [Velocity sensitivity], [−63 to +63],
    [176], [136], [1], [Attack rate velocity sensitivity], [−63 to +63],
    [178], [138], [1], [Filter cutoff band width], [0–127],
    [179], [139], [1], [Cutoff frequency], [0–127],
  ),
  caption: [The filter],
)

The field *filter type for quick edit* selects the page of the Quick Edit mode. It exists in the bulk
only. See #sref(<sec-qe-filter>, [Filter (offset 171)]) for its 16 values.

#figure(
  frame(
    bitfield-bytes(1,
      bits(3, fill: l_orange)[filter type],
      bits(1, fill: l_purple)[vel],
      bits(1, fill: l_gray)[—],
      bits(1, fill: l_green)[src],
      bits(2, fill: l_gray)[—],
    ),
    (l_orange, [filter type, bits 0–2]),
    (l_purple, [velocity sensitivity type, bit 3]),
    (l_green, [filter control source, bit 5]),
    (l_gray, [reserved]),
  ),
  caption: [The byte 172 of the filter],
)

The type selects the slope.

== The filter envelope

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Offset*], [*Param*], [*Size*], [*Parameter*], [*Range*]),
    [180], [140], [1], [Rate 1], [0–63],
    [181], [141], [1], [Rate 2], [0–63],
    [182], [142], [1], [Rate 3], [0–63],
    [183], [143], [1], [Rate 4], [0–63],
    [184], [144], [1], [Release rate 1], [0–63],
    [185], [145], [1], [Release rate 2], [0–63],
    [186], [146], [1], [Level 0], [−63 to +63],
    [187], [147], [1], [Level 1], [−63 to +63],
    [188], [148], [1], [Level 2], [−63 to +63],
    [189], [149], [1], [Level 3], [−63 to +63],
    [190], [150], [1], [Level 4], [−63 to +63],
    [191], [151], [1], [Release level 1], [−63 to +63],
    [192], [152], [1], [Release level 2], [−63 to +63],
    [193], [153], [1], [Rate scaling], [−7 to +7],
    [194], [154], [1], [Cutoff scaling break point 1], [C-2 to G8],
    [195], [155], [1], [Cutoff scaling break point 2], [C-2 to G8],
    [196], [156], [1], [Cutoff scaling break point 3], [C-2 to G8],
    [197], [157], [1], [Cutoff scaling break point 4], [C-2 to G8],
    [198], [158], [2], [Cutoff scaling frequency 1], [−127 to +127],
    [200], [159], [2], [Cutoff scaling frequency 2], [−127 to +127],
    [202], [160], [2], [Cutoff scaling frequency 3], [−127 to +127],
    [204], [161], [2], [Cutoff scaling frequency 4], [−127 to +127],
  ),
  caption: [The filter envelope],
)

The displayed ranges `−63 to +63` and `−127 to +127` are the values of the panel. The stored byte is
often offset: the fine tune, for instance, stores 64 for 0. A tool applies the offset of the
parameter before it compares or displays a value.
