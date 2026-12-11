#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Command messages", l: "chap-commands")

A command message has the type `00` in its header. Its first logical data byte is the *command*, and the bytes
that follow are the payload of that command. The command byte is nibble-ised like every other data byte, so the
type `00` of the header and the command `00` of the body stay distinct fields.

#cmd-figure(
  (bytes(2, fill: l_green)[cmd], bytes(6, fill: l_payload)[payload…]),
  [Structure of a command message],
  15,
  (l_green, [command]),
  (l_payload, [payload of the command]),
) <fig-command-frame>

#kfigure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*Code*], [*Name*], [*Manual name*], [*Answer*]),
    [`00`], [`CMD_BUTTON`], [Virtual Buttons], [—],
    [`01`], [`CMD_PARAM`], [Parameter Change], [—],
    [`02`], [`CMD_EDIT`], [Edit Change Status], [—],
    [`03`], [`CMD_LOADESP`], [ESP Microcode Program Load], [—],
    [`04`], [`CMD_POKE`], [Poke Byte to RAM or Cartridge], [—],
    [`05`], [`CMD_QPROGRAM`], [Single Program Dump Request], [`DMP_PROGRAM` (`02`)],
    [`06`], [`CMD_QPRESET`], [Single Preset Dump Request], [`DMP_PRESET` (`04`)],
    [`07`], [`CMD_QTRACKS`], [Track Parameter Dump Request], [`DMP_TRACKS` (`0B`)],
    [`08`], [`CMD_QALL`], [Dump Everything Request], [`DMP_ALLPROG`, `DMP_ALLPRESET`, `DMP_TRACKS` (`03`, `05`, `0B`)],
    [`09`], [`CMD_QPROGBANK`], [Internal Program Bank Dump Request], [`DMP_ALLPROG` (`03`)],
    [`0A`], [`CMD_QPRESETBANK`], [Internal Preset Bank Dump Request], [`DMP_ALLPRESET` (`05`)],
  ),
  caption: [The commands and their answers],
) <tab-commands>

The names in the *Name* column are the mnemonics of this guide. The manual describes each command in words and
gives no short name; the *Manual name* column keeps that wording.

A command message carries the type `00`. The answer to a dump request is not a command: it is a *dump
message*, whose type is `02` to `06` or `0B`. #cref(<chap-dumps>) gives the 6 dump types, their sizes and the
request that returns each.

A dump message is also a write. The bytes of an answer sent back to the unit load the same data, so the
answer of a request on 1 unit becomes the message that writes it on another unit. This is why the protocol
needs no separate write command for a program, a preset or the tracks.

The unit sends 2 messages on its own: the *`CMD_EDIT`* status and the *`MSG_ERROR`* message. Both carry a type of
their own, and a host reads them as events.

== CMD_BUTTON

The `CMD_BUTTON` command, the manual's *Virtual Buttons*, presses and releases a button of the front panel from the
host. It carries 1 logical byte, the number of the button. A press uses `0` to `95`; a release uses the same
number plus `96`.

#cmd-figure(
  (bytes(2, fill: l_green)[00], bytes(2, fill: l_payload)[button]),
  [Structure of the `CMD_BUTTON` command],
  11,
  (l_green, [command 00]),
  (l_payload, [button number]),
)

Every press must be followed by its release. The manual recommends a delay of 2 to 300 milliseconds between 2
commands, or at least between a press and its release.

Button 12 is the *Presets* button: a press carries `12` and a release `108`.

The command has no answer. A number outside the range produces the error `03`.

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*No.*], [*Button*]),
    [`0`], [unnamed bank 0],
    [`1`], [unnamed bank 1],
    [`2`], [unnamed bank 2],
    [`3`], [unnamed bank 3],
    [`4`], [unnamed bank 4],
    [`5`], [unnamed bank 5],
    [`6`], [unnamed bank 6],
    [`7`], [unnamed bank 7],
    [`8`], [unnamed bank 8],
    [`9`], [unnamed bank 9],
    [`10`], [Cart],
    [`11`], [Sounds],
    [`12`], [Presets],
    [`13`], [Storage],
    [`14`], [Up arrow, INC],
    [`15`], [Down arrow, DEC],
    [`16`], [Soft button 0, top left],
    [`17`], [Soft button 1, top middle],
    [`18`], [Soft button 2, top right],
    [`19`], [Soft button 3, bottom left],
    [`20`], [Soft button 4, bottom middle],
    [`21`], [Soft button 5, bottom right],
    [`22`], [Master],
    [`25`], [MIDI Control],
    [`27`], [Program Control],
    [`28`], [Mod Mixer],
    [`29`], [Wave],
    [`33`], [Pitch],
    [`34`], [Pitch Mod],
    [`35`], [Filters],
    [`37`], [Output],
    [`40`], [LFO],
    [`42`], [Env1],
    [`45`], [Env2],
    [`48`], [Env3],
    [`51`], [Effects (Programming)],
    [`60`], [Select Voice],
    [`61`], [Copy],
    [`62`], [Write],
    [`63`], [Compare],
    [`64`], [Volume],
    [`65`], [Pan],
    [`66`], [Timbre],
    [`67`], [Key Zone],
    [`68`], [Transpose],
    [`69`], [Release],
    [`70`], [Patch Select],
    [`73`], [MIDI (Performance)],
    [`76`], [Effects (Performance)],
    [`80`], [Multi A],
    [`81`], [Multi B],
    [`83`], [Replace Program],
  ),
  caption: [The button numbers],
) <tab-buttons>

The numbers `23`, `24`, `26`, `30` to `32`, `36`, `38`, `39`, `41`, `43`, `44`, `46`, `47`, `49`, `50`, `52`
to `59`, `71`, `72`, `74`, `75`, `77` to `79`, `82` and `84` to `95` name no button in the table of the
manual.

