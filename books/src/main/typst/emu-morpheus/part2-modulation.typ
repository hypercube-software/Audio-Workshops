#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Modulation", l: "chap-modulation")

A preset routes its modulation with *patchcords*. A patchcord is a source, a destination and an amount. The preset
holds 10 note-on patchcords, 10 real-time patchcords and 3 footswitch destinations. The other modulation sources
sit in the same block: the 4 controls, the 2 LFOs, the 2 function generators and the Aux Env.

== Patchcords

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Words*], [*Count*], [*Kind*], [*Fields*]),
    [`25` to `54`], [`10`], [Note-on], [Source, destination, amount],
    [`55` to `84`], [`10`], [Real-time], [Source, destination, amount],
    [`85` to `87`], [`3`], [Footswitch], [Destination only],
    [`88` to `92`], [`5`], [Controls], [Amount of Control A, B, C, D and pressure],
  ),
  caption: [The patchcords of a preset],
) <tab-patchcords>

The *amount* runs from `-128` to `+127`. A negative amount inverts the response of the destination.

A *note-on* patchcord is evaluated when the note starts: it suits key, velocity and the controls as they stand at
that moment. A *real-time* patchcord follows its source while the note plays, which is where the LFOs, the
envelopes and the function generators act. A *footswitch* patchcord has no amount: the switch drives its
destination directly.

The 4 *Control A* to *Control D* are the assignable knobs of the setup. Their MIDI controllers are set in the
global settings (parameters 266 to 269, defaults `01` to `04`), and their depth is set here, per preset. The
pressure amount does the same for monophonic pressure.

== Sources

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Note-on*], [*Source*], [*Note-on*], [*Source*]),
    [`0`], [Key], [`5`], [Control C],
    [`1`], [Velocity], [`6`], [Control D],
    [`2`], [Pitch Wheel], [`7`], [Mono Pressure],
    [`3`], [Control A], [`8`], [Free-Run FG],
    [`4`], [Control B], [], [],
  ),
  caption: [The note-on sources],
)

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto),
    head([*Real-time*], [*Source*], [*Real-time*], [*Source*], [*Real-time*], [*Source*]),
    [`0`], [Pitch Wheel], [`6`], [Poly Pressure], [`12`], [Free-Run FG],
    [`1`], [Control A], [`7`], [LFO 1], [`13`], [Port 1, internal],
    [`2`], [Control B], [`8`], [LFO 2], [`14`], [Port 2, internal],
    [`3`], [Control C], [`9`], [Aux Env], [`15`], [AHDSR 1, internal],
    [`4`], [Control D], [`10`], [FG 1], [`16`], [AHDSR 2, internal],
    [`5`], [Mono Pressure], [`11`], [FG 2], [`17`], [X-Fade, internal],
  ),
  caption: [The real-time sources],
)

The 3 footswitches close their patchcord by themselves: their destination list is the same as the real-time list.

== Destinations

A destination names the parameter a patchcord moves. The variants `_P` and `_S` target the primary or the
secondary layer; the form without a suffix targets both.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto),
    head([*No*], [*Destination*], [*No*], [*Destination*], [*No*], [*Destination*]),
    [`0`], [Off], [`19`], [LFO 2 Amount], [`38`], [Transform 2 *P*],
    [`1`], [Pitch], [`20`], [LFO 2 Rate], [`39`], [Transform 2 *S*],
    [`2`], [Pitch *P*], [`21`], [Aux Env Amount], [`40`], [Portamento Rate],
    [`3`], [Pitch *S*], [`22`], [Aux Env Attack], [`41`], [Portamento Rate *P*],
    [`4`], [Volume], [`23`], [Aux Env Decay], [`42`], [Portamento Rate *S*],
    [`5`], [Volume *P*], [`24`], [Aux Env Release], [`43`], [FG 1 Amount],
    [`6`], [Volume *S*], [`25`], [Sound Start], [`44`], [FG 2 Amount],
    [`7`], [Attack], [`26`], [Sound Start *P*], [`45`], [Filter Level],
    [`8`], [Attack *P*], [`27`], [Sound Start *S*], [`46`], [Filter Level *P*],
    [`9`], [Attack *S*], [`28`], [Pan], [`47`], [Filter Level *S*],
    [`10`], [Decay], [`29`], [Pan *P*], [`48`], [Freq Track],
    [`11`], [Decay *P*], [`30`], [Pan *S*], [`49`], [Freq Track *P*],
    [`12`], [Decay *S*], [`31`], [Tone], [`50`], [Freq Track *S*],
    [`13`], [Release], [`32`], [Tone *P*], [`51`], [Instr 1 Port, internal],
    [`14`], [Release *P*], [`33`], [Tone *S*], [`52`], [Instr 2 Port, internal],
    [`15`], [Release *S*], [`34`], [Morph], [`53`], [DCA 1 Vol, internal],
    [`16`], [X-Fade], [`35`], [Morph *P*], [`54`], [DCA 2 Vol, internal],
    [`17`], [LFO 1 Amount], [`36`], [Morph *S*], [`55`], [DCA X-Fade, internal],
    [`18`], [LFO 1 Rate], [`37`], [Transform 2], [], [],
  ),
  caption: [The destinations],
) <tab-destinations>

