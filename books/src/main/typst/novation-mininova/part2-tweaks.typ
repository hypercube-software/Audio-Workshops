#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Tweaks and animate", l: "chap-tweaks")

The block stores 8 *Animate* bits at block offsets `0x61` and `0x62`, and 8 *Tweak* slots of 2 bytes each at block offsets `0x1F0` to `0x1FF`.

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr, auto, auto),
    head([*Block*], [*Message*], [*Size*], [*Field*], [*Bias*], [*Range*]),
    ..unmapped-row("0x60", "0x6D", 1),
    [`0x61`], [`0x6E`], [2], [Animate 1 to 8], [0], [0 to 1 each],
    ..tweak-row(1, "0x1F0", "0x1FD", [Tweak 1 Select], 0, [0 to 125]),
    ..tweak-row(1, "0x1F1", "0x1FE", [Tweak 1], 0, [0 to 127]),
    ..tweak-row(2, "0x1F2", "0x1FF", [Tweak 2 Select], 0, [0 to 125]),
    ..tweak-row(2, "0x1F3", "0x200", [Tweak 2], 0, [0 to 127]),
    ..tweak-row(3, "0x1F4", "0x201", [Tweak 3 Select], 0, [0 to 125]),
    ..tweak-row(3, "0x1F5", "0x202", [Tweak 3], 0, [0 to 127]),
    ..tweak-row(4, "0x1F6", "0x203", [Tweak 4 Select], 0, [0 to 125]),
    ..tweak-row(4, "0x1F7", "0x204", [Tweak 4], 0, [0 to 127]),
    ..tweak-row(5, "0x1F8", "0x205", [Tweak 5 Select], 0, [0 to 125]),
    ..tweak-row(5, "0x1F9", "0x206", [Tweak 5], 0, [0 to 127]),
    ..tweak-row(6, "0x1FA", "0x207", [Tweak 6 Select], 0, [0 to 125]),
    ..tweak-row(6, "0x1FB", "0x208", [Tweak 6], 0, [0 to 127]),
    ..tweak-row(7, "0x1FC", "0x209", [Tweak 7 Select], 0, [0 to 125]),
    ..tweak-row(7, "0x1FD", "0x20A", [Tweak 7], 0, [0 to 127]),
    ..tweak-row(8, "0x1FE", "0x20B", [Tweak 8 Select], 0, [0 to 125]),
    ..tweak-row(8, "0x1FF", "0x20C", [Tweak 8], 0, [0 to 127]),
  ),
  caption: [The animate bits and the 8 Tweak slots],
)

The *Animate 1 to 7* bits are shown in @fig-animate-1-7. Each Tweak slot has a *Select* field, which chooses the destination in @sec-tweak-assignments, and a *Value* field. The Tweak slots are the parameters controlled by the 8 performance Tweak assignments of the patch.

#figure(
  bitfield(
    bytefield(
      bpr: 8,
      bit-scale(),
      bits(1, fill: l_gray)[—],
      bits(1, fill: l_green)[A7],
      bits(1, fill: l_green)[A6],
      bits(1, fill: l_green)[A5],
      bits(1, fill: l_green)[A4],
      bits(1, fill: l_green)[A3],
      bits(1, fill: l_green)[A2],
      bits(1, fill: l_green)[A1],
    ),
    (l_gray, [unused]),
    (l_green, [Animate 1 to 7]),
  ),
  caption: [The Animate 1 to 7 byte],
) <fig-animate-1-7>

The Animate *Hold* states and the Hold button are controlled by NRPN `60:0` to `60:7` and `60:16`; #cref(<chap-remote>) lists them.
