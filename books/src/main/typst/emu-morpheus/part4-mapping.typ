#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The waveform correspondence", l: "chap-mapping")

The 2 waveform ROMs are different sets. The Morpheus holds its own choirs, pads, Moog-style basses and drum kits; the
UltraProteus holds the Proteus 1, 2 and 3 sets, the Proformance piano and its own waveforms. The only large common
ground is the family of *synthetic waveforms*, which the 2 machines carry under the same names.

A conversion therefore needs a table, not a formula. This chapter gives the table used for the 242 waveforms of the
Morpheus and the rule behind each pair.

== How the table was built

The 2 lists come from the `QWLIST` request of each machine (#cref(<chap-waves>)), so the names are the firmware names
and the indices are the real ones. Each of the 242 Morpheus waveforms is then matched in 3 passes:

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Rule*], [*Pairs*], [*Criterion*]),
    [Same name], [`78`], [The 2 names are identical after normalisation of the case, the spaces and the punctuation],
    [Alias], [`12`], [The 2 names differ by an abbreviation or a spelling, such as `Metlphone` and `Metalphone`],
    [Family], [`152`], [No name match: the closest waveform of the same family is chosen],
  ),
  caption: [The 3 rules of the correspondence],
) <tab-mapping-rules>

90 of the 242 waveforms keep a name on the UltraProteus, and 152 are replaced by a waveform of the same family. The *Used*
column of the table gives the number of factory presets that use the waveform. 61 waveforms carry no count: they are mapped
for completeness, with *Used* at `–`. The factory ROM bank of the Morpheus adds 8 waveforms that the other 5 sources
never use, all of them covered by the table.

The result is *242 pairs*, 1 for every Morpheus waveform. A preset that uses a waveform the table does not need is still
covered: an index that the ROM does not contain would leave the layer silent.

== The shared synthetic waveforms

The synthetic family is the part of the 2 ROMs that matches exactly. The waveform is generated from a definition
rather than sampled, so the same name designates the same waveform on both machines, with a different index:

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto, auto),
    head([*Morpheus*], [*No*], [*Index*], [*UltraProteus index*], [*Name*]),
    [Sawtooth], [`49`], [`0x731`], [`0x98B`], [Sawtooth],
    [Square], [`50`], [`0x732`], [`0x98A`], [Square],
    [Triangle], [`60`], [`0x73C`], [`0x98C`], [Triangle],
    [Oct 1 Sine], [`61`], [`0x73D`], [`0x9B3`], [Oct 1 Sine],
    [Oct 2 All to Oct 7 All], [`62` to `67`], [`0x73E` to `0x743`], [`0x9B4` to `0x9B9`], [Oct 2 All to Oct 7 All],
    [Oct 2 Odd to Oct 7 Odd], [`68` to `73`], [`0x744` to `0x749`], [`0x9BA` to `0x9BF`], [Oct 2 Odd to Oct 7 Odd],
    [Oct 2 Even to Oct 7 Even], [`74` to `79`], [`0x74A` to `0x74F`], [`0x9C0` to `0x9C5`], [Oct 2 Even to Oct 7 Even],
    [Low Odds, Low Evens, FourOctaves], [`80` to `82`], [`0x750` to `0x752`], [`0x9C6` to `0x9C8`], [Same names],
    [Synth Cyc 1 to 4], [`91` to `94`], [`0x75B` to `0x75E`], [`0x9C9` to `0x9CC`], [Synth Cyc 1 to 4],
    [Bite Cyc, Buzzy Cyc 1], [`97`, `98`], [`0x761`, `0x762`], [`0x9CF`, `0x9D0`], [Bite Cyc, Buzzy Cyc],
    [Metlphone 1 to 4], [`99` to `102`], [`0x763` to `0x766`], [`0x9D1` to `0x9D4`], [Metlphone 1 to 4],
    [Wind Cyc 1 to 4], [`108` to `111`], [`0x76C` to `0x76F`], [`0x9D8` to `0x9DB`], [Wind Cyc 1 to 4],
    [Organ Cyc 1, 2], [`112`, `113`], [`0x770`, `0x771`], [`0x9DC`, `0x9DD`], [Organ Cyc 1, 2],
    [Vio Essence, Buzzoon, Brassy Wave], [`114` to `116`], [`0x772` to `0x774`], [`0x9DE` to `0x9E0`], [Same names],
    [Reedy Buzz, Growl Wave, HarpsiWave], [`121` to `123`], [`0x779` to `0x77B`], [`0x9E1` to `0x9E3`], [Same names],
    [Fuzzy Gruzz, Power 5ths], [`124`, `125`], [`0x77C`, `0x77D`], [`0x9E4`, `0x9E5`], [Same names],
    [Ice Bell, Bronze Age, Iron Plate], [`156` to `158`], [`0x79C` to `0x79E`], [`0x9EA` to `0x9EC`], [Same names],
    [Aluminum, Lead Beam, SteelXtract], [`159` to `161`], [`0x79F` to `0x7A1`], [`0x9ED` to `0x9EF`], [Same names],
    [WinterGlass, Swirly], [`162`, `166`], [`0x7A2`, `0x7A6`], [`0x9F0`, `0x9F5`], [Same names],
  ),
  caption: [The synthetic waveforms shared by the 2 ROMs],
) <tab-shared-waves>

The 2 ROMs hold the same synthetic waveforms, which is why the pairs are exact while the sampled instruments are
only similar.

== The table

The tint of a row gives the quality of the pair: the strongest tint marks a wave that keeps its name, the lightest
a family substitution.

#include "part4-mapping-table.typ"

#caveat[
  *Percussions used as oscillators.* 65 factory presets loop a percussion waveform and tune it to make a lead or a
  pad. The UltraProteus holds those waveforms as one-shot samples, sometimes mapped across the keyboard, so the loop
  changes the sound a lot and some layers fall silent. `Kick A` (`0x95B`) is silent on the UltraProteus: the table
  sends `Kick909` and `Power Kick` to `Kick B` (`0x95C`). Those presets need a listening check, one by one.
]

The *Match* column tells how faithful a pair is. *Same name* and *Alias* keep the waveform or the instrument;
*Family* keeps the role of the sound, not its sample. A converted preset with a *Family* pair plays the
programming of the original on a different timbre, which is the expected result of moving a preset between 2
different ROMs.
