package com.hypercube.workshop.midiworkshop.api.sysex.manufacturer.kurzweil.files.model.masterparameter;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.Setter;

/**
 * Represents a Kurzweil Master Parameter Block (mdb).
 * The structure is based on the `mdb` definition found in `mdb.h`.
 *
 * <p>Several bytes pack several settings. Their Java fields are named after the group, not
 * after the individual bits; the Javadoc of each field gives the bit layout.
 *
 * <pre><code>
 * typedef struct {
 * 	ubyte tag;
 * 	ubyte receiveFlags;
 * 	ubyte scsiID;
 * 	ubyte bchan;
 * 	word rvmap;
 * 	word rpmap;
 * 	word intTbl;
 * 	ubyte intKey;
 * 	ubyte sysxID;
 * 	ubyte trans;
 * 	ubyte dtune;
 * 	ubyte sampflags;
 * 	ubyte playflags;
 * 	ubyte rfu2;
 * 	ubyte samptime;
 * 	word curSetup;
 * 	word oldSetup;
 * 	word curBank;
 * 	ubyte curEntry;
 * 	ubyte fxFlags;
 * 	ubyte curEffect;
 * 	ubyte localKbdChan;
 * 	ubyte fxMix;
 * 	ubyte echan;
 * 	ubyte macroFlags;
 * 	ubyte curSong;
 * 	word tvmap;
 * 	word tpmap;
 * 	ubyte curDisk;
 * 	ubyte contrast;
 * 	ubyte view;
 * 	ubyte confirm;
 * 	ubyte xflags;
 * 	ubyte kbdTrans;
 * 	word xvmap;
 * 	word xpmap;
 * 	ubyte dchan;
 * 	ubyte seqRecordFlags;
 * 	ubyte markList[10];
 * 	ubyte seqClickFlags;
 * 	ubyte seqClockFlags;
 * 	ubyte seqKeyFlags;
 * 	ubyte diskFlags;
 * 	word seqClickProg;
 * 	word seqQuantGrid;
 * 	ubyte seqQuantAmt;
 * 	ubyte seqQuantSwing;
 * 	ubyte listIndex;
 * 	ubyte listTop;
 * 	word seqTempo;
 * } mdb;
 * </code></pre>
 */
@Getter
@Setter
@JsonPropertyOrder({
        "tag", "receiveFlags", "scsiID", "bchan", "rvmap", "rpmap", "intTbl", "intKey", "sysxID", "trans", "dtune",
        "sampflags", "playflags", "rfu2", "samptime", "curSetup", "oldSetup", "curBank", "curEntry",
        "fxFlags", "curEffect", "localKbdChan", "fxMix", "echan",
        "macroFlags", "curSong", "tvmap", "tpmap", "curDisk", "contrast", "view", "confirm",
        "xflags", "kbdTrans", "xvmap", "xpmap", "dchan", "seqRecordFlags",
        "markList", "seqClickFlags", "seqClockFlags",
        "seqKeyFlags", "diskFlags", "seqClickProg", "seqQuantGrid",
        "seqQuantAmt", "seqQuantSwing", "listIndex", "listTop", "seqTempo"
})
public class MDB {
    private int tag;
    /**
     * MIDI receive flags: {@code rmode} (bits 0-1), {@code rpchg} (bits 2-3), {@code rANO}
     * (bits 4-5), {@code displayLink} (bit 6), {@code seqTempoLock} (bit 7).
     */
    private int receiveFlags;
    /**
     * SCSI identifier
     */
    private int scsiID;
    /**
     * base channel number
     */
    private int bchan;
    /**
     * recv velocity map
     */
    private int rvmap;
    /**
     * receive pressure map
     */
    private int rpmap;
    /**
     * intonation table
     */
    private int intTbl;
    /**
     * intonation key
     */
    private int intKey;
    /**
     * system exclusive id number
     */
    private int sysxID;
    /**
     * master receive transpose semitones
     */
    private int trans;
    /**
     * master tune cents
     */
    private int dtune;
    /**
     * Sample flags: sampGain (0x03), sampAnalog (0x04), spare (0x08), sampOptical (0x10), sampRate (0x60), sampAES (0x80)
     */
    private int sampflags;
    /**
     * Play flags: intLock (0x01), mono (0x02), port (0x04), portType (0x08), smooth (0x10), monitor (0x20),
     * sampStereo (0xC0: leftOnly 0x40, rightOnly 0x80)
     */
    private int playflags;
    /**
     * reserved for future use
     */
    private int rfu2;
    /**
     * time to sample for
     */
    private int samptime;
    /**
     * actual current setup, 0 means use master zone
     */
    private int curSetup;
    /**
     * for setup mode, remember last current setup
     */
    private int oldSetup;
    /**
     * current quick access bank
     */
    private int curBank;
    /**
     * current quick access entry
     */
    private int curEntry;
    /**
     * Output and effect flags: {@code outA}, {@code outB}, {@code fxSwitch}, {@code secsamp},
     * {@code rackMix} and {@code VM}.
     */
    private int fxFlags;
    /**
     * current effect, for use with fx override
     */
    private int curEffect;
    /**
     * Local Keyboard channel for rack
     */
    private int localKbdChan;
    /**
     * effects wet/dry mix, for use with fx override
     */
    private int fxMix;
    /**
     * effects channel #; kbdchan/1/2/..16 (used when override is off)
     */
    private int echan;
    /**
     * Macro state and reserved bits: {@code macroState} (bits 0-1), {@code rfu3} (bits 2-7).
     */
    private int macroFlags;
    private int curSong;
    /**
     * master touch maps, velocity and pressure
     */
    private int tvmap;
    private int tpmap;
    private int curDisk;
    /**
     * contrast adjust for LCD display
     */
    private int contrast;
    /**
     * display mode; big name or list
     */
    private int view;
    /**
     * confirmations on/off
     */
    private int confirm;
    /**
     * Transmit flags: rfumode (0x01), xmode (0x02), bmode (0x0C), xbutton (0x10), xpchg (0xE0)
     */
    private int xflags;
    /**
     * Keyboard transpose, in semitones
     */
    private int kbdTrans;
    /**
     * xmit maps, velocity and pressure
     */
    private int xvmap;
    private int xpmap;
    /**
     * drum channel
     */
    private int dchan;
    /**
     * Sequencer record flags: {@code seqRecDub} (bit 0), {@code seqRecMode} (bits 1-3),
     * {@code seqLoop} (bits 4-5), {@code seqSync} (bits 6-7).
     */
    private int seqRecordFlags;
    private int[] markList = new int[10];
    /**
     * Sequencer click flags: {@code seqCountOff} (bits 0-1), {@code seqClickMode} (bits 2-3),
     * {@code seqClickChan} (bits 4-7).
     */
    private int seqClickFlags;
    /**
     * Sequencer clock flags: {@code seqClickKey} (bits 0-6), {@code seqClock} (bit 7).
     */
    private int seqClockFlags;
    /**
     * Sequencer key flags: {@code seqClickVel} (bits 0-6), {@code seqKeyWait} (bit 7).
     */
    private int seqKeyFlags;
    /**
     * Disk flags: {@code bootDisk} (bits 0-3), {@code defaultDisk} (bits 4-7).
     */
    private int diskFlags;
    private int seqClickProg;
    private int seqQuantGrid;
    private int seqQuantAmt;
    private int seqQuantSwing;
    private int listIndex;
    private int listTop;
    private int seqTempo;
}
