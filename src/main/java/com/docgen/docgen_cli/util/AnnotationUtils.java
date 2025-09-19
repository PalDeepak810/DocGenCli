package com.docgen.docgen_cli.util;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.annotation.Annotation;
import java.lang.annotation.Documented;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Comprehensive annotation processing utilities for DocGenCLI documentation generation.
 * This class provides advanced annotation analysis with reflection capabilities,
 * metadata extraction, inheritance resolution, and specialized methods for
 * documentation processing and code analysis.
 *
 * Features:
 * - Advanced annotation discovery and analysis
 * - Reflection-based metadata extraction
 * - Annotation inheritance and composition handling
 * - Documentation annotation processing
 * - Custom annotation validation and parsing
 * - Performance-optimized annotation caching
 * - Multi-level annotation hierarchy traversal
 * - Annotation value extraction and transformation
 * - Spring/Jakarta annotation support
 * - Custom annotation framework integration
 * - Annotation-based configuration processing
 * - Code generation metadata extraction
 *
 * @author DocGenCLI Team
 * @version 3.0.0
 */
public final class AnnotationUtils {

    private static final Logger logger = LoggerFactory.getLogger(AnnotationUtils.class);

    // === CONSTANTS ===

    // Common Spring annotations
    public static final String SPRING_COMPONENT = "org.springframework.stereotype.Component";
    public static final String SPRING_SERVICE = "org.springframework.stereotype.Service";
    public static final String SPRING_REPOSITORY = "org.springframework.stereotype.Repository";
    public static final String SPRING_CONTROLLER = "org.springframework.stereotype.Controller";
    public static final String SPRING_REST_CONTROLLER = "org.springframework.web.bind.annotation.RestController";
    public static final String SPRING_AUTOWIRED = "org.springframework.beans.factory.annotation.Autowired";
    public static final String SPRING_VALUE = "org.springframework.beans.factory.annotation.Value";
    public static final String SPRING_REQUEST_MAPPING = "org.springframework.web.bind.annotation.RequestMapping";
    public static final String SPRING_GET_MAPPING = "org.springframework.web.bind.annotation.GetMapping";
    public static final String SPRING_POST_MAPPING = "org.springframework.web.bind.annotation.PostMapping";
    public static final String SPRING_PUT_MAPPING = "org.springframework.web.bind.annotation.PutMapping";
    public static final String SPRING_DELETE_MAPPING = "org.springframework.web.bind.annotation.DeleteMapping";

    // Common Jakarta/JEE annotations
    public static final String JAKARTA_INJECT = "jakarta.inject.Inject";
    public static final String JAKARTA_SINGLETON = "jakarta.inject.Singleton";
    public static final String JAKARTA_NAMED = "jakarta.inject.Named";
    public static final String JAKARTA_ENTITY = "jakarta.persistence.Entity";
    public static final String JAKARTA_TABLE = "jakarta.persistence.Table";
    public static final String JAKARTA_COLUMN = "jakarta.persistence.Column";
    public static final String JAKARTA_ID = "jakarta.persistence.Id";

    // Common validation annotations
    public static final String VALIDATION_NOT_NULL = "jakarta.validation.constraints.NotNull";
    public static final String VALIDATION_NOT_EMPTY = "jakarta.validation.constraints.NotEmpty";
    public static final String VALIDATION_NOT_BLANK = "jakarta.validation.constraints.NotBlank";
    public static final String VALIDATION_SIZE = "jakarta.validation.constraints.Size";
    public static final String VALIDATION_MIN = "jakarta.validation.constraints.Min";
    public static final String VALIDATION_MAX = "jakarta.validation.constraints.Max";
    public static final String VALIDATION_EMAIL = "jakarta.validation.constraints.Email";
    public static final String VALIDATION_PATTERN = "jakarta.validation.constraints.Pattern";

    // Documentation annotations
    public static final String DOC_API = "io.swagger.v3.oas.annotations.Operation";
    public static final String DOC_API_RESPONSE = "io.swagger.v3.oas.annotations.responses.ApiResponse";
    public static final String DOC_PARAMETER = "io.swagger.v3.oas.annotations.Parameter";
    public static final String DOC_TAG = "io.swagger.v3.oas.annotations.tags.Tag";

    // Performance caching
    private static final Map<String, Map<Class<? extends Annotation>, Annotation>> annotationCache =
            new ConcurrentHashMap<>();
    private static final Map<String, Set<Class<? extends Annotation>>> typeAnnotationCache =
            new ConcurrentHashMap<>();
    private static final Map<String, Boolean> annotationPresenceCache =
            new ConcurrentHashMap<>();

