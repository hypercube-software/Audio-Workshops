#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The hardware", l: "chap-hardware")

The MiniNova is an 18-voice, monotimbral digital synthesizer. Its sound engine comes from the UltraNova, and its controller section combines 37 mini-keys, 8 performance pads, 4 rotary controls and 2 illuminated wheels.

== The signal path

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Section*], [*Technology*], [*Role*]),
    [Oscillators], [Digital], [3 oscillators per voice, 36 wavetables of 9 waveforms each, noise and 2 ring modulators],
    [Filter], [Digital], [2 filters with 14 types each, routing and pre-filter distortion],
    [Envelopes and LFOs], [Digital], [6 envelopes and 3 LFOs],
    [Effects], [Digital], [5 effect slots, EQ, compressors, distortion, delay, reverb, chorus/phaser and Gator],
    [Vocoder], [Digital], [12-band vocoder and VocalTune],
  ),
  caption: [The signal path of the MiniNova],
)

=== The synthesis engine

- The *3 oscillators* offer analog-style waveforms, 36 wavetables, virtual sync, hardness, density and density detune, along with 2 audio input sources.
- The *mixer* combines the 3 oscillators, 2 ring modulators, the noise source, a pre-FX and a post-FX level.
- The *2 filters* share a routing box and offer 14 types from 6 dB to 24 dB slopes, plus 7 distortion types.
- The *6 envelopes* are the amplitude envelope, the filter envelope and 4 auxiliary envelopes.
- The *3 LFOs* have 38 shapes, sync rates, phase offset, slew and fade modes.
- The *effects* occupy 5 slots with 8 routing topologies. A slot can hold the EQ, either of the 2 compressors, either of the 2 distortions, either of the 2 delays, either of the 2 reverbs, a chorus/phaser unit or the Gator.
- The *vocoder* has 12 bands and can use the microphone input or the external input as modulator. *VocalTune* shifts or corrects the pitch of the external audio to the notes played on the keyboard.

=== The performance controls

- The *keyboard* has 37 velocity-sensitive mini-keys. It sends no aftertouch; the engine responds to channel aftertouch received over MIDI.
- The *pads* can trigger the 8 Animate modulations or load 8 favourite patches.
- The *4 rotary controls* control 6 rows of parameters; 2 rows are the Tweak parameters of the patch.
- The *pitch and modulation wheels* are illuminated.

== Memory

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Item*], [*Size*], [*Content*]),
    [Patch block], [512 bytes], [Name, category, genre, voice block and 479 bytes of parameters],
    [Patch message], [526 bytes], [Header, command, 4 arguments, 512-byte block, `F7`],
    [Global settings], [32 bytes], [13 mapped settings in a 32-byte block inside a 46-byte message],
    [Banks], [3 × 128 slots], [A and B hold the 256 factory patches, C holds 128 initial patches],
    [Patch storage], [512 bytes per slot], [External SPI flash, 64 KB per bank],
  ),
  caption: [The memory objects of the MiniNova],
)

- A stored patch occupies 512 bytes in external SPI flash. Its bank is selected by 64 KB, and its slot by 512 bytes inside the bank.
- The *edit buffer* holds the working 512-byte block in RAM. The first 2 bytes of the block are the prefix `00 2A`.
- The *global settings* live in a 64-byte RAM buffer saved to the external SPI flash at offset `0xFF000`. The `SEND_SETTINGS` and `GET_SETTINGS` messages exchange the first 32 bytes of that buffer.
- The firmware image of version 1.2.7.4 is 123 328 bytes. It is linked at `0x08003800`; the bootloader occupies `0x08000000` to `0x080037FF`.

== Processor and firmware

- The *microcontroller* is an ARM Cortex-M3 of the STM32F1 family. Its peripheral map includes RCC at `0x40021000`, GPIOD at `0x40011400`, SPI2 at `0x40003800` and USB at `0x40005C00`.
- The *RAM* is 64 KB: the initial stack pointer of the image is `0x20010000`.
- The *main flash* holds at least 256 KB: the 123 328-byte image ends at `0x080219C0`.
- The *external SPI flash* holds the patch banks and the settings. It is read with the SPI fast-read command `0x0B` and a 24-bit address.
- The *USB port* carries MIDI only. It also powers the instrument through the 3-position rear switch.
- The *MIDI ports* are 5-pin DIN input and output. The instrument transmits MIDI clock continuously on the link tested in this guide.

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*Item*], [*Value*]),
    [Keyboard], [37 velocity-sensitive mini-keys],
    [Polyphony], [18 voices, dynamic voicing],
    [Multitimbrality], [1 part],
    [MIDI input and output], [5-pin DIN; USB type B (MIDI only)],
    [Audio inputs], [XLR dynamic microphone input and balanced external input],
    [Audio outputs], [Main outputs 1/2, headphones],
    [Pedal], [Sustain pedal input],
    [Power], [9 V DC, 900 mA, or USB power],
  ),
  caption: [The main features of the MiniNova],
)

== Open points

- The exact STM32 part, its package and its clock are not established.
- The exact capacity and part of the external SPI flash are not established; the bank addressing reserves 64 KB per bank.
- The audio codec and the DAC and ADC references are not identified.
- The keyboard has no aftertouch sensor. Channel aftertouch is handled when it arrives over MIDI.
