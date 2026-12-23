#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Checksums and banks", l: "chap-checksums")

The MiniNova computes a 32-bit checksum over a patch or over a bank of 128 patches. The value travels in a 5-byte field of a 19-byte message. 2 messages exist: the *per-patch checksum* and the *bank checksum*.

== The 19-byte checksum messages

#figure(
  frame(
    bytefield(
      bpr: 152,
      byte-ruler(19),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[cmd],
      bytes(2, fill: l_orange)[09 04],
      bytes(1, fill: l_orange)[bank],
      bytes(1, fill: l_orange)[prog],
      bytes(5, fill: l_green)[checksum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SEND_PATCH_CHECKSUM or STORE_PATCH_CHECKSUM]),
    (l_orange, [arguments: a0 = 09, a1 = 04, a2 bank, a3 program]),
    (l_green, [5-byte checksum]),
  ),
  caption: [The SEND_PATCH_CHECKSUM and STORE_PATCH_CHECKSUM messages],
)

A per-patch checksum message uses `SEND_PATCH_CHECKSUM` or `STORE_PATCH_CHECKSUM`, with the Chk bit of the subcode set (@fig-patch-command).

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Message offset*], [*Size*], [*Field*], [*Meaning*]),
    [`0x00`], [1], [`F0`], [Start of SysEx],
    [`0x01` to `0x06`], [6], [`00 20 29 03 01 7F`], [Header],
    [`0x07`], [1], [Command code], [`SEND_PATCH_CHECKSUM` or `STORE_PATCH_CHECKSUM`],
    [`0x08`], [1], [Subcode], [Chk bit set, other bits echoed],
    [`0x09`], [1], [`a0`], [`09`],
    [`0x0A`], [1], [`a1`], [`04`],
    [`0x0B`], [1], [`a2`], [Bank: `00` for the edit buffer, `01` to `03` for a bank],
    [`0x0C`], [1], [`a3`], [Program: `00` to `7F`],
    [`0x0D` to `0x11`], [5], [Checksum], [4+7+7+7+7 split of a 32-bit word],
    [`0x12`], [1], [`F7`], [End of SysEx],
  ),
  caption: [The fields of the per-patch checksum message],
)

#figure(
  frame(
    bytefield(
      bpr: 152,
      byte-ruler(19),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[cmd],
      bytes(2, fill: l_orange)[09 04],
      bytes(1, fill: l_orange)[bank],
      bytes(1, fill: l_orange)[00],
      bytes(5, fill: l_green)[checksum],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command SEND_BANK_CHECKSUM]),
    (l_orange, [arguments: a0 = 09, a1 = 04, a2 bank, a3 = 00]),
    (l_green, [5-byte checksum]),
  ),
  caption: [The SEND_BANK_CHECKSUM message],
)

A bank checksum message uses `SEND_BANK_CHECKSUM` in response to a `GET_BANK` request with the bank checksum flag of @fig-bank-subcode set. Its subcode echoes the request subcode; its arguments are `a0 = 09`, `a1 = 04`, `a2` = bank and `a3 = 00`; bytes `0x0D` to `0x11` carry the 5-byte value.

A checksum write sent to the instrument with `SEND_PATCH_CHECKSUM` or `STORE_PATCH_CHECKSUM` is ignored: a patch write requires the Chk bit of @fig-patch-command clear. To verify a checksum, request it back with `GET_PATCH_CHECKSUM` or `GET_STORED_PATCH_CHECKSUM`.

== The algorithm

The checksum is computed over the 128 *little-endian* 32-bit words of the block that starts at message offset `0x0D`. The first word of each patch is masked with `0x7F7F0000` and receives `0x2A00` in place of the MIDI prefix. Each word is then transformed by rotating its 4 7-bit fields:

#nonum[
```
def transform(w):
    r  = (w >> 24) & 0x7F
    r += (w & 0x7F0000) >> 8
    r += (w & 0x7F00) << 8
    return (((w & 0x7F) << 24) + r) & 0xFFFFFFFF

def checksum(patches):
    acc = 0
    for msg in patches:
        for i in range(128):
            w = int.from_bytes(msg[13 + 4*i:17 + 4*i], "little")
            if i == 0:
                w = (w & 0x7F7F0000) + 0x2A00
            prev = acc
            acc = (acc + transform(w)) & 0xFFFFFFFF
            if prev > acc:            # carry correction
                acc = (acc + 1) & 0xFFFFFFFF
    return acc
```
]

