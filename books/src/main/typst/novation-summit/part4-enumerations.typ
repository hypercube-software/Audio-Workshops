#import "../common/settings.typ": *
#import "lib.typ": *

#part("Reference and examples")

#chapter("Enumerations", l: "chap-enumerations")

This chapter gathers the value tables that the patch fields and the controllers share. A chapter that describes a
parameter refers to these tables instead of repeating them.

== Arpeggiator and clock sync rates <sec-arp-sync>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Display*], [*Cycle*]),
    [`00`], [0], [8 beats], [1 cycle per 2 bars],
    [`01`], [1], [6 beats], [1 cycle per 6 beats (2 cycles per 3 bars)],
    [`02`], [2], [5 + 1/3], [3 cycles per 4 bars],
    [`03`], [3], [4 beats], [1 cycle per 1 bar],
    [`04`], [4], [3 beats], [1 cycle per 3 beats (4 cycles per 3 bars)],
    [`05`], [5], [2 + 2/3], [3 cycles per 2 bars],
    [`06`], [6], [2nd], [2 cycles per 1 bar],
    [`07`], [7], [4th dotted], [2 cycles per 3 beats (8 cycles per 3 bars)],
    [`08`], [8], [1 + 1/3], [3 cycles per 1 bar],
    [`09`], [9], [4th], [4 cycles per 1 bar],
    [`0A`], [10], [8th dotted], [4 cycles per 3 beats (16 cycles per 3 bars)],
    [`0B`], [11], [4th triplet], [6 cycles per 1 bar],
    [`0C`], [12], [8th], [8 cycles per 1 bar],
    [`0D`], [13], [16th dotted], [8 cycles per 3 beats (32 cycles per 3 bars)],
    [`0E`], [14], [8th triplet], [12 cycles per 1 bar],
    [`0F`], [15], [16th], [16 cycles per 1 bar],
    [`10`], [16], [16th triplet], [24 cycles per 1 bar],
    [`11`], [17], [32nd], [32 cycles per 1 bar],
    [`12`], [18], [32nd triplet], [48 cycles per 1 bar],
  ),
  caption: [The arpeggiator and clock sync rates],
)

== LFO sync rates <sec-lfo-sync>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Display*], [*Cycle*]),
    [`00`], [0], [64 beats], [1 cycle per 16 bars],
    [`01`], [1], [48 beats], [1 cycle per 12 bars],
    [`02`], [2], [42 beats], [2 cycles per 21 bars],
    [`03`], [3], [36 beats], [1 cycle per 9 bars],
    [`04`], [4], [32 beats], [1 cycle per 8 bars],
    [`05`], [5], [30 beats], [2 cycles per 15 bars],
    [`06`], [6], [28 beats], [1 cycle per 7 bars],
    [`07`], [7], [24 beats], [1 cycle per 6 bars],
    [`08`], [8], [21 + 1/3], [3 cycles per 16 bars],
    [`09`], [9], [20 beats], [1 cycle per 5 bars],
    [`0A`], [10], [18 + 2/3], [3 cycles per 14 bars],
    [`0B`], [11], [18 beats], [1 cycle per 18 beats (2 cycles per 9 bars)],
    [`0C`], [12], [16 beats], [1 cycle per 4 bars],
    [`0D`], [13], [13 + 1/3], [3 cycles per 4 bars],
    [`0E`], [14], [12 beats], [1 cycle per 12 beats (1 cycle per 3 bars)],
    [`0F`], [15], [10 + 2/3], [3 cycles per 8 bars],
    [`10`], [16], [8 beats], [1 cycle per 2 bars],
    [`11`], [17], [6 beats], [1 cycle per 6 beats (2 cycles per 3 bars)],
    [`12`], [18], [5 + 1/3], [3 cycles per 4 bars],
    [`13`], [19], [4 beats], [1 cycle per 1 bar],
    [`14`], [20], [3 beats], [1 cycle per 3 beats (4 cycles per 3 bars)],
    [`15`], [21], [2 + 2/3], [3 cycles per 2 bars],
    [`16`], [22], [2nd], [2 cycles per 1 bar],
    [`17`], [23], [4th dotted], [2 cycles per 3 beats (8 cycles per 3 bars)],
    [`18`], [24], [1 + 1/3], [3 cycles per 1 bar],
    [`19`], [25], [4th], [4 cycles per 1 bar],
    [`1A`], [26], [8th dotted], [4 cycles per 3 beats (16 cycles per 3 bars)],
    [`1B`], [27], [4th triplet], [6 cycles per 1 bar],
    [`1C`], [28], [8th], [8 cycles per 1 bar],
    [`1D`], [29], [16th dotted], [8 cycles per 3 beats (32 cycles per 3 bars)],
    [`1E`], [30], [8th triplet], [12 cycles per 1 bar],
    [`1F`], [31], [16th], [16 cycles per 1 bar],
    [`20`], [32], [16th triplet], [24 cycles per 1 bar],
    [`21`], [33], [32nd], [32 cycles per 1 bar],
    [`22`], [34], [32nd triplet], [48 cycles per 1 bar],
  ),
  caption: [The LFO sync rates],
)

