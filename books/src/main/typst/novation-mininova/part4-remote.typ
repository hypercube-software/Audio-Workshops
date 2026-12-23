#import "../common/settings.typ": *
#import "lib.typ": *

#part("Remote control and firmware")

#chapter("CC and NRPN", l: "chap-remote")

The MiniNova receives 108 Control Change controllers and 382 NRPN parameters. The 2 sets are disjoint: a parameter is controlled either by a Control Change number or by an NRPN address. This chapter restates the complete official controller chart.

== The 3 ways to send a value

The instrument receives values in 3 forms: by Control Change, by NRPN, or by a packed bit field carried on 1 of 2 shared NRPN addresses.

A *Control Change* carries 1 byte: the controller number selects the parameter and the value is 0 to 127. For instance, `CC 74 = 100` sets Filter 1 Frequency.

An *NRPN* selects a parameter by a 2-part address, then carries its value. The address is written `group:index`, which is the `NRPN MSB:NRPN LSB` of the official chart:

- `CC 99` (NRPN MSB) = `group`, the high 7 bits of the address.
- `CC 98` (NRPN LSB) = `index`, the low 7 bits of the address.
- `CC 6` (Data Entry MSB) = the value, 0 to 127.
- `CC 38` (Data Entry LSB) = the low 7 bits of a 14-bit value.

The *Size* column of the NRPN tables below gives the value width: `1` for a 7-bit value sent on `CC 6`, `2` for a 14-bit value sent on `CC 6` and `CC 38`. For a parameter whose value is 0 to 127, send only `CC 99`, `CC 98` and `CC 6`. For a 14-bit value, send `CC 6` = high 7 bits then `CC 38` = low 7 bits; the value is `(CC 6 << 7) | CC 38`. The Tweak assignments `4:0` to `4:7` have the range 0 to 125 but use this 14-bit form: send `CC 6 = 0` and `CC 38 = value`.

For instance, NRPN `64:20` with value `1` (Global WheelLights) sends `CC 99 = 64`, `CC 98 = 20`, `CC 6 = 1`. In this notation, `CC 99` carries the high part of the *address* and `CC 38` carries the low part of a *value*; the low part of the address is on `CC 98`.

A *packed field* uses 1 of 2 shared NRPN addresses. Several fields share the address; the value is a full 7-bit byte that selects the field and carries its state or value:

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(6, fill: l_blue)[Field],
      bits(1, fill: l_orange)[State],
    ),
    (l_gray, [fixed 0]),
    (l_blue, [field selector]),
    (l_orange, [field state]),
  ),
  caption: [The value of NRPN 0:122],
) <fig-nrpn-122>

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[0],
      bits(5, fill: l_blue)[Field],
      bits(2, fill: l_orange)[Value],
    ),
    (l_gray, [fixed 0]),
    (l_blue, [field selector]),
    (l_orange, [field value]),
  ),
  caption: [The value of NRPN 0:123],
) <fig-nrpn-123>
The Value column of @tab-nrpn-122 and @tab-nrpn-123 gives the byte sent on `CC 6`. For instance, LFO2 CommonSync takes the values `26` (Normal) and `27` (Common): send `CC 99 = 0`, `CC 98 = 122`, `CC 6 = 27` to select Common.

== Notes on specific parameters

- *Tempo Rate* (`2:63`) is listed with the range 40 to 240 in the chart, while the official editor and the web editor give 40 to 250. Its 14-bit value is `(Data Entry MSB << 7) | Data Entry LSB`. On firmware 1.2.7.4 and on the unit running OS 1.1.6.9, the received NRPN `2:63` has no mapping and is ignored. The instrument emits `2:63` when its tempo changes. To change the tempo remotely, write the patch block pair at block offsets `0x1B2` (MSB) and `0x1B3` (LSB) with `SEND_PATCH` or `STORE_PATCH`: `value = (b[0x1B2] << 7) | b[0x1B3]`.
- *Category* (`2:64`) and *Genre* (`2:65`) are the patch metadata bytes at block offsets `0x12` and `0x13`; the chart marks them as used in the save menu.
- *Animate Hold* uses NRPN `60:0` to `60:7` with the 2 values 0 and 127; *Hold Button On* is `60:16` with 0 and 1.
- *Gator Levels* (`5:0` to `5:31`) control steps 1 to 32, values 0 to 7.
- *Vocoder Spectrum Levels* (`6:0` to `6:31`) hold the 32 spectrum levels; `6:32` is the command that resamples the spectrum from the microphone input.
- *Chorder Keys* (`7:17` to `7:25`) hold key 2 to key 10, with the number of semitones from the root.
- *Tweaks* (`4:0` to `4:7`) assign the 8 Tweak slots from the table of @sec-tweak-assignments; the value uses 14-bit data entry: `CC 6 = 0`, `CC 38 = value`.
- *Local Off/On* (CC 122), *All Sounds Off* (CC 120) and *All Notes Off* (CC 123) are MIDI channel-mode controllers. The value column gives their accepted values.
- *Breath Controller* (CC 2) is received and routed to the expression pedal.
- *Sustain Pedal* (CC 64) treats values 0 to 63 as Off and 64 to 127 as On.
- *Bank LSB* (CC 32) selects banks 1 to 3, which are banks A, B and C.
- The `(*1)` marker of the official chart identifies a global parameter edited with Data Entry MSB; #cref(<chap-settings>) gives the settings block offsets.

== The Control Change controllers

The table lists all 108 Control Change controllers in ascending controller order. The *Input* column gives the value received, and the *Mapped* column gives the internal value after scaling.

