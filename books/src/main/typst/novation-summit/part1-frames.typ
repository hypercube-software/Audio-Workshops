#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("MIDI Protocol", l: "chap-frames")

Every Summit SysEx message begins with the same 8-byte prefix: the SysEx start, the Novation manufacturer ID and the
Summit product prefix. A command byte follows, then 5 argument bytes. The message ends with `F7`. What sits between the
arguments and `F7` depends on the command: some commands carry a patch block, others carry nothing.

== Message structure

A request is 15 bytes: the 8-byte prefix, the command, the 5 arguments and `F7`. A send message keeps the same structure
and adds a payload between the arguments and `F7`.

#figure(
  frame(
    bytefield(
      bpr: 144,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10], 136, [11],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(4, fill: l_gray)[01 11 01 33],
      bytes(1, fill: l_blue)[Cmd],
      bytes(5, fill: l_orange)[arguments],
      bytes(3, fill: l_payload)[...],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [Cmd]),
    (l_orange, [5 arguments]),
    (l_payload, [payload, present in a send message]),
  ),
  caption: [A Summit message],
) <fig-frame>

The offsets above the bytes are hexadecimal, like the offsets used in the text. A request closes with `F7` after the 5
argument bytes; a send message inserts a payload before `F7`.

The order of the 5 argument bytes changes with the command. The table below gives, for every command, the arguments
that follow the command at message offset `0x09`. A zero byte marks a reserved byte; the instrument ignores its value.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Command*], [*Code*], [*Arguments*], [*Meaning*]),
    [`SEND_SINGLE`], [`00`], [`00 00 00 bb pp`], [Reserved, bank, patch; the edit buffer uses `00 00`],
    [`STORE_SINGLE`], [`01`], [`00 00 00 bb pp`], [Reserved, bank, patch],
    [`SEND_MULTI`], [`02`], [`00 00 00 bb pp`], [Reserved, bank, patch; the edit buffer uses `00 00`],
    [`STORE_MULTI`], [`03`], [`00 00 00 bb pp`], [Reserved, bank, patch],
    [`SEND_SETTINGS`], [`04`], [`00 00 00 00 00`], [Reserved],
    [`SEND_WAVE`], [`06`], [`00 00 00 00 00`], [Reserved; the waveform number starts at `0x0E` in the payload],
    [`SEND_WAVE_NAME`], [`07`], [`00 00 00 00 00`], [Reserved; the waveform number starts at `0x0E` in the payload],
    [`GET_SINGLE`], [`40`], [`00 00 00 00 00`], [Reserved],
    [`GET_STORED_SINGLE`], [`41`], [`00 00 00 bb pp`], [Reserved, bank, patch],
    [`GET_MULTI`], [`42`], [`00 00 00 00 00`], [Reserved],
    [`GET_STORED_MULTI`], [`43`], [`00 00 00 bb pp`], [Reserved, bank, patch],
    [`GET_SETTINGS`], [`44`], [`00 00 00 00 00`], [Reserved],
    [`GET_WAVE`], [`46`], [`00 00 ww ss 00`], [Waveform number at `0x0B`, slot at `0x0C`],
    [`GET_WAVE_NAME`], [`47`], [`00 00 ii 00 00`], [Wavetable index at `0x0B`],
    [`COMMIT_WAVE`], [`49`], [`00 00 ww 00 00`], [Waveform number at `0x0B`],
    [`GET_SINGLE_BANK`], [`4A`], [`00 00 00 bb 00`], [Bank at `0x0C`],
    [`GET_MULTI_BANK`], [`4B`], [`00 00 00 bb 00`], [Bank at `0x0C`],
  ),
  caption: [The 5 argument bytes of each command],
)

The argument bytes of the commands that also carry a payload are reserved in the message layout. For instance, the bank
and patch of a `STORE_SINGLE` message sit at `0x0C` and `0x0D`, which is the position named `bb` and `pp` above.

