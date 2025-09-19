package com.docgen.docgen_cli.models;



import java.util.ArrayList;
import java.util.List;

/**
 * Information about a Java class.
 */
public class ClassInfo {
    private final String name;
    private final String packageName;
    private final String fullyQualifiedName;

    private final List<MethodInfo> methods = new ArrayList<>();
    private final List<FieldInfo> fields = new ArrayList<>();
    private final List<AnnotationInfo> annotations = new ArrayList<>();
    private final List<String> imports = new ArrayList<>();
    private final List<String> interfaces = new ArrayList<>();

    private String superClass;
    private String javadoc;
    private boolean isInterface = false;
    private boolean isEnum = false;
    private boolean isAbstract = false;

    public ClassInfo(String name, String packageName) {
        this.name = name;
        this.packageName = packageName;
        this.fullyQualifiedName = packageName.isEmpty() ? name : packageName + "." + name;
    }

    // Getters
    public String getName() { return name; }
    public String getPackageName() { return packageName; }
    public String getFullyQualifiedName() { return fullyQualifiedName; }
    public List<MethodInfo> getMethods() { return methods; }
    public List<FieldInfo> getFields() { return fields; }
    public List<AnnotationInfo> getAnnotations() { return annotations; }
    public List<String> getImports() { return imports; }
    public List<String> getInterfaces() { return interfaces; }
    public String getSuperClass() { return superClass; }
    public String getJavadoc() { return javadoc; }
    public boolean isInterface() { return isInterface; }
    public boolean isEnum() { return isEnum; }
    public boolean isAbstract() { return isAbstract; }

    // Setters
    public void setSuperClass(String superClass) { this.superClass = superClass; }
    public void setJavadoc(String javadoc) { this.javadoc = javadoc; }
    public void setInterface(boolean isInterface) { this.isInterface = isInterface; }
    public void setEnum(boolean isEnum) { this.isEnum = isEnum; }
    public void setAbstract(boolean isAbstract) { this.isAbstract = isAbstract; }

    // Convenience methods
    public void addMethod(MethodInfo method) { methods.add(method); }
    public void addField(FieldInfo field) { fields.add(field); }
    public void addAnnotation(AnnotationInfo annotation) { annotations.add(annotation); }
    public void addImport(String importName) { imports.add(importName); }
    public void addInterface(String interfaceName) { interfaces.add(interfaceName); }

    public boolean hasAnnotation(String annotationName) {
        return annotations.stream()
                .anyMatch(a -> a.getName().equals(annotationName) ||
                        a.getName().endsWith("." + annotationName));
    }

    // Spring Boot detection
    public boolean isController() {
        return hasAnnotation("Controller") || hasAnnotation("RestController");
    }

    public boolean isService() {
        return hasAnnotation("Service");
    }

    public boolean isRepository() {
        return hasAnnotation("Repository");
    }

    public boolean isEntity() {
        return hasAnnotation("Entity");
    }

    public boolean isConfiguration() {
        return hasAnnotation("Configuration");
    }
}