*Morph* is the destination of the classic Z-plane sweep. *Tone* acts on the brightness of the sample, *Freq
Track* on the keyboard tracking of the filter, and *X-Fade* on the crossfade between the 2 layers. The internal
destinations (port, AHDSR, DCA) let 1 patchcord drive another modulator rather than a sound parameter.

== LFOs

The 2 LFOs sit at words 93 and 98, 5 words each:

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Word*], [*LFO 1*], [*LFO 2*], [*Field*]),
    [`93`], [`98`], [], [Shape],
    [`94`], [`99`], [], [Rate],
    [`95`], [`100`], [], [Delay],
    [`96`], [`101`], [], [Variation],
    [`97`], [`102`], [], [Amount],
  ),
  caption: [The 2 LFOs],
)

- *Shape* selects Triangle, Sine, Square, Sawtooth or Random.
- *Rate* runs from 0.052 Hz to 25 Hz on a `0` to `127` scale.
- *Delay* postpones the modulation after the note-on, from 0 to 13 s.
- *Variation* varies the rate from one note to the next, which gives the LFO a less mechanical feel.
- *Amount* runs from `-128` to `+127`. A negative value inverts the shape.

The LFO output reaches the sound through a patchcord: LFO 1 and LFO 2 are real-time sources `7` and `8`.

== Function generators

A *Function Generator* is an 8-segment envelope with conditions. Each generator holds 1 amount and 8 segments of
6 words:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Word*], [*Field*], [*Role*]),
    [`+0`], [Level], [Level of the segment],
    [`+1`], [Time], [Duration of the segment, up to 4095],
    [`+2`], [Shape], [Curve of the segment, 1 of 63 shapes],
    [`+3`], [Condition], [Jump condition, 1 of 16],
    [`+4`], [Value], [Threshold of the condition],
    [`+5`], [Target], [Segment to jump to],
  ),
  caption: [The 6 words of a function generator segment],
)

Generator 1 starts at word 103 and generator 2 at word 152. The generator amount is the first word of each block;
the 8 segments follow. The 63 shapes cover linear ramps, exponentials, curves that hold and curves that jump; the
16 conditions compare a source to the threshold and decide the next segment. That is what turns the generator
into a small step sequencer that can loop, wait or branch.

== Aux Env

The Aux Env is the 3rd envelope of the preset, after the 2 layer envelopes. It is a real-time source (`9`) and a
set of destinations, so it can move the filter, the volume or the pitch. Its 7 words are:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Word*], [*Field*], [*Role*]),
    [`201`], [Delay], [Delay before the envelope starts, 0 to 13 s],
    [`202`], [Attack], [Attack time],
    [`203`], [Hold], [Hold time],
    [`204`], [Decay], [Decay time],
    [`205`], [Sustain], [Sustain level],
    [`206`], [Release], [Release time],
    [`207`], [Amount], [`-128` to `+127`, the depth of the envelope],
  ),
  caption: [The Aux Env],
)

A negative amount inverts the envelope, which turns a rising sweep into a falling one. The patchcord that carries
the Aux Env names its destination, so the same envelope can drive the Morph of the primary layer, the volume of
the secondary layer, or both.
