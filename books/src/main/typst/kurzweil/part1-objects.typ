#import "../common/settings.typ": *

#chapter("Objects", l: "chap1")
#index("Sectioning")

The following data structures are shared between the PRAM format and the MIDI format. They are the direct transcription of officials .H

== Intonation tables

The type INTONATION_TABLE (103) is defined in *`itbl.h`*. Each one is simply an array of 12 words of 16 bits. Intonation
tables are not really interesting per se, but some of them provide very useful information. The intonation tables 18 to
22 indicate which versions of the objects are installed.

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,

    table.header([*ID*], [*Name*], [*Description*]),

    [18], [`Obj B1.00`], [Base ROM objects version],
    [19], [`Obj O1.00`], [Contemporary objects version],
    [20], [`Obj C1.00`], [Orchestral objects version],
    [21], [`Obj P1.00`], [Stereo Grand objects version],
    [22],
    [`J`],
    [OS version (J = Janis, C = Calvin)\
      K2000 models use OS 1.x and 2.x based on ASIC chip called "Janis"\
      K2500 models use OS 3.x and 4.x based on ASIC chip called "Calvin"],
  ),
  caption: [Kurzweil System Object Versions],
)

== Velocity Maps

A velocity map (type `VELOCITY_MAP`, 104) defines how the incoming key velocity is converted into dynamics. Its content
is an array of 8 bytes. It is defined in *`vmap.h`*

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`vmapVels`], [8], [Velocity map dynamics value array (8 bytes)],
  ),
  caption: [Velocity map structure (`KFVelocityMap`)],
)

== Pressure Maps

A pressure map (type `PRESSURE_MAP`, 105) defines how the incoming channel pressure (aftertouch) is converted into
dynamics. Its content is an array of 8 bytes. It is defined in *`pmap.h`*

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`pmapPrss`], [8], [Pressure map dynamics value array (8 bytes)],
  ),
  caption: [Pressure map structure (`KFPressureMap`)],
)

== Key Maps

=== Overview

A key map, also called pitch map (type `KEYMAP`, 133) associates each key of the keyboard with a sound block and its
tuning and volume information. It is made of a header followed by a variable number of entries. It is defined in
*`kmap.h`*, not *`keymap.h`*

#figure(image("assets/image-19.png"), caption: [KEYMAP page])

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`name`], [Variable (max 18)], [Object name (stored with a size rounded from 2 to 18 bytes)],
    [`block`], [2], [Sound block ID],
    [`method`], [2], [Method bits (see below)],
    [`pitch`], [2], [Base pitch],
    [`cents`], [2], [Cents per entry],
    [`nelem`], [2], [Number of entries per level],
    [`esize`], [2], [Entry size],
    [`level`], [16], [8 signed offsets to the dynamic level tables, each relative to its own word],
    [`entries`], [Variable], [List of `KeyMapEntry` entries (quantity: `1 + nelem`)],
  ),
  caption: [Key map structure (`KFKeyMap`)],
)

The name is the name of the object, not a field inside the key map data. The data starts with `block`: there is no
internal `name` field to skip.

The 8 words of `level` point to the *8 dynamic levels* (ppp, pp, p, mp, mf, f, ff, fff) used by the VTRIG and the
velocity selection. Each word is a signed 16-bit offset *relative to its own position*, not to `level[0]`:

$ "table"[i] = "data" + "0x0C" + 2 times i + "level"[i] $

Two consecutive levels can point to the same table, which is then stored once. The tables are contiguous from
`data + 0x1C`, each with `nelem + 1` entries of `esize` bytes.

The *`method`* field is a set of bits describing which fields are present in each entry. A key map read via MIDI
contains all fields and uses `0x17` (00010111). A key map stored in a file only carries the fields it uses, and the
factory bank uses 11 values: `0x01`, `0x03`, `0x05`, `0x07`, `0x09`, `0x0B`, `0x0D`, `0x0F`, `0x11`, `0x15` and
`0x17`.

The 2 bits tuning type can be:
- 00: none
- 01: 8 bit tuning
- 10: 16 bit tuning

The *`esize`* field is stored, and it follows the method bits:

$ "esize" = 1 + (2 " if " "0x02") + (1 " if " "0x04") + (1 " if " "0x08") + (2 " if " "0x10") $

The count is 1 byte for `root`, 2 for `sblk`, 1 for `atten`, 1 for 8-bit `tuning` and 2 for 16-bit `tuning`. The 199
keymaps of the factory bank follow this formula without exception.

#figure(
  bytefield(
    bpr: 16,
    bitheader(
      marker: true,
      angle: -30deg,
      numbers: none,
      11,
      [#box[`tuning`]],
      13,
      [#box[`volume`]],
      14,
      [#box[`sample`]],
      15,
      [#box[`subsample`]],
    ),
    bits(11, fill: l_gray)[0],
    bits(1, fill: l_red)[1],
    bits(1, fill: l_red)[0],
    bits(1, fill: l_blue)[1],
    bits(1, fill: l_blue)[1],
    bits(1, fill: l_blue)[1],
  ),
  caption: [Method field (0x17) used in MIDI],
) <keymap-method>

=== KeyMapEntry Structure

The fields of an entry depend on the bits of the `method` field:

#figure(
  table(
    align: left,
    columns: (auto, auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Inclusion Condition*], [*Description*]),
    [`tuning` (Short)], [2], [`TUNING_SHORT` (0x10)], [Tuning value on 16 bits],
    [`tuning` (Byte)], [1], [`TUNING_BYTE` (0x08)], [Tuning value on 8 bits],
    [`atten`], [1], [`VOLUME_ATTEN` (0x04)], [Volume attenuation],
    [`sblk`], [2], [`SAMPLE_ID` (0x02)], [Sound block ID (sample block, see `SOUND_BLOCK`, type 134)],
    [`root`], [1], [`SAMPLE_ROOT` (0x01)], [Subsample number / root key],
  ),
  caption: [Key map entry structure (`KeyMapEntry`)],
)

An entry read via MIDI uses all the fields, so it takes 6 bytes: `tuning` at offsets 0-1, `atten` at 2, `sblk` at
3-4 and `root` at 5. The entry exists for every key from 0 to `nelem`; the key map has no `loKey` field.

== Master block

The master parameter block (type `TABLE`, 100 defined in *`mastb.h`*) stores the global settings of the unit. It is made
of four blocks:
- the master parameter block (MDB)
- the keyboard zone block (ZDB)
- the MIDI channel blocks (CDB)
- the search buffers.

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`m`], [72], [Master Parameter Block (MDB) structure],
    [`z`], [16], [Keyboard Zone Parameter Block (ZDB) structure],
    [`c`], [256], [Array of 16 MIDI Channel Parameter Block (CDB) structures, 16 bytes each],
    [`sb`], [180], [Search buffers (10 x 18 ubytes array)],
  ),
  caption: [Master parameter structure (`KFMasterParameter`)],
)

