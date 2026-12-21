#import "../common/settings.typ": *
#import "lib.typ": *

#part("Remote control and system messages")

#chapter("CC and NRPN", l: "chap-remote")

The Summit receives most of its parameters as MIDI controllers. A parameter is reached by a Control Change, by a
14-bit NRPN, or by a pair of Control Changes that carries an 8-bit value.

== The 3 ways to send a value

A *Control Change* carries 1 byte: the controller number selects the parameter and the value is 0 to 127.

An *NRPN* carries a 14-bit parameter number and a 14-bit value. The number is sent by 2 Control Changes, then the
value by 2 more:

#nonum[
```
CC 99 = parameter number, high 7 bits
CC 98 = parameter number, low 7 bits
CC 6  = value, high 7 bits
CC 38 = value, low 7 bits
```
]

This guide writes an NRPN number as `group:index` in decimal, for instance `0:52` or `25:13`. In MIDI CC terms,
`25:13` means `CC 99 = 25` and `CC 98 = 13`. The group is the high 7 bits of the parameter number and the index is
the low 7 bits.

A *CC pair* carries an 8-bit value over 2 controller numbers. The first number carries the 7 high bits; the second
carries the low bit in bit 6, exactly like the 8-bit encoding of #cref(<chap-encodings>). The table writes the 2 numbers
as `23,55`: send the value's high part to CC 23 and the low part to CC 55.

The *Default* column reproduces the factory value of the controller source. A few entries differ from the factory
value of the same field in the patch block, because the 2 tables were established from different observations. For a
new patch, the patch block of Part II is the reference; for a parameter that a controller reports, the controller
table is the reference.

