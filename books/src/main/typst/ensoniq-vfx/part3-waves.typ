#import "../common/settings.typ": *
#import "lib.typ": *

#part("Waveforms and effects")

#chapter("Waveforms", l: "chap-waveforms")

The VFX carries 109 *waveforms*. Ensoniq uses that word: the front panel has a *Waveform* button and the parameter is
*Wave Name*. The waveforms are numbered `0` to `108`; the number is the value of *Wave Name*, page `7`, slot `0`.
The *Wave Class* parameter, page `7`, slot `1`, splits the list into 10 classes:

#let waveform-class-fills = (
  rgb("#e8f1fb"),
  rgb("#fdeee3"),
  rgb("#e6f7ee"),
  rgb("#f3e8fd"),
  rgb("#fdf6d8"),
  rgb("#e3f7f7"),
  rgb("#fce8ef"),
  rgb("#eef0e3"),
  rgb("#e8e9f5"),
  rgb("#f0f0f0"),
)

#let waveform-class(row) = {
  if row <= 15 { 0 }
  else if row <= 23 { 1 }
  else if row <= 29 { 2 }
  else if row <= 34 { 3 }
  else if row <= 47 { 4 }
  else if row <= 63 { 5 }
  else if row <= 80 { 6 }
  else if row <= 103 { 7 }
  else if row <= 108 { 8 }
  else { 9 }
}

#kfigure(
  ptable(
    columns: (auto, auto, auto),
    fill: (x, y) => if y == 0 { luma(230) } else { waveform-class-fills.at(y - 1) },
    head([*Class*], [*Name*], [*Waveforms*]),
    [`0`], [`STRING-SOUND`], [15],
    [`1`], [`BRASS-SOUND`], [8],
    [`2`], [`BASS-SOUND`], [6],
    [`3`], [`BREATH-SOUND`], [5],
    [`4`], [`TUNED-PERCUS`], [13],
    [`5`], [`PERCUSSION`], [16],
    [`6`], [`TRANSWAVE`], [17],
    [`7`], [`WAVEFORM`], [23],
    [`8`], [`INHARMONIC`], [5],
    [`9`], [`MULTI-WAVE`], [1],
  ),
  caption: [The 10 waveform classes],
) <tab-waveform-classes>

The class also decides which page an editor uses to write the waveform parameters, as #cref(<chap-parameters>)
explains.

== The 109 waveforms

