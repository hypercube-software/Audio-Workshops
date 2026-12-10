#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The hardware", l: "chap-hardware")

The SE-02 is a 1-voice analog synthesizer built with Studio Electronics. Two boards carry it: a digital board that runs the control software, and an analog board that holds the 3 oscillators, the ladder filter and the amplifier.

#figure(
  image("assets/se02-mainboard.jpg", width: 92%),
  caption: [The main board#footnote[Photo: Pete Brown (Psychlist1972), #link("https://www.flickr.com/photos/psychlist1972/albums/72157685399706662/")[Flickr], CC BY 2.0.]],
)

The main board carries the microcontroller, the external RAM, the USB and MIDI connectors, and the headers to the keyboard and to the analog board.

== The 2 boards

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Board*], [*Main part*], [*Role*]),
    [Digital], [ARM Cortex-M3/M4], [Control software, panel scan, LEDs, MIDI, USB],
    [Analog], [3 VCO, 24 dB ladder filter, VCA], [Sound generation and filtering],
  ),
  caption: [The 2 boards of the SE-02],
)

=== The microcontroller

- It is an *ARM Cortex-M3/M4* (ARMv7-M, Thumb-2, little-endian): a 32-bit core with nested interrupts and a system control block.
- It runs the *application* from external SDRAM at `0x60000000`, and keeps its working data in the internal RAM at `0x01000000`.
- It scans the panel encoders and switches, drives the LEDs and the 7-segment display, and handles the USB and MIDI ports.

=== The analog board

- It carries the *3 voltage-controlled oscillators*, temperature stabilized and autotuned by the digital board.
- It carries the *24 dB ladder low-pass filter* and a dual gain-stage amplifier.
- The digital board sets the analog parameters through control voltages; the audio path stays analog.

#figure(
  image("assets/se02-analog-board.jpg", width: 92%),
  caption: [The analog board#footnote[Photo: Pete Brown (Psychlist1972), #link("https://www.flickr.com/photos/psychlist1972/albums/72157685399706662/")[Flickr], CC BY 2.0.]],
)

== Memory chips

- *Internal RAM* holds the working data of the application.
- *External SDRAM* holds the code and the data of the application, at `0x60000000`.
- *Flash* holds the system and the factory data.


