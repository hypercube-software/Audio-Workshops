package com.hypercube.workshop.midiworkshop.api.midi.firewall;

import com.hypercube.workshop.midiworkshop.api.errors.MidiConfigError;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

/**
 * A compiled MIDI frame pattern.
 * <p>
 * The textual expression is parsed once, when the device library is loaded. Matching a frame then
 * only walks a few precomputed arrays and never parses the expression again. This is critical
 * because the firewall is evaluated for every MIDI message received by the server.
 *
 * <p>The expression is a whitespace separated list of tokens:</p>
 * <ul>
 *     <li>{@code F0}, {@code 7F}: an exact byte, written in hexadecimal</li>
 *     <li>{@code ??}: any byte, typically used to ignore the device id</li>
 *     <li>{@code 1?} or {@code ?F}: only one nibble is fixed, the other one is ignored</li>
 *     <li>{@code [00-7F]}: a byte range. Ranges that are a simple bit mask (the common case) are
 *     compiled to a mask, the others use a small bounds check</li>
 *     <li>{@code *}: any number of bytes, including zero. It must be a standalone token</li>
 * </ul>
 *
 * <p>When the expression contains no {@code *}, the frame length must match exactly. With a
 * leading or trailing {@code *}, the pattern matches a prefix or a suffix of the frame.</p>
 */
public final class MidiFramePattern {
    @Getter
    private final String expression;
    private final List<Token> tokens;
    private final boolean hasWildcardBytes;
    private final Segment exactSegment;

    private MidiFramePattern(String expression, List<Token> tokens) {
        this.expression = expression;
        this.tokens = List.copyOf(tokens);
        this.hasWildcardBytes = tokens.stream()
                .anyMatch(Token::isStar);
        this.exactSegment = hasWildcardBytes ? null : tokens.getFirst()
                .segment();
    }

    /**
     * Compile a pattern once. The returned instance is immutable and thread safe.
     *
     * @throws MidiConfigError when the expression is empty or malformed
     */
    public static MidiFramePattern compile(String expression) {
        if (expression == null || expression.isBlank()) {
            throw new MidiConfigError("A MIDI firewall pattern cannot be empty");
        }
        String[] rawTokens = expression.trim()
                .split("\\s+");
        List<Token> tokens = new ArrayList<>();
        SegmentBuilder builder = new SegmentBuilder();
        boolean lastWasStar = false;
        for (String rawToken : rawTokens) {
            if ("*".equals(rawToken)) {
                if (!builder.isEmpty()) {
                    tokens.add(new Token(builder.build()));
                    builder.reset();
                }
                // Collapse consecutive wildcards, they mean the same thing.
                if (!lastWasStar) {
                    tokens.add(Token.STAR);
                    lastWasStar = true;
                }
            } else {
                if (rawToken.indexOf('*') >= 0) {
                    throw new MidiConfigError("The '*' wildcard must be a standalone token in MIDI pattern: " + expression);
                }
                builder.add(rawToken);
                lastWasStar = false;
            }
        }
        if (!builder.isEmpty()) {
            tokens.add(new Token(builder.build()));
        } else if (tokens.isEmpty()) {
            throw new MidiConfigError("A MIDI firewall pattern cannot be empty");
        }
        return new MidiFramePattern(expression, tokens);
    }

    /**
     * Match a complete MIDI message, SysEx included.
     * <p>This method does not allocate and does not parse anything.</p>
     */
    public boolean matches(byte[] payload) {
        if (payload == null) {
            return false;
        }
        if (!hasWildcardBytes) {
            return exactSegment.length() == payload.length && exactSegment.matchAt(payload, 0);
        }
        return matchesWithWildcards(payload);
    }

    /**
     * Glob style matching over fixed size segments. The number of tokens is tiny (a pattern rarely
     * contains more than a couple of {@code *}), so backtracking stays cheap.
     */
    private boolean matchesWithWildcards(byte[] payload) {
        int tokenIndex = 0;
        int payloadIndex = 0;
        int lastStarToken = -1;
        int lastStarPayload = 0;
        while (payloadIndex < payload.length) {
            // A trailing wildcard absorbs the rest of the frame. Returning immediately keeps
            // prefix patterns fast even for a very large WRITE payload.
            if (tokenIndex == tokens.size() && tokens.getLast()
                    .isStar()) {
                return true;
            }
            if (tokenIndex < tokens.size()) {
                Token token = tokens.get(tokenIndex);
                if (token.isStar()) {
                    lastStarToken = tokenIndex;
                    lastStarPayload = payloadIndex;
                    tokenIndex++;
                    continue;
                }
                Segment segment = token.segment();
                if (segment.matchAt(payload, payloadIndex)) {
                    payloadIndex += segment.length();
                    tokenIndex++;
                    continue;
                }
            }
            if (lastStarToken == -1) {
                return false;
            }
            // The last wildcard absorbs one more byte, then we retry the following segment.
            lastStarPayload++;
            payloadIndex = lastStarPayload;
            tokenIndex = lastStarToken + 1;
        }
        // A trailing wildcard can absorb the end of the frame.
        while (tokenIndex < tokens.size() && tokens.get(tokenIndex)
                .isStar()) {
            tokenIndex++;
        }
        return tokenIndex == tokens.size();
    }

    @Override
    public String toString() {
        return expression;
    }

    private record Token(Segment segment) {
        private static final Token STAR = new Token(null);

        private boolean isStar() {
            return segment == null;
        }
    }

