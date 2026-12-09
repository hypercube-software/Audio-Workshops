#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Global settings", l: "chap-globals")

The global settings are the parameters of the unit itself: MIDI channel, master tune, controller numbers, device
ID, packet delay. They are not part of a preset and they travel in their own address range, from 256 to 326.

The `QMASTER` request asks for them. The answer is *2 messages* of `PARAM`: the globals first, then the
parameters of the current midimap. A host that only wants the globals reads the first message and stops at its
`F7`.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Parameter*], [*Range*], [*Role*]),
    [`256`], [`0` to `15`], [Basic MIDI channel],
    [`257`], [`0` to `127`], [Channel volume],
    [`258`], [`-7` to `+7`], [Channel pan, `-8` follows the preset],
    [`259`], [`0` to `MAX`], [Current program],
    [`260`], [`-64` to `+64`], [Master tune],
    [`261`], [`-12` to `+12`], [Master transpose],
    [`262`], [`0` to `12`], [Global bend range],
    [`263`], [`0` to `8`], [Global velocity curve],
    [`264`], [`0` to `3`], [MIDI mode: Omni, Poly, Multi, Mono],
    [`266` to `269`], [`0` to `31`], [Controller number of Control A, B, C and D],
    [`270` to `272`], [`64` to `79`], [Controller number of footswitch 1, 2 and 3],
    [`273`], [`0` to `1`], [MIDI mode change enable],
    [`274`], [`0` to `15`], [SysEx device ID],
    [`320`], [`0` to `MAX`], [Current midimap],
    [`321`], [`0` to `MAX`], [Scratch preset: the slot the edit buffer belongs to],
    [`322`], [`0` to `MAX`], [Scratch stack: the hyperpreset the edit buffer belongs to],
    [`323`], [`0` to `1`], [Auto select],
    [`324`], [`0` to `999`], [Sysex packet delay, in units of about 600 µs],
    [`325`], [`0` to `1`], [Proteus SysEx],
    [`326`], [`0` to `1`], [Compare mode],
  ),
  caption: [The global settings],
) <tab-globals>

== MIDI mode

The 4 modes decide how the unit receives notes:

- *Omni* answers every channel.
- *Poly* plays 1 preset on the basic channel.
- *Multi* plays the 16 channels through the midimap.
- *Mono* plays the basic channel monophonically.

The *MIDI mode change enable* (273) decides whether a controller message may change the mode. When it is off, the
mode changes from the front panel only.

== Controllers

The 4 controls *A* to *D* are the assignable modulation sources of the presets. Their controller numbers are set at
parameters 266 to 269, with defaults `01` to `04`. The 3 footswitches use 270 to 272, with defaults `64` to `66`.
Volume (controller 7) and pan (controller 10) stay active unless one of those numbers is assigned to a control.

A preset routes a control through its patchcords (#cref(<chap-modulation>)), so the same knob reaches a different
destination from one preset to the next.

== Device and communication

- The *device ID* (274) is the address of the unit in a SysEx message. #cref(<chap-frames>) describes its role in
  the header.
- The *packet delay* (324) sets a pause on the machine side, in units of about 600 µs, which protects the input
  buffer of a bank transfer.
- *Proteus SysEx* (325) selects whether the unit reads messages addressed to the Proteus product ID `04`. Keep it off
  when another Proteus shares the cable.
- *Compare mode* (326) decides whether a SysEx write is audible outside the matching edit menu. Keep it off with
  an external editor.

== Reading the globals

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("00", l_blue), ("08", l_orange), ("F7", l_gray)),
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("00", l_blue), ("03", l_orange),
      ("…", l_payload), ("F7", l_gray)),
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("00", l_blue), ("03", l_orange),
      ("…", l_payload), ("F7", l_gray)),
  ),
  labels: ([Request], [Answer, globals], [Answer, midimap]),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command]),
    (l_payload, [4-byte parameter groups]),
  ),
  caption: [Reading the globals and the midimap],
)

Each answer is a run of 4-byte groups: the parameter number on 2 bytes, then its value on 2 bytes. The length is
not fixed: a measured unit answers 21 global parameters (90 bytes) followed by 360 midimap parameters (1 446
bytes).

#caveat[
  The values of a dump reflect the state of the unit that produced it, not the factory state. A restored dump
  therefore carries the device ID, the mode and the control assignments of the previous owner. Check the device
  ID after a restore, or the unit answers to an address the host does not use.
]