== Delay sync rates <sec-delay-sync>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Display*], [*Cycle*]),
    [`00`], [0], [4 beats], [1 cycle per 1 bar],
    [`01`], [1], [3 beats], [1 cycle per 3 beats (4 cycles per 3 bars)],
    [`02`], [2], [2 + 2/3], [3 cycles per 2 bars],
    [`03`], [3], [2nd], [2 cycles per 1 bar],
    [`04`], [4], [4th dotted], [2 cycles per 3 beats (8 cycles per 3 bars)],
    [`05`], [5], [1 + 1/3], [3 cycles per 1 bar],
    [`06`], [6], [4th], [4 cycles per 1 bar],
    [`07`], [7], [8th dotted], [4 cycles per 3 beats (16 cycles per 3 bars)],
    [`08`], [8], [4th triplet], [6 cycles per 1 bar],
    [`09`], [9], [8th], [8 cycles per 1 bar],
    [`0A`], [10], [16th dotted], [8 cycles per 3 beats (32 cycles per 3 bars)],
    [`0B`], [11], [8th triplet], [12 cycles per 1 bar],
    [`0C`], [12], [16th], [16 cycles per 1 bar],
    [`0D`], [13], [16th triplet], [24 cycles per 1 bar],
    [`0E`], [14], [32nd], [32 cycles per 1 bar],
    [`0F`], [15], [32nd triplet], [48 cycles per 1 bar],
  ),
  caption: [The delay sync rates],
)

== Mod matrix sources <sec-mod-sources>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Display*], [*Source*]),
    [`00`], [0], [Direct], [The depth field itself],
    [`01`], [1], [ModWheel], [The modulation wheel],
    [`02`], [2], [AftTouch], [Keyboard aftertouch],
    [`03`], [3], [ExprPED1], [The expression pedal on input 1],
    [`04`], [4], [BrthPED2], [The expression pedal on input 2],
    [`05`], [5], [Velocity], [Keyboard velocity],
    [`06`], [6], [Keyboard], [The position of the key on the keyboard],
    [`07`], [7], [Lfo1+], [LFO 1, positive only],
    [`08`], [8], [Lfo1+/-], [LFO 1, positive and negative],
    [`09`], [9], [Lfo2+], [LFO 2, positive only],
    [`0A`], [10], [Lfo2+/-], [LFO 2, positive and negative],
    [`0B`], [11], [AmpEnv], [The amp envelope],
    [`0C`], [12], [ModEnv1], [Mod envelope 1],
    [`0D`], [13], [ModEnv2], [Mod envelope 2],
    [`0E`], [14], [Animate1], [Animate button 1],
    [`0F`], [15], [Animate2], [Animate button 2],
    [`10`], [16], [CV +/-], [The CV input, positive and negative],
    [`11`], [17], [Lfo3 +], [LFO 3, positive only],
    [`12`], [18], [Lfo3 +/-], [LFO 3, positive and negative],
    [`13`], [19], [Lfo4 +], [LFO 4, positive only],
    [`14`], [20], [Lfo4 +/-], [LFO 4, positive and negative],
    [`15`], [21], [BndWhl+], [The pitch bend wheel, increases the parameter],
    [`16`], [22], [BndWhl-], [The pitch bend wheel, decreases the parameter],
    [`17`], [23], [Noise], [The noise source],
  ),
  caption: [The mod matrix sources],
)

