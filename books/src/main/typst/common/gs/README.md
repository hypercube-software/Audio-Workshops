# Shared GS chapters

Reusable Typst chapters for books that document a Roland GS implementation.

| File | Content |
|------|---------|
| `lib.typ` | Shared table, figure, bytefield and cross-reference helpers |
| `gs-core.typ` | `gs-core(profile)` shared GS v1 (SC-55) subset used by the CS1x and CS2x in GS mode: GS Reset, 16 parts, SC-55 drum sets |
| `profile-cs1x.typ` | GS data of the CS1x for `gs-core(profile)` |
| `profile-cs2x.typ` | GS data of the CS2x for `gs-core(profile)` |
| `gs-v1.typ` | Complete GS v1 (SC-55) baseline: RQ1/DT1, channel messages, Patch Common, Reverb, Chorus, part parameters, control matrix, drum setup, Information, legacy bulk and drum sets |
| `gs-sc88.typ` | Additions of the SC-88 (`[88]`) |
| `gs-sc88pro.typ` | Additions of the SC-88Pro (`[Pro]`) |

A book imports the profile of its instrument and calls `gs-core(profile)` after its
`#part("GS mode")` heading:

```typ
#import "../common/gs/gs-core.typ": gs-core
#import "../common/gs/profile-cs2x.typ": gs-profile-cs2x

#part("GS mode")
#gs-core(gs-profile-cs2x)
```

The CS1x uses `profile-cs1x.typ` and the CS2x uses `profile-cs2x.typ`; both include `gs-core.typ`
only, with no GS v1 parameter block, no `[88]` and no `[Pro]` feature. Its labels are prefixed
with `chap-gs-`.
