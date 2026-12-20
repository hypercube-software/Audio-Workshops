// =============================================================================
// Reusable XG additions of XG Specifications v2.00 (2001-04).
//
// Not included by the Yamaha CS1x book. A future book includes this file after
// xg-core.typ and, when the instrument implements them, xg-v132.typ.
// =============================================================================
#import "../settings.typ": *
#import "lib.typ": *

#chapter("XG Additions of v2.00", l: "chap-xg-v200")

The XG Specifications v2.00 (2001-04) expand the standard and describe XG Lite
(XGlite). XGlite excludes Insertion effects and Multi EQ. The v2.00 charts mark XG Standard,
XG Option, XGlite Standard and XGlite Option with `Blank`, `+`, `-` and `O`.

== Bank Select and voices

v2.00 defines Bank Select MSB `01` to `3F` as a model-exclusive area and adds the GM Level-2
banks `78` (GM Level-2 rhythm kit) and `79` (GM Level-2 melody voice). MSB `41` to `77` and `7A`
to `7D` are reserved for extensions.

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*Bank MSB*], [*Category*]),
    [`00`], [XG normal melody voices],
    [`01`–`0F`], [XG for PCM, VA, SG, FM and AN families],
    [`10`–`3F`], [Model-exclusive and user voices],
    [`40`], [XG SFX voices],
    [`41`–`4F`], [XG extension],
    [`50`–`5F`], [XG extension with proxy fallback to banks `60`–`6F`],
    [`60`–`6F`], [Proxies for XG normal voices],
    [`78`], [GM Level-2 rhythm kit],
    [`79`], [GM Level-2 melody voice],
    [`7E`], [XG SFX kit, LSB `00`],
    [`7F`], [XG drum kit, LSB `00`],
  ),
  caption: [The v2.00 Bank Select MSB categories],
)

Voice extension methods use bank numbers `1` to `63` for modified voices and `64` to `127` for
voices built on other waveforms. The expanded melody voice map is Chart 6, and the expanded rhythm
kit map is Chart 7 (with drum setup defaults in Charts 8 and 9).

== Multi Part CBC and offset controls

v2.00 adds the CBC1 and CBC2 controllers and offset levels to the Multi Part extensions:

#figure(
  ptable(
    columns: (auto, auto, 1fr, auto),
    head([*Address*], [*Size*], [*Parameter*], [*Default*]),
    [`02 01 61`], [1], [Variation CBC1 Control Depth], [`40`],
    [`02 01 62`], [1], [Variation CBC2 Control Depth], [`40`],
    [`03 nn 12`], [1], [Insertion Effect CBC1 Control Depth], [`40`],
    [`03 nn 13`], [1], [Insertion Effect CBC2 Control Depth], [`40`],
    [`0A nn 30`–`36`], [7], [CBC1 control number (`12`), pitch, LPF, amplitude and LFO depths],
    [`0A nn 38`–`3E`], [7], [CBC2 control number (`13`), pitch, LPF, amplitude and LFO depths],
    [`0A nn 40`–`45`], [6], [MW, Bend, CAT, PAT, AC1 and AC2 offset level control, −100 to +100%, default `40`],
    [`12 pp 30`], [1], [AD Part CBC1 control number, default `16`],
    [`12 pp 38`], [1], [AD Part CBC2 control number, default `16`],
  ),
  caption: [The v2.00 CBC and offset controls],
)

The exact placement of the Multi Part CBC blocks follows Attached Chart 5 of the v2.00
specification.

== Effects

v2.00 expands the effect map in Charts 1 and 2 and the parameter tables to 21 tables in Chart 3.
The essential families of the early core remain. New optional types, LSB variants and parameter
ranges are:

- Additional Reverb LSB variants: Large Hall, Medium Hall, Hall M, Hall L, Warm Room, Woody Room,
  Room S, Room M, Room L, Rich Plate and GM Plate, under the existing Reverb MSBs.
- Expanded Chorus and Variation families with additional LSB codes and parameter ranges.
- Insertion effects and Multi EQ are optional; XGlite excludes them.
- On new models, an unsupported effect LSB is replaced by `floor(LSB / 32) × 32`; older models may
  use LSB `0`.
- The v2.00 decode tables are Table#1 to Table#21 of Chart 3, extending the 9 tables of the early
  core with wider delay, EQ and effect ranges.

== System and Drum Setup

The v2.00 Attached Chart 5 keeps the XG System block at 7 bytes (`00` to `06`) and does not print
the Drum Part Protect Mode at `00 00 07`. The System Information block remains 16 bytes with a
14-byte Model Name and 2 reserved bytes (`00 00`). The Drum Setup base block remains 16 bytes with
its optional EQ, HPF, velocity and source kit extensions.
