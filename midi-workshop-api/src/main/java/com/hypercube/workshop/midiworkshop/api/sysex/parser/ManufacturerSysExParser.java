package com.hypercube.workshop.midiworkshop.api.sysex.parser;

import com.hypercube.workshop.midiworkshop.api.errors.MidiError;
import com.hypercube.workshop.midiworkshop.api.sysex.device.Device;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDecodingKey;
import com.hypercube.workshop.midiworkshop.api.sysex.library.device.MidiDeviceDefinition;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.Manufacturer;
import com.hypercube.workshop.midiworkshop.api.sysex.util.BitStreamReader;
import com.hypercube.workshop.midiworkshop.api.sysex.util.SysExReader;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

import static com.hypercube.workshop.midiworkshop.api.sysex.util.SysExConstants.SYSEX_END;

@Slf4j
public class ManufacturerSysExParser {
    private List<Integer> decodingKey;

    /**
     * Parse a SysEx buffer and reconstruct the device memory
     *
     * @param manufacturer Device's manufacturer
     * @param buffer       SYSEX buffer
     * @return the Device with its memory properly set
     */
    public Device parse(Manufacturer manufacturer, SysExReader buffer) {
        throw new MidiError("Not Implemented");
    }

    public void parseIdentityResponse(Manufacturer manufacturer, int deviceId, SysExReader sysExReader) {
        StringBuilder sb = new StringBuilder();
        for (; ; ) {
            int value = sysExReader.getByte();
            if (value == SYSEX_END) {
                break;
            }
            if (!sb.isEmpty()) {
                sb.append(" ");
            }
            sb.append("%02X".formatted(value));
        }
        log.info("Identity Response for {} (device id: {}): {}", manufacturer.name(), deviceId, sb);
    }

    /**
     * Many synths (especially Alesis Quadrasynth) SYSEX use a complex 7 bit stream that needs to be converted to a 8 bit stream given a decoding key
     * <p>The key defines the block sizes: one input MIDI byte per key row, and one output byte per 8 used bits.
     * The usual 8-to-7 key therefore decodes blocks of 64 input bits into 7 bytes; a VFX 2-row key decodes 2 MIDI bytes into 1 byte.</p>
     * <p>NOTE: the input payload is not necessarily made of full blocks. The last block is zero-padded.</p>
     *
     * @param device  Midi device
     * @param payload packed input from MIDI response
     * @return unpacked response
     */
    public byte[] unpackMidiBuffer(MidiDeviceDefinition device, final byte[] payload) {
        MidiDeviceDecodingKey decodingKey = device.getDecodingKey();
        if (decodingKey == null) {
            return payload;
        }
        final int inputBlockSizeInBytes = decodingKey.getInputBlockSizeInBytes(); // one byte per key row
        final int outputBlockSizeInBytes = decodingKey.getOutputBlockSizeInBytes(); // used bits / 8
        final int decodingStart = decodingKey.getStart(); // lower bound included
        final int decodingEnd = payload.length - decodingKey.getEnd(); // upperbound excluded
        final int packedPayloadSize = decodingEnd - decodingStart; // available bytes to decode in the payload
        final int nbBlocks = (int) Math.ceil((double) packedPayloadSize / inputBlockSizeInBytes); // how many blocks to read
        final int inputSize = nbBlocks * inputBlockSizeInBytes;
        final int outputSize = nbBlocks * outputBlockSizeInBytes;
        final byte[] input = new byte[inputSize];
        final byte[] output = new byte[outputSize];
        // copy the "packed bytes" from the payload into our decoding input buffer
        System.arraycopy(payload, decodingStart, input, 0, packedPayloadSize);
        // Now we can decode
        List<Integer> decodingMap = decodingKey
                .getMapping();
        final BitStreamReader bsr = new BitStreamReader(input);
        for (int block = 0; block < nbBlocks; block++) {
            // the decodingMap contains 64 indexes which is the size of an input block (64 bits)
            for (int targetBitIndex : decodingMap) {
                int bit = bsr.readBit();
                if (targetBitIndex == -1) {
                    continue; // since MIDI use only 7 bits
                }
                int blockPos = targetBitIndex / 8;
                int bitPos = targetBitIndex % 8;
                // bitPos is the natural bit number: 0 = LSB (right), 7 = MSB (left)
                int mask = 1 << bitPos;
                int globalBytePos = blockPos + (block * outputBlockSizeInBytes);
                if (bit == 1) {
                    output[globalBytePos] = (byte) (output[globalBytePos] | mask);
                }
                //System.out.println("blocksize %s: %3d BLOCK [%d-%d-%d] Bit Mask %s = %d Content: %s".formatted(outputBlockSizeInBytes, globalBytePos, block, blockPos, bitPos, getBinaryString(mask, 8), bit,
                //        getBinaryString(output[globalBytePos], 8)));
            }
        }
        return output;
    }
}