== Voice and oscillators

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*Parameter*], [*Type*], [*Number*], [*Range*], [*Default*], [*Notes*]),
    [Patch category], [NRPN], [0:0], [0 to 14], [0], [See @sec-categories],
    [Patch genre], [NRPN], [0:1], [0 to 9], [0], [Unused on the Summit],
    [Voice mode], [NRPN], [0:2], [0 to 4], [3], [0 Mono, 1 Mono LG, 2 Mono 2, 3 Poly, 4 Poly 2],
    [Voice unison], [NRPN], [0:3], [0 to 4], [0], [The 5 values of the unison field],
    [Voice unison detune], [NRPN], [0:4], [0 to 127], [25], [],
    [Voice spread], [NRPN], [0:5], [0 to 127], [0], [The stereo spread of the voices],
    [Voice spread mode], [NRPN], [0:52], [0 to 3], [0], [0 Diverge, 1 Alternate, 2 Diverge 2, 3 NoteVal],
    [Voice pan position], [NRPN], [0:51], [0 to 127], [64], [−64 to +63, 64 is centre],
    [Voice keyboard octave], [NRPN], [0:6], [61 to 67], [64], [−3 to +3 octaves, 64 is 0],
    [Glide time], [CC], [5], [0 to 127], [0], [],
    [Voice pre-glide], [NRPN], [0:7], [52 to 76], [64], [−12 to +12 semitones, 64 is 0],
    [Glide on], [CC], [35], [0 to 1], [0], [0 off, 1 on],
    [Oscillator common diverge], [NRPN], [0:9], [0 to 127], [0], [],
    [Oscillator common drift], [NRPN], [0:10], [0 to 127], [0], [],
    [Oscillator common tuning table], [NRPN], [25:06], [0 to 16], [0], [0 None, 1 to 16 the tuning table],
    [Oscillator common noise LPF], [NRPN], [0:11], [0 to 127], [127], [],
    [Oscillator common noise HPF], [NRPN], [0:12], [0 to 127], [0], [],
    [Oscillator common key sync], [NRPN], [0:13], [0 to 1], [1], [0 off, 1 on],
    [Oscillator 1 range], [CC], [3], [63 to 66], [64], [−1 to +2],
    [Oscillator 1 coarse], [CC pair], [14, 46], [0 to 255], [128], [−128 to +127, 128 is 0],
    [Oscillator 1 fine], [CC pair], [15, 47], [28 to 228], [128], [−100 to +100 cents, 128 is 0],
    [Oscillator 1 mod envelope 2 > pitch], [CC], [9], [1 to 127], [64], [−63 to +63, 64 is 0],
    [Oscillator 1 LFO 2 > pitch], [CC pair], [16, 48], [1 to 255], [128], [−127 to +127, 128 is 0],
    [Oscillator 1 waveform], [NRPN], [0:14], [0 to 4], [0], [0 Sine, 1 Triangle, 2 Saw, 3 Square, 4 More],
    [Oscillator 1 waveform more], [NRPN], [0:15], [4 to 73], [0], [The wavetable of *More*],
    [Oscillator 1 shape source], [NRPN], [0:16], [0 to 2], [0], [],
    [Oscillator 1 manual shape], [CC], [12], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Oscillator 1 mod envelope 1 > shape], [CC], [119], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Oscillator 1 LFO 1 > shape], [CC], [33], [1 to 127], [64], [−64 to +63, 64 is 0],
    [Oscillator 1 VSync], [CC], [34], [0 to 127], [0], [],
    [Oscillator 1 saw density], [NRPN], [0:17], [0 to 127], [0], [],
    [Oscillator 1 saw density detune], [NRPN], [0:18], [0 to 127], [0], [],
    [Oscillator 1 fixed note], [NRPN], [0:19], [0 to 88], [0], [0 off, 1 to 88 keys],
    [Oscillator 1 bend range], [NRPN], [0:20], [40 to 88], [76], [−24 to +24 semitones, 64 is 0],
    [Oscillator 2 range], [CC], [37], [63 to 66], [64], [−1 to +2],
    [Oscillator 2 coarse], [CC pair], [17, 49], [0 to 255], [64], [−128 to +127, 128 is 0],
    [Oscillator 2 fine], [CC pair], [18, 50], [28 to 228], [64], [−100 to +100 cents, 128 is 0],
    [Oscillator 2 mod envelope 2 > pitch], [CC], [38], [1 to 127], [64], [−63 to +63, 64 is 0],
    [Oscillator 2 LFO 2 > pitch], [CC pair], [19, 51], [1 to 255], [64], [−127 to +127, 128 is 0],
    [Oscillator 2 waveform], [NRPN], [0:23], [0 to 4], [0], [0 Sine, 1 Triangle, 2 Saw, 3 Square, 4 More],
    [Oscillator 2 waveform more], [NRPN], [0:24], [4 to 73], [0], [The wavetable of *More*],
    [Oscillator 2 shape source], [NRPN], [0:25], [0 to 2], [0], [],
    [Oscillator 2 manual shape], [CC], [39], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Oscillator 2 mod envelope 1 > shape], [CC], [40], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Oscillator 2 LFO 1 > shape], [CC], [41], [1 to 127], [64], [−64 to +63, 64 is 0],
    [Oscillator 2 VSync], [CC], [42], [0 to 127], [0], [],
    [Oscillator 2 saw density], [NRPN], [0:26], [0 to 127], [0], [],
    [Oscillator 2 saw density detune], [NRPN], [0:27], [0 to 127], [0], [],
    [Oscillator 2 fixed note], [NRPN], [0:28], [0 to 88], [0], [0 off, 1 to 88 keys],
    [Oscillator 2 bend range], [NRPN], [0:29], [40 to 88], [76], [−24 to +24 semitones, 64 is 0],
    [Oscillator 3 range], [CC], [65], [63 to 66], [64], [−1 to +2],
    [Oscillator 3 coarse], [CC pair], [20, 52], [0 to 255], [128], [−128 to +127, 128 is 0],
    [Oscillator 3 fine], [CC pair], [21, 53], [28 to 228], [128], [−100 to +100 cents, 128 is 0],
    [Oscillator 3 mod envelope 2 > pitch], [CC], [43], [1 to 127], [64], [−63 to +63, 64 is 0],
    [Oscillator 3 LFO 2 > pitch], [CC pair], [22, 54], [1 to 255], [128], [−127 to +127, 128 is 0],
    [Oscillator 3 waveform], [NRPN], [0:32], [0 to 4], [0], [0 Sine, 1 Triangle, 2 Saw, 3 Square, 4 More],
    [Oscillator 3 waveform more], [NRPN], [0:33], [4 to 73], [0], [The wavetable of *More*],
    [Oscillator 3 shape source], [NRPN], [0:34], [0 to 2], [0], [],
    [Oscillator 3 manual shape], [CC], [71], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Oscillator 3 mod envelope 1 > shape], [CC], [72], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Oscillator 3 LFO 1 > shape], [CC], [73], [1 to 127], [64], [−64 to +63, 64 is 0],
    [Oscillator 3 VSync], [CC], [44], [0 to 127], [0], [],
    [Oscillator 3 saw density], [NRPN], [0:35], [0 to 127], [0], [],
    [Oscillator 3 saw density detune], [NRPN], [0:36], [0 to 127], [0], [],
    [Oscillator 3 fixed note], [NRPN], [0:37], [0 to 88], [0], [0 off, 1 to 88 keys],
    [Oscillator 3 bend range], [NRPN], [0:38], [40 to 88], [76], [−24 to +24 semitones, 64 is 0],
    [FM oscillator 3 > 1 switch], [NRPN], [25:12], [0 to 2], [0], [0 Manual, 1 Mod envelope 2, 2 LFO 2],
    [FM oscillator 3 > 1 manual amount], [NRPN], [25:13], [0 to 127], [—], [],
    [FM oscillator 3 > 1 mod envelope 2 amount], [NRPN], [25:14], [0 to 127], [—], [],
    [FM oscillator 3 > 1 LFO 2 amount], [NRPN], [25:15], [0 to 127], [—], [],
    [FM oscillator 1 > 2 switch], [NRPN], [25:16], [0 to 2], [0], [0 Manual, 1 Mod envelope 2, 2 LFO 2],
    [FM oscillator 1 > 2 manual amount], [NRPN], [25:17], [0 to 127], [—], [],
    [FM oscillator 1 > 2 mod envelope 2 amount], [NRPN], [25:18], [0 to 127], [—], [],
    [FM oscillator 1 > 2 LFO 2 amount], [NRPN], [25:19], [0 to 127], [—], [],
    [FM oscillator 2 > 3 switch], [NRPN], [25:20], [0 to 2], [0], [0 Manual, 1 Mod envelope 2, 2 LFO 2],
    [FM oscillator 2 > 3 manual amount], [NRPN], [25:21], [0 to 127], [—], [],
    [FM oscillator 2 > 3 mod envelope 2 amount], [NRPN], [25:22], [0 to 127], [—], [],
    [FM oscillator 2 > 3 LFO 2 amount], [NRPN], [25:23], [0 to 127], [—], [],
  ),
  caption: [The voice and oscillator controllers],
)

