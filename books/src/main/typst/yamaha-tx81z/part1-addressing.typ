#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Addressing and memories", l: "chap-addressing")

The protocol has no general address space. Each block is named by its format byte or by its ASCII
header, and the destination of a block follows from its class and from the mode of the instrument.

== The edit buffers

The instrument keeps 2 working areas.

- The *voice edit buffer* receives VCED and ACED. A parameter change with subgroup `10` writes it.
- The *performance edit buffer* receives PCED. A parameter change with subgroup `00` and a
  parameter number from 0 to 109 writes it.

The 2 buffers are independent. Loading a voice fills the voice buffer; loading a performance fills
the performance buffer. The system block, the effect block, the micro-tuning tables and the program
change table are separate objects, held in the same protected memory.

== The stored memories

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Memory*], [*Number*], [*Content*]),
    [I1–I32], [0–31], [User voices, in RAM],
    [A1–A32], [32–63], [Factory voices, bank A],
    [B1–B32], [64–95], [Factory voices, bank B],
    [C1–C32], [96–127], [Factory voices, bank C],
    [D1–D32], [128–159], [Factory voices, bank D],
    [PF1–PF24], [160–183], [Performances],
  ),
  caption: [The 184 memories],
)

The 128 ROM voices are factory voices: a write to a ROM voice replaces the edit buffer only. The 32
user voices and the 32 performances are writable when `MLOCK` is 0.

The instrument holds 24 internal performances and 8 initial performances. The 8 initial ones are
read-only: a write to their memory in the PMEM bulk is ignored. The 24 internal ones accept a write.

== The 2 edit buffers of the voice

Receiving a VCED block alone initialises the ACED buffer with its default values. Receiving an ACED
block alone leaves the VCED buffer untouched. The 2 blocks describe 1 voice together: a backup of a
voice reads both, and a restore writes both.

Selecting a voice in Single mode makes the instrument emit the corresponding VCED and ACED blocks.
The pair is therefore the exchange form of the edited voice.

== The modes

The instrument has 2 modes:

- *Single* mode plays 1 voice with 8 notes of polyphony.
- *Performance* mode plays up to 8 instruments, each with its own receive channel, voice, note
  limits, volume and output assignment.

A program change selects a memory. The type of that memory decides the mode: a voice selects Single
mode, a performance selects Performance mode. The program change table described in
#cref(<chap-program-table>) redirects the 128 program change numbers to the 184 memories.

== Dump requests and the current mode

A dump request names a block, not a memory: the VCED and VMEM formats return the edit buffer or the
whole voice memory, and the PCED and PMEM headers return the performance blocks. The stored voice
memory is a single VMEM bulk of 32 voices; there is no request for 1 stored voice by number.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Request*], [*Answer*], [*Content*]),
    [`F0 43 2n 03 F7`], [`CMD_BULK` format `03`], [The voice edit buffer, 93 bytes],
    [`F0 43 2n 04 F7`], [`CMD_BULK` format `04`], [The 32 voices of the voice memory, 4096 bytes],
    [`F0 43 2n 7E LM  8976AE F7`], [`CMD_BULK` header `AE`], [The 23 ACED bytes of the edit buffer],
    [`F0 43 2n 7E LM  8976PE F7`], [`CMD_BULK` header `PE`], [The performance edit buffer],
    [`F0 43 2n 7E LM  8976PM F7`], [`CMD_BULK` header `PM`], [The 32 performances],
    [`F0 43 2n 7E LM  8976S0 F7`], [`CMD_BULK` header `S0`], [The system block],
    [`F0 43 2n 7E LM  8976S1 F7`], [`CMD_BULK` header `S1`], [The program change table],
    [`F0 43 2n 7E LM  8976S2 F7`], [`CMD_BULK` header `S2`], [The effect block],
    [`F0 43 2n 7E LM  MCRTE0 F7`], [`CMD_BULK` header `MCRTE0`], [The octave micro-tuning table],
    [`F0 43 2n 7E LM  MCRTE1 F7`], [`CMD_BULK` header `MCRTE1`], [The full micro-tuning table],
  ),
  caption: [The requests and their answers],
)

== The 2 destinations of a block

A bulk written to the instrument updates the edit buffer, or the stored memory, according to the
block:

- VCED and ACED write the voice edit buffer.
- PCED writes the performance edit buffer.
- VMEM replaces the 32 voices of the voice memory.
- PMEM replaces the 24 internal performances.
- The system, effect, micro-tuning and program change blocks write their own memory.

A parameter change always writes the edit buffer of the current mode. The instrument stores the edit
buffer in a memory when it receives STORE, from the front key or from the remote switch.