=== Master Parameter Block

It is defined in *`mdb.h`*. This object cover many things about kurzweil units:
- How the unit receive MIDI messages
- Which maps are used (Velocity, Pressure)
- How the sequencer is used (Song mode)

#figure(image("assets/image-17.png"), caption: [RECEIVE page])

#figure(image("assets/image.png"), caption: [The Master mode page])

#figure(image("assets/image-1.png"), caption: [The song page])

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Tag / identifier],
    [`bitfield1`],
    [1],
    [Combined bitfields for rmode, rpchg, rANO, displayLink, seqTempoLock],

    [`scsiID`], [1], [SCSI identifier],
    [`bchan`], [1], [Base channel number],
    [`rvmap`], [2], [Recv velocity map],
    [`rpmap`], [2], [Receive pressure map],
    [`intTbl`], [2], [Intonation table],
    [`intKey`], [1], [Intonation key],
    [`sysxID`], [1], [System exclusive id number],
    [`trans`], [1], [Master receive transpose semitones],
    [`dtune`], [1], [Master tune cents],
    [`sampflags`], [1], [Sample flags: gain, analog, optical, rate, AES],
    [`playflags`], [1], [Play flags: intLock, mono, port, portType, smooth, monitor, stereo],
    [`rfu2`], [1], [Reserved for future use],
    [`samptime`], [1], [Time to sample for],
    [`curSetup`], [2], [Actual current setup, 0 means use master zone],
    [`oldSetup`], [2], [For setup mode, remember last current setup],
    [`curBank`], [2], [Current quick access bank],
    [`curEntry`], [1], [Current quick access entry],
    [`bitfield3`],
    [1],
    [Combined bitfields for fxMode, outA, outB, fxSwitch, secsamp, rackMix, V],

    [`curEffect`], [1], [Current effect, for use with fx override],
    [`localKbdChan`], [1], [Local keyboard channel for rack],
    [`fxMix`], [1], [Effects wet/dry mix, for use with fx override],
    [`echan`], [1], [Effects channel \#; kbdchan/1/2/..16 (used when override is off)],
    [`bitfield4`], [1], [Combined bitfields for macroState, rfu3],
    [`curSong`], [1], [Current song identifier (Song ID)],
    [`tvmap`], [2], [Master touch maps, velocity and pressure],
    [`tpmap`], [2], [Master touch maps, velocity and pressure],
    [`curDisk`], [1], [Current disk identifier],
    [`contrast`], [1], [Contrast adjust for LCD display],
    [`view`], [1], [Display mode; big name or list],
    [`confirm`], [1], [Confirmations on/off],
    [`xflags`], [1], [Transmit flags: rfumode, xmode, bmode, xbutton, xpchg],
    [`kbdTrans`], [1], [Keyboard transpose, in semitones],
    [`xvmap`], [2], [Xmit maps, velocity and pressure],
    [`xpmap`], [2], [Xmit maps, velocity and pressure],
    [`dchan`], [1], [Drum channel],
    [`bitfield6`],
    [1],
    [Combined bitfields for seqSync, seqLoop, seqRecMode, seqRecDub],

    [`markList`], [10], [Marker list (10 ubytes)],
    [`bitfield7`],
    [1],
    [Combined bitfields for seqClickChan, seqClickMode, seqCountOff],

    [`bitfield8`], [1], [Combined bitfields for seqClock, seqClickKey],
    [`bitfield9`], [1], [Combined bitfields for seqKeyWait, seqClickVel],
    [`bitfield10`], [1], [Combined bitfields for bootDisk, defaultDisk],
    [`seqClickProg`], [2], [Program associated with the sequencer click],
    [`seqQuantGrid`], [2], [Quantization grid],
    [`seqQuantAmt`], [1], [Quantization amount],
    [`seqQuantSwing`], [1], [Quantization swing],
    [`listIndex`], [1], [List index],
    [`listTop`], [1], [List top],
    [`seqTempo`], [2], [Sequencer tempo],
  ),
  caption: [Master parameter block (MDB)],
)

The 72 bytes of `mdb` add up to the first field of `mastb`: 72 + 16 + 256 + 180 = 524 bytes. The 2 tables below give the masks of the flag bytes that carry several settings.

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field*], [*Mask*], [*Meaning*]),
    [`sampflags`], [`03`], [Sample gain],
    [], [`04`], [Analog input],
    [], [`10`], [Optical input],
    [], [`60`], [Sample rate],
    [], [`80`], [AES input],
    [`playflags`], [`01`], [Intonation lock],
    [], [`02`], [Mono],
    [], [`04`], [Portamento],
    [], [`08`], [Portamento type],
    [], [`10`], [Smooth release],
    [], [`20`], [Monitor],
    [], [`C0`], [Stereo sample: left only `40`, right only `80`],
    [`xflags`], [`01`], [Reserved mode],
    [], [`02`], [Transmit mode],
    [], [`0C`], [Bank mode],
    [], [`10`], [Transmit button],
    [], [`E0`], [Transmit program change],
  ),
  caption: [Masks of the MDB flag bytes],
)

