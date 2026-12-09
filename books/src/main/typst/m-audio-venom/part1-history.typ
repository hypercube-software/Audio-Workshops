#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("History", l: "chap-history")

The M-Audio Venom is technically an Avid instrument, designed by engineers from Alesis and sold under
the M-Audio logo. Its commercial life was short, which turned it into a cult machine, and it can be
considered the last Alesis synthesizer.#footnote[
  #link("https://www.matrixsynth.com/2011/03/m-audio-venom-review-and-interview-with.html")[MatrixSynth, interview with Taiho Yamada];
  #link("https://www.m-audio.com/legacy/venom.html")[M-Audio, Venom];
  #link("https://en.wikipedia.org/wiki/M-Audio")[Wikipedia, M-Audio].
]

== The last Alesis synthesizer

Avid bought M-Audio in 2004. For the Venom, Avid called *Taiho Yamada*, a sound designer who had worked
at Alesis on the Andromeda, the Ion and the Micron. The design team, the sound engine and the
firmware came from the same lineage: the last firmware, 1.15.4-3904, was written by *Peter Maresh*, an
Alesis DSP engineer.

#figure(
  image("assets/taiho-yamada.jpg", width: 78%),
  caption: [Taiho Yamada at the 2012 NAMM Show#footnote[Photo:
    #link("https://www.matrixsynth.com/2012/01/namm-2012-m-audio-venom-booth-pics.html")[MatrixSynth].]],
)

This lineage is what makes the Venom the last Alesis synthesizer. The brand on the front panel is
M-Audio, the owner was Avid, and the people who designed the instrument came from Alesis. The Venom
closes the line that runs through the Andromeda, the Ion and the Micron.

The engine runs on a Dream DSP, the SAM5704B, from a French semiconductor company. It is a
virtual-analog engine with FM and ring modulation, 3 oscillators and 94 waveforms. The instrument is
12-voice and 4-part multitimbral.

== The instrument

The Venom combines the elements of a virtual-analog synthesizer with a sample-based oscillator
section:

- 3 oscillators with 94 waveforms, including classic analog shapes, digital waveforms and drum
  samples.
- A multimode resonant filter with 12 dB and 24 dB slopes: low-pass, band-pass and high-pass, with a
  tube saturation algorithm.
- An oscillator drift parameter that reintroduces the frequency movement of an analog circuit.
- Oscillators that can run below the audio range and serve as LFOs.
- A modulation matrix with 16 routes.
- An arpeggiator with a phrase mode for complex patterns and drum lines.
- An RCA input, and a USB audio interface with an ASIO driver.

The factory presets were created by 25 sound designers, including Richard Devine, Francis Preve,
Mark Ovenden, Joerg Huettner and Taiho Yamada. The sound is oriented toward aggressive leads; the
pads are less represented.

The front panel gives access to the main controls. The full parameter set belongs to the official
Vyzex Venom editor, and the instrument is often described as editor-dependent. An unofficial 32-bit
VST editor, VenomEd, circulated as well; it is archived today.

== Design and end of the line

The first prototype was purple, the colour that Avid was adopting for its own brand. The iridescent
paint turned pink under some lights, so the team went to black, then to a black and orange scheme,
and finally to the white chassis of the production model, with grey and orange details.

#figure(
  image("assets/venom-purple.png", width: 56%),
  caption: [The purple prototype#footnote[Photo:
    #link("https://www.matrixsynth.com/2011/12/new-m-audio-venom-blog-alternate.html")[MatrixSynth].]],
)

In July 2012, Avid refocused on the professional market and sold its consumer divisions. M-Audio
went to inMusic. The Venom became an orphan: inMusic had no interest in maintaining a complex
synthesizer whose software belonged partly to former Avid teams. Production stopped after a short
commercial life.

The instrument remains usable. The Windows 7 audio and MIDI driver still works under Windows 11 in
compatibility mode, and the same driver updates the firmware. The Vyzex editor also runs under
Windows 11.
