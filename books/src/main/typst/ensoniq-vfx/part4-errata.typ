#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Notes and errata", l: "chap-errata")

The manual of the VFX describes the messages and the structures, and a few of its statements do not match the
behaviour of the unit. This chapter collects the corrections, then the limits of the protocol and the
differences between the OS versions.

== The manual corrections

#kfigure(
  ptable(
    columns: (1fr, 1fr, auto),
    head([*Statement of the manual*], [*Behaviour of the unit*], [*Detail*]),
    [The Multi-Set Dump Request answers a Multi-Set], [From OS 2.00 it answers `DMP_TRACKS`], [#cref(<chap-commands>)],
    [Track Parameters occupy 294 bytes], [They occupy 287 bytes, 581 on the wire], [#cref(<chap-tracks>)],
    [The effect type runs from `0` to `15`], [It runs from `0` to `21`, for 22 types], [#cref(<chap-effects>)],
    [The page of a parameter runs from `0` to `31`], [Page `38` carries the voice status], [#cref(<chap-parameters>)],
    [The preset bytes are inverted], [They are mirrored bit by bit], [#cref(<chap-preset>)],
    [The manual page numbers follow the original supplement], [The v2.10 numbers are 1 higher, because of the page added in OS 2.00], [#cref(<chap-parameters>)],
    [A waveform is read on page `7`], [A write uses the page of the waveform class], [#cref(<chap-parameters>)],
  ),
  caption: [The corrections of the manual],
) <tab-errata>

The *mirror* of a preset is a reversal of the bits, after the MIDI decoding, not a complement. A host that applies `^ 0xFF` reads every
field wrong. Byte `10` of a track keeps its normal order, so the mirror covers bytes `0` to `9` only.

== Limits

- The message has no checksum and no length field. The first `F7` closes the message.
- The type of the header and the command of the body are 2 distinct bytes. Both may be `00`.
- The device ID must match the base channel of the unit. Only the Device Inquiry accepts the broadcast value
  `7F`.
- A `CMD_BUTTON` press needs its release, 2 to 300 milliseconds later.
- The `CMD_POKE` command writes the memory directly. A wrong address can corrupt the memory or block the instrument.
- The setting `SYS-EX` gates the reception. When it is `OFF`, the unit ignores every incoming SysEx message.
- The VFX has no sequencer, no MIDI clock and no Song Position Pointer.
- The VFX-SD and the SD-1 share the family of messages but add their own ROM and functions. This guide covers
  the VFX only.

== The OS versions

The command protocol is the same in OS 2.10b and OS 2.30. The Identity Reply is the only message that tells the
2 versions apart: the minor version is `0A` for OS 2.10b and `1E` for OS 2.30.

OS 2.00 brought 2 changes to the protocol:

- Page `2` of the parameter map, the *Master* sub-page.
- The Track Parameters message, which replaces the Multi-Set on transmission.

A unit of OS 2.00 and later still accepts a Multi-Set on reception. A host that talks to an older unit requests
the Multi-Set and reads the type `06` of the answer.

#caveat[
  *Save the RAM before a session.* A malformed bank or a wrong `CMD_POKE` overwrites the programs and the
  presets of the unit, and the factory content is then only recoverable from a SysEx file. Dump the internal
  banks before any write, and keep the file outside the machine.
]