The `bitfield1` meaning:
- *sTL*: sequencer Tempo Lock
- *dL*: display link
- *rANO*: receive all note off (hard/soft/off)
- *rpchg*: receive program change (short/extended)
- *rmode*: pressure reroute mode (monopress/polypress/normal)
#figure(
  bytefield(
    bpr: 8,
    bitheader(
      marker: false,
      angle: 0deg,
      numbers: none,
      0,
      [7],
      1,
      [6],
      2,
      [5],
      3,
      [4],
      4,
      [3],
      5,
      [2],
      6,
      [1],
      7,
      [0],
    ),
    bits(1, fill: l_purple)[sTL],
    bits(1, fill: l_purple)[dL],
    bits(2, fill: l_blue)[rANO],
    bits(2, fill: l_green)[rpchg],
    bits(2, fill: l_orange)[rmode],
  ),
  caption: [MDB bitfield1 (seqTempoLock, displayLink, rANO, rpchg, rmode)],
) <mdb-bitfield>

The `bitfield4` meaning:

#figure(
  bytefield(
    bpr: 8,
    bitheader(
      marker: false,
      angle: 0deg,
      numbers: none,
      0,
      [7],
      1,
      [6],
      2,
      [5],
      3,
      [4],
      4,
      [3],
      5,
      [2],
      6,
      [1],
      7,
      [0],
    ),
    bits(2, fill: l_red)[macroState],
    bits(6, fill: l_purple)[reserved],
  ),
  caption: [MDB bitfield4 (macroState, rfu3)],
) <mdb-bitfield>

The `bitfield6` meaning:

- `seqRecDub`: sequencer merge or erase when recording,
- `seqRecMode`: sequencer record mode,
- `seqLoop`: sequencer playback mode,
- `seqSync`: sequencer internal or external clock, with room for a sync method.

#figure(
  bytefield(
    bpr: 8,
    bitheader(
      marker: false,
      angle: 0deg,
      numbers: none,
      0,
      [7],
      1,
      [6],
      2,
      [5],
      3,
      [4],
      4,
      [3],
      5,
      [2],
      6,
      [1],
      7,
      [0],
    ),
    bits(1, fill: l_purple)[recDub],
    bits(3, fill: l_orange)[recMode],
    bits(2, fill: l_green)[loop],
    bits(2, fill: l_blue)[sync],
  ),
  caption: [MDB bitfield6 (seqRecDub, seqRecMode, seqLoop, seqSync)],
) <mdb-seq-bitfield>

The `bitfield7` meaning:

- `seqCountOff`: sequencer count off
- `seqClickMode`: sequencer click mode,
- `seqClickChan`: sequencer click channel

#figure(
  bytefield(
    bpr: 8,
    bitheader(
      marker: false,
      angle: 0deg,
      numbers: none,
      0,
      [7],
      1,
      [6],
      2,
      [5],
      3,
      [4],
      4,
      [3],
      5,
      [2],
      6,
      [1],
      7,
      [0],
    ),
    bits(2, fill: l_purple)[countOff],
    bits(2, fill: l_orange)[clickMode],
    bits(4, fill: l_green)[clickChan],
  ),
  caption: [MDB bitfield7 (seqCountOff, seqClickMode, seqClickChan)],
) <mdb-click-bitfield>

The `bitfield8` meaning:

- `seqClickKey`: sequencer click key
- `seqClock`: sequencer clock

#figure(
  bytefield(
    bpr: 8,
    bitheader(
      marker: false,
      angle: 0deg,
      numbers: none,
      0,
      [7],
      1,
      [6],
      2,
      [5],
      3,
      [4],
      4,
      [3],
      5,
      [2],
      6,
      [1],
      7,
      [0],
    ),
    bits(7, fill: l_purple)[clickKey],
    bits(1, fill: l_orange)[clock],
  ),
  caption: [MDB bitfield8 (seqClickKey, seqClock)],
) <mdb-clock-bitfield>

The `bitfield9` meaning:

- `seqClickVel`: sequence click velocity
- `seqKeyWait`: sequencer key wait on/off

#figure(
  bytefield(
    bpr: 8,
    bitheader(
      marker: false,
      angle: 0deg,
      numbers: none,
      0,
      [7],
      1,
      [6],
      2,
      [5],
      3,
      [4],
      4,
      [3],
      5,
      [2],
      6,
      [1],
      7,
      [0],
    ),
    bits(7, fill: l_purple)[clickVel],
    bits(1, fill: l_orange)[wait],
  ),
  caption: [MDB bitfield9 (seqClickVel, seqKeyWait), `wait` is `seqKeyWait`],
) <mdb-keywait-bitfield>

The `bitfield10` meaning:

- `bootDisk`: boot Disk
- `defaultDisk`: default disk

#figure(
  bytefield(
    bpr: 8,
    bitheader(
      marker: false,
      angle: 0deg,
      numbers: none,
      0,
      [7],
      1,
      [6],
      2,
      [5],
      3,
      [4],
      4,
      [3],
      5,
      [2],
      6,
      [1],
      7,
      [0],
    ),
    bits(4, fill: l_purple)[bootDisk],
    bits(4, fill: l_orange)[defaultDisk],
  ),
  caption: [MDB bitfield10 (bootDisk, defaultDisk)],
) <mdb-disk-bitfield>


=== Keyboard Zone Parameter Block

It is defined in *`zdb.h`* This is related to the TRASMIT page:

