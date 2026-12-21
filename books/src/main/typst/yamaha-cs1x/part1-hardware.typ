#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Hardware", l: "chap-hardware")

The CS1x is a 61-key digital keyboard built around the Yamaha SWP00 AWM2 wave processor. The main
board carries the control CPU, the tone generator, 4.5 MB of wave ROM, the working memories and the
MIDI transceiver. This guide describes the parts that a SysEx tool reaches: the CPU, the memories,
the keyboard and the MIDI interface.

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Element*], [*Value*]),
    [Tone generator], [Yamaha SWP00, AWM2],
    [Polyphony], [32 notes],
    [Multitimbrality], [16 parts],
    [Wave ROM], [4.5 MB, 32 Mbit + 4 Mbit],
    [XG voices], [480 normal voices and 11 drum voices],
    [GS voices], [579 normal voices and 10 drum voices],
    [Performances], [128 Preset Performances and 128 User Performances],
    [Effects], [11 Reverb, 11 Chorus and 43 Variation types],
    [Keyboard], [61 keys, initial touch, no aftertouch],
    [Display], [Back-lit character LCD],
    [Power], [External AC adaptor PA-3B],
    [Dimensions], [976 × 285 × 103 mm],
    [Weight], [5.7 kg],
  ),
  caption: [The hardware at a glance],
)

== The mainboard

The mainboard carries the control CPU, the secondary CPU, the AWM2 wave processor, the ROM and RAM
devices and the audio converter. The service manual lists the devices below.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Function*], [*Device*], [*Role*]),
    [Main CPU], [`HD6413002FP16`], [Hitachi H8/3002, 33.8688 MHz crystal],
    [Secondary CPU], [`HD63B05V0D73P`], [8-bit CPU, 8.00 MHz resonator],
    [Tone generator], [`TC170C120SF-003`], [Yamaha SWP00, AWM2 wave processor],
    [Program ROM], [`XR725C00`], [8 Mbit ROM, control program],
    [Wave ROM 1], [`MX23C3210MC-12`], [32 Mbit, sound waveforms],
    [Wave ROM 2], [`MSM534021B`], [4 Mbit, sound waveforms],
    [Work memory], [`MSM5256CFP-70LL`], [256K SRAM × 8, battery-backed],
    [Wave/effect DRAM], [`MB81C4256A-70PS`], [1M DRAM × 8],
    [Wave/effect DRAM], [`LH642568Z-70`], [1M DRAM × 8],
    [DAC], [`uPD63200GS-E1`], [Stereo digital-to-analog converter],
    [MIDI transceiver], [`MC34051MEL`], [MIDI IN, OUT, THRU and TO HOST],
    [LCD controller], [`LC7985ND`], [Character LCD driver],
  ),
  caption: [The main devices of the CS1x],
)

#figure(
  image("assets/cs1x-inside.jpg", width: 100%),
  caption: [Inside the CS1x#footnote[Photo:
    #link("https://commons.wikimedia.org/wiki/File:Yamaha-synthesizer-cs1x-inside.jpg")[Musicproducer],
    CC BY-SA 3.0, via Wikimedia Commons.]],
)

The main CPU handles the user interface, the MIDI and SysEx protocol and the panel scan. The AWM2
wave processor reads the 4.5 MB of waveforms and generates the 32 notes of polyphony. The
battery-backed SRAM holds the User Performances and the System settings.

== The controls and terminals

The front panel groups the performance controls, the 6 sound control knobs, the 2 scene buttons, the
numeric keypad, the mode buttons and the LCD. The rear panel carries the MIDI sockets, the TO HOST
port, the audio output and the pedal inputs.

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*Control or terminal*], [*Function*]),
    [Pitch wheel], [Pitch bend],
    [Modulation wheel], [Modulation and scene morphing],
    [Sound Control Knobs 1–6], [Real-time control of the current Performance or voice],
    [SCENE 1 and SCENE 2], [Recall 2 stored knob positions],
    [MODE buttons], [PERFORMANCE, MULTI, STORE, UTILITY],
    [ARPEGGIATOR], [Enable the arpeggiator],
    [Part / Layer and Program], [Select the Part, Layer or program],
    [KEYBOARD], [61 keys with velocity; transmit channel 1–16],
    [FOOT VOLUME, FOOT CONTROLLER, FOOTSWITCH], [Pedal inputs],
    [MIDI IN, OUT, THRU], [5-pin DIN MIDI ports],
    [TO HOST], [Serial computer interface, 8-pin DIN],
    [OUTPUT L/MONO, R], [Main audio outputs],
    [PHONES], [Headphone output],
    [DC IN], [External power input],
  ),
  caption: [The controls and terminals of the CS1x],
)

== The keyboard and the arpeggiator

The keyboard has 61 keys with initial touch and no aftertouch. The System settings select the
transmit channel, the velocity curve, a fixed velocity, the local switch and the keyboard transpose
from −36 to +36 semitones.

The arpeggiator belongs to Performance mode. It offers 30 types, 10 timing subdivisions and a tempo
from 40 to 240 BPM or external MIDI clock. The Arpeggiator Hold function keeps the arpeggio running
after the keys are released, and the Split function splits the keyboard at C3 so that the lower half
arpeggiates while the upper half plays normally.

== The memories

The CS1x separates its data by memory type: working RAM holds the edit buffer, ROM holds the
factory data, and battery-backed SRAM holds the User Performances and the System settings.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Data*], [*Memory*], [*Persistence*], [*Role*]),
    [Edit buffer], [Working RAM], [Lost at power-off], [The current Performance, edited in place at `0x600000`; storing copies it to a User Performance],
    [Preset Performances], [ROM], [Read-only], [The 128 factory Performances in 1 bank of 128, selected by Bank Select `3F 40`],
    [User Performances], [Battery-backed SRAM], [Retained by the CR2450 battery], [The 128 stored Performances at `0x70pp00` to `0x74pp00`],
    [System settings], [Battery-backed SRAM], [Retained by the CR2450 battery], [The CS1x System block at `0x500000`],
    [Factory voices and waveforms], [ROM], [Read-only], [The PRE, XG and GS voice data and the waveform data in the 2 Wave ROMs],
  ),
  caption: [The memories of the CS1x],
)

The edit buffer is the working copy in RAM: it receives the edits of the current Performance and
disappears at power-off. The User Performances live in the battery-backed SRAM, where a SysEx write
replaces the stored Performance. The Preset Performances and the factory voices live in ROM and
accept no write.

The instrument has no card slot and no floppy drive. The backup and restore of the User Performances
goes through MIDI SysEx in Utility mode BULK DUMP, with the `1Perf` or `all` selection.
