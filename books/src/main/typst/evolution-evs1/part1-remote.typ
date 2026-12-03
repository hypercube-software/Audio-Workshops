#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Remote buttons and errors", l: "chap-remote")

The 2 last command types complete the protocol: a host presses a front panel button, and the instrument reports a
refused block.

== Remote Buttons

#figure(
  frame(
    bytefield(
      bpr: 64,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 08],
      bytes(1, fill: l_gray)[01],
      bytes(1, fill: l_blue)[3n],
      bytes(1, fill: l_green)[bb],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [type 3 and device ID]),
    (l_green, [button code]),
  ),
  caption: [A Remote Buttons frame],
)

Each frame presses 1 button once, and the instrument answers nothing. The code `08` steps up by 1, so the frame
`F0 00 20 08 01 30 08 F7` moves the selection 1 step forward.

#kfigure(
    ptable(
        columns: (auto, auto),
        head([*`bb`*], [*Button*]),
        [`00`], [Reset],
        [`01`], [Bank/Util],
        [`02`], [Cursor left],
        [`03`], [Cursor right],
        [`04`], [+100],
        [`05`], [-100],
        [`06`], [+10],
        [`07`], [-10],
        [`08`], [+1],
        [`09`], [-1],
        [`0A`], [Enter],
    ),
    caption: [The button codes],
)

== Error

#figure(
  frame(
    bytefield(
      bpr: 64,
      bitheader(
        marker: false,
        angle: 0deg,
        numbers: none,
        0, [00], 8, [01], 16, [02], 24, [03], 32, [04], 40, [05], 48, [06], 56, [07],
      ),
      bytes(1, fill: l_gray)[F0],
      bytes(3, fill: l_gray)[00 20 08],
      bytes(1, fill: l_gray)[01],
      bytes(1, fill: l_blue)[4n],
      bytes(1, fill: l_green)[ee],
      bytes(1, fill: l_gray)[F7],
    ),
    (l_blue, [type 4 and device ID]),
    (l_green, [error code]),
  ),
  caption: [An Error frame],
)

#kfigure(
    ptable(
        columns: (auto, auto, 1fr),
        head([*`ee`*], [*Error*], [*Trigger*]),
        [`00`], [Memory Protect On], [A sound dump received by the instrument is refused],
        [`01`], [Checksum Mismatch], [The checksum of a received dump does not match its data],
    ),
    caption: [The error codes],
)

The code `00` accompanies the refusal of a sound dump, as #cref(<chap-bulk-dump>) describes. The code `01` belongs to
the checksum check; a dump with a wrong checksum is dropped without an Error frame. The instrument sends no Error frame
for any other cause: a frame with a wrong device ID, an out-of-range parameter number or an out-of-range bulk
index is discarded in silence.
