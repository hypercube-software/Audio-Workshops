#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Cautions", l: "chap-cautions")

The points below prevent a lost transfer or damaged data.

- *Bulk answer position.* A CS2x native `CMD_QBLOCK` answer is a `DMP_BLOCK` message. Its 2-byte
  count and 3-byte address come before the data, so the first data byte is at offset 9 of the
  message.
- *Checksum scope.* The checksum covers the 2 count bytes, the 3 address bytes and the data. The
  SysEx header `F0 43 0n 63`, `F0 43 0n 4C` or `F0 43 0n 4B` stays outside the sum.
- *Multi-byte parameters.* Send the full size of a 2-byte or 4-byte parameter in 1 message.
  Master Tune and Detune use the nibble encoding of #cref(<chap-encodings>).
- *Larger blocks and new offsets.* The CS2x native blocks are larger than the CS1x blocks: the
  CS2x System is `1A`, the Current Performance Common `34`, the FX `17`, the CC `09` and a Layer
  `2D`. The FX and CC blocks sit at offsets `40` and `60` (`60 00 40` and `60 00 60`), whereas the
  CS1x uses `30` and `50`.
- *Two User Performance banks.* User Bank 1 uses address high bytes `70` to `74`, and User Bank 2
  uses `78` to `7C`. In each bank, the Common, FX, CC and 4 Layer blocks are separate addresses; a
  full backup of a User Performance reads the Common at `70 pp 00` or `78 pp 00`, the FX at
  `70 pp 40` or `78 pp 40`, the CC at `70 pp 60` or `78 pp 60` and the 4 Layers at `71..74 pp 00`
  or `79..7C pp 00`.
- *Mode switch and XG data.* Selecting XG mode through the CS2x System parameter `50 00 06` = `01`
  initializes XG Multi Part data like XG System On. Hardware observations show the Multi Part 5
  Program Number reset from `5B` to `00`; save the user XG settings around a mode switch and
  restore them afterwards.
- *Resets and delay.* XG System On and GM On reinitialize the XG parameters in about 50 ms. The MIDI
  Master Tuning value survives both resets. XG System On and GM On also initialize the Drum Setup
  parameters; the Drum Setup Reset message at `00 00 7D` with data `n` initializes 1 Drum Setup
  (`00` for Setup 1 and `01` for Setup 2).
- *Performance and Multi isolation.* In Performance mode, Multi Part data for Parts 1 to 4 and the
  Multi Effect data are ignored. Parts 5 to 16 remain available to an external sequencer, and
  their extension blocks answer in Performance mode. The Multi EQ block at `02 40 00`, Effect 2,
  Insertion effects, Display Data and the AD Part are reserved and not implemented.
- *CS1x compatibility.* The CS2x receives CS1x bulk dumps with model ID `4B` for the Current
  Performance and the User Performance blocks (`60 0l aa`, `70 pp 00`, `71..74 pp 00`). The CS1x
  System block at `50 00 00` is not accepted. All replies and parameter changes use model ID `63`.
  The CS1x Demo Bank (MSB `3F`, LSB `7B`, programs 74 to 128 in the Silver Book) is not available
  on the CS2x.
- *Device Number `off`.* When the CS2x System byte `04` is `11`, the instrument accepts no SysEx
  bulk or parameter message. Restore `10` (`all`) or the fixed device number first.
- *Drum voice restrictions.* A Part with a drum voice ignores Bank Select LSB, Amp EG, Portamento,
  Soft Pedal, Mono / Poly, Scale Tuning, Pitch EG, Filter Modulation Depth (FMOD DEPTH) and
  Amplitude Modulation Depth (AMD DEPTH).
- *Drum Setup note range.* The supported `rr` range is `0D` to `5B` (13 to 91). The CS2x has 2
  Drum Setups: Setup 1 at high byte `30` and Setup 2 at high byte `31`.
- *Effect types.* The effect type is a 2-byte code; the LSB must accompany the MSB. Code `00 00`
  selects No Effect, and a type outside the Effect Type List of #cref(<chap-xg-effects>) is not
  valid.
- *Bank Select timing.* Bank Select takes effect only at the next Program Change.
- *Bulk packet size.* The maximum bulk packet is 513 bytes per message. Split a larger block with
  more than 120 ms between packets.
- *Active Sensing.* If no MIDI data arrives for about 300 to 350 ms after the last `FE`, the CS2x
  applies All Sounds Off, All Notes Off and Reset All Controllers.
- *System block sizes.* The XG System block is 7 bytes; the XG System Information block carries a
  14-byte Model Name followed by 2 reserved bytes (`00` at offset `0E` and the XG support level
  `01` at offset `0F` on the CS2x). The CS2x System reserved bytes at offsets `01`, `02`, `03` and
  `05` read back `40`, `01`, `00` and `01`.
- *Data List misprints.* The Data List prints the Performance Receive Channel range as `00` to `10`
  and the controller-number range as `00` to `61`; the instrument uses `00` to `0F` and `00` to
  `5F`. It prints the Arpeggiator Type range as `00` to `17` while the list has 40 types (`00` to
  `27`). The Current and User Performance Common CC blocks print different ranges for the
  Portamento Switch.
- *Timing Clock.* `MSG_TIMING_CLOCK` (`F8`) is received only and drives the arpeggiator tempo when
  external MIDI clock is selected; the MIDI Implementation Chart marks System Real Time Clock as not
  recognized.
