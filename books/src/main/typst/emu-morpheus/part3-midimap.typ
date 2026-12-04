#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Midimaps", l: "chap-midimap")

A *midimap* is the multitimbral setup of the unit: 16 channels, each with its preset, its bank, its level and its
controllers, plus 2 effects. The unit keeps 16 midimaps, and the current one is selected in the Master menu or by
the global parameter 320.

A midimap is 360 words, 730 bytes: the 8-byte header, 720 bytes of words, the checksum and `F7`. The `QMIDIMAP` request asks for one, `MIDIMAP` carries it.

== The word offsets

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Word*], [*Words*], [*Content*]),
    [`0`], [`12`], [Midimap name, 12 ASCII characters],
    [`12`], [`320`], [16 channels of 20 words],
    [`332`], [`1`], [Program map: `-1` None, `0` to `3`],
    [`333`], [`1`], [FX A type],
    [`334`], [`10`], [FX A parameters],
    [`344`], [`1`], [FX B type],
    [`345`], [`10`], [FX B parameters],
    [`355`], [`1`], [FX A amount],
    [`356`], [`1`], [FX B amount],
    [`357`], [`1`], [B to A amount, `101` = B only],
    [`358`], [`1`], [FX A bus],
    [`359`], [`1`], [FX B bus],
  ),
  caption: [The 360 words of a midimap],
) <tab-midimap>

== The 20 words of a channel

#kfigure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Offset*], [*Field*], [*Role*]),
    [`+0`], [Program], [Preset number of the channel],
    [`+1`], [Bank], [Default bank of the channel],
    [`+2`], [Volume], [Channel volume],
    [`+3`], [Pan], [Channel pan],
    [`+4`], [Mix Bus], [Main, Sub1, FX A or FX B],
    [`+5`], [Enable], [Channel on or off],
    [`+6`], [ProgChg Enable], [Accept program changes on the channel],
    [`+7`], [BankChg Enable], [Accept bank select on the channel],
    [`+8`], [VolCtl], [Accept controller 7],
    [`+9`], [PanCtl], [Accept controller 10],
    [`+10`], [Pitch Wheel], [Accept the pitch wheel],
    [`+11`], [Mono Pressure], [Accept channel pressure],
    [`+12`], [Poly Pressure], [Accept polyphonic pressure],
    [`+13`], [Control A], [Controller number of Control A],
    [`+14`], [Control B], [Controller number of Control B],
    [`+15`], [Control C], [Controller number of Control C],
    [`+16`], [Control D], [Controller number of Control D],
    [`+17`], [Footswitch 1], [Controller number of footswitch 1],
    [`+18`], [Footswitch 2], [Controller number of footswitch 2],
    [`+19`], [Footswitch 3], [Controller number of footswitch 3],
  ),
  caption: [The 20 words of a midimap channel],
) <tab-midimap-channel>

The channel block is what makes a midimap more than a patch list: it decides which MIDI messages each channel
accepts, and it can route a channel to an effect bus that differs from the bus of its preset.

== The 2 effects

A midimap carries *FX A* and *FX B*. A preset carries no effect; its *Mix Bus* word, at offset 18, sends the preset
to Main, Sub1, FX A or FX B. The effect itself is defined here, once for the whole midimap.

- *FX A type* and *FX B type* select the algorithm. The unit reports 24 A types and 8 B types.
- *A parameters* and *B parameters* are 10 words each, with a meaning that depends on the type.
- *FX A amount* and *FX B amount* set the depth of each effect.
- *B to A amount* sets the balance between them; the value `101` routes B only.
- *FX A bus* and *FX B bus* select the output of each effect.

The type IDs are the same on the 2 machines. The 16 factory midimaps of the Morpheus and the UltraProteus use the
same algorithms at the same IDs, which is why a converted preset keeps its effect: it names a bus, and the bus
plays the algorithm of the receiving unit.

== The factory midimaps

The 16 factory midimaps are common to the 2 machines: 15 of the 16 are word-for-word identical, names included.
They are *Warm Room*, *Echo*, *Delay*, *FuzzVerb*, *StereoFlange*, *Phaser*, *ChorusDelay*, *ChorusEcho*,
*SmallRoom1*, *SmallRoom2*, *Hall 1*, *Hall 2*, *Hall 3*, *Chamber1*, *Chamber2* and *Dry*. The 16th differs on 2
words: the program of channel 1 and the tenth parameter of FX A.

A host that lists the 16 midimaps of the 2 units therefore finds almost the same content, and a midimap moved
from one machine to the other needs no translation. The effect *types* are shared; the effect *names* are not part
of the preset, and the `QELIST` and `ELIST` commands report them on request.
