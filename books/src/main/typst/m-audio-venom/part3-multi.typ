#import "../common/settings.typ": *
#import "lib.typ": *

#part("The Multi and the global blocks")

#chapter("Multi block", l: "chap-multi")

A Multi is a multitimbral setup of 4 parts. The block carries 173 useful bytes, or 198 bytes on the
wire, inside a 210-byte message.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Destination*], [*Message*], [*Address*]),
    [Edit buffer], [`CMD_READ` / `DMP_DATA` type `00`], [`a2` = `02`, `a3` = `00`],
    [Stored bank], [`CMD_READ` / `DMP_DATA` type `02`], [Bank `01` to `02`, program `00` to `7F`],
    [Individual parameter], [`CMD_READ` / `DMP_DATA` type `0A`], [14-bit parameter offset],
    [Name], [`CMD_READ` / `DMP_DATA` type `06`], [Bank `01` to `02`, program `00` to `7F`],
  ),
  caption: [The 4 accesses to a Multi],
)

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Parameter offset*], [*Dump*], [*Parameter*], [*Range*]),
    [`00 00`], [0], [`MltParam.PartSrc_f [PART1]`], [0-7],
    [`00 01`], [1], [`MltParam.PartSrc_f [PART2]`], [0-7],
    [`00 02`], [2], [`MltParam.PartSrc_f [PART3]`], [0-7],
    [`00 03`], [3], [`MltParam.PartSrc_f [PART4]`], [0-7],
    [`00 04`], [4], [`MltParam.Aux1ParamSrc`], [0-4],
    [`00 05`], [5], [`MltParam.Aux2ParamSrc`], [0-4],
    [`00 06`], [6], [`MltParam.MixerSrc`], [0-4],
    [`00 07`], [7], [`MltParam.SaveBank`], [0-1],
    [`00 08`], [8], [`MltParam.SavePatch`], [0-127],
    [`00 09`], [9], [`PartMap [PART1].Enable`], [Off/On],
    [`00 0A`], [12], [`PartMap [PART2].Enable`], [Off/On],
    [`00 0B`], [15], [`PartMap [PART3].Enable`], [Off/On],
    [`00 0C`], [18], [`PartMap [PART4].Enable`], [Off/On],
    [`00 0D`], [10], [`PartMap [PART1].Bank`], [0-3],
    [`00 0E`], [11], [`PartMap [PART1].Program`], [0-127],
    [`00 0F`], [21], [`Transpose [PART1].CoarseTune`], [0-127],
    [`00 10`], [22], [`Transpose [PART1].FineTune`], [0-127],
    [`00 11`], [23], [`Transpose [PART1].VoiceMode`], [0-1],
    [`00 12`], [24], [`Transpose [PART1].UnisonMode`], [Off/On],
    [`00 13`], [25], [`Transpose [PART1].UnisonCount`], [2-12],
    [`00 14`], [26], [`Transpose [PART1].UnisonDetune`], [0-127],
    [`00 15`], [45], [`ChanStrip [PART1].Volume`], [0-127],
    [`00 16`], [46], [`ChanStrip [PART1].Pan`], [0-127],
    [`00 17`], [47], [`ChanStrip [PART1].Direct`], [0-127],
    [`00 18`], [48], [`ChanStrip [PART1].Aux1Send`], [0-127],
    [`00 19`], [49], [`ChanStrip [PART1].Aux2Send`], [0-127],
    [`00 1A`], [50], [`ChanStrip [PART1].FX_Type`], [0-5],
    [`00 1B`], [69], [`KeyMap [PART1].Channel`], [0-16],
    [`00 1C`], [70], [`KeyMap [PART1].KeyLow`], [0-127],
    [`00 1D`], [71], [`KeyMap [PART1].KeyHigh`], [0-127],
    [`00 1E`], [72], [`KeyMap [PART1].VelLow`], [0-127],
    [`00 1F`], [73], [`KeyMap [PART1].VelHigh`], [0-127],
    [`00 20`], [74], [`KeyMap [PART1].CtrlEnable_f`], [0-63],
    [`00 21`], [13], [`PartMap [PART2].Bank`], [0-3],
    [`00 22`], [14], [`PartMap [PART2].Program`], [0-127],
    [`00 23`], [27], [`Transpose [PART2].CoarseTune`], [0-127],
    [`00 24`], [28], [`Transpose [PART2].FineTune`], [0-127],
    [`00 25`], [29], [`Transpose [PART2].VoiceMode`], [0-1],
    [`00 26`], [30], [`Transpose [PART2].UnisonMode`], [Off/On],
    [`00 27`], [31], [`Transpose [PART2].UnisonCount`], [2-12],
    [`00 28`], [32], [`Transpose [PART2].UnisonDetune`], [0-127],
    [`00 29`], [51], [`ChanStrip [PART2].Volume`], [0-127],
    [`00 2A`], [52], [`ChanStrip [PART2].Pan`], [0-127],
    [`00 2B`], [53], [`ChanStrip [PART2].Direct`], [0-127],
    [`00 2C`], [54], [`ChanStrip [PART2].Aux1Send`], [0-127],
    [`00 2D`], [55], [`ChanStrip [PART2].Aux2Send`], [0-127],
    [`00 2E`], [56], [`ChanStrip [PART2].FX_Type`], [0-5],
    [`00 2F`], [75], [`KeyMap [PART2].Channel`], [0-16],
    [`00 30`], [76], [`KeyMap [PART2].KeyLow`], [0-127],
    [`00 31`], [77], [`KeyMap [PART2].KeyHigh`], [0-127],
    [`00 32`], [78], [`KeyMap [PART2].VelLow`], [0-127],
    [`00 33`], [79], [`KeyMap [PART2].VelHigh`], [0-127],
    [`00 34`], [80], [`KeyMap [PART2].CtrlEnable_f`], [0-63],
    [`00 35`], [16], [`PartMap [PART3].Bank`], [0-3],
    [`00 36`], [17], [`PartMap [PART3].Program`], [0-127],
    [`00 37`], [33], [`Transpose [PART3].CoarseTune`], [0-127],
    [`00 38`], [34], [`Transpose [PART3].FineTune`], [0-127],
    [`00 39`], [35], [`Transpose [PART3].VoiceMode`], [0-1],
    [`00 3A`], [36], [`Transpose [PART3].UnisonMode`], [Off/On],
    [`00 3B`], [37], [`Transpose [PART3].UnisonCount`], [2-12],
    [`00 3C`], [38], [`Transpose [PART3].UnisonDetune`], [0-127],
    [`00 3D`], [57], [`ChanStrip [PART3].Volume`], [0-127],
    [`00 3E`], [58], [`ChanStrip [PART3].Pan`], [0-127],
    [`00 3F`], [59], [`ChanStrip [PART3].Direct`], [0-127],
    [`00 40`], [60], [`ChanStrip [PART3].Aux1Send`], [0-127],
    [`00 41`], [61], [`ChanStrip [PART3].Aux2Send`], [0-127],
    [`00 42`], [62], [`ChanStrip [PART3].FX_Type`], [0-5],
    [`00 43`], [81], [`KeyMap [PART3].Channel`], [0-16],
    [`00 44`], [82], [`KeyMap [PART3].KeyLow`], [0-127],
    [`00 45`], [83], [`KeyMap [PART3].KeyHigh`], [0-127],
    [`00 46`], [84], [`KeyMap [PART3].VelLow`], [0-127],
    [`00 47`], [85], [`KeyMap [PART3].VelHigh`], [0-127],
    [`00 48`], [86], [`KeyMap [PART3].CtrlEnable_f`], [0-63],
    [`00 49`], [19], [`PartMap [PART4].Bank`], [0-3],
    [`00 4A`], [20], [`PartMap [PART4].Program`], [0-127],
    [`00 4B`], [39], [`Transpose [PART4].CoarseTune`], [0-127],
    [`00 4C`], [40], [`Transpose [PART4].FineTune`], [0-127],
    [`00 4D`], [41], [`Transpose [PART4].VoiceMode`], [0-1],
    [`00 4E`], [42], [`Transpose [PART4].UnisonMode`], [Off/On],
    [`00 4F`], [43], [`Transpose [PART4].UnisonCount`], [2-12],
    [`00 50`], [44], [`Transpose [PART4].UnisonDetune`], [0-127],
    [`00 51`], [63], [`ChanStrip [PART4].Volume`], [0-127],
    [`00 52`], [64], [`ChanStrip [PART4].Pan`], [0-127],
    [`00 53`], [65], [`ChanStrip [PART4].Direct`], [0-127],
    [`00 54`], [66], [`ChanStrip [PART4].Aux1Send`], [0-127],
    [`00 55`], [67], [`ChanStrip [PART4].Aux2Send`], [0-127],
    [`00 56`], [68], [`ChanStrip [PART4].FX_Type`], [0-5],
    [`00 57`], [87], [`KeyMap [PART4].Channel`], [0-16],
    [`00 58`], [88], [`KeyMap [PART4].KeyLow`], [0-127],
    [`00 59`], [89], [`KeyMap [PART4].KeyHigh`], [0-127],
    [`00 5A`], [90], [`KeyMap [PART4].VelLow`], [0-127],
    [`00 5B`], [91], [`KeyMap [PART4].VelHigh`], [0-127],
    [`00 5C`], [92], [`KeyMap [PART4].CtrlEnable_f`], [0-63],
    [`00 5D`], [93], [`Aux1Reverb.Mode`], [Off/On],
    [`00 5E`], [94], [`Aux1Reverb.Type`], [0-1],
    [`00 5F`], [95], [`Aux1Reverb.Depth`], [0-127],
    [`00 60`], [96], [`Aux1Reverb.PreHP`], [0-127],
    [`00 61`], [97], [`Aux1Reverb.PreDelay`], [0-127],
    [`00 62`], [98], [`Aux1Reverb.HighDamp`], [0-127],
    [`00 63`], [99], [`Aux1Reverb.Time`], [0-127],
    [`00 64`], [100], [`Aux1Reverb.EchoFeedback`], [0-127],
    [`00 65`], [101], [`Aux1Reverb.GateDelayTime`], [0-123],
    [`00 66`], [102], [`Aux1Reverb.GateThresh`], [0-127],
    [`00 67`], [103], [`Aux1Reverb.ToneGain`], [0-127],
    [`00 68`], [104], [`Aux1Reverb.ToneFreq`], [0-127],
    [`00 69`], [105], [`Aux2Delay.Mode`], [Off/On],
    [`00 6A`], [106], [`Aux2Delay.Type`], [0-4],
    [`00 6B`], [107], [`Aux2Delay.Depth`], [0-127],
    [`00 6C`], [108], [`Aux2Delay.ToAux1`], [0-127],
    [`00 6D`], [109], [`Aux2Delay.PreHP`], [0-127],
    [`00 6E`], [110], [`Aux2Delay.PreLP`], [0-127],
    [`00 6F`], [111], [`Aux2Delay.Time`], [0-127],
    [`00 70`], [112], [`Aux2Delay.Feedback`], [0-127],
    [`00 71`], [113], [`Aux2Delay.HighDamp`], [0-127],
    [`00 72`], [114], [`Aux2Delay.LfoRate`], [0-123],
    [`00 73`], [115], [`Aux2Delay.LfoDepth`], [0-127],
    [`00 74`], [116], [`Mixer.ProgVolume`], [0-127],
    [`00 75`], [117], [`MasterEQ.LowFreq`], [0-127],
    [`00 76`], [118], [`MasterEQ.LowGain`], [0-127],
    [`00 77`], [119], [`MasterEQ.MidFreq`], [0-127],
    [`00 78`], [120], [`MasterEQ.MidGain`], [0-127],
    [`00 79`], [121], [`MasterEQ.HighFreq`], [0-127],
    [`00 7A`], [122], [`MasterEQ.HighGain`], [0-127],
    [`00 7B`], [123], [`ArpPatch [PART1].Enable`], [Off/On],
    [`00 7C`], [124], [`ArpPatch [PART1].ArpSrc_f`], [Off/On],
    [`00 7D`], [125], [`ArpPatch [PART1].Bank`], [0-1],
    [`00 7E`], [126], [`ArpPatch [PART1].Pattern`], [0-127],
    [`00 7F`], [139], [`ArpData [PART1].ArpMode`], [0-2],
    [`01 00`], [140], [`ArpData [PART1].NoteOrder`], [0-4],
    [`01 01`], [141], [`ArpData [PART1].OctaveRange`], [-4 to +4],
    [`01 02`], [142], [`ArpData [PART1].BiPolar`], [Off/On],
    [`01 03`], [143], [`ArpData [PART1].LatchKeys`], [Off/On],
    [`01 04`], [144], [`ArpData [PART1].RootNote`], [0-127],
    [`01 05`], [127], [`ArpPatch [PART2].Enable`], [Off/On],
    [`01 06`], [128], [`ArpPatch [PART2].ArpSrc_f`], [Off/On],
    [`01 07`], [129], [`ArpPatch [PART2].Bank`], [0-1],
    [`01 08`], [130], [`ArpPatch [PART2].Pattern`], [0-127],
    [`01 09`], [145], [`ArpData [PART2].ArpMode`], [0-2],
    [`01 0A`], [146], [`ArpData [PART2].NoteOrder`], [0-4],
    [`01 0B`], [147], [`ArpData [PART2].OctaveRange`], [-4 to +4],
    [`01 0C`], [148], [`ArpData [PART2].BiPolar`], [Off/On],
    [`01 0D`], [149], [`ArpData [PART2].LatchKeys`], [Off/On],
    [`01 0E`], [150], [`ArpData [PART2].RootNote`], [0-127],
    [`01 0F`], [131], [`ArpPatch [PART3].Enable`], [Off/On],
    [`01 10`], [132], [`ArpPatch [PART3].ArpSrc_f`], [Off/On],
    [`01 11`], [133], [`ArpPatch [PART3].Bank`], [0-1],
    [`01 12`], [134], [`ArpPatch [PART3].Pattern`], [0-127],
    [`01 13`], [151], [`ArpData [PART3].ArpMode`], [0-2],
    [`01 14`], [152], [`ArpData [PART3].NoteOrder`], [0-4],
    [`01 15`], [153], [`ArpData [PART3].OctaveRange`], [-4 to +4],
    [`01 16`], [154], [`ArpData [PART3].BiPolar`], [Off/On],
    [`01 17`], [155], [`ArpData [PART3].LatchKeys`], [Off/On],
    [`01 18`], [156], [`ArpData [PART3].RootNote`], [0-127],
    [`01 19`], [135], [`ArpPatch [PART4].Enable`], [Off/On],
    [`01 1A`], [136], [`ArpPatch [PART4].ArpSrc_f`], [Off/On],
    [`01 1B`], [137], [`ArpPatch [PART4].Bank`], [0-1],
    [`01 1C`], [138], [`ArpPatch [PART4].Pattern`], [0-127],
    [`01 1D`], [157], [`ArpData [PART4].ArpMode`], [0-2],
    [`01 1E`], [158], [`ArpData [PART4].NoteOrder`], [0-4],
    [`01 1F`], [159], [`ArpData [PART4].OctaveRange`], [-4 to +4],
    [`01 20`], [160], [`ArpData [PART4].BiPolar`], [Off/On],
    [`01 21`], [161], [`ArpData [PART4].LatchKeys`], [Off/On],
    [`01 22`], [162], [`ArpData [PART4].RootNote`], [0-127],
    [`01 23`], [163], [`PatchName[0]`], [0-127],
    [`01 24`], [164], [`PatchName[1]`], [0-127],
    [`01 25`], [165], [`PatchName[2]`], [0-127],
    [`01 26`], [166], [`PatchName[3]`], [0-127],
    [`01 27`], [167], [`PatchName[4]`], [0-127],
    [`01 28`], [168], [`PatchName[5]`], [0-127],
    [`01 29`], [169], [`PatchName[6]`], [0-127],
    [`01 2A`], [170], [`PatchName[7]`], [0-127],
    [`01 2B`], [171], [`PatchName[8]`], [0-127],
    [`01 2C`], [172], [`PatchName[9]`], [0-127],
  ),
  caption: [The 173 bytes of a Multi],
)