== FX mod matrix sources <sec-fx-mod-sources>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Display*], [*Source*]),
    [`00`], [0], [Direct], [The depth field itself],
    [`01`], [1], [ModWheel], [The modulation wheel],
    [`02`], [2], [AftTouch], [Keyboard aftertouch],
    [`03`], [3], [ExprPED1], [The expression pedal on input 1],
    [`04`], [4], [BrthPED2], [The expression pedal on input 2],
    [`05`], [5], [Velocity], [Keyboard velocity],
    [`06`], [6], [Keyboard], [The position of the key on the keyboard],
    [`07`], [7], [Animate1], [Animate button 1],
    [`08`], [8], [Animate2], [Animate button 2],
    [`09`], [9], [CV +/-], [The CV input, positive and negative],
    [`0A`], [10], [Lfo3 +], [LFO 3, positive only],
    [`0B`], [11], [Lfo3 +/-], [LFO 3, positive and negative],
    [`0C`], [12], [Lfo4 +], [LFO 4, positive only],
    [`0D`], [13], [Lfo4 +/-], [LFO 4, positive and negative],
    [`0E`], [14], [BndWhl+], [The pitch bend wheel, increases the parameter],
    [`0F`], [15], [BndWhl-], [The pitch bend wheel, decreases the parameter],
    [`10`], [16], [Noise], [The noise source],
  ),
  caption: [The FX mod matrix sources],
)

