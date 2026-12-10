#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The editors", l: "chap-editor")

Two editors exist for the EVS-1: an Atari ST program signed by Richard Watts Associates and dated 1990-1991, and a
later Windows program, *EVS-1 Edit* v0.2b. Both edit the same memory and send the same SysEx frames as the front
panel.

== The Atari ST program

#figure(
  image("assets/evs1-editor-atari.png", width: 100%),
  caption: [The sound page of the Atari editor#footnote[Screenshot: rolamtech.com, taken under the Steem emulator.]],
)

The screen shows 1 sound and 4 of its pages:

- *Sound*: the algorithm with its routing diagram, here 3 operators in frequency modulation, and the transposition.
- *Node Values*: the 10 nodes of the algorithm with 2 values each. *Osc1* to *Osc4* carry a *Detune* and a
  *Detone*; the amplifier nodes carry a *Level*.
- *LFO 1*: the waveform, the delay, the speed, and the 2 destinations.
- *Modulation*: the depth of each source and the destination nodes.

The *Node Values* page is where the 20 bytes of #cref(<chap-nodes>) appear: 10 rows, a *Value 1* and a *Value 2*.
The row names follow the algorithm, which is why the same pair is a detune in 1 sound and a level in another.

== The Windows program

#figure(
  image("assets/evs1-editor-02.jpg", width: 100%),
  caption: [The envelope, LFO and sound pages of the Windows program#footnote[Screenshot: #link("https://www.deepsonic.ch/deep/htm/evolution_evs-1.php")[deep!sonic].]],
)

The 3 windows show the envelope, the LFO and the sound:

- *Envelope 1*: the 6 rate and level stages, the end and sustain points, and the 2 destination nodes.
- *LFO 1*: the waveform, the delay, the speed, and the 2 destination nodes with their depth.
- *Sound*: the transposition, the algorithm, the nodes with their detune, and the waveselects.

#figure(
  image("assets/evs1-editor-01.jpg", width: 100%),
  caption: [The group page of the Windows program#footnote[Screenshot: #link("https://www.deepsonic.ch/deep/htm/evolution_evs-1.php")[deep!sonic].]],
)

The group page lists the 20 groups on the left and shows the 8 banks as tabs. For 1 bank it sets the MIDI channel,
the sound, the volume, the pan, the transpose, the detune, the 2 split notes and the modulation sources. These are
the 9 fields of the group block that #cref(<chap-groups>) describes.
