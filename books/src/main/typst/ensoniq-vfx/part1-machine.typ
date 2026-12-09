#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Hardware", l: "chap-machine")

The VFX is organised around a 68000, 2 Ensoniq sound chips and a DUART. The DUART serves at once as the MIDI
port and as the serial link to the keyboard and the display.

== The chips

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Block*], [*Component*], [*Role*]),
    [CPU], [Motorola 68000, 10 MHz], [System, MIDI, editing, voice allocation],
    [Sound generator], [Ensoniq OTIS ES5505, 10 MHz], [32 hardware voices, digital filters, PWM DAC],
    [Effects], [Ensoniq ESP ES5510, 10 MHz], [Effects microprogram (reverb, chorus, delay…)],
    [Serial link], [Motorola MC68681 (DUART)], [Channel A MIDI, channel B keyboard and display],
    [Keyboard], [68HC11 and Poly-Key logic], [Scans the keys, the velocity and the pressure],
    [Working RAM], [64 KiB, 2 windows], [Variables, banks, SysEx buffers],
    [OS ROM], [2 × 64 KiB (U11 and U12)], [128 KiB, 68000 image],
    [Wave ROM], [3 × 512 KiB (U14, U15 and U16)], [1.5 MiB of waveform data],
    [Cartridge], [128 KiB], [Programs, presets and data],
  ),
  caption: [The chips of the VFX],
) <tab-chips>

#figure(
  image("assets/vfx-board.jpg", width: 60%),
  caption: [The VFX main board — photo: #link("https://www.syntaur.com/")[syntaur.com]],
) <fig-vfx-board>

== The memory map

On the 68000 side, the machine exposes 7 windows:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Address*], [*Size*], [*Use*]),
    [`0x000000` to `0x007FFF`], [32 KiB], [Low window: first 32 KiB of the RAM, ROM in supervisor mode],
    [`0x200000` to `0x20001F`], [32 bytes], [OTIS ES5505 registers],
    [`0x260000` to `0x2601FF`], [512 bytes], [ESP ES5510 host registers],
    [`0x280000` to `0x28001F`], [32 bytes], [MC68681 registers (channel A MIDI, channel B keyboard)],
    [`0x2E0000` to `0x2FFFFF`], [128 KiB], [Cartridge],
    [`0xC00000` to `0xC1FFFF`], [128 KiB], [OS ROM],
    [`0xFF0000` to `0xFFFFFF`], [64 KiB], [High RAM: stack, banks, buffers],
  ),
  caption: [The memory map of the 68000],
) <tab-memory-map>

The low window is recovered by the OS ROM when the 68000 runs in supervisor mode: the same address space holds
ROM at start-up and RAM afterwards. The 2 windows see the same physical RAM of 64 KiB, and the low window shows
its first 32 KiB. The address bus of the 68000 is 24 bits wide, so `0xFFFFxxxx` is seen as `0xFFxxxx`.

The OS and the waveform data sit in ROM. The RAM holds the variables, the program and preset banks, and the buffers
of the SysEx messages.

== The voice

A program contains up to 6 voices. A voice is a complete chain of synthesis:

#nonum[
  ```text
  Digital oscillator (109 waveforms)
    → Delay / delay multiplier
    → Filter 1 (2 or 3 poles, low-pass)
    → Filter 2 (1 or 2 poles, low-pass or high-pass)
    → Amplifier (level, pre-gain)
    → Pan
  ```
]

Each voice carries:

- 1 oscillator that plays 1 of the 109 waveforms, with a start point, a direction and a delay;
- 2 digital filters, multi-mode;
- 1 LFO with 7 waveshapes;
- 3 envelope generators (Env1, Env2 and Env3), each with 5 levels and 4 times;
- 1 modulation mixer and shaper;
- 1 modulation matrix with 15 sources;
- 1 stereo output with volume, pan, pre-gain, voice priority and velocity threshold.

The 2 *Patch Select* buttons choose, for each program, 1 of the 4 combinations of active voices. The choice
travels over MIDI on controller `CC 70`.

== The modulation sources

The 15 routable sources are listed in the order of the name table of the instrument. They feed the filters, the
pitch, the volume, the pan and the LFO of a voice.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Value*], [*Source*], [*Role*]),
    [`0`], [`LFO`], [Low-frequency oscillator],
    [`1`], [`ENV 1`], [Envelope 1],
    [`2`], [`ENV 2`], [Envelope 2],
    [`3`], [`NOISE`], [Noise generator],
    [`4`], [`MIXER`], [Output of the Mod Mixer and Shaper],
    [`5`], [`VELOC`], [Velocity],
    [`6`], [`KEYBD`], [Keyboard tracking],
    [`7`], [`TIMBR`], [Timbre control (slider)],
    [`8`], [`PEDAL`], [CV pedal],
    [`9`], [`PITCH`], [Pitch wheel],
    [`10`], [`XCTRL`], [Assigned external MIDI controller],
    [`11`], [`PR+VL`], [Pressure plus velocity],
    [`12`], [`WL+PR`], [Modulation wheel plus pressure],
    [`13`], [`WHEEL`], [Modulation wheel],
    [`14`], [`PRESS`], [Channel pressure (aftertouch)],
    [`15`], [`*OFF*`], [No modulation],
  ),
  caption: [The modulation sources],
) <tab-mod-sources>

== The effect unit

The ESP executes an effect microprogram. A program stores 8 effect parameters, 2 mixes (FX1 and FX2) and 1
effect selector. The 22 types are the subject of #cref(<chap-effects>). The effect parameters are edited on
pages 29 to 31 of the parameter path, and their meaning depends on the selected type.

== The storage

The internal RAM holds 60 programs and 20 presets. The VFX also carries 60 programs and 20 presets in ROM,
and a cartridge adds 60 programs and 20 presets. Programs are numbered `0` to `179` across the 3 memories.
Presets are numbered `0` to `59` across the 3 memories.

The multitimbral setup is a group of 12 tracks, split into *Multi A* and *Multi B*. Each track carries its
program, its MIDI channel, its key zone, its volume, its pan and its effect routing. The MIDI mode `MULTI`
receives the 12 tracks on 12 independent channels.
