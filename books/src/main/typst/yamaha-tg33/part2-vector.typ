#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Vector", l: "chap-vector")

The vector is a trajectory of 50 steps, recorded from the joystick. Each step gives a time and a
position on the 2 axes. The voice stores 2 trajectories, LEVEL and DETUNE, with their own speeds.

The trajectory is read back and played by the vector mode: off or Auto, LEVEL, DETUNE. Group `08`
selects the mode, and CC 16 and CC 17 drive the 2 axes.

== Speeds

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*ST*], [*F1*], [*F2*], [*B1*], [*B2*], [*Range*]),
    [`00`], [`00`], [`00`], [`01`], [`7F`], [LEVEL SPEED, 0–15],
    [`03`], [`00`], [`01`], [`01`], [`7F`], [DETUNE SPEED, 0–15],
  ),
  caption: [The vector speeds],
)

The speed scale runs from 160 ms at `0` to 150 ms at `15`; the value `1` gives 10 ms. Both
trajectories use the same scale.

== The 50 steps

A step `i` carries a time interval, an X-axis position and a Y-axis position. The steps are
contiguous in the address space of the group.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, 1fr),
    head([*Parameter*], [*ST*], [*Address*], [*B1*], [*B2*], [*Range*]),
    [LEVEL TIME `i`, 1 to 50], [`02`], [`A = 2 + 3·(i−1)`], [`01`], [`7F`],
      [0–253; `254` Repeat; `255` End],
    [LEVEL X-axis `i`], [`02`], [`A + 1`], [`01`], [`7F`], [0–31 or 0–62],
    [LEVEL Y-axis `i`], [`02`], [`A + 2`], [`01`], [`7F`], [0–31 or 0–62],
    [DETUNE TIME `i`, 1 to 50], [`05`], [`B = 0x98 + 3·(i−1)`], [`01`], [`7F`],
      [0–253; `254` Repeat; `255` End],
    [DETUNE X-axis `i`], [`05`], [`B + 1`], [`01`], [`7F`], [0–31 or 0–62],
    [DETUNE Y-axis `i`], [`05`], [`B + 2`], [`01`], [`7F`], [0–31 or 0–62],
  ),
  caption: [The step parameters of the vector],
)

`A` and `B` are 14-bit addresses, sent as the 2 bytes of the parameter address
(#cref(<chap-frames>)). The last step of LEVEL ends at `A = 0x95` and the last step of DETUNE at
`B = 0x12B`.

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Step*], [*Parameter*], [*Address*], [*Bytes*]),
    [`1`], [LEVEL TIME 1], [`0x0002`], [`00 02`],
    [`43`], [LEVEL TIME 43], [`0x0080`], [`01 00`],
    [`50`], [DETUNE TIME 50], [`0x012B`], [`02 2B`],
  ),
  caption: [3 addresses of the vector],
)

The axes take 0–31 or 0–62 depending on the voice configuration, the 2-element or the 4-element
layout.

== Step 50

Steps 1 to 49 accept a parameter change. The step 50 of both trajectories takes a bulk write: a
parameter change at its address leaves the image of the voice unchanged.

#caveat[
  The step 50 of LEVEL and of DETUNE is reachable through a `BULKDMP` #ident("LM  0012VE") or #ident("LM  0012VC")
  only. A parameter
  change addressed to `LEVEL TIME 50` or `DETUNE TIME 50` leaves the voice unchanged.
]

In the packed stream the steps sit at `0BB + 4·(i−1)` for LEVEL and `183 + 4·(i−1)` for DETUNE. Each
step occupies 4 bytes: the time on 2 bytes, then X and Y on 1 byte each. The step 50 of LEVEL is at
`17F`–`182`, and the step 50 of DETUNE at `247`–`24A`.

== Controllers and mode

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Control*], [*Role*]),
    [CC 16], [Vector control, X axis],
    [CC 17], [Vector control, Y axis],
  ),
  caption: [The 2 vector controllers],
)

The TG-33 sends CC 16 and CC 17 and receives them. In MULTI mode, the vector channel receives the 2
controllers; the system block gives that channel, from `0` to `15`. #cref(<chap-system>) gives its
address.

The vector mode message selects the playback of the recorded trajectory: `0` for off or Auto, `1` for
LEVEL and `2` for DETUNE. The mode shows on the `LEVEL` and `DETUNE` indicators. It leaves the `SY`
block unchanged in the 3 states, so a bulk dump leaves the mode where it stands.
