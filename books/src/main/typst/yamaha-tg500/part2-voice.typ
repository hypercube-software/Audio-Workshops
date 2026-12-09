#import "../common/settings.typ": *
#import "lib.typ": *

#part("The normal voice")

#chapter("Voice block", l: "chap-voice")

The normal voice is 1 AWM2 wave shaped by a filter, 2 envelopes and 1 LFO. Its bulk block `0065VC`
occupies 206 bytes and its frame 240 bytes.

#figure(
  frame(
    bytefield(
      bpr: 280,
      byte-ruler(35),
      bytes(1, fill: l_gray)[#vlabel[F0]],
      bytes(1, fill: l_gray)[#vlabel[43]],
      bytes(1, fill: l_blue)[#vlabel[0n]],
      bytes(1, fill: l_orange)[#vlabel[7A]],
      bytes(2, fill: l_green)[01 68],
      bytes(10, fill: l_red)[LM  0065VC],
      bytes(14, fill: l_payload)[00 × 14],
      bytes(1, fill: l_purple)[#vlabel[tt]],
      bytes(1, fill: l_purple)[#vlabel[mm]],
      bytes(1, fill: l_yellow)[#vlabel[…]],
      bytes(1, fill: l_gray)[#vlabel[cs]],
      bytes(1, fill: l_gray)[#vlabel[F7]],
    ),
    (l_blue, [bulk and device number]),
    (l_orange, [bulk marker]),
    (l_green, [size 232]),
    (l_red, [normal voice identifier]),
    (l_payload, [14 reserved bytes]),
    (l_purple, [memory type and number]),
    (l_yellow, [206 voice bytes]),
  ),
  caption: [The normal voice bulk],
)

The size 232 is written `01 68` on the wire: 26 bytes of header content and 206 data bytes.

== The regions of the block

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Bulk offset*], [*Size*], [*Content*]),
    [`0` to `72`], [73], [Effect mode, effect types, effect parameters and levels],
    [`73` to `80`], [8], [Voice name, 8 ASCII characters],
    [`81` to `124`], [44], [Wave, pitch, level, controllers, after touch and fine tune],
    [`125` to `137`], [13], [Pitch envelope],
    [`138` to `147`], [10], [LFO],
    [`148` to `170`], [23], [Amplitude envelope and its scaling],
    [`171` to `205`], [35], [Filter, filter envelope and its scaling],
  ),
  caption: [The regions of the normal voice],
)

#cref(<chap-wave-pitch>) gives the bytes 81 to 124, #cref(<chap-envelope-filter>) the bytes 125 to
205 and #cref(<chap-effects>) the effect parameters of the bytes 0 to 72.

== The effect slots

The 8 parameters of effect 1 occupy the fixed slots `13, 17, 21, 25, 27, 29, 31, 33`. The 8
parameters of effect 2 occupy `39, 43, 47, 51, 53, 55, 57, 59`.

The effect type permutes the parameter-to-slot assignment. The table of #cref(<chap-effects>) lists
the 24 permutations observed over the 90 types; the voice map gives the slots in the identity order
`1 2 3 4 5 6 7 8`. A tool that writes parameter 1 of a type of another class uses the slot of that
class, not the first slot of the identity order.

== The voice name

The 8 bytes 73 to 80 hold the name, from the top character to the bottom character. The codes are
ASCII, from 32 to 127. A shorter name is padded with spaces.

The name is the only text of the voice. The instrument displays it on the first line of the voice
page.

== The parameter change addresses

The normal voice uses the table `02` and the fixed sub-group `00`.

#figure(
  frame(
    bytefield(
      bpr: 88,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_green)[29],
      bytes(1, fill: l_orange)[02],
      bytes(1, fill: l_red)[00],
      bytes(2, fill: l_purple)[p_msb p_lsb],
      bytes(2, fill: l_purple)[v_msb v_lsb],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [parameter change and device number]),
    (l_green, [model ID]),
    (l_orange, [normal voice table]),
    (l_red, [fixed sub-group]),
    (l_purple, [parameter and value, 14 bits each]),
  ),
  caption: [A normal voice parameter change],
)

The parameter addresses run from 0 to 161. The bulk offsets 0 to 205 are not all addressable: some
fields, such as the quick-edit type, exist in the bulk without a parameter change address.

For instance, the voice total level (parameter 85) is set to 100 by
`F0 43 10 29 02 00 00 55 00 64 F7`.

== The quick-edit types

The block carries 3 *type for quick edit* fields, at the offsets 138, 148 and 171. They select the
page of the Quick Edit mode: a modulation type (user, vibrato, tremolo, wow), an envelope type and a
filter type. The fields exist in the bulk only: the parameter change has no address for them.

A write that goes through the bulk keeps them. A write that goes through the parameter change leaves
them as they are.
