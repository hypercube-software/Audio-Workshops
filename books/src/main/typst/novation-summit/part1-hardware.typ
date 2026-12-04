#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The hardware", l: "chap-hardware")

The Summit is a 16-voice, 2-part synthesizer. The oscillators are digital and live in an FPGA; the filters, the distortion and the audio path are analog. A microcontroller runs the operating system and the panel.

== The 3 parts of the signal path

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Stage*], [*Part*], [*Role*]),
    [Oscillators], [FPGA], [48 NCOs at 24 MHz: 16 voices × 3 oscillators],
    [Filter and drive], [Analog], [Dual filter, analog distortion, VCA],
    [Control], [ARM Cortex-M], [Operating system, panel, display, USB and MIDI],
  ),
  caption: [The signal path of the Summit],
)

=== The FPGA

- The *New Oxford oscillators* are numerically controlled oscillators, 3 per voice and 16 voices, so 48 NCOs.
- They run at *24 MHz* and produce the waveforms and the wavetables. The FPGA is configured by the operating system at power-on.
- The FPGA also hosts the modulation that must run at the oscillator rate; the slow modulation runs in the microcontroller.

=== The microcontroller

- It is an *ARM Cortex-M* (ARMv7-M, Thumb-2, little-endian).
- It runs the operating system, scans the 61 keys and the panel, drives the OLED display, and handles the USB and MIDI ports.
- The firmware image is 278 976 bytes for v2.2 build 2121, loaded at `0x0800C000`; the reset vector gives `0x0800CB9D`.

=== The analog section

- The 2 filters and the distortion are analog, after the FPGA oscillators.
- The audio path stays analog up to the outputs; the FPGA only generates the oscillator signals and the digital modulation.

== Memory

- *Flash* holds the operating system and the factory data.
- The *Single patch* is 510 bytes and the *Multi patch* is 1 022 bytes. The *settings* block is 512 bytes.
- The firmware image is delivered as a `.syx` file of 32-byte chunks, each carrying 32 bytes of the image.

== The firmware

The installed system is v2.2 build 2121. The image is 278 976 bytes of Thumb code, loaded at `0x0800C000`.

- The operating system configures the FPGA, then runs the control surface and the MIDI stack.
- The update file is a sequence of `F0 00 20 29 00 72 … F7` messages. A body of 37 7-bit bytes carries 32 image bytes, and the last message carries the first 32 bytes of the image.
- The 3 versions 2.0, 2.1 and 2.2 share the same NRPN descriptor table, except for the 2 parameters added in 2.1. #cref(<chap-remote>) gives the complete list.

The patch and settings chapters describe the data the memory holds; they do not depend on the board.
