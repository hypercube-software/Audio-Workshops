#import "../common/settings.typ": *
#import "lib.typ": *

#chapter("Voice model", l: "chap-voice")

The voice model is 83 bytes long and repeats 6 times in a program, at offsets `0`, `83`, `166`, `249`, `332` and
`415`. Its first 42 bytes describe the 3 envelopes, then come the pitch, the 2 filters, the output, the LFO, the
waveform and the modulation mixer.

#figure(
  ptable(
    columns: (auto, 1fr),
    head([*Offset*], [*Parameter*]),
    [`0`], [Env1 Initial Level],
    [`1`], [Env1 Attack Time],
    [`2`], [Env1 Peak Level],
    [`3`], [Env1 Decay Time 1],
    [`4`], [Env1 Breakpoint 1],
    [`5`], [Env1 Decay Time 2],
    [`6`], [Env1 Breakpoint 2],
    [`7`], [Env1 Decay Time 3],
    [`8`], [Env1 Sustain Level],
    [`9`], [Env1 Release Time],
    [`10`], [Env1 Level Velocity Sensitivity],
    [`11`], [Env1 Attack Time Velocity Sensitivity],
    [`12`], [Env1 Keyboard Tracking],
    [`13`], [Env1 Mode (high nibble) and Velocity Curve (low nibble)],
    [`14`], [Env2 Initial Level],
    [`15`], [Env2 Attack Time],
    [`16`], [Env2 Peak Level],
    [`17`], [Env2 Decay Time 1],
    [`18`], [Env2 Breakpoint 1],
    [`19`], [Env2 Decay Time 2],
    [`20`], [Env2 Breakpoint 2],
    [`21`], [Env2 Decay Time 3],
    [`22`], [Env2 Sustain Level],
    [`23`], [Env2 Release Time],
    [`24`], [Env2 Level Velocity Sensitivity],
    [`25`], [Env2 Attack Time Velocity Sensitivity],
    [`26`], [Env2 Keyboard Tracking],
    [`27`], [Env2 Mode (high nibble) and Velocity Curve (low nibble)],
    [`28`], [Env3 Initial Level],
    [`29`], [Env3 Attack Time],
    [`30`], [Env3 Peak Level],
    [`31`], [Env3 Decay Time 1],
    [`32`], [Env3 Breakpoint 1],
    [`33`], [Env3 Decay Time 2],
    [`34`], [Env3 Breakpoint 2],
    [`35`], [Env3 Decay Time 3],
    [`36`], [Env3 Sustain Level],
    [`37`], [Env3 Release Time],
    [`38`], [Env3 Level Velocity Sensitivity],
    [`39`], [Env3 Attack Time Velocity Sensitivity],
    [`40`], [Env3 Keyboard Tracking],
    [`41`], [Env3 Mode (high nibble) and Velocity Curve (low nibble)],
    [`42`], [Pitch Root Key],
    [`43`], [Pitch Fine Tune],
    [`44`], [Pitch Table],
    [`45`], [Pitch Env1 Modulation Amount],
    [`46`], [Pitch LFO Modulation Amount],
    [`47`], [Pitch Glide (high nibble) and Pitch Modulation Source (low nibble)],
    [`48`], [Pitch Modulation Amount],
    [`49`], [Filter 1 Cutoff],
    [`50`], [Filter 1 Keyboard Modulation Amount],
    [`51`], [Filter 1 Env2 Modulation Amount],
    [`52`], [Filter Mode (high nibble) and Filter 1 Modulation Source (low nibble)],
    [`53`], [Filter 1 Modulation Amount],
    [`54`], [Filter 2 Cutoff],
    [`55`], [Filter 2 Keyboard Modulation Amount],
    [`56`], [Filter 2 Env2 Modulation Amount],
    [`57`], [Filter 2 Modulation Source],
    [`58`], [Filter 2 Modulation Amount],
    [`59`], [Volume Fade Shape],
    [`60`], [Volume Fade Key Zone Low],
    [`61`], [Volume Fade Key Zone High],
    [`62`], [Volume and Pre-Gain Switch, most significant byte],
    [`63`], [Pan Mod Source (high nibble) and Volume Mod Source (low nibble)],
    [`64`], [Volume Modulation Amount],
    [`65`], [Pan],
    [`66`], [Pan Modulation Amount],
    [`67`], [Voice Priority (high nibble) and Output Routing (low nibble)],
    [`68`], [LFO Waveshape (high nibble) and LFO Mod Source (low nibble)],
    [`69`], [LFO Depth],
    [`70`], [LFO Restart Mode (high nibble) and LFO Speed Mod Source (low nibble)],
    [`71`], [LFO Speed Modulation Amount],
    [`72`], [LFO Speed],
    [`73`], [LFO Delay Time],
    [`74`], [Waveform],
    [`75`], [Wave Class (high nibble) and Wave Mod Source (low nibble)],
    [`76`], [Wave Mod Amount],
    [`77`], [Wave Start Index],
    [`78`], [Noise Source Rate],
    [`79`], [Waveform Delay Time],
    [`80`], [Mixer Curve (high nibble) and Mixer Mod Source 1 (low nibble)],
    [`81`], [Mixer Scaler (high nibble) and Mixer Mod Source 2 (low nibble)],
    [`82`], [Velocity Threshold],
  ),
  caption: [The 83 bytes of a voice],
) <tab-voice>

