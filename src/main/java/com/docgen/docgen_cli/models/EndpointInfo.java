package com.docgen.docgen_cli.models;


import java.util.ArrayList;
import java.util.List;

public class EndpointInfo {
    private String controllerName;
    private String methodName;
    private String httpMethod;
    private String path;
    private String description;
    private final List<ParameterInfo> parameters = new ArrayList<>();
    private String returnType;

    public String getControllerName() { return controllerName; }
    public void setControllerName(String controllerName) { this.controllerName = controllerName; }

    public String getMethodName() { return methodName; }
    public void setMethodName(String methodName) { this.methodName = methodName; }

    public String getHttpMethod() { return httpMethod; }
    public void setHttpMethod(String httpMethod) { this.httpMethod = httpMethod; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<ParameterInfo> getParameters() { return parameters; }

    public String getReturnType() { return returnType; }
    public void setReturnType(String returnType) { this.returnType = returnType; }

    public void addParameter(ParameterInfo parameter) { parameters.add(parameter); }
}
