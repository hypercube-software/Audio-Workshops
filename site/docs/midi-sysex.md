# MIDI System Exclusive

This is a very special kind of MIDI message, which opens the door to vendor-specific content.

- They can be used to **save** and **restore** the settings of a device
- They can be used to modify settings which are not visible on the front panel of the device

Unfortunately, most messages are not properly documented, so this area requires a lot of **reverse engineering**.

👉 I built an API to handle all of this complexity. See chapter [Devices Library](#devices-library)

# JDK Bugs

If things were not already hard, we also have hidden bugs in some JDKs related to receiving or sending SysEx.

- The bugs are all about long SysEx messages and how big the OS driver buffer is for the device.
- Basically, some JDKs are not happy when the OS driver decides to deliver a SysEx in multiple chunks of bytes.

Here is what to know:

- There is an insane bug when receiving a big SysEx in `javax.sound.midi.MidiMessage` if it is too big for the OS driver
  - `javax.sound.midi.MidiMessage#getMessage()` gives you a WRONG byte buffer with a FAKE final 0xF7!
  - Fortunately `javax.sound.midi.SysexMessage#getData()` gives you the right buffer, so it is possible to understand that you are receiving a **partial SysEx**
  - 👉 `HardwareMidiInPort` reconstructs the complete SysEx for you before dispatching it to the listeners, so you don't have to worry about all of this.
- Below JDK 23, sending big SysEx to a device may also send garbage. It happened to me with a Yamaha TG-500
  - The project is now built and run with JDK 25 (the UI uses JavaFX 26)
  - so this issue does not occur anymore at runtime

# Overview

## Hexadecimal

I hope you are fluent in hexadecimal, because SysEx relies on it a lot.

- Hexadecimal is a different way to describe numbers using 16 symbols instead of 10.
- **Decimal** uses 0,1,2,3,4,5,6,7,8,9
- **Hexadecimal** uses 0,1,2,3,4,5,6,7,8,9,A,B,C,D,E,F
- Using both at the same time can be confusing. 10 in hexadecimal is not the same as 10 in decimal.
  - `$` and `0x` are often used to indicate a hexadecimal number
  - Some device manuals don't use such prefixes so it is very easy to make mistakes
- Hexadecimal is great because one symbol takes exactly 4 bits. It is called a **Nibble**.
- Expressing SysEx payloads in decimal would be a nightmare compared to Hexadecimal.

## Basics

A SysEx is a train of bytes delimited by `0xF0` and `0xF7`. 

- ⚠️ The content NEVER uses the first bit on the left, which is called the MSB (most significant bit). It has to be 0.
- You have the guarantee that all bytes in the content are in the range `[0-127]` or `[0x00-0x7F]`

```
F0 .... content .... F7
F0: SysEx START
F7: SysEx END
```

## The standard

There is a subset of messages which are part of the standard MIDI specification. 

- **Non-Real Time**: `F0 7E ... F7`
- **Real-Time**: `F0 7F ... F7`
- **Reserved for non-commercial use**: `F0 7D ... F7`

The overall format is:

```
F0 hh ii cc .... F7
hh: header (7E, 7F or 7D) for (non-real time, real-time, reserved)
ii: DEVICE ID, 7F = broadcast/any
cc: Command
```

**Non real-time Commands**:

```
01: GM Dump header
02: GM Dump data
03: Sample Dump Standard (SDS)
04: -
05: Loop Point Transmission
06: General Information
07: File dump
08: -
09: GM System
...
```

The command **06 General Information** gives you access to sub-commands. We will take a look at one of them: **Inquiry Request**

```
F0 7E ii 06 cc F7
7E: NON REALTIME SysEx
ii: DEVICE ID, 7F = broadcast
06: General Information
cc: Sub Command
```

More info can be found [here](https://www.lim.di.unimi.it/IEEE/MIDI/SOT4.HTM).

## Device ID

The concept of **Device ID** is used to target one specific device in case you have more than one identical (same brand, same model). It was called **SysEx channel** but recent specifications prefer Device ID. The special value `0x7F` is used to target any device, it is like a **broadcast**.

⚠️ Do not mistake the **Device ID** with the **Model ID**. The Model ID is fixed and designates one specific device. The Device ID can be changed at will by the end user.

## Manufacturer ID

Since one byte is not enough, a special encoding is used to provide 16-bit identifiers when needed:

```
nn        8 bits identifier if not 0
00 mm nn  16-bit identifier if 0
```

Examples:

- **Roland** is `0x41`
- **Korg** is `0x42`
- **Behringer** is `0x00 0x20 0x32`
- **Novation** is `0x00 0x20 0x29`

You can find various manufacturer lists on the Internet: [here](http://midi.teragonaudio.com/tech/midispec/id.htm), [here](https://electronicmusic.fandom.com/wiki/List_of_MIDI_Manufacturer_IDs) and [here](https://studiocode.dev/doc/midi-manufacturers/).

## Inquiry Message

This message is used to get information from a device. It is part of the **General Information** command.

```
F0 7E ii 06 01 F7
7E: NON REALTIME SysEx
ii: DEVICE ID, 7F = broadcast
06: General Information
01: Sub Command: Identity Request (Inquiry)
```

A typical request is:

```
F0 7E 7F 06 01 F7
```

Here is a response from a **Korg NanoKey 2** controller

```
F0 7E 00 06 02 42 11 01 01 00 03 00 01 00 F7
7E: NON REALTIME SysEx
00: Device ID
06: General Information
02: Identity Response
42: Manufacturer ID => KORG
11 01 01 00 03 00 01 00 => KORG Specific response
```

Here is a response from an **AKAI MPK 261** keyboard

```
F0 7E 00 06 02 47 25 00 19 00 01 00 00 00 00 12 7F 7F 41 31 32 31 30 31 31 35 35 37 32 35 30 37 37 00 F7
7E: NON REALTIME SysEx
00: Device ID
06: General Information
02: Identity Response
47: Manufacturer ID => AKAI
25 00 19 00 01 00 00 00 00 12 7F 7F 41 31 32 31 30 31 31 35 35 37 32 35 30 37 37 00 => AKAI Specific response
```

👉 Unfortunately this message is not always recognized.

## Edit Buffer

It is important to understand how devices handle their memory:

- Read Only Factory patches are in [ROM](https://en.wikipedia.org/wiki/Read-only_memory)
- Writeable Factory patches are in [EEPROM](https://en.wikipedia.org/wiki/EEPROM)
- Unsaved modifications are in [RAM](https://en.wikipedia.org/wiki/Random-access_memory)

When you select a patch from the factory patches, the device **copies** its content from ROM to RAM. This is commonly called the **Edit Buffer**

- If you **turn off** the device, the Edit Buffer is lost because it is in RAM
- Most of the time, the device offers to **store** the Edit Buffer into an EEPROM slot
- Once saved, the EEPROM keeps its content even when the device is turned off.
- Some old devices need a CR2032 battery to keep EEPROM data.

How ROM/EEPROM/RAM is used depends on the device.

- Sometimes all factory patches are in EEPROM, sometimes only part of them. Typically the "User bank" is an EEPROM.
- Sometimes the device uses 2 Edit buffers, one for regular patches, and another for drum patches.
- Sometimes the edit buffer is not immediately overridden when you change a patch, so it can be confusing.

👉 SysEx messages are used to read or write from/into EEPROM or RAM chips.

## Checksums

Some brands (Roland) use a checksum inside the SysEx message. This is not something hard to handle but you need to take care of this:

- A checksum is a number which must be added to the content of the SysEx in order to make the sum 0. If not, a transmission error is detected.
- If your checksum is wrong, the device will never accept your message
- You need to know which portion of the payload is subject to the checksum, it is not always the same unfortunately
- Some checksums are more complex to compute than a simple addition; they involve XOR operations (bit inversion)

It is very handy to describe a checksum like this: `CK8`. It means "build a checksum with the last 8 bytes"

```
F041104611 00000000 00000110 CK8 F7
```

This means the checksum is performed on `00000000 00000110` only.

## Decoding Key

Most devices keep things simple using only 7 bits of their memory to fit the restriction of MIDI SysEx. So what you receive is directly readable.

Unfortunately not all of them do that. So you have to convert 7 bit data to 8 bit data using a **Decoding Key** to retrieve a meaningful memory structure.

- The key is provided in the device documentation, for instance in the Korg TR-Rack MIDI spec
- Sometimes the key is completely wrong, for instance in Alesis QS6.1 service manual. In this case this is a nightmare.

A decoding key looks like this:

```yaml
# Korg TR-Rack decoding key
decodingKey:
  start: 6
  end: 1
  key:
    - 0 G7 F7 E7 D7 C7 B7 A7
    - 0 A6 A5 A4 A3 A2 A1 A0
    - 0 B6 B5 B4 B3 B2 B1 B0
    - 0 C6 C5 C4 C3 C2 C1 C0
    - 0 D6 D5 D4 D3 D2 D1 D0
    - 0 E6 E5 E4 E3 E2 E1 E0
    - 0 F6 F5 F4 F3 F2 F1 F0
    - 0 G6 G5 G4 G3 G2 G1 G0
```

In this example, we start from byte 6 and we end just before `F7`:

- `start` is the index of the first decoded byte in the MIDI response (from 0, where `F0` is)
- `end` is an offset from the end of the payload: the byte at that offset is the last one decoded, the following bytes are skipped
  - `0` is the final `F7`
  - `1` is the byte just before `F7`, so `end: 1` is the usual value
  - `end: 2` also skips the final checksum (see [M-Audio Venom](#venom))

8 bytes of MIDI contain 7 bytes of device memory. So the decoding operates on 8 bytes at a time and reads 56 significant bits. Our method `ManufacturerSysExParser#unpackMidiBuffer()` implements this.

- We name those 7 memory bytes A,B,C,D,E,F,G
- Each token of the key is `<byte><bit>`. Bits use the natural numbering: `7` is the MSB (leftmost), `0` is the LSB (rightmost)
- So `A6` means bit 6 of the first memory byte, i.e. the third bit from the right
- The key is read from the MIDI bit stream MSB first: the first token applies to the MSB of the first MIDI byte, the next token to the next bit, and so on
- `0` means "this input bit is not used" because MIDI SysEx bytes only carry 7 data bits

So when you read the decoding key:

- `0 G7 F7 E7 D7 C7 B7 A7` means the very first MIDI byte contains the most significant bits of the next 7 device memory bytes.
- `0 A6 A5 A4 A3 A2 A1 A0` means the second MIDI byte contains 7 bits of the first byte in the device memory. The missing bit `A7` is in the previous MIDI byte.
- ...

What you want is to reconstruct the device memory which is:

```
A7 A6 A5 A4 A3 A2 A1 A0
B7 B6 B5 B4 B3 B2 B1 B0
C7 C6 C5 C4 C3 C2 C1 C0
D7 D6 D5 D4 D3 D2 D1 D0
E7 E6 E5 E4 E3 E2 E1 E0
F7 F6 F5 F4 F3 F2 F1 F0
G7 G6 G5 G4 G3 G2 G1 G0
```

The decoding key can be horrible; this is the case of the Alesis QS6.1. I successfully reverted it after hours of trial and error:

```yaml
decodingKey:
  start: 7
  end: 1
  key:
    - 0 A6 A5 A4 A3 A2 A1 A0
    - 0 B5 B4 B3 B2 B1 B0 A7
    - 0 C4 C3 C2 C1 C0 B7 B6
    - 0 D3 D2 D1 D0 C7 C6 C5
    - 0 E2 E1 E0 D7 D6 D5 D4
    - 0 F1 F0 E7 E6 E5 E4 E3
    - 0 G0 F7 F6 F5 F4 F3 F2
    - 0 G7 G6 G5 G4 G3 G2 G1
```

Here the bits are rotated across the MIDI bytes: the first MIDI byte carries `A6..A0`, and `A7` is moved to the end of the second MIDI byte.

👉 The authoritative key is the one in `devices-library/<brand>/<device>.yml` (here `devices-library/Alesis/QS6.1.yml`). Manually written keys in old manuals are frequently wrong.

The manual was wrong:

![image-20250614202114785](assets/image-20250614202114785.png)

# Uncharted territory

We are now entering vendor-specific SysEx.

- Pain Level 0: This involves digging into device owner manuals, knowing they are sometimes wrong
- Pain Level 1: Sometimes you have to find hidden SysEx commands used by closed-source applications
- Pain Level 2: Sometimes you have to reverse-engineer the memory layout of your device yourself

## Wireshark

[This tool](https://www.wireshark.org/) was primarily designed to capture network packets, but it can now also capture USB packets, and more specifically **MIDI over USB**.

So it is perfect to spy on what a proprietary application dedicated to your hardware does.

### Install

During the installation, select "**Install USBCap**"

![image-20240318201739906](assets/image-20240318201739906.png)

This will trigger the USBCap installer:

![image-20240318201941148](assets/image-20240318201941148.png)

Select "Full":

![image-20240318202026690](assets/image-20240318202026690.png)

Reboot, run Wireshark, and select "USBPcap1" as capture interface:

![image-20240318202653323](assets/image-20240318202653323.png)

Now, in the filter field, type `_ws.col.protocol == "SYSEX"`; this will display only MIDI SysEx messages over USB.

### Example

Now it is time to run any editor for your MIDI device, let's say [Korg Kontrol Editor](https://www.korg.com/us/support/download/product/1/133/), with the device **nanoKEY 2**

In the filter field, type `_ws.col.protocol == "SYSEX"`

![image-20240318203031889](assets/image-20240318203031889.png)

You just have to click on any message to see the content:

![image-20240318203321805](assets/image-20240318203321805.png)

Here the payload appears on the right: `F0 42 50 00 02 F7`. Sometimes Wireshark is able to understand the entire message, sometimes not. 

In this example, we can get information on the Korg website about [nanoKEY2 MIDI Implementation](https://www.korg.com/us/support/download/manual/0/156/2709/)

```
F0 42 50 00 02 F7

F0: SysEx START
42: Manufacturer ID Korg
50: Search Device
00: Request
02: Echo back ID
F7: Sysex END
```

The next message is the response:

![image-20240318204957178](assets/image-20240318204957178.png)

```
F0 42 50 01 00 02 11 01 01 00 03 00 01 00 F7

F0   : SysEx START                      
42   : Manufacturer ID Korg
50   : Search Device                              
01   : Reply                                      
00   : MIDI Global Channel  ( Device ID )   
02   : Echo Back ID                               
11 01: Model ID (nanoKey)
01 00: Member ID
03 00: Minor Version
01 00: Major Version 
F7   :Sysex END                           
```

👉 Note the presence of **little-endian** values: LSB first, MSB last. For instance the **Major Version** value is `0x0001`, not `0x0100`

## LLM

I had impressive results feeding firmware updates and ROM dumps to DeepSeek Flash. At the time of writing, the cost is incredibly low. This is the best way to understand the device as much as possible. 

### How it works

- You pick an LLM model with reasoning capabilities. 
- You pilot this model inside a coding agent (OpenCode for instance)
- You wire the coding agent to various reversing tools using what is called a **MCP Server** (Model Context Protocol)
  - [This one](https://github.com/mrexodia/ida-pro-mcp) for IDA Pro
  - [This one](https://github.com/lauriewired/ghidramcp) for Ghidra (open source disassembler from NSA, download it [here](https://github.com/nationalsecurityagency/ghidra))
  - [This one](https://github.com/morluto/rea) which is famous
- Then you can start your analysis with the LLM, asking questions and disassembling things.

### How to start

- Install the open source coding agent [OpenCode](https://opencode.ai/).
- Install Python, the agent will use it deeply to query the synthesizer or inspect dumps
- Add your DeepSeek API token
- Add the skill `reverse-engineer-anything` and its MCP server. See [here](https://github.com/morluto/rea)
- Add other MCP servers
- Start your reverse engineering project!
- With time you will create your own skills to speed up the analysis

### Pitfalls

PDF manuals are great because they often contain SysEx specifications, BUT here's the catch: **Do not send the entire PDF to the LLM**, or you will waste tokens.

- It is better to elaborate a skill which extracts raw text with **pdftotext** and then selects only the relevant pages for OCR
- Also note that LLM OCR is far beyond what standard OCR tools like [tesseract](https://github.com/tesseract-ocr/tesseract) can do. Use it wisely without consuming too many tokens.

# SysEx Guides

Every guide below is a **free and open source** PDF book dedicated to the SysEx protocol of one device or one family of devices. Each book is also presented in the chapter of its manufacturer; this table simply collects all of them in one place.

👉 These books would not have been possible without the help of **DeepSeek Flash**: producing the 13 books required more than **15 billion tokens** of reverse engineering analysis and Typst code generation, for a total cost of about **90 USD**. Everything is free: it is my donation to the community of synth enthusiasts. I hope one of you will build great editors for our favorite machines.

<!-- BEGIN BOOKS TABLE -->

| Cover | Manufacturer | Device | Title | Description | Pages | Download |
| :---: | --- | --- | --- | --- | :---: | --- |
| <a class="guide-cover-link" href="akai-mpk-261-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/akai-mpk-261-sysex-guide-cover.jpg" alt="AKAI MPK-261 cover"></a> | [AKAI](#akai) | **AKAI MPK-261** | SysEx and Memory Reference | A 61-key MIDI controller of the AKAI MPK2 series, with 141 programmable controls and 30 presets. AKAI never published the memory format of the unit, so this book documents it from the device itself. | 78 | [PDF](akai-mpk-261-sysex-guide.pdf) |
| <a class="guide-cover-link" href="emu-morpheus-ultraproteus-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/emu-morpheus-ultraproteus-sysex-guide-cover.jpg" alt="E-mu Morpheus &amp; UltraProteus cover"></a> | [E-mu](#e-mu) | **E-mu Morpheus & UltraProteus** | SysEx Format Reference | Two rack modules of the 1990s built around the E-mu Z-plane synthesis: the Morpheus (1993) and the UltraProteus (1994). They share one SysEx dialect, documented here once, with the points where the 2 machines differ. | 96 | [PDF](emu-morpheus-ultraproteus-sysex-guide.pdf) |
| <a class="guide-cover-link" href="ensoniq-vfx-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/ensoniq-vfx-sysex-guide-cover.jpg" alt="Ensoniq VFX cover"></a> | [Ensoniq](#ensoniq) | **Ensoniq VFX** | SysEx Format Reference | A 61-key digital synthesizer released in 1989, with 21 voices, 109 waves, 22 effect types and a 12-track multitimbral setup. This book documents its SysEx protocol and its memory layout. | 96 | [PDF](ensoniq-vfx-sysex-guide.pdf) |
| <a class="guide-cover-link" href="evolution-evs1-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/evolution-evs1-sysex-guide-cover.jpg" alt="Evolution EVS-1 cover"></a> | [Evolution](#evolution) | **Evolution EVS-1** | SysEx Format Reference | A 16-voice, 8-part multitimbral expander of the early 1990s, with 98 sounds, 20 groups and 1 block of global settings. This book documents its SysEx protocol and the layout of every field. | 102 | [PDF](evolution-evs1-sysex-guide.pdf) |
| <a class="guide-cover-link" href="kurzweil-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/kurzweil-sysex-guide-cover.jpg" alt="Kurzweil K2600 cover"></a> | [Kurzweil](#kurzweil) | **Kurzweil K2600** | Inside V.A.S.T Data model | The K2600 is a Kurzweil V.A.S.T synthesizer. Its patches use a compact PRAM format on disk and a full MIDI format on the wire; this book documents both, with the Java API built around them. | 192 | [PDF](kurzweil-sysex-guide.pdf) |
| <a class="guide-cover-link" href="m-audio-venom-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/m-audio-venom-sysex-guide-cover.jpg" alt="M-Audio Venom cover"></a> | [M-Audio](#m-audio) | **M-Audio Venom** | SysEx Format Reference | A 49-key virtual-analog synthesizer designed by Taiho Yamada and engineers from Alesis, sold under the M-Audio logo in 2011. Often considered the last Alesis synthesizer, it is documented here from its SysEx protocol: the message format, the Single and Multi blocks, the global settings and the arpeggiator patterns. | 78 | [PDF](m-audio-venom-sysex-guide.pdf) |
| <a class="guide-cover-link" href="novation-mininova-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/novation-mininova-sysex-guide-cover.jpg" alt="Novation MiniNova cover"></a> | [Novation](#novation) | **Novation MiniNova** | SysEx Format Reference | A compact 18-voice synthesizer built on the UltraNova engine. This book restates the complete patch map, the global settings, the checksums, the firmware update container and the full Control Change and NRPN tables. | 120 | [PDF](novation-mininova-sysex-guide.pdf) |
| <a class="guide-cover-link" href="novation-summit-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/novation-summit-sysex-guide-cover.jpg" alt="Novation Summit cover"></a> | [Novation](#novation) | **Novation Summit** | SysEx Format Reference | A bi-timbral synthesizer from Novation. Novation publishes no SysEx specification for it, so this book restates the community spreadsheet attributed to SerErris and adds the frame layouts and the encodings. | 94 | [PDF](novation-summit-sysex-guide.pdf) |
| <a class="guide-cover-link" href="boss-ds-330-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/boss-ds-330-sysex-guide-cover.jpg" alt="Boss DS-330 (Sound Canvas) cover"></a> | [Roland](#roland) | **Boss DS-330 (Sound Canvas)** | SysEx Format Reference | A 16-part multitimbral sound module of the early 1990s, and a Roland Sound Canvas rebadged by Boss. This book documents its SysEx protocol: the system settings, the patch parameters and the drum maps. | 55 | [PDF](boss-ds-330-sysex-guide.pdf) |
| <a class="guide-cover-link" href="roland-se02-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/roland-se02-sysex-guide-cover.jpg" alt="Roland SE-02 cover"></a> | [Roland](#roland) | **Roland SE-02** | SysEx Format Reference | A monophonic analog synthesizer of the Roland Boutique line, designed with Studio Electronics. This book documents its SysEx protocol: the system settings, the patches and the sequencer patterns and songs. | 55 | [PDF](roland-se02-sysex-guide.pdf) |
| <a class="guide-cover-link" href="yamaha-cs1x-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/yamaha-cs1x-sysex-guide-cover.jpg" alt="Yamaha CS1x cover"></a> | [Yamaha](#yamaha) | **Yamaha CS1x** | SysEx Format Reference | A 61-key AWM2 control synthesizer of 1996, built for dance and techno performance with 128 Preset Performances, 128 User Performances, 4 Layers, an arpeggiator and 3 effect units. The book documents its native Performance mode, its early XG implementation and its GS mode (named TG300B by Yamaha), with reusable XG and GS chapters shared with other books. | 134 | [PDF](yamaha-cs1x-sysex-guide.pdf) |
| <a class="guide-cover-link" href="yamaha-cs2x-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/yamaha-cs2x-sysex-guide-cover.jpg" alt="Yamaha CS2x cover"></a> | [Yamaha](#yamaha) | **Yamaha CS2x** | SysEx Format Reference | A 61-key AWM2 control synthesizer of 1998 and successor of the CS1x, with 64-note polyphony, 16 MB of wave ROM, 256 Preset and 256 User Performances, 4 Layers and 3 effect units. The book documents its native Performance mode, its XG implementation with Multi Part and Drum Setup extensions, its GS mode and its compatibility with CS1x bulk data, with reusable XG and GS chapters shared with other books. | 233 | [PDF](yamaha-cs2x-sysex-guide.pdf) |
| <a class="guide-cover-link" href="yamaha-tg33-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/yamaha-tg33-sysex-guide-cover.jpg" alt="Yamaha TG-33 cover"></a> | [Yamaha](#yamaha) | **Yamaha TG-33** | Sysex Format Reference | A hybrid AWM + FM tone generator of 1990, with 32 voices, 4 elements per voice and 16 parts in MULTI mode. This book documents its native SysEx protocol: the parameter change messages, the packed voice and multi blocks, the system settings, the bulk types and the conversion of SY22 voices. | 72 | [PDF](yamaha-tg33-sysex-guide.pdf) |
| <a class="guide-cover-link" href="yamaha-tg500-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/yamaha-tg500-sysex-guide-cover.jpg" alt="Yamaha TG-500 cover"></a> | [Yamaha](#yamaha) | **Yamaha TG-500** | Sysex Format Reference | The rack version of the SY85, released in 1992 around 2 independent AWM2 generation units of 32 notes each. The book documents its normal, drum, performance and multi blocks, its setup and program change table, its 90 effect types and the Sample Dump Standard, with the 2 edit buffers and the play modes that gate every write. | 92 | [PDF](yamaha-tg500-sysex-guide.pdf) |
| <a class="guide-cover-link" href="yamaha-tq5-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/yamaha-tq5-sysex-guide-cover.jpg" alt="Yamaha TQ-5 cover"></a> | [Yamaha](#yamaha) | **Yamaha TQ-5** | Sysex Format Reference | A desktop 4-operator FM expander of 1988, the module version of the YS200 and an 8-track sequencer. The book documents the family protocol: the type codes, the VCED, VMEM, ACED and ACED2 voice blocks, the system setup and its 8 instruments, the effect block and the NSEQ sequence. | 63 | [PDF](yamaha-tq5-sysex-guide.pdf) |
| <a class="guide-cover-link" href="yamaha-tx81z-sysex-guide.pdf" target="_blank" rel="noopener noreferrer"><img class="guide-cover" src="assets/yamaha-tx81z-sysex-guide-cover.jpg" alt="Yamaha TX-81z cover"></a> | [Yamaha](#yamaha) | **Yamaha TX-81z** | Sysex Format Reference | A 4-operator FM expander of 1987, built on the Yamaha YM2414 (OPZ) with 8 operator waveforms, 8 notes of polyphony and 2 assignable outputs. The book documents its 3 message classes, its VCED, ACED and VMEM voice formats, its performance and system blocks, its micro-tuning tables and its program change table. | 77 | [PDF](yamaha-tx81z-sysex-guide.pdf) |

<!-- END BOOKS TABLE -->

All the books are **open source**: their Typst sources live in this repository (`books/`), so you can read them, rebuild them and adapt them, and they stay in sync with the code and the memory maps. The repository, books included, is licensed under the [GNU Affero General Public License v3.0](https://github.com/hypercube-software/Audio-Workshops/blob/main/LICENSE): you can reuse, modify and redistribute it under the same license, including when you offer a modified version as a network service.

# Roland

Roland provides a relatively good amount of information about their SysEx. 

- You will find SysEx descriptions at the end of every owner manual
- Unfortunately sometimes the information is wrong, especially on parameters addresses.
- They basically use SysEx to access various **memory addresses** in the device for reading or writing.

The overall format of a command looks like this:

```
F0 41 dd mm cc ... F7
41: Manufacturer ID 'Roland'
dd: Device ID
mm: Model ID
cc: Command ID
```

Two types of communication are provided with their relative commands:

- **One Way** Transfer
  - `0x11 RQ1`: Data Request
  - `0x12 DT1`: Data Response
- **Handshaking** Transfer
  - `0x40 WSD`: Wait To Send Data
  - `0x41 RQD`: Request Data
  - `0x42 DAT`: Data Set
  - `0x43 ACK`: Acknowledge
  - `0x45 EOD`: End of Data
  - `0x4E ERR`: Communication Error
  - `0x4F RJC`: Rejection

## Packed bytes

Roland uses this very specific format to encode 21-bit **addresses** and **sizes** into the SysEx message.

- The main idea is to produce bytes which are always below `0x80`, so the first bit on the left is always zero.
- This means a 21-bit address like `0x1FFFFF` will be encoded in `0x7F7F7F` in the SysEx.
- I call this format **packed bytes**, because regular bytes are packed into 7-bit bytes

💀 This is, of course, a real pain to deal with: try to add sizes to addresses to see what I mean.

## Nibbles

Roland also uses **half bytes**, also called [Nibbles](https://en.wikipedia.org/wiki/Nibble) to store information in the device memory.

- This means `0x7F` will be encoded into `0x070F`
- Don't worry, there is no such thing as packed Nibbles. This is painful enough like this.

Typically, you will find this encoding in **Bulk Dumps** in their **Sound Canvas** devices.

## Bulk Dumps

Bulk Dump is the term used by Roland to talk about **saving** and **restoring** device settings.

- When you trigger a dump from the device panel, a Bulk Dump is sent to your computer
- You can also programmatically query such dump with a `RQ1` message

Given what we saw, you are now ready to understand the calculations found in various Roland owner manuals. 

For instance the [Sound Canvas 55 Manual](https://en.wikipedia.org/wiki/Roland_SC-55) says this:

> Bulk Dump:
>
> PATCH ALL = (64 + (112 * 16)) = 0x740 bytes
>
> 0x740 * 2 (Nibbles) = 1D 00

First thing to understand: A bulk size is in **packed format**. So `0x1D00`  must be translated to the real size.

```
0x1D00 = 00011101 00000000
         00001110 10000000 // shift 1 bit on the right
       = 0xE80
       = 3712 bytes
```

So the bulk size is `3712` and we know the content is **nibbles**, so the real size is: 

```
3712 / 2 = 1856
         = 0x740
```

💀 Because of this, most of the documentation provided by Roland is a real nightmare to understand properly.

- They mix unpacked sizes with normal sizes
- They mix hexadecimal with decimal representation
- They mix nibble sizes with normal sizes

You have to understand that:

- Some memory sections are dedicated to Bulk dumps and are encoded in Nibbles
- Some memory sections are using regular bytes

For instance in their **Sound Canvas**:

- The address `0x400000` contains the **system parameters** in bytes
- The address `0x480000` contains the same thing in nibbles for a Bulk Dump

Most of the time they will describe precisely the first memory section, without explaining precisely the layout of the second section. Just know that everything will be **twice larger**. That's all.

## Guides

<book-card pdf="roland-se02-sysex-guide.pdf" cover="assets/roland-se02-sysex-guide-cover.jpg" title="Roland SE-02 — SysEx Format Reference.">
A monophonic analog synthesizer of the Roland Boutique line, designed with Studio Electronics. This book documents its SysEx protocol: the system settings, the patches and the sequencer patterns and songs.
</book-card>

<book-card pdf="boss-ds-330-sysex-guide.pdf" cover="assets/boss-ds-330-sysex-guide-cover.jpg" title="Boss DS-330 — SysEx Format Reference.">
A 16-part multitimbral sound module of the early 1990s, and a Roland Sound Canvas rebadged by Boss. This book documents its SysEx protocol: the system settings, the patch parameters and the drum maps.
</book-card>

# AKAI

AKAI provides very little documentation for the MPK range. You can dump the memory with a SysEx message, but the layout is not published, so you have to work it out yourself.

## MPK series

I had the opportunity to investigate an MPK-261. The MPK exposes its memory through a bunch of commands. They differ from most devices in one way: the same address numbers are reused by several **memory spaces**, and the command you send selects the space a read or a write targets.

- **CurrentPreset**, **Global** and **UserPresets** all start at `0x0000`.
- The unit edits two **edit buffers** in RAM — one for the global settings, one for the preset — and saves to **flash memory**.

Here is how to query an MPK-249 or an MPK-261:

```
F0 47 dd dd 20 00 03 ss aa aa F7
example:
F0 47 00 25 20 00 03 50 00 18 F7

F0 : SysEx START
47 : AKAI
dd : 00 24 : MPK-249
dd : 00 25 : MPK-261
ss : how many bytes to read
aa : where to read in memory
F7 : Sysex END
```

The command set reads and writes the two edit buffers (`QGLOB`/`WGLOB`, `QEDIT`/`WEDIT`) and the user presets (`QPRESET`/`WPRESET`).

## Guide

<book-card pdf="akai-mpk-261-sysex-guide.pdf" cover="assets/akai-mpk-261-sysex-guide-cover.jpg" title="AKAI MPK-261 — SysEx and Memory Reference.">
A 61-key MIDI controller of the AKAI MPK2 series, with 141 programmable controls and 30 presets. AKAI never published the memory format of the unit, so this book documents it from the device itself.
</book-card>

# Behringer

Behringer provides a little bit of information but not all of it. You are supposed to use their closed-source application to edit parameters of your device (typically this is the case for their [Neutron](https://en.wikipedia.org/wiki/Neutron_(synthesizer))). In this case, with the right tool, you can discover which SysEx are sent by their application.

## Dump Request

```
F0 00 20 32 28 7F 05 F7

F0      : SysEx START
00 20 32: Manufacturer ID Behringer
7F      : DEVICE ID (Broadcast)
05      : Dump request
F7      : Sysex END
```



# Korg

Similar to Behringer, Korg won't give you much information about their SysEx. You have to use their closed-source application to edit device settings. In this case, with the right tool, you can discover which SysEx are sent by their application.

Nevertheless you can find some information for various devices:

- [nanoKEY MIDI Implementation ](https://www.korg.com/us/support/download/manual/1/250/2712/) (surprisingly nothing is provided for [nanoKEY Studio](https://www.korg.com/us/support/download/product/0/551/))
- [nanoKEY2 MIDI Implementation](https://www.korg.com/us/support/download/manual/0/156/2709/)
- [nanoKontrol MIDI Implementation](https://www.korg.com/us/support/download/manual/1/252/2713/)
- [nanoKontrol2 MIDI Implementation](https://www.korg.com/us/support/download/manual/0/159/2710/)
- [Korg M1 Owner Manual](https://www.korg.com/us/support/download/manual/1/139/1685/)

## Overview

Most Korg SysEx follow this scheme:

```
F0 42 xy yy ... F7

F0: SysEx START
42: Manufacturer ID Korg
 x: Format
 y: Device ID, also called Global Channel
 ...
F7: Sysex END
```

The content of the message depends on the **format** value.

- x = 3, format used by old models like a Korg **M1** or **Triton**
- x = 4, format used by recent models like a **NanoKey2** or **nanoKONTROL2**

We will focus on the last one.

## Models ID

Depending on the message, a **Model ID** appears in 16 or 24 bits. You can also consider 32-bit IDs if you include the **Sub ID**.

```
32 bit Model ID = 0x00mmmmss
mmmm = 16 bits Model ID
ss = Sub ID

NanoKey      = 0x00010200
NanoKey2     = 0x00011101
nanoKONTROL  = 0x00010400
nanoKONTROL2 = 0x00011300
```

## Member ID

The Member ID is the Korg Sub ID on 16 bits. Originally, it comes from standard **Inquiry messages**.

## Search Device

This message is used to identify recent Korg devices (NanoKey2, nanoKONTROL2...). It is very close to the standard **Inquiry Message** we saw earlier.

Request:

```
F0 42 50 00 02 F7

F0: SysEx START
42: Manufacturer ID Korg
50: Search Device
00: Request
02: Echo back ID
F7: Sysex END
```

Response:

```
F0 42 50 01 00 02 11 01 01 00 03 00 01 00 F7

F0   : SysEx START                      
42   : Manufacturer ID Korg
50   : Search Device                              
01   : Reply                                      
00   : MIDI Global Channel  ( Device ID )   
02   : Echo Back ID                               
11 01: Model ID (nanoKey 2) in little endian
01 00: Member ID in little endian
03 00: Minor Version in little endian
01 00: Major Version in little endian
F7   : Sysex END        
```

Given the 16-bit **Model ID** and the 16-bit **Member ID**, we can forge the 32-bit **Model ID** for the nanoKey2: `0x00011101`

The version in this example is **1.3**

## Data Dump

This message is used to **retrieve settings** from recent Korg devices (NanoKey2, nanoKONTROL2...).

Request:

```
F0 42 40 00 01 11 01 1F 10 00 F7

F0         : SysEx START                      
42         : Manufacturer ID Korg
40         : Format and Device ID (4 = Format, 0 = Device ID)
00 01 11 01: Model ID (nanoKey2)
1F         : Data Dump Command
10         : Data Dump Request
00         : -
F7         : Sysex END   
```

Response:

```
F0 42 40 00 01 11 01 7F 4B 40 7A 00 7F 02 7F 7F
7F 7F 71 7F 40 01 7F 7F 7F 7F 03 7F 7F 01 01 00
00 7F 06 02 7F 7F 01 40 00 00 7C 7F 00 7F 7F 7F
7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F
7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F 7F
7F 7F 01 7F F7

F0         : SysEx START                      
42         : Manufacturer ID Korg
40         : Device ID (0x4g where g = id)
00 01 11 01: Model ID (nanoKey2)
7F         : Data Dump Command
4B         : Data Dump size + 1
40         : Data Dump Type: Scene
...
0x4A bytes of content
...
```

## Decoding Key

Some vintage devices like the TR-Rack use all 8 bits of their memory which is not compatible with the 7 bit requirement of SysEx. So the SysEx must use an encoding to convert a stream of bytes. This was explained earlier in the chapter [Decoding Key](#decoding-key)

# Yamaha

## Jargon

| Name                              | Description                                                  |
| --------------------------------- | ------------------------------------------------------------ |
| **Voice** Mode or **Single** Mode | Monotimbral mode. You can play only one preset               |
| **Performance** Mode              | Multi-timbral mode where you can play multiple presets in stack/layer or in keyboard split for a single MIDI channel |
| **Multi** Mode                    | Multi-timbral mode where one preset is assigned to a specific MIDI channel |

Sometimes, the multi mode and the performance mode are the same:

- The TX-81z, for instance, uses Performance mode to talk about Multi mode
- The TG-33 talks about Multi mode only

## Manuals

Yamaha did a fantastic job to provide all manuals for all devices including the old ones. You can get them in their library [here](https://usa.yamaha.com/support/manuals/index.html).

## Overview

Yamaha bulk requests are typed with ASCII identifiers like  `LM  0066SY`, `LM  0065VC` or `LM  0065DR`

- `LM` stands for "load memory" (apparently).
- Unlike Roland, memory locations are not pointed to by addresses but by a tuple `<identifier, memory type, memory number>`
- Unlike Roland, there is no checksum in the request

Overall format is:

```
F0 43 2c 20 7A <IDENTIFIER> 0000000000000000000000000000 <MEMORY TYPE> <MEMORY NUMBER> F7
43: Yamaha
 c: receive channel typically 0x0
```

## Checksum

If you plan to compute a Yamaha checksum, it starts:

- For old devices like **TX-81z**, **TG-33** or **TG-500**: where the `<IDENTIFIER>` starts.
- For newer devices like **CS1x**: where the memory address starts.

![image-20260301194847269](assets/image-20260301194847269.png)

Here:

- The 8-bit sum is `0x74` (use [HxD](https://mh-nexus.de/en/hxd/) to get it easily)
- The checksum is `0x0C`
- We can verify `0x74 + 0x0C mod 0x80 = 0` 

## TG-500

The TG-500 (rack version of the SY-85) is weird because it uses **2 edit buffers**: one for **voices** and one for **drums**.

- If you select a normal voice and ask for the drum edit buffer you won't get any response
- You have to select the right edit buffer given the current patch
- How do you know if the current patch is a voice or a drum? 
  - Voice 63 is ALWAYS a drum. That's all.
  - Voices from 0-62 are regular voices

| Bulk request type | Identifier   | memory type         | memory number |
| ----------------- | ------------ | ------------------- | ------------- |
| Normal Voice      | `LM  0065VC` | `0x00`: internal 1  | 0-62          |
|                   |              | `0x03`: internal 2  | 0-62          |
|                   |              | `0x7F`: edit buffer | 0-62          |
| Drum Voice        | `LM  0065DR` | `0x00`: internal 1  | 63            |
|                   |              | `0x03`: internal 2  | 63            |
|                   |              | `0x7F`: edit buffer | 63            |
| Performance       | `LM  0065PF` | `0x00`              | 0-63          |
| Multi             | `LM  0065MU` | `0x00`              | 0-9           |
| System setup      | `LM  0066SY` | `0x00`              | 0             |
| Sample            | `LM  0040SA` | `0x00`              | 0-63          |

Payload Example:

```
F0 43 20 7A <IDENTIFIER>         0000000000000000000000000000 <MEMORY TYPE> <MEMORY NUMBER> F7
F0 43 20 7A 4C4D2020303036355643 0000000000000000000000000000 03            04              F7
F0 43 20 7A LM  0065VC           0000000000000000000000000000 03            04              F7
=> Request a Bulk Dump for device 0x20 of the "Normal Voice" from "Internal 2", "number 4"
```

## TG-33

| Bulk request type | Identifier   |
| ----------------- | ------------ |
| Voice             | `LM  0012VC` |
| Voice Edit Buffer | `LM  0012VE` |
| Multi             | `LM  0012MU` |
| System            | `LM  0012SY` |

Payload Example:

```
F0 43 20 7A <IDENTIFIER>         0000000000000000000000000000 <MEMORY TYPE> <MEMORY NUMBER> F7
F0 43 20 7A 4C4D2020303036355643 0000000000000000000000000000 03            04              F7
F0 43 20 7A LM  0065VC           0000000000000000000000000000 03            04              F7
=> Request a Bulk Dump for device 0x20 of the "Normal Voice" from "Internal 2", "number 4"
```

## TX-81z

TX-81z follows a different scheme:

```1
F0 43 2c 20 <BULK TYPE> <IDENTIFIER> F7
43: Yamaha
 c: receive channel typically 0x0
BULK TYPE : 0x03, 0x04 or 0x7E
IDENTIFIER: not always required
```

This device is compatible with the Yamaha DX-21/27/100 models, so the memory is divided into two parts:

- **VCED** (Voice Edit): is common to all models
- **ACED** (Additional Voice Edit): is specific to the TX-81z

The **presets** memory is divided in 6 sections:

| Memory                      | Number of presets | Note                            |
| --------------------------- | ----------------- | ------------------------------- |
| Edit Buffer                 | 1                 | RAM: Lost when power down       |
| I (user memory, "initials") | 32                | EEPROM: Lost if battery is dead |
| A1                          | 32                | ROM                             |
| A2                          | 32                | ROM                             |
| A3                          | 32                | ROM                             |
| A4                          | 32                | ROM                             |
| **TOTAL**                   | **160**           |                                 |

Bulk requests:

| Bulk request type                                                               | Bulk Type | Identifier   |
| ------------------------------------------------------------------------------- | --------- | ------------ |
| **VCED**: Voice Edit Buffer (for backward compatibility, does not include ACED) | 0x03      | N/A          |
| **VMEM**: Voice Memory Bulk (ACED+VCED for 32 presets "I")                      | 0x04      | N/A          |
| **SCED**: ACED + VCED Edit buffer                                               | 0x7E      | `LM  8976AE` |
| **PCED**: Performance Edit Buffer                                               | 0x7E      | `LM  8976PE` |
| **PMEM**: 32 Performance Bulk (24 internals + 8 initials)                       | 0x7E      | `LM  8976PM` |
| **SYS:** System Data                                                            | 0x7E      | `LM  8976S0` |
| **SYS:** Program Change Table                                                   | 0x7E      | `LM  8976S1` |
| **SYS:** Effect Data                                                            | 0x7E      | `LM  8976S2` |
| **Micro Tune**: Octave                                                          | 0x7E      | `LM  MCRTE0` |
| **Micro Tune**: Full Keyboard                                                   | 0x7E      | `LM  MCRTE1` |

Payload Example:

```
F0 43 20 7E <IDENTIFIER>         F7
F0 43 20 7E 4C4D2020383937364145 F7
F0 43 20 7E LM  8976AE           F7
=> Request a Bulk Dump for device 0x20 of the "SCED"
```

This device does not understand the bank select MIDI message, so if you plan to scan all patches programmatically, it's gonna be fun:

- The default Program Change table gives you only access to banks I, A, B, C
- You need to make another one to access bank D and Performances!

So if you want to select ANY patch, you need to send a SysEx to redefine the program change table. Something like this:

```
F0 43 00 7E 02 0A 'LM  8976S1' 01 00 01 01 01 02 01 03 01 04 01 05 01 06 01 07 01 08 01 09 01 0A 01 0B 01 0C 01 0D 01 0E 01 0F 01 10 01 
11 01 12 01 13 01 14 01 15 01 16 00 17 00 18 00 19 00 1A 00 1B 00 1C 00 1D 00 1E 00 1F 01 20 01 21 01 22 01 23 01 24 01 25 01 26 01 27 01
28 01 29 01 2A 01 2B 01 2C 01 2D 01 2E 01 2F 01 30 01 31 01 32 01 33 01 34 01 35 01 36 01 37 00 38 00 39 00 3A 00 3B 00 3C 00 3D 00 3E 00
3F 00 40 00 41 00 42 00 43 00 44 00 45 00 46 00 47 00 48 00 49 00 4A 00 4B 00 4C 00 4D 00 4E 00 4F 00 50 00 51 00 52 00 53 00 54 00 55 00
56 00 57 00 58 00 59 00 5A 00 5B 00 5C 00 5D 00 5E 00 5F 00 60 00 61 00 62 00 63 00 64 00 65 00 66 00 67 00 68 00 69 00 6A 00 6B 00 6C 00
6D 00 6E 00 6F 00 70 00 71 00 72 00 73 00 74 00 75 00 76 00 77 00 78 00 79 00 7A 00 7B 00 7C 00 7D 00 7E 00 7F CK266 F7
```

Wonderful, isn't it? Our **MPM** (MIDI Preset Manager) handles this kind of craziness.

## CS1x

This device uses 3 modes:

- **Performance**: use keyboard split or stacked sounds
- **XG** or **Multi**: you play up to 16 sounds per MIDI channel
- **TG300B**: General MIDI standard to play MIDI files

⚠️ Sadly, there is no "Voice Mode" where you can just audit all possible patches.

The CS1x is a strange beast because it uses the **same model ID as the Yamaha QS-300** but has a different memory content at the same time.

- "Native" SysEx requests use the QS-300 model ID `0x4B`
- "XG" Dump requests use the XG model ID `0x4C`

SysEx specification is available in page 21 of the document "CS1X DATA LIST" which can be downloaded from the Yamaha library [here](https://usa.yamaha.com/files/download/other_assets/9/318059/CS1xE2.pdf). Unfortunately it is not very clear to read.

The overall format looks like this:

```bash
F0 ii td mm aa aa aa F7

ii = Yamaha identifier = $43
t  = request type: 
	0 = Dump update
	1 = Parameter update
	2 = Dump request
	3 = Parameter request	
d  = device id = 0
mm =  model id
	$4B = Native, CS1X, performance mode
	$4C = XG, multi mode

aa = memory address

F043104B ... F7 # typical performance command
F043204C ... F7 # typical multi command
```

The memory layout for **performance mode** looks like this (see table `<2-1>` in the manual):

```
SYSTEM 
50 00 00 CS1x System

Current Performance (Edit buffer)
60 00 00 Current Performance Common
60 01 00 Current Performance Layer1
60 02 00 Current Performance Layer2
60 03 00 Current Performance Layer3
60 04 00 Current Performance Layer4

User Performance 1 
70 00 00 User Performance Common
71 00 00 User Performance Layer1
72 00 00 User Performance Layer2
73 00 00 User Performance Layer3
74 00 00 User Performance Layer4
...
User Performance 128
70 7F 00 User Performance Common
71 7F 00 User Performance Layer1
72 7F 00 User Performance Layer2
73 7F 00 User Performance Layer3
74 7F 00 User Performance Layer4
```

The memory layout for multi mode looks like this (see table `<1-1>` in the manual):

```
MULTI PART 
08 00 00 Multi Part 1
...
08 0F 00 Multi Part 16
08 10 00 Reserved
```

Here some examples:

```bash
# change mode
# See table <2-2> in the manual
F043104B 50 00 06 mode F7
mode: 
	$03 = Performance mode
	$01 = XG mode (Multi)

# Edit buffer for Performance (Common parameters including performance name)
# Table <2-3> in the manual
F043204B 60 00 00 F7

# Edit buffer for Performance layer
# Table <2-4> in the manual
F043204B 60 layer 00 F7
layer: [1-4]

# Edit buffer for Multi part
# Table <1-5> in the manual
F043204C 08 part 00 F7
part: [0-15], the MIDI channel
```

Unclear documentation:

The documentation indicates "**Current Performance Common**" at memory address `60 00 00`, but gives no title for:

- `60 00 30`: **Current Performance Effect settings**, see page 24
- `60 00 50`: **Current Performance Controllers settings**, see page 25

Having fun: 

Since this device does not have a "Voice Mode", I made a `CS1XPresetGenerator` to generate SysEx for all possible voices of the device. Using MPM (MIDI Preset Manager), it is now possible to audit all voices of the CS1x. I invite you to take a look at this class.

## Guides

<book-card pdf="yamaha-cs1x-sysex-guide.pdf" cover="assets/yamaha-cs1x-sysex-guide-cover.jpg" title="Yamaha CS1x — SysEx Format Reference.">
A 61-key AWM2 control synthesizer of 1996, built for dance and techno performance with 128 Preset Performances, 128 User Performances, 4 Layers, an arpeggiator and 3 effect units. The book documents its native Performance mode, its early XG implementation and its GS mode (named TG300B by Yamaha), with reusable XG and GS chapters shared with other books.
</book-card>

<book-card pdf="yamaha-cs2x-sysex-guide.pdf" cover="assets/yamaha-cs2x-sysex-guide-cover.jpg" title="Yamaha CS2x — SysEx Format Reference.">
A 61-key AWM2 control synthesizer of 1998 and successor of the CS1x, with 64-note polyphony, 16 MB of wave ROM, 256 Preset and 256 User Performances, 4 Layers and 3 effect units. The book documents its native Performance mode, its XG implementation with Multi Part and Drum Setup extensions, its GS mode and its compatibility with CS1x bulk data, with reusable XG and GS chapters shared with other books.
</book-card>

<book-card pdf="yamaha-tg33-sysex-guide.pdf" cover="assets/yamaha-tg33-sysex-guide-cover.jpg" title="Yamaha TG-33 — Sysex Format Reference.">
A hybrid AWM + FM tone generator of 1990, with 32 voices, 4 elements per voice and 16 parts in MULTI mode. This book documents its native SysEx protocol: the parameter change messages, the packed voice and multi blocks, the system settings, the bulk types and the conversion of SY22 voices.
</book-card>

<book-card pdf="yamaha-tg500-sysex-guide.pdf" cover="assets/yamaha-tg500-sysex-guide-cover.jpg" title="Yamaha TG-500 — Sysex Format Reference.">
The rack version of the SY85, released in 1992 around 2 independent AWM2 generation units of 32 notes each. The book documents its normal, drum, performance and multi blocks, its setup and program change table, its 90 effect types and the Sample Dump Standard, with the 2 edit buffers and the play modes that gate every write.
</book-card>

<book-card pdf="yamaha-tq5-sysex-guide.pdf" cover="assets/yamaha-tq5-sysex-guide-cover.jpg" title="Yamaha TQ-5 — Sysex Format Reference.">
A desktop 4-operator FM expander of 1988, the module version of the YS200 and an 8-track sequencer. The book documents the family protocol: the type codes, the VCED, VMEM, ACED and ACED2 voice blocks, the system setup and its 8 instruments, the effect block and the NSEQ sequence.
</book-card>

<book-card pdf="yamaha-tx81z-sysex-guide.pdf" cover="assets/yamaha-tx81z-sysex-guide-cover.jpg" title="Yamaha TX-81z — Sysex Format Reference.">
A 4-operator FM expander of 1987, built on the Yamaha YM2414 (OPZ) with 8 operator waveforms, 8 notes of polyphony and 2 assignable outputs. The book documents its 3 message classes, its VCED, ACED and VMEM voice formats, its performance and system blocks, its micro-tuning tables and its program change table.
</book-card>

# Novation

Novation does not provide a SysEx specification for their latest devices.

- They rely a lot on NRPN messages instead, which is a good idea to **write** into the device memory. But how to **read**?
- Fortunately, SysEx commands have been discovered to **read** the memory of the devices

```
F0 bb bb bb dd dd cc ..COMMAND.. F7
bb = brand = 00 20 29 = Novation
dd = device
    01 11 = Summit
    03 01 = Mininova
    01 20 = SuperNova
    01 21 = Nova
    33 00 = Bass station II
    03 03 = automap SLMKII
    02 0C = Launchpad X
    01 60 = Circuit
cc = device id (7F = any)
COMMAND = depends on the device
```

## Mininova

This device is one of those where all patches are in EEPROM so you can override everything. Fortunately, a factory reset will return the patches to their defaults.

The COMMAND to request a patch memory is:

```
40 tt 00 00 bb pp
tt = type of patch 00=current edit buffer 01=ROM memory
bb = bank number 00 for edit buffer, [1-3] otherwise
pp = patch number [0-127]
```

Query the edit buffer:

```
F0 002029 03017F 40 000000 00 00 F7
```

Query bank patches:

```
F0 002029 03017F 41 010000 bank prg F7
# query patch 0 of bank 1
F0 002029 03017F 41 010000 01 00 F7 
# query patch 1 of bank 2
F0 002029 03017F 41 010000 02 01 F7 
```

The COMMAND to reboot the device in Firmware mode is:

```
F0 00 20 29 00 71 00 1E 00 00 01 01 06 09 F7
```

⚠️ This command will turn off the MIDI driver "Mininova" and start a special one called "Novation Mininova". It's like the Mininova changes its USB ID.

This special mode is useful if you plan to do a factory reset.

## Summit

There is no official documentation for SysEx. A community spreadsheet attributed to SerErris documents the protocol [here](https://docs.google.com/spreadsheets/d/1l2pmChldan5rKX16_9F1Q6kN67XePRF1hlxebOXR3lk/edit?gid=241618355#gid=241618355). The full reference is also available as a book below.

The COMMAND to request a patch memory is:

```
0133 40 000000 bank prg

bank 00 prg 00 => Edit Buffer
bank [1-4], prg [0-127] => Patches
```

Example to get the Edit buffer:

```
F0 002029 01 11 0133 40 000000 00 00 F7
```

The COMMAND to request a multi memory is:

```
0133 43 000000 bank prg
bank 00 prg 00 => Edit Buffer for Multi
bank [1-4], prg [0-127] => Multi
```

Example to get the Multi of bank 1, prg 2:

```
F0 002029 01 11 0133 42 000000 01 02 F7
```

The COMMAND to request the multi edit buffer is:

```
0133 43 000000 00 00
```

Example:

```
F0 002029 01 11 0133 42 000000 00 00 F7
```

## Guides

<book-card pdf="novation-mininova-sysex-guide.pdf" cover="assets/novation-mininova-sysex-guide-cover.jpg" title="Novation MiniNova - SysEx Format Reference.">
A compact 18-voice synthesizer built on the UltraNova engine. This book restates the complete patch map, the global settings, the checksums, the firmware update container and the full Control Change and NRPN tables.
</book-card>

<book-card pdf="novation-summit-sysex-guide.pdf" cover="assets/novation-summit-sysex-guide-cover.jpg" title="Novation Summit - SysEx Format Reference.">
A bi-timbral synthesizer from Novation. Novation publishes no SysEx specification for it, so this book restates the community spreadsheet attributed to SerErris and adds the frame layouts and the encodings.
</book-card>

# Alesis

Alesis devices use all 8 bits of their memory which is not compatible with the 7 bit requirement of SysEx. So the SysEx must use an encoding to convert a stream of bytes. This was explained earlier in the chapter [Decoding Key](#decoding-key)

## QS6.1

Get the current patch:

```
F0 00 00 0E 0E 03 00 F7
```

Get the current mix:

```
F0 00 00 0E 0E 0F 64 F7
```

The QS6.1 decoding key is wrong in the service manual. 

The memory layout is not limited to bytes. It is very compact so you need to read or write bit per bit. Very painful.

## Micron

No SysEx specification for this device unfortunately. BUT, you can find a Perl script written by Bret Victor himself in 2004 when he invented the Micron.

This script is called `ion_program_decoder.pl` and contains precious information on the SysEx for the ION which is the big brother of the Micron (same device, more buttons).

💀 How the Micron handles banks is insane.
 - On the device and in the manual there is PURPOSELY NO BANK CONCEPT (see chapter 18 page 31 'store a copy?')
 - There is absolutely no official information on the real MIDI banks (Red, Green, Blue, Yellow, Edit terminology)
 - The mapping between the device memory and the control change contains holes!
 - So to get the complete list you have to brute force the 127 programs and see if the device responds to SysEx

| Bank Name | Bank Select Number | Valid Program Change |
| --------- | ------------------ | -------------------- |
| Red       | 0                  | 10-92;94-127         |
| Green     | 1                  | 0-127                |
| Blue      | 2                  | 0-127                |
| Yellow    | 3                  | 0-127                |
| Edit      | 4                  | 0-66;68;70-95        |

Get the current patch:

```
F0 00 00 0E 26 41 bank 00 prg F7
bank 0=Red, bank 1=Green, bank 2=Blue, bank 3=Yellow (user), bank 4=Edit bank
prg = [0-3] for edit bank, [0-127] otherwise
```

Like the QS6.1, a **decoding key** must be used. The Micron key is very standard; in fact, it is the same as the Korg TR-Rack whereas the QS6.1 key is pure madness.

# Evolution

## EVS-1

The EVS-1 is an interesting relic. The MIDI specification can be found [here](https://www.deepsonic.ch/deep/docs_manuals/evolution_evs-1_midi_implementation.pdf); unfortunately, it is incomplete or wrong.

This synth uses the following jargon:

- **Sound** = a preset or patch
  - Sounds 0 to 19 are writable: **user sounds**
  - Sounds 20 to 99 are in ROM: **factory sounds**
  - Sound 98 and 99 are PCM drum kits, they don't have settings you can query
- **Group** = a multi

⚠️ Sadly, this device does not support bank select messages, so you have to deal with a **Program Change table** like in the Yamaha TX-81z. Fortunately the default table allows you to select all sounds. Things get messy if you plan to select groups.

Requests are in the form:

```
F000200801 20 tt <optional param> F7

tt = request type
<optional param> = "sound id" or "group id"

"sound id" is in the range [0-97] because 98 and 99 are drum kits, they are excluded
```

| REQUEST TYPE | DESCRIPTION              | Example                  |
| ------------ | ------------------------ | ------------------------ |
| 00           | Single sound             | `F000200801 20 00 00 F7` |
| 01           | All sounds               | `F000200801 20 01 F7`    |
| 02           | Single group             | `F000200801 20 02 00 F7` |
| 03           | All groups               | `F000200801 20 03 F7`    |
| 04           | Program change table     | `F000200801 20 04 F7`    |
| 05           | Utility data             | `F000200801 20 05 F7`    |
| 06           | Undocumented but works! | `F000200801 20 06 F7`    |
| 07           | Current group            | `F000200801 20 07 F7`    |

⚠️ The undocumented part: **Strings are encoded with nibbles**

```
04 0A 07 05 06 0D 07 00 02 00 04 02 07 02 06 01 07 03 07 03
=
4A    75    6D    70    20    42    72    61    73    73
=
J     u     m     p     ' '   B     r     a     s     s
```

If you request the sound 00 with `F000200801 20 00 00 F7`:

- The sound name is at offset `$0A`, not `$80` as stated in the doc.
- You need to read 20 bytes to get 10 characters despite what is said in the doc.

Writing into the device also involves **nibbles**:

**Parameter Change** request is in the form:

```
F000200801 00 pp xx 04 v1 v2 F7

pp = param number
	00 : sound 00 name
	01 : sound 01 name
	...
	13 : sound 19 name
	14 : sound 00 settings
	15 : sound 01 settings
	...
xx = param offset
v1 = high nibble
v2 = low nibble
value = (v1<<4 | v2)
```

For instance, to set the sound 03 name to 'Jump Brass'

```
F000200801 00 03 00 04 0A F7 => ASCII 4A => J
F000200801 00 03 01 07 05 F7 => ASCII 75 => u
F000200801 00 03 02 06 0D F7 => ASCII 6D => m
...
```

For instance, to change the envelope settings of sound 00:

```
$14 = param 20 = sound data
offsets:
00 = Attack Rate
01 = Attack Level
02 = Decay Rate
03 = Decay Level
04 = Release Rate
05 = Release Level

F000200801 00 14 01 07 06 F7 => set Attack Level to $76
F000200801 00 14 00 0D 09 F7 => set Attack Rate to $D9
```

## Guide

<book-card pdf="evolution-evs1-sysex-guide.pdf" cover="assets/evolution-evs1-sysex-guide-cover.jpg" title="Evolution EVS-1 — SysEx Format Reference.">
A 16-voice, 8-part multitimbral expander of the early 1990s, with 98 sounds, 20 groups and 1 block of global settings. This book documents its SysEx protocol and the layout of every field.
</book-card>

# E-mu

## Morpheus and UltraProteus

The 2 modules share one SysEx dialect: the same message, the same device ID, the same 278-word preset and the same
checksum. They differ on the sample ROM and on the filter count, so a Morpheus preset reaches an UltraProteus with
2 waveform indices to replace.

<book-card pdf="emu-morpheus-ultraproteus-sysex-guide.pdf" cover="assets/emu-morpheus-ultraproteus-sysex-guide-cover.jpg" title="E-mu Morpheus &amp; UltraProteus — SysEx Format Reference.">
Two rack modules of the 1990s built around the E-mu Z-plane synthesis: the Morpheus (1993) and the UltraProteus (1994). They share one SysEx dialect, documented here once, with the points where the 2 machines differ.
</book-card>

# Ensoniq

## VFX

The VFX (1989) uses a compact SysEx dialect: a 6-byte header, a type byte and a nibble encoding, with no
checksum. The same protocol moves whole programs of 530 bytes, presets of 48 bytes and the 12-track
multitimbral setup.

<book-card pdf="ensoniq-vfx-sysex-guide.pdf" cover="assets/ensoniq-vfx-sysex-guide-cover.jpg" title="Ensoniq VFX — SysEx Format Reference.">
A 61-key digital synthesizer released in 1989, with 21 voices, 109 waves, 22 effect types and a 12-track multitimbral setup. This book documents its SysEx protocol and its memory layout.
</book-card>

# M-Audio

## Venom

<book-card pdf="m-audio-venom-sysex-guide.pdf" cover="assets/m-audio-venom-sysex-guide-cover.jpg" title="M-Audio Venom — SysEx Format Reference.">
A 49-key virtual-analog synthesizer designed by Taiho Yamada and engineers from Alesis, sold under the M-Audio logo in 2011. Often considered the last Alesis synthesizer, it is documented here from its SysEx protocol: the message format, the Single and Multi blocks, the global settings and the arpeggiator patterns.
</book-card>

VENOM MIDI implementation can be found in the manual [here](https://synth.market/media/shop_items_docs/M_Audio_Venom_UG_EN.pdf).

- Note the error on page 91: in Chapter "ACK", the `0x7F` Command ID is **ACK**, not **Cancel** as stated.
- Block dumps use the 8-to-7 packing described in [Decoding Key](#decoding-key): 7 useful bytes become 8 MIDI bytes.
- Individual parameters use a 14-bit value on 2 bytes; names are raw ASCII. Neither is packed and neither carries a checksum.

**Inquiry Request** and response:

```
F0 7E 00 06 01 F7
F0 7E 7F 06 02 00 01 05 63 0E 04 41 31 31 35 34 F7
00 01 05       => M-Audio manufacturer ID
63 0E          => family 0x0E63, least significant byte first
04 41          => member 0x4104, least significant byte first
31 31 35 34    => ASCII "1154", firmware 1.15.4
7F             => device ID of the answer
```

**Requests format**:

```
F0 00 01 05 21 <id> <cmd> [<a1> <a2> <a3>] [<data>] [<ck>] F7
   00 01 05 => M-Audio manufacturer ID
          21 => device class of the Venom
      <id>   => device ID, 00 to 7F; 7F addresses every instrument
      <cmd>  => command
<a1> <a2> <a3> => address, present on the commands that carry data
     <data> => block, 14-bit value or ASCII name
       <ck> => checksum, block dumps only

Command:
 00 Request ASCII code firmware version
 01 Request Data Dump
 02 Write Data Dump
 05 Recall Patch
 06 Store Patch
 09 Restore factory defaults
 7D Cancel data transfer
 7E Transfer received unsuccessfully (NAK), used when checksums are involved
 7F Transfer received successfully (ACK), used when checksums are involved

Commands 00, 09, 7D, 7E and 7F carry no address.
```

**Memory map**:

```
<a1> is the data type or the object:
  00 Edit buffer: a2 selects the block (00 to 11), a3 = 00
  01 Single patch: a2 = bank, a3 = program
  02 Multi: a2 = bank, a3 = program
  03 Arp data: a2 = bank, a3 = program
  04 Arp pattern: a2 = bank, a3 = program
  05 Single name: a2 = bank, a3 = program
  06 Multi name: a2 = bank, a3 = program
  07 Arp name: a2 = bank, a3 = program
  08 to 14 Individual parameter: offset = a2 * 128 + a3
  15 Internal data, not documented

The 2 address bytes 01 34 encode the offset 180:
offset = a2 * 128 + a3 = 1 * 128 + 0x34 = 180 = 0xB4
```



The address column is `<a1> <a2> <a3>` in hex: the first 2 digits are the data type or object, the next 2 the block selector or bank, and the last 2 the program or the low byte of the offset.

| Address  | Section                 | Field                        |
| -------- | ----------------------- | ---------------------------- |
| `00nn00` | Edit Buffer Dump        | `nn` = block selector, `00` to `11` |
| `000000` |                         | Global Edit Dump             |
| `000100` |                         | Single Edit Dump             |
| `000200` |                         | Multi Edit Dump              |
| `000300` |                         | Multi Part 1 Edit Dump       |
| `000400` |                         | Multi Part 2 Edit Dump       |
| `000500` |                         | Multi Part 3 Edit Dump       |
| `000600` |                         | Multi Part 4 Edit Dump       |
| `000700` |                         | Effect Edit Dump             |
| `000800` |                         | Arp Header Single Edit Dump  |
| `000900` |                         | Arp Header Part 1 Edit Dump  |
| `000A00` |                         | Arp Header Part 2 Edit Dump  |
| `000B00` |                         | Arp Header Part 3 Edit Dump  |
| `000C00` |                         | Arp Header Part 4 Edit Dump  |
| `000D00` |                         | Arp Pattern Single Edit Dump |
| `000E00` |                         | Arp Pattern Part 1 Edit Dump |
| `000F00` |                         | Arp Pattern Part 2 Edit Dump |
| `001000` |                         | Arp Pattern Part 3 Edit Dump |
| `001100` |                         | Arp Pattern Part 4 Edit Dump |
| `01xxyy` | Single Patch Dump       |                              |
| `02xxyy` | Multi Patch Dump        |                              |
| `03xxyy` | Arpeg Data Dump         |                              |
| `04xxyy` | Arpeg Pattern Dump      |                              |
| `05xxyy` | Single Name String      |                              |
| `06xxyy` | Multi Name String       |                              |
| `07xxyy` | Arpeg Name String       |                              |
| `08zzzz` | Edit Global Param       | 14 bit values                |
| `09zzzz` | Edit Single Param       | 14 bit values                |
| `0Azzzz` | Edit Multi Param        | 14 bit values                |
| `0Bzzzz` | Edit Multi Part 1 Param | 14 bit values                |
| `0Czzzz` | Edit Multi Part 2 Param | 14 bit values                |
| `0Dzzzz` | Edit Multi Part 3 Param | 14 bit values                |
| `0Ezzzz` | Edit Multi Part 4 Param | 14 bit values                |
| `0Fzzzz` | Edit Effect Param       | 14 bit values                |
| `10zzzz` | Edit Arpeg Single Param | 14 bit values                |
| `11zzzz` | Edit Arpeg Part 1 Param | 14 bit values                |
| `12zzzz` | Edit Arpeg Part 2 Param | 14 bit values                |
| `13zzzz` | Edit Arpeg Part 3 Param | 14 bit values                |
| `14zzzz` | Edit Arpeg Part 4 Param | 14 bit values                |

**Firmware version** request and response:

```shell
F0 00 01 05 21 00 00 F7

F0 00 01 05 21 7F 00 76 65 6E 6F 6D 20 31 2E 31 ... F7
   00 01 05 => M-Audio manufacturer ID
          21 => device class
             7F => device ID
                00 => command: version string
                   76 65 ... => ASCII

venom 1.15.4-3904 by pmaresh on Thu Sep 29 09:53:21 2011 
*** (c) [2009] Avid Technology, Inc.  All rights reserved. 
*** Programmed by: Mark Palmer , Arp Code by Frank-Ulrich Bartscht 
*** S0-49 Velocity 00.05 by mpalmer 
***
```

Fun fact: `pmaresh` is **Peter Maresh**, a DSP programmer from Alesis now at [Apple](https://www.zoominfo.com/p/Peter-Maresh/1937666090)

**Global edit buffer** request and response:

```
F0 00 01 05 21 00 01 00 00 00 F7

response:
F0 00 01 05 21 7F 02 00 00 00 00 40 40 40 00 78 00 01 00 7F 01 7F 02 00 7F 7F 00 00 40 0B 01 7F 00 00 7B F7
                              <--- PACKED DATA -----------------------------------------------------> CK
Unpacked Data:
40 40 40 00 78 00 01 7F 01 7F 02 00 7F 7F 00 40 0B 01 7F 00 00
```

The 3 address bytes `00 00 00` select the Global block of the edit buffer: `a1` = `00`, `a2` = `00`, `a3` = `00`.

**Single PatchName** request and response:

```
F0 00 01 05 21 00 01 05 01 00 F7

Response:
F0 00 01 05 21 7F 02 05 01 00 56 65 6E 6F 6D 6F 75 73 20 20 F7

56 65 6E 6F 6D 6F 75 73 20 20 => "Venomous  "
```

A name message carries the 10 ASCII characters directly: no packing and no checksum.

**Single PatchName Param** request and response:

```
Request first character of Single Patch name:
The 2 address bytes 01 3C encode the parameter offset of PatchName[0]:
offset = a2 * 128 + a3 = 1 * 128 + 0x3C = 188 = 0xBC

F0 00 01 05 21 00 01 09 01 3C F7

Response:
F0 00 01 05 21 7F 02 09 01 3C 00 56 F7

00 56 is the 14-bit value: 0 * 128 + 0x56 = 0x56, the ASCII code of 'V'.
```



# Kurzweil

## Inquiry Messages

Most devices respond to requests using "any device id", 7F: `F0 7E 7F 06 01 F7` 

But that's not the case for K2600, where the specific device id must be used (00): `F0 7E 00 06 01 F7`

Responses do not use the same format depending on the device. Nevertheless the beginning is the same: `F0 7E 7F 06 02 07`

where **07** is the Kurzweil manufacturer ID.

### PC3

```
_________________             ___________
F0 7E 7F 06 02 07 00 40 00 40 32 2E 32 31 F7
                              2  .  2  1   
   
00 40 = PC3 Family
00 40 = PC3
```

### PC3LE

```
_________________             ___________
F0 7E 7F 06 02 07 00 40 00 0A 32 2E 31 30 F7
                               2  .  1  0 
00 40 = PC3 Family
00 0A = LE
```

### ARTIS SE

```
_________________             ___________
F0 7E 7F 06 02 07 00 40 00 17 32 2E 34 32 F7
                               2  .  4  2
00 40 = PC3 Family
00 17 = ARTIS SE
```

### K2600

This one does not use ASCII for the version.

```
_________________                ________
F0 7E 00 06 02 07 78 00 03 00 00 03 01 01 F7
    					   
78 = K2600
00 03 00 00 = ?
OS V3.11 => 03 01 01
```

## V.A.S.T Model

Kurzweil uses a **huge data model** to implement their synthesis engine **V.A.S.T** (Variable Architecture Synthesis Technology). It goes way beyond other manufacturers. Making this available via MIDI SysEx is just mind blowing but requires a lot of work. I spent a large amount of my time studying it and I was finally able to directly send K26 patches via MIDI without using any floppy or SCSI drive.

<a href="assets/kurzweil-model.svg" target="_blank" rel="noopener noreferrer">     <img src="assets/kurzweil-model.svg" style="width:100%; cursor:pointer;"> </a>

Things to know:

- This data model covers the **K2000** range of products, especially the **K2600**. I don't know much about more recent devices (PC2, PC3, ...)
- MIDI SysEx and K26 files share the same data model with "little" differences that make the whole thing a nightmare
  - On Kxx files, data are compressed as much as possible, using optional fields to free space
  - On MIDI, there are no optional fields at all. Everything MUST be properly set.
  - This is why you can't directly send a K26 file via MIDI.
- Part of the format is available in the form of **official .H files**. The old Kurzweil FTP and its HTTP mirror are closed, so the original URLs no longer work; the [Wayback Machine keeps a partial copy](https://web.archive.org/web/20210312202644/http://kurzweil.com/content/migration/downloads/pub/Kurzweil/Pro_Products/K2600/)
- Some information is still available in various PDF manuals but they are too "high level"
- Many people have tried to reverse it and many of them just gave up because this is too huge

## Guide

<book-card pdf="kurzweil-sysex-guide.pdf" cover="assets/kurzweil-sysex-guide-cover.jpg" title="Inside V.A.S.T Data model — MIDI Development Guide.">
The K2600 is a Kurzweil V.A.S.T synthesizer. Its patches use a compact PRAM format on disk and a full MIDI format on the wire; this book documents both, with the Java API built around them.
</book-card>

# Devices Library

I spent a considerable amount of my time building this, hoping it will be helpful for those like me, who are using (vintage) hardware devices.

## Main idea

The main idea of the **Devices Library** is to define what is important about a hardware device in a single YAML file.

- This file can be easily read in any programming language
- It contains the SYSEX spec of the device including the "decoding key" to convert 7 bit MIDI data to 8 bit data.
- It defines how the device selects patches and, believe me, there are a lot of ways 🤭
- It resolves the lack of information on SysEx which can be found here and there.

Optionally, it is possible to override such file in order to separate what is **dependent on your own setup** and what is not.

- For a given `Mininova.yaml` we define a `Mininova-user.yaml` to specify the MIDI ports of the device
- In this way you can install the latest library update without losing your MIDI ports

Here is a typical example: `DS-330-user.yml`

```yaml
deviceName: "DS-330"
brand: "Boss"
inputMidiDevice: "2- MIDISPORT Uno In"
outputMidiDevice: "2- MIDISPORT Uno Out"
```

In the same spirit you can add another file for the presets:

- For a given `Mininova.yaml` we define a `Mininova-presets.yaml` to add the list of thousands of device patches
- In this way we can auto-generate the preset list without touching the core specification of the device
- You can make your own list in another file like `Mininova-user-presets.yaml` 

At runtime, when the API loads the library, those 3 files will be merged together providing everything required by the application.

👉 Take a look at the file `devices-library/Template.yml` to have more insights.

## Macros

Since dealing with SysEx is very painful, we provide two Java classes to help:

- `MidiEventBuilder` is able to parse strings containing complex payloads, including ranges, strings and macros. It produces real `CustomMidiEvent` ready to be sent.
- `MidiDeviceLibrary` is the core API for the devices library. It reads the YAML from disk and sends/receives messages from/to the devices.

Both work together to let you query various MIDI devices without too much pain.

We made 2 Maven projects to demonstrate the use of the library:

- **MBT (Midi-Backup-Translator)** based on those two classes to give you an example of what you can do. It is a simple CLI.
- **MPM (Midi-Preset-Manager)** is a much more complex application with UI in JavaFX to manage the presets of all your devices

Here is a typical definition of a MIDI device in the library for the `Yamaha TG-500`:

```yaml
deviceName: "TG-500"
brand: "Yamaha"
macros:
  - "System Setup()           : 142 : F0 43 20 7A 'LM  0066SY' 0000000000000000000000000000 00 00      F7"
  - "Voice Internal 1(voice)  : 0F0 : F0 43 20 7A 'LM  0065VC' 0000000000000000000000000000 00 voice   F7"
  - "Voice Internal 2(voice)  : 0F0 : F0 43 20 7A 'LM  0065VC' 0000000000000000000000000000 03 voice   F7"
  - "Voice Edit Buffer(voice) : 0F0 : F0 43 20 7A 'LM  0065VC' 0000000000000000000000000000 7F voice   F7"
  - "Drum voice Internal 1()  : 2C5 : F0 43 20 7A 'LM  0065DR' 0000000000000000000000000000 00 3F      F7"
  - "Drum voice Internal 2()  : 2C5 : F0 43 20 7A 'LM  0065DR' 0000000000000000000000000000 03 3F      F7"
  - "Drum voice Edit Buffer() : 2C5 : F0 43 20 7A 'LM  0065DR' 0000000000000000000000000000 7F 3F      F7"
  - "Performance(perf)        : 122 : F0 43 20 7A 'LM  0065PF' 0000000000000000000000000000 00 perf    F7"
  - "Multi(channel)           : 120 : F0 43 20 7A 'LM  0065MU' 0000000000000000000000000000 00 channel F7"
  - "AllMulti()               : Multi([0-15])"
  - "AllVoiceInternal1()      : Voice Internal 1([0-62])"
  - "AllVoiceInternal2()      : Voice Internal 2([0-62])"
  - "AllVoiceEditBuffer()     : Voice Edit Buffer([0-62])"
  - "AllPerformances()        : Performance([0-63])"
  
```

👉 Take a look at the MBT manual to learn more.

## Patches

### Factory patches

The library provides everything necessary to query patches on a device:

Mode

- The device **mode** distinguishes banks. Typically "Multi mode" or "Voice mode". You have often a button for it on the front panel of the device.
- The mode has a **mode select** command which is often a SysEx.

Bank

- The **bank** contains patches and belongs to a mode. It has a **bank select** command.
- The bank has a **preset domain**. It is simply a range of numbers pointing to a patch.
- The bank has a specific query to retrieve the name of a patch

Patch

- A **patch** belongs to a bank. It has a **program change** command. It also belongs to a category.

Category

- **Categories** belong to the device but you can also have categories per mode.
- A **category** can use aliases when it is not available in the device memory. This is often the case for Yamaha. They use codes in the patch name.

How to select a preset ? The `presetFormat` is used for that.

```
NO_BANK_PRG      : Does not send bank select, sends only Program Change
BANK_MSB_PRG     : Send CC "BANK Select MSB" only, then Program Change
BANK_LSB_PRG     : Send CC "BANK Select LSB" only, then Program Change
BANK_MSB_LSB_PRG : Send CC "BANK Select MSB" then "BANK Select LSB", then Program Change
BANK_PRG_PRG     : Send 2 Program Change. This weird mode is used in the Yamaha TG-77
SYSEX            : Send a SysEx command with "program" as parameter
SYSEX_PRG        : Send a SysEx command, followed by a Program Change
```

Here is an example for the Yamaha TG-33:

```yaml
presetFormat: BANK_MSB_LSB_PRG
deviceModes:
  Multi:
    command: setMultiMode()
    banks:
      "Preset 1 Multis":
        command: $0010
        queryName: getMultiName()
        presetDomain: 64-79
  Voice:
    command: setVoiceMode()
    banks:
      "Preset 1 Voices":
        command: $0002
        queryName: getVoiceName()
        presetDomain: 0-63
      "Preset 2 Voices":
        command: $0005
        queryName: getVoiceName()
        presetDomain: 0-63
      "Internal Voices":
        command: $0000
        queryName: getVoiceName()
        presetDomain: 0-63
    categories:
      - "Piano: AP"
      - "Keyboard: KY"
      - "Brass: BR"
      - "Wind: WN"
      - "String: ST"
      - "Guitar: GT"
      - "Bass: BA"
      - "Ensemble: ME"
      - "Organ: OR"
      - "Ethnic: FI"
      - "Synth Pad: SP"
      - "Synth Lead: SL"
      - "Synth Comp: SC"
      - "Combination : CO"
      - "Choir: CH"
      - "Chromatic Percussion: TP"
      - "Drum: DR"
      - "Percussion: MI"
      - "Sound FX: SE"
      - "Sequence: SQ"
```

Because we are using `BANK_MSB_LSB_PRG`, the bank select command will use 2 bytes: 

```yaml
command: $0005 
# $00 = BANK SELECT MSB
# $05 = BANK SELECT LSB
```

### SysEx patches

The devices library support **external patches** in SysEx format.

- Each file is supposed to be a single patch
- We provide an importer to extract patches from SysEx banks in `.MID` or `.SYX`
- The SysEx is supposed to modify only the device edit buffer (see chapter [overrides](#overrides))

They must be placed in the right folder:

```
library root/brand/device name/mode name/bank name/patch1.syx
library root/brand/device name/mode name/bank name/patch2.syx
library root/brand/device name/mode name/bank name/...
library root/brand/device name.yaml
```

The name of the SysEx is very important: `prefix [spec] name.syx` and `spec` can be `[command,category]` or just `[category]`

```
000 [000000,Piano] AP Grand.syx
044 [000000,String] ST Treml.syx
258 [004000,Organ] OR Rock.syx
3F00-024 [Synth Comping] Nble.syx
```

- `prefix` is just informative and can help to sort patches
- `command` is optional and used to enforce a specific edit buffer in the device selecting a factory patch (performance, multi, voice...)
- `category` should match one of the categories defined in the YAML file.

## Mappers

Mappers is one of the best features of the library. This is a way to EXTRACT fields from a SysEx response.

Our `MidiPresetCrawler` uses this to generate the presets of a device automatically.

Unfortunately this does not work for all devices because some of them (Roland Sound Canvas) do not provide patch names in the SysEx responses.

`presetNaming` indicates whether we can use mappers or not:

```
STANDARD     : it is possible to get the patch name with SysEx
SOUND_CANVAS : Patch names are hardcoded in the Java application
YAMAHA_XG    : Patch names are hardcoded in the Java application
```

Here is an example for the Novation Summit:

```yaml
presetNaming: STANDARD
mappers:
  PatchMapper:
    fields:
      name:
        type: STRING
        offset: $0F
        size: 16
      category:
        type: CATEGORY
        offset: $1F
```

The mapper is bound to a specific macro like this:

```yaml
macros:
  - "EditBuffer()               : F0 002029 03017F 40 000000 00 00 F7"
  # bank is [1,3] , prg is in [0,127]
  - "BankPatch(bank,prg)        : F0 002029 03017F 41 010000 bank prg F7"
  - "PatchName() : EditBuffer() : PatchMapper"
```

So when we query the macro `PatchName()` the message `F0 002029 03017F 40 000000 00 00 F7` will be sent to the device and the mapper `PatchMapper` will scan the response.

- At offset `$1F` we should find a byte containing the code of a category
- At offset `$0F` we should find 16 bytes for the name of the current patch

Of course the category code must be an existing category index:

```yaml
categories:
  - None # match category code 0
  - Arp  # match category code 1
  - Bass # match category code 2
  - Bell # ...
  - Classic
  - DrumPerc
  - Keyboard
  - Synth Lead
  - Motion Synth
  - Synth Pad
  - Synth Poly
  - Sound FX
  - String
  - External Input
  - Vocoder/Tune
```

$05 is intended to be `DrumPerc`

Sometimes the patch name is in a weird format. This is the case with Alesis. They are stored in LSB-first order. Here is how to extract the name:

```yaml
      name:
        type: ALESIS_STRING
        unit: BIT
        offset: 8
        size: 10
```

By default the offset is in bytes, but here we change the unit to BIT to indicate we want to read the `ALESIS_STRING` bit per bit (in reverse order) at bit `$8`. The size remains in bytes.

In the same spirit we can extract a category code from only 6 bits:

```yaml
      category:
        type: CATEGORY
        unit: BIT
        lsbFirst: true
        offset: 81
        size: 6
```

Here we jump at bit 81 to read 6 bits in reverse order.

As you can see Mappers are very powerful but require a good understanding of the memory layout of the device.

## Overrides

This **unique feature** is very handy: the ability to **modify imported SysEx** banks in order to operate ONLY on the device **edit buffer**.

- Most SysEx are delivered as `.MID` or `.SYX` files and contain MIDI messages that modify the EEPROM of the device.
- In the 80s it was great, but in 2025, with infinite storage on our PC, this is not what we want
- What we want is to store patches on hard drive and override ONLY the Edit Buffer in device RAM.
- The Overrides do that. 

The class `PatchImporter` uses those overrides to import patch banks into the library. As an example you can take a look at `MidiPresetCrawler` to see how it is used.

### Offsets

Here an example for the Novation Mininova:

```yaml
patchOverrides:
  - name: Default
    overrides:
      - offset: $07 # Edit Buffer message
        value: 00
      - offset: $0B # BANK
        value: 00
      - offset: $0C # PRG
        value: 00
```

This override modifies 3 bytes in the payload to force the message to modify only the edit buffer. Of course this requires a deep understanding of the message structure.

### Condition

Sometimes the override is conditional because you can have multiple kinds of messages. This is the case for the Yamaha TG-500:

```yaml
condition:
      offset: $06
      value: "'LM  0065DR'" # Drum Voice Patch
```

Here we check if the payload contains `LM  0065DR` at offset `$06`. If it is the case, the override is performed.

### Mode

Sometimes you need to force a specific mode. Remember patches belong to a bank and banks belong to a device mode.

```yaml
patchOverrides:
  - name: Performances
    mode: PerformanceMode
```

This will import the SysEx file into the right folder of the library

### Command

In the same spirit as `mode`, you can force a specific command to be executed before the SysEx patch is sent (this does not happen during import, of course)

```yaml
patchOverrides:
  - name: Performances
    command: $004000
```

For the Yamaha TG-500, we use `BANK_MSB_LSB_PRG` so `$004000` means:

- Send a bank select MSB: `$00`
- Send a bank select LSB: `$40`
- Send a control change: `$00`

This command will select the first performance in order to switch the device in performance mode. If we skip this step, the edit buffer will not match the one in the SysEx (here `'LM  0065PF'`).

### Checksum

Since we modify the payload, the checksum needs to be recomputed.

```yaml
 - offset: $ED
   value: CK231 # Checksum
```

Here we know the checksum is at position $ED and we instruct to compute it with the 231 previous bytes.

### Example

Here is a complex example for the Yamaha TG-500. This device uses multiple edit buffers, so it is very complex.

- We define 3 different overrides conditioned on specific values in the payload: **Performance**, **Normal Voices** or **Drum Voices**
- When one of those overrides matches, it enforces the right Edit Buffer with a `command`
  - `$004000` selects the first performance
  - `$000000` selects the first voice
  - `$00003F` selects the first drum kit
- Finally the checksum is updated

```yaml
patchOverrides:
  - name: Performances
    mode: PerformanceMode
    command: $004000
    condition:
      offset: $06
      value: "'LM  0065PF'" # Performance Patch
    overrides:
      - offset: $1E
        value: $7F # memory type: Edit Buffer
      - offset: $1F
        value: $00 # memory number
      - offset: $120
        value: CK282 # Checksum
  
  - name: Voices
    mode: VoiceMode
    command: $000000
    condition:
      offset: $06
      value: "'LM  0065VC'" # Voice Patch
    overrides:
      - offset: $1E
        value: $7F # memory type: Edit Buffer
      - offset: $1F
        value: $00 # memory number
      - offset: $ED
        value: CK231 # Checksum
  
  - name: Drum Voices
    mode: VoiceMode
    command: $00003F
    condition:
      offset: $06
      value: "'LM  0065DR'" # Drum Voice Patch
    overrides:
      - offset: $1E
        value: $7F # memory type: Edit Buffer
      - offset: $2C3
        value: CK701 # Checksum
```

# Memory Maps

## Overview

The Devices Library is fine if you plan to do Backup and Restore queries, but when it comes to making a real synth editor, you need to understand every bit of the SysEx response. This is where you need a real memory map of the synth given a SysEx.

👉 The memory-map API is independent of the Devices Library.

👉 This API is still less mature than the Devices Library, which remains the priority.

A memory map needs:

- A parser, which is able to find which manufacturer and which model is involved
- A memory map to describe the content of the device
- A dumper, which is able to convert the device memory to readable text
- Utilities to handle checksums, packed bytes and nibbles

### File location

A memory map is a text file named after the device:

```
sysex/<Manufacturer>/<Model>/<Model>.mmap
```

It is loaded **at runtime** by `Device#loadMemoryMap()`, so editing a `.mmap` does not require a rebuild. The file is searched in `./sysex`, `../sysex` or `../../sysex`, or in the folder given by the `SYSEX_FOLDER` system property.

The syntax is defined by the ANTLR grammar `MemoryMapDsl.g4`. `MemoryMapParser` wires the lexer, the parser and `DeviceMemoryBuilder`. A syntax error fails immediately with a location:

```
DS-330.mmap:42:5 missing '}' at '<EOF>'
```

## Bytes in Java

It is very unfortunate that Java does not handle **unsigned bytes**. A `byte` is always signed so it can be negative.

- This is why we prefer to represent a byte with `int`, so the value is never negative.
- The class `SysExReader` takes care of this conversion:

```java
public int getByte() {
    return buffer.get() & 0xFF;
}
```

## Memory areas

A device memory is not contiguous: it is a set of memory areas with different base addresses. Each area is a `MemoryMap`, so a `*.mmap` file contains multiple `MemoryMap`.

Each memory area has:

- A **base address** and optionally a declared **size**
- A **format**: `BYTES` or `NIBBLES`
- A list of **fields**
- Optionally a `MONOLITH` flag

There are two kinds of `MemoryMap`:

- **Zones** are top-level areas. They have a real base address, are allocated in memory and are declared with `@`.
- **Structs** are reusable types. They have no real address, are declared with `struct` and are referenced by fields.

A **memory space** is a named group of zones. Do not confuse it with a zone: a zone is one `@...` area, a memory space is a folder for zones.

By default, all zones belong to an implicit memory space named **`Default`**. You do not declare it: the parser creates it automatically. Named memory spaces are only needed when several device memories share the same addresses (see [Memory spaces](#memory-spaces)). The dumper displays it as `[Default]` in the zone header.

## File format

A complete example (all zones are in the implicit `Default` space):

```
@Model Boss DS-330
@Packed

# A zone with an explicit size
@400000-000100 SystemParams Zone
{
    SystemParams
}

# A zone without a size: computed from its fields
@400100 PatchParams Zone
{
    PatchParams[16 block]
}

# A struct, used as a type by the zones above
struct SystemParams
{
    byte Master Tune
    byte MIDI Channel
    String Name[16]
}

# A struct with an explicit size
struct 000100 PatchParams
{
    byte Level
    byte Pan
}
```

### Directives

- `@Model <name>` names the map. It is used in the dump header. Spaces are allowed.
- `@Packed` declares that all addresses and sizes use the Roland 7-bit packed representation (see [Packed bytes](#packed-bytes)).
- `@Unpacked` declares plain values. It is the default when neither directive is present.
- `#` starts a comment which runs to the end of the line.

`@Packed` and `@Unpacked` are global: declare them before the zones and structs. `@Packed` applies to addresses, zone sizes and struct sizes. It does not apply to a two-hex-digit field size, which is always a raw byte count.

### Addresses and sizes

Addresses, sizes and struct sizes are hexadecimal. Their **width** is given by the number of hex digits:

| Digits | MIDI bytes | Maximum value |
| ------ | ---------- | ------------- |
| 2      | 1          | `0x7F`        |
| 4      | 2          | `0x3FFF`      |
| 6      | 3          | `0x1FFFFF`    |
| 8      | 4          | `0x0FFFFFFF`  |

With `@Packed`, each pair of hex digits is a 7-bit byte on the wire. The parser unpacks it:

```
@0128-0100 Two Byte Zone           # 2 MIDI bytes: address 0x00A8, size 0x0080
@00000128-00000100 Four Byte Zone  # 4 MIDI bytes: same values
```

The same value can therefore be written with different widths, and the width is what appears in the SysEx request. This is why a map copied from a manual must keep the exact number of digits used by the device.

With `@Unpacked`, the hex value is used as-is, but it must still fit in 7 bits per declared MIDI byte:

```
@Unpacked
@00A8-0080 Two Byte Zone   # address 0x00A8, size 0x0080
```

The size of a zone is optional:

```
@400100 Zone 2
{
    byte Level
}
```

It is then computed from the fields and the format. A size of `0` is rejected.

### Zones

Syntax:

```
@<address>[-<size>] [BYTES|NIBBLES] [MONOLITH] <zone name>
{
    <fields>
}
```

- The address and size follow the width rules above.
- `BYTES` and `NIBBLES` are case-sensitive and optional. A zone defaults to `BYTES`.
- `MONOLITH` is optional. It can be written before or after the format.
- The zone name may contain spaces.
- The opening `{` may be on the same line or on the next one.

A zone is a top-level `MemoryMap`: its fields start at its base address.

### Structs

Syntax:

```
struct [<size>] [BYTES|NIBBLES] <struct name>
{
    <fields>
}
```

- A struct has no real address. It is a reusable type.
- Its size is optional. When omitted, it is computed from its fields.
- A struct without a format inherits the format of its parent.
- A struct can override the parent format. This is required by composite structs such as the SE-02 `Preset`, which mixes `NIBBLES` parameters with `BYTES` name and reserved fields.
- A struct must be used at least once, otherwise the parser reports `Unused Struct`.
- Types are resolved in a second pass, so a struct or an enum can be declared after the zone that uses it.

### Enums

Enums describe the allowed values of a field:

```
enum Switch
{
    Off
    On
}
```

The values are implicit: the first value is `0`, the next `1`, and so on. A value can contain spaces. An enum field always occupies one byte. The dumper displays the value name; an out-of-range value is displayed as `???`.

## Memory spaces

A memory space is a named group of zones. It solves one specific problem: some devices expose several memories that **start at the same address**, and only the SysEx command tells which memory is being read or written. In that case the address alone is ambiguous, so the zones must be grouped and named.

⚠️ Do not create a memory space just because the device has several zones. Zones with disjoint addresses are perfectly fine in `Default`.

### The implicit Default space

If the device does not have this problem, do not create a memory space at all. Declare your zones at the top level:

```
@400000-000100 SystemParams Zone
{
    SystemParams
}
```

All these zones automatically belong to the implicit **`Default`** space. You never declare `Default` yourself: the parser creates it for you. `read-memory` and `dump-memory` then work without `-r`.

### When to declare a named memory space

Declare a named memory space only when the same addresses are reused by different memories:

```
CurrentPreset
{
    @0000-0C08 Preset Edit Buffer
    {
        PresetEditBuffer
    }
}

Global
{
    @0000-0279 Global Settings
    {
        GlobalSettings
    }
}
```

Here `CurrentPreset` and `Global` both start at `0x0000`. Without the space name, the parser could not know which memory `0x0000` refers to. The SysEx command selects the space, so `read-memory` and `dump-memory` require `-r <space>`.

- If the map only declares `Default`, `read-memory` and `dump-memory` work without `-r`.
- As soon as the map declares named spaces, `-r <space>` is mandatory: the address alone cannot tell which space is targeted.
- Zones declared outside a named space still go to `Default`, even after a named space.
- Only zones can be declared inside a memory space. Structs and enums are global and are declared outside the spaces.

The AKAI MPK-261 is the reference case: `CurrentPreset`, `Global` and `UserPresets` all start at `0x0000`; the SysEx command selects the space.

## Formats: BYTES and NIBBLES

A zone defaults to `BYTES`. A struct inherits the format of its parent unless it declares one.

`NIBBLES` means the device stores one logical byte as two nibbles, so **two raw bytes contain one 8-bit value**:

```
@0000-0020 NIBBLES Example Zone
{
    byte Level[14]
}
```

In this example:

- The declared size `0x20` is expressed in nibble bytes, so it is `0x10` logical bytes.
- `MemoryMap#getSize()` returns `0x10`, the logical size.
- `MemoryMap#getEffectiveSize()` returns `0x20`, the raw size.
- `byte Level[14]` consumes 14 logical bytes, i.e. 28 raw bytes.

A child can override the format. The SE-02 `Preset` is a good example: the zone is `BYTES`, but `PatchParameters` is `NIBBLES`, while `PatchName` and `Reserved16` stay `BYTES`:

```
struct 00010000 Preset
{
    PatchParameters Parameters  # NIBBLES, declared on the struct
    PatchName Name              # BYTES, inherited from the parent
    Reserved16 Reserved         # BYTES, inherited from the parent
}

struct NIBBLES PatchParameters
{
    byte COM_BENDRANGE
    byte COM_OCT
}

struct PatchName
{
    String Name[16]
}

struct Reserved16
{
    byte Reserved[16]
}
```

⚠️ Some fine-tuning parameters are stored as plain bytes in the middle of a NIBBLES bulk dump. This is not handled automatically: isolate them in a `BYTES` child struct.

## MONOLITH

Some devices only answer a request for the full zone, for example the Roland bulk dumps. Mark the zone `MONOLITH`:

```
@480000-001D10 NIBBLES MONOLITH Bulk Dump
{
    BulkSystemParams
    BulkCommonPatchParams
    byte reserved[14]
    BulkPatchParams[16 block]
}
```

- `dump-memory` sends one request with the exact zone size and waits for every answer frame.
- `read-memory` rounds a sub-range up to the full zone, then extracts the requested bytes from the parsed answer.
- A sub-range request sent directly to a monolithic zone is rejected by the device with a **Size Error**.
- `MONOLITH` is only valid on a zone. The parser rejects it on a struct.
- The format and `MONOLITH` can be written in any order:

```
@490000 MONOLITH NIBBLES Bulk DrumMap1 Key
{
    byte Key[128]
}
```

## Fields

The general syntax is:

```
<type> <field name> [<dimension> ...]
```

- The field name may contain spaces.
- A field is either a primitive, a `String`, an enum value or a struct reference.
- A field can be an array with one or more dimensions.
- Fields and enum values are line-based. A field name may contain spaces, so put each field on its own line; otherwise the parser can merge consecutive names.
- Addresses are computed automatically from the declaration order and the sizes.

### Primitive fields

```
byte  Master Tune    # 1 byte
short Tempo          # 2 bytes, most significant byte first
int   Frequency      # 4 bytes, most significant byte first
long  Big Value      # 8 bytes, most significant byte first
0C    Raw Data       # 12 bytes
```

`byte`, `short`, `int` and `long` are the only primitive keywords. A two-hex-digit type declares a raw field of that many bytes. Be careful: a two-digit type is always hexadecimal, so `10` means 16 bytes, not 10.

### Arrays

```
01 Tune[128 Note]           # 128 entries of 1 byte
PatchParams[16 block]       # 16 struct entries, no field name
Tone[5 Part,4 Section]      # 2 dimensions
byte Tempo[3]               # 3 bytes
```

- Dimensions are in decimal, not hexadecimal.
- A dimension name is optional: `[128]` or `[128 Note]`.
- The total number of entries is the product of the dimensions.
- A struct array can have a field name (`Preset preset[128 preset]`) or no name (`PatchParams[16 block]`).
- The total size is the number of entries multiplied by the size of one entry.

### Strings

```
String Name[16]
```

- The `String` type is case-sensitive.
- The length is in decimal, not hexadecimal.
- The dumper reads ASCII bytes.
- In a NIBBLES zone, each character uses two raw bytes.

### Enum fields

```
PedalSwitchFunction Pedal Switch 1 Function
```

The type is a previously declared `enum`. The field is one byte. The dumper displays the enum value name.

### Struct fields

```
PresetEditBuffer Global Settings
```

or, as an array:

```
UserPreset Preset[30]
```

The type is a previously declared `struct`. A struct field has no size of its own: it uses the size of the referenced struct.

## Hexadecimal

All addresses, sizes and numeric field sizes are hexadecimal. The dimensions of arrays and the lengths of strings are decimal:

```
@480000-001D10 NIBBLES Bulk Dump   # 480000 and 001D10 are hexadecimal
byte reserved[14]                  # 14 is decimal
String Information[20]             # 20 is decimal
```

## Validation

The parser checks the map before using it:

- A zone or a struct must have a name.
- A size of `0` is rejected.
- A struct must be used at least once.
- `MONOLITH` is only allowed on a zone.
- A memory space cannot be declared twice.
- A referenced struct or enum must exist.
- A field type must be a primitive, `String`, a declared enum or a declared struct.

Errors are reported with the file name and line. Syntax errors also include the column.

## Dump

The class `DeviceMemoryDumper` will reveal the memory content of a device in readable text.

- It uses the **visitor pattern**, so you can do anything you want with the memory content.
- The method `dumpMemory` uses a visitor to save the decoded values to disk.
- The method `dumpMemoryMap` writes the computed layout: format, addresses, sizes and fields.
- The CLI command `dump-memory` uses another visitor to forge SysEx requests and get the values from a real device.

Here an example for a Roland D-70:

```
-------------------------------------
Roland D-70 Memory dump
-------------------------------------
[Default] Internal Memory Core 0x000000 (packed: 0x000000, 3 bytes) 0x0000A8 (packed: 0x000128, 3 bytes) BYTES
-------------------------------------
0x000000 (packed: 0x000000, 3 bytes)=40              Internal Memory Core/SystemSetup/Master Tune
0x000001 (packed: 0x000001, 3 bytes)=10              Internal Memory Core/SystemSetup/Control Channel
0x000002 (packed: 0x000002, 3 bytes)=10              Internal Memory Core/SystemSetup/Unit Number
0x000003 (packed: 0x000003, 3 bytes)=00 Off          Internal Memory Core/SystemSetup/Rx SysEx
0x000004 (packed: 0x000004, 3 bytes)=00 Hold         Internal Memory Core/SystemSetup/Hold Pedal Function
0x000005 (packed: 0x000005, 3 bytes)=00 MODULATION   Internal Memory Core/SystemSetup/Switch Pedal Function
0x000006 (packed: 0x000006, 3 bytes)=01 On           Internal Memory Core/SystemSetup/Midi Out Link Mode
0x000007 (packed: 0x000007, 3 bytes)=01 On           Internal Memory Core/SystemSetup/Local Mode
0x000008 (packed: 0x000008, 3 bytes)="Ch 1      "    Internal Memory Core/[0]/MidiChannel/Name
0x000012 (packed: 0x000012, 3 bytes)="Ch 2      "    Internal Memory Core/[1]/MidiChannel/Name
...
```

The dump displays:

- the memory space and the zone header
- the addresses in **normal** and **packed** format, with their MIDI width
- the content, or the enum value name (`On`, `Off`, `Hold`, `MODULATION`...)
- the full path of the field

`dumpMemoryMap` is useful to check the computed addresses and sizes without a device:

```
-------------------------------------
Roland D-70
-------------------------------------
Internal Memory Core
Format        : BYTES
Start Address : 0x000000 (packed: 0x000000, 3 bytes)
End   Address : 0x0000A7 (packed: 0x000127, 3 bytes)
Size          : 0x0000A8 (packed: 0x000128, 3 bytes) in bytes
Effective Size: 0x0000A8 (packed: 0x000128, 3 bytes) in BYTES
Computed Size : 0x0000A8 (packed: 0x000128, 3 bytes)
    SystemSetup 0x000008 (packed: 0x000008, 3 bytes) at 0x000000 (packed: 0x000000, 3 bytes)
```

The CLI writes these files automatically:

- `parse` writes `target/memorymap.txt` and the file given with `-o`.
- `dump-memory` writes `target/map.dat` and `target/mem.dat`.

## Reading a real device

The CLI loads the `.mmap` at runtime from `sysex/<Manufacturer>/<Model>/<Model>.mmap`, so editing a map does not require a rebuild. The main commands are:

```bash
# Read the raw bytes at a packed address (2 to 4 MIDI bytes)
java -jar midi-workshop/target/midi-workshop-1.0.0-SNAPSHOT.jar read-memory -m "DS-330" -i "MIDISPORT Uno In" -o "MIDISPORT Uno Out" -a "40007F" -s 1

# Dump every zone (or only the listed ones) to a SysEx file
java -jar midi-workshop/target/midi-workshop-1.0.0-SNAPSHOT.jar dump-memory -m "DS-330" -i "MIDISPORT Uno In" -o "MIDISPORT Uno Out" -f target/DS-330.syx

# Replay the capture through the memory map
java -DFORCE_DEVICE=DS-330 -jar midi-workshop/target/midi-workshop-1.0.0-SNAPSHOT.jar parse -i target/DS-330.syx -o target/DS-330.dump.txt
```

- `read-memory -m <model> [-r <space>] -i <in> -o <out> -a <packedAddr> -s <bytes>` reads raw bytes at a packed address.
- `dump-memory -m <model> [-r <space>] [-z <zone,zone>] -i <in> -o <out> -f <file.syx>` requests every zone (or only the listed ones) and saves the raw SysEx frames.
- Addresses are the MIDI **packed** form (each byte ≤ `0x7F`), exactly as written in the `.mmap` zones: `-a 40007F` is a 3-byte packed address.
- A named memory space requires `-r <space>` on `read-memory` and `dump-memory`; the implicit `Default` space does not.

## SysEx parser

As an example, we provide a SysEx parser in the CLI with the command "parse".

### FORCE_DEVICE

- Because Roland use the same model ID for many Sound Canvas, you have to use `-DFORCE_DEVICE` to specify the right model.
- If the device is not a Sound Canvas, you don't need this setting.

### parse

This command is able to parse a SysEx file and dump the corresponding device memory.

```
java -jar midi-workshop/target/midi-workshop-1.0.0-SNAPSHOT.jar parse -i "sysex/Roland/D-70/D-70 reset.syx" -o "target/D-70 reset.dump.txt"
```

For complex files (Roland dumps), you need a corresponding map for the device otherwise an error will be thrown.

If the SysEx is a standard inquiry message you should get this:

```
Identity Response for KORG (device id: 0): 11 01 01 00 03 00 01 00
```

If it is a Sound Canvas (the **Boss DS-330** is a Sound Canvas), you need to do that:

```
java -DFORCE_DEVICE=DS-330 -jar midi-workshop/target/midi-workshop-1.0.0-SNAPSHOT.jar parse -i "sysex/Roland/DS-330/Boss-DS-330-All.syx" -o "target/DS-330.dump.txt"
```