== Mod matrix destinations <sec-mod-destinations>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Display*], [*Destination*]),
    [`00`], [0], [O123Ptch], [The frequency of the 3 oscillators],
    [`01`], [1], [Osc1Ptch], [Oscillator 1 frequency],
    [`02`], [2], [Osc2Ptch], [Oscillator 2 frequency],
    [`03`], [3], [Osc3Ptch], [Oscillator 3 frequency],
    [`04`], [4], [Osc1VSnc], [Oscillator 1 VSync level],
    [`05`], [5], [Osc2VSnc], [Oscillator 2 VSync level],
    [`06`], [6], [Osc3VSnc], [Oscillator 3 VSync level],
    [`07`], [7], [Osc1Shpe], [Oscillator 1 shape amount],
    [`08`], [8], [Osc2Shpe], [Oscillator 2 shape amount],
    [`09`], [9], [Osc3Shpe], [Oscillator 3 shape amount],
    [`0A`], [10], [Osc1 Lev], [Oscillator 1 level],
    [`0B`], [11], [Osc2 Lev], [Oscillator 2 level],
    [`0C`], [12], [Osc3 Lev], [Oscillator 3 level],
    [`0D`], [13], [NoiseLev], [Noise level],
    [`0E`], [14], [Ring Lev], [Ring modulator level],
    [`0F`], [15], [VcaLevel], [The overall synth output level],
    [`10`], [16], [Filt Drv], [Pre-filter overdrive],
    [`11`], [17], [FiltDist], [Post-filter distortion],
    [`12`], [18], [FiltFreq], [Filter cutoff, or centre frequency in band-pass],
    [`13`], [19], [Filt Res], [Filter resonance],
    [`14`], [20], [Lfo1Rate], [LFO 1 frequency],
    [`15`], [21], [Lfo2Rate], [LFO 2 frequency],
    [`16`], [22], [AmpEnv A], [Amp envelope attack],
    [`17`], [23], [AmpEnv D], [Amp envelope decay],
    [`18`], [24], [AmpEnv R], [Amp envelope release],
    [`19`], [25], [ModEnv1A], [Mod envelope 1 attack],
    [`1A`], [26], [ModEnv1D], [Mod envelope 1 decay],
    [`1B`], [27], [ModEnv1R], [Mod envelope 1 release],
    [`1C`], [28], [ModEnv2A], [Mod envelope 2 attack],
    [`1D`], [29], [ModEnv2D], [Mod envelope 2 decay],
    [`1E`], [30], [ModEnv2R], [Mod envelope 2 release],
    [`1F`], [31], [FM O1>O2], [FM depth from oscillator 1 to oscillator 2],
    [`20`], [32], [FM O2>O3], [FM depth from oscillator 2 to oscillator 3],
    [`21`], [33], [FM O3>O1], [FM depth from oscillator 3 to oscillator 1],
    [`22`], [34], [FM Ns>O1], [Noise modulation of oscillator 1],
    [`23`], [35], [O3>FiltF], [Oscillator 3 modulation of the filter frequency],
    [`24`], [36], [Ns>FiltF], [Noise modulation of the filter frequency],
    [`25`], [37], [FfreqSep], [The frequency difference of the dual filter],
    [`26`], [38], [Pan Posn], [Pan position],
    [`27`], [39], [O123 Shpe], [The shape of the 3 oscillators],
    [`28`], [40], [AEnv Del], [Amp envelope delay],
    [`29`], [41], [AEnv Hld], [Amp envelope hold],
    [`2A`], [42], [AEnv Sus], [Amp envelope sustain],
    [`2B`], [43], [MEnv1Del], [Mod envelope 1 delay],
    [`2C`], [44], [MEnv1Hld], [Mod envelope 1 hold],
    [`2D`], [45], [MEnv1Sus], [Mod envelope 1 sustain],
    [`2E`], [46], [MEnv2Del], [Mod envelope 2 delay],
    [`2F`], [47], [MEnv2Hld], [Mod envelope 2 hold],
    [`30`], [48], [MEnv2Sus], [Mod envelope 2 sustain],
  ),
  caption: [The mod matrix destinations],
)

== FX mod matrix destinations <sec-fx-mod-destinations>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Display*], [*Destination*]),
    [`00`], [0], [Dist Lev], [Distortion level],
    [`01`], [1], [Chor Lev], [Chorus level],
    [`02`], [2], [Chor Rate], [Chorus rate],
    [`03`], [3], [Chor Dep], [Chorus depth],
    [`04`], [4], [Chor FB], [Chorus feedback],
    [`05`], [5], [Del Lev], [Delay level],
    [`06`], [6], [Del Time], [Delay time],
    [`07`], [7], [Del FB], [Delay feedback],
    [`08`], [8], [Rev Lev], [Reverb level],
    [`09`], [9], [Rev Time], [Reverb time],
    [`0A`], [10], [RevLDamp], [Reverb low damping],
    [`0B`], [11], [RevHDamp], [Reverb high damping],
    [`0C`], [12], [Rev Size], [Reverb size],
    [`0D`], [13], [RevLPass], [Reverb low-pass],
    [`0E`], [14], [RevHPass], [Reverb high-pass],
    [`0F`], [15], [Del Slew], [Delay slew],
    [`10`], [16], [DelLDamp], [Delay low-frequency damping],
    [`11`], [17], [DelHDamp], [Delay high-frequency damping],
    [`12`], [18], [DelWidth], [Delay width],
    [`13`], [19], [DelRatio], [Delay ratio],
    [`14`], [20], [Lfo3Rate], [LFO 3 rate],
    [`15`], [21], [Lfo4Rate], [LFO 4 rate],
    [`16`], [22], [NoiseLPF], [Noise low-pass],
    [`17`], [23], [NoiseHPF], [Noise high-pass],
  ),
  caption: [The FX mod matrix destinations],
)

