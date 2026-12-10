#import "../common/settings.typ": *
#import "lib.typ": *

#part("The voice")

#chapter("Overview", l: "chap-voice")

A voice travels in 3 forms: 2 blocks fill the edit buffer, and the third holds the stored image.

- *VCED*: the editable voice, 93 bytes, shared with the DX21, the DX27 and the DX100; 1 byte per
  parameter.
- *ACED*: the voice parameters outside the VCED format, 23 bytes, specific to the TX-81z.
- *VMEM*: the stored voice, 128 bytes, packed as bit fields; 1 bulk carries the 32 voices of the
  voice memory.

The instrument keeps 2 edit buffers for the editable voice:

- A VCED block received alone initialises the ACED buffer with its default values.
- An ACED block received alone leaves the VCED buffer as it is.

Editing works on the pair: a backup reads VCED and ACED in turn, and a restore writes them in the
same order. VMEM, the stored form, travels by its own bulk.
