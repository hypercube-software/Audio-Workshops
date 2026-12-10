#import "../common/settings.typ": *
#import "lib.typ": *

#part("The voice")

#chapter("Voice block", l: "chap-voice")

A voice combines:

- 1 AWM2 waveform;
- 1 filter;
- 3 envelopes: pitch, amplitude and filter;
- 1 LFO.

Its bulk block `0065VC` occupies 206 bytes and its message 240 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, none, none, 0xE0),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7A],
      bytes(2, fill: l_green)[01 68],
      bytes(10, fill: l_red)[LM  0065VC],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[tt],
      bytes(1, fill: l_purple)[mm],
      bytes(48, fill: l_yellow)[… 206 voice bytes …],
      bytes(14, fill: l_yellow)[ ],
      bytes(1, fill: l_gray)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size 232]),
    (l_red, [voice identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and number]),
    (l_yellow, [206 voice bytes]),
  ),
  caption: [The voice bulk],
)

The size 232 is written `01 68` on the wire: 26 bytes of header content and 206 data bytes.

== The regions of the block

#kfigure(
  ptable(
    columns: (auto, auto, 1fr, auto, auto),
    head([*Bulk offset*], [*Size*], [*Content*], [*Quick-edit*], [*Chapter*]),
    [`0` to `72`], [73], [Effect mode, effect types, effect parameters and levels], [—], [#cref(<chap-effects>)],
    [`73` to `80`], [8], [Voice name, 8 ASCII characters], [—], [This chapter],
    [`81` to `124`], [44], [Waveform, pitch, level, controllers, after touch and fine tune], [—], [#cref(<chap-wave-pitch>)],
    [`125` to `137`], [13], [Pitch envelope], [—], [#cref(<chap-envelope-filter>)],
    [`138` to `147`], [10], [LFO], [`138`], [#cref(<chap-envelope-filter>)],
    [`148` to `170`], [23], [Amplitude envelope and its scaling], [`148`], [#cref(<chap-envelope-filter>)],
    [`171` to `205`], [35], [Filter, filter envelope and its scaling], [`171`], [#cref(<chap-envelope-filter>)],
  ),
  caption: [The regions of the voice],
)

The 3 quick-edit types are at 138, 148 and 171; The quick-edit types describes them.

== The voice name

The 8 bytes 73 to 80 hold the name, from the top character to the bottom character. The codes are
ASCII, from 32 to 127. A shorter name is padded with spaces.

The name is the only text of the voice. The instrument displays it on the first line of the voice
page.

== The quick-edit types

The block carries 3 *type for quick edit* fields, at the offsets 138, 148 and 171. They select the
page of the Quick Edit mode: the modulation type of the LFO, the envelope type of the AEG and the
filter type. The fields exist in the bulk only: CMD_PARAM has no address for them.

=== Modulation (offset 138) <sec-qe-mod>

See #sref(<sec-lfo>, [The LFO]).

#figure(
  align(center, ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [0], [Full LFO],
    [1], [Vibrato],
    [2], [Tremolo],
    [3], [Wahwah],
  )),
  caption: [The 4 modulation types],
)

=== Envelope (offset 148) <sec-qe-env>

See #sref(<sec-aeg>, [The amplitude envelope]).

#figure(
  align(center, ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [0], [Full envelope],
    [1], [Piano],
    [2], [Brass],
    [3], [SfzBrass],
    [4], [SynBrass],
    [5], [StFast],
    [6], [StSlw/Pd],
    [7], [E.Bass],
    [8], [SynBass1],
    [9], [SynBass2],
    [10], [Organ],
    [11], [Guitar],
    [12], [Pluck1],
    [13], [Pluck2],
    [14], [SynPad],
    [15], [SynComp],
    [16], [Percusiv],
    [17], [S.Ideal1],
    [18], [S.Ideal2],
    [19], [S.Ideal3],
    [20], [S.Ideal4],
    [21], [Init],
  )),
  caption: [The 22 envelope types],
)

=== Filter (offset 171) <sec-qe-filter>

See #sref(<sec-filter>, [The filter]).

#kfigure(
  align(center, ptable(
    columns: (auto, auto),
    head([*Value*], [*Name*]),
    [0], [Full filter],
    [1], [VeloSoft],
    [2], [VeloWide],
    [3], [VeloHard],
    [4], [VeloReso],
    [5], [SynBass1],
    [6], [SynBass2],
    [7], [SynBras1],
    [8], [SynBras2],
    [9], [Sweep],
    [10], [SlowAtak],
    [11], [LPF_Init],
    [12], [HPF_Init],
    [13], [BPF_Init],
    [14], [BEF_Init],
    [15], [Thru],
  )),
  caption: [The 16 filter types],
)

== The 14-bit parameters

A 14-bit parameter, such as the *wave number* or the *cutoff range*, has a size of 2 in the tables. The
bulk stores it on 2 bytes, high bits first; the 2 bytes are 1 parameter, not 2 independent parameters.

#encoding-figure(
  "00000011110100",
  (7, 7),
  value-label: [*244*],
  caption: [A 14-bit value and its 2 MIDI bytes],
)

The wave number 244 travels as `01 74`.

== Signed parameters

A signed parameter is stored as an offset, not as two's complement. A 1-byte parameter uses the
offset 64; a 2-byte parameter uses the offset 128, and its 8-bit value travels in the 14-bit field.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Width*], [*Display*], [*Stored*], [*Wire*]),
    [1 byte], [0], [64], [`40`],
    [1 byte], [−63], [1], [`01`],
    [1 byte], [+63], [127], [`7F`],
    [2 bytes], [0], [128], [`01 00`],
    [2 bytes], [−127], [1], [`00 01`],
    [2 bytes], [+127], [255], [`01 7F`],
  ),
  caption: [Signed values and their offset],
)