== Delay LR ratio <sec-delay-ratio>

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Code*], [*Dec*], [*Display*]),
    [`00`], [0], [1/1],
    [`01`], [1], [4/3],
    [`02`], [2], [3/4],
    [`03`], [3], [3/2],
    [`04`], [4], [2/3],
    [`05`], [5], [2/1],
    [`06`], [6], [1/2],
    [`07`], [7], [3/1],
    [`08`], [8], [1/3],
    [`09`], [9], [4/1],
    [`0A`], [10], [1/4],
  ),
  caption: [The delay LR ratios],
)

The `1/1` ratio places the echoes in the centre. The other ratios alternate the echoes between the left and the right
output at a simple ratio of the delay time; `1/2` and `2/1` give the classic ping-pong effect.

== FX global routing <sec-fx-routing>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Display*], [*Order*]),
    [`00`], [0], [Parallel], [The 3 effects run in parallel],
    [`01`], [1], [D->R->C], [Delay, then reverb, then chorus],
    [`02`], [2], [D->C->R], [Delay, then chorus, then reverb],
    [`03`], [3], [R->D->C], [Reverb, then delay, then chorus],
    [`04`], [4], [R->C->D], [Reverb, then chorus, then delay],
    [`05`], [5], [C->D->R], [Chorus, then delay, then reverb],
    [`06`], [6], [C->R->D], [Chorus, then reverb, then delay],
  ),
  caption: [The FX global routing],
)

== Dual filter shape <sec-filter-shape-dual>

#figure(
  ptable(
    columns: (auto, auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Display*], [*Shape*]),
    [`00`], [0], [LP > HP], [Low-pass into high-pass],
    [`01`], [1], [LP > BP], [Low-pass into band-pass],
    [`02`], [2], [HP > BP], [High-pass into band-pass],
    [`03`], [3], [LP + HP], [Low-pass and high-pass in parallel],
    [`04`], [4], [LP + BP], [Low-pass and band-pass in parallel],
    [`05`], [5], [HP + BP], [High-pass and band-pass in parallel],
    [`06`], [6], [LP + LP], [Two low-pass filters in parallel],
  ),
  caption: [The dual filter shapes],
)

The field range is `00` to `08`; the table lists the 7 shapes established so far. The values `07` and `08` extend the
range.

== Patch categories <sec-categories>

#figure(
  ptable(
    columns: (auto, auto, auto),
    head([*Code*], [*Dec*], [*Category*]),
    [`00`], [0], [None],
    [`01`], [1], [Arp],
    [`02`], [2], [Bass],
    [`03`], [3], [Bell],
    [`04`], [4], [Classic],
    [`05`], [5], [DrumPerc],
    [`06`], [6], [Keyboard],
    [`07`], [7], [Lead],
    [`08`], [8], [Motion],
    [`09`], [9], [Pad],
    [`0A`], [10], [Poly],
    [`0B`], [11], [SFX],
    [`0C`], [12], [String],
    [`0D`], [13], [User 1],
    [`0E`], [14], [User 2],
  ),
  caption: [The patch categories],
)

== Menu knobs <sec-menu-knobs>

#figure(
  ptable(
    columns: (auto, auto, 1fr),
    head([*Code*], [*Dec*], [*Page*]),
    [`00`], [0], [Single],
    [`01`], [1], [Multi],
    [`02`], [2], [Osc],
    [`03`], [3], [Env],
    [`04`], [4], [LFO],
    [`05`], [5], [Arp/Clock],
    [`06`], [6], [Mod],
    [`07`], [7], [Voice/Filter],
    [`08`], [8], [FX],
    [`09`], [9], [FX/Mod],
    [`0A`], [10], [Settings],
  ),
  caption: [The menu selected by NRPN 62:00],
)