#figure(image("assets/image-16.png"), caption: [TRANSMIT page])

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Zone tag (= zoneSegTag + zone index \{0...nZONES-1\})],
    [`chan`], [1], [Xmit channel number],
    [`prog`], [2], [Program number],
    [`lokey`], [1], [Zone low key],
    [`hikey`], [1], [Zone high key],
    [`flags`], [1], [Xmit mode (2 bits), transmit prog chng (1 bit), transmit pitch wheel (1 bit)],
    [`trans`], [1], [Transpose],
    [`ctls`], [8], [Control mapping (on/off in high bit, dest in low 7 bits)],
  ),
  caption: [Keyboard zone parameter block (ZDB)],
)

=== MIDI Channel Parameter Block

It is defined in *`cdb.h`*. This object is used in multichannel mode.
- Which program is used on a specific MIDI channel
- Which program parameter is overriden for this MIDI channel, especially output pair towards
  KDFX-A,KDFX-B,KDFX-C,KDFX-D.

It is related to the following page:

#figure(image("assets/image-18.png"), caption: [CHANNELS page])


#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag],
    [`chan`], [1], [Channel \#, set and forget],
    [`nlyrs`], [1], [\# layers to allocate, usually 3, except drum channel is 32],
    [`flags`], [1], [Channel enable state (1 bit), ignore program changes (1 bit)],
    [`prog`], [2], [Program number],
    [`volume`], [1], [MIDI volume (7 bits), vollock (1 bit)],
    [`pan`], [1], [MIDI pan (7 bits), panlock (1 bit)],
    [`trans`], [1], [Channel transpose; semis],
    [`dtune`], [1], [Channel detune; cents],
    [`brange`], [1], [Bend range override; prog/+-60 semitones],
    [`playflags`], [1], [Mono mode override (2 bits), portamento override (2 bits)],
    [`portRate`], [1], [Portamento rate for use with override],
    [`outflags`], [1], [Output pair override (3 bits), output headroom override (4 bits)],
    [`rfu`], [2], [Reserved for future use (2 bytes)],
  ),
  caption: [MIDI channel parameter block (CDB)],
)

#pagebreak(weak: true)
== Program

A program is made of multiple segments identified by a tag.

=== Program format versions <program-formats>

A program has a `fmt` byte, at offset 1 of `PGM_COMMON`, which gives the version of the whole object. The 5 versions
share the same grammar of tagged segments; they differ by 2 runtime sizes and by the segments they carry.

#block(breakable: false, figure(
  table(
    align: left,
    columns: (auto, auto, auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*`fmt`*], [*Platform*], [*Runtime header*], [*Runtime layer*], [*Change*]),
    [`1`], [K2000 v1/v2], [`0x32`], [`0xE0`], [Original format],
    [`2`], [K2000 v3], [`0x32`], [`0xE0`], [Adds the tags `0x11`, `0x15`, `0x19` and `0x1B`],
    [`3`], [K2500], [`0x15A`], [`0xF0`], [Adds `ATK` (`0x27`); `FXRT` and `HAM` inline],
    [`4`], [K2500/K2600], [`0x15A`], [`0xF0`], [Tagged `FX_ROOT` (`0x68`), `FX_PART` (`0x69`) and `HAM` (`0x78`-`0x7A`)],
    [`5`], [K2600 v2+], [`0x15A`], [`0xF0`], [Runtime and edit format; the Triple programs use it],
  ),
  caption: [The 5 program formats],
))

The runtime sizes are the sizes of the C structures in memory, not offsets in the file:

- the header is `0x32` bytes in formats 1 and 2, `0x15A` bytes in formats 3, 4 and 5,
- a layer is `0xE0` bytes in formats 1 and 2, `0xF0` bytes in formats 3, 4 and 5.

The stored stream is *sparse*: a segment that keeps its default value is omitted, not written as zeros. Consequently:
- the first `LAYER` is not at a fixed offset: it depends on the header segments that are present,
- the distance between 2 `LAYER` segments is not fixed: it depends on the layer segments that are present,
- `ATK` (`0x27`) is optional, so a layer without it is shorter in the stream even though its runtime size stays `0xF0`.

A parser therefore walks the tags and their sizes. It never jumps over `0x32`, `0x15A`, `0xE0` or `0xF0` in the file.

The K2600 opens formats 2 to 5 and writes them back as format 5. Format 1 is not accepted directly: a K2000 v3 OS first converts it to format 2. The conversion only adds segments and rewrites `fmt`.

Format 5 is the runtime and edit format of the K2600, so every program read by the unit ends up in it. It is not a
synonym of *Triple*: a Triple is a group of 3 layers marked in `vRange`, whatever the format. The marker and the
grouping rules are given in @triple[chapter]

=== Program Common segment

_Global size: 16 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x08`)],
    [`fmt`], [1], [Format],
    [`numLayers`], [1], [Number of program layers],
    [`modeFlags`], [1], [Mode flags],
    [`bendRange`], [1], [Bend range],
    [`portSlope`], [1], [Portamento slope],
    [`mixControl`], [1], [Mix control],
    [`mixRange`], [1], [Mix range],
    [`coarse1`], [1], [Coarse 1],
    [`control1`], [1], [Control 1],
    [`range1`], [1], [Range 1],
    [`dest1`], [1], [Destination 1],
    [`coarse2`], [1], [Coarse 2],
    [`control2`], [1], [Control 2],
    [`range2`], [1], [Range 2],
    [`dest2`], [1], [Destination 2],
  ),
  caption: [Program common segment (PGMSEGTAG)],
)

=== Program segment

Each segment starts with a tag byte identifying its type, followed by its parameters. The global size of a segment is
the total number of bytes of the segment, tag included. The sections below describe each segment type.

=== Zone segment

_Global size: 16 bytes_

This segment contains the same parameters as the ZDB structure of the master parameter block.

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x03`)],
    [`chan`], [1], [Xmit channel number],
    [`prog`], [2], [Program number],
    [`lokey`], [1], [Zone low key],
    [`hikey`], [1], [Zone high key],
    [`flags`], [1], [Xmit mode (2 bits), transmit prog chng (1 bit), transmit pitch wheel (1 bit)],
    [`trans`], [1], [Transpose],
    [`ctls`], [8], [Control mapping (on/off in high bit, dest in low 7 bits)],
  ),
  caption: [Zone segment (ZONESEGTAG)],
)

