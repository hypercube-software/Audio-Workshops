#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Filters, pan and envelopes", l: "chap-filter-envelopes")

The MiniNova has 2 filters with a routing box, a pan section and 6 envelopes. The filter section occupies block offsets `0x49` to `0x5B`, the pan controls follow at `0x5C` to `0x5F`, and the 6 envelopes occupy `0x63` to `0xB9`.

== Filter routing and the 2 filters

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x49`], [`0x56`], [1], [Filter Routing], [0], [0 to 5],
    [`0x4A`], [`0x57`], [1], [Filter Balance], [-64], [-64 to 63],
    [`0x4B`], [`0x58`], [1], [Filter links], [0], [0 to 1 each],
    [`0x4C`], [`0x59`], [1], [Drive], [0], [0 to 127],
    [`0x4D`], [`0x5A`], [1], [Drive Type], [0], [0 to 6],
    [`0x4E`], [`0x5B`], [1], [Type], [0], [0 to 13],
    [`0x4F`], [`0x5C`], [1], [Frequency], [0], [0 to 127],
    [`0x50`], [`0x5D`], [1], [Track], [0], [0 to 127],
    [`0x51`], [`0x5E`], [1], [Resonance], [0], [0 to 127],
    [`0x52`], [`0x5F`], [1], [Q Normalize], [0], [0 to 127],
    [`0x53`], [`0x60`], [1], [Env2 To Freq], [-64], [-64 to 63],
    [`0x54`], [`0x61`], [1], [Filter2 Distortion Amount], [0], [0 to 127],
    [`0x55`], [`0x62`], [1], [Filter2 Distortion Type], [0], [0 to 6],
    [`0x56`], [`0x63`], [1], [Filter2 Type], [0], [0 to 13],
    [`0x57`], [`0x64`], [1], [Filter2 Frequency], [0], [0 to 127],
    [`0x58`], [`0x65`], [1], [Filter2 Keytrack], [0], [0 to 127],
    [`0x59`], [`0x66`], [1], [Filter2 Resonance], [0], [0 to 127],
    [`0x5A`], [`0x67`], [1], [Filter2 Q-normalize], [0], [0 to 127],
    [`0x5B`], [`0x68`], [1], [Filter2 Env Amount], [-64], [-64 to 63],
  ),
  caption: [The filter routing and the 2 filters],
)

The *Filter Routing* field selects the topology: `0` Bypass, `1` Single, `2` Series, `3` Parallel 1, `4` Parallel 2, `5` Drum.

The *Filter FreqLink* and *Filter ResLink* bits share the byte at block `0x4B` (@fig-filter-link). A clear bit keeps the 2 filters independent; a set bit links the control.

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(6, fill: l_gray)[—],
      bits(1, fill: l_orange)[Res],
      bits(1, fill: l_blue)[Freq],
    ),
    (l_gray, [unused]),
    (l_orange, [Filter ResLink]),
    (l_blue, [Filter FreqLink]),
  ),
  caption: [The Filter link byte],
) <fig-filter-link>

The 14 filter types are listed in @sec-filter-types; the 7 distortion types in @sec-drive-types.

== Pan

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    [`0x5C`], [`0x69`], [1], [Pan Position], [-64], [-64 to 63],
    [`0x5D`], [`0x6A`], [1], [Pan Rate], [0], [0 to 127],
    [`0x5E`], [`0x6B`], [1], [Pan Sync], [0], [0 to 35],
    [`0x5F`], [`0x6C`], [1], [Pan Mod Depth], [0], [0 to 127],
  ),
  caption: [The pan controls],
)

*Pan Sync* selects a time from the sync table of @sec-sync-values.

== The 6 envelopes

The MiniNova has 6 envelopes:

- *Envelope 1* is the amplitude envelope.
- *Envelope 2* is the filter envelope.
- *Envelopes 3 to 6* are auxiliary envelopes.

*Beware:*

- *Envelopes 1 and 2* start with a *Velocity* field.
- *Envelopes 3 to 6* start with a *Delay* field.

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(2, fill: l_gray)[—],
      bits(1, fill: l_green)[T6],
      bits(1, fill: l_green)[T5],
      bits(1, fill: l_green)[T4],
      bits(1, fill: l_green)[T3],
      bits(1, fill: l_green)[T2],
      bits(1, fill: l_green)[T1],
    ),
    (l_gray, [unused]),
    (l_green, [Trigger of Envelopes 1 to 6: 0 Single (Legato), 1 Multi (Re-Trigger)]),
  ),
  caption: [The Envelope trigger byte],
) <fig-env-trigger>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto, 1.4fr),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*], [*Notes*]),
    [`0x63`], [`0x70`], [1], [Envelope triggers], [0], [0 to 1 each], [],
    [`0x64`], [`0x71`], [1], [Envelope Track Note], [0], [0 to 127], [],
    ..unmapped-row("0x65", "0x72", 1, description: []),
    ..envelope-row(1, "0x66", "0x73", [Envelope 1 Velocity], -64, [-64 to 63]),
    ..envelope-row(1, "0x67", "0x74", [Envelope 1 Attack], 0, [0 to 127]),
    ..envelope-row(1, "0x68", "0x75", [Envelope 1 Decay], 0, [0 to 127]),
    ..envelope-row(1, "0x69", "0x76", [Envelope 1 Sustain], 0, [0 to 127]),
    ..envelope-row(1, "0x6A", "0x77", [Envelope 1 Release], 0, [0 to 127]),
    ..envelope-row(1, "0x6B", "0x78", [Envelope 1 Sustain Rate], -64, [-64 to 63]),
    ..envelope-row(1, "0x6C", "0x79", [Envelope 1 Sustain Time], 0, [0 to 127]),
    ..envelope-row(1, "0x6D", "0x7A", [Envelope 1 AD Repeats], 0, [0 to 127]),
    ..envelope-row(1, "0x6E", "0x7B", [Envelope 1 Attack Track], -64, [-64 to 63]),
    ..envelope-row(1, "0x6F", "0x7C", [Envelope 1 Decay Track], -64, [-64 to 63]),
    ..envelope-row(1, "0x70", "0x7D", [Envelope 1 Level Track], -64, [-64 to 63]),
    ..envelope-row(1, "0x71", "0x7E", [Envelope 1 Attack Slope], 0, [0 to 127]),
    ..envelope-row(1, "0x72", "0x7F", [Envelope 1 Decay Slope], 0, [0 to 127]),
    ..envelope-row(1, "0x73", "0x80", [Envelope 1 Anim Trigger], 0, [0 to 8], description: [#list([`0` Off], [`1` to `8` Animate 1 to 8 Re-Trigger])]),
    ..envelope-row(2, "0x74", "0x81", [Envelope 2 Velocity], -64, [-64 to 63]),
    ..envelope-row(2, "0x75", "0x82", [Envelope 2 Attack], 0, [0 to 127]),
    ..envelope-row(2, "0x76", "0x83", [Envelope 2 Decay], 0, [0 to 127]),
    ..envelope-row(2, "0x77", "0x84", [Envelope 2 Sustain], 0, [0 to 127]),
    ..envelope-row(2, "0x78", "0x85", [Envelope 2 Release], 0, [0 to 127]),
    ..envelope-row(2, "0x79", "0x86", [Envelope 2 Sustain Rate], -64, [-64 to 63]),
    ..envelope-row(2, "0x7A", "0x87", [Envelope 2 Sustain Time], 0, [0 to 127]),
    ..envelope-row(2, "0x7B", "0x88", [Envelope 2 AD Repeats], 0, [0 to 127]),
    ..envelope-row(2, "0x7C", "0x89", [Envelope 2 Attack Track], -64, [-64 to 63]),
    ..envelope-row(2, "0x7D", "0x8A", [Envelope 2 Decay Track], -64, [-64 to 63]),
    ..envelope-row(2, "0x7E", "0x8B", [Envelope 2 Level Track], -64, [-64 to 63]),
    ..envelope-row(2, "0x7F", "0x8C", [Envelope 2 Attack Slope], 0, [0 to 127]),
    ..envelope-row(2, "0x80", "0x8D", [Envelope 2 Decay Slope], 0, [0 to 127]),
    ..envelope-row(2, "0x81", "0x8E", [Envelope 2 Anim Trigger], 0, [0 to 24], description: [#list([`0` Off], [`1` to `8` Animate 1 to 8 Re-Trigger], [`9` to `16` Animate 1 to 8 Trigger], [`17` to `24` Animate 1 to 8 Enable])]),
    ..envelope-row(3, "0x82", "0x8F", [Envelope 3 Delay], 0, [0 to 127]),
    ..envelope-row(3, "0x83", "0x90", [Envelope 3 Attack], 0, [0 to 127]),
    ..envelope-row(3, "0x84", "0x91", [Envelope 3 Decay], 0, [0 to 127]),
    ..envelope-row(3, "0x85", "0x92", [Envelope 3 Sustain], 0, [0 to 127]),
    ..envelope-row(3, "0x86", "0x93", [Envelope 3 Release], 0, [0 to 127]),
    ..envelope-row(3, "0x87", "0x94", [Envelope 3 Sustain Rate], -64, [-64 to 63]),
    ..envelope-row(3, "0x88", "0x95", [Envelope 3 Sustain Time], 0, [0 to 127]),
    ..envelope-row(3, "0x89", "0x96", [Envelope 3 AD Repeats], 0, [0 to 127]),
    ..envelope-row(3, "0x8A", "0x97", [Envelope 3 Attack Track], -64, [-64 to 63]),
    ..envelope-row(3, "0x8B", "0x98", [Envelope 3 Decay Track], -64, [-64 to 63]),
    ..envelope-row(3, "0x8C", "0x99", [Envelope 3 Level Track], -64, [-64 to 63]),
    ..envelope-row(3, "0x8D", "0x9A", [Envelope 3 Attack Slope], 0, [0 to 127]),
    ..envelope-row(3, "0x8E", "0x9B", [Envelope 3 Decay Slope], 0, [0 to 127]),
    ..envelope-row(3, "0x8F", "0x9C", [Envelope 3 Anim Trigger], 0, [0 to 24], description: [#list([`0` Off], [`1` to `8` Animate 1 to 8 Re-Trigger], [`9` to `16` Animate 1 to 8 Trigger], [`17` to `24` Animate 1 to 8 Enable])]),
    ..envelope-row(4, "0x90", "0x9D", [Envelope 4 Delay], 0, [0 to 127]),
    ..envelope-row(4, "0x91", "0x9E", [Envelope 4 Attack], 0, [0 to 127]),
    ..envelope-row(4, "0x92", "0x9F", [Envelope 4 Decay], 0, [0 to 127]),
    ..envelope-row(4, "0x93", "0xA0", [Envelope 4 Sustain], 0, [0 to 127]),
    ..envelope-row(4, "0x94", "0xA1", [Envelope 4 Release], 0, [0 to 127]),
    ..envelope-row(4, "0x95", "0xA2", [Envelope 4 Sustain Rate], -64, [-64 to 63]),
    ..envelope-row(4, "0x96", "0xA3", [Envelope 4 Sustain Time], 0, [0 to 127]),
    ..envelope-row(4, "0x97", "0xA4", [Envelope 4 AD Repeats], 0, [0 to 127]),
    ..envelope-row(4, "0x98", "0xA5", [Envelope 4 Attack Track], -64, [-64 to 63]),
    ..envelope-row(4, "0x99", "0xA6", [Envelope 4 Decay Track], -64, [-64 to 63]),
    ..envelope-row(4, "0x9A", "0xA7", [Envelope 4 Level Track], -64, [-64 to 63]),
    ..envelope-row(4, "0x9B", "0xA8", [Envelope 4 Attack Slope], 0, [0 to 127]),
    ..envelope-row(4, "0x9C", "0xA9", [Envelope 4 Decay Slope], 0, [0 to 127]),
    ..envelope-row(4, "0x9D", "0xAA", [Envelope 4 Anim Trigger], 0, [0 to 24], description: [#list([`0` Off], [`1` to `8` Animate 1 to 8 Re-Trigger], [`9` to `16` Animate 1 to 8 Trigger], [`17` to `24` Animate 1 to 8 Enable])]),
    ..envelope-row(5, "0x9E", "0xAB", [Envelope 5 Delay], 0, [0 to 127]),
    ..envelope-row(5, "0x9F", "0xAC", [Envelope 5 Attack], 0, [0 to 127]),
    ..envelope-row(5, "0xA0", "0xAD", [Envelope 5 Decay], 0, [0 to 127]),
    ..envelope-row(5, "0xA1", "0xAE", [Envelope 5 Sustain], 0, [0 to 127]),
    ..envelope-row(5, "0xA2", "0xAF", [Envelope 5 Release], 0, [0 to 127]),
    ..envelope-row(5, "0xA3", "0xB0", [Envelope 5 Sustain Rate], -64, [-64 to 63]),
    ..envelope-row(5, "0xA4", "0xB1", [Envelope 5 Sustain Time], 0, [0 to 127]),
    ..envelope-row(5, "0xA5", "0xB2", [Envelope 5 AD Repeats], 0, [0 to 127]),
    ..envelope-row(5, "0xA6", "0xB3", [Envelope 5 Attack Track], -64, [-64 to 63]),
    ..envelope-row(5, "0xA7", "0xB4", [Envelope 5 Decay Track], -64, [-64 to 63]),
    ..envelope-row(5, "0xA8", "0xB5", [Envelope 5 Level Track], -64, [-64 to 63]),
    ..envelope-row(5, "0xA9", "0xB6", [Envelope 5 Attack Slope], 0, [0 to 127]),
    ..envelope-row(5, "0xAA", "0xB7", [Envelope 5 Decay Slope], 0, [0 to 127]),
    ..envelope-row(5, "0xAB", "0xB8", [Envelope 5 Anim Trigger], 0, [0 to 24], description: [#list([`0` Off], [`1` to `8` Animate 1 to 8 Re-Trigger], [`9` to `16` Animate 1 to 8 Trigger], [`17` to `24` Animate 1 to 8 Enable])]),
    ..envelope-row(6, "0xAC", "0xB9", [Envelope 6 Delay], 0, [0 to 127]),
    ..envelope-row(6, "0xAD", "0xBA", [Envelope 6 Attack], 0, [0 to 127]),
    ..envelope-row(6, "0xAE", "0xBB", [Envelope 6 Decay], 0, [0 to 127]),
    ..envelope-row(6, "0xAF", "0xBC", [Envelope 6 Sustain], 0, [0 to 127]),
    ..envelope-row(6, "0xB0", "0xBD", [Envelope 6 Release], 0, [0 to 127]),
    ..envelope-row(6, "0xB1", "0xBE", [Envelope 6 Sustain Rate], -64, [-64 to 63]),
    ..envelope-row(6, "0xB2", "0xBF", [Envelope 6 Sustain Time], 0, [0 to 127]),
    ..envelope-row(6, "0xB3", "0xC0", [Envelope 6 AD Repeats], 0, [0 to 127]),
    ..envelope-row(6, "0xB4", "0xC1", [Envelope 6 Attack Track], -64, [-64 to 63]),
    ..envelope-row(6, "0xB5", "0xC2", [Envelope 6 Decay Track], -64, [-64 to 63]),
    ..envelope-row(6, "0xB6", "0xC3", [Envelope 6 Level Track], -64, [-64 to 63]),
    ..envelope-row(6, "0xB7", "0xC4", [Envelope 6 Attack Slope], 0, [0 to 127]),
    ..envelope-row(6, "0xB8", "0xC5", [Envelope 6 Decay Slope], 0, [0 to 127]),
    ..envelope-row(6, "0xB9", "0xC6", [Envelope 6 Anim Trigger], 0, [0 to 24], description: [#list([`0` Off], [`1` to `8` Animate 1 to 8 Re-Trigger], [`9` to `16` Animate 1 to 8 Trigger], [`17` to `24` Animate 1 to 8 Enable])]),
  ),
  caption: [The envelope parameters],
)
