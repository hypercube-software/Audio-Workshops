#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("LFOs", l: "chap-lfos")

The MiniNova has 3 LFOs. Each occupies 9 bytes at block offsets `0xBA`, `0xC3` and `0xCC`. 1 byte of each block is unmapped: `0xBD`, `0xC6` and `0xCF`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0xBA`], [`0xC7`], [1], [Waveform], [0], [0 to 37],
    [`0xBB`], [`0xC8`], [1], [Phase Offset], [0], [0 to 119],
    [`0xBC`], [`0xC9`], [1], [Slew Rate], [0], [0 to 127],
    ..unmapped-row("0xBD", "0xCA", 1),
    [`0xBE`], [`0xCB`], [1], [Delay], [0], [0 to 127],
    [`0xBF`], [`0xCC`], [1], [Delay Sync], [0], [0 to 35],
    [`0xC0`], [`0xCD`], [1], [Rate], [0], [0 to 127],
    [`0xC1`], [`0xCE`], [1], [Rate Sync], [0], [0 to 35],
    [`0xC2`], [`0xCF`], [1], [LFO 1 flags], [0], [0 to 1 each, Fade Mode 0 to 3],
    [`0xC3`], [`0xD0`], [1], [Waveform], [0], [0 to 37],
    [`0xC4`], [`0xD1`], [1], [Phase Offset], [0], [0 to 119],
    [`0xC5`], [`0xD2`], [1], [Slew Rate], [0], [0 to 127],
    ..unmapped-row("0xC6", "0xD3", 1),
    [`0xC7`], [`0xD4`], [1], [Delay], [0], [0 to 127],
    [`0xC8`], [`0xD5`], [1], [Delay Sync], [0], [0 to 35],
    [`0xC9`], [`0xD6`], [1], [Rate], [0], [0 to 127],
    [`0xCA`], [`0xD7`], [1], [Rate Sync], [0], [0 to 35],
    [`0xCB`], [`0xD8`], [1], [LFO 2 flags], [0], [0 to 1 each, Fade Mode 0 to 3],
    [`0xCC`], [`0xD9`], [1], [Waveform], [0], [0 to 37],
    [`0xCD`], [`0xDA`], [1], [Phase Offset], [0], [0 to 119],
    [`0xCE`], [`0xDB`], [1], [Slew Rate], [0], [0 to 127],
    ..unmapped-row("0xCF", "0xDC", 1),
    [`0xD0`], [`0xDD`], [1], [Delay], [0], [0 to 127],
    [`0xD1`], [`0xDE`], [1], [Delay Sync], [0], [0 to 35],
    [`0xD2`], [`0xDF`], [1], [Rate], [0], [0 to 127],
    [`0xD3`], [`0xE0`], [1], [Rate Sync], [0], [0 to 35],
    [`0xD4`], [`0xE1`], [1], [LFO 3 flags], [0], [0 to 1 each, Fade Mode 0 to 3],
  ),
  caption: [The 3 LFOs],
)

An LFO selects a *Waveform* from the 38 shapes of @sec-lfo-waveforms and sets a *Phase Offset* in steps of 3 degrees (`0` to `357` degrees). *Rate Sync* follows the sync table of @sec-sync-values.

The flags byte of @fig-lfo-flags holds 5 fields:

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(2, fill: l_gray)[—],
      bits(2, fill: l_purple)[Fade],
      bits(1, fill: l_orange)[Delay],
      bits(1, fill: l_blue)[Common],
      bits(1, fill: l_green)[Key],
      bits(1, fill: l_red)[OS],
    ),
    (l_gray, [unused]),
    (l_purple, [Fade Mode]),
    (l_orange, [Delay Trigger]),
    (l_blue, [Common Sync]),
    (l_green, [Key Sync]),
    (l_red, [OneShot]),
  ),
  caption: [The LFO flags byte],
) <fig-lfo-flags>

- *OneShot*: `0` Normal, `1` OneShot.
- *KeySync*: `0` FreeRun, `1` KeySync.
- *CommonSync*: `0` Normal, `1` Common.
- *DelayTrigger*: `0` Single, `1` Multi.
- *Fade Mode*: `0` Fade In, `1` Fade Out, `2` Gate In, `3` Gate Out.

The *Delay Sync* and *Rate Sync* fields use the 36-entry sync table of @sec-sync-values.