=== ARP segment

This is related to the arpeggiator.

#figure(image("assets/image-15.png"), caption: [ARPEG page])

_Global size: 26 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag` / `loKey`], [1], [Identification tag / arpeggiator low key (value `0x04`)],
    [`hiKey`], [1], [Arpeggiator high key],
    [`initialState`], [1], [Initial state],
    [`latchMode`], [1], [Latch mode],
    [`playOrder`], [1], [Note play order],
    [`glissando`], [1], [Glissando],
    [`tempoSource`], [1], [Tempo source],
    [`onOffControl`], [1], [On/off control],
    [`clocksPerBeat`], [2], [Clock signals per beat],
    [`durationPerBeat`], [2], [Duration per beat],
    [`initialTempo`], [2], [Initial tempo],
    [`velocityMode`], [1], [Velocity mode],
    [`velocityFixed`], [1], [Fixed velocity],
    [`velocityCtrl`], [1], [Velocity control],
    [`noteShift`], [1], [Note shift],
    [`shiftLimit`], [1], [Shift limit],
    [`limitOption`], [1], [Limit option],
    [`arpSyncFlags`], [1], [Arpeggiator sync flags],
    [`rfu1`], [1], [Reserved for future use 1],
    [`rfu2`], [2], [Reserved for future use 2],
    [`rfu3`], [2], [Reserved for future use 3],
  ),
  caption: [Arpeggiator segment (ARPSEGTAG)],
)

=== ASR segment

ASRs are three-section unipolar envelopes (attack, sustain, and release).
- they can be triggered by a programmable control source
- they can be delayed

It will appear multiple times inside a program. You have typically 1 ASR for the program, and multiple ones in each
program layers.

#figure(image("assets/image-23.png"), caption: [ASR page])

_Global size: 8 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x10`)],
    [`rfu1`], [1], [Reserved for future use 1],
    [`trigger`], [1], [Trigger],
    [`flags`], [1], [Flags (hold, rept)],
    [`dtime`], [1], [Delay time],
    [`atime`], [1], [Attack time],
    [`rfu2`], [1], [Reserved for future use 2],
    [`rtime`], [1], [Release time],
  ),
  caption: [ASR segment (ASRSEGTAG)],
)

=== Calvin segment

This setup the core V.A.S.T engine, more espetially the algorithm.

#image("assets/image-14.png")

*PITCH* and *AMP* are fixed whereas things vary in the middle depending of the chosen algorithm. The Calvin segment is
related to the following pages:

#figure(image("assets/image-13.png"), caption: [PITCH page])

#figure(image("assets/image-12.png"), caption: [F4 AMP page])


_Global size: 32 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x40`)],
    [`subTag`], [1], [Secondary tag, `0x7F` on the 1 394 layers of the factory bank],
    [`trans`], [1], [Transpose, from -123 to +127 semitones],
    [`dtune`], [1], [Fine tuning (cents)],
    [`tkScale`], [1], [Key tracking scale],
    [`tvScale`], [1], [Velocity tracking scale],
    [`tcontrol`], [1], [Control source],
    [`trange`], [1], [Range],
    [`skeymap`], [2], [Object ID of the stereo keymap (`KEYMAP`, type `0x85`)],
    [`sroot`], [1], [Stereo root key],
    [`slegato`], [1], [Stereo legato, bit 4 is the alternative start flag],
    [`keymap`], [2], [Object ID of the mono keymap (`KEYMAP`, type `0x85`)],
    [`root`], [1], [Mono root key],
    [`legato`], [1], [Mono legato],
    [`tshift`], [1], [Pitch shift],
    [`rfu2`], [1], [Reserved for future use 2],
    [`cpitch`], [1], [Coarse pitch],
    [`fpitch`], [1], [Fine pitch],
    [`ckScale`], [1], [Coarse key tracking scale],
    [`cvScale`], [1], [Coarse velocity scale],
    [`pcontrol`], [1], [Pitch control source],
    [`prange`], [1], [Pitch range],
    [`pdepth`], [1], [Pitch depth],
    [`pmin`], [1], [Pitch minimum],
    [`pmax`], [1], [Pitch maximum],
    [`psource`], [1], [Pitch modulation source],
    [`ccr`], [2], [Pitch tracking; the second byte carries `umumum` (bit 0), `pbmode` (bits 1-2) and `umumum2` (bits 3-7)],
    [`alg`], [1], [Algorithm chosen, from 1 to 123 in the factory bank],
    [`fineHz`], [1], [Fine frequency (Hz)],
  ),
  caption: [Calvin segment (CALSEGTAG)],
)

The pitch bend mode of a layer is therefore `(ccr >> 1) & 3`, read on the 16-bit field. The algorithm range is the
one of the factory bank: 48 distinct values between 1 and 123. The segment is also the only place where a layer
names its key maps, one mono and one stereo.

=== Channel segment

This segment contains the same parameters as the CDB structure of the master parameter block. It sounds like "Common
Data Block", but the `.h` use "Channel segment" as title. It is related to the following page:

#figure(
  image("assets/image-2.png"),
  caption: [Program Common page],
)

_Global size: 16 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x02`)],
    [`chan`], [1], [Channel \#, set and forget],
    [`nlyrs`], [1], [\# layers to allocate, usually 3, except drum channel is 32],
    [`flags`], [1], [Channel enable state (1 bit), ignore program changes (1 bit)],
    [`prog`], [2], [Program number],
    [`volume`], [1], [MIDI volume (7 bits), vollock (1 bit)],
    [`pan`], [1], [MIDI pan (7 bits), panlock (1 bit)],
    [`trans`], [1], [Channel transpose; semis],
    [`dtune`], [1], [Channel detune; cents],
    [`brange`], [1], [Bend range override; prog/+-60],
    [`playflags`], [1], [Mono mode override (2 bits), portamento override (2 bits)],
    [`portRate`], [1], [Portamento rate for use with override],
    [`outflags`], [1], [Output pair override (3 bits), output headroom override (4 bits)],
    [`rfu1`], [1], [Reserved for future use 1],
    [`rfu2`], [1], [Reserved for future use 2],
  ),
  caption: [Channel segment (CHANSEGTAG)],
)

