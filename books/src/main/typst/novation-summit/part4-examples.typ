#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Requests examples", l: "chap-examples")

This chapter gives complete messages for the operations that a librarian performs most often. The messages of the requests
are 15 bytes; a send message is longer and its payload is described by the tables of the previous parts.

== Read the current Single patch

#nonum[
```
F0 00 20 29 01 11 01 33 40 00 00 00 00 00 F7
```
]

The Summit answers with a `SEND_SINGLE` message of 527 bytes. The 510 bytes of the patch start at message offset `0x10`.

== Read a stored Single patch

Bank A, patch 10:

#nonum[
```
F0 00 20 29 01 11 01 33 41 00 00 00 01 0A F7
```
]

The 5 argument bytes are `00 00 00 01 0A`: 3 reserved bytes, the bank `01`, the patch `0A`. The answer is a
`STORE_SINGLE` message with the same bank and patch.

== Write a Single patch

Read the patch, change the fields, then send the same 527-byte message with the command `STORE_SINGLE` and the slot in the
header:

#nonum[
```
F0 00 20 29 01 11 01 33 01 00 00 00 01 0A <510 bytes> F7
```
]

The 2 bytes after the patch number are the filler `00 00`; the 510 bytes of the patch follow at `0x10`. The message is
exactly 527 bytes: the layout fixes the payload length, and `F7` closes the message.

To change the edit buffer instead of a slot, use `SEND_SINGLE` with bank and patch `00 00`. The sound changes at once;
the stored slot keeps its previous content.

== Read a Single bank

Bank D:

#nonum[
```
F0 00 20 29 01 11 01 33 4A 00 00 00 04 00 F7
```
]

The answer is 128 `STORE_SINGLE` messages, patch `00` to `7F`, 527 bytes each, 67,456 bytes in total. The sequence starts
with the message for patch `00` and ends with the message for patch `7F`.

== Read the current Multi patch

#nonum[
```
F0 00 20 29 01 11 01 33 42 00 00 00 00 00 F7
```
]

The answer is a `SEND_MULTI` message of 1039 bytes. The 1022 bytes of the Multi patch start at message offset `0x10`.

== Read a stored Multi patch

Bank 1, patch 0:

#nonum[
```
F0 00 20 29 01 11 01 33 43 00 00 00 01 00 F7
```
]

The answer is a `STORE_MULTI` message with the same bank and patch.

== Read a Multi bank

Bank 1:

#nonum[
```
F0 00 20 29 01 11 01 33 4B 00 00 00 01 00 F7
```
]

The answer is 128 `STORE_MULTI` messages, 1039 bytes each, 132,992 bytes in total.

== Read the global settings

#nonum[
```
F0 00 20 29 01 11 01 33 44 00 00 00 00 00 F7
```
]

The answer is a `SEND_SETTINGS` message of 527 bytes. The 512-byte block starts at message offset `0x0E`; the documented
settings start at block offset `0x02`.

== Write the global settings

Send the block back with `SEND_SETTINGS`:

#nonum[
```
F0 00 20 29 01 11 01 33 04 00 00 00 00 00 <512 bytes> F7
```
]

The block is applied when it is received. The 2 filler bytes at the start of the block are `00 00`.

== Read a user waveform

Wavetable 4, slot 1:

#nonum[
```
F0 00 20 29 01 11 01 33 46 00 00 04 01 00 F7
```
]

The answer is a `SEND_WAVE` message of 531 bytes. The wavetable number and the slot are in the payload at message offsets
`0x0E` and `0x0F`; the 256 samples start at `0x12`.

== Read a wavetable name

User 2, index `0x41`:

#nonum[
```
F0 00 20 29 01 11 01 33 47 00 00 41 00 00 F7
```
]

The answer is a `SEND_WAVE_NAME` message of 23 bytes, with the index in the payload and 7 ASCII characters.

== Write a user wavetable

Send the 5 frames of wavetable 4, one per slot:

#nonum[
```
F0 00 20 29 01 11 01 33 06 00 00 00 00 00 04 00 <2 control bytes> <512 sample bytes> F7
F0 00 20 29 01 11 01 33 06 00 00 00 00 00 04 01 <2 control bytes> <512 sample bytes> F7
F0 00 20 29 01 11 01 33 06 00 00 00 00 00 04 02 <2 control bytes> <512 sample bytes> F7
F0 00 20 29 01 11 01 33 06 00 00 00 00 00 04 03 <2 control bytes> <512 sample bytes> F7
F0 00 20 29 01 11 01 33 06 00 00 00 00 00 04 04 <2 control bytes> <512 sample bytes> F7
```
]

Then send the name and the commit:

#nonum[
```
F0 00 20 29 01 11 01 33 07 00 00 00 00 00 04 <7 ASCII bytes> F7
F0 00 20 29 01 11 01 33 49 00 00 04 00 00 F7
```
]

The commit is the last step: it rebuilds the wavetable, and the engine uses the 5 stored frames.

== Identity

#nonum[
```
F0 7E 7F 06 01 F7
```
]

The answer is the Universal identity reply of #cref(<chap-frames>). It carries the 4 firmware digits; the build number
is a separate value.

== Tuning table

Request tuning table 0:

#nonum[
```
F0 7E 00 08 00 00 F7
```
]

The answer is a 408-byte MTS bulk dump. Its checksum follows the MTS rule; the Summit patch messages use their own
framing.

== Update header

The header of an update file whose version digits are `2`, `1`, `2` and `6`:

#nonum[
```
F0 00 20 29 00 71 01 33 00 00 02 01 02 06 F7
```
]

The 4 version digits are `02 01 02 06`. The message is sent once, before the blocks `72` and `73`. This is an update
message: its command sits after `00` instead of the Summit product prefix.

== A copy from one slot to another

To copy a patch from bank A patch 10 to bank B patch 20:

1. Read bank A patch 10 with `GET_STORED_SINGLE`.
2. In the answer, change the bank byte at `0x0C` to `02` and the patch byte at `0x0D` to `14`.
3. Send the message with `STORE_SINGLE`.

The payload stays the same. A copy of a Multi patch follows the same 3 steps with `GET_STORED_MULTI` and
`STORE_MULTI`, and the bank and patch at `0x0C` and `0x0D`.

== A backup

A complete backup reads:

- The 4 Single banks, with 4 `GET_SINGLE_BANK` requests.
- The 4 Multi banks, with 4 `GET_MULTI_BANK` requests.
- The global settings, with `GET_SETTINGS`.
- The 10 user wavetables, with 5 `GET_WAVE` requests each.
- The 10 user wavetable names, with 10 `GET_WAVE_NAME` requests.

The messages of a bank are stored as they arrive. The 5 frames of a user wavetable are stored together with the name and
the wavetable number: the wavetable number in the message identifies the wavetable when the frames of several wavetables
are interleaved.