== The 4 parts

A part is a slot of the Multi. It plays 1 Single patch and adds its own channel strip, transposition,
key map and arpeggiator settings.

`PartMap [PARTn]` names the Single patch of part `n`:

- `Enable` turns the part on or off.
- `Bank` selects the bank, from `0` for bank A to `3` for bank D.
- `Program` selects the patch, from `0` to `127`.

The bank of `PartMap` is 0-based, while the bank of a message is 1-based. The 2 forms differ by 1:
`PartMap` bank `0` is message bank `01`.

`MltParam.PartSrc_f [PARTn]` is a value from `0` to `7`. Its 3 low bits select the source of the
channel strip, the transposition and the arpeggiator of the part: the Multi can use its own settings
or borrow the settings of the Single patch. #cref(<chap-multi-parts>) describes the 2 sources.

== The settings of a part

Each part has 4 groups of settings in the Multi block:

- `Transpose` sets the coarse and fine tune, the voice mode and the unison settings.
- `ChanStrip` sets the volume, the pan, the direct level, the 2 auxiliary sends and the insert
  effect.
- `KeyMap` sets the MIDI channel, the key range, the velocity range and the controller enable.
- `ArpPatch` and `ArpData` set the arpeggiator of the part.

`KeyMap [PARTn].Channel` runs from `0` to `16`. `KeyMap [PARTn].CtrlEnable_f` runs from `0` to `63`;
it is a bit field, and the specification does not assign a meaning to each bit.

The 3 fields `MltParam.Aux1ParamSrc`, `MltParam.Aux2ParamSrc` and `MltParam.MixerSrc` select the
source of the auxiliary effects and of the mixer, from `0` to `4`.

== The shared effects

The Multi carries 1 copy of the 30 effect and master parameters: the reverb, the delay, the mixer and
the master EQ. The meaning and the range of the 30 parameters are the same as in the Single patch;
#cref(<chap-reverb-master>) gives their description. The Multi block gives their Multi offsets.

== The dump order

The table is sorted by parameter offset. The block is stored by part, so the dump column jumps from
one group to the next. For instance, the 4 `PartMap [PARTn].Enable` fields are at dump `9`, `12`,
`15` and `18`, while the bank and program of part 1 are at dump `10` and `11`.

A reader decodes the block with the dump column. A host that reads 1 parameter uses the parameter
offset. The 2 columns are independent, as in the Single patch.
