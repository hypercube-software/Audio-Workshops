#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("XG Multi Part extensions", l: "chap-xg-multipart-extensions")

The CS2x completes the base Multi Part block at `0x08nn00` with 4 optional blocks: the extension
block at `0x08nn30`, the sub-block at `0x08nn70`, the EQ block at `0x08nn74` and the HPF block at
`0x0Ann20`. `nn` is the Part number from `00` to `0F` for Parts 1 to 16.

== Extension block 08 nn 30

The extension block starts at offset `30`, is 63 bytes long (`0x3F`) and covers offsets `30` to
`6E`. It holds the receive filters, the scale tuning, the controller assignments, the portamento,
the pitch EG and the velocity limits of the Part.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`30`], [1], [Rcv Pitch Bend], [`00` = off; `01` = on], [`01`],
    [`31`], [1], [Rcv Channel Aftertouch], [`00` = off; `01` = on], [`01`],
    [`32`], [1], [Rcv Program Change], [`00` = off; `01` = on], [`01`],
    [`33`], [1], [Rcv Control Change], [`00` = off; `01` = on], [`01`],
    [`34`], [1], [Rcv Key's Aftertouch], [`00` = off; `01` = on], [`01`],
    [`35`], [1], [Rcv Note Message], [`00` = off; `01` = on], [`01`],
    [`36`], [1], [Rcv RPN], [`00` = off; `01` = on], [`01`],
    [`37`], [1], [Rcv NRPN], [`00` = off; `01` = on], [`01` in XG, `00` in GM],
    [`38`], [1], [Rcv Modulation], [`00` = off; `01` = on], [`01`],
    [`39`], [1], [Rcv Volume], [`00` = off; `01` = on], [`01`],
    [`3A`], [1], [Rcv Pan], [`00` = off; `01` = on], [`01`],
    [`3B`], [1], [Rcv Expression], [`00` = off; `01` = on], [`01`],
    [`3C`], [1], [Rcv Hold 1], [`00` = off; `01` = on], [`01`],
    [`3D`], [1], [Rcv Portamento], [`00` = off; `01` = on], [`01`],
    [`3E`], [1], [Rcv Sostenuto], [`00` = off; `01` = on], [`01`],
    [`3F`], [1], [Rcv Soft Pedal], [`00` = off; `01` = on], [`01`],
    [`40`], [1], [Rcv Bank Select], [`00` = off; `01` = on], [`01` in XG, `00` in GM],
    [`41`], [12], [Scale Tuning C to B], [`00` to `7F` = −64 to +63 cents per note], [`40` each],
    [`4D`], [1], [Ch's AT Pitch Control], [`28` to `58` = −24 to +24 semitones], [`40`],
    [`4E`], [1], [Ch's AT Filter Control], [`00` to `7F` = −9600 to +9450 cents], [`40`],
    [`4F`], [1], [Ch's AT Amplitude Control], [`00` to `7F` = −100 to +100%], [`40`],
    [`50`], [1], [Ch's AT LFO Pitch Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`51`], [1], [Ch's AT LFO Filter Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`52`], [1], [Ch's AT LFO Amplitude Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`53`], [1], [Key's AT Pitch Control], [`28` to `58` = −24 to +24 semitones], [`40`],
    [`54`], [1], [Key's AT Filter Control], [`00` to `7F` = −9600 to +9450 cents], [`40`],
    [`55`], [1], [Key's AT Amplitude Control], [`00` to `7F` = −100 to +100%], [`40`],
    [`56`], [1], [Key's AT LFO Pitch Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`57`], [1], [Key's AT LFO Filter Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`58`], [1], [Key's AT LFO Amplitude Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`59`], [1], [AC1 (FC) Control Number], [`00` to `5F` = CC 0 to 95], [`10`],
    [`5A`], [1], [AC1 (FC) Pitch Control], [`28` to `58` = −24 to +24 semitones], [`40`],
    [`5B`], [1], [AC1 (FC) Filter Control], [`00` to `7F` = −9600 to +9450 cents], [`40`],
    [`5C`], [1], [AC1 (FC) Amplitude Control], [`00` to `7F` = −100 to +100%], [`40`],
    [`5D`], [1], [AC1 (FC) LFO Pitch Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`5E`], [1], [AC1 (FC) LFO Filter Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`5F`], [1], [AC1 (FC) LFO Amplitude Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`60`], [1], [AC2 Control Number], [`00` to `5F` = CC 0 to 95], [`11`],
    [`61`], [1], [AC2 Pitch Control], [`28` to `58` = −24 to +24 semitones], [`40`],
    [`62`], [1], [AC2 Filter Control], [`00` to `7F` = −9600 to +9450 cents], [`40`],
    [`63`], [1], [AC2 Amplitude Control], [`00` to `7F` = −100 to +100%], [`40`],
    [`64`], [1], [AC2 LFO Pitch Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`65`], [1], [AC2 LFO Filter Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`66`], [1], [AC2 LFO Amplitude Modulation], [`00` to `7F` = 0 to 127], [`00`],
    [`67`], [1], [Portamento Switch], [`00` = off; `01` = on], [`00`],
    [`68`], [1], [Portamento Time], [`00` to `7F`], [`00`],
    [`69`], [1], [Pitch EG Initial Level], [`00` to `7F` = −64 to +63], [`40`],
    [`6A`], [1], [Pitch EG Attack Time], [`00` to `7F` = −64 to +63], [`40`],
    [`6B`], [1], [Pitch EG Release Level], [`00` to `7F` = −64 to +63], [`40`],
    [`6C`], [1], [Pitch EG Release Time], [`00` to `7F` = −64 to +63], [`40`],
    [`6D`], [1], [Velocity Limit Low], [`00` to `7F` = 1 to 127], [`01`],
    [`6E`], [1], [Velocity Limit High], [`00` to `7F` = 1 to 127], [`7F`],
  ),
  caption: [The XG Multi Part extension block],
)

== Sub-block 08 nn 70

The sub-block starts at offset `70`, is 4 bytes long (`0x04`) and holds the bass and treble gains
of the Part EQ.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`70`], [1], [Not Used], [—], [—],
    [`71`], [1], [Not Used], [—], [—],
    [`72`], [1], [EQ Bass Gain], [`00` to `7F` = −12 to +12 dB; `40` = 0], [`40`],
    [`73`], [1], [EQ Treble Gain], [`00` to `7F` = −12 to +12 dB; `40` = 0], [`40`],
  ),
  caption: [The XG Multi Part sub-block],
)

== EQ block 08 nn 74

The EQ block starts at offset `74`, is 12 bytes long (`0x0C`) and holds the bass and treble
frequencies of the Part EQ.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`74`], [1], [Not Used], [—], [—],
    [`75`], [1], [Not Used], [—], [—],
    [`76`], [1], [EQ Bass Frequency], [`04` to `28` = 32 Hz to 2.0 kHz], [`0C`],
    [`77`], [1], [EQ Treble Frequency], [`1C` to `3A` = 500 Hz to 16.0 kHz], [`36`],
    [`78`], [8], [Not Used], [—], [—],
  ),
  caption: [The XG Multi Part EQ block],
)

