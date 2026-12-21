#import "../common/settings.typ": *
#import "lib.typ": *

#part("Performance mode")

#chapter("Performance memory map", l: "chap-perf-map")

A Performance is built from 3 data structures: the *Performance Common* settings (with its separate
FX and CC blocks), and up to 4 *Performance Layers*. The *CS2x System* block is global and sits
beside them.

The same structures are used at 3 destinations:

- the *Current Performance* is the edit buffer the instrument works with; it lives from `0x600000`
  to `0x600400`;
- the *User Performances of Bank 1* are stored in user memory; User Performance `pp` of Bank 1
  lives from `0x70pp00` to `0x74pp00`, with `pp` from `00` to `7F`;
- the *User Performances of Bank 2* are stored in user memory; User Performance `pp` of Bank 2
  lives from `0x78pp00` to `0x7Cpp00`, with `pp` from `00` to `7F`.

A write to a User Performance replaces the stored Performance. The CS2x has no separate edit
buffer for User Performances. The 256 Preset Performances are read-only factory locations selected
by Bank Select `3F 40` (Bank 1) and `3F 42` (Bank 2); the Data List gives no SysEx block address for
them.

#figure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Structure*], [*Destination*], [*Address*], [*Size*]),
    [CS2x System], [Global], [`50 00 00`], [`1A`],
    [Performance Common], [Current Performance], [`60 00 00`], [`34`],
    [Performance Common], [User Performance pp, Bank 1], [`70 pp 00`], [`34`],
    [Performance Common], [User Performance pp, Bank 2], [`78 pp 00`], [`34`],
    [Performance Common FX], [Current Performance], [`60 00 40`], [`17`],
    [Performance Common FX], [User Performance pp, Bank 1], [`70 pp 40`], [`15`],
    [Performance Common FX], [User Performance pp, Bank 2], [`78 pp 40`], [`15`],
    [Performance Common CC], [Current Performance], [`60 00 60`], [`09`],
    [Performance Common CC], [User Performance pp, Bank 1], [`70 pp 60`], [`09`],
    [Performance Common CC], [User Performance pp, Bank 2], [`78 pp 60`], [`09`],
    [Performance Layers 1–4], [Current Performance], [`60 0L 00`], [`2D`],
    [Performance Layers 1–4], [User Performance pp, Bank 1], [`71..74 pp 00`], [`2D`],
    [Performance Layers 1–4], [User Performance pp, Bank 2], [`79..7C pp 00`], [`2D`],
  ),
  caption: [The Performance memory map],
)

The sizes are data sizes; a `DMP_BLOCK` answer is 11 bytes larger. In the Layer addresses, `L` in
`60 0L 00` is the Layer number 1 to 4; in the User addresses, the high bytes `71` to `74` are the
Layers 1 to 4 of Bank 1 and `79` to `7C` the Layers 1 to 4 of Bank 2.

The 4 structure chapters that follow describe the Common, Effects, Common CC and Layers blocks once;
each block uses its layout at the Current, Bank 1 and Bank 2 addresses of the table.