A row that names 2 fields holds them in 1 byte: the first field occupies the high nibble and the second the low
nibble. A negative value is written in two's complement on 8 bits.

== The 3 envelopes

An envelope occupies 13 bytes: 5 levels, 4 decay times and the settings of the last 3 bytes. Env1 starts at
offset `0`, Env2 at offset `14` and Env3 at offset `28`. The order is the same in the 3 blocks.

The levels are the initial level, the peak level, the 2 breakpoints and the sustain level. The times are the
attack, the 3 decays and the release. The last 3 bytes carry the level velocity sensitivity, the attack time
velocity sensitivity and the keyboard tracking. The mode and the velocity curve share offset `13`, `27` or `41`.

The *mode* selects `NORMAL`, `FINISH` or `REPEAT`, and the *velocity curve* selects 1 of the first 10 tracking
curves. The 16 curves of the keyboard tracking are listed in #cref(<chap-values>).

== The 2 filters

Filter 1 is always low-pass, with 2 or 3 poles. Filter 2 is low-pass or high-pass, with 1 or 2 poles. Each
filter has a cutoff, a keyboard modulation amount, an Env2 modulation amount, a modulation source and a
modulation amount.

The type of filter 1 and the modulation source of filter 1 share offset `52`. The type of filter 2 and the
modulation source of filter 2 keep separate offsets, `54` and `57`, because filter 2 addresses its own source
byte.

== The pitch

The pitch block sets the root key, the fine tune, the pitch table, the Env1 and LFO modulation amounts, the
glide and the pitch modulation.

Offset `47` holds the glide mode in the high nibble and the pitch modulation source in the low nibble. The
amount of that modulation is at offset `48`.

== The output

The output block carries the volume fade shape, the key zone of the fade, the volume and pre-gain switch, the
volume modulation, the pan and the pan modulation.

Offset `63` holds the pan modulation source in the high nibble and the volume modulation source in the low
nibble. Offset `67` holds the voice priority in the high nibble and the output routing in the low nibble.

== The LFO

The LFO has 1 rate, 1 depth, 1 delay and 2 modulation sources. Offset `68` holds the waveshape in the high
nibble and the depth modulation source in the low nibble. Offset `70` holds the restart mode in the high nibble
and the speed modulation source in the low nibble.

The 7 waveshapes and the restart switch are listed in #cref(<chap-values>).

== The waveform

The waveform block selects the waveform, its class, its modulation, its start index, its delay and the rate of the noise
source. Offset `75` holds the waveform class in the high nibble and the waveform modulation source in the low nibble.

The waveform number selects 1 of the 109 waveforms of #cref(<chap-waveforms>). The class selects the page that an editor
uses to write the waveform parameters, as #cref(<chap-parameters>) explains.

== The mixer

The modulation mixer combines 2 modulation sources with a curve and a scaler. Offset `80` holds the curve in the
high nibble and source 1 in the low nibble; offset `81` holds the scaler in the high nibble and source 2 in the
low nibble.

The output of the mixer is the modulation source `MIXER` of #cref(<tab-mod-sources>). Offset `82` carries the
velocity threshold of the voice.
