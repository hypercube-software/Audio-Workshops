# Novation Summit Sysex Format Reference

Azure book of `books/`, in `novation-summit/`, text in English, PDF
`novation-summit-sysex-guide.pdf`. This file does not repeat what `books/AGENTS.md` says (layout,
theme, artwork, compilation): it only describes what is specific to this book.

```powershell
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=novation-summit" package
```

## Specificity: no official documentation

Novation publishes no SysEx specification for the Summit. The book relies on the community
spreadsheet *Summit SysEx* attributed to **SerErris**, published on Gearspace:

<https://docs.google.com/spreadsheets/d/1l2pmChldan5rKX16_9F1Q6kN67XePRF1hlxebOXR3lk/edit?gid=241618355#gid=241618355>

The Overview chapter cites that work in the preamble and thanks it. Never present the content as
Novation documentation, and never remove the source mention.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, azure theme `#1A4B7F`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `frame`, `caveat`) |
| `part1-overview.typ` | Part I, chapter 1: the instrument, the absence of official documentation, the source, the scope, the conventions |
| `part1-hardware.typ` | Chapter 2: the FPGA and its 48 NCOs, the Cortex-M, the analog filters |
| `part1-frames.typ` | Chapter 3: the frame, the 17 commands, the requests, the banks, the identity |
| `part1-encodings.typ` | Chapter 4: the 8-bit encoding, the 14-bit sample encoding, the interleaving, the control word |
| `part2-layout.typ` | Part II, chapter 1: the 510 bytes, the name, the voice, the common oscillator settings |
| `part2-oscillators.typ` | Chapter 2: the 3 oscillators, the wavetable selection, the mixer |
| `part2-filter-envelopes.typ` | Chapter 3: the filter, the pan and spread, the 3 envelopes, loop and delay |
| `part2-lfos.typ` | Chapter 4: LFO 1 and 2, LFO 3 and 4, the sync divisions |
| `part2-effects.typ` | Chapter 5: distortion, routing, delay, reverb, chorus |
| `part2-arp.typ` | Chapter 6: clock, arpeggiator, arp chance |
| `part2-animate.typ` | Chapter 7: animate holds and envelope times |
| `part2-modulation.typ` | Chapter 8: the 16 mod matrix slots and the 4 FX slots |
| `part2-patch-params.typ` | Chapter 9: tuning table, dual filter, audio input, FM oscillators |
| `part3-multi.typ` | Part III, chapter 1: the 1022-byte Multi, Part A, Part B, the mode fields |
| `part3-settings.typ` | Chapter 2: the 512-byte settings block, the 43 documented parameters |
| `part4-remote.typ` | Part IV, chapter 1: the CCs and NRPNs, the CC pairs, the 3 large tables |
| `part4-wavetables.typ` | Chapter 2: the 70 wavetables, the 10 user wavetables, the write procedure |
| `part4-tuning-firmware.typ` | Chapter 3: the MIDI Tuning Standard and the update container |
| `part4-enumerations.typ` | Part V, chapter 1: the 13 shared value tables |
| `part4-examples.typ` | Part V, chapter 2: the complete frames of the common operations |
| `assets/` | Picture of the device in Overview (create the directory if needed) |

The header comment of `main.typ` repeats this list: keep the 2 in sync.

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The Summit protocol | 1 Overview, 2 The hardware, 3 MIDI frames, 4 Value encodings |
| II. The single patch | 1 Patch layout, 2 Oscillators and mixer, 3 Filter, voice and envelopes, 4 LFOs, 5 Effects, 6 Arpeggiator, 7 Animate, 8 Modulation, 9 Additional patch parameters |
| III. The multi patch and the settings | 1 Multi patch, 2 Global settings |
| IV. Remote control and system messages | 1 CC and NRPN, 2 Wavetables, 3 Tuning and firmware |
| V. Reference and examples | 1 Enumerations, 2 Requests examples |

Chapter 1 of part II establishes the patch model; the following chapters refer to it and do not
explain it again.

## Helpers of `lib.typ`

| Helper | Usage |
|--------|-------|
| `ptable(..)` | Parameter table, 8.5pt body, grey header. Same arguments as `table` |
| `head(..)` | Header row of a `ptable` |
| `kfigure(..)` | Unbreakable `figure`: the caption stays with the table. For small tables |
| `cref(<label>)` | Cross-reference to a chapter of another part: prints "Part III, chapter 1", remains clickable |
| `frame(figure, ..fields)` | Bytefield with its colour legend |
| `caveat(body)` | Warning box for a field whose semantics are not established |

A large table can break across 2 pages: it remains in an ordinary `figure`. A small table whose
caption must stay attached goes in `kfigure`.

## Vocabulary

- *Single patch*: the sound of one part, 510 bytes, 4 banks of 128.
- *Multi patch*: the 2 parts A and B, 1022 bytes, 4 banks of 128.
- *settings*: the 512-byte global block; the 43 documented parameters start at `0x02`.
- *edit buffer*: the working area; a *slot* is a bank location.
- *user wavetable*: 5 slots of 256 samples, 10 wavetables.
- *command name*: the Summit has no official names; the book defines 17 of them in the MIDI frames
  chapter, and those names are the reference (`SEND_SINGLE`, `GET_WAVE`, `COMMIT_WAVE`…).

## Rules specific to this book

- The preamble must always say that Novation publishes no SysEx specification and cite the
  spreadsheet attributed to SerErris. This is an explicit request from the repository author.
- Patch offsets are relative to the 510-byte block. For a frame, add `0x10`; for the 512-byte
  internal record, add 2. The book says it at the start of part II and does not repeat it in every
  table.
- 2-byte fields use the 8-bit encoding of chapter 3. Never give their decimal value when it is
  meaningless: give the parameter meaning (`0x40 00` = 0) or the 2 bytes.
- Commands are named in prose (`SEND_WAVE`, `COMMIT_WAVE`); their code (`06`, `49`) appears only in
  the tables that list the codes.
- A frame already drawn in the MIDI frames chapter is not drawn again elsewhere: the chapter that
  discusses it refers to it with `cref`.
- The 3 lists of sync rates (arp, LFO, delay) are never merged: they start at different values and
  the same code does not have the same meaning in the 3.
- The Multi patch does not repeat the 510 synthesis bytes of Part A: it describes the mode fields and
  refers to the Patch layout chapter for the synthesis parameters.
- The examples chapter gives frames that are real or built from the layouts; a frame marked
  `<510 bytes>` is never copied in full into the prose.
- The azure theme uses `#1A4B7F` as background and its own seed (`themes.azure.seed: 137`); do not
  reuse a seed from another book.
