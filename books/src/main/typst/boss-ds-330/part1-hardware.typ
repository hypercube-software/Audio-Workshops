#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("The hardware", l: "chap-hardware")

The DS-330 is a desktop Sound Canvas module of 1992. Two integrated circuits carry the machine: an 8-bit microcontroller that runs the operating system, and a Roland tone generator that produces the 28 voices. Around them sit the 256 KiB ROM and the RAM.

#figure(
  image("assets/ds330-digital-board.jpg", width: 92%),
  caption: [The DS-330 digital board#footnote[Photo: the author, from the Audio-Gears collection.]],
)

== The 2 chips

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Chip*], [*Part*], [*Role*]),
    [Microcontroller], [Hitachi H8/500], [Operating system, front panel, MIDI, SysEx, memory],
    [Tone generator], [Roland custom], [28 voices, GM/GS sound set, stereo output],
  ),
  caption: [The 2 chips that carry the DS-330],
)

=== The microcontroller

- It is a *Hitachi H8/500*: an 8/16-bit core, big-endian, with a 16-bit address space.
- It runs the operating system from a *256 KiB ROM*, from `0x00000` to `0x3FFFF`. The reset vector at `0x3FFFE` gives the entry point `0x92D1`.
- It scans the front panel, drives the LCD, receives and sends MIDI, and builds the SysEx answers.

=== The tone generator

- It is a *Roland custom tone generator*. The CPU reaches it through a register window at `0xE000` to `0xE07F`, with the bank register set to `0xE0`.
- The window carries the voice parameters and 3 control registers: a register address, a data port and a status port.
- The 28 voices are allocated by the tone generator, and the CPU waits on its status port when it sends a register write.
- The window is write-only from the CPU side: a read of `0xE000` returns a register, not a parameter. This is why the `4F` area of the SysEx map is a trap and not a read path.

== Memory chips

- *ROM* holds the operating system, the 28 voices, the GS tone map and the parameter tables.
- *RAM* holds the current patch, the 16 parts and the system settings, at the base `0x8000`.
- A *backup battery* keeps the RAM content when the unit is powered off.

== The sound set

The DS-330 uses the *Roland GS* sound set, the same family as the SC-55 and the SC-33. The tone map is in the ROM, at `0x30000`, indexed by bank and program. The 30 variations of the module are entries of that map, not separate patches.

The board carries the H8/500, the Roland tone generator, the 256 KiB ROM, the SRAM and the backup battery. The `DS-330 DIGITAL BOARD` silkscreen names the board; the `BOSS` chip next to the tone generator carries the GS sound set.
