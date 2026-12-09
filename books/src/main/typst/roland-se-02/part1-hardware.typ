#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The hardware", l: "chap-hardware")

The SE-02 is a 1-voice analog synthesizer built with Studio Electronics. Two boards carry it: a digital board that runs the control software, and an analog board that holds the 3 oscillators, the ladder filter and the amplifier.

#figure(
  image("assets/se02-mainboard.jpg", width: 92%),
  caption: [The main board#footnote[Photo: Pete Brown (Psychlist1972), Flickr, CC BY 2.0.]],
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
- The firmware update image is a 4 MiB flash image with an `ESC9` header. It contains 2 alternative modules, the updater and the application, both loaded at `0x60000000`.

=== The analog board

- It carries the *3 voltage-controlled oscillators*, temperature stabilized and autotuned by the digital board.
- It carries the *24 dB ladder low-pass filter* and a dual gain-stage amplifier.
- The digital board sets the analog parameters through control voltages; the audio path stays analog.

#figure(
  image("assets/se02-analog-board.jpg", width: 92%),
  caption: [The analog board#footnote[Photo: Pete Brown (Psychlist1972), Flickr, CC BY 2.0.]],
)

== Memory chips

- *Internal RAM* holds the working data of the application.
- *External SDRAM* holds the code and the data of the application, at `0x60000000`.
- *Flash* holds the update image and the factory data.

== The firmware

The installed system is v1.11. The update file `se02_sys_v111.zip` contains `SE02_UPD.BIN`, whose `ESC9` header gives the load address and the size of each module.

- The *updater* is an alternative image, used when the unit is in update mode.
- The *application* is the normal image, loaded at the same address.
- Both modules are compressed with LZSS, and the decompressor sits in the clear part of the container.

The protocol chapters use the same boundary as the rest of this guide: the SysEx frames and the parameter values are described as the behaviour of the machine.
