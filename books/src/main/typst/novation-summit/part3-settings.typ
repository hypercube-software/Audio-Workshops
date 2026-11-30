#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Global settings", l: "chap-settings")

The global settings are one block of 512 bytes. It is sent in the same 527-byte frame as a Single patch, with the 2
filler bytes at `0x0E` and the 510 bytes of the block at `0x10`. The documented parameters occupy the start of the
block, at offsets `0x02` to `0x2C`.

The block is applied as soon as it is received; the instrument keeps 1 set of global settings, which this block
replaces.

== The documented settings

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*Offset*], [*NRPN*], [*Name*], [*Init*], [*Range*], [*Meaning*]),
    [`0x02`], [64:00], [Patch cue], [`00`], [0 to 1], [0 off, 1 on],
    [`0x03`], [64:01], [Unknown], [`00`], [0 to 1], [Unknown],
    [`0x04`], [64:02], [Unknown], [`01`], [1 to 4], [Unknown],
    [`0x05`], [64:03], [Unknown], [`00`], [0 to 127], [Unknown],
    [`0x06`], [64:04], [Unknown], [`01`], [1 to 4], [Unknown],
    [`0x07`], [64:05], [Unknown], [`00`], [0 to 127], [Unknown],
    [`0x08`], [64:06], [Clock source], [`00`], [0 to 4], [0 Auto, 1 Internal, 2 Ext-Auto, 3 MIDI, 4 USB],
    [`0x09`], [64:07], [Select], [`00`], [0 to 13], [Unknown selection],
    [`0x0A`], [64:08], [Send to], [`00`], [0 to 1], [Unknown],
    [`0x0B`], [64:09], [Protect], [`00`], [0 to 1], [0 off, 1 on],
    [`0x0C`], [64:0A], [Pickup], [`00`], [0 to 1], [0 off, 1 on],
    [`0x0D`], [64:0B], [Brightness], [`40`], [0 to 127], [The display brightness],
    [`0x0E`], [64:0C], [Velocity shape], [`40`], [0 to 127], [The velocity curve depth],
    [`0x0F`], [64:0D], [Tune cents], [`40`], [14 to 114], [−50 to +50 cents, `40` is 0],
    [`0x10`], [64:0E], [Transpose], [`40`], [52 to 76], [−12 to +12 semitones, `40` is 0],
    [`0x11`], [64:0F], [Global channel], [`00`], [0 to 15], [MIDI channel 1 to 16],
    [`0x12`], [64:10], [MIDI local], [`01`], [0 to 2], [The local control mode],
    [`0x13`], [64:11], [Arp to MIDI], [`01`], [0 to 1], [0 off, 1 on],
    [`0x14`], [64:12], [CC/NRPN], [`03`], [0 to 3], [0 disabled, 1 receive, 2 transmit, 3 both],
    [`0x15`], [64:13], [Bank/Patch], [`03`], [0 to 3], [0 disabled, 1 receive, 2 transmit, 3 both],
    [`0x16`], [64:14], [Pedal 1 sense], [`00`], [0 to 2], [0 Auto, 1 Normally open, 2 Normally closed],
    [`0x17`], [64:15], [Pedal 2 sense], [`00`], [0 to 2], [0 Auto, 1 Normally open, 2 Normally closed],
    [`0x18`], [64:16], [Pedal 1 mode], [`01`], [0 to 2], [The function of pedal 1],
    [`0x19`], [64:17], [Pedal 2 mode], [`01`], [0 to 2], [The function of pedal 2],
    [`0x1A`], [64:18], [Message time], [`40`], [0 to 127], [The display message time],
    [`0x1B`], [64:19], [Unknown], [`00`], [0 to 4], [Unknown],
    [`0x1C`], [64:1A], [Input gain], [`40`], [0 to 127], [The gain of the external input],
    [`0x1D`], [64:1B], [Initialize], [`00`], [0 to 1], [0 Init patch, 1 Live],
    [`0x1E`], [64:1C], [Unknown], [`01`], [0 to 2], [Unknown],
    [`0x1F`], [64:1D], [Volume range], [`02`], [0 to 2], [0 −6 dB, 1 −3 dB, 2 0 dB],
    [`0x20`], [64:1E], [Part A output], [`00`], [0 to 1], [0 Main, 1 Aux],
    [`0x21`], [64:1F], [Part B output], [`01`], [0 to 1], [0 Main, 1 Aux],
    [`0x22`], [64:20], [Phones output], [`00`], [0 to 2], [0 Main, 1 Aux],
    [`0x23`], [64:21], [FX A output], [`00`], [0 to 1], [0 Main, 1 Aux],
    [`0x24`], [64:22], [FX B output], [`01`], [0 to 1], [0 Main, 1 Aux],
    [`0x25`], [64:23], [FX A source], [`01`], [0 to 2], [0 Off, 1 Synth, 2 External],
    [`0x26`], [64:24], [FX B source], [`01`], [0 to 2], [0 Off, 1 Synth, 2 External],
    [`0x27`], [64:25], [Aftertouch force], [`05`], [1 to 10], [The force needed to reach full aftertouch],
    [`0x28`], [64:26], [Velocity curve], [`02`], [0 to 4], [0 High, 1 NormHi, 2 Normal, 3 NormLo, 4 Low],
    [`0x29`], [64:27], [FX A level], [`7F`], [0 to 127], [The output level of FX A],
    [`0x2A`], [64:28], [FX B level], [`7F`], [0 to 127], [The output level of FX B],
    [`0x2B`], [64:29], [Part A channel], [`01`], [0 to 15], [MIDI channel 1 to 16],
    [`0x2C`], [64:2A], [Part B channel], [`02`], [0 to 15], [MIDI channel 1 to 16],
  ),
  caption: [The documented global settings],
)

The NRPN column gives the controller of the same setting. A write by NRPN changes the setting in the same block: the
offset of `NRPN 64:nn` is `0x02 + nn`. For instance, *Patch cue* is `64:00` at `0x02`, and *Part B channel* is
`64:2A` at `0x2C`.

== The rest of the block

The offsets `0x2D` to `0x1FF` contain tables of values used by the firmware. A tool that edits the global settings reads
the block, changes the fields it knows, and writes the block back with these tables intact. A tool that builds a block
from zero writes the factory values of the tables it cannot compute, or sends only the frame it has read from the
instrument.

The 512-byte block starts with 2 filler bytes, kept in the record and written as `00 00`.

== Where the other settings live

These parameters belong to the patch or to the Multi patch:

- The *Multi mode* (Layer, Split, Dual) lives in the Multi patch, at `0x19D`.
- The *split point* lives in the Multi patch, at `0x19E`.
- The *tempo* lives in the patch, at `0xEB`, with the arpeggiator and the synced effects.
- The *patch category* and the *patch name* belong to the patch, at `0x00` and `0x10`.

#cref(<chap-remote>) gives the complete controller list, including the settings reachable by NRPN and the parameters
set from the panel.
