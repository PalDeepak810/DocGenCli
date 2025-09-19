package com.docgen.docgen_cli.exporters;

import com.docgen.docgen_cli.models.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Exports project information to professional Markdown format.
 * Generates comprehensive documentation with tables, sections, and formatting.
 */
public class MarkdownExporter {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Export project information to beautifully formatted Markdown.
     */
    public String exportToMarkdown(ProjectInfo project) {
        StringBuilder md = new StringBuilder();

        // Title and header
        md.append("# ").append(project.getName()).append(" - API Documentation\n\n");

        // Metadata section
        md.append("**Generated:** ").append(project.getAnalysisTime().format(DATE_FORMATTER)).append("  \n");
        md.append("**Version:** ").append(project.getVersion()).append("  \n");
        if (project.getDescription() != null) {
            md.append("**Description:** ").append(project.getDescription()).append("  \n");
        }
        md.append("**Generator:** DocGen CLI v0.1.0  \n\n");

        // Table of Contents
        md.append("## 📚 Table of Contents\n\n");
        md.append("- [📊 Project Overview](#project-overview)\n");
        if (!project.getControllers().isEmpty()) {
            md.append("- [🎮 Controllers](#controllers)\n");
        }
        if (!project.getServices().isEmpty()) {
            md.append("- [⚙️ Services](#services)\n");
        }
        if (!project.getEntities().isEmpty()) {
            md.append("- [📋 Entities](#entities)\n");
        }
        if (!project.getEndpoints().isEmpty()) {
            md.append("- [🌐 REST API Endpoints](#rest-api-endpoints)\n");
        }
        md.append("- [📚 All Classes](#all-classes)\n\n");

        // Project overview
        md.append("## 📊 Project Overview\n\n");
        md.append("| Metric | Count | Status |\n");
        md.append("|--------|-------|--------|\n");
        md.append("| **Total Classes** | ").append(project.getTotalClassCount()).append(" | ").append(getStatusIcon(project.getTotalClassCount())).append(" |\n");
        md.append("| **Controllers** | ").append(project.getControllerCount()).append(" | ").append(getStatusIcon(project.getControllerCount())).append(" |\n");
        md.append("| **Services** | ").append(project.getServiceCount()).append(" | ").append(getStatusIcon(project.getServiceCount())).append(" |\n");
        md.append("| **Repositories** | ").append(project.getRepositoryCount()).append(" | ").append(getStatusIcon(project.getRepositoryCount())).append(" |\n");
        md.append("| **Entities** | ").append(project.getEntityCount()).append(" | ").append(getStatusIcon(project.getEntityCount())).append(" |\n");
        md.append("| **REST Endpoints** | ").append(project.getEndpointCount()).append(" | ").append(getStatusIcon(project.getEndpointCount())).append(" |\n");
        md.append("| **Spring Boot** | - | ").append(project.isSpringBootProject() ? "✅ Yes" : "❌ No").append(" |\n\n");

        // Architecture summary - SIMPLIFIED to avoid string literal issues
        if (project.isSpringBootProject()) {
            md.append("### 🏗️ Architecture Pattern\n\n");
            md.append("This project follows **Spring Boot's layered architecture**:\n\n");
            md.append("- **Controllers**: REST API Layer (HTTP endpoints)\n");
            md.append("- **Services**: Business Logic Layer (business rules)\n");
            md.append("- **Repositories**: Data Access Layer (database operations)\n");
            md.append("- **Entities**: Data Model Layer (domain objects)\n\n");
        }

        // Controllers section
        if (!project.getControllers().isEmpty()) {
            md.append("## 🎮 Controllers\n\n");
            md.append("REST controllers handle HTTP requests and responses.\n\n");
            for (ClassInfo controller : project.getControllers()) {
                exportController(md, controller);
            }
        }

        // Services section
        if (!project.getServices().isEmpty()) {
            md.append("## ⚙️ Services\n\n");
            md.append("Service layer contains business logic and coordinates between controllers and repositories.\n\n");
            for (ClassInfo service : project.getServices()) {
                exportService(md, service);
            }
        }

        // Entities section
        if (!project.getEntities().isEmpty()) {
            md.append("## 📋 Entities\n\n");
            md.append("Entity classes represent data models and database tables.\n\n");
            for (ClassInfo entity : project.getEntities()) {
                exportEntity(md, entity);
            }
        }

        // REST Endpoints section
        if (!project.getEndpoints().isEmpty()) {
            md.append("## 🌐 REST API Endpoints\n\n");
            md.append("Complete list of available REST endpoints.\n\n");
            exportEndpoints(md, project.getEndpoints());
        }

        // All Classes section
        md.append("## 📚 All Classes\n\n");
        md.append("Complete overview of all classes in the project.\n\n");
        md.append("| Class | Package | Type | Methods | Fields | Description |\n");
        md.append("|-------|---------|------|---------|--------|--------------|\n");
        for (ClassInfo cls : project.getClasses()) {
            String type = getClassType(cls);
            md.append("| **").append(cls.getName()).append("** | ");
            md.append("`").append(cls.getPackageName()).append("` | ");
            md.append(type).append(" | ");
            md.append(cls.getMethods().size()).append(" | ");
            md.append(cls.getFields().size()).append(" | ");
            md.append(cls.getJavadoc() != null ? truncateText(cls.getJavadoc(), 50) : "*No description*").append(" |\n");
        }
        md.append("\n");

        // Footer
        md.append("---\n\n");
        md.append("**📋 Documentation Statistics:**\n");
        md.append("- Total Lines: ").append(countLines(md.toString())).append("\n");
        md.append("- Classes: ").append(project.getTotalClassCount()).append("\n");
        md.append("- Endpoints: ").append(project.getEndpointCount()).append("\n\n");

        md.append("*Generated by **DocGen CLI** - AI-Powered Documentation Generator*  \n");
        md.append("*🚀 Analyze • 📝 Document • 🎯 Deploy*\n");

        return md.toString();
    }

