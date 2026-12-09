#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("LFOs", l: "chap-lfos")

The Summit has 4 LFOs. LFO 1 and LFO 2 share a 14-byte structure. LFO 3 and LFO 4 have a shorter set of fields: waveform,
rate, sync rate, phase, slew and fade time.

== LFO 1 and LFO 2

LFO 1 starts at `0xA9` and LFO 2 at `0xB7`. Each block is 14 bytes. The table gives each field at its offset relative to
the start of a block.

#figure(
  ptable(
    columns: (auto, auto, 1fr, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Range and meaning*]),
    [`00`], [1], [Range], [`00` Low, `01` High, `02` Sync],
    [`01`], [2], [Rate], [8-bit value; `40 00` is 128],
    [`03`], [1], [Sync rate], [`00` to `22`; see @sec-lfo-sync],
    [`04`], [1], [Waveform], [`00` Triangle, `01` Saw, `02` Square, `03` Sample and hold],
    [`05`], [1], [Phase], [`00` Free; `01` to `78` in 3° steps],
    [`06`], [1], [Slew], [`00` to `7F`],
    [`07`], [1], [Fade time], [`00` to `7F`],
    [`08`], [1], [Fade in/out], [`00` to `03`],
    [`09`], [1], [Fade sync], [`00` off, `01` on],
    [`0A`], [1], [Mono trigger], [`00` Legato, `01` Re-Trig],
    [`0B`], [1], [Repeats], [`00` off, `01` to `7F` single repeats],
    [`0C`], [1], [Common], [`00` off, `01` on; the LFO is common to all voices],
    [`0D`], [1], [Unknown], [Unknown],
  ),
  caption: [LFO 1 and LFO 2],
)

The range selects the frequency band of the LFO. In *Low* and *High*, the rate field sets the frequency. In *Sync*, the
LFO follows the clock and the sync rate field selects the musical division.

The phase field sets the starting point of the waveform. `00` leaves the phase free; the values `01` to `78` are
multiples of 3 degrees, from 3° to 360°.

The fade fields shape the arrival of the LFO: the fade time is the duration, the in/out field selects the direction
and the fade sync field aligns the fade with the clock. The mono trigger field selects the legato or retrigger
behaviour. The repeats field stops the LFO after a number of cycles; `00` leaves it running.

== LFO 3 and LFO 4

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Offset*], [*Size*], [*Field*], [*Init*], [*Range and meaning*]),
    [`0x15A`], [1], [LFO 3 waveform], [`00`], [`00` Triangle, `01` Saw, `02` Square, `03` Sample and hold],
    [`0x15B`], [1], [LFO 3 rate], [`40`], [`00` to `7F`; 1 byte, unlike LFO 1 and 2],
    [`0x15C`], [1], [LFO 3 sync rate], [`10`], [`00` to `22`; see @sec-lfo-sync],
    [`0x15D`], [1], [LFO 4 waveform], [`00`], [`00` Triangle, `01` Saw, `02` Square, `03` Sample and hold],
    [`0x15E`], [1], [LFO 4 rate], [`40`], [`00` to `7F`; 1 byte, unlike LFO 1 and 2],
    [`0x15F`], [1], [LFO 4 sync rate], [`10`], [`00` to `22`; see @sec-lfo-sync],
    [`0x172`], [1], [LFO 3/4 select], [`00`], [`00` LFO 3, `01` LFO 4; selects the LFO edited by the panel knob],
    [`0x173`], [1], [LFO 3 sync], [`00`], [`00` off, `01` on],
    [`0x174`], [1], [LFO 4 sync], [`00`], [`00` off, `01` on],
    [`0x180`], [1], [LFO 3 phase], [`00`], [`00` Free; `01` to `78` in 3° steps],
    [`0x181`], [1], [LFO 3 slew], [`00`], [`00` to `7F`],
    [`0x182`], [1], [LFO 3 fade time], [`00`], [`00` to `7F`],
    [`0x183`], [1], [LFO 4 phase], [`00`], [`00` Free; `01` to `78` in 3° steps],
    [`0x184`], [1], [LFO 4 slew], [`00`], [`00` to `7F`],
    [`0x185`], [1], [LFO 4 fade time], [`00`], [`00` to `7F`],
  ),
  caption: [LFO 3 and LFO 4],
)

The 2 LFOs keep the waveform and rate of LFO 1 and 2 in 1 byte each: the rate is a single 7-bit value, while LFO 1 and 2
use the 2-byte 8-bit encoding. The sync bit at `0x173` or `0x174` decides whether the LFO follows the clock.

The phase, slew and fade time of LFO 3 and 4 are firmware 2.0 fields. The select field at `0x172` names the LFO that the
panel knob edits; both LFOs keep running.

== The clock divisions

The sync rate values are shared by the LFOs, the arpeggiator and the delay. Each use has its own list: the LFO
division list starts at 64 beats, the arpeggiator list starts at 8 beats and the delay list starts at 4 beats.
@sec-arp-sync, @sec-lfo-sync and @sec-delay-sync give the 3 tables. A tool that copies a sync rate from one parameter
to another must use the table of the destination parameter.

The modulation matrix can reach the rate of the 4 LFOs. The destinations *Lfo1Rate*, *Lfo2Rate*, *Lfo3Rate* and
*Lfo4Rate* are listed in #cref(<chap-enumerations>).
