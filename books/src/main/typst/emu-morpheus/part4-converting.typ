#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Converting a bank", l: "chap-converting")

A conversion takes a Morpheus bank, replaces the waveform of each layer, recomputes the checksum and delivers the
result to the UltraProteus. The whole job touches 2 words per preset, so it is fast and easy to check.

== The procedure

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Step*], [*Action*]),
    [`1`], [Back up the RAM of the UltraProteus with the `QPRESET` request, and keep the file],
    [`2`], [Read the source bank: 128 `PRESET` messages of 566 bytes],
    [`3`], [For every preset, read the waveform of words 208 and 243, look up the pair in #cref(<chap-mapping>), write the UltraProteus index],
    [`4`], [Recompute the checksum of the 556 data bytes],
    [`5`], [Deliver the 128 messages, as preset data or through the edit buffer],
    [`6`], [Check the result: message size, checksum, waveform range, and the 2 words that changed],
  ),
  caption: [The 6 steps of a conversion],
)

== Step 1: back up the RAM

The UltraProteus stores 128 RAM presets, 128 hyperpresets and 16 midimaps, and a bulk send replaces them. The
front panel produces an *All RAM* dump that holds all 3 sets, saved as a SysEx file; a host can also read each
object with `QPRESET`, `QHYPER` and `QMIDIMAP`. Without that file, a mistake is permanent for the RAM content.

== Step 2: read the source

A Morpheus bank is a sequence of `PRESET` messages of 566 bytes. The 6 official sources hold 128 presets each:
the 4 ROM cards *Expanded* (9200), *Film Score* (9201), *Dance* (9202) and *Song Writer* (9203), plus the factory
RAM bank and the factory ROM bank. Each message starts with the 8-byte header, and the 12 name words follow:

#message-figure(
  (
    (("F0", l_gray), ("18", l_gray), ("0C", l_gray), ("00", l_blue), ("01", l_orange),
      ("01", l_payload), ("00", l_payload), ("01", l_payload), ("4D", l_purple), ("00", l_purple),
      ("70", l_purple), ("00", l_purple), ("68", l_purple), ("00", l_purple), ("…", l_purple),
      ("F7", l_gray)),
  ),
  legend: (
    (l_gray, [header]), (l_blue, [device ID]), (l_orange, [command]),
    (l_payload, [version and index]), (l_purple, [name, 1 character per word, then the body]),
  ),
  caption: [The first preset of the factory ROM bank],
)

That message is the first preset of the factory ROM bank, `Mph:Morpheus`; the name is `4D 00 70 00 68 00 …`, one
ASCII character per word. A reader takes the index `ll mm` of each message to know its slot.

== Step 3: replace the 2 waveform indices

For every preset, the 2 words of interest are 208 and 243. The table of #cref(<chap-mapping>) gives their
replacement. In the `Mph:Morpheus` preset, both layers use the Morpheus waveform `0x708` (`Orch Str 1`), which maps to
the UltraProteus waveform `0xA04` (`ArcoViolins`). The word `0x708` is `08 0E` on the wire, and `0xA04` is `04 14`:

#kfigure(
  ptable(
    columns: (auto, auto, auto, auto),
    head([*Word*], [*Before*], [*After*], [*Waveform*]),
    [`208`], [`08 0E`], [`04 14`], [`Orch Str 1` becomes `ArcoViolins`],
    [`243`], [`08 0E`], [`04 14`], [Same pair],
  ),
  caption: [The 2 words of the first ROM preset, before and after],
)

Every other word stays identical: the name, the envelopes, the patchcords, the LFOs, the function generators and
the 2 filter IDs.

== Step 4: recompute the checksum

The checksum is the sum of bytes 8 to 564, modulo 128 (#cref(<chap-encodings>)). On `Mph:Morpheus`, the 4 bytes
that change move the sum by `-4`, `+6`, `-4` and `+6`, so the checksum moves from `61` to `65`:

#message-figure(
  (
    (("…", l_payload), ("08", l_purple), ("0E", l_purple), ("…", l_payload), ("08", l_purple),
      ("0E", l_purple), ("…", l_payload), ("61", l_orange), ("F7", l_gray)),
    (("…", l_payload), ("04", l_purple), ("14", l_purple), ("…", l_payload), ("04", l_purple),
      ("14", l_purple), ("…", l_payload), ("65", l_orange), ("F7", l_gray)),
  ),
  labels: ([Before], [After]),
  legend: (
    (l_purple, [the 2 waveform words]), (l_orange, [checksum]),
    (l_payload, [bytes that do not change]), (l_gray, [end of SysEx]),
  ),
  caption: [The 2 waveform words and the checksum, before and after],
)

A writer that forgets the checksum produces a message whose last 2 bytes do not match the sum of its data. The check
is cheap: `sum(bytes[8 .. len-2]) & 0x7F == bytes[len-2]`.

== Step 5: deliver the bank

Two paths reach the UltraProteus:

- *Preset data*, `PRESET`, 1 message per slot. The unit replaces the stored preset of that slot. This is the
  path of a bank transfer: 128 messages, 72 448 bytes, with about 100 ms between the messages.
- *Edit buffer*, 278 `PARAM` writes, addresses 8192 to 8469. The unit plays the result without writing its
  memory, which is the path to audition a converted preset before saving it.

The second path is slower (278 messages, 2 780 bytes for 1 preset) and leaves the memory untouched. It suits a test
on a live unit; the first path suits a bank that is known to be correct.

#caveat[
  A converted preset keeps its *Mix Bus* word, so it plays through the effect that the UltraProteus has on that
  bus. The effect itself lives in the midimap, and the factory midimaps of the 2 machines are nearly identical.
  Check the buses of the target unit before judging a converted preset: a *FX A* bus with a different algorithm
  changes the sound more than the waveform substitution does.
]

== Step 6: check the result

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Check*], [*Expected*]),
    [Message size], [566 bytes for every preset, 128 messages per bank],
    [Checksum], [Valid on all 128 messages],
    [Waveform range], [Words 208 and 243 inside `0x901` to `0xAD7`, no Morpheus index left],
    [Modified words], [Only 208 and 243 differ from the source],
    [Name], [Unchanged, 12 characters],
  ),
  caption: [The checks of a converted bank],
)

The comparison is word for word against the source: 276 words must be identical, and the 2 waveform indices must
match the table. A bank that passes those 5 checks is reproducible: the same 2 substitutions, the same checksum, the
same 128 messages.

== What stays approximate

- *The timbre.* 152 of the 242 waveforms are family substitutions, so the sample differs even when the role matches.
- *The percussion loops.* The UltraProteus holds several drum waveforms as one-shots; 65 presets loop them and need a
  listening check (#cref(<chap-mapping>)).
- *The tuning table.* The preset keeps its *Tune Table* word, and the 6 tunings exist on both machines. The user
  tuning is a single table on the UltraProteus, so a preset that names it uses the table of the receiving unit.
- *The hyperpresets.* A hyperpreset references presets by number, so it follows the slots of the target unit, not
  the presets of the source (#cref(<chap-hyperpreset>)).
