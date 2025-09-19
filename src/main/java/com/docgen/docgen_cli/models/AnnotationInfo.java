package com.docgen.docgen_cli.models;


public class AnnotationInfo {
    private final String name;

    public AnnotationInfo(String name) {
        this.name = name;
    }

    public String getName() { return name; }

    @Override
    public String toString() {
        return "@" + name;
    }
}