    private void exportController(StringBuilder md, ClassInfo controller) {
        md.append("### ").append(controller.getName()).append("\n\n");
        md.append("**Package:** `").append(controller.getPackageName()).append("`\n\n");

        if (controller.getJavadoc() != null && !controller.getJavadoc().trim().isEmpty()) {
            String firstLine = controller.getJavadoc().trim().split("\n")[0];
            md.append("**Description:** ").append(firstLine).append("\n\n");
        }

        // Controller endpoints table
        md.append("#### 🌐 Methods\n\n");
        md.append("| Method | Description | Parameters |\n");
        md.append("|--------|-------------|------------|\n");

        for (MethodInfo method : controller.getMethods()) {
            if (!method.getName().equals("<init>")) { // Skip constructors
                md.append("| **").append(method.getName()).append("** | ");
                md.append(method.getJavadoc() != null ? truncateText(method.getJavadoc(), 40) : "*No description*").append(" | ");
                if (method.getParameters().isEmpty()) {
                    md.append("None");
                } else {
                    // FIXED: Use proper string concatenation instead of stream collectors
                    StringBuilder params = new StringBuilder();
                    for (int i = 0; i < method.getParameters().size(); i++) {
                        if (i > 0) params.append(", ");
                        ParameterInfo param = method.getParameters().get(i);
                        params.append("`").append(param.getType()).append(" ").append(param.getName()).append("`");
                    }
                    md.append(params.toString());
                }
                md.append(" |\n");
            }
        }
        md.append("\n");
    }

