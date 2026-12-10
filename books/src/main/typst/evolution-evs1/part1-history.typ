#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("A short history", l: "chap-history")

In 1990 a newcomer put a 1U expander on the British market at £299: 16 voices, 8 parts and a free
*Atari ST* editor. The *EVS-1* was the first and the only synthesizer of *Evolution Synthesis*, and
it carried 28 synthesis algorithms where its rivals carried one.

== The company

Evolution Synthesis was founded in the early 1980s by *Richard Watts*, in the United Kingdom. The
board of the EVS-1 carries the name of his office, *Richard Watts Associates*, and he signed the MIDI
implementation of the instrument.

#figure(
  image("assets/watts.png", width: 34%),
  caption: [Richard Watts],
)

== The machine

The EVS-1 is a rack unit of 1U, powered by an external 9 V supply. Its engine is a single circuit, an
ASIC of *Dream*, the French maker of the *SAM* chips, which computes several sorts of synthesis: FM,
phase modulation, additive, ring modulation, wave shaping and wavetables. 2 drum kits of 61 sounds
complete the set.

#figure(
  image("assets/evs1-machine.jpg", width: 92%),
  caption: [Inside the EVS-1#footnote[Photo: #link("https://www.deepsonic.ch/deep/htm/evolution_evs-1.php")[deep!sonic].]],
)

The sound is programmed from a computer: the front panel sets the groups, and the free *Atari ST*
editor edits the sounds; a PC version was announced. The 28 algorithms are the heart of the
instrument: each one wires the oscillators, the envelopes and the filters in its own way
(#cref(<chap-algorithms>)).

The 2 British magazines of the time welcomed the machine. *Sound On Sound* found "a far more versatile
and attractive unit than it needs to be in order to be a success", and *Music Technology* called it
"an implausibly powerful and attractive synth" for the price.

== The end of the line

The EVS-1 stayed without successor. Evolution built MIDI keyboards and controllers, the *MK-149* and
the *UC-33e* among them, and *M-Audio* bought the company in 2003. The brand lived on for a time
under the new owner, then its products joined the M-Audio line.