== Mixer, filter and envelopes

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*Parameter*], [*Type*], [*Number*], [*Range*], [*Default*], [*Notes*]),
    [Mixer oscillator 1], [CC pair], [23, 55], [0 to 255], [255], [],
    [Mixer oscillator 2], [CC pair], [24, 56], [0 to 255], [0], [],
    [Mixer oscillator 3], [CC pair], [25, 57], [0 to 255], [0], [],
    [Ring modulator 1×2], [CC pair], [26, 58], [0 to 255], [0], [],
    [Noise level], [CC pair], [27, 59], [0 to 255], [0], [],
    [Mixer patch level], [NRPN], [0:41], [0 to 127], [64], [],
    [Mixer VCA gain], [NRPN], [0:42], [0 to 127], [127], [],
    [Mixer dry level], [NRPN], [0:43], [0 to 127], [127], [],
    [Mixer wet level], [NRPN], [0:44], [0 to 127], [127], [],
    [Filter overdrive], [CC], [80], [0 to 127], [0], [],
    [Filter post drive], [CC], [36], [0 to 127], [0], [],
    [Filter slope], [NRPN], [0:45], [0 to 1], [1], [0 12 dB, 1 24 dB],
    [Filter shape], [NRPN], [0:46], [0 to 3], [0], [0 LP, 1 BP, 2 HP, 3 Dual],
    [Filter shape dual], [NRPN], [25:09], [0 to 8], [0], [See @sec-filter-shape-dual],
    [Filter frequency separation], [NRPN], [25:10], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Audio input], [NRPN], [25:11], [0 to 2], [0], [0 Off, 1 Pre-filter, 2 Post-filter],
    [Filter key tracking], [CC], [75], [0 to 127], [127], [],
    [Filter resonance], [CC], [79], [0 to 127], [0], [],
    [Filter frequency], [CC pair], [29, 61], [0 to 255], [0], [The cutoff or centre frequency],
    [Filter LFO 1 > filter], [CC pair], [28, 60], [1 to 255], [128], [−127 to +127, 128 is 0],
    [Filter oscillator 3 > filter], [CC], [76], [0 to 127], [0], [],
    [Filter envelope select], [NRPN], [0:47], [0 to 1], [0], [0 Amp envelope, 1 Mod envelope 1],
    [Filter amp envelope > filter], [CC], [77], [1 to 127], [64], [−63 to +63, 64 is 0],
    [Filter mod envelope 1 > filter], [CC], [78], [1 to 127], [64], [−63 to +63, 64 is 0],
    [Filter divergence], [NRPN], [0:48], [0 to 127], [0], [],
    [Amp envelope attack], [CC], [86], [0 to 127], [0], [],
    [Amp envelope decay], [CC], [87], [0 to 127], [90], [],
    [Amp envelope sustain], [CC], [88], [0 to 127], [127], [],
    [Amp envelope release], [CC], [89], [0 to 127], [40], [],
    [Amp envelope velocity], [NRPN], [0:55], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Amp envelope trigger], [NRPN], [0:56], [0 to 1], [0], [0 Legato, 1 Re-Trig],
    [Amp envelope hold time], [NRPN], [0:57], [0 to 127], [0], [],
    [Amp envelope repeats], [NRPN], [0:58], [1 to 127], [1], [127 is on],
    [Mod envelope select], [NRPN], [0:59], [0 to 1], [0], [0 Mod 1, 1 Mod 2],
    [Mod envelope 1 attack], [CC], [90], [0 to 127], [0], [],
    [Mod envelope 1 decay], [CC], [91], [0 to 127], [75], [],
    [Mod envelope 1 sustain], [CC], [92], [0 to 127], [35], [],
    [Mod envelope 1 release], [CC], [93], [0 to 127], [45], [],
    [Mod envelope 1 velocity], [NRPN], [0:60], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Mod envelope 1 trigger], [NRPN], [0:61], [0 to 1], [0], [0 Legato, 1 Re-Trig],
    [Mod envelope 1 hold time], [NRPN], [0:62], [0 to 127], [0], [],
    [Mod envelope 1 repeats], [NRPN], [0:63], [1 to 127], [1], [127 is on],
    [Mod envelope 2 attack], [CC], [94], [0 to 127], [0], [],
    [Mod envelope 2 decay], [CC], [95], [0 to 127], [75], [],
    [Mod envelope 2 sustain], [CC], [117], [0 to 127], [35], [],
    [Mod envelope 2 release], [CC], [103], [0 to 127], [45], [],
    [Mod envelope 2 velocity], [NRPN], [0:64], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Mod envelope 2 trigger], [NRPN], [0:65], [0 to 1], [0], [0 Legato, 1 Re-Trig],
    [Mod envelope 2 hold time], [NRPN], [0:66], [0 to 127], [0], [],
    [Mod envelope 2 repeats], [NRPN], [0:67], [1 to 127], [1], [127 is on],
    [Amp envelope loop], [NRPN], [25:27], [0 to 1], [0], [0 off, 1 on; reception is reported broken in build 232],
    [Mod envelope 1 loop], [NRPN], [25:28], [0 to 1], [0], [0 off, 1 on; reception is reported broken in build 232],
    [Mod envelope 2 loop], [NRPN], [25:29], [0 to 1], [0], [0 off, 1 on; reception is reported broken in build 232],
    [Amp envelope delay], [NRPN], [25:30], [0 to 127], [0], [],
    [Mod envelope 1 delay], [NRPN], [25:31], [0 to 127], [0], [],
    [Mod envelope 2 delay], [NRPN], [25:32], [0 to 127], [0], [],
    [Animate 1 attack], [NRPN], [25:34], [0 to 127], [0], [],
    [Animate 1 release], [NRPN], [25:35], [0 to 127], [0], [],
    [Animate 2 attack], [NRPN], [25:36], [0 to 127], [0], [],
    [Animate 2 release], [NRPN], [25:37], [0 to 127], [0], [],
  ),
  caption: [The mixer, filter and envelope controllers],
)

