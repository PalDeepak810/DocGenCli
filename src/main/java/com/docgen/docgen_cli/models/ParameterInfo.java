package com.docgen.docgen_cli.models;


public class ParameterInfo {
    private final String name;
    private final String type;

    public ParameterInfo(String name, String type) {
        this.name = name;
        this.type = type;
    }

    public String getName() { return name; }
    public String getType() { return type; }

    @Override
    public String toString() {
        return type + " " + name;
    }
}
