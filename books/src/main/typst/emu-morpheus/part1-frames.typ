#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

Every message of the 2 machines begins with the same 4 bytes: the SysEx start, the E-mu manufacturer ID `18`, the
product ID `0C` and the device ID. A fifth byte carries the command, then comes the body of the command, and the
message ends with `F7`.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[18],
      bytes(1, fill: l_gray)[0C],
      bytes(1, fill: l_blue)[dd],
      bytes(1, fill: l_orange)[cc],
      bytes(1, fill: l_payload)[body…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, manufacturer 18, product 0C]),
    (l_blue, [device ID]),
    (l_orange, [command]),
    (l_payload, [body, its size depends on the command]),
  ),
  caption: [Structure of a message],
) <fig-frame>

== The header

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Byte offset*], [*Size*], [*Value*], [*Field*]),
    [`0`], [1], [`F0`], [Start of SysEx],
    [`1`], [1], [`18`], [E-mu Systems manufacturer ID],
    [`2`], [1], [`0C`], [Product ID of the Morpheus and the UltraProteus],
    [`3`], [1], [Device ID], [`00` to `0F`],
    [`4`], [1], [Command], [See the table below],
    [`5`], [n], [Body], [Its size and meaning depend on the command],
    [last], [1], [`F7`], [End of SysEx],
  ),
  caption: [The fields of a message],
)

The 2 machines share the product ID `0C`, which makes them indistinguishable at the header level. The UltraProteus
also accepts messages addressed to the Proteus product ID `04`, so that a preset written for a Proteus 1, 2 or 3 can
reach it. A host that writes for both machines uses `0C`.

== The device ID

The *device ID* is the SysEx address of the unit. It selects which machine answers when several share 1 MIDI
cable. It is a byte of the message, from `00` to `0F`, and it has nothing to do with a MIDI channel: a message can
carry a device ID on any channel, and a channel message never carries one.

The setting lives in the Master menu, at global parameter 274. A request and its answer use the same device ID. A
unit ignores a message addressed to another ID, without an error message. Every example of this guide uses `00`, the
factory setting.

== The commands

The command byte selects the object and the direction. This guide names each command after the operation that it
performs: `Q` marks a query, and the matching answer drops the `Q`. This table is the only place where the code
appears; the rest of this guide names the command.

#kfigure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Name*], [*Code*], [*Answer*], [*Role*]),
    [`QPRESET`], [`00`], [`PRESET`], [Ask for 1 preset, or for a whole bank],
    [`PRESET`], [`01`], [—], [Carry a preset, as an answer or as a write],
    [`QPARAM`], [`02`], [`PARAM`], [Read 1 parameter of the edit buffer],
    [`PARAM`], [`03`], [—], [Carry 1 parameter, as an answer or as a write],
    [`QTUNE`], [`04`], [`TUNE`], [Ask for the user tuning table],
    [`TUNE`], [`05`], [—], [Carry the tuning table],
    [`QPMAP`], [`06`], [`PMAP`], [Ask for 1 of the 4 program maps],
    [`PMAP`], [`07`], [—], [Carry a program map],
    [`QMASTER`], [`08`], [`PARAM`], [Ask for the globals, answered by 2 `PARAM` messages],
    [`QVERSION`], [`0A`], [`VERSION`], [Ask for the OS revision],
    [`VERSION`], [`0B`], [—], [Carry the OS revision],
    [`QCONFIG`], [`0C`], [`CONFIG`], [Ask for the counts: presets, waveforms, filters…],
    [`CONFIG`], [`0D`], [—], [Carry the counts],
    [`QWLIST`], [`0E`], [`WLIST`], [Ask for the waveform list: index and name],
    [`WLIST`], [`0F`], [—], [Carry the waveform list],
    [`QPLIST`], [`12`], [`PLIST`], [Ask for the preset names],
    [`PLIST`], [`13`], [—], [Carry the preset names],
    [`SAVE`], [`22`], [—], [Save the edit buffer to a slot],
    [`QHYPER`], [`44`], [`HYPER`], [Ask for 1 hyperpreset, or for a whole bank],
    [`HYPER`], [`45`], [—], [Carry a hyperpreset],
    [`QMIDIMAP`], [`46`], [`MIDIMAP`], [Ask for 1 midimap, or for a whole bank],
    [`MIDIMAP`], [`47`], [—], [Carry a midimap],
    [`QHLIST`], [`50`], [`HLIST`], [Ask for the hyperpreset names],
    [`HLIST`], [`51`], [—], [Carry the hyperpreset names],
    [`QMLIST`], [`52`], [`MLIST`], [Ask for the midimap names],
    [`MLIST`], [`53`], [—], [Carry the midimap names],
    [`QELIST`], [`54`], [`ELIST`], [Ask for the effect types and their parameters],
    [`ELIST`], [`55`], [—], [Carry the effect types and their parameters],
    [`QFLIST`], [`56`], [`FLIST`], [Ask for the filter list: ID, name, transform],
    [`FLIST`], [`57`], [—], [Carry the filter list],
  ),
  caption: [The commands],
) <tab-commands>

The request and the answer use the same product ID and the same device ID. A request carries its argument right
after the command byte, as 1 or 2 words: the index of a preset, the number of a parameter, the number of a map.

== Reading a message

A message ends at the first `F7` it meets. The unit keeps no depth of nesting: a `F7` received in the middle of a
block closes the message there, and the bytes that follow belong to the next message. A host sends its blocks one
message after another, and each message repeats the 5-byte prefix.

The unit ignores the *real-time bytes* `F8` to `FF` inside a message, except `F7`, so a clock or an active sensing
message may cross a block without changing it. A host that sends a bank with its clock running stays safe.

== Timing

A bank of 128 presets is 128 messages of 566 bytes each. The input buffer of the unit saturates when the messages
arrive too fast: the manual recommends a pause of about *100 ms* between 2 presets. The global parameter 324,
*Sysex Packet Delay*, sets the same pause on the machine side, in units of roughly 600 µs.

The global parameter 325, *Proteus SysEx*, selects the reading of the messages addressed to the Proteus product ID
`04`. Keep it *Off* when the unit shares its cable with another Proteus, so that a stray message is not read as a
preset.
