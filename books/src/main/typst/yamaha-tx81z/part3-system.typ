#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("System block", l: "chap-system")

The system block holds the master tuning, the MIDI switches and the 16 identity characters. It
occupies 27 bytes and travels with format `7E` and the header `LM  8976S0`.

#figure(
  frame(
    bytefield(
      bpr: 120,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        ..range(15).map(i => (i * 8, text(size: 7pt, if i < 16 { "0" + upper(str(i, base: 16)) } else { upper(str(i, base: 16)) }))).flatten(),
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_gray)[43],
      bytes(1, fill: l_blue)[0n],
      bytes(1, fill: l_orange)[7E],
      bytes(2, fill: l_green)[00 25],
      bytes(10, fill: l_red)[LM  8976S0],
      bytes(27, fill: l_payload)[27 bytes],
      bytes(1, fill: l_purple)[cs],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_orange, [block format with an ASCII header]),
    (l_green, [size 37, header included]),
    (l_red, [ASCII identifier]),
    (l_payload, [the 27 system bytes]),
    (l_purple, [checksum, header included]),
  ),
  caption: [The system bulk],
)

== The parameters

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Offset*], [*Parameter*], [*Range*]),
    [0], [Master Tuning `TUNE`], [0–172, centre 64],
    [1], [Basic Channel `MIDBCH`], [0–16, 16 = omni],
    [2], [Transmit Channel `MIDTCH`], [0–15],
    [3], [Program Change Switch `PCINF`], [0–2],
    [4], [Control Change Switch `COINF`], [0–17],
    [5], [Pitch Bend Switch `PBSW`], [0–17],
    [6], [Note On/Off Switch `NOTESW`], [0 all, 1 odd, 2 even],
    [7], [SysEx Available `SYSAVL`], [0–1],
    [8], [Memory Lock `MLOCK`], [0–1],
    [9], [Combine `CMBIN`], [0–1],
    [10], [After Touch `AT`], [0–1],
    [11–26], [Identity Characters `ID1`–`ID16`], [32–127, ASCII],
  ),
  caption: [The system bytes],
)

`SYSAVL` enables the SysEx reception. With `SYSAVL` = 0, the instrument ignores every SysEx message
except the remote switch. `MLOCK` protects the stored memories: with `MLOCK` = 1, a write to a memory
is ignored.

== Parameter change

The system parameters use subgroup `00`, the parameter number 123, then the offset of the system
byte.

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
      bytes(1, fill: l_orange)[7B],
      bytes(1, fill: l_purple)[kk],
      bytes(1, fill: l_red)[dd],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [class and basic channel]),
    (l_green, [group 00100, subgroup 00]),
    (l_orange, [parameter 123, the system block]),
    (l_purple, [system offset 0–26]),
    (l_red, [value]),
  ),
  caption: [A system parameter change],
)

The frame carries 8 bytes. For instance, the basic channel is set to 1 on channel 1 by
`F0 43 10 10 7B 01 00 F7`. The `kk` byte selects the system offset; it is not a second parameter
number.

== The identity characters

The 16 characters `ID1` to `ID16` name the instrument on the display and in a librarian. They are
ASCII codes from 32 to 127, stored in the system block and saved with it. The bulk returns them
unchanged.
