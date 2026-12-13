package com.hypercube.workshop.midiworkshop.api.aot;

import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Registers reflection hints for the model classes deserialized by Jackson at runtime.
 * <p>
 * The YAML configuration files are mapped to plain Java beans and records. Spring AOT
 * cannot infer these types because the mappers are built programmatically, so every
 * class of the given packages is registered for reflection.
 */
public final class ReflectionHintsSupport {
    private ReflectionHintsSupport() {
    }

    public static void registerPackage(RuntimeHints hints, ClassLoader classLoader, String packageName) {
        String packagePath = packageName.replace('.', '/');
        var resolver = new PathMatchingResourcePatternResolver(classLoader);
        Set<String> classNames = new LinkedHashSet<>();
        try {
            for (Resource resource : resolver.getResources("classpath*:" + packagePath + "/**/*.class")) {
                String url = resource.getURL().toString();
                int index = url.indexOf(packagePath);
                if (index < 0) {
                    continue;
                }
                String className = url.substring(index, url.length() - ".class".length())
                        .replace('/', '.');
                if (className.endsWith("package-info") || className.endsWith("module-info")) {
                    continue;
                }
                classNames.add(className);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Unable to scan package " + packageName, e);
        }
        for (String className : classNames) {            try {
                Class<?> type = Class.forName(className, false, classLoader);
                if (type.isInterface() || type.isAnnotation() || type.isEnum()) {
                    continue;
                }
                hints.reflection()
                        .registerType(type,
                                MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                                MemberCategory.INVOKE_DECLARED_METHODS,
                                MemberCategory.ACCESS_DECLARED_FIELDS);
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("Unable to load class " + className, e);
            }
        }
    }
}