== HPF block 0A nn 20

The HPF block starts at offset `20`, is 2 bytes long (`0x02`) and holds the high-pass filter cutoff
of the Part.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`20`], [1], [HPF Cutoff Frequency], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`21`], [1], [Not Used], [—], [—],
  ),
  caption: [The XG Multi Part HPF block],
)

The drum voice restrictions of #cref(<chap-xg-multipart>) apply to the extensions. The Multi EQ
block at `0x024000`, Effect 2, Display Data and the AD Part are not implemented on the CS2x.

#chapter("XG Drum Setup extensions", l: "chap-xg-drum-setup-extensions")

The CS2x completes the base Drum Setup block at `0x30rr00` or `0x31rr00` with 3 optional blocks:
the EQ block at `0x30rr20` or `0x31rr20`, the HPF block at `0x30rr50` or `0x31rr50` and the
Velocity block at `0x30rr60` or `0x31rr60`. The high byte `30` selects Setup 1, the high byte `31`
selects Setup 2, and `rr` is the note number from `0D` to `5B` (13 to 91). The high bytes `32` to
`3F` are reserved.

== EQ block 3n rr 20

The EQ block starts at offset `20`, is 14 bytes long (`0x0E`) and covers offsets `20` to `2D`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`20`], [1], [EQ Bass Gain], [`00` to `7F` = −12 to +12 dB; `40` = 0], [`40`],
    [`21`], [1], [EQ Treble Gain], [`00` to `7F` = −12 to +12 dB; `40` = 0], [`40`],
    [`22`], [2], [Not Used], [—], [—],
    [`24`], [1], [EQ Bass Frequency], [`04` to `28` = 32 Hz to 2.0 kHz], [`0C`],
    [`25`], [1], [EQ Treble Frequency], [`1C` to `3A` = 500 Hz to 16.0 kHz], [`36`],
    [`26`], [8], [Not Used], [—], [—],
  ),
  caption: [The XG Drum Setup EQ block],
)

== HPF block 3n rr 50

The HPF block starts at offset `50` and is 2 bytes long (`0x02`).

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`50`], [1], [HPF Cutoff Frequency], [`00` to `7F` = −64 to +63; `40` = 0], [`40`],
    [`51`], [1], [Not Used], [—], [—],
  ),
  caption: [The XG Drum Setup HPF block],
)

== Velocity block 3n rr 60

The Velocity block starts at offset `60` and is 2 bytes long (`0x02`).

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto),
    head([*Offset*], [*Size*], [*Parameter*], [*Range*], [*Default*]),
    [`60`], [1], [Velocity Sense Pitch], [`30` to `50` = −64 to +63], [depends on the note],
    [`61`], [1], [Velocity Sense LPF Cutoff], [`30` to `50` = −64 to +63], [depends on the note],
  ),
  caption: [The XG Drum Setup Velocity block],
)
