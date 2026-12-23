#import "../common/settings.typ": *
#import "lib.typ": *

#part("Global settings and system messages")

#chapter("Global settings", l: "chap-settings")

The global settings are a block of 32 bytes at message offset `0x0D` of a 46-byte message. A `GET_SETTINGS` request returns a `SEND_SETTINGS` message with the block; a `SEND_SETTINGS` message writes it back. The block starts with the 2-byte prefix `09 04`, followed by the settings.

The settings are also reachable by NRPN `64:LSB`. The instrument maps 13 NRPN addresses to bytes of the block.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, auto, auto, 1fr),
    head([*Block*], [*Message*], [*NRPN*], [*Parameter*], [*Size*], [*Range*], [*Meaning*]),
    [`0x02`], [`0x0F`], [`64:0`], [Global Protect], [1], [0 to 1], [0 Off, 1 On; gates patch writes],
    [`0x05`], [`0x12`], [`64:4`], [Global MIDI Channel], [1], [0 to 15], [MIDI channel 1 to 16],
    [`0x06`], [`0x13`], [`64:6`], [Global TuningCents], [1], [15 to 114], [-50 to +50 cents, 64 is 0],
    [`0x07`], [`0x14`], [`64:7`], [Global Transpose], [1], [40 to 88], [-24 to +24 semitones, 64 is 0],
    [`0x08`], [`0x15`], [`64:9`], [Global VelocityCurve], [1], [0 to 127], [0 Low, 1 Medium, 2 High, 3 Switch, 4 to 127 fixed velocity],
    [`0x09`], [`0x16`], [`64:11`], [Global ClockSource], [1], [0 to 3], [0 Internal, 1 USB, 2 DIN, 3 Auto],
    [`0x0C`], [`0x19`], [`64:14`], [Global SustainPedal], [1], [0 to 2], [0 Auto, 1 N.Open, 2 N.Closed],
    [`0x0D`], [`0x1A`], [`64:20`], [Global WheelLights], [1], [0 to 1], [0 Off, 1 On],
    [`0x0E`], [`0x1B`], [`64:21`], [Global PotPickup], [1], [0 to 1], [0 Off, 1 On],
    [`0x0F`], [`0x1C`], [`64:22`], [Global StandbyMode], [1], [0 to 2], [0 Off, 1 On, 2 10 min],
    [`0x10`], [`0x1D`], [`64:23`], [Global ArpMIDI], [1], [0 to 1], [0 MIDI to Arp, 1 Arp to MIDI],
    [`0x18`], [`0x25`], [`64:28`], [Audio InputGain], [1], [21 to 97], [21 Off, 22 to 97 = -10 to +65 dB in 1 dB steps],
    [`0x1A`], [`0x27`], [`64:30`], [Audio InputFX], [1], [0 to 127], [],
  ),
  caption: [The global settings],
)

== The captured block

A MiniNova in its factory state answers `GET_SETTINGS` with this 46-byte `SEND_SETTINGS` message:

#figure(
  frame(
    bytefield(
      bpr: 136,
      byte-ruler(17),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[04 00],
      bytes(4, fill: l_orange)[09 04 00 00],
      bytes(2, fill: l_green)[09 04],
      bytes(1, fill: l_payload)[…],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command: code 04, subcode 00]),
    (l_orange, [arguments: a0 = 09, a1 = 04]),
    (l_green, [settings prefix 09 04]),
    (l_payload, [30 bytes omitted]),
  ),
  caption: [The captured SEND_SETTINGS message],
)

The ellipsis field stands for the 30 remaining bytes of the 32-byte settings block. The settings bytes start after the `09 04` prefix at message offset `0x0F`. In the captured block, Protect is 0, the MIDI channel is 0, TuningCents and Transpose are `0x40`, VelocityCurve is 1 (Medium), ClockSource is 0 (Internal), SustainPedal is 0 (Auto), WheelLights is 1 (On), PotPickup is 0 (Off), StandbyMode is 1 (On), ArpMIDI is 0 (MIDI to Arp), InputGain is `0x34` (52) and InputFX is 0.

== Spare bytes and the RAM buffer

The 13 mapped settings do not cover every byte of the 32-byte block. The bytes at block offsets `0x03`, `0x04`, `0x0A`, `0x0B`, `0x11` to `0x17`, `0x19` and `0x1B` to `0x1F` are spare. The instrument keeps a 64-byte RAM settings buffer and saves all 64 bytes to the external SPI flash at offset `0xFF000`; the `SEND_SETTINGS` and `GET_SETTINGS` messages exchange only the first 32 bytes. A tool that edits the block reads it, changes the fields it knows and writes it back unchanged elsewhere.

== Where the other settings live

- The *patch category* and *genre* belong to the patch, at block offsets `0x12` and `0x13`.
- The *patch name* belongs to the patch, at block offset `0x02`.
- The *tempo* belongs to the patch, at block offsets `0x1B2` and `0x1B3` (#cref(<chap-arp>)).
- The *Chorder count and keys* belong to the patch, at block offsets `0x1E6` to `0x1EF`.
- The *panel indicator bit* is controlled by `SET_PANEL`; #cref(<chap-metadata>) describes it.

#cref(<chap-remote>) gives the complete controller list, including the global NRPN `64:LSB` entries.