== CMD_PARAM

The `CMD_PARAM` command, the manual's *Parameter Change*, writes 1 parameter of 1 voice. It is the message that an
editor uses for a live edit, and the one the unit answers when its own front panel changes a setting.

#cmd-figure(
  (
    bytes(2, fill: l_green)[01],
    bytes(2, fill: l_payload)[voice],
    bytes(2, fill: l_payload)[page],
    bytes(2, fill: l_payload)[slot],
    bytes(2, fill: l_payload)[vhi],
    bytes(2, fill: l_payload)[vlo],
  ),
  [Structure of the `CMD_PARAM` command],
  19,
  (l_green, [command 01]),
  (l_payload, [voice, page, slot and the 2 logical bytes of the value]),
)

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Field*], [*Range*], [*Role*]),
    [voice], [`0` to `5`], [The voice inside the program],
    [page], [`0` to `38`], [The page of the parameter map],
    [slot], [`0` to `5`], [The slot inside the page],
    [value], [16 bits], [`vhi × 256 + vlo`, big-endian],
  ),
  caption: [The `CMD_PARAM` payload],
) <tab-param-payload>

The `vhi` and `vlo` fields are each 2 MIDI bytes. The value is 1 16-bit integer, big-endian: `vhi` holds bits
15 to 8 and `vlo` bits 7 to 0. The first byte of each field is the high nibble, the second the low nibble.

#figure(
  frame(
    bytefield(
      bpr: 32,
      bitheader(marker: false, angle: 0deg, numbers: none, 0, [00], 8, [01], 16, [02], 24, [03]),
      bytes(1, fill: l_payload)[01],
      bytes(1, fill: l_payload)[02],
      bytes(1, fill: l_payload)[03],
      bytes(1, fill: l_payload)[04],
    ),
    (l_payload, [vhi high nibble · vhi low nibble · vlo high nibble · vlo low nibble]),
  ),
  caption: [The 4 wire bytes of the value],
) <fig-param-value>

A value of `0x1234` gives `vhi = 0x12` and `vlo = 0x34`; the figure shows the 4 wire bytes. A negative value is
written in two's complement on 16 bits before the split. The command doubles each of its 6 logical bytes, so
the message is 19 bytes: 6 header bytes, 12 data bytes and `F7`.

A successful write has no answer. An unknown voice, page or slot produces the error `01`; a value outside the
range produces the error `02`.

The manual gives the page range `0` to `31`. The unit also accepts page `38`, which carries the status of the 6
voices. Pages `29` to `31` hold the effect parameters.

A parameter must exist for the current voice. The waveform pages `7` to `10` and the effect pages `29` to `31`
follow their own addressing rules, given in #cref(<chap-parameters>).

The cutoff of filter 1 is page `13`, slot `1`; the voice is `0`.

== CMD_EDIT

The `CMD_EDIT` message, the manual's *Edit Change Status*, is emitted by the VFX alone. It carries no payload:

#cmd-figure(
  (bytes(2, fill: l_green)[02],),
  [Structure of the `CMD_EDIT` message],
  9,
  (l_green, [command 02]),
)

The unit sends it when a front-panel edit changes more than 1 parameter. The message always follows at least 1
`CMD_PARAM`, and a host that receives it re-requests the full program to resynchronise its comparison
buffer. The unit ignores the message when a host sends it.

== CMD_LOADESP

The `CMD_LOADESP` command, the manual's *ESP Microcode Program Load*, is reserved for a future load of the effects
microprogram. The command is not implemented, and no valid payload is defined for it.

#cmd-figure(
  (bytes(2, fill: l_green)[03], bytes(2, fill: l_payload)[reserved…]),
  [Structure of the `CMD_LOADESP` command],
  11,
  (l_green, [command 03]),
  (l_payload, [reserved payload]),
)

== CMD_POKE

The `CMD_POKE` command, the manual's *Poke Byte to RAM or Cartridge*, writes 1 byte at a 32-bit address:

#cmd-figure(
  (
    bytes(2, fill: l_green)[04],
    bytes(8, fill: l_payload)[a3 a2 a1 a0],
    bytes(2, fill: l_payload)[data],
  ),
  [Structure of the `CMD_POKE` command],
  19,
  (l_green, [command 04]),
  (l_payload, [address, 4 bytes, then data]),
)

The address is big-endian, most significant byte first. The command has no answer on success; a failed write
produces the error `00` (NAK).

The documented example writes `0x00` to `0x002E0000`.

#caveat[
  *This command writes the machine memory directly.* The address reaches the RAM or the cartridge, and an
  invalid address can corrupt the memory or block the instrument. The manual marks the command *use at your own
  risk*, and this guide keeps that warning.
]

== MSG_ERROR

An `MSG_ERROR` message has the type `01`. The VFX sends it when a command cannot be processed, and ignores the
`MSG_ERROR` messages that it receives.

#msg-figure(
  [01],
  (bytes(2, fill: l_payload)[code],),
  [Structure of an `MSG_ERROR` message],
  9,
  (l_payload, [error code]),
)

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Code*], [*Name*], [*Meaning*]),
    [`00`], [`NAK`], [Command not processed: receiver busy, or message not understood],
    [`01`], [`INVALID PARAMETER NUMBER`], [Invalid voice, page or slot in the previous `CMD_PARAM`],
    [`02`], [`INVALID PARAMETER VALUE`], [Value outside the range in the previous `CMD_PARAM`],
    [`03`], [`INVALID BUTTON NUMBER`], [Unknown button number in the previous `CMD_BUTTON`],
  ),
  caption: [The error codes],
) <tab-error-codes>

An invalid parameter number produces the code `01`.
