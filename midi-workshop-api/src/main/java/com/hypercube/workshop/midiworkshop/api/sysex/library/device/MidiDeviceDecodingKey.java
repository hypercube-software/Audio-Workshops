package com.hypercube.workshop.midiworkshop.api.sysex.library.device;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Arrays;
import java.util.List;

/**
 * This class tells how to interpret incoming bits from MIDI and where to place them in the target memory
 * <ul>
 *     <li>We read 8 bytes of packed memory from MIDI</li>
 *     <li>We decode 7 bytes of memory</li>
 * </ul>
 * <p>
 * The target memory is described like this:
 * byte      : AAAAAAAA BBBBBBBB CCCCCCCC ...
 * bit       : 76543210 76543210 76543210 ...
 * <p>
 * Bits use the natural numbering: 7 is the MSB (leftmost), 0 is the LSB (rightmost).
 * So "B2" is bit 2 of the third byte, i.e. the third bit from the right.
 */
@Getter
@Setter
@NoArgsConstructor
public class MidiDeviceDecodingKey {
    public static final int UNMAPPED_BIT = -1;
    private int start;
    private int end;
    private List<String> key;
    private List<Integer> decodingKey;

    public MidiDeviceDecodingKey(int start, int end, String key) {
        this.key = Arrays.stream(key.split("\n"))
                .map(String::trim)
                .toList();
        this.start = start;
        this.end = end;
    }

    /**
     * Given a block of {@code key.size() * 8} input MIDI bits, the mapping returns the target bit index for each
     * input bit.
     * <ul>
     *     <li>The returned list contains {@code key.size() * 8} entries (input bits)</li>
     *     <li>The number of used bits is a multiple of 8 and defines the output block size in bytes</li>
     *     <li>Value -1 ({@link #UNMAPPED_BIT}) indicates the input bit is not used, because MIDI uses only 7 bits
     *     per byte, or because the key maps fewer than 8 bits per input byte</li>
     * </ul>
     */
    public List<Integer> getMapping() {
        if (decodingKey == null) {
            List<Integer> _key = key.stream()
                    .flatMap(l -> Arrays.stream(l.split("\\s")))
                    .map(String::trim)
                    .map(v -> {
                        if (v.equals("0")) {
                            return UNMAPPED_BIT;
                        } else {
                            int byteOffset = v.charAt(0) - 'A';
                            int bit = v.charAt(1) - '0'; // natural bit number: 0 = LSB, 7 = MSB
                            return bit + byteOffset * 8;
                        }
                    })
                    .toList();
            long usedBits = _key.stream()
                    .filter(b -> b != UNMAPPED_BIT)
                    .count();
            if (usedBits == 0 || usedBits % 8 != 0) {
                throw new MidiError("Invalid decoding key, the number of used bits must be a multiple of 8");
            }
            int outputBlockSize = (int) (usedBits / 8);
            int maxTarget = _key.stream()
                    .filter(b -> b != UNMAPPED_BIT)
                    .mapToInt(Integer::intValue)
                    .max()
                    .orElse(-1);
            if (maxTarget >= outputBlockSize * 8) {
                throw new MidiError("Invalid decoding key, a target bit is outside the output block");
            }
            decodingKey = _key;
        }
        return decodingKey;
    }

    /**
     * Number of MIDI bytes consumed per block. This is the number of rows of the key:
     * 8 for the usual 8-to-7 packing, 2 for a VFX nibble pair, and so on.
     */
    public int getInputBlockSizeInBytes() {
        return key.size();
    }

    /**
     * Number of memory bytes produced per block, derived from the number of used bits.
     */
    public int getOutputBlockSizeInBytes() {
        long usedBits = getMapping().stream()
                .filter(b -> b != UNMAPPED_BIT)
                .count();
        return (int) (usedBits / 8);
    }
}
