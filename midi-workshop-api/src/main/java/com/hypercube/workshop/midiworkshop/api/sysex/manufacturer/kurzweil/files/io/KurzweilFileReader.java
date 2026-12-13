package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.io;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.KObject;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.io.header.KFHeaderDeserializer;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.KFObject;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.KurzweilFile;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.header.KFHeader;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.soundblock.KFSoundBlock;
import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.soundblock.KFSoundBlockHeader;
import lombok.extern.slf4j.Slf4j;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class KurzweilFileReader implements Closeable {
    private final KFHeaderDeserializer kfHeaderDeserializer = new KFHeaderDeserializer();
    private final RandomAccessFile stream;
    private final FileChannel channel;
    private final File file;

    public KurzweilFileReader(File file) {
        try {
            this.stream = new RandomAccessFile(file, "r");
            this.channel = stream.getChannel();
            this.file = file;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void dumpKurzweilFile(KurzweilFile kurzweilFile) {
        try {
            ObjectMapper mapper = JsonMapper.builder()
                    .enable(SerializationFeature.INDENT_OUTPUT)
                    .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                    .disable(MapperFeature.DETECT_PARAMETER_NAMES)
                    .build();
            String json = mapper.writeValueAsString(kurzweilFile);
            File targetDir = new File("target");
            if (!targetDir.exists()) {
                targetDir.mkdirs();
            }
            mapper.writeValue(new File(targetDir, "kurzweil_dump_%s.json".formatted(kurzweilFile.file()
                    .getName())), kurzweilFile);
        } catch (JacksonException e) {
            log.error("Failed to serialize KurzweilFile to JSON", e);
        }
    }

    public KurzweilFile read() {
        KFHeader header = kfHeaderDeserializer.deserialize(readRawData(32));
        List<KFObject> objects = new ArrayList<>();
        KFObjectDeserializer objectDeserializer = new KFObjectDeserializer();
        // Simple files are made of 1 block containing multiple objects
        for (; ; ) {
            int rawBlockSize = readInt32();
            if (rawBlockSize >= 0) {
                break;
            }
            int blockSize = Math.abs(rawBlockSize) - 4; // size includes itself
            RawData data = readRawData(blockSize);
            objects.addAll(objectDeserializer.deserializeObjects(data));
        }

        try {
            List<KFSoundBlock> soundBlocks = objects.stream()
                    .filter(s -> s.getType() == KObject.SOUND_BLOCK)
                    .map(s -> (KFSoundBlock) s)
                    .toList();
            long fileLength = stream.length();
            // The field at 0x04 equals the file length when the file has no sample data. An
            // object bank of the K2600 is in that case: its SFH point to ROM samples.
            if (header.hasSamples(fileLength)) {
                log.info("Read samples at {} OffsetSampleData={}",
                        Long.toHexString(channel.position()),
                        Long.toHexString(header.getSampleDataOffset()));
                for (KFSoundBlock block : soundBlocks) {
                    for (KFSoundBlockHeader h : block.getHeaders()) {
                        long pos = header.getSampleDataOffset() + h.sampleStart() * h.byteDepth();
                        log.info("Read sample block '{}' of {} samples at pos {}...", block.getName(), h.sampleLength(), Long.toHexString(pos));
                        byte[] pcmData = new byte[(int) h.sampleLength() * h.byteDepth()];
                        stream.seek(pos);
                        long remainingBytes = fileLength - stream.getFilePointer();
                        if (remainingBytes >= pcmData.length) {
                            stream.readFully(pcmData);
                            Path path = Path.of("./target/sample_%d_%dKhz_16Bits_BE_%d_%s.pcm".formatted(
                                    block.getObjectId(),
                                    h.sampleRate(),
                                    h.sampleLength(),
                                    block.getName()
                            ));
                            log.info("Generate {}", path.toFile()
                                    .getCanonicalPath());
                            Files.write(path, pcmData);
                            h.setPcmData(pcmData);
                        } else {
                            log.error("ERROR, this file does not contains the sample ! (EOF)");
                            h.setPcmData(new byte[0]);
                        }
                    }
                }
            } else {
                log.info("No sample data in this file: the {} sound blocks reference ROM samples", soundBlocks.size());
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        KurzweilFile kurzweilFile = new KurzweilFile(file, header, objects);

        dumpKurzweilFile(kurzweilFile);

        return kurzweilFile;
    }

    public RawData readRawData(int size) {
        long pos = positionLong();
        byte[] content = readBytes(size);
        return new RawData(content, pos);
    }

    public byte[] readBytes(int size) {
        byte[] data = new byte[size];
        try {
            stream.readFully(data);
            return data;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public int readInt32() {
        try {
            return stream.readInt();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public long positionLong() {
        try {
            return channel.position();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public int capacity() {
        try {
            return (int) channel.size();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void close() throws IOException {
        stream.close();
    }
}
