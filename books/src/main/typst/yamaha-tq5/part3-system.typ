#import "../common/settings.typ": *
#import "lib.typ": *

#part("System, effects and sequencer")

#chapter("System setup", l: "chap-system")

The system setup is a universal block of 100 bytes. Its name is `LM  8036S` and its byte count is
`00 6E`, for a message of 118 bytes.

#figure(
  frame(
    bytefield(
      bpr: 128,
      byte-ruler(16),
      ..row-offsets(0x00, 0x10, 0x20, 0x30, 0x40, 0x50, 0x60, 0x70),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 6E],
      bytes(10, fill: l_red)[LM  8036S],
      bytes(100, fill: l_yellow)[100 bytes],
      bytes(1, fill: l_purple)[sum],
      bytes(1, fill: l_gray)[F7],
      bytes(10)[ ],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [universal bulk]),
    (l_green, [byte count 110, name included]),
    (l_red, [system name]),
    (l_yellow, [the 100 system bytes]),
    (l_purple, [checksum, name included]),
  ),
  caption: [The system setup bulk],
) <fig-system>

== The system bytes

#kfigure(
  ptable(
    columns: (auto, 1fr, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`0`], [Master Tuning `TUNE`], [0-127, centre 64],
    [`1`], [MIDI Channel `MIDI CH`], [0-16, 16 omni, 17 off],
    [`2`], [MIDI Transmit Channel], [0-15, 16 off],
    [`3`], [Memory Protect `MLOCK`], [0-1],
    [`4-15`], [Instrument 1], [12 bytes],
    [`16-27`], [Instrument 2], [12 bytes],
    [`28-39`], [Instrument 3], [12 bytes],
    [`40-51`], [Instrument 4], [12 bytes],
    [`52-63`], [Instrument 5], [12 bytes],
    [`64-75`], [Instrument 6], [12 bytes],
    [`76-87`], [Instrument 7], [12 bytes],
    [`88-99`], [Instrument 8], [12 bytes],
  ),
  caption: [The 100 system bytes],
) <tab-system>

The 8 instruments form the performance of the MULTI mode. Each block describes 1 part.

#kfigure(
  ptable(
    columns: (auto, 1fr, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [`+0`], [Maximum Notes], [0-8],
    [`+1`], [Memory Type], [Preset, user or card],
    [`+2`], [Voice Number], [0-99],
    [`+3`], [Receive Channel], [0-16, 16 omni],
    [`+4`], [Low Note Limit], [0-127, 0 = C-2],
    [`+5`], [High Note Limit], [0-127],
    [`+6`], [Detune], [0-14, centre 7],
    [`+7`], [Note Shift], [0-48, centre 24],
    [`+8`], [Volume], [0-99],
    [`+9`], [Output Assignment], [0 off, 1 output I, 2 output II, 3 both],
    [`+10`], [LFO Select], [0 off, 1 instrument 1, 2 instrument 2, 3 vibrato],
    [`+11`], [Reserved], [—],
  ),
  caption: [The 12 bytes of an instrument],
) <tab-instrument>

The instrument blocks start at the offsets 4, 16, 28, 40, 52, 64, 76 and 88.

== The master tuning

The only system parameter reachable by a parameter change is the master tuning: type `10`, parameter
123, with 2 data bytes.

#figure(
  frame(
    bytefield(
      bpr: 64,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[10],
      bytes(1, fill: l_purple)[7B],
      bytes(1, fill: l_purple)[00],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [system type]),
    (l_purple, [parameter 123, high byte 0 and value 0-127]),
  ),
  caption: [The master tuning],
) <fig-tuning-system>

#caveat[
  The system parameters 0 to 95 are not effective through a parameter change on the instrument: the
  dispatcher accepts the type 10 but writes nothing. The system block and the performance are written
  through the system bulk.
]

The MIDI channels and the memory protect belong to the same block. A tool that changes 1 of them reads
the 100 bytes, replaces the byte and writes the block back with a new checksum.

== The switch remote

The front buttons are emulated with the type 24 and a parameter number from 91 to 127.

#kfigure(
  ptable(
    columns: (auto, 1fr),
    head([*Parameter*], [*Button*]),
    [`91-100`], [Numeric buttons 1-0],
    [`101`], [Numeric button −],
    [`102`], [Numeric button +],
    [`103`], [Left -],
    [`104`], [Left +],
    [`105`], [Left centre -],
    [`106`], [Left centre +],
    [`107`], [Right centre -],
    [`108`], [Right centre +],
    [`109`], [Right -],
    [`110`], [Right +],
    [`111`], [EG],
    [`112`], [TONE],
    [`113`], [LFO],
    [`114`], [EFFECT],
    [`115`], [NAME],
    [`116`], [CARD],
    [`117`], [USER],
    [`118`], [PRESET],
    [`119`], [SV/LD],
    [`120`], [JOB],
    [`121`], [STORE],
    [`122`], [EXIT],
    [`123`], [SEQ/PLAY],
    [`124`], [REC],
    [`125`], [STOP/CONT],
    [`126`], [START],
    [`127`], [Power on reset],
  ),
  caption: [The switches],
) <tab-switches>

The parameter is the switch number plus 91. The 10 buttons enter a 0-based voice index, like a
program change: the buttons 0 then 1 select the voice 1. The switch 127 resets the instrument.

#figure(
  frame(
    bytefield(
      bpr: 56,
      bitheader(marker: false, angle: 0deg, numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06]),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[1n],
      bytes(1, fill: l_orange)[24],
      bytes(1, fill: l_purple)[pp],
      bytes(1, fill: l_purple)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [command and basic channel]),
    (l_orange, [switch remote]),
    (l_purple, [switch 91-127, released 00 or pressed 7F]),
  ),
  caption: [A remote switch],
) <fig-remote>

The remote switch is received on any receive channel, and it is ignored while the sequencer mode is
active. #cref(<chap-sequencer>) gives the reason.