=== EFX segment

This segment allow some overrides upon a Studio object used in a program.

#figure(image("assets/image-20.png"), caption: [KDFX page])

_Global size: 8 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x0F`)],
    [`chan`], [1], [Associated channel],
    [`prog`], [1], [Object ID of the `KDFX_PRESET` used by the program],
    [`mix`], [1], [Mix],
    [`ctl1`], [1], [Control 1],
    [`out1`], [1], [Output 1],
    [`ctl2`], [1], [Control 2],
    [`out2`], [1], [Output 2],
  ),
  caption: [Effect segment (EFXSEGTAG)],
)

Only `prog` varies in the factory bank: it names a `KDFX_PRESET` on 241 of the 247 programs. The other fields keep
their default value, which is 0 in the whole bank.

=== ENC/ATK segment

The ENC segment (`ENCSEGTAG`) and the ATK segment (`ATKSEGTAG`) share the same structure. The tag value tells them
apart: `0x20` for ENC, `0x27` for ATK. Both appear in each layer.

- ENV stands for *envelope control*
- ATK stands for *impact/attack control*, which is not available on K2000 units

They are related to the following pages:

#figure(image("assets/image-24.png"), caption: [AMPENV page 1])

#figure(image("assets/image-26.png"), caption: [ENVCTL page])

_Global size: 16 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x20` or `0x27`)],
    [`rfu1`], [1], [Reserved for future use 1],
    [`flags`], [1], [Flags (natural)],
    [`atTime`], [1], [Attack time],
    [`atKScale`], [1], [Attack key tracking scale],
    [`atVScale`], [1], [Attack velocity scale],
    [`atCtl`], [1], [Attack control source],
    [`atRange`], [1], [Attack range],
    [`dtTime`], [1], [Decay time],
    [`dtKScale`], [1], [Decay key tracking scale],
    [`dtCtl`], [1], [Decay control source],
    [`dtRange`], [1], [Decay range],
    [`rtTime`], [1], [Release time],
    [`rtKScale`], [1], [Release key tracking scale],
    [`rtCtl`], [1], [Release control source],
    [`rtRange`], [1], [Release range],
  ),
  caption: [Encoder / attack segment (ENCSEGTAG / ATKSEGTAG)],
)

=== ENV segment

We typically found 3 of them inside a layer. They certainly match the 3 enveloppes called AMPENV, ENV2 and ENV3:

#figure(image("assets/image-21.png"), caption: [AMPENV page 2])

#figure(image("assets/image-25.png"), caption: [ENV2 page])

_Global size: 16 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x21`)],
    [`flags`], [1], [Envelope flags (loopSeg, loopCnt)],
    [`segs`], [14], [7 pairs (Time/Level) describing the envelope segments],
  ),
  caption: [Envelope segment (ENVSEGTAG)],
)

=== FCN segment

This segment is related to the FUN page. You can have 4 of them.
- Which FUN is used
- Which input parameter is used to call it

#figure(image("assets/image-22.png"), caption: [FUN page])

_Global size: 4 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x18`)],
    [`op`], [1], [Operator / function],
    [`arg1`], [1], [Argument 1],
    [`arg2`], [1], [Argument 2],
  ),
  caption: [Function segment (FCNSEGTAG)],
)

=== LFO segment

Can be found in LFO Page

#figure(
  image("assets/image-3.png"),
  caption: [LFO page],
)

