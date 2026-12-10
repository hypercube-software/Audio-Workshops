#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Cautions", l: "chap-cautions")

The points below lose data or a transfer. They follow from the messages and from the memories described
in the previous chapters.

== The identifiers and the sizes

- The size counts from the identifier to the last data byte: `26 + L`, not the total message.
- The checksum covers exactly that area, the identifier included.
- CMD_REQUEST is 31 bytes: it has no size field and no checksum, and its 31st byte is `F7`.
- The 14 reserved bytes of the header are zero in the observed messages. The data start at the offset
  32, not at the offset 16.
- The device number must match: the byte is `DevNo − 1`. The value `0` (*off*) disables the SysEx
  transmission and reception.

== The play modes

- CMD_PARAM is gated by the play mode: the table `02` in Voice mode, `01` in Performance
  mode, `00` in Multi mode, `03` in Voice mode with the drum selected.
- Bank Select `00/56` then a program change selects a multi but leaves the play mode unchanged. Only
  the PLAY MODE button or the SW1 parameter of CMD_SWITCH enters Multi mode.
- A multi is auto-stored when the play mode is left. A backup of a multi is taken before editing it.

== The 2 edit buffers

- The voice and the drum voice have independent edit buffers, `7F/00` and `7F/3F`.
- The answer to a `7F/3F` CMD_REQUEST carries `7F 00` in its header. The identifier `0065DR` identifies
  the drum block; a filter on the memory number rejects the answer.
- A backup of the edited state reads both buffers. A restore writes both.

== The drum voice

- The memory number of the drum voice is fixed at 63. CMD_REQUEST with `mm` = 0 does not address the
  drum.
- The drum common block documents the offsets 0 to 85; the effect parameters use the same slots as the
  voice, and the other bytes of the 2 areas are reserved.
- The drum is edited in Voice mode with the drum selected by program change 63.

== The multi

- The manual limits the memory number to 0 to 9. The instrument holds 16 multis, and the number 15
  answers CMD_REQUEST.
- The multi edit buffer `7F/00` can differ from the stored multi `00/00` on a live value.
- An entry of the program change table with the bank `56` selects a multi but does not enter Multi
  mode.

== The effects

- The slot of each effect parameter depends on the effect type: #cref(<chap-effects>) gives the slot
  ordering of each type and the 8 slots of an effect stage.
- The value of CMD_PARAM is clamped to the stored maximum `M` and not rescaled.
- CMD_BULK writes the effect bytes as they are, with no clamping: a malformed bulk can store an
  out-of-range value in a slot.
- A time or a frequency is stored as a table index. The stored byte is not the displayed value.
- The stored-to-display mapping is documented by the owner's manual, not by the MIDI data format.

== The setup

#caveat[
  The bulk receiver ignores the setup offsets 24, 25 and 26. They must be written with CMD_PARAM.
  A reserved field is not necessarily zero on reception.
]

- The table byte `04` of CMD_PARAM writes the same offset in the setup block for the addresses 0 to
  26.
- The bulk protect switch must be off to write a stored memory.

== The SY85

The TG-500 is the rack version of the SY85, with neighbouring formats that are not interchangeable:

- The SY85 `0065VC` is 231 bytes (`L` = 205) against 232 (`L` = 206) for the TG-500, with a shift at
  the bulk offset 160.
- The SY85 setup is `0065SY` (250 bytes) against `0066SY` (314 bytes) for the TG-500.
- The voice banks are `00/03/06/09` against `00/03`, and the performances `00/03` against `00/7F`.

The `0065DR`, `0065PF` and `0065MU` sizes are identical, and their content is verified on the TG-500
only. A tool checks the name and the size before it sends an SY85 block.

== The sample

- The sample number goes from 0 to 31, even though the table states 0 to 63: a higher number is
  clamped to 31.
- The samples loaded into the wave RAM are B waveforms: the slot WAVEFORM2 feeds the unit B.

== The reception

- The instrument does not reject a block whose checksum is wrong. It emits a valid checksum; a tool
  computes the correct one for interoperability.
- The instrument does not receive during a playback or a recording.
- The checksum is verified after a read and computed before a write; a block that is stored without
  check can carry a wrong checksum.