    // Annotation filters
    private static final Set<Class<? extends Annotation>> FRAMEWORK_ANNOTATIONS = Set.of(
            Override.class, Deprecated.class, SuppressWarnings.class,
            FunctionalInterface.class, SafeVarargs.class
    );

    // Private constructor to prevent instantiation
    private AnnotationUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // === BASIC ANNOTATION OPERATIONS ===

    /**
     * Check if element has specified annotation
     */
    public static boolean hasAnnotation(AnnotatedElement element, Class<? extends Annotation> annotationType) {
        if (element == null || annotationType == null) {
            return false;
        }

        String cacheKey = generateCacheKey(element, annotationType);
        Boolean cached = annotationPresenceCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        boolean present = element.isAnnotationPresent(annotationType);
        annotationPresenceCache.put(cacheKey, present);

        return present;
    }

    /**
     * Check if element has annotation by name (handles missing classes gracefully)
     */
    public static boolean hasAnnotationByName(AnnotatedElement element, String annotationName) {
        if (element == null || StringUtils.isEmpty(annotationName)) {
            return false;
        }

        try {
            Class<? extends Annotation> annotationType =
                    (Class<? extends Annotation>) Class.forName(annotationName);
            return hasAnnotation(element, annotationType);
        } catch (ClassNotFoundException e) {
            logger.debug("Annotation class not found: {}", annotationName);
            return false;
        } catch (ClassCastException e) {
            logger.warn("Class is not an annotation: {}", annotationName);
            return false;
        }
    }

    /**
     * Get annotation from element
     */
    public static <T extends Annotation> T getAnnotation(AnnotatedElement element, Class<T> annotationType) {
        if (element == null || annotationType == null) {
            return null;
        }

        return element.getAnnotation(annotationType);
    }

    /**
     * Get annotation by name (handles missing classes gracefully)
     */
    public static Annotation getAnnotationByName(AnnotatedElement element, String annotationName) {
        if (element == null || StringUtils.isEmpty(annotationName)) {
            return null;
        }

        try {
            Class<? extends Annotation> annotationType =
                    (Class<? extends Annotation>) Class.forName(annotationName);
            return getAnnotation(element, annotationType);
        } catch (ClassNotFoundException e) {
            logger.debug("Annotation class not found: {}", annotationName);
            return null;
        } catch (ClassCastException e) {
            logger.warn("Class is not an annotation: {}", annotationName);
            return null;
        }
    }

    /**
     * Get all annotations from element
     */
    public static Annotation[] getAllAnnotations(AnnotatedElement element) {
        if (element == null) {
            return new Annotation[0];
        }

        return element.getAnnotations();
    }

    /**
     * Get all declared annotations from element (excludes inherited)
     */
    public static Annotation[] getDeclaredAnnotations(AnnotatedElement element) {
        if (element == null) {
            return new Annotation[0];
        }

        return element.getDeclaredAnnotations();
    }

    // === ANNOTATION DISCOVERY ===

    /**
     * Find all annotations of specified type in class hierarchy
     */
    public static <T extends Annotation> List<T> findAnnotations(Class<?> clazz, Class<T> annotationType) {
        if (clazz == null || annotationType == null) {
            return Collections.emptyList();
        }

        List<T> annotations = new ArrayList<>();
        Class<?> currentClass = clazz;

        while (currentClass != null && currentClass != Object.class) {
            T annotation = currentClass.getAnnotation(annotationType);
            if (annotation != null) {
                annotations.add(annotation);
            }

            // Check interfaces
            for (Class<?> iface : currentClass.getInterfaces()) {
                annotations.addAll(findAnnotations(iface, annotationType));
            }

            currentClass = currentClass.getSuperclass();
        }

        return annotations;
    }

    /**
     * Find all annotations matching predicate in class hierarchy
     */
    public static List<Annotation> findAnnotations(Class<?> clazz, Predicate<Annotation> predicate) {
        if (clazz == null || predicate == null) {
            return Collections.emptyList();
        }

        List<Annotation> annotations = new ArrayList<>();
        Class<?> currentClass = clazz;

        while (currentClass != null && currentClass != Object.class) {
            for (Annotation annotation : currentClass.getDeclaredAnnotations()) {
                if (predicate.test(annotation)) {
                    annotations.add(annotation);
                }
            }

            // Check interfaces
            for (Class<?> iface : currentClass.getInterfaces()) {
                annotations.addAll(findAnnotations(iface, predicate));
            }

            currentClass = currentClass.getSuperclass();
        }

        return annotations;
    }