_Global size: 8 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x14`)],
    [`rfu1`], [1], [Reserved for future use 1],
    [`rateCtl`], [1], [Rate control],
    [`minRate`], [1], [Minimum rate],
    [`maxRate`], [1], [Maximum rate],
    [`phase`], [1], [Wave phase],
    [`shape`], [1], [Wave shape],
    [`rfu2`], [1], [Reserved for future use 2],
  ),
  caption: [LFO segment (LFOSEGTAG)],
)

=== MASTER segment

_Global size: 72 bytes_

This segment contains the same parameters as the MDB structure of the master parameter block.

#figure(
  image("assets/image.png"),
  caption: [The Master mode page],
)

#figure(
  image("assets/image-1.png"),
  caption: [The song page],
)

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x01`)],
    [`bitfield1`], [1], [Bitfield (seqTempoLock, displayLink, rANO, rpchg, rmode)],
    [`scsiID`], [1], [SCSI identifier],
    [`bchan`], [1], [Base channel number],
    [`rvmap`], [2], [Recv velocity map],
    [`rpmap`], [2], [Receive pressure map],
    [`intTbl`], [2], [Intonation table],
    [`intKey`], [1], [Intonation key],
    [`sysxID`], [1], [System exclusive id number],
    [`trans`], [1], [Master receive transpose semitones],
    [`dtune`], [1], [Master tune cents],
    [`sampflags`], [1], [Sample flags],
    [`playflags`], [1], [Play flags],
    [`rfu2`], [1], [Reserved for future use],
    [`samptime`], [1], [Time to sample for],
    [`curSetup`], [2], [Actual current setup, 0 means use master zone],
    [`oldSetup`], [2], [For setup mode, remember last current setup],
    [`curBank`], [2], [Current quick access bank],
    [`curEntry`], [1], [Current quick access entry],
    [`fxflags`], [1], [Effect flags],
    [`curEffect`], [1], [Current effect, for use with fx override],
    [`localKbdChan`], [1], [Local keyboard channel for rack],
    [`fxMix`], [1], [Effects wet/dry mix, for use with fx override],
    [`echan`], [1], [Effects channel \#; kbdchan/1/2/..16],
    [`bitfield2`], [1], [Bitfield (macroState, rfu3)],
    [`curSong`], [1], [Current song],
    [`tvmap`], [2], [Master touch maps, velocity and pressure],
    [`tpmap`], [2], [Master touch maps, velocity and pressure],
    [`curDisk`], [1], [Current disk],
    [`contrast`], [1], [Contrast adjust for LCD display],
    [`view`], [1], [Display mode; big name or list],
    [`confirm`], [1], [Confirmations on/off],
    [`xflags`], [1], [Transmission flags (xmit)],
    [`kbdTrans`], [1], [Keyboard transmission],
    [`xvmap`], [2], [Xmit maps, velocity and pressure],
    [`xpmap`], [2], [Xmit maps, velocity and pressure],
    [`dchan`], [1], [Drum channel],
    [`bitfield3`], [1], [Bitfield (seqRecDub, seqRecMode, seqLoop, seqSync)],
    [`markList`], [10], [Mark list],
    [`bitfield4`], [1], [Bitfield (seqCountOff, seqClickMode, seqClickChan)],
    [`bitfield5`], [1], [Bitfield (seqClickKey, seqClock)],
    [`bitfield6`], [1], [Bitfield (seqClickVel, seqKeyWait)],
    [`bitfield7`], [1], [Bitfield (bootDisk, defaultDisk)],
    [`seqClickProg`], [2], [Sequencer click program],
    [`seqQuantGrid`], [2], [Quantization grid],
    [`seqQuantAmt`], [1], [Quantization amount],
    [`seqQuantSwing`], [1], [Quantization swing],
    [`listIndex`], [1], [List index],
    [`listTop`], [1], [List top],
    [`seqTempo`], [2], [Sequencer tempo],
  ),
  caption: [Master segment (MASTSEGTAG)],
)

=== FX Root segment

Defined in *`frtb.h`*, this segment assign a specific Studio to the program. It is related to the KDFX page.

#figure(image("assets/image-20.png"), caption: [KDFX page])

_Global size: 8 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x68`)],
    [`vers`], [1], [Version],
    [`studio`], [2], [Studio ID],
    [`rfu`], [4], [Reserved for future use (4 bytes)],
  ),
  caption: [Effect root table segment (FXRTSEGTAG)],
)

=== FX Part segment

Also called "FX Patch". This segment is defined in *`frtb.h`*. The goal here, is to control some Studio parameters with
a specific modulation source. You can typically found 18 of them in a single program.

It is related to the following pages:

#figure(image("assets/image-27.png"), caption: [KDFX params page])
#figure(image("assets/image-28.png"), caption: [KDFX MOD2,3,4 pages])

_Global size: 8 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x69`)],
    [`num`], [1], [Effect slot number],
    [`strip`], [1], [4-bit mask of the strips inside the preset or the algorithm],
    [`param`], [1], [Parameter number],
    [`adjust`], [1], [Adjustment],
    [`source`], [1], [Modulation source],
    [`depth`], [1], [Depth],
    [`rfu`], [1], [Reserved for future use],
  ),
  caption: [Effect part segment (FXPTSEGTAG)],
)

`strip` is a mask, not an index from 0 to 3. The factory bank uses exactly the 10 values `01`, `03`, `05`, `07`,
`09`, `0A`, `0B`, `0C`, `0D` and `0E`. It selects strips inside the preset or the algorithm; it does not select the
buses of the STUDIO.

=== Hobbes segment

This is related to PITCH page

#figure(image("assets/image-4.png"), caption: [Pitch page])

_Global size: 16 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x50`)],
    [`subTag`], [1], [Secondary tag, from 0 to 255; it is a parameter, not an index],
    [`coarse`], [1], [Coarse value],
    [`fine`], [1], [Fine value],
    [`kScale`], [1], [Key tracking scale],
    [`vScale`], [1], [Velocity tracking scale],
    [`control`], [1], [Control source],
    [`range`], [1], [Range],
    [`depth`], [1], [Depth],
    [`minDepth`], [1], [Minimum depth],
    [`maxDepth`], [1], [Maximum depth],
    [`source`], [1], [Modulation source],
    [`tscr`], [1], [Bitfield: `downShift` in bits 0-1, `filtAlg` in bits 2-7],
    [`moreTscr`], [1], [Additional parameters],
    [`output1`], [1], [Bitfield: `headRoom` in bits 0-2, `pair` in bits 3-4, reserved in bits 5-7],
    [`output2`], [1], [Bitfield: reserved in bits 0-1, `panMode` in bits 2-3, `pan` in bits 4-7],
  ),
  caption: [Hobbes segment (HOBSEGTAG)],
)

The `pair` field (2 bits) and the `panMode` field (2 bits) agree with the output routing of KDFX. The `subTag` values
`0x1B` and `0x1D` classify special programs.

=== Layer segment

Related to the layer page:

#figure(image("assets/image-5.png"), caption: [LAYER page])

_Global size: 16 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x09`)],
    [`loEnable`], [1], [Low enable],
    [`trans`], [1], [Transpose],
    [`tune`], [1], [Tune],
    [`loKey`], [1], [Layer low key],
    [`hiKey`], [1], [Layer high key],
    [`vRange`], [1], [Velocity range: `vMax` bits 0-2, `vMin` bits 3-5, `vRfu` bits 6-7],
    [`eSwitch`], [1], [Enable switch],
    [`flags`], [1], [Flags (ignRels, ignSust, ignSost, ignSusp, atkHold, susHold)],
    [`moreFlags`], [1], [More flags (pwlDis, enbRev, opaque, stereo, channum, keyUp)],
    [`vTrig`], [1], [Velocity trigger (vt1Level, vt1Sense, vt2Level, vt2Sense)],
    [`hiEnable`], [1], [High enable],
    [`dlyCtl`], [1], [Delay control],
    [`dlyMin`], [1], [Delay minimum],
    [`dlyMax`], [1], [Delay maximum],
    [`xfade`], [1], [Crossfade],
  ),
  caption: [Layer segment (LYRSEGTAG)],
)

