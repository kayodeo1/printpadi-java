package com.printpadi.tools;

/** Outcome of a successful tool run (before session draft persistence). */
public final class ToolResult {

    private final byte[] bytes;
    private final String outName;

    public ToolResult(byte[] bytes, String outName) {
        this.bytes = bytes;
        this.outName = outName;
    }

    public byte[] getBytes() {
        return bytes;
    }

    public String getOutName() {
        return outName;
    }
}