    /**
     * Find all methods with specified annotation
     */
    public static List<Method> findAnnotatedMethods(Class<?> clazz, Class<? extends Annotation> annotationType) {
        if (clazz == null || annotationType == null) {
            return Collections.emptyList();
        }

        List<Method> annotatedMethods = new ArrayList<>();
        Class<?> currentClass = clazz;

        while (currentClass != null && currentClass != Object.class) {
            for (Method method : currentClass.getDeclaredMethods()) {
                if (hasAnnotation(method, annotationType)) {
                    annotatedMethods.add(method);
                }
            }

            currentClass = currentClass.getSuperclass();
        }

        return annotatedMethods;
    }

    /**
     * Find all fields with specified annotation
     */
    public static List<Field> findAnnotatedFields(Class<?> clazz, Class<? extends Annotation> annotationType) {
        if (clazz == null || annotationType == null) {
            return Collections.emptyList();
        }

        List<Field> annotatedFields = new ArrayList<>();
        Class<?> currentClass = clazz;

        while (currentClass != null && currentClass != Object.class) {
            for (Field field : currentClass.getDeclaredFields()) {
                if (hasAnnotation(field, annotationType)) {
                    annotatedFields.add(field);
                }
            }

            currentClass = currentClass.getSuperclass();
        }

        return annotatedFields;
    }

    /**
     * Find all constructors with specified annotation
     */
    public static List<Constructor<?>> findAnnotatedConstructors(Class<?> clazz, Class<? extends Annotation> annotationType) {
        if (clazz == null || annotationType == null) {
            return Collections.emptyList();
        }

        List<Constructor<?>> annotatedConstructors = new ArrayList<>();

        for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
            if (hasAnnotation(constructor, annotationType)) {
                annotatedConstructors.add(constructor);
            }
        }

