# Shared XG chapters

Reusable Typst chapters for Yamaha books that document an XG implementation.

| File | Content |
|------|---------|
| `lib.typ` | Shared table, figure, bytefield and cross-reference helpers |
| `xg-core.typ` | `xg-core(profile)` shared chapters: frames, commands, System, System Information, Effect 1, base Multi Part, base Drum Setup, channel messages |
| `profile-cs1x.typ` | XG data of the CS1x for `xg-core(profile)` |
| `profile-cs2x.typ` | XG data of the CS2x for `xg-core(profile)` |
| `xg-v132.typ` | Additions of XG Specifications V1.32 (optional blocks, effects) |
| `xg-v200.typ` | Additions of XG Specifications v2.00 (Bank Select areas, CBC, expanded effects) |

A book imports the profile of its instrument and calls `xg-core(profile)` after its own
`#part("XG")` heading:

```typ
#import "../common/xg/xg-core.typ": xg-core
#import "../common/xg/profile-cs2x.typ": xg-profile-cs2x

#part("XG")
#xg-core(xg-profile-cs2x)
```

The CS1x includes `xg-core` with `profile-cs1x.typ`; the CS2x includes `xg-core` with
`profile-cs2x.typ` and documents its own Multi Part and Drum Setup extension blocks in its local
chapter. Neither book includes the XG V1.32 or v2.00 version files.
The chapters use labels prefixed with `chap-xg-` so they do not collide with the book chapters.