#figure(
  ptable(
    fill: row-fill((
      "MIDI", "MIDI", "Voice", "Voice", "MIDI", "Mixer", "Voice", "FX", "MIDI", "Voice", "Voice",
      "Voice", "Voice", "Osc123", "Osc123", "Osc123", "Osc1", "Osc1", "Osc1", "Osc1", "Osc1",
      "Osc1", "Osc1", "Osc1", "Osc1", "Osc1", "Osc2", "Osc2", "Osc2", "MIDI", "Osc2", "Osc2",
      "Osc2", "Osc2", "Osc2", "MIDI", "Osc2", "Osc2", "Osc3", "Osc3", "Osc3", "Osc3", "Osc3",
      "Osc3", "Osc3", "Osc3", "Osc3", "Osc3", "Mixer", "Mixer", "Mixer", "Mixer", "Mixer", "Mixer",
      "Mixer", "Mixer", "Mixer", "Filter", "Filter", "Filter1", "MIDI", "Filter1", "Filter1",
      "Filter1", "Envelope1", "Filter1", "Envelope1", "Envelope1", "Filter1", "Envelope1", "Osc",
      "Osc", "Filter1", "Filter1", "Filter2", "Filter2", "Filter2", "Filter2", "Filter2",
      "Filter2", "Filter2", "Filter2", "FX", "FX", "FX", "FX1", "FX2", "FX3", "FX4", "FX5", "MIDI",
      "MIDI", "MIDI", "MIDI", "Envelope", "Envelope1", "Envelope1", "Envelope1", "Envelope1",
      "Envelope1", "Envelope1", "Envelope1", "Envelope1", "Envelope1", "Envelope1", "MIDI", "MIDI",
      "MIDI",
    )),
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*CC*], [*Parameter*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1], [Modulation], [MIDI], [0 to 127], [0 to 127], [],
    [2], [Breath Controller], [MIDI], [0 to 127], [0 to 127], [Only received, routed to expression pedal.],
    [3], [PolyphonyMode], [Voice], [0 to 4], [0 to 4], [0=Mono, 1=Mono AG, 2=Poly 1, 3=Poly 2, 4=Mono 2],
    [5], [PortamentoRate], [Voice], [0 to 127], [0 to 127], [],
    [6], [Data Entry MSB], [MIDI], [0 to 127], [0 to 127], [],
    [8], [WetLevel], [Mixer], [0 to 127], [0 to 127], [],
    [9], [PreGlide], [Voice], [52 to 76], [-12 to 12], [],
    [10], [PanPosition], [FX], [0 to 127], [-64 to 63], [],
    [11], [Expression Controller], [MIDI], [0 to 127], [0 to 127], [Expression Pedal],
    [12], [PortamentoMode], [Voice], [0 to 1], [0 to 1], [0=Expo, 1=Linear],
    [13], [KeyboardOctave], [Voice], [124 to 4], [-4 to +4], [124=-4 octaves, 125=-3 octaves, 126=-2 octaves, 127=-1 octaves, 0=0 octave,],
    [14], [Unison], [Voice], [0 to 4], [0 to 4], [0=Off, 1, 2, 3, 4],
    [15], [UnisonDetune], [Voice], [0 to 127], [0 to 127], [],
    [16], [Drift], [Osc123], [0 to 127], [0 to 127], [],
    [17], [Phase], [Osc123], [0 to 120], [0 to 120], [(0 to 119 = 0° to 357°, 120=Free) in steps of 3°],
    [18], [FixedTranspose], [Osc123], [0 to 127], [0 to 127], [],
    [19], [Wave], [Osc1], [0 to 71], [0 to 71], [See @sec-waveforms],
    [20], [WaveInterpolate], [Osc1], [0 to 127], [0 to 127], [],
    [21], [PulseWidthIndex], [Osc1], [0 to 127], [-64 to 63], [],
    [22], [VirtualSyncDepth], [Osc1], [0 to 127], [0 to 127], [],
    [23], [Hardness], [Osc1], [0 to 127], [0 to 127], [],
    [24], [Density], [Osc1], [0 to 127], [0 to 127], [],
    [25], [DensityDetune], [Osc1], [0 to 127], [0 to 127], [],
    [26], [Semitones], [Osc1], [0 to 127], [-64 to 63], [],
    [27], [Cents], [Osc1], [0 to 127], [-64 to 63], [],
    [28], [PitchBend], [Osc1], [52 to 76], [-12 to 12], [],
    [29], [Wave], [Osc2], [0 to 71], [0 to 71], [See @sec-waveforms],
    [30], [WaveInterpolate], [Osc2], [0 to 127], [0 to 127], [],
    [31], [PulseWidthIndex], [Osc2], [0 to 127], [-64 to 63], [],
    [32], [Bank LSB], [MIDI], [0 to 127], [0 to 127], [Only banks 1-3 are implemented for banks 1=A, 2=B, 3=C],
    [33], [VirtualSyncDepth], [Osc2], [0 to 127], [0 to 127], [],
    [34], [Hardness], [Osc2], [0 to 127], [0 to 127], [],
    [35], [Density], [Osc2], [0 to 127], [0 to 127], [],
    [36], [DensityDetune], [Osc2], [0 to 127], [0 to 127], [],
    [37], [Semitones], [Osc2], [0 to 127], [-64 to 63], [],
    [38], [Data Entry LSB], [MIDI], [0 to 127], [0 to 127], [],
    [39], [Cents], [Osc2], [0 to 127], [-64 to 63], [],
    [40], [PitchBend], [Osc2], [52 to 76], [-12 to 12], [],
    [41], [Wave], [Osc3], [0 to 71], [0 to 71], [See @sec-waveforms],
    [42], [WaveInterpolate], [Osc3], [0 to 127], [0 to 127], [],
    [43], [PulseWidthIndex], [Osc3], [0 to 127], [-64 to 63], [],
    [44], [VirtualSyncDepth], [Osc3], [0 to 127], [0 to 127], [],
    [45], [Hardness], [Osc3], [0 to 127], [0 to 127], [],
    [46], [Density], [Osc3], [0 to 127], [0 to 127], [],
    [47], [DensityDetune], [Osc3], [0 to 127], [0 to 127], [],
    [48], [Semitones], [Osc3], [0 to 127], [-64 to 63], [],
    [49], [Cents], [Osc3], [0 to 127], [-64 to 63], [],
    [50], [PitchBend], [Osc3], [52 to 76], [-12 to 12], [],
    [51], [Osc1Level], [Mixer], [0 to 127], [0 to 127], [],
    [52], [Osc2Level], [Mixer], [0 to 127], [0 to 127], [],
    [53], [Osc3Level], [Mixer], [0 to 127], [0 to 127], [],
    [54], [RingModLevel13], [Mixer], [0 to 127], [0 to 127], [],
    [55], [RingModLevel23], [Mixer], [0 to 127], [0 to 127], [],
    [56], [NoiseLevel], [Mixer], [0 to 127], [0 to 127], [],
    [57], [NoiseColour], [Mixer], [0 to 3], [0 to 3], [0=White, 1=High, 2=Band, 3=HiBand],
    [58], [PreFXLevel], [Mixer], [52 to 82], [-12 to 18], [-12 to +18dB],
    [59], [PostFXLevel], [Mixer], [52 to 82], [-12 to 18], [-12 to +18dB],
    [60], [Routing], [Filter], [0 to 5], [0 to 5], [0=Bypass, 1=Single, 2=Series, 3=Parallel, 4=Parall 2, 5=Drum],
    [61], [Balance], [Filter], [0 to 127], [-64 to 63], [],
    [63], [Drive], [Filter1], [0 to 127], [0 to 127], [],
    [64], [Sustain Pedal], [MIDI], [0 to 127], [0 to 127], [0-63=Off, 64-127=On],
    [65], [DriveType], [Filter1], [0 to 6], [0 to 6], [0=Diode, 1=Valve, 2=Clipper, 3=XOver, 4=Rectify, 5=BitsDown, 6=RateDown],
    [68], [Type], [Filter1], [0 to 13], [0 to 13], [0=LP6NoRes, 1=LP12, 2=LP18, 3=LP24, 4=BP6/\\6, 5=BP12/\\12, 6=BP6/\\12,],
    [69], [Track], [Filter1], [0 to 127], [0 to 127], [],
    [70], [Sustain], [Envelope1], [0 to 127], [0 to 127], [],
    [71], [Resonance], [Filter1], [0 to 127], [0 to 127], [],
    [72], [Release], [Envelope1], [0 to 127], [0 to 127], [],
    [73], [Attack], [Envelope1], [0 to 127], [0 to 127], [],
    [74], [Frequency], [Filter1], [0 to 127], [0 to 127], [],
    [75], [Decay], [Envelope1], [0 to 127], [0 to 127], [],
    [76], [VibratoSpeed], [Osc], [0 to 127], [0 to 127], [],
    [77], [VibratoDepth], [Osc], [0 to 127], [0 to 127], [],
    [78], [QNormalise], [Filter1], [0 to 127], [0 to 127], [],
    [79], [Env2ToFreq], [Filter1], [0 to 127], [-64 to 63], [],
    [80], [Drive], [Filter2], [0 to 127], [0 to 127], [],
    [81], [DriveType], [Filter2], [0 to 6], [0 to 6], [See Filter1 Drive Type],
    [82], [Type], [Filter2], [0 to 13], [0 to 13], [See Filter1 Type],
    [83], [Frequency], [Filter2], [0 to 127], [0 to 127], [],
    [84], [Track], [Filter2], [0 to 127], [0 to 127], [],
    [85], [Resonance], [Filter2], [0 to 127], [0 to 127], [],
    [86], [QNormalise], [Filter2], [0 to 127], [0 to 127], [],
    [87], [Env2ToFreq], [Filter2], [0 to 127], [-64 to 63], [],
    [88], [PanRate], [FX], [0 to 127], [0 to 127], [],
    [89], [PanSync], [FX], [0 to 35], [0 to 35], [See @sec-sync-values],
    [90], [PanModDepth], [FX], [0 to 127], [0 to 127], [],
    [91], [Level], [FX1], [0 to 127], [0 to 127], [],
    [92], [Level], [FX2], [0 to 127], [0 to 127], [],
    [93], [Level], [FX3], [0 to 127], [0 to 127], [],
    [94], [Level], [FX4], [0 to 127], [0 to 127], [],
    [95], [Level], [FX5], [0 to 127], [0 to 127], [],
    [96], [Data Increment], [MIDI], [0 to 127], [0 to 127], [],
    [97], [Data Decrement], [MIDI], [0 to 127], [0 to 127], [],
    [98], [NRPN LSB], [MIDI], [0 to 127], [0 to 127], [],
    [99], [NRPN MSB], [MIDI], [0 to 127], [0 to 127], [],
    [106], [TrackCentre], [Envelope], [0 to 127], [0 to 127], [],
    [108], [Velocity], [Envelope1], [0 to 127], [-64 to 63], [],
    [109], [SustainRate], [Envelope1], [0 to 127], [-64 to 63], [],
    [110], [SustainTime], [Envelope1], [0 to 127], [0 to 127], [],
    [111], [ADRepeats], [Envelope1], [0 to 127], [0 to 127], [],
    [112], [AttackTrack], [Envelope1], [0 to 127], [-64 to 63], [],
    [113], [DecayTrack], [Envelope1], [0 to 127], [-64 to 63], [],
    [114], [LevelTrack], [Envelope1], [0 to 127], [-64 to 63], [],
    [115], [AttackSlope], [Envelope1], [0 to 127], [0 to 127], [],
    [116], [DecaySlope], [Envelope1], [0 to 127], [0 to 127], [],
    [117], [AnimTrigger], [Envelope1], [0 to 8], [0 to 8], [0=Off, 1=A1ReTrig, 2=A2ReTrig, 3=A3ReTrig, 4=A4ReTrig, 5=A5ReTrig,],
    [120], [All Sounds Off], [MIDI], [0], [0], [0=All Sounds Off],
    [122], [Local Off/On], [MIDI], [33, 99], [33, 99], [33=Local Off, 99=Local On],
    [123], [All Notes Off], [MIDI], [0], [0], [0=All Notes Off],
  ),
  caption: [The 108 Control Change controllers],
)