== LFOs and effects

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*Parameter*], [*Type*], [*Number*], [*Range*], [*Default*], [*Notes*]),
    [LFO 1 range], [NRPN], [0:68], [0 to 2], [0], [0 Low, 1 High, 2 Sync],
    [LFO 1 rate], [CC pair], [30, 62], [0 to 255], [128], [],
    [LFO 1 sync rate], [CC], [81], [0 to 34], [16], [See @sec-lfo-sync],
    [LFO 1 waveform], [NRPN], [0:69], [0 to 3], [0], [0 Triangle, 1 Saw, 2 Square, 3 Sample and hold],
    [LFO 1 phase], [NRPN], [0:70], [0 to 120], [0], [0 Free, 1 to 120 in 3° steps],
    [LFO 1 slew], [NRPN], [0:71], [0 to 127], [0], [],
    [LFO 1 fade time], [CC], [82], [0 to 127], [0], [],
    [LFO 1 fade in/out], [NRPN], [0:72], [0 to 3], [0], [],
    [LFO 1 repeats], [NRPN], [0:75], [0 to 127], [0], [0 off, 1 to 127 single repeats],
    [LFO 1 common], [NRPN], [0:76], [0 to 1], [0], [0 off, 1 on],
    [LFO 2 range], [CC], [83], [0 to 2], [0], [0 Low, 1 High, 2 Sync],
    [LFO 2 rate], [CC pair], [31, 63], [0 to 255], [128], [],
    [LFO 2 sync rate], [CC], [84], [0 to 34], [0], [See @sec-lfo-sync],
    [LFO 2 waveform], [NRPN], [0:78], [0 to 3], [0], [0 Triangle, 1 Saw, 2 Square, 3 Sample and hold],
    [LFO 2 phase], [NRPN], [0:79], [0 to 120], [0], [0 Free, 1 to 120 in 3° steps],
    [LFO 2 slew], [NRPN], [0:80], [0 to 127], [0], [],
    [LFO 2 fade time], [CC], [85], [0 to 127], [0], [],
    [LFO 2 fade in/out], [NRPN], [0:81], [0 to 3], [0], [],
    [LFO 2 repeats], [NRPN], [0:84], [0 to 127], [0], [0 off, 1 to 127 single repeats],
    [LFO 2 common], [NRPN], [0:85], [0 to 1], [0], [0 off, 1 on],
    [LFO 3/4 select], [NRPN], [25:24], [0 to 1], [0], [0 LFO 3, 1 LFO 4],
    [LFO 3 waveform], [NRPN], [25:00], [0 to 3], [0], [0 Triangle, 1 Saw, 2 Square, 3 Sample and hold],
    [LFO 3 rate], [NRPN], [25:01], [0 to 127], [0], [],
    [LFO 3 sync rate], [NRPN], [25:02], [0 to 34], [0], [See @sec-lfo-sync],
    [LFO 3 phase], [NRPN], [25:38], [0 to 120], [0], [0 Free, 1 to 120 in 3° steps],
    [LFO 3 slew], [NRPN], [25:39], [0 to 127], [0], [],
    [LFO 3 fade time], [NRPN], [25:40], [0 to 127], [0], [],
    [LFO 3 sync], [NRPN], [25:25], [0 to 1], [0], [0 off, 1 on],
    [LFO 4 waveform], [NRPN], [25:03], [0 to 3], [0], [0 Triangle, 1 Saw, 2 Square, 3 Sample and hold],
    [LFO 4 rate], [NRPN], [25:04], [0 to 127], [0], [],
    [LFO 4 sync rate], [NRPN], [25:05], [0 to 34], [0], [See @sec-lfo-sync],
    [LFO 4 phase], [NRPN], [25:41], [0 to 120], [—], [0 Free, 1 to 120 in 3° steps],
    [LFO 4 slew], [NRPN], [25:42], [0 to 127], [0], [],
    [LFO 4 fade time], [NRPN], [25:43], [0 to 127], [0], [],
    [LFO 4 sync], [NRPN], [25:26], [0 to 1], [0], [0 off, 1 on],
    [Distortion level], [CC], [104], [0 to 127], [0], [],
    [Effects master bypass], [NRPN], [0:88], [0 to 1], [0], [0 off, 1 on],
    [Effects routing], [NRPN], [0:89], [0 to 6], [0], [See @sec-fx-routing],
    [Delay level], [CC], [108], [0 to 127], [0], [],
    [Delay time], [CC], [109], [0 to 127], [64], [],
    [Delay width], [NRPN], [0:92], [0 to 127], [0], [],
    [Delay sync], [NRPN], [0:93], [0 to 1], [0], [0 off, 1 on],
    [Delay sync time], [NRPN], [0:94], [0 to 27], [0], [See @sec-delay-sync],
    [Delay feedback], [CC], [110], [0 to 127], [64], [],
    [Delay low-pass damping], [NRPN], [0:95], [0 to 127], [85], [],
    [Delay high-pass damping], [NRPN], [0:96], [0 to 127], [0], [],
    [Delay slew rate], [NRPN], [0:97], [0 to 127], [32], [],
    [Delay LR ratio], [NRPN], [0:91], [0 to 10], [—], [],
    [Delay time mode], [NRPN], [0:98], [0 to 4], [0], [0 Normal, 1 Double, 2 Treble, 3 QuadLoFi, 4 HexVLoFi],
    [Delay type], [NRPN], [25:44], [0 to 2], [0], [0 Original, 1 CrossFed, 2 Dual],
    [Delay output], [NRPN], [25:45], [0 to 1], [0], [0 PreDamp, 1 PostDamp],
    [Reverb level], [CC], [112], [0 to 127], [0], [],
    [Reverb type], [NRPN], [0:101], [0 to 2], [2], [0 Small, 1 Medium, 2 Large],
    [Reverb time], [CC], [113], [0 to 127], [0], [],
    [Reverb damping low-pass], [NRPN], [0:102], [0 to 127], [0], [],
    [Reverb damping high-pass], [NRPN], [0:103], [0 to 127], [0], [],
    [Reverb size], [NRPN], [0:104], [0 to 127], [64], [],
    [Reverb mod], [NRPN], [0:105], [0 to 127], [64], [],
    [Reverb mod rate], [NRPN], [0:106], [0 to 127], [0], [],
    [Reverb low-pass], [NRPN], [0:107], [0 to 127], [0], [],
    [Reverb high-pass], [NRPN], [0:108], [0 to 127], [0], [],
    [Reverb pre-delay], [NRPN], [0:109], [0 to 127], [40], [],
    [Chorus level], [CC], [105], [0 to 127], [0], [],
    [Chorus type], [NRPN], [0:111], [0 to 2], [1], [0 2 tap, 1 4 tap, 2 Ensemble],
    [Chorus rate], [CC], [118], [0 to 127], [20], [],
    [Chorus mod depth], [NRPN], [0:112], [0 to 127], [0], [],
    [Chorus feedback], [CC], [107], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Chorus low-pass], [NRPN], [0:113], [0 to 127], [90], [],
    [Chorus high-pass], [NRPN], [0:114], [0 to 127], [2], [],
    [Chorus mode], [NRPN], [0:115], [0 to 2], [0], [0 Chorus, 1 Flanger, 2 Phlanger],
  ),
  caption: [The LFO and effect controllers],
)

