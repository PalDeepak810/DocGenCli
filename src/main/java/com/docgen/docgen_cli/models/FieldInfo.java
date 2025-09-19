package com.docgen.docgen_cli.models;

public class FieldInfo {
    private final String name;
    private final String type;
    private boolean isPrivate = true;
    private boolean isStatic = false;

    public FieldInfo(String name, String type) {
        this.name = name;
        this.type = type;
    }

    public String getName() { return name; }
    public String getType() { return type; }
    public boolean isPrivate() { return isPrivate; }
    public boolean isStatic() { return isStatic; }

    public void setPrivate(boolean isPrivate) { this.isPrivate = isPrivate; }
    public void setStatic(boolean isStatic) { this.isStatic = isStatic; }
}

