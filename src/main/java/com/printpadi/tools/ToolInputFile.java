package com.printpadi.tools;

/** In-memory uploaded (or draft-sourced) file for a tool run. */
public final class ToolInputFile {

    private final String name;
    private final byte[] data;

    public ToolInputFile(String name, byte[] data) {
        this.name = name == null ? "file" : name;
        this.data = data == null ? new byte[0] : data;
    }

    public String getName() {
        return name;
    }

    public byte[] getData() {
        return data;
    }

    public long getSize() {
        return data.length;
    }

    public String stem() {
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        String base = slash >= 0 ? name.substring(slash + 1) : name;
        int dot = base.lastIndexOf('.');
        return dot > 0 ? base.substring(0, dot) : base;
    }

    public String extension() {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase();
    }
}