Passing 1 patch gives its per-patch checksum; passing the 128 patches of a bank gives the bank checksum. The 5-byte output is the 4+7+7+7+7 split of #cref(<chap-encodings>).

== Measured values

#figure(
  kfigure(
    ptable(
      columns: (auto, auto),
      head([*Object*], [*Checksum*]),
      [Stored patch A01], [`0xE9E676C4`],
      [Edit buffer, example], [`0x14737C39`],
      [Bank A], [`0xB6FD1BFB`],
      [Bank B], [`0x5F6A0DCC`],
      [Bank C], [`0x34635FAB`],
    ),
    caption: [Measured checksum values],
  ),
)

The edit buffer value changes with the working patch; `0x14737C39` is the value of the `JonnaBells` edit buffer captured in December 2026. The 3 bank checksums cover the 128 patches of each bank and were recomputed from the bank dumps.

== Bank operations

#figure(
  frame(
    bytefield(
      bpr: 112,
      byte-ruler(14),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 29],
      bytes(3, fill: l_gray)[03 01 7F],
      bytes(2, fill: l_blue)[cmd],
      bytes(2, fill: l_orange)[00 00],
      bytes(1, fill: l_orange)[bank],
      bytes(1, fill: l_orange)[00],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_gray, [F0, 00 20 29, 03 01 7F, F7]),
    (l_blue, [command GET_BANK]),
    (l_orange, [arguments: a2 = bank]),
  ),
  caption: [The GET_BANK request],
)

`GET_BANK` uses its subcode byte as a flag byte (@fig-bank-subcode):

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(5, fill: l_gray)[—],
      bits(1, fill: l_purple)[Bnk],
      bits(1, fill: l_orange)[Per],
      bits(1, fill: l_blue)[All],
    ),
    (l_gray, [unused]),
    (l_purple, [Bank checksum]),
    (l_orange, [Per-patch checksum messages instead of patch messages]),
    (l_blue, [All 3 banks; clear selects a bank from a2]),
  ),
  caption: [The GET_BANK subcode byte],
) <fig-bank-subcode>

#figure(
  kfigure(
    ptable(
      columns: (0.85fr, 1.35fr, 1.05fr, 1.8fr, 0.85fr),
      head([*Subcode*], [*Operation*], [*`a2`*], [*Answer*], [*Size*]),
      [`20`], [Single-bank patch dump], [`00` / `01` to `02`], [128 × 526-byte `STORE_PATCH` messages], [67 328 bytes],
      [`21`], [All-bank patch dump], [ignored], [384 × 526-byte `STORE_PATCH` messages], [201 984 bytes],
      [`22`], [Single-bank per-patch checksums], [`00` / `01` to `02`], [128 × 19-byte `STORE_PATCH_CHECKSUM` messages], [2 432 bytes],
      [`23`], [All-bank per-patch checksums], [ignored], [384 × 19-byte `STORE_PATCH_CHECKSUM` messages], [7 296 bytes],
      [bank checksum flag], [Bank checksum], [`00` / `01` to `03`], [1 × 19-byte `SEND_BANK_CHECKSUM` message], [19 bytes],
    ),
    caption: [The bank operations],
  ),
)

The flags do not combine freely. When the bank checksum flag is set, it overrides the per-patch and all-bank flags, and the reply is a single `SEND_BANK_CHECKSUM` message whose subcode echoes the request.

A bank selector of `00` is read as bank `01`. A single-bank dump works for banks `01` and `02`, while a request for bank `03` alone returns no message. Bank C is therefore retrieved with the all-bank flag (`21`). The bank checksum accepts `a2 = 01` to `04`; bank `04` is not documented and returns a checksum without a patch bank. Reading `a2 = 04` yields a 526-byte patch filled with `0x7F`, and writing to that bank is rejected.

The answer to a dump is a bare stream of messages: one per program, in order from `00` to `7F`. It has no bank header and no trailing checksum; each message is a complete frame with its own `F0` and `F7`.
