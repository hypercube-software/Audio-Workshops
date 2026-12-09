#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Wavetables", l: "chap-wavetables")

The oscillator *Waveform* field has 4 basic waveforms and a *More* selection. *More* points to a wavetable: 60 built-in
wavetables and 10 user wavetables. A user wavetable is made of 5 frames of 256 samples; the Summit holds 10 of them.

== The built-in wavetables <sec-wavetables>

#figure(
  ptable(
    columns: (auto, 1fr, auto, 1fr),
    head([*Code*], [*Wavetable*], [*Code*], [*Wavetable*]),
    [`04`], [BS sine], [`05`], [Random],
    [`06`], [Zing], [`07`], [Tubey],
    [`08`], [Octaves], [`09`], [Wobbler],
    [`0A`], [Chords], [`0B`], [Didgery],
    [`0C`], [Harsh], [`0D`], [Organ],
    [`0E`], [E. Piano], [`0F`], [VoxOooEe],
    [`10`], [VoxYahEe], [`11`], [Winds],
    [`12`], [SoftClav], [`13`], [String],
    [`14`], [BassOrgn], [`15`], [Acid],
    [`16`], [Buzzy], [`17`], [Carousel],
    [`18`], [Choral], [`19`], [Climbing],
    [`1A`], [CoinFlip], [`1B`], [Deep],
    [`1C`], [Dub], [`1D`], [Eee],
    [`1E`], [Eris], [`1F`], [Flame],
    [`20`], [Further], [`21`], [GlassSaw],
    [`22`], [Glassy], [`23`], [Granular],
    [`24`], [Grime], [`25`], [Grow],
    [`26`], [Heavy], [`27`], [Hedge],
    [`28`], [Hungry], [`29`], [Ladders],
    [`2A`], [Lead], [`2B`], [Modeling],
    [`2C`], [Modem], [`2D`], [Monster],
    [`2E`], [Screech], [`2F`], [SeaBase],
    [`30`], [Shmorgan], [`31`], [Spirals],
    [`32`], [Steel], [`33`], [Sunrise],
    [`34`], [Swell], [`35`], [Thicker],
    [`36`], [Thinner], [`37`], [Tides],
    [`38`], [Tokyo], [`39`], [Tops],
    [`3A`], [V.Chord], [`3B`], [Variance],
    [`3C`], [Vocaloid], [`3D`], [Vowelled],
    [`3E`], [WeirdVox], [`3F`], [Yeah],
    [`40`], [User 1], [`41`], [User 2],
    [`42`], [User 3], [`43`], [User 4],
    [`44`], [User 5], [`45`], [User 6],
    [`46`], [User 7], [`47`], [User 8],
    [`48`], [User 9], [`49`], [User 10],
  ),
  caption: [The wavetables of the *More* selection],
)

The 4 basic waveforms use *Waveform* `00` to `03`; the table lists the wavetables selected through *Waveform More*. *Waveform
More* is significant when *Waveform* is `04`; the 4 other values select a basic waveform and keep the *More* field at its
stored value.

== The user wavetables

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*WT\#*], [*Waveform More*], [*Wavetable*]),
    [`00`], [`40`], [User 1],
    [`01`], [`41`], [User 2],
    [`02`], [`42`], [User 3],
    [`03`], [`43`], [User 4],
    [`04`], [`44`], [User 5],
    [`05`], [`45`], [User 6],
    [`06`], [`46`], [User 7],
    [`07`], [`47`], [User 8],
    [`08`], [`48`], [User 9],
    [`09`], [`49`], [User 10],
  ),
  caption: [The 10 user wavetables],
)

A user wavetable is a set of 5 frames, each frame a cycle of 256 samples, replayed by the oscillator as the morphing
positions of the wavetable. The 5 frames are the *slots* `0` to `4` of the wavetable.

== Writing a user wavetable

A write is a sequence of 3 operations:

1. Send the 5 frames, one `SEND_WAVE` message per slot.
2. Send the name with `SEND_WAVE_NAME`.
3. Send `COMMIT_WAVE` with the wavetable number.

The first 2 steps store data; the third step rebuilds the wavetable. The engine reads the wavetable after the commit.

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Step*], [*Command*], [*Content*]),
    [`1`], [`SEND_WAVE`], [1 frame of 256 samples; repeat for slots 0 to 4],
    [`2`], [`SEND_WAVE_NAME`], [7 ASCII characters, padded with spaces],
    [`3`], [`COMMIT_WAVE`], [The wavetable number `00` to `09`],
  ),
  caption: [The 3 steps of a user wavetable write],
)

The frame of a waveform and the encoding of its 256 samples are described in #cref(<chap-encodings>). The message of a name
is described in #cref(<chap-frames>). A name occupies exactly 7 bytes; a shorter name is padded on the right with
spaces.

A reader can request the 5 frames back with `GET_WAVE`, one slot at a time, and the name with `GET_WAVE_NAME`. The
request for a waveform carries the wavetable number and the slot in its argument bytes; the name request carries the
wavetable index. The answer uses the send command, with the number in the payload.

== Selecting a user wavetable

To make an oscillator use a user wavetable, set its *Waveform* field to `04` and its *Waveform More* field to `40` plus the
wavetable number:

- *Waveform* `04` selects the *More* branch.
- *Waveform More* `40` selects User 1, `41` selects User 2, and so on.
- *Waveform More* `04` to `3F` selects a built-in wavetable.

The 3 oscillators have independent fields. A patch can use a different wavetable on each oscillator.

== Saving the user wavetable

The commit makes the wavetable available to the engine. The instrument also has a panel action that saves the
received wavetables to its memory; the update notes of firmware 2.0 place it on page 9 of the oscillator menu. The
save itself is a front-panel operation, like the save of a patch.

A Single patch and a Multi patch reference the user wavetables by number; the wavetables live in their own area. A
complete backup reads the patches and the 10 user wavetables separately.
