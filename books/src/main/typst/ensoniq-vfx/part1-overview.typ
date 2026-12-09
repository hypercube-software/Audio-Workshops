#import "../common/settings.typ": *
#import "lib.typ": *

#part("Hardware and protocol")

#chapter("Overview", l: "chap-overview")

The *Ensoniq VFX* is a 61-key digital synthesizer released in 1989. Its voice engine runs on a dedicated
sample-playback chip, its effects on a second chip, and its operating system on a Motorola 68000. Each key
carries velocity and polyphonic pressure, and the instrument answers 21 notes at once.

This guide describes the MIDI System Exclusive protocol of the VFX. The protocol is small in its header and large
in its content: 1 header, 1 type byte, 1 nibble encoding, and then whole programs, presets and multitimbral
setups.

== The instrument

#figure(
  image("assets/vfx.jpg", width: 65%),
  caption: [The VFX — photo: #link("https://snw.lonningdal.no/vfx/vfx.jpg")[snw.lonningdal.no]],
) <fig-vfx>

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Element*], [*Value*]),
    [Manufacturer], [Ensoniq],
    [Model], [VFX, 1989],
    [Keyboard], [61 keys, velocity and polyphonic pressure (Poly-Key)],
    [Polyphony], [21 voices, up to 6 voices per key and per program],
    [Synthesis], [Digital oscillator, 109 waveforms (17 TRANSWAVE), 2 filters, 1 LFO, 3 envelopes],
    [Effects], [Ensoniq ESP ES5510, 22 effect types],
    [MIDI], [In, Out and Thru, 16 channels, 5 reception modes],
    [Internal storage], [60 RAM programs, 20 RAM presets, Multi A/B of 12 tracks],
    [Cartridge], [128 KiB of programs, presets and data],
    [Display], [VFD, 2 lines of 40 characters],
  ),
  caption: [The instrument],
) <tab-instrument>

== The 3 blocks of the protocol

Every message of the VFX carries 1 of 3 blocks of data, or a request for it:

- A *program* is a complete sound: 6 voices, 1 effect and the settings shared by the voices, in 530 bytes.
- A *preset* is a performance of 3 programs, with volume, key zone, transpose, MIDI status and an effect,
  in 48 bytes.
- A *multi* is the multitimbral setup of 12 tracks, in 623 bytes for the *Multi-Set* and 287 bytes for the
  *Track Parameters*.

This guide describes the message once, then each block, then the messages that move them.

== The TRANSWAVE waveforms

The *TRANSWAVE* class is the signature of the VFX. 17 of the 109 waveforms belong to the class `6`, numbered `63`
to `79`: `SPECTRAL-X`, `DIGITAL-X`, `VOCAL-X`, `DOCTOR-X`, `INHARM-X`, `SYNCHRO-X`, `OMEGA-X`, `ESQBELL-X`,
`FORMANT-X`, `PLANET-X`, `ELECTRO-X`, `PULSE.1-X`, `PULSE.2-X` and `RESONANT1` to `RESONANT4`.

A sampled waveform plays a fixed sample. A *TRANSWAVE* keeps its spectrum in motion:

- *Wave Mod Source*, page `8`, slot `4`, selects 1 of the 15 modulation sources.
- *Wave Mod Amount*, page `8`, slot `5`, sets the depth of that modulation.

The source moves the spectrum with the note. An LFO sweeps it, an envelope opens it, and velocity or pressure
changes its colour. The oscillator then behaves like an animated filter rather than a fixed sample, which is
what gives the VFX its own voice.

The other classes are the sampled waveforms `0` to `5`, the static `WAVEFORM` and `INHARMONIC` waveforms `7` and `8`,
and the `MULTI-WAVE` sweep `9`. #cref(<chap-waveforms>) lists the 109 waveforms, and #cref(<chap-parameters>) gives
the Wave page and its write order.

== The protocol in 4 points

- The *header* is 6 bytes: `F0`, the Ensoniq manufacturer ID `0F`, the family ID `05 00`, the model ID
  `00 00`, the device ID and a type byte.
- The *payload* is a sequence of logical bytes. Each logical byte travels as 2 MIDI bytes, 1 for the high
  nibble and 1 for the low nibble.
- The *end* is a single `F7`. The VFX protocol carries no checksum and no length field.
- The *device ID* is the base channel of the unit, from `0x00` to `0x0F`, and the unit answers on the same
  value.

#caveat[
  *The VFX has no sequencer.* The protocol carries no MIDI clock, no Song Position Pointer and no song
  data. The VFX-SD and the SD-1 share the family of messages but add their own ROM and functions; this guide
  describes the VFX only.
]

== Conventions

A *byte* is written as 2 hexadecimal digits in a code font: `F0`, `7F`, `12`. A field of several bytes keeps
its spaces: `05 00 00`.

A *logical byte* is the 8-bit value that the machine holds. A *wire byte* is a MIDI byte on the cable. Every
logical byte becomes 2 wire bytes.

An *offset* is counted from `F0`, in logical bytes, unless a chapter states another base. The offset of a
program field is relative to the first byte of the 530-byte program block, and the offset of a preset field is
relative to the first byte of the 48-byte preset block.

A *value* is written in decimal when the instrument shows it as a number, and in hexadecimal when this guide
gives the encoded byte. A signed value always carries its sign.

== Disclaimer

This document is *not* official Ensoniq documentation. *Ensoniq*, *VFX*, *VFX-SD*, *SD-1*, *OTIS* and *ESP*
are trademarks of their respective owners.

Parts of this document were generated with the help of AI agents. Although the author has reviewed and tested
the information, it may contain errors, omissions or misinterpretations, including in field offsets, sizes,
value ranges or message rules.

*Use this information at your own risk.* Sending incorrect or malformed data to a synthesizer through SysEx can
overwrite its presets, put the unit in an unexpected state, or in the worst case damage the hardware. The
author accepts no responsibility for data loss, malfunction or damage to any device resulting from the use of
the information contained in this document. Back up the RAM of the unit before sending anything to it, and test
a single program before sending a bank.
