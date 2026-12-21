#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("History", l: "chap-history")

The *Yamaha CS2x* was released in 1998 as the successor of the CS1x. It kept the *CONTROL
SYNTHESIZER* concept of its predecessor: a light keyboard with sound control knobs, 2 scene memories
and an arpeggiator, driven by the digital AWM2 tone generator. Its wave ROM grew to 16 MB,
polyphony reached 64 notes, and the instrumental counts grew to 256 Preset Performances, 256 User
Performances, 8 sound control knobs and 40 arpeggiator types.#footnote[
  #link("https://usa.yamaha.com/musical-instruments/keyboards/explore/synth-50th/history/chapter004.html")[Yamaha, Synth 50th Anniversary, chapter 4];
  #link("https://www.bonedo.de/artikel/vintage-synth-focus-yamaha-cs1x/")[Bonedo, Vintage Synth Focus: Yamaha CS1x];
  Peter Krischker and Matthias Sauer, #link("https://www.vintagesynth.com/sites/default/files/2017-05/cs2xsbe.pdf")[CS2x Silver Book], Yamaha Europa GmbH, February 1999.
]

== The European product

At the middle of the 1990s, Yamaha Europe worked close to the dance scene from Rellingen, in
Germany. The CS1x was designed there for live performance, and the CS2x followed in 1998 with 8
sound control knobs in place of the 6 of the CS1x, a sharper resonant filter and a 2-band EQ
programmable for every Layer and Part. The 8 rotary controllers edit the current sound and send
their changes as MIDI controller data, while the 2 scene memories store knob positions and let the
modulation wheel morph between them.#footnote[
  #link("https://www.bonedo.de/artikel/vintage-synth-focus-yamaha-cs1x/")[Bonedo, Vintage Synth Focus: Yamaha CS1x].
]

#figure(
  image("assets/cs1x-front.jpg", width: 100%),
  caption: [The Yamaha CS1x, predecessor of the CS2x#footnote[Photo:
    #link("https://fr.audiofanzine.com/synthe-numerique/yamaha/CS1X/")[Audiofanzine].]],
)

The factory sounds and the documentation belonged to a team of European sound designers. *Peter
Krischker* and *Matthias Sauer* wrote the
#link("https://www.vintagesynth.com/sites/default/files/2017-05/cs2xsbe.pdf")[*CS2x Silver Book*],
a bilingual programming guide published by Yamaha Europa in February 1999. The CS2x accepts the
Current and User Performance bulk dumps of the CS1x and converts them automatically; the Silver
Book notes that the CS1x Demo Bank is not available on the CS2x.

== XG and GS

XG competed with *Roland GS*, the tone-generator format that Roland had introduced in 1991. Like
several Yamaha XG instruments of the period, the CS2x offers a compatibility mode for GS song data.
The compatibility mode provides unofficial support for Roland GS; Yamaha introduced a certified
GS mode in 2001 on the MU500, MU1000 and MU2000 tone generators and on the S-YXG50 software
synthesizer. On the hardware models, a firmware update then replaced the early compatibility mode
with a true GS mode.#footnote[
  #link("https://en.wikipedia.org/wiki/Yamaha_XG")[Wikipedia, Yamaha XG];
  #link("https://www.roland.co.jp/news/0100/index.html")[Roland and Yamaha, joint announcement, January 2001].
]

== The line and its end

The CS2x was the last instrument of the line that began with the CS1x in 1996:

- The *CS1x* introduced the blue Control Synthesizer chassis, with 32-note polyphony, 6 sound
  control knobs and 128 Preset and 128 User Performances.
- The *AN1x* followed in 1997 in the same chassis, with 8 sound control knobs, a ribbon controller
  and a virtual-analog tone generator.
- The *CS2x* followed in 1998, with 64-note polyphony, 16 MB of wave ROM, an HPF and a 2-band EQ
  per part, 2 Performance banks of Presets and 2 of User Performances.
- The *CS6x* and *CS6R* arrived in 1999 with a new chassis and a different architecture; Yamaha
  presented them as performance instruments rather than direct descendants of the CS1x.

The CS2x implements the early core of XG with the optional Multi Part receive filters, scale
tuning, controller assignments, portamento, pitch EG, velocity limits and EQ/HPF, plus the Drum
Setup EQ, HPF and velocity extensions. The XG specification that Yamaha published later added
other optional blocks and parameters that are outside the CS2x implementation.
