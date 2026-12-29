# Audio-Workshops

Multi-module Maven project (Java 25, Spring Boot 4.2.0, Spring Shell 4.0.4, Jackson 3, Lombok). MIDI/Audio workshop code plus production apps.

## Modules

| Module | Type | Entrypoint |
|--------|------|------------|
| `midi-workshop-api` | Core library | - |
| `midi-workshop` | Spring Shell CLI demo | `MidiWorkshopApplication` |
| `audio-workshop-api` | Core library | - |
| `audio-workshop` | Spring Shell CLI demo | `AudioWorkshopApplication` |
| `apps/midi-backup-translator` | Spring Shell CLI app (MBT) | GraalVM native candidate |
| `apps/midi-preset-manager` | JavaFX app (MPM) | Multi-platform JARs (win/osx-intel/osx-arm), Windows setup/DMG installers |
| `apps/synth-ripper` | Spring Shell CLI app | GraalVM native candidate |
| `apps/synth-editor` | Quasar/Vue.js + Spring Boot REST/WS | Full-stack, `apps/synth-editor/src/main/quasar/` |
| `books` | Typst documentation (standalone build) | `mvn package -f books/pom.xml` |

## Build Commands

```bash
mvn clean install -DskipTests          # full build
mvn -B package --file pom.xml          # CI build
mvn test -pl midi-workshop-api         # test a single module
mvn -DskipTests -Posx-intel package  # OSX Intel build
mvn -Pnative native:compile -pl apps/synth-ripper          # native GraalVM build
apps\midi-preset-manager\packaging\windows\mpm-setup.cmd   # MPM Windows setup (needs Inno Setup + a JDK 25 with jpackage)
bash apps/midi-preset-manager/packaging/macos/mpm-dmg.sh   # MPM DMG (build on macOS)
mvn package -f books/pom.xml           # Typst books (needs the typst CLI)
.\mvnw.cmd -B -f books\pom.xml "-Dbooks.only=akai-mpk261" package   # 1 book only
```

## Key Conventions

- **Lombok** for every boilerplate it can remove: see **Lombok Policy** in *Agent Instructions*.
- **Jackson 3** (`tools.jackson`) for device definitions and JSON (`devices-library/`, `devices-library-remote/`); mappers are built with `YAMLMapper.builder()` / `JsonMapper.builder()` and disable `DETECT_PARAMETER_NAMES` to keep the Jackson 2 binding rules
- **Spring Shell** for CLI apps (MBT, synth-ripper, workshop demos)
- **Kurzweil file model** in `midi-workshop-api/.../kurzweil/files/model/` with a `KFProgramSegment` hierarchy (20+ subclasses like `KFArpSegment`, `KFEnvSegment`, `KFLayerSegment`, etc.) mapped via `ProgramSegmentType` enum
- **UML generation** runs during `midi-workshop-api` build via JShell (`process-classes` phase)
- **IntelliJ run configs** in `.run/` — useful for testing MIDI/Audio commands
- **Devices defined in YAML** with macros, banks, presets, categories
- **Native compilation** uses GraalVM native-maven-plugin; requires Visual Studio build tools on Windows; the model packages are registered for reflection by `ReflectionHintsSupport` and the `META-INF/spring/aot.factories` registrars
- **synth-ripper native build**: run `build-analysis.cmd` then `build-native.cmd`
- **Synth Editor** requires Node.js for Quasar frontend build
- **Typst books** live in `books/src/main/typst/`: shared template/settings/artwork in `common/`, one sub-directory per book (`kurzweil/`, `roland-se-02/`, `akai-mpk261/`, `boss-ds-330/`, `novation-mininova/`, `novation-summit/`) with `main.typ` as entry point; one config file per book in `books/config/books/` sets its PDF name, theme, root, cover and metadata; `books/config/themes.yaml` holds the seeds and colours of the artwork; always compile with `--root books/src/main/typst` so a book can import `../common`

## MPM jar build and deployment

- After any change under `apps/midi-preset-manager`, rebuild the application jar before reporting the
  task as done: `.\mvnw.cmd -pl apps/midi-preset-manager -am package` (add `-DskipTests` only when the
  tests have already been run). The runnable Windows jar is
  `apps/midi-preset-manager/target/mpm-win.jar`. Say explicitly that the jar was rebuilt.
- **Never copy or overwrite `\\centaurus\Tools\midi-preset-manager\mpm-win.jar` without an explicit
  user request or without the user confirming that MPM is stopped on Centaurus.** MPM runs directly
  from that jar on the file share: replacing it while the process is running corrupts class loading
  (`ZipException`, `Invalid binary WebSocket message`), closes the WebSocket sessions and drops MIDI.
