#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Effect block", l: "chap-effects")

The effect block holds the 2 effect settings and the chord table. It occupies 55 bytes and travels
with format `7E` and the header `LM  8976S2`.

#figure(
  frame(
    bytefield(
      bpr: 112,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 41],
      bytes(10, fill: l_red)[LM  8976S2],
      bytes(55, fill: l_payload)[55 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [block format with an ASCII header]),
    (l_green, [size 65, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [the 7 effect bytes and the 48 chord bytes]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The effect bulk],
)

== The effect parameters

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [0], [Effect 1 Time `EF1T`], [0–127, 0.01 to 1.28 s],
    [1], [Effect 1 Pitch `EF1P`], [0–48, centre 24],
    [2], [Effect 1 Feedback `EF1F`], [0–7],
    [3], [Effect 1 Level `EF1L`], [0–99],
    [4], [Effect 2 Direction `EF2D`], [0 output I to II, 1 output II to I],
    [5], [Effect 2 Source `EF2S`], [0 LFO, 1 velocity, 2 note],
    [6], [Effect 2 Range `EF2R`], [0–99],
  ),
  caption: [The 7 effect parameters],
)

The source code 3 of `EF2S` is not documented. The instrument stores it, and this guide does not give it
a name.

== The chord table

The 48 remaining bytes hold 12 keys of 4 bytes each, from C3 to B3. Each byte is a chord note, from 0
to 49; 25 is the centre and 49 marks an unused value.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Offset*], [*Key*], [*Bytes*]),
    [7–10], [C3], [4 notes],
    [11–14], [C♯3], [4 notes],
    [15–18], [D3], [4 notes],
    [19–22], [D♯3], [4 notes],
    [23–26], [E3], [4 notes],
    [27–30], [F3], [4 notes],
    [31–34], [F♯3], [4 notes],
    [35–38], [G3], [4 notes],
    [39–42], [G♯3], [4 notes],
    [43–46], [A3], [4 notes],
    [47–50], [A♯3], [4 notes],
    [51–54], [B3], [4 notes],
  ),
  caption: [The chord table],
)

The instrument stores the 4 bytes of a key independently: the offset of a parameter is
`7 + 4 × key + note`, with `key` from 0 to 11 and `note` from 0 to 3. The manual describes the value
as 1 chord note per key; the 4 bytes are consistent with 4 notes per key.

== Parameter change

The effect parameters use subgroup `00`, the parameter number 124, then the offset of the effect byte.

#figure(
  frame(
    bytefield(
      bpr: 64,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_green)[10],
      bytes(1, fill: l_orange)[7C],
      bytes(1, fill: l_purple)[kk],
      bytes(1, fill: l_red)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_green, [group 00100, subgroup 00]),
    (l_orange, [parameter 124, the effect block]),
    (l_purple, [effect offset 0–54]),
    (l_red, [value]),
  ),
  caption: [An effect parameter change],
)

The frame carries 8 bytes. For instance, the effect 1 time is set to 50 on channel 1 by
`F0 43 10 10 7C 00 32 F7`.

== The effect and the voice

The effect block belongs to the instrument, not to a voice. The reverb rate of a voice is an ACED
parameter, stored with the voice; the effect block holds the delay, the pan and the chord settings
shared by the current sound.
