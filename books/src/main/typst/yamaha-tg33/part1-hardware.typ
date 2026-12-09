#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Hardware", l: "chap-hardware")

The TG-33 is built around a Hitachi H8/532 processor, 4 generator gate arrays, a wave ROM and a
digital signal processor. The audio path leaves the generators through a mixing circuit and a DAC,
and reaches 2 stereo outputs.

#figure(
  image("assets/tg33-mainboard.jpg", width: 92%),
  caption: [The main board#footnote[Photo: Syntaur, syntaur.com.]],
)

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Block*], [*Component*], [*Role*]),
    [CPU], [HD6475328CP-10, H8/532 core], [Main processor, 16 bits, 10 MHz],
    [Program ROM], [2 × 1 Mbit], [The 2 halves of the control program, ROM-A and ROM-B],
    [Voice SRAM], [M5M5255BP, 32 K × 8], [User voices and edit buffer],
    [Work SRAM], [LC3664RL, 8 K × 8], [Multi, system and buffers],
    [PSRAM], [TC51832PL, 32 K × 8], [Working memory of the DSP],
    [Wave ROM], [2 × HN62324BP, 4 Mbit], [128 AWM waves and 256 FM waves],
    [Generators], [4 × GEW5], [1 generator per element, A to D],
    [Sound format], [2 × SFC], [Master and slave sound format controllers],
    [Audio bus], [SP33], [Audio bus and synchronization of the generators],
    [Wave addressing], [RI54], [Addressing of the wave ROM for the generators],
    [DSP], [LDSP YM3413], [Processing and effects, connected to the PSRAM],
    [Mixing], [TMC57800N], [Mixing of the generator outputs],
    [DAC], [YM9201B, DAL3], [Digital to analog conversion],
  ),
  caption: [The main components],
)

== The processor and its buses

- *CPU*: the H8/532 runs at 10 MHz on a 16-bit bus and carries the MIDI interface in its serial
  channel.
- *HB BUS*: the bus of the CPU, which reaches the program ROM, the 2 SRAM, the 4 GEW5, the SFC and
  the SP33.
- *GEW BUS*: the bus of the generators, which reaches the wave ROM through the RI54.
- *Clock*: the DSP and the gate arrays run at 12.8 MHz.

The CPU sees the program ROM in the high space of its 24-bit bus: ROM-A from `80000h` to `9FFFFh`
and ROM-B from `A0000h` to `BFFFFh`, 128 KB each. The vector table sits at `80000h`, with 8 entries
of 4 bytes.

The working memory of the CPU is a window from `50000h` to `59FFFh`, 40 KB in total.

#caveat[
  The split of the 40 KB window between the voice SRAM of 32 K and the work SRAM of 8 K remains to
  be confirmed: the address decoder is outside the available documentation.
]

== The generators

The 4 GEW5 gate arrays form the sound engine, 1 array per element.

- *Elements A and C*: AWM generators. They read a wave from the wave ROM and shape it with an
  envelope, an LFO, a pan and a level.
- *Elements B and D*: FM generators. Each one carries a modulator and a carrier, with their own
  envelopes, frequencies and detunes, and a feedback path.

The 2 SFC circuits, 1 master and 1 slave, format the sound data of the generators. The SP33 carries
the audio bus between the generators and the DSP, and the RI54 produces the addresses of the wave
ROM.

The wave ROM holds 128 AWM waves and 256 FM waves. The generators read it through the RI54; the CPU
reaches it through the GEW BUS only.

== Polyphony and parts

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Configuration*], [*Elements per voice*], [*Polyphony*]),
    [A-B], [2], [32 voices, AWM × 1 and FM × 1],
    [A-B-C-D], [4], [16 voices, AWM × 2 and FM × 2],
  ),
  caption: [The 2 voice configurations],
)

MULTI mode divides the engine into 16 parts, 1 per channel. A part plays 1 voice, chosen in the
internal memory, in the preset memory or on a card. The DVA function distributes the available notes
between the parts.

== Memories and banks

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Memory*], [*Content*]),
    [Preset voices], [128 voices in ROM],
    [User voices], [64 voices in RAM, kept by a CR2032 battery],
    [User multis], [16 multis in RAM],
    [Card voices], [64 on an MCD32 card, 128 on an MCD64 card],
    [Card multis], [16 on an MCD32 card, 32 on an MCD64 card],
    [Card systems], [1 on an MCD32 card, 2 on an MCD64 card],
  ),
  caption: [The voice and multi memories],
)

The 64 user voices and the 16 user multis live in the RAM backed by the battery. The card reader
accepts the MCD32 and MCD64 cards, which hold voices, multis and system settings.

== Interface

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Connector or control*], [*Role*]),
    [MIDI IN, OUT, THRU], [SysEx and channel messages, through an optocoupler on the input],
    [OUTPUT 1], [Left and right, with a mono left output],
    [OUTPUT 2], [Left and right, with a mono left output],
    [PHONES], [Headphones],
    [Vector joystick], [Level and detune trajectory, recorded in the voice],
    [DATA ENTRY], [Value entry],
    [MASTER VOLUME], [Output level],
    [LCD], [16 characters on 2 lines, backlit],
  ),
  caption: [The interface of the module],
)

The unit is a desktop module: MIDI drives its notes, and the vector joystick drives the 2 axes of the
vector.

== The SY22 relation

The TG-33 is the module version of the SY22 keyboard, with doubled specifications: 32 voices against
16, 128 preset voices, and 16 parts.

- *Voices*: the TG-33 accepts SY22 voices and converts them to its own layout.
- *Effects*: the effect data of the 2 instruments differ, and a converted SY22 voice takes the
  effect settings of the destination.
- *Multis*: an SY22 multi block is read with the frame and ignored.
