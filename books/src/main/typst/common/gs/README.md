# Shared GS chapters

Reusable Typst chapters for books that document a Roland GS implementation.

| File | Content |
|------|---------|
| `lib.typ` | Shared table, figure, bytefield and cross-reference helpers |
| `gs-core.typ` | GS v1 (SC-55) subset implemented by the CS1x in GS mode: GS Reset, 579 normal voices, 10 drum sets |
| `gs-v1.typ` | Complete GS v1 (SC-55) baseline: RQ1/DT1, channel messages, Patch Common, Reverb, Chorus, part parameters, control matrix, drum setup, Information, legacy bulk and drum sets |
| `gs-sc88.typ` | Additions of the SC-88 (`[88]`) |
| `gs-sc88pro.typ` | Additions of the SC-88Pro (`[Pro]`) |

A book includes the files that match the instrument it documents, after its
`#part("GS mode")` heading:

```typ
#part("GS mode")
#include "../common/gs/gs-core.typ"
// Full GS v1 instrument:
// #include "../common/gs/gs-v1.typ"
// #include "../common/gs/gs-sc88.typ"
// #include "../common/gs/gs-sc88pro.typ"
```

The Yamaha CS1x book includes `gs-core.typ` only: it documents the GS v1
(SC-55) subset of its GS mode, with no GS v1 parameter block, no `[88]` and
no `[Pro]` feature. Its labels are prefixed with `chap-gs-`.
