#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Hardware", l: "chap-hardware")

The CS2x is a 61-key digital keyboard built around the Yamaha SWP30B AWM2 wave processor. The main
board carries the control CPU, the secondary panel CPU, the tone generator, 16 MB of wave ROM, the
working memories, the DAC and the MIDI transceiver. This guide describes the parts that a SysEx
tool reaches: the CPU, the memories, the keyboard and the MIDI interface.

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Element*], [*Value*]),
    [Tone generator], [Yamaha SWP30B, AWM2],
    [Polyphony], [64 notes],
    [Multitimbrality], [16 parts],
    [Wave ROM], [16 MB, 2 × 64 Mbit mask ROMs],
    [XG voices], [586 normal voices and 20 drum voices],
    [GS voices], [614 normal voices and 10 drum voices],
    [Performances], [256 Preset Performances and 256 User Performances],
    [Effects], [12 Reverb, 14 Chorus and 62 Variation types],
    [Keyboard], [61 keys, initial touch, no aftertouch],
    [Display], [Back-lit character LCD, `VU421400`],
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
    [Main CPU], [`HD6432655A00F`], [Hitachi H8S/2653, 16 MHz crystal],
    [Secondary CPU], [`HD63B05V0F07P`], [Hitachi 63B05, 8-bit CPU on the panel board, 8.00 MHz resonator],
    [Tone generator], [`TC203C760HF-002`], [Yamaha SWP30B, AWM2 wave processor, 33.8688 MHz crystal],
    [Program ROM], [`M27C160-100F1`], [16 Mbit EPROM, control program],
    [Wave ROM 1], [`KM23C64000G-KF74B5`], [64 Mbit, AWM2 wave memory],
    [Wave ROM 2], [`KM23C64000G-KF74B6`], [64 Mbit, AWM2 wave memory],
    [Work memory], [`M5M51008BFP-70LLT` × 2], [256K SRAM × 2, battery-backed system/work RAM],
    [Backup battery], [`CR2032`], [Data retention for the SRAM and user memory],
    [Effect DRAM], [`M5M44260CTP-7` or `MSM514260C-60TS-K`], [4 Mbit DRAM],
    [DAC], [`uPD63200GS-E1`], [Stereo digital-to-analog converter],
    [LCD controller], [`LC7985ND`], [Character LCD driver],
    [MIDI transceiver], [`MC34051MEL` or `M5M34051FP`], [MIDI IN, OUT, THRU and TO HOST],
    [Analog output], [`UPC4570G2`, `NJM4556AMT1`], [Output and headphone op-amps, reconstruction filters],
    [Power], [`SI-8050S`, `UPC2909T-E1`, `UPC2933T-E1`], [+5 V, +9 V and +3.3 V regulators],
  ),
  caption: [The main devices of the CS2x],
)

#figure(
  image("assets/cs2x-mainboard.jpg", width: 100%),
  caption: [The CS2x mainboard#footnote[Image:
    #link("https://www.youtube.com/watch?v=8sCOtUDE64s")[YouTube],
    "Synthesizer Maintenance and Repair : Change the CS1x / CS2X / AN1x System Battery".]],
)

The main CPU handles the user interface, the MIDI and SysEx protocol and the panel scan. The SWP30B
wave processor reads the 16 MB of waveforms and generates the 64 notes of polyphony. The
battery-backed SRAM holds the 256 User Performances and the System settings.

== The controls and terminals

The front panel groups the performance controls, the 8 sound control knobs, the 2 scene buttons,
the numeric keypad, the mode buttons and the LCD. The rear panel carries the MIDI sockets, the TO
HOST port, the audio input and output and the pedal inputs.

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*Control or terminal*], [*Function*]),
    [Pitch wheel], [Pitch bend],
    [Modulation wheel], [Modulation and scene morphing],
    [Sound Control Knobs 1–8], [Real-time control of the current Performance or voice; labels include ATTACK, HPF CUTOFF, DECAY, LPF CUTOFF, RELEASE, ASSIGN 1/DATA, ASSIGN 2, RESONANCE],
    [SCENE 1 and SCENE 2], [Recall 2 stored knob positions],
    [MODE buttons], [PERFORMANCE, MULTI, STORE, UTILITY],
    [ARPEGGIATOR], [Enable the arpeggiator and its hold and split functions],
    [Part / Layer and Program], [Select the Part, Layer or program],
    [Edit Parameter Rotary Switch], [Select the edit menu],
    [Parameter Value buttons], [10 up/down buttons for the edit parameters],
    [KEYBOARD], [61 keys with velocity; transmit channel 1–16],
    [INPUT], [Stereo line input],
    [FOOT VOLUME, FOOT CONTROLLER, FOOTSWITCH], [Pedal inputs],
    [MIDI IN, OUT, THRU], [5-pin DIN MIDI ports],
    [TO HOST], [Serial computer interface, 8-pin DIN],
    [HOST SELECT], [Selects MIDI, PC-1, PC-2 or Mac serial port],
    [OUTPUT L/MONO, R], [Main audio outputs],
    [PHONES], [Headphone output],
    [DC IN], [External power input],
  ),
  caption: [The controls and terminals of the CS2x],
)

== The keyboard and the arpeggiator

The keyboard has 61 keys with initial touch and no aftertouch. The System settings select the
transmit channel, the velocity curve, a fixed velocity, the local switch and the keyboard transpose
from −36 to +36 semitones. The velocity curve has 6 types: Norm, Soft 1, Soft 2, Easy, Wide and
Hard.

The arpeggiator belongs to Performance mode. It offers 40 types, 10 timing subdivisions and a
tempo from 40 to 240 BPM or external MIDI clock. The Arpeggiator Hold function keeps the arpeggio
running after the keys are released, and the Split function splits the keyboard so that the lower
half arpeggiates while the upper half plays normally. The arpeggiator data can be sent through the
MIDI OUT port.

== The memories

The CS2x separates its data by memory type: working RAM holds the edit buffer, ROM holds the
factory data, and battery-backed SRAM holds the User Performances and the System settings.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Data*], [*Memory*], [*Persistence*], [*Role*]),
    [Edit buffer], [Working RAM], [Lost at power-off], [The current Performance, edited in place at `0x600000`; storing copies it to a User Performance],
    [Preset Performances], [ROM], [Read-only], [The 256 factory Performances in 2 banks of 128, selected by Bank Select `3F 40` and `3F 42`],
    [User Performances], [Battery-backed SRAM], [Retained by the CR2032 battery], [The 256 stored Performances in 2 banks of 128, at `0x70pp00` to `0x74pp00` and `0x78pp00` to `0x7Cpp00`],
    [System settings], [Battery-backed SRAM], [Retained by the CR2032 battery], [The CS2x System block at `0x500000`],
    [Factory voices and waveforms], [ROM], [Read-only], [The PRE, XG and GS voice data and the waveform data in the 2 Wave ROMs],
  ),
  caption: [The memories of the CS2x],
)

The edit buffer is the working copy in RAM: it receives the edits of the current Performance and
disappears at power-off. The User Performances live in the battery-backed SRAM, where a SysEx write
replaces the stored Performance. The Preset Performances and the factory voices live in ROM and
accept no write.

The instrument has no card slot and no floppy drive. The backup and restore of the User Performances
goes through MIDI SysEx in Utility mode BULK DUMP, with the `1Perf` or `All` selection. The CS2x
also receives CS1x Current and User Performance bulk dumps with model ID `4B` and converts them
automatically to its own format.