== Arpeggiator and modulation

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*Parameter*], [*Type*], [*Number*], [*Range*], [*Default*], [*Notes*]),
    [Arp/clock rate], [NA], [—], [40 to 240], [120], [Beats per minute],
    [Arp/clock source], [NRPN], [64:6], [0 to 4], [0], [0 Auto, 1 Internal, 2 Ext-Auto, 3 MIDI, 4 USB],
    [Arp/clock sync rate], [NRPN], [0:116], [0 to 18], [15], [See @sec-arp-sync],
    [Arp/clock type], [NRPN], [0:117], [0 to 7], [0], [0 Up, 1 Down, 2 Up-Down 1, 3 Up-Down 2, 4 Played, 5 Random, 6 Chord, 7 Chord 2],
    [Arp/clock rhythm], [NRPN], [0:118], [0 to 32], [0], [1 to 33],
    [Arp/clock octave], [NRPN], [0:119], [0 to 6], [1], [1 to 7 octaves],
    [Arp/clock gate], [CC], [116], [0 to 127], [64], [],
    [Arp/clock swing], [NRPN], [0:120], [20 to 80], [50], [],
    [Arp/clock on], [NRPN], [0:121], [0 to 1], [0], [0 off, 1 on],
    [Arp/clock key latch], [NRPN], [0:122], [0 to 1], [0], [0 off, 1 on],
    [Arp/clock key sync], [NRPN], [0:123], [0 to 1], [0], [0 off, 1 on],
    [Arp/clock velocity mode], [NRPN], [0:124], [0 to 1], [0], [0 Rhythm, 1 Played],
    [Arp chance], [NRPN], [25:33], [10 to 100], [100], [The chance in percent],
    [Animate 1 hold], [CC], [114], [0 to 1], [0], [0 off, 1 on],
    [Animate 2 hold], [CC], [115], [0 to 1], [0], [0 off, 1 on],
    [Mod matrix selection], [NRPN], [0:125], [0 to 15], [0], [The slot edited by the panel],
    [Mod matrix slot 1 source 1], [NRPN], [1:0], [0 to 23], [0], [See @sec-mod-sources],
    [Mod matrix slot 1 source 2], [NRPN], [1:1], [0 to 23], [0], [See @sec-mod-sources],
    [Mod matrix slot 1 depth], [NRPN], [1:2], [0 to 127], [64], [−64 to +63, 64 is 0],
    [Mod matrix slot 1 destination], [NRPN], [1:3], [0 to 48], [0], [See @sec-mod-destinations],
    [FX mod matrix selection], [NRPN], [25:8], [0 to 3], [0], [The slot edited by the panel],
    [FX mod matrix slot 1 source 1], [NRPN], [17:0], [0 to 16], [0], [See @sec-fx-mod-sources],
    [FX mod matrix slot 1 source 2], [NRPN], [17:1], [0 to 16], [0], [See @sec-fx-mod-sources],
    [FX mod matrix slot 1 depth], [NRPN], [17:2], [0 to 127], [64], [−64 to +63, 64 is 0],
    [FX mod matrix slot 1 destination], [NRPN], [17:3], [0 to 23], [0], [See @sec-fx-mod-destinations],
  ),
  caption: [The arpeggiator and modulation controllers],
)

