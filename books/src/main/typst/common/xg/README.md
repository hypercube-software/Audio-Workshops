# Shared XG chapters

Reusable Typst chapters for Yamaha books that document an XG implementation.

| File | Content |
|------|---------|
| `lib.typ` | Shared table, figure, bytefield and cross-reference helpers |
| `xg-core.typ` | Early XG subset: frames, commands, System, System Information, Effect 1, base Multi Part, base Drum Setup, channel messages |
| `xg-v132.typ` | Additions of XG Specifications V1.32 (optional blocks, effects) |
| `xg-v200.typ` | Additions of XG Specifications v2.00 (Bank Select areas, CBC, expanded effects) |

A book includes the version files that match the instrument it documents, after its own
`#part("XG")` heading:

```typ
#part("XG")
#include "../common/xg/xg-core.typ"
// Include only when the instrument implements them:
// #include "../common/xg/xg-v132.typ"
// #include "../common/xg/xg-v200.typ"
```

The chapters use labels prefixed with `chap-xg-` so they do not collide with the book chapters.
`xg-core.typ` is self-contained: it never references a book-specific label or helper.
The Yamaha CS1x book includes `xg-core.typ` only; the later version files stay out of its PDF.
