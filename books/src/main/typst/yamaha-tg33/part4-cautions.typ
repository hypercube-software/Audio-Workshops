#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Cautions", l: "chap-cautions")

The points below lose a value, a block or a transfer. Each one follows from a rule established in the
previous chapters.

== Sizes and sequence

- *1 size per block*: a voice takes 587 bytes in the message, a multi 208 and the system 9.
- *#ident("LM  0012VC") in 4-voice blocks*: the 64 voices travel as 16 blocks of 2348 data bytes, with at least 100 ms
  between 2 blocks.
- *First block of #ident("LM  0012VC")*: the identifier belongs to the first sub-block only. The 15 following
  sub-blocks carry their data alone.
- *1 `F7` at the end*: a `BULKDMP` #ident("LM  0012VC") closes once, after the 16th sub-block's checksum.
- *Device number of the answer*: a `QBULKDMP` is answered under the device number stored in the
  system block, whatever the number of the request.

== Reception

- *`EXCLUSIVE ON/OFF`*: a `WPARAM` reaches the instrument only when the parameter is on, at
  `B1 B2` = `01 7B` with the value `04`. A `SWITCH` and the `BULKDMP` reception are still applied
  when it is off.
- *Busy states*: data sent during vector recording, comparison, card load or save, and bulk
  transmission is ignored.
- *Value range*: the receiver stores the value it receives and applies no bound check. An
  out-of-range value is written to the parameter and interpreted by the engine.

== Parameters that reload a group

- *Wave type*: the write also loads the element data of the selected wave. A sequence sends the wave
  first, then the frequency, the LFO and the envelope.
- *EG type*: the write also loads the rates and levels of the selected envelope. A sequence sends the
  type first, then the envelope values.
- *Envelope maximum*: the 2 high bits of the `EG D1R` byte derive from the 4 levels. A raw bulk write
  recomputes them; a code that contradicts the levels can silence the voice.

== Values and limits

- *Delay `80`*: the delay switch is a 14-bit value, sent as `V1 = 1` and `V2 = 0`. A write of the
  byte `80` alone leaves the parameter at `00`.
- *Vector step 50*: the last step of LEVEL and of DETUNE accepts a bulk write only; a parameter change
  at its address leaves the voice unchanged.
- *Hidden FM fields*: the algorithm, the operator waveforms, the frequencies, the 2 detunes, the
  scalings and the LFO switches live in the bulk image. A parameter change has no address for them.
- *`M` and `C` detune*: the detune byte carries `DT1` on 4 bits and `DT2` on 3 bits. `DT2` reaches
  the value 7, and the factory voices use values from 4 to 7.

== Compatibility

- *SY22 multi*: the 1504-byte multi block of a `BULKDMP` #ident("PK  2203VM") is read with the frame and
  ignored. The multis of the TG-33 come from its own #ident("LM  0012ME") and #ident("LM  0012MU") dumps.
- *Last vector step*: the #ident("PK  2203AE") conversion sets the last step of LEVEL and DETUNE to `End`, while the
  #ident("PK  2203VM") conversion copies the stream. A voice that depends on its step 50 takes a different final
  position from the 2 paths.
- *Vector mode*: the mode of group `08` leaves the `SY` block unchanged. A system dump restores the
  system settings and leaves the vector mode as it is.
- *Effects of an SY22 voice*: an SY22 voice carries its own effect settings, which differ from those
  of the TG-33. The converted voice takes the effect of the destination.
