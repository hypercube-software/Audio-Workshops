// =============================================================================
// GS profile of the Yamaha CS2x for the shared GS chapter common/gs/gs-core.typ.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#let gs-profile-cs2x = (
  instrument-name: "CS2x",
  normal-voice-count: "614",
  mode-name-note: [],
  entry-note: [`CMD_GS_ON` is the Roland GS Reset. The CS2x System parameter Sound Module Mode at `0x500006` with data `00` also selects GS mode.],
  scope-rows: (
    [GS version], [GS v1 / SC-55], [SC-55 voice map and 10 SC-55 drum sets],
    [Parts], [16], [16 MIDI channels in Multi mode],
    [Normal voices], [614], [GS variation banks; the Data List lists 678 rows, including 64 Silence entries in bank 7E],
    [Drum sets], [10], [PC 1 to 128, SC-55 map],
    [`CMD_GS_ON`], [accepted], [Enters GS mode, also selected by the System parameter `0x500006` = `00`],
    [GS RQ1 request], [no answer], [The CS2x sends no DT1 answer],
    [GS parameter blocks], [not documented], [The Data List gives GS Reset, Bank Select and the voice lists],
  ),
  bank-rows: (
    [`00`], [128], [Basic GS bank],
    [`01`], [55], [Variation bank],
    [`02`], [25], [Variation bank],
    [`03`], [15], [Variation bank],
    [`04`], [13], [Variation bank],
    [`05`], [12], [Variation bank],
    [`06`], [7], [Variation bank],
    [`07`], [4], [Variation bank],
    [`08`], [64], [Variation bank],
    [`09`], [19], [Variation bank],
    [`0A`], [6], [Variation bank],
    [`0B`], [2], [Variation bank],
    [`10`], [30], [Variation bank],
    [`11`], [7], [Variation bank],
    [`12`], [4], [Variation bank],
    [`13`], [2], [Variation bank],
    [`18`], [13], [Variation bank],
    [`19`], [4], [Variation bank],
    [`1A`], [1], [Variation bank],
    [`20`], [8], [Variation bank],
    [`21`], [1], [Variation bank],
    [`28`], [2], [Variation bank],
    [`7E`], [128], [Programs 1 to 64; programs 65 to 128 are Silence],
    [`7F`], [128], [Basic GS bank],
  ),
  bank-note: [The names and programs of the banks are in the CS2x Data List. The bank 7E lists 128 rows; programs 65 to 128 print Silence, leaving 614 sounding normal voices. A new Bank Select takes effect at the next Program Change.],
  drum-note: [The note assignments of the 10 kits are in the CS2x Data List. The C/M Kit is the MT-32/CM-64 compatibility set of the SC-55 map.],
  channel-note: [GS mode uses the MIDI channel messages of the CS2x MIDI Implementation Chart. Bank Select MSB carries the GS variation number and Bank Select LSB is fixed to `00`; Program Change selects the normal voice or the drum set. The CC, NRPN and RPN messages of the instrument are listed in the Owner's Manual.],
)