The 2 bits `vRfu` are the part number of a *Triple*: 0 for a normal layer, 1 to 3 for the 3 layers of a group. They
hold `0x40`, `0x80` and `0xC0` in `vRange`. @triple[chapter] gives the grouping rules.

`trans` and `tune` are real fields of the format. The factory bank keeps them at 0 on all its 1 394 layers: the
transposition that plays is the one of `CALVIN.trans`.

=== KB3 Hammond segment 1

Related to TONEWL page:

#figure(image("assets/image-6.png"), caption: [Tone Wheel page])


_Global size: 32 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x78`)],
    [`version`], [1], [Version],
    [`basekey`], [1], [Key \# of base tone wheel],
    [`nwheels`], [1], [\# tone wheels],
    [`bitfield1`], [1], [Bitfield (toneswap, nopreamp, perctrig, livebars, barquant, keynoise, noizmulti, noizfiltr)],
    [`toneleak`], [1], [Tone wheel leakage level],
    [`resmap`], [1], [Keyboard resistor map \#],
    [`bartones`], [9], [Draw bar tuning (semis) (9 bytes)],
    [`volmap`], [1], [Tone wheel volume map \#],
    [`volume`], [1], [Tone wheel volume adjust],
    [`balance`], [1], [Tone wheel hi/low balance],
    [`emph_g`], [1], [Preemphasis gain],
    [`emph_f`], [1], [Preemphasis frequency],
    [`bass_g`], [1], [Bass shelf gain],
    [`bass_f`], [1], [Bass shelf frequency],
    [`par1_g`], [1], [Parametric EQ 1 gain],
    [`par1_f`], [1], [Parametric EQ 1 frequency],
    [`par1_q`], [1], [Parametric EQ 1 Q],
    [`par2_g`], [1], [Parametric EQ 2 gain],
    [`par2_f`], [1], [Parametric EQ 2 frequency],
    [`par2_q`], [1], [Parametric EQ 2 Q],
    [`treb_g`], [1], [Treble shelf gain],
    [`treb_f`], [1], [Treble shelf frequency],
    [`noizvol`], [1], [Noise volume adjust],
  ),
  caption: [Hammond segment 1 (HAMSEG1TAG)],
)

=== KB3 Hammond segment 2

Related to the following pages:

#figure(image("assets/image-9.png"), caption: [PERC page])

#figure(image("assets/image-10.png"), caption: [PERC2 page])

#figure(image("assets/image-7.png"), caption: [MISC page])

#figure(image("assets/image-11.png"), caption: [KEYCLK page])

_Global size: 32 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x79`)],
    [`noizpitch`], [1], [Noise pitch],
    [`noizlevel`], [1], [Noise level (dB/10)],
    [`noizdecay`], [1], [Noise decay (enum)],
    [`perc1`], [1], [Percussion parameters bitfield (percmode, percharm, percfast, percloud)],
    [`perc2`], [1], [Percussion harmonic parameters bitfield (percbarT, percbarL, percbarH)],
    [`noizvel`], [1], [Noise velocity tracking],
    [`percvel`], [1], [Percussion velocity tracking],
    [`perclevel`], [4], [Percussion levels (dB/10) (4 bytes)],
    [`percdecay`], [4], [Percussion decays (enum) (4 bytes)],
    [`perclcomp`], [4], [Loud/soft compensation (db/10) (4 bytes)],
    [`rfu2`], [4], [Reserved for future use (4 bytes)],
    [`bass_q`], [1], [Bass EQ Q parameter],
    [`treb_q`], [1], [Treble EQ Q parameter],
    [`noizrtrig`], [1], [Noise re-trigger threshold],
    [`leakmode`], [1], [Leakage mode],
    [`leslieCtl`], [1], [Leslie control source],
    [`chorusCtl`], [1], [Chorus/vibrato control source],
    [`chorusSelect`], [1], [Chorus/vibrato mode selection],
    [`rfu3`], [1], [Reserved for future use],
  ),
  caption: [Hammond segment 2 (HAMSEG2TAG)],
)

=== KB3 Hammond segment 3

Related to DRAWBR page:

#figure(image("assets/image-8.png"), caption: [DRAWBR page])


_Global size: 32 bytes_

#figure(
  table(
    align: left,
    columns: (auto, auto, 1fr),
    fill: (x, y) => if y == 0 { luma(230) },
    stroke: 0.5pt,
    table.header([*Field Name*], [*Size in Bytes*], [*Description*]),
    [`tag`], [1], [Identification tag (value `0x7A`)],
    [`drawbars`], [9], [Drawbar levels (9 bytes)],
    [`rfu6`], [1], [Reserved for future use 6],
    [`rfu7`], [1], [Reserved for future use 7],
    [`keyclick`], [1], [Key click activation switch],
    [`relclick`], [1], [Release click activation switch],
    [`noizran`], [1], [Random noise],
    [`rfu4`], [1], [Reserved for future use 4],
    [`loTune`], [1], [Low tuning adjustment],
    [`rcvMap`], [1], [MIDI receive map (0 = Kurzweil, 1 = Voce)],
    [`rfu5`], [14], [Reserved for future use (14 bytes)],
  ),
  caption: [Hammond segment 3 (HAMSEG3TAG)],
)
