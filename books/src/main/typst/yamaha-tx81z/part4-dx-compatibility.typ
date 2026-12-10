#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("DX compatibility", l: "chap-dx-compatibility")

The TX-81z and the DX21, the DX27 and the DX100 share the same 4-operator synthesis. The voices
travel between the instruments through the VCED format. The native VMEM format and the ACED
parameters belong to the TX-81z.

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Format*], [*DX21 / DX27 / DX100*], [*TX-81z*]),
    [VCED, 93 bytes], [Yes], [Yes],
    [ACED, 23 bytes], [No], [Yes],
    [VMEM, 128 bytes per voice], [No], [Yes, native format],
    [PCED and PMEM], [No], [Yes],
  ),
  caption: [The shared and specific formats],
)

== What ACED adds

ACED carries the parameters outside VCED:

- The fixed frequency and its range (`FIX`, `FIXRG`);
- The fine ratio (`FIN`);
- The operator waveform (`OSW`), 8 waveforms instead of a sine;
- The EG shift (`SHFT`);
- The reverb rate (`REV`);
- The foot controller sensitivity (pitch and amplitude).

A TX-81z that receives a VCED block alone initialises its ACED buffer with the default values.

== Exchanging a patch

- *From a DX to the TX-81z*: send the VCED bulk, with format `03`. The TX-81z accepts it and
  initialises ACED. Send no ACED.
- *From the TX-81z to a DX*: send the VCED alone. The ACED parameters are lost; a voice with a
  non-sine waveform, a fixed frequency or an EG shift sounds different on the DX.
- The VMEM, PCED and PMEM memory blocks belong to the TX-81z: a DX ignores them.

== The documented differences

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Point*], [*DX21 / DX27 / DX100*], [*TX-81z*]),
    [Coarse ratio `CRS`], [Identical], [Identical],
    [Fine ratio `FIN`], [Absent], [Extra precision],
    [Fixed frequency], [Absent], [`FIX` and `FIXRG`],
    [Operator waveform], [Sine only], [8 waveforms],
    [Release rate `RR`], [0 allowed], [1 minimum; a received 0 becomes 1],
    [EG shift], [Absent], [Present],
    [Breath control pitch bias], [0–99], [−50 to +50, a different curve],
  ),
  caption: [The differences between the 2 families],
)

The parameters outside the DX set, the pitch envelope and the chorus among them, are set to 0 or
off during a transfer.

== The practical rule

To exchange a voice with a DX21, a DX27 or a DX100, use the VCED format only. The VMEM format is the
TX-81z native format, and ACED is its extension. The program change table only selects the target
memory; the format decides the compatibility.
