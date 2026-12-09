#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("A short history", l: "chap-history")

In 1990, a MIDI file sounded different on every module. Each maker gave its own number to the piano,
the bass and the drums, and a sequence written for 1 machine lost its meaning on another. Computer
games had settled on 1 module, the *Roland MT-32* of 1987, and composers wrote for its sounds; but the
MT-32 had its own map of 128 sounds and 8 parts, and a game shipped with the patch list that went with
it, not with a standard.

#figure(
  image("assets/mt32.jpg", width: 64%),
  caption: [The Roland MT-32#footnote[Photo: Leo-setä,
    #link("https://creativecommons.org/licenses/by/2.0/")[CC BY 2.0], via
    #link("https://commons.wikimedia.org/wiki/File:Roland_MT-32.jpg")[Wikimedia Commons].]],
)

Roland did not drop the MT-32 at once. The *SC-55* replaced it in the catalogue in March 1991, and
Roland kept an MT-32 mode in it for the old sequences; the mode does not reproduce the MT-32 exactly,
and the 2 machines belong to 2 generations.

The SC-55 was also the first module built to a new standard. Roland's founder, *Ikutaro Kakehashi*,
had taken MIDI into the world in 1983 with Dave Smith, and he drove the next step as well: a
fixed map of sounds, so that a number would mean the same instrument on every module. The industry
published it in 1991 as *General MIDI* — 128 sounds at fixed numbers, 16 parts, a drum kit on channel
10 — and the map follows the set that Roland had prepared for the SC-55, the machine that the
committee kept on its desk while it drafted the specification.

#figure(
  image("assets/kakehashi.jpg", width: 40%),
  caption: [Ikutaro Kakehashi#footnote[Photo:
    #link("https://www.synthtopia.com/content/2017/04/01/roland-founder-ikutaro-kakehashi-has-died/")[Synthtopia].]],
)

== The 2 extensions

General MIDI fixed a floor, not a ceiling. Roland extended it first, under the name *GS*: a bank
select that opens variations of the 128 sounds and further drum kits, and the reverb and chorus
settings that General MIDI left to each maker. The SC-55 carries 317 sounds and 9 drum kits, where
General MIDI has 128 sounds and 1 kit. A GS module plays a GM sequence unchanged; a GS sequence asks
for a GS module.

Yamaha answered in 1994 with *XG*, wider in scope: at least 480 voices and 11 drum kits, a bank
select of its own, a larger set of controllers, and a variation effect on top of the chorus and the
reverb. The first XG module, the *MU80*, carries 537 voices on 32 parts. A sequence written for GS
does not become an XG sequence, and the reverse is true: the 2 extensions sit side by side on top of
the same 128 sounds.

== The module under another brand

Roland extended the line: the *SC-33*, a table-top module of 226 sounds and 28 voices, the
*SC-55mk2*, and the *SC-88* of 1994, which added a second layer of variations on top of GS. Each
model plays the set of the one before.

The *DS-330* of 1992 is the *SC-33* in a case marked *Boss*: 16 parts, 28 voices, 156 tones instead
of 226, and the same GM sounds and GS extensions. Boss is the pedal brand that Kakehashi founded in
1973, and the DS-330 shows how far the module had travelled: a sound set fixed by a standard could be
sold under any brand of the group.

== The sound without the box

The module ended up inside the computer. Windows 98 shipped the *Microsoft GS Wavetable SW Synth*, a
software module built on a Roland GS sound set, and the later versions of Windows keep a device of the
same name. Many players met General MIDI there, with no module on the desk.

The set became the sound of the PC game. *Bobby Prince* composed the music of Doom and Doom II on an
SC-55, and the players of the time heard that engine without ever seeing it.
