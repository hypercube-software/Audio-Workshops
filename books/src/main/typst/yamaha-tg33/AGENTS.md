# Yamaha TG-33 Sysex Format Reference

Violet book of `books/`, id `yamaha-tg33`, text in English, PDF
`yamaha-tg33-sysex-guide.pdf`.

## Specificity: a hybrid generator and 2 message formats

The TG-33 is an AWM + FM generator of 1990. Its native protocol is the *TG33* format, whose bulk
identifier begins with `LM  0012`. The *SY22* format, whose identifier begins with `PK  2203`, is
accepted on reception for voices and converted to the native layout.

A voice takes 587 bytes in a `BULKDMP` `LM  0012VE`; a multi takes 208 bytes in `LM  0012ME`.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, violet theme `#9D5BC4`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `frame`, `byte-ruler`, `caveat`) |
| `part1-overview.typ` | Part I, chapter 1: the instrument, the data model, block and access, the scope, the conventions |
| `part1-history.typ` | Part I, chapter 2: the Prophet VS, the acquisition of Sequential, the vector of the TG-33 |
| `part1-hardware.typ` | Chapter 3: the H8/532, the memories, the 4 GEW5, the DSP, the polyphony |
| `part1-frames.typ` | Chapter 4: the commands, the encoding of the data, the checksum, the messages of each command, the reception |
| `part2-voice.typ` | Part II, chapter 1: The voice block (BULKDMP), the packed stream `000`–`24A`, the `VC` blocks, the hidden parameters (section 1.3) |
| `part2-elements.typ` | Chapter 2: Voice parameters (WPARAM), the effect type, the AWM/FM tone and EG |
| `part2-vector.typ` | Chapter 3: the vector speeds, the 50 LEVEL and DETUNE steps |
| `part4-sy22.typ` | Chapter 4: SY22 voice compatibility, the `AE` and `VM` formats, the conversion |
| `part3-multi-block.typ` | Part III, chapter 1: The multi block (BULKDMP), the packed stream, the channel blocks |
| `part3-multi-params.typ` | Chapter 2: The multi parameters (WPARAM), the common and channel parameters |
| `part3-system-block.typ` | Part IV, chapter 1: The system block (BULKDMP), the 9-byte `SY` |
| `part3-system-params.typ` | Chapter 2: The system parameters (WPARAM), the 2 groups, `EXCLUSIVE ON/OFF` |
| `part4-bulk.typ` | Chapter 3: The BULKDMP command, the 7 types, the requests, the sequence, the assembly |
| `part4-examples.typ` | Chapter 4: complete messages for the common operations |
| `part4-cautions.typ` | Chapter 5: the points that lose a transfer or a value |
| `part4-enums.typ` | Chapter 6: Enumerations, the vector modes, the switch codes, the effect types |
| `assets/tg33-front.jpg` | Front view in Overview, from MatrixSynth |
| `assets/tg33-mainboard.jpg` | Main board in Hardware, from Syntaur |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The instrument and its protocol | 1 Overview, 2 A short history, 3 Hardware, 4 MIDI Protocol |
| II. Voice mode | 1 The voice block (1.3 The Hidden Parameters), 2 Voice parameters, 3 Vector, 4 SY22 voice compatibility |
| III. Multi mode | 1 The multi block, 2 The multi parameters |
| IV. System and transfers | 1 The system block, 2 The system parameters, 3 The BULKDMP command, 4 Complete messages, 5 Cautions, 6 Enumerations |

Chapter 1 of part II establishes the voice block; the following chapters refer to it and do not
explain it again.

## Vocabulary

- *voice*: the sound of 1 part, 587 bytes in a `BULKDMP` `LM  0012VE`.
- *element*: 1 of the 4 generators of a voice; A and C are AWM, B and D are FM.
- *oscillator*: the AWM generator of elements A and C; A and C have 1 oscillator each.
- *operator*: the modulator or the carrier of an FM element; B and D have 2 operators.
- *multi*: the 16-part setup, 208 bytes in a `BULKDMP` `LM  0012ME`.
- *part*: 1 channel of the multi; it plays 1 voice.
- *vector*: the 50-step trajectory of LEVEL or DETUNE recorded from the joystick.
- *packed stream*: the block image carried by a `BULKDMP`, where a byte above `7F` occupies 2 seven-bit bytes.
- *internal image*: the block as it lives in the instrument.
- *identifier*: the 10 ASCII bytes that name the type of a `BULKDMP`, such as `LM  0012VE`.
- *payload size*: the 14-bit value of `hh ll`, equal to `10 + N` for the payload of `N` bytes.

## Rules specific to this book

- *Command names*: the 6 commands are `WPARAM` (write parameter), `VMODE` (vector mode), `SWITCH`
  (switch remote), `BULKDMP` (bulk dump), `QBULKDMP` (bulk dump request) and `TEST` (test code). `Q` marks
  a query; its answer drops the `Q`.
- A voice takes 587 bytes in the message, a multi 208 and the system block 9.
- The `BULKDMP` `LM  0012VC` carries 64 voices as 16 sub-blocks of 4 voices. The first sub-block carries
  the identifier and a payload size of 2358; the 15 following carry 2348 data bytes and a payload size
  of 2348.
- The payload size of a `BULKDMP` is `10 + N`, the 10 identifier bytes included. For the `SY` block, the
  payload size is 19 for 9 data bytes.
- SY22 voices are converted on reception: 574 bytes per voice in `PK  2203AE`, 2296 bytes per group
  of 4 voices in `PK  2203VM`. The SY22 multi block of 1504 bytes is read and ignored.
- The hidden parameters of section 1.3 exist in the voice block only: no `WPARAM`
  address is documented for them.
- The vector step 50 accepts a write through `BULKDMP` only. Steps 1 to 49 accept a `WPARAM`.
- A `WPARAM` carries no checksum; a `BULKDMP` carries 1 checksum over the identifier and the data.
- The examples use device number `0` for `BULKDMP` and `1n` with `n = 0` for `WPARAM`.
- The violet theme uses `#9D5BC4` and its own seed (`themes.violet.seed`); do not reuse a seed from
  another book.
