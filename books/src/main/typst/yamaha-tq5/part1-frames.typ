#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

The TQ-5 exchanges Yamaha SysEx messages, and they all follow the same shape. The byte after the
manufacturer ID carries the command and the basic channel; a type code or a 10-character name follows,
then the parameters or the data.

#figure(
  frame(
    bytefield(
      bpr: 48,
      byte-ruler(6),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[cn],
      bytes(1, fill: l_green)[…],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_green, [type code or name, then the data]),
    (l_purple, [checksum, present in a bulk only]),
  ),
  caption: [The shape of a SysEx message],
) <fig-shape>

== Commands

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Command*], [`cn`], [*Basic channel*], [*Role*]),
    [`CMD_BULK`], [`0n`], [`n` = 0-15], [Carry a block, as a write or as an answer],
    [`CMD_PARAM`], [`1n`], [`n` = 0-15], [Change a parameter or emulate a button],
    [`CMD_REQUEST`], [`2n`], [`n` = 0-15], [Ask the instrument for a block],
  ),
  caption: [The 3 commands],
) <tab-commands>

The channel nibble is the receive channel for a request and for a parameter change, and the transmit
channel for a dump. A message whose channel does not match is ignored without an answer.

The family has no model byte and no Device ID: the basic channel is the only address of the instrument,
and a TQ-5 and a YS200 answer the same requests.

== The type codes

A parameter change carries a type code after the command byte. The code is not the group byte of the older
4-operator instruments.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Data*], [*Type*], [*Parameters*], [*Data bytes*]),
    [VOICE, VCED], [`12`], [0-92], [1],
    [VOICE, operators on/off], [`12`], [93], [1],
    [ADDITIONAL VOICE, ACED], [`13`], [0-26], [1],
    [SYSTEM PFM], [`10`], [0-95], [1],
    [MASTER TUNING], [`10`], [123], [2],
    [SWITCH REMOTE], [`24`], [91-127], [1],
    [Special command], [`18`], [90], [1],
  ),
  caption: [The type codes],
) <tab-types>

The type code of the voice is `12`, not `42`: a message written with `42` is ignored by the instrument
without a response. The same rule applies to the ACED block, whose type code is `13`.

The dispatcher writes the voice, the additional voice, the master tuning and the switch parameters.
The effect and the system setup take their own bulk: EFEDS for the effect, the system setup bulk for
the 100 system bytes. A type `10` message reaches the dispatcher and leaves the system settings
unchanged.

== Parameter change

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[ty],
      bytes(1, fill: l_purple)[pp],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [type code]),
    (l_purple, [parameter number and value]),
  ),
  caption: [`CMD_PARAM`],
) <fig-parm>

The message is 7 bytes. For instance, the attack rate of OP4 is parameter 0 of the VCED block: on channel
1, the value 31 is written `F0 43 10 12 00 1F F7`.

The operator on/off switch is parameter 93. Its 4 low bits select OP1 to OP4; it is the only VCED
parameter outside the 93-byte block.

== Master tuning

The master tuning uses the type 10 and the parameter 123. It carries 2 data bytes, the first of which is 0.

#figure(
  frame(
    bytefield(
      bpr: 64,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[10],
      bytes(1, fill: l_purple)[7B],
      bytes(1, fill: l_purple)[00],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [type 10]),
    (l_purple, [parameter 123, high byte 0 and value 0-127]),
  ),
  caption: [Master tuning],
) <fig-tuning>

== Universal bulk

The voice extensions, the effect, the system setup and the sequence travel as universal bulks: a
10-character name identifies the block, and 2 bytes count its content.

#figure(
  frame(
    bytefield(
      bpr: 152,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E],
        120, [0F], 128, [10], 136, [11], 144, [12]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[cc cc],
      bytes(10, fill: l_red)[LM  8976AE],
      bytes(1, fill: l_yellow)[…],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [universal bulk]),
    (l_green, [byte count, 14 bits]),
    (l_red, [10-character name]),
    (l_yellow, [data]),
    (l_purple, [checksum]),
  ),
  caption: [`CMD_BULK` for a universal block],
) <fig-bulk>

