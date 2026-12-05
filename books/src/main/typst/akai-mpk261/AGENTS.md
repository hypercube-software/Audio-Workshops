# AKAI MPK-261 Sysex and Memory Reference

Green book of `books/`, text in English (like the 2 other books), PDF
`akai-mpk-261-sysex-guide.pdf`. This file does not repeat what `books/AGENTS.md` says (layout, theme,
artwork, compilation): it only describes what is specific to this book.

```powershell
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=akai-mpk261" package
```

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `kfigure`, `cref`, `caveat`) |
| `part1-overview.typ` | Part I, chapter 1: the device, the scope of the book, the conventions |
| `part1-hardware.typ` | Chapter 2: the STM32, the flash board, the main board |
| `part1-protocol.typ` | Chapter 3: the 4 MIDI ports, the commands of the 2 memories and of the OS |
| `part1-memory.typ` | Chapter 4: the 3 memories, RAM and flash memory, the 2 address spaces, the control matrices, the parameters outside the matrices (preset head, keyboard/split/pedals, global settings) |
| `part1-sysex.typ` | Chapter 5: the frame, the size, the absence of a checksum |
| `part1-inquiry.typ` | Chapter 6: device inquiry, identity reply, device ID |
| `part1-edit-cmds.typ` | Chapter 7: commands of the 2 edit buffers |
| `part1-flash-cmds.typ` | Chapter 8: commands of the flash memory |
| `part1-firmware.typ` | Chapter 9: update mode, the frames that must never be sent |
| `part2-global.typ` | Part II, chapter 1: the 377 bytes of the global settings, device ID, live states |
| `part2-store.typ` | Chapter 2: `SGLOB`, the 20 persisted bytes, the save procedure |
| `part3-layout.typ` | Chapter 1: the comparison of the 2 memory layouts, the 2 addresses, the 2 complete tables (field by field), the transport type, the time division, the arpeggiator pattern in its 2 encodings |
| `part3-controls.typ` | Chapter 2: the warning about the 2 memory layouts in 1 table, the banks, DAW, switches, faders, knobs, pads, keystroke codes, channel encoding |
| `part3-examples.typ` | Chapter 3: writing 1 control, writing 1 colour |
| `assets/` | Screenshots and board picture |

The header comment of `main.typ` repeats this list: keep the 2 in sync.

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The MPK-261 protocol | 1 Overview, 2 The hardware, 3 MIDI Protocol, 4 Memory, 5 SysEx messages, 6 Device inquiry, 7 Edit buffer commands, 8 Flash memory commands, 9 Firmware update |
| II. Global settings | 1 System settings, 2 Saving the global settings |
| III. The preset | 1 Memory layout, 2 Controls, 3 Examples |

Chapter 1 establishes the memory model; the following chapters refer to it and do not explain it
again.

## Helpers of `lib.typ`

| Helper | Usage |
|--------|-------|
| `ptable(..)` | Parameter table, 8.5pt body, grey header. Same arguments as `table` |
| `head(..)` | Header row of a `ptable` |
| `kfigure(..)` | Unbreakable `figure`: the caption stays with the table. For small tables |
| `cref(<label>)` | Cross-reference to a chapter of another part: prints "Part III, chapter 1", remains clickable |
| `caveat(body)` | Warning box for a field whose semantics are not fully established |

A large table can break across 2 pages: it remains in an ordinary `figure`. A small table whose
caption must stay attached goes in `kfigure`.

## Vocabulary

- *edit buffer*: an area of RAM where a group of settings is edited. The device has **2** of them,
  the global edit buffer and the preset edit buffer. The number is never deduced from command names:
  a request/write pair does not mean a single edit buffer. The book calls *the edit buffer* the one of
  the preset.
- *user preset*: a preset slot stored in flash memory.
- *memory space*, never `space` alone.
- *flash memory*, never `flash` alone: "not read from the flash memory", not "not read from the flash".

## Command names

The book names each command after the operation it performs. Those names are the reference: a chapter
that draws a frame writes them as-is.

| Name | Code | Name | Code |
|------|------|------|------|
| `WPRESET` | `10` | `ACKG` | `38` |
| `ACKW` | `11` | `ACKE` | `39` |
| `QPRESET` | `12` | `ACKP` | `3A` |
| `QGLOB` | `20` | `XFER` | `70` |
| `QEDIT` | `21` | `UPDATE` | `72` |
| `WGLOB` | `30` | `OSCHECK` | `76` |
| `WEDIT` | `31` | `OSSUM` | `77` |
| `PPRESET` | `32` | `CONTRAST` | `7A` |
| `FIELD4` | `78` | `SGLOB` | `7B` |
| `SERIAL` | `79` | | |

The published table is the *Commands* section of the Overview chapter: the 2 lists must agree.

## Rules specific to this book

- A figure caption names the command it draws: `QGLOB: reading 1 byte of the global edit buffer`.
  When a figure shows a write and the answer to the corresponding request, the caption says so:
  `WEDIT: a write to the preset edit buffer, and the answer to QEDIT`.
- A request and its answer share the same frame: a single figure for the pair, never 2 drawings of
  the same format.
- A frame already drawn in the commands chapter is not drawn again elsewhere: the chapter that
  discusses it refers to it with `cref`.
- A constant field carries its value in the *Range* column, and its *Description* says
  `Unknown constant` when the meaning is not established; the row never has 2 empty columns.
- Enumerated values (time division, channel encoding) live in a single section, labelled
  (`<time-division>`, `<channel-encoding>`); the tables refer to it with `@`, they never say "same
  values as".
- The arpeggiator pattern has 2 sub-sections, one per encoding, each with its bytefield: 1 byte per
  step in the edit buffer, 1 bit per step in a user preset.
- The *Record name* column prefixes the field with its theme, followed by `:`: `Expression: channel`,
  `Footswitch 1: type`, `Arpeggiator: range`.
- The 2 complete tables of chapter 1 colour each theme across the whole row; `theme-legend` precedes
  each table and the `theme-rows-buffer` / `theme-rows-record` arrays give 1 colour key per row, in
  table order.