        return annotatedConstructors;
    }

    /**
     * Get all unique annotation types present on element
     */
    public static Set<Class<? extends Annotation>> getAnnotationTypes(AnnotatedElement element) {
        if (element == null) {
            return Collections.emptySet();
        }

        String cacheKey = generateElementCacheKey(element);
        Set<Class<? extends Annotation>> cached = typeAnnotationCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        Set<Class<? extends Annotation>> types = Stream.of(element.getAnnotations())
                .map(Annotation::annotationType)
                .collect(Collectors.toSet());

        typeAnnotationCache.put(cacheKey, types);

        return types;
    }

    // === ANNOTATION VALUE EXTRACTION ===

    /**
     * Get annotation attribute value
     */
    public static Object getAnnotationValue(Annotation annotation, String attributeName) {
        if (annotation == null || StringUtils.isEmpty(attributeName)) {
            return null;
        }

        try {
            Method method = annotation.annotationType().getMethod(attributeName);
            method.setAccessible(true);
            return method.invoke(annotation);
        } catch (Exception e) {
            logger.debug("Failed to get annotation value for attribute '{}' on annotation '{}'",
                    attributeName, annotation.annotationType().getSimpleName(), e);
            return null;
        }
    }

    /**
     * Get annotation attribute value with default
     */
    public static <T> T getAnnotationValue(Annotation annotation, String attributeName, T defaultValue) {
        Object value = getAnnotationValue(annotation, attributeName);

        if (value == null) {
            return defaultValue;
        }

        try {
            return (T) value;
        } catch (ClassCastException e) {
            logger.warn("Failed to cast annotation value to expected type", e);
            return defaultValue;
        }
    }

    /**
     * Get string value from annotation attribute
     */
    public static String getAnnotationStringValue(Annotation annotation, String attributeName) {
        return getAnnotationStringValue(annotation, attributeName, StringUtils.EMPTY);
    }

    /**
     * Get string value from annotation attribute with default
     */
    public static String getAnnotationStringValue(Annotation annotation, String attributeName, String defaultValue) {
        Object value = getAnnotationValue(annotation, attributeName);

        if (value == null) {
            return defaultValue;
        }

        if (value instanceof String) {
            return (String) value;
        } else if (value instanceof String[]) {
            String[] array = (String[]) value;
            return array.length > 0 ? array[0] : defaultValue;
        } else {
            return value.toString();
        }
    }

    /**
     * Get string array from annotation attribute
     */
    public static String[] getAnnotationStringArray(Annotation annotation, String attributeName) {
        Object value = getAnnotationValue(annotation, attributeName);

        if (value == null) {
            return new String[0];
        }

        if (value instanceof String[]) {
            return (String[]) value;
        } else if (value instanceof String) {
            return new String[]{(String) value};
        } else {
            return new String[]{value.toString()};
        }
    }

    /**
     * Get boolean value from annotation attribute
     */
    public static boolean getAnnotationBooleanValue(Annotation annotation, String attributeName) {
        return getAnnotationBooleanValue(annotation, attributeName, false);
    }

    /**
     * Get boolean value from annotation attribute with default
     */
    public static boolean getAnnotationBooleanValue(Annotation annotation, String attributeName, boolean defaultValue) {
        Object value = getAnnotationValue(annotation, attributeName);

        if (value == null) {
            return defaultValue;
        }

        if (value instanceof Boolean) {
            return (Boolean) value;
        } else {
            return Boolean.parseBoolean(value.toString());
        }
    }

    /**
     * Get integer value from annotation attribute
     */
    public static int getAnnotationIntValue(Annotation annotation, String attributeName) {
        return getAnnotationIntValue(annotation, attributeName, 0);
    }

    /**
     * Get integer value from annotation attribute with default
     */
    public static int getAnnotationIntValue(Annotation annotation, String attributeName, int defaultValue) {
        Object value = getAnnotationValue(annotation, attributeName);

        if (value == null) {
            return defaultValue;
        }

        if (value instanceof Integer) {
            return (Integer) value;
        } else {
            try {
                return Integer.parseInt(value.toString());
            } catch (NumberFormatException e) {
                logger.warn("Failed to parse integer value from annotation: {}", value);
                return defaultValue;
            }
        }
    }

    /**
     * Get all annotation attributes as map
     */
    public static Map<String, Object> getAnnotationAttributes(Annotation annotation) {
        if (annotation == null) {
            return Collections.emptyMap();
        }

        Map<String, Object> attributes = new HashMap<>();

        for (Method method : annotation.annotationType().getDeclaredMethods()) {
            if (method.getParameterCount() == 0) {
                try {
                    method.setAccessible(true);
                    Object value = method.invoke(annotation);
                    attributes.put(method.getName(), value);
                } catch (Exception e) {
                    logger.debug("Failed to get annotation attribute: {}", method.getName(), e);
                }
            }
        }

        return attributes;
    }

    // === ANNOTATION INHERITANCE ===

    /**
     * Check if annotation type is inherited
     */
    public static boolean isInherited(Class<? extends Annotation> annotationType) {
        if (annotationType == null) {
            return false;
        }

        return annotationType.isAnnotationPresent(Inherited.class);
    }

    /**
     * Check if annotation type is documented
     */
    public static boolean isDocumented(Class<? extends Annotation> annotationType) {
        if (annotationType == null) {
            return false;
        }

        return annotationType.isAnnotationPresent(Documented.class);
    }

    /**
     * Get annotation retention policy
     */
    public static String getRetentionPolicy(Class<? extends Annotation> annotationType) {
        if (annotationType == null) {
            return "UNKNOWN";
        }

        Retention retention = annotationType.getAnnotation(Retention.class);
        return retention != null ? retention.value().name() : "CLASS"; // Default retention
    }

    /**
     * Get annotation target types
     */
    public static Set<String> getTargetTypes(Class<? extends Annotation> annotationType) {
        if (annotationType == null) {
            return Collections.emptySet();
        }

        Target target = annotationType.getAnnotation(Target.class);
        if (target == null) {
            return Set.of("TYPE", "FIELD", "METHOD", "PARAMETER", "CONSTRUCTOR", "LOCAL_VARIABLE", "ANNOTATION_TYPE", "PACKAGE");
        }

        return Stream.of(target.value())
                .map(Enum::name)
                .collect(Collectors.toSet());
    }

    /**
     * Find annotation in inheritance hierarchy
     */
    public static <T extends Annotation> T findAnnotationInHierarchy(Class<?> clazz, Class<T> annotationType) {
        if (clazz == null || annotationType == null) {
            return null;
        }

        // Check current class
        T annotation = clazz.getAnnotation(annotationType);
        if (annotation != null) {
            return annotation;
        }

        // Check superclasses if annotation is inherited
        if (isInherited(annotationType)) {
            Class<?> superClass = clazz.getSuperclass();
            while (superClass != null && superClass != Object.class) {
                annotation = superClass.getAnnotation(annotationType);
                if (annotation != null) {
                    return annotation;
                }
                superClass = superClass.getSuperclass();
            }
        }

        // Check interfaces
        for (Class<?> iface : clazz.getInterfaces()) {
            annotation = findAnnotationInHierarchy(iface, annotationType);
            if (annotation != null) {
                return annotation;
            }
        }

        return null;
    }

    // === SPRING ANNOTATION UTILITIES ===

    /**
     * Check if class is a Spring component
     */
    public static boolean isSpringComponent(Class<?> clazz) {
        return hasAnnotationByName(clazz, SPRING_COMPONENT) ||
                hasAnnotationByName(clazz, SPRING_SERVICE) ||
                hasAnnotationByName(clazz, SPRING_REPOSITORY) ||
                hasAnnotationByName(clazz, SPRING_CONTROLLER) ||
                hasAnnotationByName(clazz, SPRING_REST_CONTROLLER);
    }

    /**
     * Get Spring component type
     */
    public static String getSpringComponentType(Class<?> clazz) {
        if (hasAnnotationByName(clazz, SPRING_REST_CONTROLLER)) {
            return "RestController";
        } else if (hasAnnotationByName(clazz, SPRING_CONTROLLER)) {
            return "Controller";
        } else if (hasAnnotationByName(clazz, SPRING_SERVICE)) {
            return "Service";
        } else if (hasAnnotationByName(clazz, SPRING_REPOSITORY)) {
            return "Repository";
        } else if (hasAnnotationByName(clazz, SPRING_COMPONENT)) {
            return "Component";
        } else {
            return null;
        }
    }

    /**
     * Get Spring request mapping information
     */
    public static Map<String, Object> getSpringRequestMapping(Method method) {
        Map<String, Object> mapping = new HashMap<>();

        // Check for @RequestMapping
        Annotation requestMapping = getAnnotationByName(method, SPRING_REQUEST_MAPPING);
        if (requestMapping != null) {
            mapping.put("method", "RequestMapping");
            mapping.put("path", getAnnotationStringArray(requestMapping, "value"));
            mapping.put("httpMethod", getAnnotationValue(requestMapping, "method"));
            mapping.put("consumes", getAnnotationStringArray(requestMapping, "consumes"));
            mapping.put("produces", getAnnotationStringArray(requestMapping, "produces"));
            return mapping;
        }

        // Check for specific HTTP method mappings
        String[] mappingTypes = {"GetMapping", "PostMapping", "PutMapping", "DeleteMapping"};
        String[] annotationNames = {SPRING_GET_MAPPING, SPRING_POST_MAPPING, SPRING_PUT_MAPPING, SPRING_DELETE_MAPPING};
        String[] httpMethods = {"GET", "POST", "PUT", "DELETE"};

        for (int i = 0; i < mappingTypes.length; i++) {
            Annotation annotation = getAnnotationByName(method, annotationNames[i]);
            if (annotation != null) {
                mapping.put("method", mappingTypes[i]);
                mapping.put("path", getAnnotationStringArray(annotation, "value"));
                mapping.put("httpMethod", httpMethods[i]);
                mapping.put("consumes", getAnnotationStringArray(annotation, "consumes"));
                mapping.put("produces", getAnnotationStringArray(annotation, "produces"));
                return mapping;
            }
        }

        return Collections.emptyMap();
    }

    /**
     * Get Spring bean name
     */
    public static String getSpringBeanName(Class<?> clazz) {
        // Check component annotations for value
        String[] componentAnnotations = {SPRING_COMPONENT, SPRING_SERVICE, SPRING_REPOSITORY,
                SPRING_CONTROLLER, SPRING_REST_CONTROLLER};

        for (String annotationName : componentAnnotations) {
            Annotation annotation = getAnnotationByName(clazz, annotationName);
            if (annotation != null) {
                String value = getAnnotationStringValue(annotation, "value");
                if (StringUtils.isNotEmpty(value)) {
                    return value;
                }
            }
        }

        // Default to class name with first letter lowercase
        return StringUtils.uncapitalize(clazz.getSimpleName());
    }

    // === VALIDATION ANNOTATION UTILITIES ===

    /**
     * Get validation constraints from field
     */
    public static Map<String, Object> getValidationConstraints(Field field) {
        Map<String, Object> constraints = new HashMap<>();

        // Check common validation annotations
        checkValidationAnnotation(field, VALIDATION_NOT_NULL, "notNull", constraints);
        checkValidationAnnotation(field, VALIDATION_NOT_EMPTY, "notEmpty", constraints);
        checkValidationAnnotation(field, VALIDATION_NOT_BLANK, "notBlank", constraints);
        checkValidationAnnotation(field, VALIDATION_EMAIL, "email", constraints);

        // Size constraint
        Annotation sizeAnnotation = getAnnotationByName(field, VALIDATION_SIZE);
        if (sizeAnnotation != null) {
            Map<String, Object> sizeConstraint = new HashMap<>();
            sizeConstraint.put("min", getAnnotationIntValue(sizeAnnotation, "min", 0));
            sizeConstraint.put("max", getAnnotationIntValue(sizeAnnotation, "max", Integer.MAX_VALUE));
            constraints.put("size", sizeConstraint);
        }

        // Min/Max constraints
        Annotation minAnnotation = getAnnotationByName(field, VALIDATION_MIN);
        if (minAnnotation != null) {
            constraints.put("min", getAnnotationValue(minAnnotation, "value"));
        }

        Annotation maxAnnotation = getAnnotationByName(field, VALIDATION_MAX);
        if (maxAnnotation != null) {
            constraints.put("max", getAnnotationValue(maxAnnotation, "value"));
        }

        // Pattern constraint
        Annotation patternAnnotation = getAnnotationByName(field, VALIDATION_PATTERN);
        if (patternAnnotation != null) {
            Map<String, Object> patternConstraint = new HashMap<>();
            patternConstraint.put("regexp", getAnnotationStringValue(patternAnnotation, "regexp"));
            patternConstraint.put("message", getAnnotationStringValue(patternAnnotation, "message"));
            constraints.put("pattern", patternConstraint);
        }

        return constraints;
    }

    /**
     * Check if field has validation constraints
     */
    public static boolean hasValidationConstraints(Field field) {
        return hasAnnotationByName(field, VALIDATION_NOT_NULL) ||
                hasAnnotationByName(field, VALIDATION_NOT_EMPTY) ||
                hasAnnotationByName(field, VALIDATION_NOT_BLANK) ||
                hasAnnotationByName(field, VALIDATION_SIZE) ||
                hasAnnotationByName(field, VALIDATION_MIN) ||
                hasAnnotationByName(field, VALIDATION_MAX) ||
                hasAnnotationByName(field, VALIDATION_EMAIL) ||
                hasAnnotationByName(field, VALIDATION_PATTERN);
    }

    // === JPA/PERSISTENCE ANNOTATION UTILITIES ===

    /**
     * Check if class is a JPA entity
     */
    public static boolean isJpaEntity(Class<?> clazz) {
        return hasAnnotationByName(clazz, JAKARTA_ENTITY) ||
                hasAnnotationByName(clazz, "javax.persistence.Entity");
    }

    /**
     * Get JPA table information
     */
    public static Map<String, Object> getJpaTableInfo(Class<?> clazz) {
        Map<String, Object> tableInfo = new HashMap<>();

        // Check Jakarta EE annotation first
        Annotation tableAnnotation = getAnnotationByName(clazz, JAKARTA_TABLE);
        if (tableAnnotation == null) {
            // Fallback to older javax.persistence
            tableAnnotation = getAnnotationByName(clazz, "javax.persistence.Table");
        }

        if (tableAnnotation != null) {
            tableInfo.put("name", getAnnotationStringValue(tableAnnotation, "name", clazz.getSimpleName()));
            tableInfo.put("schema", getAnnotationStringValue(tableAnnotation, "schema"));
            tableInfo.put("catalog", getAnnotationStringValue(tableAnnotation, "catalog"));
        } else {
            // Default table name is class name
            tableInfo.put("name", clazz.getSimpleName());
        }

        return tableInfo;
    }

    /**
     * Get JPA column information from field
     */
    public static Map<String, Object> getJpaColumnInfo(Field field) {
        Map<String, Object> columnInfo = new HashMap<>();

        // Check Jakarta EE annotation first
        Annotation columnAnnotation = getAnnotationByName(field, JAKARTA_COLUMN);
        if (columnAnnotation == null) {
            // Fallback to older javax.persistence
            columnAnnotation = getAnnotationByName(field, "javax.persistence.Column");
        }

        if (columnAnnotation != null) {
            columnInfo.put("name", getAnnotationStringValue(columnAnnotation, "name", field.getName()));
            columnInfo.put("nullable", getAnnotationBooleanValue(columnAnnotation, "nullable", true));
            columnInfo.put("unique", getAnnotationBooleanValue(columnAnnotation, "unique", false));
            columnInfo.put("length", getAnnotationIntValue(columnAnnotation, "length", 255));
            columnInfo.put("precision", getAnnotationIntValue(columnAnnotation, "precision", 0));
            columnInfo.put("scale", getAnnotationIntValue(columnAnnotation, "scale", 0));
        } else {
            // Default column name is field name
            columnInfo.put("name", field.getName());
            columnInfo.put("nullable", true);
            columnInfo.put("unique", false);
        }

        // Check for ID annotation
        boolean isId = hasAnnotationByName(field, JAKARTA_ID) ||
                hasAnnotationByName(field, "javax.persistence.Id");
        columnInfo.put("id", isId);

        return columnInfo;
    }

    // === DOCUMENTATION ANNOTATION UTILITIES ===

    /**
     * Get Swagger/OpenAPI operation information
     */
    public static Map<String, Object> getSwaggerOperationInfo(Method method) {
        Map<String, Object> operationInfo = new HashMap<>();

        Annotation operation = getAnnotationByName(method, DOC_API);
        if (operation != null) {
            operationInfo.put("summary", getAnnotationStringValue(operation, "summary"));
            operationInfo.put("description", getAnnotationStringValue(operation, "description"));
            operationInfo.put("operationId", getAnnotationStringValue(operation, "operationId"));
            operationInfo.put("tags", getAnnotationStringArray(operation, "tags"));
            operationInfo.put("deprecated", getAnnotationBooleanValue(operation, "deprecated", false));
        }

        return operationInfo;
    }

    /**
     * Get parameter documentation
     */
    public static Map<String, Object> getParameterDocumentation(Parameter parameter) {
        Map<String, Object> paramInfo = new HashMap<>();

        Annotation paramAnnotation = getAnnotationByName(parameter, DOC_PARAMETER);
        if (paramAnnotation != null) {
            paramInfo.put("name", getAnnotationStringValue(paramAnnotation, "name"));
            paramInfo.put("description", getAnnotationStringValue(paramAnnotation, "description"));
            paramInfo.put("required", getAnnotationBooleanValue(paramAnnotation, "required", false));
            paramInfo.put("deprecated", getAnnotationBooleanValue(paramAnnotation, "deprecated", false));
            paramInfo.put("example", getAnnotationStringValue(paramAnnotation, "example"));
        }

        return paramInfo;
    }

    // === ANNOTATION FILTERING AND GROUPING ===

    /**
     * Filter out framework annotations
     */
    public static List<Annotation> filterFrameworkAnnotations(Annotation[] annotations) {
        if (annotations == null) {
            return Collections.emptyList();
        }

        return Stream.of(annotations)
                .filter(annotation -> !FRAMEWORK_ANNOTATIONS.contains(annotation.annotationType()))
                .collect(Collectors.toList());
    }

    /**
     * Group annotations by package
     */
    public static Map<String, List<Annotation>> groupAnnotationsByPackage(Annotation[] annotations) {
        if (annotations == null) {
            return Collections.emptyMap();
        }

        return Stream.of(annotations)
                .collect(Collectors.groupingBy(
                        annotation -> annotation.annotationType().getPackage().getName()
                ));
    }

    /**
     * Group annotations by category
     */
    public static Map<String, List<Annotation>> groupAnnotationsByCategory(Annotation[] annotations) {
        if (annotations == null) {
            return Collections.emptyMap();
        }

        Map<String, List<Annotation>> grouped = new HashMap<>();

        for (Annotation annotation : annotations) {
            String category = categorizeAnnotation(annotation);
            grouped.computeIfAbsent(category, k -> new ArrayList<>()).add(annotation);
        }

        return grouped;
    }

    /**
     * Get documentation annotations only
     */
    public static List<Annotation> getDocumentationAnnotations(AnnotatedElement element) {
        if (element == null) {
            return Collections.emptyList();
        }

        return Stream.of(element.getAnnotations())
                .filter(annotation -> isDocumented(annotation.annotationType()))
                .collect(Collectors.toList());
    }

    // === ANNOTATION ANALYSIS ===

    /**
     * Analyze annotation usage in class
     */
    public static Map<String, Object> analyzeAnnotationUsage(Class<?> clazz) {
        if (clazz == null) {
            return Collections.emptyMap();
        }

        Map<String, Object> analysis = new HashMap<>();

        // Class-level annotations
        Annotation[] classAnnotations = clazz.getAnnotations();
        analysis.put("classAnnotationCount", classAnnotations.length);
        analysis.put("classAnnotations", Stream.of(classAnnotations)
                .map(annotation -> annotation.annotationType().getSimpleName())
                .collect(Collectors.toList()));

        // Method annotations
        Method[] methods = clazz.getDeclaredMethods();
        int methodAnnotationCount = 0;
        for (Method method : methods) {
            methodAnnotationCount += method.getAnnotations().length;
        }
        analysis.put("methodCount", methods.length);
        analysis.put("methodAnnotationCount", methodAnnotationCount);

        // Field annotations
        Field[] fields = clazz.getDeclaredFields();
        int fieldAnnotationCount = 0;
        for (Field field : fields) {
            fieldAnnotationCount += field.getAnnotations().length;
        }
        analysis.put("fieldCount", fields.length);
        analysis.put("fieldAnnotationCount", fieldAnnotationCount);

        // Constructor annotations
        Constructor<?>[] constructors = clazz.getDeclaredConstructors();
        int constructorAnnotationCount = 0;
        for (Constructor<?> constructor : constructors) {
            constructorAnnotationCount += constructor.getAnnotations().length;
        }
        analysis.put("constructorCount", constructors.length);
        analysis.put("constructorAnnotationCount", constructorAnnotationCount);

        // Framework detection
        analysis.put("isSpringComponent", isSpringComponent(clazz));
        analysis.put("isJpaEntity", isJpaEntity(clazz));

        // Total annotation count
        int totalAnnotations = classAnnotations.length + methodAnnotationCount +
                fieldAnnotationCount + constructorAnnotationCount;
        analysis.put("totalAnnotationCount", totalAnnotations);

        return analysis;
    }

    /**
     * Get annotation summary for element
     */
    public static String getAnnotationSummary(AnnotatedElement element) {
        if (element == null) {
            return "No annotations";
        }

        Annotation[] annotations = element.getAnnotations();
        if (annotations.length == 0) {
            return "No annotations";
        }

        StringBuilder summary = new StringBuilder();
        summary.append(annotations.length).append(" annotation").append(annotations.length > 1 ? "s" : "").append(": ");

        String annotationNames = Stream.of(annotations)
                .map(annotation -> annotation.annotationType().getSimpleName())
                .collect(Collectors.joining(", "));

        summary.append(annotationNames);

        return summary.toString();
    }

    // === PERFORMANCE AND CACHING ===

    /**
     * Clear annotation caches
     */
    public static void clearCaches() {
        annotationCache.clear();
        typeAnnotationCache.clear();
        annotationPresenceCache.clear();
        logger.debug("Cleared annotation utility caches");
    }

    /**
     * Get cache statistics
     */
    public static Map<String, Integer> getCacheStatistics() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("annotationCacheSize", annotationCache.size());
        stats.put("typeAnnotationCacheSize", typeAnnotationCache.size());
        stats.put("presenceCacheSize", annotationPresenceCache.size());
        return stats;
    }

    // === PRIVATE HELPER METHODS ===

    /**
     * Generate cache key for annotation presence check
     */
    private static String generateCacheKey(AnnotatedElement element, Class<? extends Annotation> annotationType) {
        return element.toString() + ":" + annotationType.getName();
    }

    /**
     * Generate cache key for element
     */
    private static String generateElementCacheKey(AnnotatedElement element) {
        return element.toString();
    }

    /**
     * Check validation annotation and add to constraints map
     */
    private static void checkValidationAnnotation(Field field, String annotationName,
                                                  String constraintName, Map<String, Object> constraints) {
        if (hasAnnotationByName(field, annotationName)) {
            constraints.put(constraintName, true);
        }
    }

    /**
     * Categorize annotation by type/purpose
     */
    private static String categorizeAnnotation(Annotation annotation) {
        String className = annotation.annotationType().getName();

        if (className.startsWith("org.springframework")) {
            return "Spring Framework";
        } else if (className.startsWith("jakarta.inject") || className.startsWith("javax.inject")) {
            return "Dependency Injection";
        } else if (className.startsWith("jakarta.persistence") || className.startsWith("javax.persistence")) {
            return "JPA/Persistence";
        } else if (className.startsWith("jakarta.validation") || className.startsWith("javax.validation")) {
            return "Validation";
        } else if (className.startsWith("io.swagger") || className.startsWith("org.springframework.web.bind.annotation")) {
            return "API Documentation";
        } else if (className.startsWith("org.junit") || className.startsWith("org.testng")) {
            return "Testing";
        } else if (className.startsWith("java.lang")) {
            return "Core Java";
        } else {
            return "Custom/Other";
        }
    }

    /**
     * Check if annotation type is commonly used for documentation
     */
    public static boolean isDocumentationAnnotation(Class<? extends Annotation> annotationType) {
        if (annotationType == null) {
            return false;
        }

        String name = annotationType.getName();
        return name.startsWith("io.swagger") ||
                name.startsWith("org.springframework.web.bind.annotation") ||
                name.contains("Api") ||
                name.contains("Doc") ||
                isDocumented(annotationType);
    }

    /**
     * Extract annotation metadata for documentation
     */
    public static Map<String, Object> extractAnnotationMetadata(Annotation annotation) {
        if (annotation == null) {
            return Collections.emptyMap();
        }

        Map<String, Object> metadata = new HashMap<>();

        Class<? extends Annotation> annotationType = annotation.annotationType();
        metadata.put("name", annotationType.getSimpleName());
        metadata.put("fullName", annotationType.getName());
        metadata.put("package", annotationType.getPackage().getName());
        metadata.put("retention", getRetentionPolicy(annotationType));
        metadata.put("targets", getTargetTypes(annotationType));
        metadata.put("inherited", isInherited(annotationType));
        metadata.put("documented", isDocumented(annotationType));
        metadata.put("category", categorizeAnnotation(annotation));
        metadata.put("attributes", getAnnotationAttributes(annotation));

        return metadata;
    }
}