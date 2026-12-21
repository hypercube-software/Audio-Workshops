#import "../common/settings.typ": *
#import "lib.typ": *

#part("Performance mode")

#chapter("Performance memory map", l: "chap-perf-map")

A Performance is built from 4 data structures: the *Performance Common* settings, the *Performance
Effects*, the *Performance Controllers* and up to 4 *Performance Layers*. The *CS1x System* block
is global and sits beside them.

The same structures are used at 2 destinations:

- the *Current Performance* is the edit buffer in volatile RAM; it lives from `0x600000` to
  `0x600400`;
- a *User Performance* is stored in battery-backed SRAM; User Performance `pp` lives from `0x70pp00`
  to `0x74pp00`, with `pp` from `00` to `7F`.

A write to a User Performance replaces the stored Performance. The CS1x has no separate edit
buffer for User Performances. The 128 Preset Performances are read-only factory locations in ROM,
selected by Bank Select `3F 40`; the Data List gives no SysEx block address for them.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Structure*], [*Destination*], [*Address*], [*Size*]),
    [CS1x System], [Global], [`50 00 00`], [`18`],
    [Performance Common], [Current Performance], [`60 00 00`], [`2E`],
    [Performance Common], [User Performance pp], [`70 pp 00`], [`2E`],
    [Performance Effects], [Current Performance], [`60 00 30`], [`17`],
    [Performance Effects], [User Performance pp], [`70 pp 30`], [`15`],
    [Performance Controllers], [Current Performance], [`60 00 50`], [`09`],
    [Performance Controllers], [User Performance pp], [`70 pp 50`], [`09`],
    [Performance Layers 1–4], [Current Performance], [`60 0L 00`], [`29`],
    [Performance Layers 1–4], [User Performance pp], [`7l pp 00`], [`29`],
  ),
  caption: [The Performance memory map],
)

The sizes are data sizes; a `DMP_BLOCK` answer is 11 bytes larger. In the Layer addresses, `L` in
`60 0L 00` is the Layer number 1 to 4, and `l` in `7l pp 00` is the high byte `71` to `74` for
Layers 1 to 4.

The 4 structure chapters that follow describe the Common, Effects, Controllers and Layers blocks
once; each block uses its layout at the current and User addresses of the table.