The background colour of each row follows the waveform class.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) } else { waveform-class-fills.at(waveform-class(y)) },
    head([*No.*], [*Class*], [*Name*]),
    [`0`], [`STRING-SOUND`], [`STRINGS`],
    [`1`], [`STRING-SOUND`], [`PIZZI-STR`],
    [`2`], [`STRING-SOUND`], [`GRAND-PNO`],
    [`3`], [`STRING-SOUND`], [`PIANO.VAR`],
    [`4`], [`STRING-SOUND`], [`DIGIPIANO`],
    [`5`], [`STRING-SOUND`], [`CLAVPIANO`],
    [`6`], [`STRING-SOUND`], [`ACOUS-GTR`],
    [`7`], [`STRING-SOUND`], [`GUIT.VAR1`],
    [`8`], [`STRING-SOUND`], [`GUIT.VAR2`],
    [`9`], [`STRING-SOUND`], [`GTR-HARMO`],
    [`10`], [`STRING-SOUND`], [`EL-GUITAR`],
    [`11`], [`STRING-SOUND`], [`PLUCK-GTR`],
    [`12`], [`STRING-SOUND`], [`CHUKKA-GT`],
    [`13`], [`STRING-SOUND`], [`CRUNCH-GT`],
    [`14`], [`STRING-SOUND`], [`CRUNCH-LP`],
    [`15`], [`BRASS-SOUND`], [`UNI-BRASS`],
    [`16`], [`BRASS-SOUND`], [`TRUMPET`],
    [`17`], [`BRASS-SOUND`], [`TRUMP.VAR`],
    [`18`], [`BRASS-SOUND`], [`FRENCHORN`],
    [`19`], [`BRASS-SOUND`], [`FHORN.VAR`],
    [`20`], [`BRASS-SOUND`], [`SAXOPHONE`],
    [`21`], [`BRASS-SOUND`], [`SAX.VAR-1`],
    [`22`], [`BRASS-SOUND`], [`SAX.VAR-2`],
    [`23`], [`BASS-SOUND`], [`PICK-BASS`],
    [`24`], [`BASS-SOUND`], [`POP-BASS`],
    [`25`], [`BASS-SOUND`], [`PLUCKBASS`],
    [`26`], [`BASS-SOUND`], [`DOUBLBASS`],
    [`27`], [`BASS-SOUND`], [`SYNBASS-1`],
    [`28`], [`BASS-SOUND`], [`SYNBASS-2`],
    [`29`], [`BREATH-SOUND`], [`WOODFLUTE`],
    [`30`], [`BREATH-SOUND`], [`CHIFFLUTE`],
    [`31`], [`BREATH-SOUND`], [`OCARINA`],
    [`32`], [`BREATH-SOUND`], [`VOX-OOOHS`],
    [`33`], [`BREATH-SOUND`], [`VOCAL-PAD`],
    [`34`], [`TUNED-PERCUS`], [`MARIMBA`],
    [`35`], [`TUNED-PERCUS`], [`KALIMBA`],
    [`36`], [`TUNED-PERCUS`], [`STEELDRUM`],
    [`37`], [`TUNED-PERCUS`], [`DOORBELL`],
    [`38`], [`TUNED-PERCUS`], [`POTLID-HT`],
    [`39`], [`TUNED-PERCUS`], [`SYN-PLUCK`],
    [`40`], [`TUNED-PERCUS`], [`PLINKHORN`],
    [`41`], [`TUNED-PERCUS`], [`FLUTEDRUM`],
    [`42`], [`TUNED-PERCUS`], [`PNO-PING`],
    [`43`], [`TUNED-PERCUS`], [`ORCH-HIT`],
    [`44`], [`TUNED-PERCUS`], [`KAGONG`],
    [`45`], [`TUNED-PERCUS`], [`RACK-BELL`],
    [`46`], [`TUNED-PERCUS`], [`CRASH-CYM`],
    [`47`], [`PERCUSSION`], [`WOODY-HIT`],
    [`48`], [`PERCUSSION`], [`WOODBLOCK`],
    [`49`], [`PERCUSSION`], [`TEMPL-BLK`],
    [`50`], [`PERCUSSION`], [`DINKY-HIT`],
    [`51`], [`PERCUSSION`], [`TOYHAMMER`],
    [`52`], [`PERCUSSION`], [`AGOGO-BEL`],
    [`53`], [`PERCUSSION`], [`SLINKYPOP`],
    [`54`], [`PERCUSSION`], [`DUCT-TAPE`],
    [`55`], [`PERCUSSION`], [`STEAMDRUM`],
    [`56`], [`PERCUSSION`], [`BIG-BLAST`],
    [`57`], [`PERCUSSION`], [`SPRAY-CAN`],
    [`58`], [`PERCUSSION`], [`METALDINK`],
    [`59`], [`PERCUSSION`], [`VOCALPERC`],
    [`60`], [`PERCUSSION`], [`ANVIL-HIT`],
    [`61`], [`PERCUSSION`], [`KICK-DRUM`],
    [`62`], [`PERCUSSION`], [`SNAREDRUM`],
    [`63`], [`TRANSWAVE`], [`SPECTRAL-X`],
    [`64`], [`TRANSWAVE`], [`DIGITAL-X`],
    [`65`], [`TRANSWAVE`], [`VOCAL-X`],
    [`66`], [`TRANSWAVE`], [`DOCTOR-X`],
    [`67`], [`TRANSWAVE`], [`INHARM-X`],
    [`68`], [`TRANSWAVE`], [`SYNCHRO-X`],
    [`69`], [`TRANSWAVE`], [`OMEGA-X`],
    [`70`], [`TRANSWAVE`], [`ESQBELL-X`],
    [`71`], [`TRANSWAVE`], [`FORMANT-X`],
    [`72`], [`TRANSWAVE`], [`PLANET-X`],
    [`73`], [`TRANSWAVE`], [`ELECTRO-X`],
    [`74`], [`TRANSWAVE`], [`PULSE.1-X`],
    [`75`], [`TRANSWAVE`], [`PULSE.2-X`],
    [`76`], [`TRANSWAVE`], [`RESONANT1`],
    [`77`], [`TRANSWAVE`], [`RESONANT2`],
    [`78`], [`TRANSWAVE`], [`RESONANT3`],
    [`79`], [`TRANSWAVE`], [`RESONANT4`],
    [`80`], [`WAVEFORM`], [`ORGAN-V.1`],
    [`81`], [`WAVEFORM`], [`ORGAN-V.2`],
    [`82`], [`WAVEFORM`], [`ORGAN-V.3`],
    [`83`], [`WAVEFORM`], [`ORGAN-V.4`],
    [`84`], [`WAVEFORM`], [`SAWTOOTH`],
    [`85`], [`WAVEFORM`], [`SQUARE`],
    [`86`], [`WAVEFORM`], [`SINE-WAVE`],
    [`87`], [`WAVEFORM`], [`TRIANGLE`],
    [`88`], [`WAVEFORM`], [`1+2 HARMS`],
    [`89`], [`WAVEFORM`], [`2HARM-SAW`],
    [`90`], [`WAVEFORM`], [`FRETLESS`],
    [`91`], [`WAVEFORM`], [`DPNO-TINE`],
    [`92`], [`WAVEFORM`], [`BUBBAWAVE`],
    [`93`], [`WAVEFORM`], [`CLAV-WAVE`],
    [`94`], [`WAVEFORM`], [`CLAV.VAR`],
    [`95`], [`WAVEFORM`], [`WOODWIND`],
    [`96`], [`WAVEFORM`], [`WWIND.VAR`],
    [`97`], [`WAVEFORM`], [`PIPE-ORGN`],
    [`98`], [`WAVEFORM`], [`BRASS-ORG`],
    [`99`], [`WAVEFORM`], [`VOCAL-BEL`],
    [`100`], [`WAVEFORM`], [`SYNTH-BEL`],
    [`101`], [`WAVEFORM`], [`DIGI-VOX`],
    [`102`], [`WAVEFORM`], [`CLARINET`],
    [`103`], [`INHARMONIC`], [`TRIANG-LP`],
    [`104`], [`INHARMONIC`], [`ANVIL-LP`],
    [`105`], [`INHARMONIC`], [`CLUSTR-LP`],
    [`106`], [`INHARMONIC`], [`TUBULAR-L`],
    [`107`], [`INHARMONIC`], [`NOISE-LP`],
    [`108`], [`MULTI-WAVE`], [`ALL-WAVES`],
  ),
  caption: [The 109 waveforms],
) <tab-waveforms>

== The classes and their parameters

The class selects the slots that follow the name, the class and the delay on the Wave page:

- *Sampled classes*, `0` to `5`, use the waveform start, the velocity start modulation and the direction.
- *TRANSWAVE*, class `6`, uses the waveform modulation source and amount on page `8`.
- *WAVEFORM* and *INHARMONIC*, classes `7` and `8`, use no extra slot.
- *MULTI-WAVE*, class `9`, uses the loop start, the loop length and the loop direction on page `10`.

#caveat[
  *Write the class first.* A change of class resets the slots that follow to their default values. An editor
  sends the class, then the other parameters of the page. The reverse order loses the values.
]

== MULTI-WAVE

`ALL-WAVES` is alone in its class. It sweeps the other waveforms of the ROM: the *Loop Wave Start* parameter sets the
first waveform of the sweep, *Loop Length* the number of waveforms and *Loop Direction* the direction of the scan.

The sweep turns 1 voice into a moving wavetable. The start runs from `0` to `243` and the length from `1` to
`243`; the 2 values address the list of waveforms, and the direction selects `FORWARD` or `REVERSE`.