Each of the 16 mod matrix slots uses its own NRPN group, equal to the slot number. Slot `n` uses `n:0` for source 1,
`n:1` for source 2, `n:2` for depth and `n:3` for destination. The 8 FX slots follow the same pattern with group
`16 + n`: FX slot 1 starts at `17:0` and FX slot 8 at `24:0`.

== Global settings and multi

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*Parameter*], [*Type*], [*Number*], [*Range*], [*Default*], [*Notes*]),
    [Protect], [NRPN], [64:9], [0 to 1], [0], [0 off, 1 on],
    [Pickup], [NRPN], [64:10], [0 to 1], [0], [0 off, 1 on],
    [Brightness], [NRPN], [64:11], [0 to 127], [64], [],
    [Message time], [NRPN], [64:24], [0 to 127], [64], [],
    [Velocity shape], [NRPN], [64:12], [0 to 127], [64], [],
    [Tune cents], [NRPN], [64:13], [14 to 114], [64], [−50 to +50 cents, 64 is 0],
    [Transpose], [NRPN], [64:14], [52 to 76], [64], [−12 to +12 semitones, 64 is 0],
    [Part A MIDI channel], [NRPN], [64:41], [0 to 15], [1], [Channel 1 to 16],
    [Part B MIDI channel], [NRPN], [64:42], [0 to 15], [2], [Channel 1 to 16],
    [Global MIDI channel], [NRPN], [64:15], [0 to 15], [0], [Channel 1 to 16],
    [Arp MIDI transmit], [NRPN], [64:17], [0 to 1], [0], [0 off, 1 on],
    [MIDI CC/NRPN], [NRPN], [64:18], [0 to 3], [3], [0 disabled, 1 receive, 2 transmit, 3 both],
    [MIDI bank/patch], [NRPN], [64:19], [0 to 3], [3], [0 disabled, 1 receive, 2 transmit, 3 both],
    [Pedal 1 sense], [NRPN], [64:20], [0 to 2], [0], [0 Auto, 1 Normally open, 2 Normally closed],
    [Pedal 2 sense], [NRPN], [64:21], [0 to 2], [0], [0 Auto, 1 Normally open, 2 Normally closed],
    [Pedal 1 mode], [NRPN], [64:22], [0 to 2], [0], [The function of pedal 1],
    [Pedal 2 mode], [NRPN], [64:23], [0 to 2], [0], [The function of pedal 2],
    [Volume range], [NRPN], [64:29], [0 to 2], [2], [0 −6 dB, 1 −3 dB, 2 0 dB],
    [Input gain], [NRPN], [64:26], [0 to 127], [64], [],
    [Initialize button], [NRPN], [64:27], [0 to 1], [0], [0 Init patch, 1 Live],
    [Patch cue], [NRPN], [64:0], [0 to 1], [0], [0 off, 1 on],
    [Part A output], [NRPN], [64:30], [0 to 1], [0], [0 Main, 1 Aux],
    [Part B output], [NRPN], [64:31], [0 to 1], [0], [0 Main, 1 Aux],
    [Phones output], [NRPN], [64:32], [0 to 2], [0], [0 Main, 1 Aux, 2 not documented],
    [FX A output], [NRPN], [64:33], [0 to 1], [0], [0 Main, 1 Aux],
    [FX B output], [NRPN], [64:34], [0 to 1], [0], [0 Main, 1 Aux],
    [FX A source], [NRPN], [64:35], [0 to 2], [1], [0 Off, 1 Synth, 2 External],
    [FX B source], [NRPN], [64:36], [0 to 2], [1], [0 Off, 1 Synth, 2 External],
    [External FX A dry level], [NRPN], [64:39], [0 to 127], [127], [],
    [External FX B dry level], [NRPN], [64:40], [0 to 127], [127], [],
    [Velocity curve], [NRPN], [64:38], [0 to 4], [2], [0 High, 1 NormHi, 2 Normal, 3 NormLo, 4 Low],
    [Aftertouch force], [NRPN], [64:37], [1 to 10], [5], [],
    [Level A], [NRPN], [25:50], [0 to 127], [127], [The level of Part A],
    [Level B], [NRPN], [25:50], [0 to 127], [127], [The level of Part B],
    [Split point], [NRPN], [25:52], [0 to 127], [60], [C-2 to G8, 60 is C3],
    [Octave A], [NRPN], [25:49], [62 to 66], [64], [−2 to +2 octaves, 64 is 0],
    [Octave B], [NRPN], [25:49], [62 to 66], [64], [−2 to +2 octaves, 64 is 0],
    [Patch + / −], [CM], [B0 20 / C0], [01 to 04 / 0 to 127], [01 / 00], [Bank select, then program change],
    [Multi mode], [NONE], [—], [—], [—], [Controlled by the panel only],
    [Menu knobs], [NRPN], [62:0], [0 to 10], [0], [See @sec-menu-knobs],
  ),
  caption: [The global settings and multi controllers],
)

The global settings that are also fields of the settings block are listed in #cref(<chap-settings>), with their
offset. A controller and the block field carry the same value.

The *Patch + / −* entry is a pair of MIDI messages: a bank select followed by a program change. The bank select uses
controller 0 and the program change selects the patch.

== Parameters set on the panel

These parameters are set from the panel or by a SysEx block:

- The *Multi mode* (Layer, Split, Dual) is selected on the panel.
- The *Multi name* is written by the Multi patch.
- The *wavetable commit* is a SysEx command.
- The *firmware update* is a SysEx container.

The patch block remains the path for these parameters: read the patch, change the field and send it back, or change
the field in the edit buffer with the command of #cref(<chap-frames>).
