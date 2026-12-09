# M-Audio Venom Sysex Format Reference

Orange book of `books/`, id `m-audio-venom`, text in English, PDF
`m-audio-venom-sysex-guide.pdf`.

## Specificity: a community specification

The protocol of the book comes from the *Venom SysEx* specification for firmware *1.15.4-3904*. The
book restates that specification, adds the message layouts and organises the parameter maps for
implementers.

The history chapter uses public sources: the M-Audio Venom legacy page, the MatrixSynth interview
with Taiho Yamada and the M-Audio Wikipedia article. It presents the Venom as the last Alesis
synthesizer, designed by Alesis engineers under the Avid and M-Audio names. The chapter keeps a
historical distance: it does not paraphrase the Taiho Yamada interview, and it has no separate
*Source* section.

The Hardware chapter uses the M-Audio Venom legacy page and the Venom User Guide for the front and
rear product photos, the connectors and the 2 USB MIDI ports. The mainboard photo comes from a
public teardown; the Dream DSP photo is credited to the author. The *Venom Synth* /
*Venom MIDI* distinction is a prerequisite for every SysEx operation.

The Hardware chapter states the CPU, memory, USB and audio facts as the machine's architecture. It
does not cite the control program, the driver package or the analysis; uncertain points go in a
caveat.

## Files

| File | Content |
|------|---------|
| `main.typ` | Entry point, `init`, orange theme `#D97A24`, `include` of the parts |
| `lib.typ` | Chapter helpers (`ptable`, `head`, `kfigure`, `cref`, `frame`, `byte-ruler`, `block-encoding-figure`, `caveat`) |
| `part1-overview.typ` | Part I, chapter 1: the data model, the scope, the conventions |
| `part1-history.typ` | Chapter 2: the Alesis lineage, the instrument, the design and the end of the line |
| `part1-hardware.typ` | Chapter 3: the rear panel and its photo, the mainboard, the 2 USB MIDI ports, the control CPU, the DSP and sound data, the USB interfaces, the audio path, the front panel |
| `part1-frames.typ` | Chapter 4: the message, the 9 commands, the lengths, the identity |
| `part1-encodings.typ` | Chapter 5: the 8-to-7 packing, the checksum, the 14-bit values, the names |
| `part1-addressing.typ` | Chapter 6: the data types, the edit buffers, the banks, recall and store |
| `part2-single.typ` | Part II, chapter 1: the 199-byte Single block, the regions, the name |
| `part2-envelopes-oscillators.typ` | Chapter 2: the 3 envelopes, the oscillator settings, the 3 oscillators |
| `part2-lfos-modulation.typ` | Chapter 3: the 3 LFOs and the 16 modulation routes |
| `part2-filter-voice.typ` | Chapter 4: the glide, the filter, the voice and the channel strip |
| `part2-tone-dynamics.typ` | Chapter 5: the EQ, the tremolo, the insert effects, the decimator |
| `part2-reverb-master.typ` | Chapter 6: the reverb, the delay, the mixer and the master EQ |
| `part3-multi.typ` | Part III, chapter 1: the 173-byte Multi, the parts, the shared effects |
| `part3-multi-parts.typ` | Chapter 2: the 4 parts and their Single blocks |
| `part3-global.typ` | Chapter 3: the 20-byte global block |
| `part4-arp-header.typ` | Part IV, chapter 1: the 20-byte Arp header |
| `part4-arp-pattern.typ` | Chapter 2: the 1024-byte Arp pattern |
| `part4-transfers.typ` | Chapter 3: the ACK, NAK and Cancel handshake |
| `part4-examples.typ` | Chapter 4: complete messages for the common operations |
| `part4-cautions.typ` | Chapter 5: the points that damage data or lose a transfer |
| `assets/venom-front.jpg` | Front view in Overview, from the M-Audio Venom legacy page |
| `assets/venom-rear.jpg` | Rear panel in Hardware, from the M-Audio Venom legacy page |
| `assets/venom-mainboard.jpg` | Mainboard in Hardware, from a public teardown |
| `assets/dream-sam5704b.jpg` | Dream SAM5704B DSP in Hardware |
| `assets/taiho-yamada.jpg` | Taiho Yamada at the 2012 NAMM Show, in History, from MatrixSynth |
| `assets/venom-purple.png` | The purple prototype in History, from MatrixSynth |

## Parts and chapters

| Part | Chapters |
|------|----------|
| I. The instrument and its protocol | 1 Overview, 2 History, 3 Hardware, 4 MIDI Protocol, 5 Value encodings, 6 Addressing and edit buffers |
| II. The Single patch | 1 Single patch block, 2 Envelopes and oscillators, 3 LFOs and the modulation matrix, 4 Filter and voice, 5 Tone and dynamics, 6 Reverb, delay and master |
| III. The Multi and the global blocks | 1 Multi block, 2 Multi parts, 3 Global settings |
| IV. Arpeggiator and transfers | 1 Arp header, 2 Arp pattern, 3 Block transfers, 4 Complete messages, 5 Cautions |

Chapter 1 of part II establishes the block model; the following chapters refer to it and do not
explain it again.

## Vocabulary

- *Single patch*: the sound of 1 part, 199 bytes, 4 banks of 128.
- *Multi*: the 4-part setup, 173 bytes, 2 banks of 128.
- *part*: 1 slot of the Multi; it plays 1 Single patch.
- *Arp header*: the 20 bytes that describe the arpeggiator of 1 sound.
- *Arp pattern*: the 1024 bytes of note, controller and pitch-bend events.
- *effects block*: the 30 bytes of reverb, delay, mixer and master EQ.
- *edit buffer*: the working area, divided into 18 selectors; a *bank* is a stored location.
- *parameter offset*: the 14-bit identifier of 1 parameter, carried by `a2` and `a3`.
- *dump index*: the position of a byte in the unpacked block.
- *command name*: `CMD_*` for a request or an action, `DMP_*` for a data dump, `MSG_*` for a service
  message.

## Rules specific to this book

- The history chapter cites the M-Audio Venom legacy page, the MatrixSynth interview with Taiho
  Yamada and the M-Audio Wikipedia article. It presents the Venom as the last Alesis synthesizer. It
  keeps a historical distance from the interview and never presents the history as protocol
  documentation.
- Every parameter table gives the parameter offset and the dump index. The 2 columns are
  independent; the offset is an identifier, not a position in the block.
- Commands are named in prose (`CMD_READ`, `DMP_DATA`, `MSG_ACK`); their code (`01`, `02`, `7F`)
  appears only in the table that lists the codes.
- A field marked *Off/On* is a byte: `0` to `63` is Off, `64` to `127` is On.
- The bank of a message is 1-based; `PartMap [PARTn].Bank` is 0-based. State the conversion once, in
  the Addressing chapter.
- The Single block is 199 bytes and the Global block 20 bytes: the reserved bytes belong to the
  block.
- The last 20 bytes of a Single patch are an Arp header. Translate a header field into the Single by
  adding `0x0132` to the offset and `179` to the dump index.
- A Multi part is a complete Single block. Never describe it as a fragment of the Multi.
- The source and destination codes of the modulation matrix are not enumerated in the specification.
  The book gives their ranges and does not invent names.
- The examples use device ID `7F`. A real device ID replaces it in the same position.
- The orange theme uses `#D97A24` and its own seed (`themes.orange.seed: 389`); do not reuse a seed
  from another book.
