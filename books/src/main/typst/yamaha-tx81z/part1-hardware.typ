#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Hardware", l: "chap-hardware")

The TX-81z is a desktop expander without keyboard. Its synthesis rests on a Yamaha LSI, the
YM2414, and its memories are held by a battery.

#figure(
  image("assets/tx81z-mainboard.jpg", width: 100%),
  caption: [The main board#footnote[Photo:
    #link("https://blog.electronique-radioamateur.fr/yamaha-tx81z-inside/")[Électronique Radioamateur].]],
)

== The synthesis chip

The YM2414 belongs to the OPZ family. It produces 8 notes with 4 operators per note. Each operator
reads 1 of 8 waveforms; the DX21 family reads a sine only. The 8 algorithms and the feedback loop
are selected per voice.

#figure(
  image("assets/ym2414.jpg", width: 55%),
  caption: [The YM2414B#footnote[Photo: Yaca2671,
    #link("https://creativecommons.org/licenses/by-sa/3.0/")[CC BY-SA 3.0], via
    #link("https://commons.wikimedia.org/wiki/File:YM2414_02.jpg")[Wikimedia Commons].]],
)

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Item*], [*Value*]),
    [Synthesis], [Digital FM, 4 operators per voice],
    [Tone generator], [Yamaha YM2414 (`XB768001`), OPZ family],
    [Waveforms], [8 per operator, selected by `OSW`],
    [Algorithms], [8, selected by `ALG`],
    [Feedback], [1 loop per voice, level `FBL`],
    [Operator frequency], [Ratio (`CRS`, `FIN`) or fixed frequency (`FIX`, `FIXRG`)],
    [Envelopes], [1 per operator: `AR`, `D1R`, `D2R`, `D1L`, `RR`],
    [LFO], [2 LFOs and a vibrato generator],
    [Filter], [Analogue low-pass filter at the output],
  ),
  caption: [The sound engine of the TX-81z],
)

== The processor and the memories

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Component*], [*Part*], [*Role*]),
    [CPU], [Hitachi HD63B03XP (`IG1400800`)], [8-bit processor, address and data bus],
    [Program ROM], [64 KB (`XB186002`)], [Program and factory voices],
    [RAM], [TC5564PL-15 (`XB013001`)], [8 KB, battery-backed],
    [FM generator], [YM2414 (`XB768001`)], [OPZ, 4 operators per note],
    [Converter], [YM3012 (`IT301200`)], [Digital to analog],
    [Battery], [CR2032], [RAM backup],
    [Clock], [7.15909 MHz quartz], [CPU and OPZ clock],
    [Clock], [500 kHz ceramic resonator], [Secondary clock],
  ),
  caption: [The components of the TX-81z],
)

The RAM holds the 32 user voices, the 32 performances and the system settings, and the battery keeps
them when the instrument is switched off. The CR2032 sits soldered on the board; a socket soldered in
its place lets the owner change the cell without a soldering iron. The memory protection is adjustable
with the `MLOCK` system parameter; a write to a protected memory is ignored.

== Polyphony and multitimbrality

The instrument produces 8 notes in total.

- In *Single* mode, 1 voice plays those 8 notes.
- In *Performance* mode, up to 8 instruments share the same 8 notes. Each instrument has its own
  receive channel, voice, note limits, volume and output assignment.

The audio path provides 2 outputs. An instrument sends its sound to output I, output II or both,
according to its `OUT ASGN` parameter.

== The interface

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Item*], [*Value*]),
    [Keyboard], [None],
    [Display], [LCD, 16 characters on 2 lines, backlit],
    [Front buttons], [POWER, STORE, UTILITY, EDIT, PLAY, PARAMETER −, PARAMETER +, DEC, INC, CURSOR, MASTER VOLUME],
    [MIDI], [IN, OUT, THRU],
    [Cassette], [Save and load interface],
    [Audio], [OUTPUT I/MIX, OUTPUT II, PHONES],
    [Power supply], [AC 110–120 V or 220–240 V, 50/60 Hz],
    [Power consumption], [8 W],
    [Dimensions], [480 × 282 × 45.2 mm],
    [Weight], [3.4 kg],
  ),
  caption: [The interface of the TX-81z],
)


The cassette interface saves and loads the memories outside MIDI. The SysEx protocol of this guide
gives the same coverage over a MIDI cable, with a finer control of each memory block.

== Particularities

- The operators read 8 waveforms, where the DX21 family reads a sine only.
- The voices are compatible with the DX21, the DX27 and the DX100 through the VCED format. The ACED
  parameters (waveforms, fixed frequency, EG shift, reverb) belong to the TX-81z.
- The 2 outputs are assigned per instrument in Performance mode.
- The micro-tuning corrects 1 octave (12 keys) or the full keyboard (128 keys).
- The program change table redirects the 128 program change numbers to the 184 memories of the
  instrument.
