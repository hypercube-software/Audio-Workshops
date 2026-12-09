#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("A short history", l: "chap-history")

In 1982, 5 engineers left MOS Technology and founded *Ensoniq* in Malvern, Pennsylvania. *Bob Yannes*
had designed the SID, the sound chip of the Commodore 64; with Bruce Crockett, Charles Winterble,
David Ziembicki and *Al Charpentier*, he set out to build musical instruments. Their first plan, a
keyboard for the Atari 2600, died with the crash of the video game market in 1983, and the company
turned to sampling instead.

== The samplers

The *Mirage* of 1984 put a sampler within reach of a musician: 1,695 dollars, a tenth of the price of
a Fairlight, and 8,000 units in the first year. It sampled at 8 bits into 8 voices, kept its sounds on
a floppy disk, and passed them through analog filters.

#figure(
  image("assets/mirage.jpg", width: 92%),
  caption: [The Mirage#footnote[Photo: Alison Cassidy,
    #link("https://creativecommons.org/licenses/by-sa/4.0/")[CC BY-SA 4.0], via
    #link("https://commons.wikimedia.org/wiki/File:Ensoniq_Mirage_DMS-8.jpg")[Wikimedia Commons].]],
)

The *EPS* of 1988 and the *ASR-10* of 1992 enlarged the same idea. The ASR-10 became the sampler of a
whole generation of producers, and the samplers paid for the synthesizers that followed.

== The synthesizers

The *ESQ-1* of 1986 added a sequencer to the instrument and became one of the first affordable
workstations: 3 digital oscillators per voice, an analog filter, and 8 tracks of sequencing.

The *VFX* of 1989 brought the *TRANSWAVE*. *Bill Mauchly*, an engineer of the company, designed that
synthesis: where a sampled waveform stays fixed, a Transwave moves through its own spectrum while the note
sounds, and the player modulates the movement. The VFX was the first machine to carry it, with 17 of
its 109 waveforms in the class (#cref(<chap-overview>)). The instrument plays 21 voices, up to 6 per key,
and its keyboard follows the pressure of each finger.

#figure(
  image("assets/mauchly.jpg", width: 44%),
  caption: [Bill Mauchly#footnote[Photo: Bill Mauchly,
    #link("https://www.waveboy.com/bill-mauchly-story")[waveboy.com].]],
)

The line continued with the *VFX-SD* of 1989, which added a sequencer and a floppy drive, then the
*SD-1* of 1990 and the *SD-32*. The *TS-10* and *TS-12* of 1993 carried the Transwave into a 32-voice
workstation, and the *Fizmo* of 1998, built on the same idea, was the last instrument of the company.

In the middle of the 1990s, Ensoniq sold sound cards by the million. In January 1998, *Creative
Technology* bought the company for 77 million dollars and merged it with E-mu; the VFX was long out of
production, and the line ended there.