== The NRPN parameters

The tables list all 382 NRPN parameters, split by category: each section holds 1 colour family and the NRPN addresses keep their `group:index` form in the table. The 35 fields that share address `0:122` or `0:123` are listed under Packed fields. An address range in the index, such as `5:0-31`, covers the consecutive indices of the range; where a range row covers several indices, the parameter name applies to each index in order.

=== Envelopes

#figure(
  ptable(
    fill: row-fill((
      "Envelope2", "Envelope2", "Envelope2", "Envelope2", "Envelope2", "Envelope2", "Envelope2",
      "Envelope2", "Envelope2", "Envelope2", "Envelope2", "Envelope2", "Envelope2", "Envelope2",
      "Envelope3", "Envelope3", "Envelope3", "Envelope3", "Envelope3", "Envelope3", "Envelope3",
      "Envelope3", "Envelope3", "Envelope3", "Envelope3", "Envelope3", "Envelope3", "Envelope3",
      "Envelope4", "Envelope4", "Envelope4", "Envelope4", "Envelope4", "Envelope4", "Envelope4",
      "Envelope4", "Envelope4", "Envelope4", "Envelope4", "Envelope4", "Envelope4", "Envelope4",
      "Envelope5", "Envelope5", "Envelope5", "Envelope5", "Envelope5", "Envelope5", "Envelope5",
      "Envelope5", "Envelope5", "Envelope5", "Envelope5", "Envelope5", "Envelope5", "Envelope5",
      "Envelope6", "Envelope6", "Envelope6", "Envelope6", "Envelope6", "Envelope6", "Envelope6",
      "Envelope6", "Envelope6", "Envelope6", "Envelope6", "Envelope6", "Envelope6", "Envelope6",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [0:0], [Velocity], [1], [Envelope2], [0 to 127], [-64 to 63], [],
    [0:1], [Attack], [1], [Envelope2], [0 to 127], [0 to 127], [],
    [0:2], [Decay], [1], [Envelope2], [0 to 127], [0 to 127], [],
    [0:3], [Sustain], [1], [Envelope2], [0 to 127], [0 to 127], [],
    [0:4], [Release], [1], [Envelope2], [0 to 127], [0 to 127], [],
    [0:5], [SustainRate], [1], [Envelope2], [0 to 127], [-64 to 63], [],
    [0:6], [SustainTime], [1], [Envelope2], [0 to 127], [0 to 127], [],
    [0:7], [ADRepeats], [1], [Envelope2], [0 to 127], [0 to 127], [],
    [0:8], [AttackTrack], [1], [Envelope2], [0 to 127], [-64 to 63], [],
    [0:9], [DecayTrack], [1], [Envelope2], [0 to 127], [-64 to 63], [],
    [0:10], [LevelTrack], [1], [Envelope2], [0 to 127], [-64 to 63], [],
    [0:11], [AttackSlope], [1], [Envelope2], [0 to 127], [0 to 127], [],
    [0:12], [DecaySlope], [1], [Envelope2], [0 to 127], [0 to 127], [],
    [0:13], [AnimTrigger], [1], [Envelope2], [0 to 24], [0 to 24], [0=Off,],
    [0:14], [Delay], [1], [Envelope3], [0 to 127], [0 to 127], [],
    [0:15], [Attack], [1], [Envelope3], [0 to 127], [0 to 127], [],
    [0:16], [Decay], [1], [Envelope3], [0 to 127], [0 to 127], [],
    [0:17], [Sustain], [1], [Envelope3], [0 to 127], [0 to 127], [],
    [0:18], [Release], [1], [Envelope3], [0 to 127], [0 to 127], [],
    [0:19], [SustainRate], [1], [Envelope3], [0 to 127], [-64 to 63], [],
    [0:20], [SustainTime], [1], [Envelope3], [0 to 127], [0 to 127], [],
    [0:21], [ADRepeats], [1], [Envelope3], [0 to 127], [0 to 127], [],
    [0:22], [AttackTrack], [1], [Envelope3], [0 to 127], [-64 to 63], [],
    [0:23], [DecayTrack], [1], [Envelope3], [0 to 127], [-64 to 63], [],
    [0:24], [LevelTrack], [1], [Envelope3], [0 to 127], [-64 to 63], [],
    [0:25], [AttackSlope], [1], [Envelope3], [0 to 127], [0 to 127], [],
    [0:26], [DecaySlope], [1], [Envelope3], [0 to 127], [0 to 127], [],
    [0:27], [AnimTrigger], [1], [Envelope3], [0 to 24], [0 to 24], [See Env2 AnimTrigger],
    [0:28], [Delay], [1], [Envelope4], [0 to 127], [0 to 127], [],
    [0:29], [Attack], [1], [Envelope4], [0 to 127], [0 to 127], [],
    [0:30], [Decay], [1], [Envelope4], [0 to 127], [0 to 127], [],
    [0:31], [Sustain], [1], [Envelope4], [0 to 127], [0 to 127], [],
    [0:32], [Release], [1], [Envelope4], [0 to 127], [0 to 127], [],
    [0:33], [SustainRate], [1], [Envelope4], [0 to 127], [-64 to 63], [],
    [0:34], [SustainTime], [1], [Envelope4], [0 to 127], [0 to 127], [],
    [0:35], [ADRepeats], [1], [Envelope4], [0 to 127], [0 to 127], [],
    [0:36], [AttackTrack], [1], [Envelope4], [0 to 127], [-64 to 63], [],
    [0:37], [DecayTrack], [1], [Envelope4], [0 to 127], [-64 to 63], [],
    [0:38], [LevelTrack], [1], [Envelope4], [0 to 127], [-64 to 63], [],
    [0:39], [AttackSlope], [1], [Envelope4], [0 to 127], [0 to 127], [],
    [0:40], [DecaySlope], [1], [Envelope4], [0 to 127], [0 to 127], [],
    [0:41], [AnimTrigger], [1], [Envelope4], [0 to 24], [0 to 24], [See Env2 AnimTrigger],
    [0:42], [Delay], [1], [Envelope5], [0 to 127], [0 to 127], [],
    [0:43], [Attack], [1], [Envelope5], [0 to 127], [0 to 127], [],
    [0:44], [Decay], [1], [Envelope5], [0 to 127], [0 to 127], [],
    [0:45], [Sustain], [1], [Envelope5], [0 to 127], [0 to 127], [],
    [0:46], [Release], [1], [Envelope5], [0 to 127], [0 to 127], [],
    [0:47], [SustainRate], [1], [Envelope5], [0 to 127], [-64 to 63], [],
    [0:48], [SustainTime], [1], [Envelope5], [0 to 127], [0 to 127], [],
    [0:49], [ADRepeats], [1], [Envelope5], [0 to 127], [0 to 127], [],
    [0:50], [AttackTrack], [1], [Envelope5], [0 to 127], [-64 to 63], [],
    [0:51], [DecayTrack], [1], [Envelope5], [0 to 127], [-64 to 63], [],
    [0:52], [LevelTrack], [1], [Envelope5], [0 to 127], [-64 to 63], [],
    [0:53], [AttackSlope], [1], [Envelope5], [0 to 127], [0 to 127], [],
    [0:54], [DecaySlope], [1], [Envelope5], [0 to 127], [0 to 127], [],
    [0:55], [AnimTrigger], [1], [Envelope5], [0 to 24], [0 to 24], [See Env2 AnimTrigger],
    [0:56], [Delay], [1], [Envelope6], [0 to 127], [0 to 127], [],
    [0:57], [Attack], [1], [Envelope6], [0 to 127], [0 to 127], [],
    [0:58], [Decay], [1], [Envelope6], [0 to 127], [0 to 127], [],
    [0:59], [Sustain], [1], [Envelope6], [0 to 127], [0 to 127], [],
    [0:60], [Release], [1], [Envelope6], [0 to 127], [0 to 127], [],
    [0:61], [SustainRate], [1], [Envelope6], [0 to 127], [-64 to 63], [],
    [0:62], [SustainTime], [1], [Envelope6], [0 to 127], [0 to 127], [],
    [0:63], [ADRepeats], [1], [Envelope6], [0 to 127], [0 to 127], [],
    [0:64], [AttackTrack], [1], [Envelope6], [0 to 127], [-64 to 63], [],
    [0:65], [DecayTrack], [1], [Envelope6], [0 to 127], [-64 to 63], [],
    [0:66], [LevelTrack], [1], [Envelope6], [0 to 127], [-64 to 63], [],
    [0:67], [AttackSlope], [1], [Envelope6], [0 to 127], [0 to 127], [],
    [0:68], [DecaySlope], [1], [Envelope6], [0 to 127], [0 to 127], [],
    [0:69], [AnimTrigger], [1], [Envelope6], [0 to 24], [0 to 24], [See Env2 AnimTrigger],
  ),
  caption: [The Envelope NRPN parameters],
)

=== LFOs

#figure(
  ptable(
    fill: row-fill((
      "LFO1", "LFO1", "LFO1", "LFO1", "LFO1", "LFO1", "LFO1", "LFO2", "LFO2", "LFO2", "LFO2",
      "LFO2", "LFO2", "LFO2", "LFO3", "LFO3", "LFO3", "LFO3", "LFO3", "LFO3", "LFO3",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [0:70], [Waveform], [1], [LFO1], [0 to 37], [0 to 37], [],
    [0:71], [PhaseOffset], [1], [LFO1], [0 to 119], [0 to 119], [],
    [0:72], [SlewRate], [1], [LFO1], [0 to 127], [0 to 127], [],
    [0:74], [Delay], [1], [LFO1], [0 to 127], [0 to 127], [],
    [0:75], [DelaySync], [1], [LFO1], [0 to 35], [0 to 35], [See @sec-sync-values],
    [0:76], [Rate], [1], [LFO1], [0 to 127], [0 to 127], [],
    [0:77], [RateSync], [1], [LFO1], [0 to 35], [0 to 35], [See @sec-sync-values],
    [0:79], [Waveform], [1], [LFO2], [0 to 37], [0 to 37], [0=Sine, 1=Triangle, 2=Sawtooth, 3=Square, 4=Rand S/H, 5=Time],
    [0:80], [PhaseOffset], [1], [LFO2], [0 to 119], [0 to 119], [(0° to 357°) in steps of 3°],
    [0:81], [SlewRate], [1], [LFO2], [0 to 127], [0 to 127], [],
    [0:83], [Delay], [1], [LFO2], [0 to 127], [0 to 127], [],
    [0:84], [DelaySync], [1], [LFO2], [0 to 35], [0 to 35], [See @sec-sync-values],
    [0:85], [Rate], [1], [LFO2], [0 to 127], [0 to 127], [],
    [0:86], [RateSync], [1], [LFO2], [0 to 35], [0 to 35], [See @sec-sync-values],
    [0:88], [Waveform], [1], [LFO3], [0 to 37], [0 to 37], [],
    [0:89], [PhaseOffset], [1], [LFO3], [0 to 119], [0 to 119], [],
    [0:90], [SlewRate], [1], [LFO3], [0 to 127], [0 to 127], [],
    [0:92], [Delay], [1], [LFO3], [0 to 127], [0 to 127], [],
    [0:93], [DelaySync], [1], [LFO3], [0 to 35], [0 to 35], [See @sec-sync-values],
    [0:94], [Rate], [1], [LFO3], [0 to 127], [0 to 127], [],
    [0:95], [RateSync], [1], [LFO3], [0 to 35], [0 to 35], [See @sec-sync-values],
  ),
  caption: [The LFO NRPN parameters],
)

=== Effects routing

#figure(
  ptable(
    fill: row-fill((
      "FX", "FX", "FX1", "FX2", "FX3", "FX4", "FX5",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [0:97], [Routing], [1], [FX], [0 to 7], [0 to 7], [See User Manual for FX Routing Options],
    [0:98], [Feedback], [1], [FX], [0 to 127], [0 to 127], [],
    [0:99], [Select], [1], [FX1], [0 to 14], [0 to 14], [0=Bypass, 1=EQ, 2=Compres1, 3=Compres2, 4=Distort1, 5=Distort2, 6=Delay 1,],
    [0:100], [Select], [1], [FX2], [0 to 14], [0 to 14], [See FX1 Select],
    [0:101], [Select], [1], [FX3], [0 to 14], [0 to 14], [See FX1 Select],
    [0:102], [Select], [1], [FX4], [0 to 14], [0 to 14], [See FX1 Select],
    [0:103], [Select], [1], [FX5], [0 to 14], [0 to 14], [See FX1 Select],
  ),
  caption: [The effects routing NRPN parameters],
)

=== Distortion

#figure(
  ptable(
    fill: row-fill((
      "Distortion 1", "Distortion 1", "Distortion 1", "Distortion 2", "Distortion 2",
      "Distortion 2",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:0], [Type], [1], [Distortion 1], [0 to 6], [0 to 6], [0=Diode, 1=Valve, 2=Clipper, 3=XOver, 4=Rectify, 5=BitsDown, 6=RateDown],
    [1:1], [Compensation], [1], [Distortion 1], [0 to 127], [0 to 127], [],
    [1:2], [Level], [1], [Distortion 1], [52 to 82], [-12 to 18], [-12 to +18dB],
    [1:3], [Type], [1], [Distortion 2], [0 to 6], [0 to 6], [See Distortion 1 Type],
    [1:4], [Compensation], [1], [Distortion 2], [0 to 127], [0 to 127], [],
    [1:5], [Level], [1], [Distortion 2], [52 to 82], [-12 to 18], [See Distortion 1 Level],
  ),
  caption: [The Distortion NRPN parameters],
)

=== Delay

#figure(
  ptable(
    fill: row-fill((
      "Delay 1", "Delay 1", "Delay 1", "Delay 1", "Delay 1", "Delay 1", "Delay 2", "Delay 2",
      "Delay 2", "Delay 2", "Delay 2", "Delay 2",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:6], [Time], [1], [Delay 1], [0 to 127], [0 to 127], [],
    [1:7], [TimeSync], [1], [Delay 1], [0 to 35], [0 to 35], [See @sec-sync-values],
    [1:8], [Feedback], [1], [Delay 1], [0 to 127], [0 to 127], [],
    [1:9], [Width], [1], [Delay 1], [0 to 127], [0 to 127], [],
    [1:10], [LRRatio], [1], [Delay 1], [0 to 12], [0 to 12], [0=L 1:1 R, 1=L 4:3 R, 2=L 3:4 R, 3=L 3:2 R, 4=L 2:3 R, 5=L 2:1 R, 6=L 1:2 R, 7=L 3:1],
    [1:11], [SlewRate], [1], [Delay 1], [0 to 127], [0 to 127], [],
    [1:12], [Time], [1], [Delay 2], [0 to 127], [0 to 127], [],
    [1:13], [TimeSync], [1], [Delay 2], [0 to 35], [0 to 35], [See @sec-sync-values],
    [1:14], [Feedback], [1], [Delay 2], [0 to 127], [0 to 127], [],
    [1:15], [Width], [1], [Delay 2], [0 to 127], [0 to 127], [],
    [1:16], [LRRatio], [1], [Delay 2], [0 to 12], [0 to 12], [See Delay1 LR Ratio],
    [1:17], [SlewRate], [1], [Delay 2], [0 to 127], [0 to 127], [],
  ),
  caption: [The Delay NRPN parameters],
)

=== Reverb

#figure(
  ptable(
    fill: row-fill((
      "Reverb 1", "Reverb 1", "Reverb 1", "Reverb 2", "Reverb 2", "Reverb 2",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:18], [Type], [1], [Reverb 1], [0 to 5], [0 to 5], [0=Chamber, 1=SmlRoom, 2=Lrgroom, 3=SmlHall, 4=LrgHall, 5=GrtHall],
    [1:19], [Decay], [1], [Reverb 1], [0 to 127], [0 to 127], [],
    [1:20], [Damping], [1], [Reverb 1], [0 to 127], [0 to 127], [],
    [1:21], [Type], [1], [Reverb 2], [0 to 5], [0 to 5], [0=Chamber, 1=SmlRoom, 2=Lrgroom, 3=SmlHall, 4=LrgHall, 5=GrtHall],
    [1:22], [Decay], [1], [Reverb 2], [0 to 127], [0 to 127], [],
    [1:23], [Damping], [1], [Reverb 2], [0 to 127], [0 to 127], [],
  ),
  caption: [The Reverb NRPN parameters],
)

=== Chorus

#figure(
  ptable(
    fill: row-fill((
      "Chorus 1", "Chorus 1", "Chorus 1", "Chorus 1", "Chorus 1", "Chorus 1", "Chorus 2",
      "Chorus 2", "Chorus 2", "Chorus 2", "Chorus 2", "Chorus 2", "Chorus 3", "Chorus 3",
      "Chorus 3", "Chorus 3", "Chorus 3", "Chorus 3", "Chorus 4", "Chorus 4", "Chorus 4",
      "Chorus 4", "Chorus 4", "Chorus 4",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:24], [Type], [1], [Chorus 1], [0 to 1], [0 to 1], [0=Phaser, 1=Chorus],
    [1:25], [Rate], [1], [Chorus 1], [0 to 127], [0 to 127], [],
    [1:26], [RateSync], [1], [Chorus 1], [0 to 35], [0 to 35], [See @sec-sync-values],
    [1:27], [Feedback], [1], [Chorus 1], [0 to 127], [-64 to 63], [],
    [1:28], [ModDepth], [1], [Chorus 1], [0 to 127], [0 to 127], [],
    [1:29], [Delay], [1], [Chorus 1], [0 to 127], [0 to 127], [],
    [1:30], [Type], [1], [Chorus 2], [0 to 1], [0 to 1], [See Chorus 1 Type],
    [1:31], [Rate], [1], [Chorus 2], [0 to 127], [0 to 127], [],
    [1:32], [RateSync], [1], [Chorus 2], [0 to 35], [0 to 35], [See @sec-sync-values],
    [1:33], [Feedback], [1], [Chorus 2], [0 to 127], [-64 to 63], [],
    [1:34], [ModDepth], [1], [Chorus 2], [0 to 127], [0 to 127], [],
    [1:35], [Delay], [1], [Chorus 2], [0 to 127], [0 to 127], [],
    [1:36], [Type], [1], [Chorus 3], [0 to 1], [0 to 1], [See Chorus 1 Type],
    [1:37], [Rate], [1], [Chorus 3], [0 to 127], [0 to 127], [],
    [1:38], [RateSync], [1], [Chorus 3], [0 to 35], [0 to 35], [See @sec-sync-values],
    [1:39], [Feedback], [1], [Chorus 3], [0 to 127], [-64 to 63], [],
    [1:40], [ModDepth], [1], [Chorus 3], [0 to 127], [0 to 127], [],
    [1:41], [Delay], [1], [Chorus 3], [0 to 127], [0 to 127], [],
    [1:42], [Type], [1], [Chorus 4], [0 to 1], [0 to 1], [See Chorus 1 Type],
    [1:43], [Rate], [1], [Chorus 4], [0 to 127], [0 to 127], [],
    [1:44], [RateSync], [1], [Chorus 4], [0 to 35], [0 to 35], [See @sec-sync-values],
    [1:45], [Feedback], [1], [Chorus 4], [0 to 127], [-64 to 63], [],
    [1:46], [ModDepth], [1], [Chorus 4], [0 to 127], [0 to 127], [],
    [1:47], [Delay], [1], [Chorus 4], [0 to 127], [0 to 127], [],
  ),
  caption: [The Chorus NRPN parameters],
)

=== EQ

#figure(
  ptable(
    fill: row-fill((
      "EQ", "EQ", "EQ", "EQ", "EQ", "EQ",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [0:104], [BassFrequency], [1], [EQ], [0 to 127], [0 to 127], [],
    [0:105], [BassLevel], [1], [EQ], [0 to 127], [-64 to 63], [],
    [0:106], [MidFrequency], [1], [EQ], [0 to 127], [0 to 127], [],
    [0:107], [MidLevel], [1], [EQ], [0 to 127], [-64 to 63], [],
    [0:108], [TrebleFrequency], [1], [EQ], [0 to 127], [0 to 127], [],
    [0:109], [TrebleLevel], [1], [EQ], [0 to 127], [-64 to 63], [],
  ),
  caption: [The EQ NRPN parameters],
)

=== Compressors

#figure(
  ptable(
    fill: row-fill((
      "Compressor 1", "Compressor 1", "Compressor 1", "Compressor 1", "Compressor 1",
      "Compressor 1", "Compressor 2", "Compressor 2", "Compressor 2", "Compressor 2",
      "Compressor 2", "Compressor 2",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [0:110], [Ratio], [1], [Compressor 1], [0 to 127], [0 to 127], [],
    [0:111], [Threshold], [1], [Compressor 1], [0 to 60], [-60 to 0], [],
    [0:112], [Attack], [1], [Compressor 1], [0 to 127], [0 to 127], [],
    [0:113], [Release], [1], [Compressor 1], [0 to 127], [0 to 127], [],
    [0:114], [Hold], [1], [Compressor 1], [0 to 127], [0 to 127], [],
    [0:115], [Gain], [1], [Compressor 1], [0 to 127], [0 to 127], [],
    [0:116], [Ratio], [1], [Compressor 2], [0 to 127], [0 to 127], [],
    [0:117], [Threshold], [1], [Compressor 2], [0 to 60], [-60 to 0], [],
    [0:118], [Attack], [1], [Compressor 2], [0 to 127], [0 to 127], [],
    [0:119], [Release], [1], [Compressor 2], [0 to 127], [0 to 127], [],
    [0:120], [Hold], [1], [Compressor 2], [0 to 127], [0 to 127], [],
    [0:121], [Gain], [1], [Compressor 2], [0 to 127], [0 to 127], [],
  ),
  caption: [The Compressor NRPN parameters],
)

=== Gator

#figure(
  ptable(
    fill: row-fill((
      "Gator", "Gator", "Gator", "Gator", "Gator", "Gator",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:49], [RateSync], [1], [Gator], [0 to 35], [0 to 35], [See @sec-sync-values],
    [1:50], [Mode], [1], [Gator], [0 to 5], [0 to 5], [0=Mono16, 1=MonoAlt1, 2=MonoAlt2, 3=Stereo16, 4=SterAlt1, 5=SterAlt2],
    [1:52], [EdgeSlew], [1], [Gator], [0 to 127], [0 to 127], [],
    [1:53], [Hold], [1], [Gator], [0 to 127], [0 to 127], [],
    [1:54], [LRDelay], [1], [Gator], [0 to 127], [-64 to 63], [],
    [5:0-31], [Levels], [1], [Gator], [0 to 7], [0 to 7], [0-31 for Steps 1 to 32, 0-7 for respective Gator step level.],
  ),
  caption: [The Gator NRPN parameters],
)

=== Vocoder

#figure(
  ptable(
    fill: row-fill((
      "Vocoder", "Vocoder", "Vocoder", "Vocoder", "Vocoder", "Vocoder", "Vocoder", "Vocoder",
      "Vocoder", "Vocoder", "Vocoder", "Vocoder", "Vocoder",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:57], [Width], [1], [Vocoder], [0 to 127], [0 to 127], [],
    [1:58], [Sibilance], [1], [Vocoder], [0 to 127], [0 to 127], [],
    [1:59], [SpecShift], [1], [Vocoder], [0 to 127], [-64 to 63], [],
    [1:60], [SpecSpread], [1], [Vocoder], [0 to 127], [-64 to 63], [],
    [1:71], [Level], [1], [Vocoder], [0 to 127], [0 to 127], [],
    [1:72], [CarrierLevel], [1], [Vocoder], [0 to 127], [0 to 127], [],
    [1:73], [ModulatorLevel], [1], [Vocoder], [0 to 127], [0 to 127], [],
    [1:74], [Resonance], [1], [Vocoder], [0 to 127], [0 to 127], [],
    [1:75], [Decay], [1], [Vocoder], [0 to 127], [0 to 127], [],
    [1:76], [GateThreshold], [1], [Vocoder], [0 to 96], [-96 to 0], [],
    [1:77], [GateRelease], [1], [Vocoder], [0 to 127], [0 to 127], [],
    [6:0-31], [SpectrumLevels], [1], [Vocoder], [0 to 127], [0 to 127], [Vocal Tune Spectrum Levels for Spectra 0-31],
    [6:32], [SpectrumResample], [1], [Vocoder], [1], [1], [Command to resample spectrum from mic input],
  ),
  caption: [The Vocoder NRPN parameters],
)

=== Arpeggiator

#figure(
  ptable(
    fill: row-fill((
      "Arp", "Arp", "Arp", "Arp", "Arp", "Arp", "Arp1", "Arp2", "Arp3", "Arp4", "Arp5", "Arp6",
      "Arp7", "Arp8", "Arp", "Arp",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:62], [Octaves], [1], [Arp], [0 to 3], [1 to 4], [],
    [1:63], [RateSync], [1], [Arp], [0 to 18], [0 to 18], [],
    [1:64], [Gate], [1], [Arp], [1 to 127], [1 to 127], [],
    [1:65], [Mode], [1], [Arp], [0 to 6], [0 to 6], [0=Up, 1=Down, 2=UpDown, 3=UpDown2, 4=Played, 5=Random, 6=Chord],
    [1:66], [Pattern], [1], [Arp], [0 to 32], [0 to 32], [Only 0-18 are implemented],
    [1:68], [Swing], [1], [Arp], [1 to 99], [1 to 99], [],
    [60:32], [Step], [1], [Arp1], [0, 127], [0, 127], [0=Arp Step 1 Off, 1=Arp Step 1 On],
    [60:33], [Step], [1], [Arp2], [0, 127], [0, 127], [See Arp1 Step],
    [60:34], [Step], [1], [Arp3], [0, 127], [0, 127], [See Arp1 Step],
    [60:35], [Step], [1], [Arp4], [0, 127], [0, 127], [See Arp1 Step],
    [60:36], [Step], [1], [Arp5], [0, 127], [0, 127], [See Arp1 Step],
    [60:37], [Step], [1], [Arp6], [0, 127], [0, 127], [See Arp1 Step],
    [60:38], [Step], [1], [Arp7], [0, 127], [0, 127], [See Arp1 Step],
    [60:39], [Step], [1], [Arp8], [0, 127], [0, 127], [See Arp1 Step],
    [60:40], [Length], [1], [Arp], [2 to 8], [2 to 8], [Sets the Arp Length],
    [127:127], [Mininova], [1], [Arp], [0 to 1], [0 to 1], [Managed parameter for UltraNova compatibility],
  ),
  caption: [The Arpeggiator NRPN parameters],
)

=== Chorder

#figure(
  ptable(
    fill: row-fill((
      "Chorder", "Chorder", "Chorder", "Chorder",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:78], [Transpose], [1], [Chorder], [53 to 75], [-11 to 11], [],
    [1:79], [On], [1], [Chorder], [0, 1], [0, 1], [0=Off, 1=On],
    [7:16], [Chorder Count], [1], [Chorder], [0 to 10], [0 to 10], [Sets the number of keys used in the Chorder],
    [7:17-25], [Chorder Keys], [1], [Chorder], [0 to 127], [0 to 127], [NRPNLow: 17=Key 2 .. 25=Key 10, Value=Number of semitones from the root],
  ),
  caption: [The Chorder NRPN parameters],
)

=== VocalTune

#figure(
  ptable(
    fill: row-fill((
      "VocalTune", "VocalTune", "VocalTune", "VocalTune", "VocalTune", "VocalTune", "VocalTune",
      "VocalTune", "VocalTune",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:80], [Shift], [1], [VocalTune], [40 to 88], [-24 to 24], [],
    [1:81], [Bend], [1], [VocalTune], [40 to 88], [-24 to 24], [],
    [2:56], [ScaleType], [1], [VocalTune], [0 to 5], [0 to 5], [0=Played, 1=Chromatic, 2=Major, 3=NatMinor, 4=HarMinor, 5=MelMinor],
    [2:57], [ScaleKey], [1], [VocalTune], [0 to 11], [0 to 11], [0=C, 1=C\#, 2=D, 3=D\#, 4=E, 5=F, 6=F\#, 7=G, 8=G\#, 9=A, 10=A\#, 11=B],
    [2:58], [CorrectionTime], [1], [VocalTune], [0 to 127], [0 to 127], [],
    [2:59], [Level], [1], [VocalTune], [0 to 127], [0 to 127], [],
    [2:60], [Vibrato], [1], [VocalTune], [0 to 127], [0 to 127], [],
    [2:61], [VibratoModWheel], [1], [VocalTune], [0 to 127], [0 to 127], [],
    [2:62], [VibratoRate], [1], [VocalTune], [0 to 127], [0 to 127], [],
  ),
  caption: [The VocalTune NRPN parameters],
)

=== Animate

#figure(
  ptable(
    fill: row-fill((
      "Animate1", "Animate2", "Animate3", "Animate4", "Animate5", "Animate6", "Animate7",
      "Animate8", "Animate",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [60:0], [Hold], [1], [Animate1], [0, 127], [0, 127], [],
    [60:1], [Hold], [1], [Animate2], [0, 127], [0, 127], [],
    [60:2], [Hold], [1], [Animate3], [0, 127], [0, 127], [],
    [60:3], [Hold], [1], [Animate4], [0, 127], [0, 127], [],
    [60:4], [Hold], [1], [Animate5], [0, 127], [0, 127], [],
    [60:5], [Hold], [1], [Animate6], [0, 127], [0, 127], [],
    [60:6], [Hold], [1], [Animate7], [0, 127], [0, 127], [],
    [60:7], [Hold], [1], [Animate8], [0, 127], [0, 127], [],
    [60:16], [Hold Button On], [1], [Animate], [0 to 1], [0 to 1], [0=Animate Hold Off, 1=Animate Hold On],
  ),
  caption: [The Animate NRPN parameters],
)

=== Tweaks

The 8 Tweak assignments use the range 0 to 125, but their NRPN value is a 14-bit data entry: send `CC 6 = 0` as the high 7 bits and `CC 38 = value` as the low 7 bits.

#figure(
  ptable(
    fill: row-fill((
      "Tweaks", "Tweaks", "Tweaks", "Tweaks", "Tweaks", "Tweaks", "Tweaks", "Tweaks",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [4:0], [Tweak 1 Assignment], [2], [Tweaks], [0 to 125], [0 to 125], [See @sec-tweak-assignments],
    [4:1], [Tweak 2 Assignment], [2], [Tweaks], [0 to 125], [0 to 125], [See @sec-tweak-assignments],
    [4:2], [Tweak 3 Assignment], [2], [Tweaks], [0 to 125], [0 to 125], [See @sec-tweak-assignments],
    [4:3], [Tweak 4 Assignment], [2], [Tweaks], [0 to 125], [0 to 125], [See @sec-tweak-assignments],
    [4:4], [Tweak 5 Assignment], [2], [Tweaks], [0 to 125], [0 to 125], [See @sec-tweak-assignments],
    [4:5], [Tweak 6 Assignment], [2], [Tweaks], [0 to 125], [0 to 125], [See @sec-tweak-assignments],
    [4:6], [Tweak 7 Assignment], [2], [Tweaks], [0 to 125], [0 to 125], [See @sec-tweak-assignments],
    [4:7], [Tweak 8 Assignment], [2], [Tweaks], [0 to 125], [0 to 125], [See @sec-tweak-assignments],
  ),
  caption: [The Tweaks NRPN parameters],
)

=== Modulation matrix

#figure(
  ptable(
    fill: row-fill((
      "ModMatrix1", "ModMatrix1", "ModMatrix1", "ModMatrix1", "ModMatrix1", "ModMatrix2",
      "ModMatrix2", "ModMatrix2", "ModMatrix2", "ModMatrix2", "ModMatrix3", "ModMatrix3",
      "ModMatrix3", "ModMatrix3", "ModMatrix3", "ModMatrix4", "ModMatrix4", "ModMatrix4",
      "ModMatrix4", "ModMatrix4", "ModMatrix5", "ModMatrix5", "ModMatrix5", "ModMatrix5",
      "ModMatrix5", "ModMatrix6", "ModMatrix6", "ModMatrix6", "ModMatrix6", "ModMatrix6",
      "ModMatrix7", "ModMatrix7", "ModMatrix7", "ModMatrix7", "ModMatrix7", "ModMatrix8",
      "ModMatrix8", "ModMatrix8", "ModMatrix8", "ModMatrix8", "ModMatrix9", "ModMatrix9",
      "ModMatrix9", "ModMatrix9", "ModMatrix9", "ModMatrix10", "ModMatrix10", "ModMatrix10",
      "ModMatrix10", "ModMatrix10", "ModMatrix11", "ModMatrix11", "ModMatrix11", "ModMatrix11",
      "ModMatrix11", "ModMatrix12", "ModMatrix12", "ModMatrix12", "ModMatrix12", "ModMatrix12",
      "ModMatrix13", "ModMatrix13", "ModMatrix13", "ModMatrix13", "ModMatrix13", "ModMatrix14",
      "ModMatrix14", "ModMatrix14", "ModMatrix14", "ModMatrix14", "ModMatrix15", "ModMatrix15",
      "ModMatrix15", "ModMatrix15", "ModMatrix15", "ModMatrix16", "ModMatrix16", "ModMatrix16",
      "ModMatrix16", "ModMatrix16", "ModMatrix17", "ModMatrix17", "ModMatrix17", "ModMatrix17",
      "ModMatrix17", "ModMatrix18", "ModMatrix18", "ModMatrix18", "ModMatrix18", "ModMatrix18",
      "ModMatrix19", "ModMatrix19", "ModMatrix19", "ModMatrix19", "ModMatrix19", "ModMatrix20",
      "ModMatrix20", "ModMatrix20", "ModMatrix20", "ModMatrix20",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [1:83], [Source1], [1], [ModMatrix1], [0 to 18], [0 to 18], [0=Direct,],
    [1:84], [Source2], [1], [ModMatrix1], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:85], [AnimTrigger], [1], [ModMatrix1], [0 to 8], [0 to 8], [0=Off,],
    [1:86], [Depth], [1], [ModMatrix1], [0 to 127], [-64 to 63], [],
    [1:87], [Destination], [1], [ModMatrix1], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [1:88], [Source1], [1], [ModMatrix2], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:89], [Source2], [1], [ModMatrix2], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:90], [AnimTrigger], [1], [ModMatrix2], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [1:91], [Depth], [1], [ModMatrix2], [0 to 127], [-64 to 63], [],
    [1:92], [Destination], [1], [ModMatrix2], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [1:93], [Source1], [1], [ModMatrix3], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:94], [Source2], [1], [ModMatrix3], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:95], [AnimTrigger], [1], [ModMatrix3], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [1:96], [Depth], [1], [ModMatrix3], [0 to 127], [-64 to 63], [],
    [1:97], [Destination], [1], [ModMatrix3], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [1:98], [Source1], [1], [ModMatrix4], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:99], [Source2], [1], [ModMatrix4], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:100], [AnimTrigger], [1], [ModMatrix4], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [1:101], [Depth], [1], [ModMatrix4], [0 to 127], [-64 to 63], [],
    [1:102], [Destination], [1], [ModMatrix4], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [1:103], [Source1], [1], [ModMatrix5], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:104], [Source2], [1], [ModMatrix5], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:105], [AnimTrigger], [1], [ModMatrix5], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [1:106], [Depth], [1], [ModMatrix5], [0 to 127], [-64 to 63], [],
    [1:107], [Destination], [1], [ModMatrix5], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [1:108], [Source1], [1], [ModMatrix6], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:109], [Source2], [1], [ModMatrix6], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:110], [AnimTrigger], [1], [ModMatrix6], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [1:111], [Depth], [1], [ModMatrix6], [0 to 127], [-64 to 63], [],
    [1:112], [Destination], [1], [ModMatrix6], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [1:113], [Source1], [1], [ModMatrix7], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:114], [Source2], [1], [ModMatrix7], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:115], [AnimTrigger], [1], [ModMatrix7], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [1:116], [Depth], [1], [ModMatrix7], [0 to 127], [-64 to 63], [],
    [1:117], [Destination], [1], [ModMatrix7], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [1:118], [Source1], [1], [ModMatrix8], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:119], [Source2], [1], [ModMatrix8], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:120], [AnimTrigger], [1], [ModMatrix8], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [1:121], [Depth], [1], [ModMatrix8], [0 to 127], [-64 to 63], [],
    [1:122], [Destination], [1], [ModMatrix8], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [1:123], [Source1], [1], [ModMatrix9], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:124], [Source2], [1], [ModMatrix9], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [1:125], [AnimTrigger], [1], [ModMatrix9], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [1:126], [Depth], [1], [ModMatrix9], [0 to 127], [-64 to 63], [],
    [1:127], [Destination], [1], [ModMatrix9], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:0], [Source1], [1], [ModMatrix10], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:1], [Source2], [1], [ModMatrix10], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:2], [AnimTrigger], [1], [ModMatrix10], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:3], [Depth], [1], [ModMatrix10], [0 to 127], [-64 to 63], [],
    [2:4], [Destination], [1], [ModMatrix10], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:5], [Source1], [1], [ModMatrix11], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:6], [Source2], [1], [ModMatrix11], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:7], [AnimTrigger], [1], [ModMatrix11], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:8], [Depth], [1], [ModMatrix11], [0 to 127], [-64 to 63], [],
    [2:9], [Destination], [1], [ModMatrix11], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:10], [Source1], [1], [ModMatrix12], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:11], [Source2], [1], [ModMatrix12], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:12], [AnimTrigger], [1], [ModMatrix12], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:13], [Depth], [1], [ModMatrix12], [0 to 127], [-64 to 63], [],
    [2:14], [Destination], [1], [ModMatrix12], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:15], [Source1], [1], [ModMatrix13], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:16], [Source2], [1], [ModMatrix13], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:17], [AnimTrigger], [1], [ModMatrix13], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:18], [Depth], [1], [ModMatrix13], [0 to 127], [-64 to 63], [],
    [2:19], [Destination], [1], [ModMatrix13], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:20], [Source1], [1], [ModMatrix14], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:21], [Source2], [1], [ModMatrix14], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:22], [AnimTrigger], [1], [ModMatrix14], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:23], [Depth], [1], [ModMatrix14], [0 to 127], [-64 to 63], [],
    [2:24], [Destination], [1], [ModMatrix14], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:25], [Source1], [1], [ModMatrix15], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:26], [Source2], [1], [ModMatrix15], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:27], [AnimTrigger], [1], [ModMatrix15], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:28], [Depth], [1], [ModMatrix15], [0 to 127], [-64 to 63], [],
    [2:29], [Destination], [1], [ModMatrix15], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:30], [Source1], [1], [ModMatrix16], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:31], [Source2], [1], [ModMatrix16], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:32], [AnimTrigger], [1], [ModMatrix16], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:33], [Depth], [1], [ModMatrix16], [0 to 127], [-64 to 63], [],
    [2:34], [Destination], [1], [ModMatrix16], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:35], [Source1], [1], [ModMatrix17], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:36], [Source2], [1], [ModMatrix17], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:37], [AnimTrigger], [1], [ModMatrix17], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:38], [Depth], [1], [ModMatrix17], [0 to 127], [-64 to 63], [],
    [2:39], [Destination], [1], [ModMatrix17], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:40], [Source1], [1], [ModMatrix18], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:41], [Source2], [1], [ModMatrix18], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:42], [AnimTrigger], [1], [ModMatrix18], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:43], [Depth], [1], [ModMatrix18], [0 to 127], [-64 to 63], [],
    [2:44], [Destination], [1], [ModMatrix18], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:45], [Source1], [1], [ModMatrix19], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:46], [Source2], [1], [ModMatrix19], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:47], [AnimTrigger], [1], [ModMatrix19], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:48], [Depth], [1], [ModMatrix19], [0 to 127], [-64 to 63], [],
    [2:49], [Destination], [1], [ModMatrix19], [0 to 69], [0 to 69], [See @sec-mod-destinations],
    [2:50], [Source1], [1], [ModMatrix20], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:51], [Source2], [1], [ModMatrix20], [0 to 18], [0 to 18], [See ModMatrix1 Source1],
    [2:52], [AnimTrigger], [1], [ModMatrix20], [0 to 8], [0 to 8], [See ModMatrix1 AnimTrigger],
    [2:53], [Depth], [1], [ModMatrix20], [0 to 127], [-64 to 63], [],
    [2:54], [Destination], [1], [ModMatrix20], [0 to 69], [0 to 69], [See @sec-mod-destinations],
  ),
  caption: [The modulation matrix NRPN parameters],
)

