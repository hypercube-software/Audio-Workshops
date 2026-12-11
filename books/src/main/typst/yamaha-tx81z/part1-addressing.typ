#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Modes", l: "chap-addressing")

The protocol has no general address space. Each memory block is named by its *format* byte or by its ASCII
header, and a memory block's destination follows from its command and from the instrument's mode.

== Single and Performance

The instrument has 2 modes:

- *Single* mode plays 1 voice with 8 notes of polyphony.
- *Performance* mode plays up to 8 instruments, each with its own receive channel, voice, note
  limits, volume and output assignment.

A program change selects a memory, and the type of that memory decides the mode: a voice selects
Single mode, a performance selects Performance mode. The mode follows the selection: the instrument
offers *no mode command*.

A memory's type follows its number: I1–I32 and A1–D32 are voices, PF1–PF24 are performances, and
the program change table gives the memory that each slot selects. The instrument reports no mode in
its messages: a host knows it from the program changes it sends, and the front panel shows the
selected memory.

The mode matters for the selected memory and for the sound; a transfer names its target itself. The
*format* byte or the ASCII header names the block that a request asks for and a bulk carries, and a parameter change
selects its buffer with its subgroup (`10` and `11` for the voice, `00` for the performance). `STORE`
is the case that depends on the selection: it writes the edit buffer to the selected memory, so the
host that sends it must know the memory it selected.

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

The memories split in 2 groups:

- *Factory voices*: 128 ROM voices, read-only; a program change loads one into the edit buffer.
- *User memories*: 32 voices and 32 performances, written by `STORE` and by the bulks when `MLOCK`
  is 0.

The 32 performances split in 2 groups:

- *Internal performances*: 24, written by `STORE` and by the PMEM bulk.
- *Initial performances*: 8, read-only; a write to their slot in the PMEM bulk is ignored.

== Program change maps

The instrument has no Bank Select: a program change carries 1 number, from 0 to 127, and the
instrument reads it as an entry of its program change table.

- *Factory map*: the 128 entries cover the memories I, A, B and C; the D bank and the performances
  stay outside.
- *Custom map*: reaching the D bank or the performances takes entries from I, A, B and C, and the
  bulk `LM  8976S1` writes the map.

#cref(<chap-program-table>) gives the entry and the factory map.

== The edit buffers

The instrument keeps 2 working areas.

- The *voice edit buffer* receives VCED and ACED. `CMD_PARAM` with subgroup `10` writes it.
- The *performance edit buffer* receives PCED. `CMD_PARAM` with subgroup `00` and a parameter number from 0 to 109 writes it.

The 2 buffers are independent. Loading a voice fills the voice buffer; loading a performance fills
the performance buffer. The system block, the effect block, the micro-tuning tables and the program
change table are separate objects, held in the same protected memory.

== The voice's edit buffers

Receiving a VCED block alone initialises the ACED buffer with its default values. Receiving an ACED
block alone leaves the VCED buffer untouched. The 2 memory blocks describe a voice together: a backup of a
voice reads both, and a restore writes both.

Selecting a voice in Single mode makes the instrument emit the corresponding VCED and ACED blocks.
The pair is therefore the edited voice's exchange form.

== Dump requests and the current mode

A dump request names a memory block, not a memory address: the VCED and VMEM formats return the edit buffer or the
whole voice memory, and the PCED and PMEM headers return the performance memory blocks. The stored voice
memory is a single VMEM bulk of 32 voices; the protocol has no request for a stored voice by number.

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Request*], [*Answer*], [*Content*]),
    [`F0 43 2n 03 F7`], [`CMD_BULK` format `03`], [The voice edit buffer, 93 bytes],
    [`F0 43 2n 04 F7`], [`CMD_BULK` format `04`], [The voice memory's 32 voices, 4096 bytes],
    [`F0 43 2n 7E LM  8976AE F7`], [`CMD_BULK` header `AE`], [The edit buffer's 23 ACED bytes],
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

== A memory block's destinations

A bulk written to the instrument updates the edit buffer, or the stored memory, according to the memory block:

- VCED and ACED write the voice edit buffer.
- PCED writes the performance edit buffer.
- VMEM replaces the voice memory's 32 voices.
- PMEM replaces the 24 internal performances.
- The system, effect, micro-tuning and program change memory blocks write their own memory.

`CMD_PARAM` writes the edit buffer that its subgroup selects. The instrument stores the edit
buffer in a memory when it receives `STORE`, from the front button or from the remote switch.
