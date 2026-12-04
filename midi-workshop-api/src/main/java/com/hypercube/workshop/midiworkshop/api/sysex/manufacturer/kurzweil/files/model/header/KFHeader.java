package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.header;

import com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.RawData;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The 32-byte header of a PRAM or SROM file.
 *
 * <pre>
 * 0x00  long  type            PRAM or SROM
 * 0x04  long  length          header + PRAM data; also the start of the sample data when the file has samples
 * 0x08  long  sampleLen       total sample length of a split file, not significant otherwise
 * 0x0C  long  part            part number of a split file, 0 when the file is not split
 * 0x10  long  osVersion       major * 100 + minor
 * 0x14  long  machine         instrument type, 0x05000000 for a K2600
 * 0x18  long  reserved[8]     zeros
 * </pre>
 * The first block starts at 0x20, with its own negative length.
 */
@RequiredArgsConstructor
@Getter
public final class KFHeader {
    private final RawData data;
    private final String magic;
    /**
     * Value of the field at 0x04: the length of the header and the PRAM data, which is also the
     * offset of the sample data when the file contains samples.
     */
    private final long sampleDataOffset;
    /**
     * Value of the field at 0x08: the sample length of a split file.
     */
    private final long sampleLength;
    /**
     * Part number of a split file, 0 for a single file.
     */
    private final long part;
    /**
     * Version of the OS that saved the file, as major * 100 + minor.
     */
    private final long osVersion;
    /**
     * Instrument type and configuration.
     */
    private final long machine;

    /**
     * A file contains samples when the value at 0x04 points before the end of the file.
     */
    public boolean hasSamples(long fileLength) {
        return sampleDataOffset < fileLength;
    }
}