=== Global settings

#figure(
  ptable(
    fill: row-fill((
      "Global", "Global", "Global", "Global", "Global", "Global", "Global", "Global", "Global",
      "Global", "Global", "Global", "Global",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [64:0], [Global Protect], [1], [Global], [0, 1], [0, 1], [0=Protect Off, 1=Protect On (\*1)],
    [64:4], [Global MIDIChannel], [1], [Global], [0, 15], [0, 15], [(\*1)],
    [64:6], [Global TuningCents], [1], [Global], [15 to 114], [-50 to +50], [(\*1)],
    [64:7], [Global Transpose], [1], [Global], [40 to 88], [-24 to +24], [(\*1)],
    [64:9], [Global VelocityCurve], [1], [Global], [0 to 127], [0 to 127], [0=Low, 1=Medium, 2=High, 3=Switch, 4-127=Fixed Velocity (\*1)],
    [64:11], [Global ClockSource], [1], [Global], [0 to 3], [0 to 3], [0=Internal, 1=USB, 2=DIN, 3=Auto (\*1)],
    [64:14], [Global SustainPedal], [1], [Global], [0 to 2], [0 to 2], [0=Auto, 1=N.Open, 2=N.Closed (\*1)],
    [64:20], [Global WheelLights], [1], [Global], [0, 1], [0, 1], [0=Off, 1=On (\*1)],
    [64:21], [Global PotPickup], [1], [Global], [0, 1], [0, 1], [0=Off, 1=On (\*1)],
    [64:22], [Global StandbyMode], [1], [Global], [0 to 2], [0 to 2], [0=Off, 1=On, 2=10 mins (\*1)],
    [64:23], [Global ArpMIDI], [1], [Global], [0, 1], [0, 1], [0=MIDI-\>Arp, 1=Arp-\>MIDI (\*1)],
    [64:28], [Audio InputGain], [1], [Global], [21 to 97], [21 to 97], [21=Off, 22-97=-10dB - 65dB in 1dB steps (\*1)],
    [64:30], [Audio InputFX], [1], [Global], [0 to 127], [0 to 127], [(\*1)],
  ),
  caption: [The global settings NRPN parameters],
)

=== Patch

#figure(
  ptable(
    fill: row-fill((
      "Patch", "Patch", "Patch", "Patch",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [2:64], [Category], [1], [Patch], [0 to 14], [0 to 14], [Used in save menu],
    [2:65], [Genre], [1], [Patch], [0 to 9], [0 to 9], [Used in save menu],
    [63:0], [Patch Select], [1], [Patch], [0, 1, 2], [0, 1, 2], [0=Decrement Patch, 1=Get Program Change, 2=Increment Patch (\*1)],
    [63:1], [Bank Select], [1], [Patch], [1, 2, 3], [1, 2, 3], [1=Bank A, 2=Bank B, 3=Bank C],
  ),
  caption: [The patch NRPN parameters],
)

=== MIDI

#figure(
  ptable(
    fill: row-fill((
      "MIDI",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [2:63], [Tempo Rate], [2], [MIDI], [40 to 240], [40 to 240], [Tempo in BPM],
  ),
  caption: [The MIDI NRPN parameters],
)

=== Packed fields

#figure(
  ptable(
    fill: row-fill((
      "Switches", "Switches",
    )),
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*NRPN*], [*Parameter*], [*Size*], [*Category*], [*Input*], [*Mapped*], [*Notes*]),
    [0:122], [Packed switch fields], [1], [Switches], [See @tab-nrpn-122], [0 or 1], [See @fig-nrpn-122 and @tab-nrpn-122],
    [0:123], [Packed 2-bit fields], [1], [Switches], [See @tab-nrpn-123], [0 to 3], [See @fig-nrpn-123 and @tab-nrpn-123],
  ),
  caption: [The packed NRPN addresses],
)