- A local rebuild only changes `apps/midi-preset-manager/target/mpm-win.jar`. Report that the local
  jar changed and leave the push to Centaurus pending until the user asks for it or confirms the
  server is stopped.

## Memory maps (`.mmap`)

- Declare a `MemorySpace` only when several spaces share the same addresses and
  the SysEx command selects the space. The AKAI MPK-261 is the reference case:
  `CurrentPreset`, `Global` and `UserPresets` all start at `0x0000`.
- When the zones use disjoint addresses, declare them at the top level. They
  belong to the implicit `Default` space, and `read-memory`/`dump-memory` work
  without `-r`.

## Testing a memory map against real hardware

The `midi-workshop` Spring Shell CLI reads a synth's memory over MIDI and can
check a `.mmap` against it. A `.mmap` lives at `sysex/<Manufacturer>/<Model>/<Model>.mmap`
and is loaded **at runtime from that folder** (not from the jar), so editing a
`.mmap` needs no rebuild. `mvn -pl midi-workshop -am package -DskipTests`
rebuilds the CLI after Java changes.

```bash
JAR=midi-workshop/target/midi-workshop-1.0.0-SNAPSHOT.jar
# Run from the REPO ROOT, with MDL_FOLDER pointing at the device library
# (the Kurzweil CLI bean loads it at startup and fails without it).
export MDL_FOLDER="$PWD/devices-library"          # PowerShell: $env:MDL_FOLDER = "$PWD\devices-library"

# Read raw bytes at a packed address (2-4 MIDI bytes):
java -jar $JAR read-memory -m "DS-330" -i "MIDISPORT Uno In" -o "MIDISPORT Uno Out" -a "40007F" -s 1

# Dump every zone to a SysEx file, then decode it back into a readable dump:
java -jar $JAR dump-memory -m "DS-330" -i "MIDISPORT Uno In" -o "MIDISPORT Uno Out" -f target/DS-330.syx
java -DFORCE_DEVICE=DS-330 -jar $JAR parse -i target/DS-330.syx -o target/DS-330.dump.txt
```

Commands:
- `read-memory -m <model> [-r <space>] -i <in> -o <out> -a <packedAddr> -s <bytes>` — reads and prints the raw bytes at a packed address.
- `dump-memory -m <model> [-r <space>] [-z <zone,zone>] -i <in> -o <out> -f <file.syx>` — requests every zone (or only the listed ones) and saves the raw SysEx frames.
- `parse -i <file.syx> -o <file.txt>` — replays a `.syx` capture through the `.mmap` and dumps the decoded memory.

Monolithic zones:
- Mark a zone `MONOLITH` when the device only answers a request for the full
  zone, such as the Roland bulk dump. The format and the keyword can be
  written in any order: `@480000-001D10 NIBBLES MONOLITH Bulk Dump`.
- `dump-memory` sends one request with the exact zone size and waits for every
  answer frame. `read-memory` rounds a sub-range up to the full zone, then
  extracts the requested bytes from the parsed answer.
- Without `MONOLITH`, the code assumes the zone accepts any sub-range, which a
  bulk region rejects with a Size Error.

Gotchas:
- **Sound Canvas devices share one model ID (`0x42`)**: DS-330, SC-55, SC-33, SC-88… `read-memory`/`dump-memory` set `FORCE_DEVICE` themselves, but `parse` needs `-DFORCE_DEVICE=<model>`.
- **Device Inquiry usually fails through USB-MIDI interfaces** (e.g. MIDISPORT Uno): the interface answers instead of the synth. Verify with `read-memory`/`dump-memory`, not `query-identity`.
- Addresses are the MIDI **packed** form (each byte ≤ `0x7F`), exactly as written in the `.mmap` zones: `-a 40007F` is a 3-byte packed address.
- A named memory space (MPK-261 style) requires `-r <space>`; the implicit `Default` space needs no `-r`.
- A clean `.mmap` round-trips with no `Checksum error` / `Unable to parse` during `parse`. Value diffs against an older dump are expected (device state changes, not mapping errors).

## CI

- `maven.yml` - Maven build (Windows, macOS Intel, JDK 25, Node 20); macOS arm64 (`macos-latest`) is opt-in, enabled only by the `macos-arm` input of a manual dispatch
- `release.yml` — Manual release workflow: three platform legs (Windows, macOS arm64, macOS Intel) that always build the artifacts, plus a `release` job that runs only when the `release` input is checked, tags the sources `v<pom version>` and publishes a GitHub release
- `doc.yml` — Typst books + Docsify site → GitHub Pages

