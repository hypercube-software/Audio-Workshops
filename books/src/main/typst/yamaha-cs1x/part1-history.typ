#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("History", l: "chap-history")

The *Yamaha CS1x* was released in 1996 as a compact, blue control synthesizer for the dance and
techno market. Its name recalled the analog CS series, and its panel carried the knobs and scene
buttons of a performance instrument, whereas its tone generator was the digital AWM2 engine of the
Yamaha S+S line. The CS1x sold widely and opened the CSx line of the late 1990s.#footnote[
  #link("https://usa.yamaha.com/musical-instruments/keyboards/explore/synth-50th/history/chapter004.html")[Yamaha, Synth 50th Anniversary, chapter 4];
  #link("https://www.soundonsound.com/reviews/yamaha-cs1x")[Sound On Sound, Yamaha CS1X review, August 1996];
  #link("https://www.bonedo.de/artikel/vintage-synth-focus-yamaha-cs1x/")[Bonedo, Vintage Synth Focus: Yamaha CS1x];
]

== The European product

At the middle of the 1990s, Yamaha Europe worked close to the dance scene from Rellingen, in
Germany. *Gert Drögemüller* was the product manager for synthesizers and software. Yamaha invited
Japanese developers to the Berlin Love Parade, where they saw how producers used filters and knobs
in live performance. The CS1x was designed for that use and reached the market in less than 1 year:
a light keyboard with 6 sound control knobs, 2 scene memories, a rotary parameter switch and an
arpeggiator, at an affordable price.#footnote[
  #link("https://www.bonedo.de/artikel/vintage-synth-focus-yamaha-cs1x/")[Bonedo, Vintage Synth Focus: Yamaha CS1x];
  #link("https://usa.yamaha.com/musical-instruments/keyboards/explore/synth-50th/history/chapter004.html")[Yamaha, Synth 50th Anniversary, chapter 4].
]

#figure(
  image("assets/gert-drogemueller.jpg", width: 56%),
  caption: [Gert Drögemüller#footnote[Photo: Gert Drögemüller,
    #link("https://www.youtube.com/watch?v=LcDQp-5vW18")[YouTube].]],
)

The color came from the Yamaha SU10 sampler, and the chassis was reused 1 year later for the
virtual-analog AN1x. The CS1x itself used samples and digital processing, with 4 Layers of AWM2
voices in Performance mode and an XG tone generator for General MIDI and XG song playback. The
factory sounds and the demo songs were programmed by *Peter Krischker*, *Johannes Waehneldt* and
other sound designers. Peter Krischker and *Matthias Sauer* wrote the *Blue Book CS1x*, a bilingual
tutorial shipped with 2 floppy disks of tutorial and extra Performance data.#footnote[
  #link("https://medias.audiofanzine.com/files/blue-e-pdf-481500.pdf")[Yamaha Europe, Blue Book CS1x].
]

#figure(
  image("assets/cs1x-side-logo.jpg", width: 70%),
  caption: [The left side and logo of the CS1x#footnote[Photo:
    #link("https://commons.wikimedia.org/wiki/File:Yamaha_CS1x_Control_Synthesizer_left_side_%26_logo.jpg")[aleXwire],
    CC BY-SA 2.0, via Wikimedia Commons.]],
)

XG competed with *Roland GS*, the tone-generator format that Roland had introduced in 1991. Like
several Yamaha XG instruments of the period, the CS1x offers a compatibility mode for GS song data
under the name *TG300B*, borrowed from the GM-B mode of the Yamaha TG300 of 1994. TG300B provides
unofficial compatibility with Roland GS; Yamaha used this name before it held the official Roland
GS license. In 2001, Yamaha obtained the license and introduced a certified GS mode on the MU500,
MU1000 and MU2000 tone generators and on the S-YXG50 software synthesizer. On the hardware models,
a firmware update then replaced the TG300B mode with a true GS mode.#footnote[
  #link("https://en.wikipedia.org/wiki/Yamaha_XG")[Wikipedia, Yamaha XG];
  #link("https://www.roland.co.jp/news/0100/index.html")[Roland and Yamaha, joint announcement, January 2001].
]

== The line and its end

The CS1x was part of a short line of control-oriented Yamaha keyboards:

- The *AN1x* followed in 1997 in the same chassis, with 8 sound control knobs, a ribbon controller
  and a virtual-analog tone generator.
- The *CS2x* followed in 1998, with 64-note polyphony, a larger wave ROM, an HPF and 2-band EQ per
  part.
- The *CS6x* and *CS6R* arrived in 1999 with a new chassis and a different architecture; Yamaha
  presented them as performance instruments rather than direct descendants of the CS1x.

The XG format itself was still young when the CS1x appeared. The instrument implements the early
core of the format: the XG System, the 3 effect units, the base Multi Part block and the base Drum
Setup block. The XG specification that Yamaha later published added optional blocks and parameters
that are not part of the CS1x.
