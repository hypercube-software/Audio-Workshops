// =============================================================================
// GS profile of the Yamaha CS1x for the shared GS chapter common/gs/gs-core.typ.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#let gs-profile-cs1x = (
  instrument-name: "CS1x",
  normal-voice-count: "579",
  mode-name-note: [The Yamaha documentation names it *TG300B*, after the GM-B mode of the Yamaha TG300.],
  entry-note: [`CMD_GS_ON` is the Roland GS Reset of the CS1x special messages.],
  scope-rows: (
    [GS version], [GS v1 / SC-55], [SC-55 voice map and 10 SC-55 drum sets],
    [Parts], [16], [16 MIDI channels in Multi mode],
    [Normal voices], [579], [GS variation banks],
    [Drum sets], [10], [PC 1 to 128, SC-55 map],
    [`CMD_GS_ON`], [accepted], [Enters GS mode],
    [GS RQ1 request], [no answer], [The CS1x sends no DT1 answer],
    [GS parameter blocks], [not documented], [The Data List gives GS Reset, Bank Select and the voice lists],
  ),
  bank-rows: (
    [`00`], [128], [Basic GS bank],
    [`01`], [50], [Variation bank],
    [`02`], [23], [Variation bank],
    [`03`], [15], [Variation bank],
    [`04`], [11], [Variation bank],
    [`05`], [9], [Variation bank],
    [`06`], [7], [Variation bank],
    [`07`], [3], [Variation bank],
    [`08`], [57], [Variation bank],
    [`09`], [17], [Variation bank],
    [`0A`], [5], [Variation bank],
    [`0B`], [2], [Variation bank],
    [`10`], [25], [Variation bank],
    [`11`], [5], [Variation bank],
    [`12`], [3], [Variation bank],
    [`13`], [2], [Variation bank],
    [`18`], [11], [Variation bank],
    [`19`], [2], [Variation bank],
    [`1A`], [1], [Variation bank],
    [`20`], [8], [Variation bank],
    [`21`], [1], [Variation bank],
    [`28`], [2], [Variation bank],
    [`7E`], [64], [Programs 1 to 64; programs 65 to 128 are No Sound],
    [`7F`], [128], [Basic GS bank],
  ),
  bank-note: [The names and programs of the banks are in the CS1x Data List, pages 10 and 11. A new Bank Select takes effect at the next Program Change.],
  drum-note: [The note assignments of the 10 kits are in the CS1x Data List, page 16. The C/M Kit is the MT-32/CM-64 compatibility set of the SC-55 map.],
  channel-note: [GS mode uses the MIDI channel messages of the CS1x MIDI Implementation Chart. Bank Select MSB carries the GS variation number and Bank Select LSB is fixed to `00`; Program Change selects the normal voice or the drum set. The CC, NRPN and RPN messages of the instrument are listed in the Owner's Manual.],
)
