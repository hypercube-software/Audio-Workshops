#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("A short history", l: "chap-history")

The *Summit* is the last instrument designed by *Chris Huggett*, who died on 22 October 2020, at 71,
after 2 years of illness. He had designed synthesizers for 4 decades, most of them at a workbench,
with a soldering iron and a breadboard.

#figure(
  image("assets/huggett.jpg", width: 64%),
  caption: [Chris Huggett#footnote[Photo:
    #link("https://www.musicradar.com/news/british-synth-designer-chris-huggett-creator-of-the-wasp-and-oscar-has-died")[MusicRadar].]],
)

== From the Wasp to the OSCar

In 1978, at Electronic Dream Plant, he designed the *Wasp*: a small case of black plastic, a keyboard
of 2 octaves with yellow and black keys, and a filter that gave the instrument a voice of its own. The
Wasp and its companion the Gnat made his name.

At the Oxford Synthesiser Company he designed the *OSCar* (1983), a monophonic synthesizer that put
digital control on analog circuits, with its patches kept in memory. Its sound passed into records:
Jean-Michel Jarre and Ultravox played it.

== The Novation years

*Novation* was founded in 1992 by Ian Jannaway and Mark Thompson, and Huggett designed its first
instruments: the *BassStation* (1993), a small analog monosynth, then the *SuperNova* (1998), a
digital synthesizer with 3 oscillators per voice. The company passed to *Focusrite* in 2004, and its
controllers made its fortune; Huggett returned to the instruments with the *Peak* (2017), a module of
8 voices without a keyboard.

#figure(
  image("assets/peak.png", width: 84%),
  caption: [The Peak#footnote[Photo:
    #link("https://www.polynominal.com/novation-peak/")[polynominal.com].]],
)

== The Oxford oscillator

The Peak introduced the oscillator that carries Huggett's name: an architecture of his own, built on
numerically controlled oscillators and wavetables generated in an FPGA. Each voice has its own
oversampling converter, clocked above 24 MHz, up to 512 times the rate of a conventional digital
synthesizer. At that speed the aliasing leaves the audible range, so the waveforms need no
band-limiting and stay mathematically pure, and the pitch can be modulated at audio rate, as an analog
circuit allows.

Novation names them the *New Oxford* oscillators, after the city of the Oxford Synthesiser Company, and
the *Summit* of 2019 carries 3 per voice: it is 2 Peaks in 1 case, with a keyboard and a second part.
The last machine of the designer carries the name of his first company.

Huggett did not see the end of its production. He died in 2020, and Novation published the tributes
of the engineers and the musicians who had worked with him; the Peak and the Summit stay in the
catalogue.