Throughout this guide, the *arguments* are the 5 bytes at message offsets `0x09` to `0x0D`. The *payload* is the block
between the arguments and `F7`: it starts at `0x0E`. A send message carries both; a request uses the arguments alone.

== The commands

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Name*], [*Code*], [*Answer*], [*Payload*], [*Operation*]),
    [`SEND_SINGLE`], [`00`], [none], [512 bytes], [Send a Single patch to the edit buffer],
    [`STORE_SINGLE`], [`01`], [none], [512 bytes], [Send a Single patch to a bank and patch slot],
    [`SEND_MULTI`], [`02`], [none], [1024 bytes], [Send a Multi patch to the edit buffer],
    [`STORE_MULTI`], [`03`], [none], [1024 bytes], [Send a Multi patch to a bank and patch slot],
    [`SEND_SETTINGS`], [`04`], [none], [512 bytes], [Send the global settings],
    [`SEND_WAVE`], [`06`], [none], [516 bytes], [Send 1 frame of a user wavetable],
    [`SEND_WAVE_NAME`], [`07`], [none], [8 bytes], [Send the name of a user wavetable],
    [`GET_SINGLE`], [`40`], [`SEND_SINGLE` message], [none], [Request the current Single patch],
    [`GET_STORED_SINGLE`], [`41`], [`STORE_SINGLE` message], [none], [Request a stored Single patch],
    [`GET_MULTI`], [`42`], [`SEND_MULTI` message], [none], [Request the current Multi patch],
    [`GET_STORED_MULTI`], [`43`], [`STORE_MULTI` message], [none], [Request a stored Multi patch],
    [`GET_SETTINGS`], [`44`], [`SEND_SETTINGS` message], [none], [Request the global settings],
    [`GET_WAVE`], [`46`], [`SEND_WAVE` message], [none], [Request 1 frame of a user wavetable],
    [`GET_WAVE_NAME`], [`47`], [`SEND_WAVE_NAME` message], [none], [Request the name of a wavetable],
    [`COMMIT_WAVE`], [`49`], [none], [none], [Rebuild a user wavetable from its 5 frames],
    [`GET_SINGLE_BANK`], [`4A`], [128 `STORE_SINGLE` messages], [none], [Request a complete Single bank],
    [`GET_MULTI_BANK`], [`4B`], [128 `STORE_MULTI` messages], [none], [Request a complete Multi bank],
  ),
  caption: [The commands of the Summit patch protocol],
)

The commands `05`, `45` and `48` are rejected: the instrument ignores them and keeps its state. It ignores every
command absent from the table as well.

A request is answered by the message named in the *Answer* column. The answer uses the send command; the request code
stays in the requesting message. Its bank and patch bytes are `00 00` for a current Single, Multi or settings request,
and repeat the request for a stored patch. A bank request returns 128 consecutive send messages, patch `00` to `7F`.

A message named `STORE_*` is an answer when the Summit sends it: the direction of the message tells whether it stores a
patch or carries the answer to a request.

== Payload layouts

Every send message uses the structure of @fig-frame: the 14-byte prefix, then the payload at `0x0E`, then `F7`. Only the
payload changes from one message to the next.