    private void exportService(StringBuilder md, ClassInfo service) {
        md.append("### ").append(service.getName()).append("\n\n");
        md.append("**Package:** `").append(service.getPackageName()).append("`\n\n");

        if (service.getJavadoc() != null && !service.getJavadoc().trim().isEmpty()) {
            String firstLine = service.getJavadoc().trim().split("\n")[0];
            md.append("**Purpose:** ").append(firstLine).append("\n\n");
        }

        // Business methods (exclude getters/setters/constructors) - FIXED: No streams
        md.append("#### 🔧 Business Methods\n\n");
        md.append("| Method | Return Type | Description |\n");
        md.append("|--------|-------------|-------------|\n");

        for (MethodInfo method : service.getMethods()) {
            if (!method.getName().equals("<init>") && !method.isGetter() && !method.isSetter()) {
                md.append("| **").append(method.getName()).append("** | ");
                md.append("`").append(method.getReturnType()).append("` | ");
                md.append(method.getJavadoc() != null ? truncateText(method.getJavadoc(), 50) : "*No description*").append(" |\n");
            }
        }
        md.append("\n");
    }

    private void exportEntity(StringBuilder md, ClassInfo entity) {
        md.append("### ").append(entity.getName()).append("\n\n");
        md.append("**Package:** `").append(entity.getPackageName()).append("`\n\n");

        if (entity.getJavadoc() != null && !entity.getJavadoc().trim().isEmpty()) {
            String firstLine = entity.getJavadoc().trim().split("\n")[0];
            md.append("**Description:** ").append(firstLine).append("\n\n");
        }

        // Entity fields
        if (!entity.getFields().isEmpty()) {
            md.append("#### 📊 Fields\n\n");
            md.append("| Field | Type | Description |\n");
            md.append("|-------|------|-------------|\n");
            for (FieldInfo field : entity.getFields()) {
                md.append("| ").append(field.getName()).append(" | ");
                md.append("`").append(field.getType()).append("` | ");
                md.append(inferFieldDescription(field.getName())).append(" |\n");
            }
            md.append("\n");
        }
    }

    private void exportEndpoints(StringBuilder md, List<EndpointInfo> endpoints) {
        md.append("| HTTP Method | Endpoint | Controller | Handler Method |\n");
        md.append("|-------------|----------|------------|----------------|\n");

        for (EndpointInfo endpoint : endpoints) {
            md.append("| **").append(endpoint.getHttpMethod()).append("** | ");
            md.append("`").append(endpoint.getPath()).append("` | ");
            md.append(endpoint.getControllerName()).append(" | ");
            md.append("`").append(endpoint.getMethodName()).append("()` |\n");
        }
        md.append("\n");
    }

    private String getClassType(ClassInfo cls) {
        if (cls.isController()) return "🎮 Controller";
        if (cls.isService()) return "⚙️ Service";
        if (cls.isRepository()) return "🗄️ Repository";
        if (cls.isEntity()) return "📋 Entity";
        if (cls.isConfiguration()) return "⚙️ Configuration";
        if (cls.isInterface()) return "📄 Interface";
        if (cls.isEnum()) return "📝 Enum";
        return "📦 Class";
    }

    private String getStatusIcon(int count) {
        if (count == 0) return "⚪ None";
        if (count < 3) return "🟡 Few";
        if (count < 10) return "🟢 Good";
        return "🔵 Many";
    }

    private String truncateText(String text, int maxLength) {
        if (text == null || text.trim().isEmpty()) return "*No description*";
        String cleaned = text.replaceAll("\\s+", " ").trim();
        if (cleaned.length() <= maxLength) return cleaned;
        return cleaned.substring(0, maxLength) + "...";
    }

    private String inferFieldDescription(String fieldName) {
        if (fieldName == null) return "*Unknown field*";

        String lowerName = fieldName.toLowerCase();
        if (lowerName.equals("id")) return "Unique identifier";
        if (lowerName.equals("name")) return "Name field";
        if (lowerName.equals("email")) return "Email address";
        if (lowerName.contains("phone")) return "Phone number";
        if (lowerName.contains("created")) return "Creation timestamp";
        if (lowerName.contains("updated")) return "Last update timestamp";
        if (lowerName.contains("password")) return "Password hash";
        return "*Auto-detected field*";
    }

    private int countLines(String text) {
        if (text == null || text.isEmpty()) return 0;
        return text.split("\n").length;
    }
}
