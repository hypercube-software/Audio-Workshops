package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.io.sample;

import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.io.KFDeserializer;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.soundblock.KFSoundBlock;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.soundblock.KFSoundBlockEnvelope;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.soundblock.KFSoundBlockHeader;
import com.hypercube.workshop.midiworkshop.api.sysex.util.BitStreamReader;
import com.hypercube.workshop.midiworkshop.api.sysex.util.BitStreamWriter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
public class KFSoundBlockDeserializer extends KFDeserializer {
    /**
     * A sentinel segment closes an envelope: its level is 0 and its rate is strongly negative.
     * A normal release segment also has level 0, but its rate stays close to 0.
     */
    private static final int SENTINEL_RATE = -400;

    public KFSoundBlock deserialize(RawData data, int objectId, String name) {
        BitStreamReader in = data.bitStreamReader();
        if (name == null) {
            name = readName(in);
        }
        KFSoundBlock soundBlock = new KFSoundBlock(data, name, objectId, new ArrayList<>(), new ArrayList<>());
        int sblkStart = in.getBytePos();

        soundBlock.setBase(in.readShort());
        soundBlock.setNsfh(in.readShort());
        soundBlock.setOff(in.readShort());
        soundBlock.setSflags(in.readByte());
        soundBlock.setUnused(in.readByte()); // skip unused byte
        soundBlock.setCopyID(in.readShort());
        soundBlock.setRfu(in.readShort());

        KFSoundBlockHeaderDeserializer headerDeserializer = new KFSoundBlockHeaderDeserializer();
        List<KFSoundBlockHeader> headers = new ArrayList<>();
        // nsfh is #of headers -1, so loop nsfh + 1 times
        for (int i = 0; i <= soundBlock.getNsfh(); i++) {
            log.info("Read KFSoundBlockHeader {}", i);
            headers.add(headerDeserializer.deserialize(in));
        }
        soundBlock.setHeaders(headers);

        int poolStart = in.getBytePos();
        Map<Integer, KFSoundBlockEnvelope> envelopesByOffset = new LinkedHashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            KFSoundBlockHeader header = headers.get(i);
            int sfhOffset = sblkStart + 12 + i * 32;
            readEnvelope(in, data.size(), poolStart, sfhOffset + 0x18 + header.getEnv1(), envelopesByOffset);
            readEnvelope(in, data.size(), poolStart, sfhOffset + 0x1A + header.getEnv2(), envelopesByOffset);
        }
        soundBlock.setEnvelopes(new ArrayList<>(envelopesByOffset.values()));

        // Keep the pool raw: two envelopes can share their last segments, so re-emitting each
        // parsed list separately would move the offsets and duplicate the shared sentinel.
        soundBlock.setEnvelopeData(Arrays.copyOfRange(data.getContent(), poolStart, data.size()));
        return soundBlock;
    }

    private void readEnvelope(BitStreamReader in, int objectSize, int poolStart, int offset,
                              Map<Integer, KFSoundBlockEnvelope> envelopesByOffset) {
        if (offset < poolStart || offset < 0 || offset + 4 > objectSize) {
            return;
        }
        envelopesByOffset.computeIfAbsent(offset, o -> {
            KFSoundBlockEnvelope envelope = new KFSoundBlockEnvelope();
            envelope.setOffset(o);
            int savedPos = in.getBitPos();
            in.setBitPos(o * 8);
            while (in.getBytePos() + 4 <= objectSize) {
                int rate = in.readSignedShort();
                int level = in.readSignedShort();
                envelope.getSegments()
                        .add(new KFSoundBlockEnvelope.Segment(rate, level));
                if (level == 0 && rate <= SENTINEL_RATE) {
                    break;
                }
            }
            in.setBitPos(savedPos);
            return envelope;
        });
    }

    public void serialize(KFSoundBlock soundBlock, BitStreamWriter out) {
        writeName(soundBlock.getName(), out);
        serializeContent(soundBlock, out);
    }

    public void serializeContent(KFSoundBlock soundBlock, BitStreamWriter out) {
        out.writeShort(soundBlock.getBase());
        out.writeShort(soundBlock.getNsfh());
        out.writeShort(soundBlock.getOff());
        out.writeByte(soundBlock.getSflags());
        out.writeByte(soundBlock.getUnused()); // unused byte
        out.writeShort(soundBlock.getCopyID());
        out.writeShort(soundBlock.getRfu());

        KFSoundBlockHeaderDeserializer headerDeserializer = new KFSoundBlockHeaderDeserializer();
        for (KFSoundBlockHeader header : soundBlock.getHeaders()) {
            headerDeserializer.serialize(header, out);
        }
        if (soundBlock.getEnvelopeData() != null) {
            out.writeBytes(soundBlock.getEnvelopeData());
        }
    }
}
