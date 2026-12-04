#import "../common/settings.typ": *

#chapter("The hardware", l: "chap-hardware")

The K2600 is a 48-voice workstation of 1999. Its boards are the CPU board, the DSP board and the audio board, with the power supply and the front panel around them. The chips on those boards set the frame of the format: 48 voices, 4 KDFX buses, 2 sound ROMs and up to 128 MB of sample RAM.

== The 3 processors

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Chip*], [*Part*], [*Role*]),
    [CPU], [`MC68340FE-25B`, 25 MHz], [Operating system, MIDI, SCSI, floppy, display],
    [Voice processor], [4 × `HOBBES VY05293`], [48 voices, filters, envelopes, V.A.S.T. chain],
    [Effects processor], [4 × `LISA VY06514`], [KDFX microcode and delay RAM, 4 buses],
  ),
  caption: [The chips that carry the K2600],
)

=== The CPU

- It is a *Motorola MC68340FE-25B*: a 68k core at 25 MHz, with 2 serial ports, 2 timers and a DMA controller.
- It runs the operating system from *4 MiB of flash*, made of 2 × 1M × 16 chips, and keeps its working data in *1 MiB of SRAM*, made of 2 × 512K × 8 chips.
- A *CR2032* cell keeps the calendar and the battery-backed settings.
- It drives the *SCSI* bus through an `L53C80` controller, the floppy drive through a `GM82C765B`, and the 2 MIDI UARTs.

#figure(
  image("assets/k2600-janis.jpg", width: 78%),
  caption: [The 2 Janis chips (`VLSI YT06688`) on the CPU board, outlined in red#footnote[Photo: Syntaur, syntaur.com.]],
)

=== The voice processors

- The DSP board carries *4 Hobbes* chips. Each one runs a group of voices through the V.A.S.T. chain: pitch, 5 DSP functions, amplitude and panning.
- The CPU board carries *2 Janis B* chips (`VY06688`) for the sample cache and the channel registers.
- The 4 Hobbes chips give the *48 voices* of the instrument. The K2600 allocates them dynamically, so a program with 3 layers uses 3 voices per key.

#figure(
  image("assets/k2600-hobbes.jpg", width: 78%),
  caption: [The Hobbes chip (`VLSI VC5293`)#footnote[Photo: the author, from the Audio-Gears collection.]],
)

=== The effects processor

- The DSP board carries *4 Lisa* chips (`VY06514`, PLCC84). Each one has its own microcode RAM, loaded by the OS with the algorithm of the selected preset.
- The 4 Lisa chips give the *4 buses* of a STUDIO. A bus hosts 1 preset, and a preset names 1 algorithm and its parameters.
- The Lisa chips also own the delay RAM used by the reverbs and the delays.

== Memory chips

- *Flash* holds the operating system: 4 MiB on the CPU board, split in 2 chips.
- *Mask ROM* holds the base sounds: a 64 Mbit `K2501` base ROM and a 32 Mbit `K2600 Piano` ROM.
- *Sample RAM* is optional: 3 SIMM sockets accept up to 128 MB, erased at power-off.
- *PRAM* is the battery-backed area that holds the programs, the setups and the other user objects.

== The firmware

The unit runs OS v4.11, whose image `K26V411A.KOS` is about 1 MiB of 68k code. The OS loads the Lisa microcode, reads the object banks and answers the SysEx commands described in the MIDI Format chapter.

- The 4 Hobbes and the 4 Lisa are tested at power-on by the *VLSI & ZRAM* diagnostic, which writes their registers and reads them back.
- The service manual names the same chips and gives their reference designators, so the board and the format describe the same machine.