The byte count is a 14-bit value. It counts the name and the data. For the ACED block of 23 bytes, the
count is 33, written `00 21`; for the system setup of 100 bytes, 110, written `00 6E`.

#encoding-figure(
  "00000000100001",
  (7, 7),
  caption: [A 14-bit value and its 2 MIDI bytes],
)

== VCED and VMEM

The 2 voice formats of the family carry a format byte instead of a name.

#figure(
  frame(
    bytefield(
      bpr: 72,
      bitheader(marker: false, angle: 0deg, numbers: none, ..range(9).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten()),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[03],
      bytes(2, fill: l_green)[00 5D],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [VCED format]),
    (l_green, [byte count 93]),
    (l_payload, [the 93 voice bytes]),
    (l_purple, [checksum]),
  ),
  caption: [The VCED bulk],
) <fig-vced-bulk>

The VMEM uses the format byte `04` and the fixed byte count `20 00`. The count is a constant of the
format, not the size of the payload: the 32 voices occupy 4096 bytes, and the count field keeps the value
of 8192 in 14 bits. #cref(<chap-vmem>) gives the block.

== The checksum

The checksum covers the data of the block, and the 10-character name when the block has one:

#nonum[
  ```text
  sum      = (sum of the name bytes + data bytes) & 0x7F
  checksum = (-sum) & 0x7F
  ```
]

The `F0`, the manufacturer ID, the command byte, the byte count and the checksum itself are outside the
sum. A received block is valid when `(sum + checksum) & 0x7F` is 0.

For the name `LM  8976AE` with null data, the name sums to `0x3D` modulo 128 and the checksum is
`(0x80 - 0x3D) & 0x7F = 0x43`. For the name `LM  8036S` with 100 null bytes, it is `0x63`.

== Switch remote

The front buttons are emulated with the type `24` and a parameter number from 91 to 127. The value
`00` releases the button, `7F` presses it.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[24],
      bytes(1, fill: l_purple)[pp],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [switch remote]),
    (l_purple, [switch 91-127, released 00 or pressed 7F]),
  ),
  caption: [Switch remote],
) <fig-switch>

The parameter is the switch number plus 91. The 10 buttons enter a 0-based voice index, like a
program change. #cref(<chap-system>) lists the switches.

The remote switch is received on any receive channel. It is ignored while the sequencer mode is active.

== The all-notes-off command

The type `18` carries a special command rather than a parameter. With the parameter `5A` and the value
`00`, it resets the voice allocator and silences the voices.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[18],
      bytes(1, fill: l_purple)[5A],
      bytes(1, fill: l_purple)[00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [special command]),
    (l_purple, [command 90, data 0]),
  ),
  caption: [All notes off],
) <fig-allnotes>

Any other parameter or any other value is ignored without a response. The command also suspends the
running-status handling of the MIDI input until the next control change.

== Channel messages

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Message*], [*Status*], [*Behaviour*]),
    [Note off], [`8n`], [Velocity 0 also stops the note],
    [Note on], [`9n`], [Velocity 1-127],
    [Poly after touch], [`An`], [Received],
    [Control change], [`Bn`], [CC1 modulation, CC2 breath, CC7 volume, CC64 sustain, CC96 and CC97 data entry],
    [Program change], [`Cn`], [0-99],
    [Channel after touch], [`Dn`], [Received],
    [Pitch bend], [`En`], [7 bits, 0 to 12 semitones],
    [All notes off], [`Bn 7B 00`], [Recognised in Single mode],
    [Clock and transport], [`F8`, `FA`, `FB`, `FC`], [Sequencer],
    [Active sensing], [`FE`], [Timeout of about 300 ms],
  ),
  caption: [The channel messages],
) <tab-channels>

Active sensing clears the receive buffer and cuts the voices after about 300 ms of silence.