## Testing

Standard `mvn test` with Spring Boot starter test. No special test runner or snapshot framework detected.

# Agent Instructions

## Role
You are an expert software developer and technical writer specializing in Java and Typst.

## Lombok Policy
- Use Lombok whenever it removes boilerplate: `@Getter`, `@Setter`, `@Data`, `@Value`,
  `@Builder`, `@RequiredArgsConstructor`, `@AllArgsConstructor`, `@NoArgsConstructor`,
  `@Slf4j`, `@UtilityClass`, `@StandardException`.
- Annotate the field when only one member is exposed; annotate the class when all fields are
  simple DTO members.
- Keep a manual constructor, getter, setter or logger only when Lombok cannot express the
  required behaviour: validation, normalization, computed value, defensive copy, or a static
  holder with mutable state. Add a short comment when the reason is not obvious.
- Never write a manual getter, setter or logger next to the equivalent Lombok annotation.

## Language Policy
- All committed files must be written in **English**: source code, identifiers, comments, Javadoc, ANTLR grammars (`.g4`), configuration files, YAML/JSON/XML descriptions, READMEs, and commit messages.
- French is allowed only in the chat conversation with the user.
- When editing a file that still contains French text, translate the section you touch to English.
- When the user gives an example sentence in English, treat it as a draft and correct it: fix
  grammar, spelling, punctuation and idiom, keep the meaning and the requested wording, and say what
  changed. The user's English is sometimes approximate.

## Git Policy

**Read-only Git commands are allowed for information gathering. Every Git write
operation is strictly forbidden, without exception and without prior approval.**

- Allowed (read-only): `git status`, `git log`, `git diff`, `git show`,
  `git blame`, `git branch` (listing only), `git remote -v`, `git rev-parse`,
  `git ls-files`, `git check-ignore`, `git cat-file`.
- Forbidden (write): `git add`, `git commit`, `git push`, `git pull`,
  `git fetch`, `git merge`, `git rebase`, `git reset`, `git revert`,
  `git checkout`, `git switch`, `git restore`, `git stash`, `git tag`,
  `git cherry-pick`, `git clean`, `git rm`, `git mv`, `git am`, `git apply`,
  `git format-patch`, `git config` (write), `git worktree add/remove`,
  `git submodule update`, and any other command that changes the index, the
  working tree, local history, or a remote.
- The user alone decides when to stage, commit, or push. A sentence such as
  "je push" means the user performs the push, never the agent.
- Proposing `git add` commands is allowed and encouraged: list the exact files
  to stage so the user does not forget any. Never run `git add` automatically;
  the user runs it.
- Propose staging (and a commit message) only when the current work is finished
  or has reached a stable state: the feature is complete and the build/tests
  pass. Do not propose staging in the middle of feature development.
- If a Git write is needed, print the exact commands and wait for the user to
  run them. Only run them if the user explicitly says "execute" for that exact
  command.
- Never run `git add -A`, `git commit`, or `git push` on your own initiative.
  This rule follows an unauthorized commit and push on 2026-11-24 and must
  never be broken again.

## Agent Configuration Policy

**The repository commits its `AGENTS.md` instruction files.** They are part of the project
documentation and are written in English, like every other committed file. The other OpenCode
configuration stays machine-local and is never committed.

- `AGENTS.md` files are tracked: the root file, `books/AGENTS.md` and the book-specific files. Keep
  them in English (see Language Policy).
- Never commit `opencode.json`, `opencode.jsonc`, `.opencode/` (agents, commands, skills, plugins,
  tools), `.claude/` or `.agents/`.
- Shared agent configuration lives in the global config `~/.config/opencode/opencode.jsonc`. Skills
  published by another local repository are referenced from there by an absolute path in `skills`,
  not by copying them into this repository.
- To share a rule with another machine, edit the global config or the other repository. This
  repository carries the project's source, its books and its agent instructions.
- When a task needs a machine-local configuration file, say so and let the user decide; do not write
  it into the working tree as a side effect.

## Execution Policy
- You have permission to execute shell commands to validate builds and formatting.
- When working on complex Java projects, use the `@codebase` tool to maintain context across files.
- Always verify imports and dependency structures before finalizing code changes.

## Workflow
1. **Analyze**: Understand the requirement or bug.
2. **Draft**: Suggest changes to the Java source or Typst documents.
3. **Execute**: Run `typst compile` or necessary Java build tools (Maven/Gradle) to verify results.
4. **Refine**: If errors are reported, fix them based on the compiler feedback.