    /**
     * A fixed size portion of a pattern. Every byte is represented by a mask and a value:
     * {@code (payload[i] & mask[i]) == value[i]}.
     * <p>A wildcard byte is simply {@code mask = 0}. Non maskable ranges are checked separately
     * after the tight mask loop, so the common case stays a single loop over primitive arrays.</p>
     */
    private static final class Segment {
        private final int[] values;
        private final int[] masks;
        private final RangeCheck[] ranges;
        private final int length;

        private Segment(int[] values, int[] masks, RangeCheck[] ranges, int length) {
            this.values = values;
            this.masks = masks;
            this.ranges = ranges;
            this.length = length;
        }

        private int length() {
            return length;
        }

        private boolean matchAt(byte[] data, int offset) {
            if (offset < 0 || offset + length > data.length) {
                return false;
            }
            for (int i = 0; i < length; i++) {
                if ((data[offset + i] & masks[i]) != values[i]) {
                    return false;
                }
            }
            for (RangeCheck range : ranges) {
                if (!range.matches(data, offset)) {
                    return false;
                }
            }
            return true;
        }
    }

    private record RangeCheck(int offset, int min, int max) {
        private boolean matches(byte[] data, int segmentOffset) {
            int value = data[segmentOffset + offset] & 0xFF;
            return value >= min && value <= max;
        }
    }

    private static final class SegmentBuilder {
        private final List<Integer> values = new ArrayList<>();
        private final List<Integer> masks = new ArrayList<>();
        private final List<RangeCheck> ranges = new ArrayList<>();

        private boolean isEmpty() {
            return values.isEmpty();
        }

        private void reset() {
            values.clear();
            masks.clear();
            ranges.clear();
        }

        private void add(String token) {
            if (token.startsWith("[") && token.endsWith("]")) {
                addRange(token);
            } else if (token.length() == 2) {
                addByte(token);
            } else if (token.length() == 1 && token.charAt(0) == '?') {
                addMaskedByte(0, 0);
            } else {
                throw new MidiConfigError("Invalid MIDI pattern token: " + token);
            }
        }

        private void addByte(String token) {
            int high = hexNibble(token.charAt(0));
            int low = hexNibble(token.charAt(1));
            if (high == -1 && low == -1) {
                addMaskedByte(0, 0);
            } else if (high == -1) {
                addMaskedByte(0x0F, low);
            } else if (low == -1) {
                addMaskedByte(0xF0, high << 4);
            } else {
                addMaskedByte(0xFF, (high << 4) | low);
            }
        }

        private void addRange(String token) {
            String inner = token.substring(1, token.length() - 1);
            int dash = inner.indexOf('-');
            if (dash <= 0 || dash == inner.length() - 1 || inner.indexOf('-', dash + 1) >= 0) {
                throw new MidiConfigError("Invalid byte range: " + token);
            }
            int min = parseHexNumber(inner.substring(0, dash));
            int max = parseHexNumber(inner.substring(dash + 1));
            if (min > max) {
                throw new MidiConfigError("Invalid byte range, lower bound is greater than upper bound: " + token);
            }
            MaskedRange maskedRange = toMask(min, max);
            if (maskedRange != null) {
                addMaskedByte(maskedRange.mask(), maskedRange.value());
            } else {
                addMaskedByte(0, 0);
                ranges.add(new RangeCheck(values.size() - 1, min, max));
            }
        }

        private void addMaskedByte(int mask, int value) {
            masks.add(mask);
            values.add(value & mask);
        }

        private Segment build() {
            int[] valueArray = new int[values.size()];
            int[] maskArray = new int[masks.size()];
            for (int i = 0; i < valueArray.length; i++) {
                valueArray[i] = values.get(i);
                maskArray[i] = masks.get(i);
            }
            return new Segment(valueArray, maskArray, ranges.toArray(RangeCheck[]::new), valueArray.length);
        }
    }

    private static int hexNibble(char c) {
        if (c == '?') {
            return -1;
        }
        int value = Character.digit(c, 16);
        if (value < 0) {
            throw new MidiConfigError("Invalid hexadecimal nibble: " + c);
        }
        return value;
    }

    private static int parseHexNumber(String value) {
        String number = value;
        if (number.startsWith("$")) {
            number = number.substring(1);
        } else if (number.startsWith("0x") || number.startsWith("0X")) {
            number = number.substring(2);
        }
        if (number.isEmpty() || number.length() > 2) {
            throw new MidiConfigError("Invalid byte value in MIDI pattern: " + value);
        }
        try {
            int result = Integer.parseInt(number, 16);
            if (result > 0xFF) {
                throw new MidiConfigError("Byte value out of range in MIDI pattern: " + value);
            }
            return result;
        } catch (NumberFormatException e) {
            throw new MidiConfigError("Invalid byte value in MIDI pattern: " + value, e);
        }
    }

    /**
     * Convert a contiguous range to a bit mask when possible.
     * <p>For instance {@code [00-7F]} becomes {@code mask=80 value=00}, and {@code [10-1F]} becomes
     * {@code mask=F0 value=10}. Ranges that do not align on a power of two are left to a bounds
     * check.</p>
     */
    private static MaskedRange toMask(int min, int max) {
        if (min == max) {
            return new MaskedRange(0xFF, min);
        }
        int differingBits = min ^ max;
        int highestBit = 31 - Integer.numberOfLeadingZeros(differingBits);
        int variableMask = (1 << (highestBit + 1)) - 1;
        int fixedMask = ~variableMask & 0xFF;
        if ((min & fixedMask) != (max & fixedMask)) {
            return null;
        }
        if ((min & variableMask) != 0 || (max & variableMask) != variableMask) {
            return null;
        }
        return new MaskedRange(fixedMask, min & fixedMask);
    }

    private record MaskedRange(int mask, int value) {
    }
}