#figure(
  ptable(
    columns: (auto, auto, auto, auto, 1fr),
    head([*Message*], [*Command*], [*Total*], [*Payload at 0x0E*], [*Content*]),
    [Single patch], [`SEND_SINGLE` / `STORE_SINGLE`], [527], [512],
      [`00 00` filler, then the 510-byte patch at `0x10`],
    [Multi patch], [`SEND_MULTI` / `STORE_MULTI`], [1039], [1024],
      [`00 00` filler, then the 1022-byte patch at `0x10`],
    [Settings], [`SEND_SETTINGS`], [527], [512],
      [`00 00` filler, then the 510-byte settings block at `0x10`],
    [User waveform], [`SEND_WAVE`], [531], [516],
      [WT\# at `0x0E`, slot at `0x0F`, control word at `0x10`, PCM at `0x12`],
    [Wavetable name], [`SEND_WAVE_NAME`], [23], [8],
      [WT\# at `0x0E`, 7 ASCII characters at `0x0F`],
  ),
  caption: [The payload of each send message],
)

The receiver copies 512 bytes from `0x0E` for a Single patch or a settings block: the 2 filler bytes stay at the head
of its 512-byte internal record, followed by the 510 bytes of the block. This is why the internal record of a patch has
2 bytes more than the patch block described in #cref(<chap-layout>). The Multi block is 1024 bytes at the receiver: the
same 2 filler bytes followed by the 1022 bytes of the Multi patch.

The patch payloads are described in Part II and Part III. The user waveform payload is described in
#cref(<chap-wavetables>).

== Bank dumps

A bank request is answered by 128 complete send messages, in patch order. The sequence is a bare concatenation of messages:
the first message carries patch `00`, the last carries patch `7F`, and every message carries its own prefix, command,
arguments, payload and `F7`. The receiver counts the messages and checks that the patch bytes run from `00` to `7F`; a
missing message leaves a gap in that sequence. The request itself identifies the bank, so the messages arrive as a simple
series.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Request*], [*Bank*], [*Answer*], [*Total bytes*]),
    [`GET_SINGLE_BANK`], [`01` to `04`], [128 × 527], [67 456],
    [`GET_MULTI_BANK`], [`01` to `04`], [128 × 1039], [132 992],
  ),
  caption: [The 2 bank requests],
)

The 4 banks are numbered `01` to `04`. They hold Single patches and Multi patches; the settings and the wavetables
live outside the bank system.

== Identity

The standard MIDI identity request is answered by the Summit.

#figure(
  frame(
    bytefield(
      bpr: 48,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_blue)[7E],
      bytes(1, fill: l_orange)[7F],
      bytes(1, fill: l_green)[06],
      bytes(1, fill: l_purple)[01],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [7E universal non-realtime]),
    (l_orange, [7F device ID]),
    (l_green, [06 general information]),
    (l_purple, [01 identity request]),
  ),
  caption: [Identity request],
)

The request carries 6 bytes: `7E` selects Universal Non-Realtime SysEx, `06` selects the General Information sub-ID
and `01` selects the Identity Request.

#figure(
  frame(
    bytefield(
      bpr: 136,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
        64, [08], 72, [09], 80, [0A], 88, [0B], 96, [0C], 104, [0D], 112, [0E], 120, [0F],
        128, [10],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(1, fill: l_blue)[7E],
      bytes(1, fill: l_orange)[7F],
      bytes(1, fill: l_green)[06],
      bytes(1, fill: l_purple)[02],
      bytes(3, fill: l_green)[00 20 29],
      bytes(2, fill: l_yellow)[33 01],
      bytes(2, fill: l_gray)[00 00],
      bytes(4, fill: l_red)[v1 v2 v3 v4],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [7E universal non-realtime]),
    (l_orange, [7F device ID]),
    (l_green, [06 general information, 00 20 29 Novation]),
    (l_purple, [02 identity reply]),
    (l_yellow, [33 01 product]),
    (l_red, [v1-v4 version digits]),
  ),
  caption: [Identity answer],
)

The answer repeats the Universal prefix, changes the sub-ID to `02` (Identity Reply), then carries the Novation
manufacturer ID, the product ID `33 01` (least significant byte first), 2 zero bytes and the 4 version digits.

The 4 version bytes are decimal digits, one digit per byte. Firmware 1.0.4 answers `00 01 00 04`; the build number
of the update file is a separate value, read from the update container described in #cref(<chap-tuning-firmware>).

The identity answer is a Universal SysEx message, outside the Summit patch prefix and checksum rules.

== State changes

A send or a store command changes the instrument state and sends nothing back. To verify a write, request the object
back and compare it with what was sent.

The wavetable commit changes the state in the same way: it rebuilds the wavetable and sends nothing back.
#cref(<chap-wavetables>) describes the commit.