#figure(
  ptable(
    fill: row-fill((
      "Filter", "Filter", "Envelope1", "Envelope2", "Envelope3", "Envelope4", "Envelope5",
      "Envelope6", "LFO1", "LFO1", "LFO1", "LFO1", "LFO2", "LFO2", "LFO2", "LFO2", "LFO3", "LFO3",
      "LFO3", "LFO3", "Gator", "Gator", "Gator", "Vocoder", "Vocoder", "Vocoder", "Vocoder",
      "Vocoder", "Arp", "Arp",
    )),
    columns: (auto, auto, auto, 1fr),
    head([*Values*], [*Parameter*], [*Category*], [*Meaning*]),
    [42 / 43], [FreqLink], [Filter], [42=FreqLink Off, 43=FreqLink On],
    [44 / 45], [ResLink], [Filter], [44=Off, 45=On],
    [0 / 1], [Trigger], [Envelope1], [0=Single, 1=Multi],
    [2 / 3], [Trigger], [Envelope2], [2=Single, 3=Multi],
    [4 / 5], [Trigger], [Envelope3], [4=Single, 5=Multi],
    [6 / 7], [Trigger], [Envelope4], [6=Single, 7=Multi],
    [8 / 9], [Trigger], [Envelope5], [8=Single, 9=Multi],
    [10 / 11], [Trigger], [Envelope6], [10=Single, 11=Multi],
    [12 / 13], [OneShot], [LFO1], [12=Normal, 13=OneShot],
    [14 / 15], [KeySync], [LFO1], [14=FreeRun, 15=KeySync],
    [16 / 17], [CommonSync], [LFO1], [16=Normal, 17=Common],
    [18 / 19], [DelayTrigger], [LFO1], [18=Single, 19=Multi],
    [22 / 23], [OneShot], [LFO2], [22=Normal, 23=OneShot],
    [24 / 25], [KeySync], [LFO2], [24=FreeRun, 25=KeySync],
    [26 / 27], [CommonSync], [LFO2], [26=Normal, 27=Common],
    [28 / 29], [DelayTrigger], [LFO2], [28=Single, 29=Multi],
    [32 / 33], [OneShot], [LFO3], [32=Normal, 33=OneShot],
    [34 / 35], [KeySync], [LFO3], [34=FreeRun, 35=KeySync],
    [36 / 37], [CommonSync], [LFO3], [36=Normal, 37=Common],
    [38 / 39], [DelayTrigger], [LFO3], [38=Single, 39=Multi],
    [52 / 53], [On], [Gator], [52=Off, 53=On],
    [54 / 55], [KeySync], [Gator], [54=FreeRun, 55=KeySync],
    [56 / 57], [KeyLatch], [Gator], [56=LatchOff, 57=LatchOn],
    [58 / 59], [On], [Vocoder], [58=Off, 59=On],
    [60 / 61], [SibilanceType], [Vocoder], [60=HiPass, 61=Noise],
    [62 / 63], [Freeze], [Vocoder], [62=UnFreeze, 63=Freeze],
    [64 / 65], [AllMax], [Vocoder], [64=AllMax Off, 65=AllMax On],
    [66 / 67], [VocoderInput], [Vocoder], [66=Audio In, 67=VTOutput],
    [46 / 47], [On], [Arp], [46=Off, 47=On],
    [50 / 51], [KeyLatch], [Arp], [50=Latch Off, 51=Latch On],
  ),
  caption: [The fields of NRPN 0:122],
)  <tab-nrpn-122>

#figure(
  ptable(
    fill: row-fill((
      "LFO1", "LFO2", "LFO3", "VocalTune", "VocalTune",
    )),
    columns: (auto, auto, auto, auto, 1fr),
    head([*Values*], [*Parameter*], [*Category*], [*Mapped*], [*Meaning*]),
    [0 to 3], [FadeMode], [LFO1], [0 to 3], [0=Fade In, 1=Fade Out, 2=Gate In, 3=Gate Out],
    [4 to 7], [FadeMode], [LFO2], [0 to 3], [See LFO1 FadeMode],
    [4 to 7], [FadeMode], [LFO3], [0 to 3], [See LFO1 FadeMode],
    [16 to 19], [Mode], [VocalTune], [16 to 19], [16=Off, 17=Scale Correction, 18=KBCtrl, 19=Pitch],
    [25 to 27], [Insert], [VocalTune], [20 to 22], [20=PreFilter, 21=PostFilter, 22=PreFx],
  ),
  caption: [The fields of NRPN 0:123],
)  <tab-nrpn-123>

