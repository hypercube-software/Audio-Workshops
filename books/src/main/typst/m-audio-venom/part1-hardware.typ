#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Hardware", l: "chap-hardware")

The Venom is a 49-key virtual-analog synthesizer built around a Dream SAM5704B DSP and an ARM7TDMI-S
control CPU. The same USB connection carries the MIDI ports and an ASIO audio interface. For a SysEx
tool, the important point is the pair of USB MIDI ports: the synth engine and the DIN ports are 2
different ports.#footnote[
  The #link("https://www.m-audio.com/legacy/venom.html")[M-Audio Venom page] and the
  #link("https://venom-synth.com/installers/files/manuals/M-Audio-Venom-Manual-English.pdf")[Venom User Guide]
  describe the connectors and the USB MIDI ports.
]

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Element*], [*Value*]),
    [Control CPU], [ARM7TDMI-S, NXP LPC2xxx family],
    [Synthesis DSP], [Dream SAM5704B],
    [Program memory], [256 KiB],
    [Sound data], [4.1 MB],
    [Converters], [24 bits, 44.1 kHz],
    [USB audio], [2 inputs, 2 outputs, USB 2.0, USB 1.1 compatible],
    [MIDI], [DIN In and Out, MIDI over USB],
    [Display], [Custom LCD],
    [Power], [External supply],
  ),
  caption: [The hardware at a glance],
)

== The rear panel

The rear panel carries the audio inputs and outputs, the 2 pedal inputs, the 2 MIDI ports, the USB
port and the power input.

#figure(
  image("assets/venom-rear.jpg", width: 100%),
  caption: [The rear panel#footnote[Photo: #link("https://www.m-audio.com/legacy/venom.html")[M-Audio].]],
)

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*Connector*], [*Function*]),
    [Output R/Mono, L], [Main audio outputs],
    [Aux Input R, L], [Stereo auxiliary input, RCA],
    [Instrument], [Instrument input],
    [Microphone], [Microphone input],
    [Expression], [Expression pedal, TRS jack],
    [Sustain], [Sustain pedal, TS jack],
    [MIDI Out], [MIDI output to another instrument],
    [MIDI In], [MIDI input from another instrument],
    [USB], [USB audio and MIDI interface],
    [9V DC], [Power input],
  ),
  caption: [The connectors of the rear panel],
)

The audio inputs and outputs belong to the USB audio interface. The MIDI ports and the USB MIDI
ports carry the SysEx messages described in this guide.

== The mainboard

#figure(
  image("assets/venom-mainboard.jpg", width: 100%),
  caption: [The mainboard#footnote[Photo: public teardown, April 2024.]],
)

The mainboard carries the control CPU, the Dream DSP, the audio converters, the connectors and the
power section. The board is marked `SG-49 MAIN BOARD Rev F`. The control CPU and the DSP are
described below.

== The 2 USB MIDI ports

When the Venom is connected by USB, the computer sees 2 MIDI ports:

- *Venom Synth* reaches the internal synthesizer and its SysEx engine.
- *Venom MIDI* reaches the 2 DIN ports of the rear panel.

The Vyzex editor uses *Venom Synth*. A SysEx tool that reads or writes a patch uses the same
*Venom Synth IN* and *Venom Synth OUT* ports. A message sent to *Venom MIDI OUT* leaves through the
DIN MIDI Out and does not reach the synth engine.

The instrument sends its MIDI to the USB port only after a front-panel setting:

1. Press *Edit*.
2. Press the *G\#* key twice.
3. Press *Store*.

Without that setting, the computer receives nothing on *Venom Synth IN*, even when *Venom MIDI* is
selected in the sequencer.

#caveat[
  *Select the right port.* A SysEx tool that opens *Venom MIDI* instead of *Venom Synth* talks to the
  DIN ports. The patch requests and the block dumps of this guide need *Venom Synth*.
]

== The control CPU

The control program runs on an ARM7TDMI-S core in an NXP LPC2xxx microcontroller. It handles the
user interface, the MIDI and SysEx protocol, the patch management and the front-panel scan. The
control program occupies 256 KiB.

#caveat[
  *The exact CPU member is not marked.* The ARM7TDMI-S core and the NXP LPC2xxx family are
  established; the LPC2136 and the LPC2146 are the 2 candidates. The 2 members differ in RAM size.
]

The control CPU has 2 UARTs. One drives the DIN MIDI Out; the second serves the link to the USB
controller.

== The DSP and the sound data

The synthesis engine runs on the Dream SAM5704B DSP. The DSP carries the 3 oscillators, the FM and
ring modulation, the filter, the envelopes, the LFOs and the modulation matrix. The protocol of
#cref(<chap-single>) reaches these parameters through the Single and Multi blocks.

#figure(
  image("assets/dream-sam5704b.jpg", width: 42%),
  caption: [The Dream SAM5704B DSP#footnote[Photo: author.]],
)

The sound data for the 41 oscillator waveforms and 53 drum sounds occupies 4.1 MB, separate from the
256 KiB control program.

#pagebreak()

== The USB interface

The USB controller exposes a composite device with 2 interfaces.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Interface*], [*Identifier*], [*Role*]),
    [Audio and MIDI], [`VID_0763`, `PID_2084`, `MI_00`],
      [Audio and MIDI; driver `MAudioVenom.sys`],
    [DFU], [`VID_0763`, `PID_2884` and `PID_2084` interface `MI_04`],
      [Device Firmware Upgrade; driver `MAudioVenom_DFU.sys`],
  ),
  caption: [The 2 USB interfaces],
)

`VID_0763` is the M-Audio USB vendor ID. The audio and MIDI interface carries the 2 USB MIDI ports
of the previous section. The DFU interface carries the firmware update.

== The audio path

The converters operate at 24 bits / 44.1 kHz. The USB audio interface has 2 inputs and 2 outputs,
USB 2.0 with USB 1.1 compatibility. The effects are reverb, delay, chorus, flanger, phaser, EQ,
compressor, distortion and a bit and sample-rate reducer.

The rear panel table gives the audio connectors. The 2 auxiliary inputs are RCA; the instrument,
microphone, main outputs and headphone outputs use jacks.

== The front panel

The front panel groups the performance controls, the mode buttons, the large custom LCD, the
multi-part controls, the arpeggiator controls and the 4-knob parameter matrix. The matrix selects
the parameter shown by the 4 knobs; the full parameter set belongs to the Vyzex editor.

The pitch and modulation wheels, the octave and transpose controls and the pedal inputs are
performance sources. #cref(<chap-lfos-modulation>) describes how they enter the modulation matrix.
