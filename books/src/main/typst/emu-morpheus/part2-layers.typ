#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The 2 layers", l: "chap-layers")

A preset holds 2 layers of 35 words. The *primary* layer starts at word 208, the *secondary* layer at word 243,
and both use the same offsets relative to their start. A layer owns 1 waveform, 1 filter, 1 amplitude envelope and
the playing settings of its sample.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset*], [*Field*], [*Role*]),
    [`+0`], [Waveform], [Index of the waveform in the sample ROM],
    [`+1`], [Low Key], [Lowest note the layer answers],
    [`+2`], [Hi Key], [Highest note the layer answers],
    [`+3`], [Volume], [Level of the layer],
    [`+4`], [Pan], [`-7` to `+7`],
    [`+5`], [Coarse Tune], [`-36` to `+36` semitones],
    [`+6`], [Key Transpose], [`-36` to `+36` semitones],
    [`+7`], [Fine Tune], [`-64` to `+64`, in 1/64 semitone],
    [`+8`], [Alt Env Enable], [On: the alternate envelope replaces the factory AHDSR],
    [`+9`], [Alt Env Attack], [Attack time],
    [`+10`], [Alt Env Hold], [Hold time],
    [`+11`], [Alt Env Decay], [Decay time],
    [`+12`], [Alt Env Sustain], [Sustain level],
    [`+13`], [Alt Env Release], [Release time],
    [`+14`], [Loop Enable], [On: the sample loops between the loop points],
    [`+15`], [Loop Start MS], [High word of the loop start],
    [`+16`], [Loop Start LS], [Low word of the loop start],
    [`+17`], [Loop Size MS], [High word of the loop size],
    [`+18`], [Loop Size LS], [Low word of the loop size],
    [`+19`], [Sound Start], [Cuts the beginning of the sample],
    [`+20`], [Sound Delay], [Delay between the note-on and the sound],
    [`+21`], [Solo Mode], [`0` Off, `1` Wind, `2` Synth],
    [`+22`], [Solo Priority], [High, Low, First, Last or Drum],
    [`+23`], [Portamento Rate], [Speed of the glide between notes],
    [`+24`], [Portamento Shape], [Shape of the glide],
    [`+25`], [Double + Detune], [Doubles the sound and detunes the copy],
    [`+26`], [Sound Reverse], [On: the sample plays backwards],
    [`+27`], [Nontranspose], [On: the keyboard does not transpose the layer],
    [`+28`], [Filter Type], [ID of the Z-plane filter],
    [`+29`], [Filter Reverse], [On: reverses key tracking, Transform 2 and Morph],
    [`+30`], [Filter Level], [Level of the filter section],
    [`+31`], [Filter Morph], [Position between the frames of the filter],
    [`+32`], [Filter Freq Track], [Keyboard tracking of the filter],
    [`+33`], [Filter Transform 2], [Second transform of the filter],
    [`+34`], [Unused], [Reserved, `0`],
  ),
  caption: [The 35 words of a layer],
) <tab-layer>

== The waveform and the sample

The first word is the *waveform*: an index in the sample ROM of the host unit. #cref(<chap-waves>) gives the 2
tables. The layer also carries the sample window:

- *Sound Start* cuts the beginning of the sample, so a layer can skip an attack or start inside a loop.
- *Sound Delay* postpones the sound after the note-on.
- *Sound Reverse* plays the sample backwards.
- *Loop Enable* turns the loop on, and the 4 loop words give its start and its size.

The loop start and the loop size are each 28 bits wide, carried by 2 words, most significant word first. The
loop offset moves the loop start inside the sample and keeps the loop size, or changes the size and keeps the
start: the 2 words let a layer build a loop that crosses the end of the original sample.

== The amplitude envelope

By default, a layer follows the factory AHDSR: attack, hold, decay, sustain and release. The *Alt Env* replaces it
when its enable word is On, with its own 5 times and its own sustain level. The 2 words sit in the layer, so the 2
layers of a preset can run different envelopes.

The *Aux Env* of the preset is a third envelope, shared by the 2 layers. It is a modulation source: the patchcords
route it to any real-time destination, the filter Morph in particular. #cref(<chap-modulation>) gives its 7 words.

== Playing modes

- *Solo Mode* turns the layer monophonic. In both modes, a legato note does not retrigger the envelope and the
  sample stays in its loop. *Wind* restarts the attack from its beginning on a staccato note; *Synth* restarts the
  attack from wherever the envelope sits in its release phase.
- *Solo Priority* decides which held note sounds when the last one is released: the highest, the lowest, the
  first, the last, or the drum rule, which keeps the last note and never jumps back.
- *Portamento Rate* sets the glide time, from `1` to `127`, or *Off*. The larger the value, the slower the glide.
- *Portamento Shape* selects a linear or an exponential curve.
- *Double + Detune* plays a second copy of the sample, detuned by 1 to 15 units. It thickens the layer without a
  second voice.
- *Nontranspose* keeps the layer at its recorded pitch across the keyboard, which suits a drum kit or a fixed
  effect.

== The filter of the layer

The last 7 words of a layer drive its filter:

- *Filter Type* is the ID of 1 entry of the filter list. #cref(<chap-filters>) gives the table.
- *Filter Morph* moves between the frames of that filter. It is the parameter that a modulation wheel or an
  envelope moves in the classic Z-plane sweep.
- *Filter Freq Track* follows the note number, so the filter opens on the high notes or closes on the low ones.
- *Filter Transform 2* applies the second transform of the filter. Many filters ignore it; the transform code of
  the filter list says whether the filter uses it.
- *Filter Reverse* reverses all of those controls at once: key tracking, Transform 2, Morph, the offset points and
  the direction of the modulation.
- *Filter Level* sets the level of the filter section in the layer.
- The *null filter*, ID `0`, bypasses the section.

The 2 layers each have their own filter, so a preset can run 2 different Z-plane filters at once and crossfade
between them with the X-Fade settings of the preset.
