#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Cautions", l: "chap-cautions")

The points below prevent a lost transfer or damaged data.

- *Bulk answer position.* A CS1x native `CMD_QBLOCK` answer is a `DMP_BLOCK` message. Its 2-byte
  count and 3-byte address come before the data, so the first data byte is at offset 9 of the
  message.
- *Checksum scope.* The checksum covers the 2 count bytes, the 3 address bytes and the data. The
  SysEx header `F0 43 0n 4B` or `F0 43 0n 4C` stays outside the sum.
- *Multi-byte parameters.* Send the full size of a 2-byte or 4-byte parameter in 1 message.
  Master Tune and Detune use the nibble encoding of #cref(<chap-encodings>).
- *Resets and delay.* `CMD_XG_ON` and `CMD_GM_ON` reinitialize the XG parameters in about 50 ms.
  Wait for that delay before the next message. The MIDI Master Tuning value survives both resets.
- *Performance and Multi isolation.* In Performance mode, Multi Part data for Parts 1 to 4 and
  the Variation effect data are ignored. Parts 5 to 16 remain available to an external sequencer.
- *Layer addresses.* Current Performance Layers use `60 0L 00` with `L` from 1 to 4. User
  Performance Layers use `71 pp 00` to `74 pp 00`: the high byte selects the Layer and the mid byte
  selects the Performance.
- *Separate User Performance blocks.* The Common FX block at `70 pp 30` and the Common CC block at
  `70 pp 50` are separate from the Common block at `70 pp 00`. A full backup of a User Performance
  reads the Common, FX, CC and 4 Layer blocks.
- *Writes to User Performances.* A write to a User Performance block replaces the stored
  Performance. The CS1x has no separate edit buffer for User Performances.
- *Device Number `off`.* When the CS1x System byte `04` is `11`, the instrument accepts no SysEx
  bulk or parameter message. Restore `10` (`all`) or the fixed device number first.
- *Drum voice restrictions.* A Part with a drum voice ignores Bank Select LSB, Amp EG, Portamento,
  Soft Pedal, Mono / Poly, Scale Tuning and Pitch EG.
- *Drum Setup note range.* The supported `rr` range is `0D` to `5B` (13 to 91). The example rows of
  the Data List cover only notes 24 to 84.
- *Effect types.* The effect type is a 2-byte code. A type outside the list of
  #cref(<chap-xg-effects>) is not valid; code `00 00` selects No Effect.
- *Bank Select timing.* Bank Select takes effect only at the next Program Change.
- *Bulk packet size.* The maximum bulk packet is 513 bytes per message. Split a larger block with
  more than 120 ms between packets.
- *Active Sensing.* If no MIDI data arrives for about 300 to 350 ms after the last `FE`, the CS1x
  applies All Sound Off, All Notes Off and Reset All Controllers.
- *System block sizes.* The XG System block is 7 bytes, not the 6 bytes printed in the Data List,
  and the XG System Information block carries a 14-byte Model Name followed by 2 reserved bytes.
  The CS1x Velocity Curve accepts `00` to `05` and clamps larger values to `05`.
