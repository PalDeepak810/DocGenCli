package com.docgen.docgen_cli.models;


import java.util.ArrayList;
import java.util.List;

public class MethodInfo {
    private final String name;
    private final String returnType;
    private final List<ParameterInfo> parameters = new ArrayList<>();
    private final List<AnnotationInfo> annotations = new ArrayList<>();

    private String javadoc;
    private boolean isPublic = true;
    private boolean isPrivate = false;
    private boolean isStatic = false;

    public MethodInfo(String name, String returnType) {
        this.name = name;
        this.returnType = returnType;
    }

    public String getName() { return name; }
    public String getReturnType() { return returnType; }
    public List<ParameterInfo> getParameters() { return parameters; }
    public List<AnnotationInfo> getAnnotations() { return annotations; }
    public String getJavadoc() { return javadoc; }
    public boolean isPublic() { return isPublic; }
    public boolean isPrivate() { return isPrivate; }
    public boolean isStatic() { return isStatic; }

    public void setJavadoc(String javadoc) { this.javadoc = javadoc; }
    public void setPublic(boolean isPublic) { this.isPublic = isPublic; }
    public void setPrivate(boolean isPrivate) { this.isPrivate = isPrivate; }
    public void setStatic(boolean isStatic) { this.isStatic = isStatic; }

    public void addParameter(ParameterInfo parameter) { parameters.add(parameter); }
    public void addAnnotation(AnnotationInfo annotation) { annotations.add(annotation); }

    public boolean hasAnnotation(String annotationName) {
        return annotations.stream()
                .anyMatch(a -> a.getName().equals(annotationName));
    }

    public boolean isGetter() {
        return name.startsWith("get") && parameters.isEmpty() && !returnType.equals("void");
    }

    public boolean isSetter() {
        return name.startsWith("set") && parameters.size() == 1 && returnType.equals("void");
    }
}
