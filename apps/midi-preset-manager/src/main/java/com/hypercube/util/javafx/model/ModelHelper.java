package com.hypercube.util.javafx.model;

import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeBuilder;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * This class generate an observable model from a domain model.
 * <ul>
 *     <li>In some way, we create a ViewModel in the sense of MVVM from a Domain model (POJO)</li>
 *     <li>The subclass is generated with the JDK class-file API (no bytecode library is needed)</li>
 * </ul>
 * What is this observable model ?
 * <ul>
 *     <li>All Lists are wrapped inside an {@link ObservableList}</li>
 *     <li>All fields will be bound to a JavaFX property</li>
 *     <li>We generate an observable object for each class of the domain</li>
 *     <li>The observable class inherits from the domain class</li>
 * </ul>
 */
@Slf4j
public class ModelHelper {
    private static final ClassDesc HELPER_DESC = ClassDesc.of(ModelHelper.class.getName());
    private static final MethodTypeDesc SETTER_DESC = MethodTypeDesc.of(ConstantDescs.CD_void,
            ConstantDescs.CD_Object, ConstantDescs.CD_String, ConstantDescs.CD_Object);
    private static final MethodTypeDesc CONSTRUCTOR_DESC = MethodTypeDesc.of(ConstantDescs.CD_void);

    private static final Map<String, Field> assignedFields = new HashMap<>();
    private static final Map<String, Method> propertySetters = new HashMap<>();
    private static final Map<String, Method> observableSetters = new HashMap<>();
    private static final Map<String, Field> observableProperties = new HashMap<>();
    private static final Map<Class, Class> observableModelClasses = new HashMap<>();

    /**
     * Convert a class instance to an observable one with a generated subclass. This is not recursive.
     */
    public static <T> T forgeMMVM(T model) {
        try {
            if (model == null) {
                return null;
            } else if (isObservable(model)) {
                return model; // already observable
            } else if (model instanceof String || model instanceof Boolean || model instanceof Integer || model instanceof Long || model instanceof Float || model instanceof Double || model.getClass()
                    .isEnum() || model instanceof File) {
                return model;
            }
            Class<T> modelClass = (Class<T>) model.getClass();
            Class<T> observableModelClass = observableModelClasses.get(modelClass);
            if (observableModelClass == null) {
                if (!hasDefaultConstructor(modelClass)) {
                    throw new ModelHelperException("No default constructor for class " + modelClass.getName());
                }
                observableModelClass = forgeObservableClass(modelClass);
                observableModelClasses.put(modelClass, observableModelClass);
            }
            T observableModel = observableModelClass.getDeclaredConstructor()
                    .newInstance();
            // copy all the fields values from the non-observable instance "model" to the observable one "observableModel"
            for (Field field : modelClass
                    .getDeclaredFields()) {
                if (field.getAnnotation(NotObservable.class) == null) {
                    if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
                        instantiateObservableProperty(field, model, observableModel);
                    }
                } else {
                    // properties which are never observable (static fields, logger)
                    field.setAccessible(true);
                    field.set(observableModel, field.get(model));
                }
            }
            return observableModel;
        } catch (Exception e) {
            throw new ModelHelperException(e);
        }
    }

    private static boolean hasDefaultConstructor(Class<?> clazz) {
        return Arrays.stream(clazz.getDeclaredConstructors())
                .anyMatch(c -> c.getParameters().length == 0);
    }

    /**
     * Generate a subclass of the model with one public JavaFX property field per observable field,
     * and override the getter/setter of the field to read/write that property.
     */
    private static <T> Class<T> forgeObservableClass(Class<T> modelClass) throws IllegalAccessException {
        // isObservable() relies on the generated class name suffix.
        String generatedName = modelClass.getName() + "$ObservableModel";
        ClassDesc generatedDesc = ClassDesc.of(generatedName);
        ClassDesc modelDesc = ClassDesc.of(modelClass.getName());

        List<Field> fields = Arrays.stream(modelClass.getDeclaredFields())
                .filter(field -> field.getAnnotation(NotObservable.class) == null)
                .filter(field -> !Modifier.isStatic(field.getModifiers()))
                .filter(field -> !field.isSynthetic())
                .toList();

        byte[] bytes = ClassFile.of()
                .build(generatedDesc, classBuilder -> {
                    classBuilder.withVersion(ClassFile.JAVA_25_VERSION, 0)
                            .withFlags(ClassFile.ACC_PUBLIC | ClassFile.ACC_SUPER | ClassFile.ACC_SYNTHETIC)
                            .withSuperclass(modelDesc);
                    for (Field field : fields) {
                        classBuilder.withField(field.getName() + "Property", ClassDesc.of(getPropertyType(field)
                                .getName()), ClassFile.ACC_PUBLIC);
                    }
                    classBuilder.withMethodBody("<init>", CONSTRUCTOR_DESC, ClassFile.ACC_PUBLIC, code -> code
                            .aload(0)
                            .invokespecial(modelDesc, "<init>", CONSTRUCTOR_DESC)
                            .return_());
                    for (Field field : fields) {
                        addPropertyAccessors(classBuilder, modelClass, modelDesc, generatedDesc, field);
                    }
                });

        MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(modelClass, MethodHandles.lookup());
        return (Class<T>) lookup.defineClass(bytes);
    }

    private static void addPropertyAccessors(java.lang.classfile.ClassBuilder classBuilder,
                                             Class<?> modelClass,
                                             ClassDesc modelDesc,
                                             ClassDesc generatedDesc,
                                             Field field) {
        String name = field.getName();
        Class<?> propertyType = getPropertyType(field);
        ClassDesc propertyDesc = ClassDesc.of(propertyType.getName());
        String propertyMethodName = name + "Property";
        MethodTypeDesc propertyMethodDesc = MethodTypeDesc.of(propertyDesc);

        // public SimpleXProperty nameProperty()
        classBuilder.withMethodBody(propertyMethodName, propertyMethodDesc, ClassFile.ACC_PUBLIC, code -> code
                .aload(0)
                .getfield(generatedDesc, propertyMethodName, propertyDesc)
                .areturn());

        String camelCaseFieldName = name.substring(0, 1)
                .toUpperCase() + name.substring(1);
        String getterName = "get" + camelCaseFieldName;
        String setterName = "set" + camelCaseFieldName;

        Method getter = findMethod(modelClass, getterName, 0);
        if (getter != null) {
            ClassDesc returnDesc = ClassDesc.ofDescriptor(getter.getReturnType()
                    .descriptorString());
            MethodTypeDesc getterDesc = MethodTypeDesc.of(returnDesc);
            MethodTypeDesc propertyGetDesc = getPropertyGetDescriptor(field.getType());
            classBuilder.withMethodBody(getterName, getterDesc, ClassFile.ACC_PUBLIC, code -> {
                code.aload(0)
                        .getfield(generatedDesc, propertyMethodName, propertyDesc)
                        .invokevirtual(propertyDesc, "get", propertyGetDesc);
                addGetterReturn(code, propertyGetDesc.returnType(), returnDesc);
            });
        }

        Method setter = findMethod(modelClass, setterName, 1);
        if (setter != null) {
            Class<?> parameterType = setter.getParameterTypes()[0];
            ClassDesc parameterDesc = ClassDesc.ofDescriptor(parameterType.descriptorString());
            MethodTypeDesc setterDesc = MethodTypeDesc.of(ConstantDescs.CD_void, parameterDesc);
            classBuilder.withMethodBody(setterName, setterDesc, ClassFile.ACC_PUBLIC, code -> {
                code.aload(0)
                        .ldc(name);
                addBoxedArgument(code, parameterType, parameterDesc);
                code.invokestatic(HELPER_DESC, "setObservableField", SETTER_DESC)
                        .return_();
            });
        }
    }

    private static Method findMethod(Class<?> modelClass, String name, int parameterCount) {
        return Arrays.stream(modelClass.getMethods())
                .filter(m -> m.getName()
                        .equals(name))
                .filter(m -> m.getParameterCount() == parameterCount)
                .filter(m -> !Modifier.isStatic(m.getModifiers()) && !Modifier.isFinal(m.getModifiers()))
                .findFirst()
                .orElse(null);
    }

    private static MethodTypeDesc getPropertyGetDescriptor(Class<?> fieldType) {
        if (fieldType == boolean.class) {
            return MethodTypeDesc.of(ConstantDescs.CD_boolean);
        } else if (fieldType == int.class) {
            return MethodTypeDesc.of(ConstantDescs.CD_int);
        } else if (fieldType == long.class) {
            return MethodTypeDesc.of(ConstantDescs.CD_long);
        } else if (fieldType == float.class) {
            return MethodTypeDesc.of(ConstantDescs.CD_float);
        } else if (fieldType == double.class) {
            return MethodTypeDesc.of(ConstantDescs.CD_double);
        } else if (fieldType == String.class) {
            return MethodTypeDesc.of(ConstantDescs.CD_String);
        } else if (fieldType == List.class || fieldType == ObservableList.class) {
            return MethodTypeDesc.of(ClassDesc.of("javafx.collections.ObservableList"));
        } else if (fieldType == Map.class) {
            return MethodTypeDesc.of(ClassDesc.of("javafx.collections.ObservableMap"));
        } else {
            return MethodTypeDesc.of(ConstantDescs.CD_Object);
        }
    }

    private static void addGetterReturn(CodeBuilder code, ClassDesc propertyReturnDesc, ClassDesc methodReturnDesc) {
        if (methodReturnDesc.isPrimitive()) {
            if (!propertyReturnDesc.equals(methodReturnDesc)) {
                // An ObjectProperty holds the boxed value: unbox it to the getter return type
                unboxPrimitive(code, methodReturnDesc);
            }
            switch (methodReturnDesc.descriptorString()) {
                case "J" -> code.lreturn();
                case "F" -> code.freturn();
                case "D" -> code.dreturn();
                default -> code.ireturn();
            }
        } else {
            if (!methodReturnDesc.equals(ConstantDescs.CD_Object)) {
                code.checkcast(methodReturnDesc);
            }
            code.areturn();
        }
    }

    private static void unboxPrimitive(CodeBuilder code, ClassDesc primitiveDesc) {
        String descriptor = primitiveDesc.descriptorString();
        String wrapperName;
        String valueMethod;
        if ("Z".equals(descriptor)) {
            wrapperName = "java.lang.Boolean";
            valueMethod = "booleanValue";
        } else if ("B".equals(descriptor)) {
            wrapperName = "java.lang.Byte";
            valueMethod = "byteValue";
        } else if ("S".equals(descriptor)) {
            wrapperName = "java.lang.Short";
            valueMethod = "shortValue";
        } else if ("C".equals(descriptor)) {
            wrapperName = "java.lang.Character";
            valueMethod = "charValue";
        } else if ("I".equals(descriptor)) {
            wrapperName = "java.lang.Integer";
            valueMethod = "intValue";
        } else if ("J".equals(descriptor)) {
            wrapperName = "java.lang.Long";
            valueMethod = "longValue";
        } else if ("F".equals(descriptor)) {
            wrapperName = "java.lang.Float";
            valueMethod = "floatValue";
        } else if ("D".equals(descriptor)) {
            wrapperName = "java.lang.Double";
            valueMethod = "doubleValue";
        } else {
            throw new ModelHelperException("Unsupported primitive return type: " + descriptor);
        }
        ClassDesc wrapperDesc = ClassDesc.of(wrapperName);
        code.checkcast(wrapperDesc)
                .invokevirtual(wrapperDesc, valueMethod, MethodTypeDesc.of(primitiveDesc));
    }

    private static void addBoxedArgument(CodeBuilder code, Class<?> parameterType, ClassDesc parameterDesc) {
        if (!parameterType.isPrimitive()) {
            code.aload(1);
            return;
        }
        if (parameterType == boolean.class) {
            code.iload(1);
            code.invokestatic(ClassDesc.of("java.lang.Boolean"), "valueOf", MethodTypeDesc.of(ClassDesc.of("java.lang.Boolean"), ConstantDescs.CD_boolean));
        } else if (parameterType == int.class) {
            code.iload(1);
            code.invokestatic(ClassDesc.of("java.lang.Integer"), "valueOf", MethodTypeDesc.of(ClassDesc.of("java.lang.Integer"), ConstantDescs.CD_int));
        } else if (parameterType == long.class) {
            code.lload(1);
            code.invokestatic(ClassDesc.of("java.lang.Long"), "valueOf", MethodTypeDesc.of(ClassDesc.of("java.lang.Long"), ConstantDescs.CD_long));
        } else if (parameterType == float.class) {
            code.fload(1);
            code.invokestatic(ClassDesc.of("java.lang.Float"), "valueOf", MethodTypeDesc.of(ClassDesc.of("java.lang.Float"), ConstantDescs.CD_float));
        } else if (parameterType == double.class) {
            code.dload(1);
            code.invokestatic(ClassDesc.of("java.lang.Double"), "valueOf", MethodTypeDesc.of(ClassDesc.of("java.lang.Double"), ConstantDescs.CD_double));
        } else if (parameterType == byte.class) {
            code.iload(1);
            code.invokestatic(ClassDesc.of("java.lang.Byte"), "valueOf", MethodTypeDesc.of(ClassDesc.of("java.lang.Byte"), ConstantDescs.CD_byte));
        } else if (parameterType == short.class) {
            code.iload(1);
            code.invokestatic(ClassDesc.of("java.lang.Short"), "valueOf", MethodTypeDesc.of(ClassDesc.of("java.lang.Short"), ConstantDescs.CD_short));
        } else if (parameterType == char.class) {
            code.iload(1);
            code.invokestatic(ClassDesc.of("java.lang.Character"), "valueOf", MethodTypeDesc.of(ClassDesc.of("java.lang.Character"), ConstantDescs.CD_char));
        } else {
            throw new ModelHelperException("Unsupported primitive setter type: " + parameterType);
        }
    }

    /**
     * For a given field set its JavaFX property instance
     */
    private static <T> void instantiateObservableProperty(Field field, T model, T observableModel) throws IllegalAccessException, InvocationTargetException, NoSuchMethodException, NoSuchFieldException, InstantiationException {
        String name = field.getName();
        // create the observable property and put it in the observable model
        Field property = getObservableProperty(observableModel, name);
        Object propertyInstance = property.getType()
                .getConstructor()
                .newInstance();
        property.set(observableModel, propertyInstance);
        // copy the value from the non-observable model to the observable one
        field.setAccessible(true);
        Object value = field.get(model);
        getObservableSetter(observableModel, name, field.getType()).invoke(observableModel, value);
        // The JavaFx property is now the place where the value is stored
        // The non-observable field in the upper class is now completely ignored
        // Any call to setXXX or getXXX is redirected to the JavaFX property
    }

    /**
     * Select the right JavaFX property type for a given field type
     *
     * @param field Field for wich we want to create an observable property
     * @return The property class suitable for this field
     */
    private static Class<?> getPropertyType(Field field) {
        Class<?> fieldType = field.getType();
        if (fieldType == String.class) {
            return SimpleStringProperty.class;
        } else if (fieldType == boolean.class) {
            return SimpleBooleanProperty.class;
        } else if (fieldType == int.class) {
            return SimpleIntegerProperty.class;
        } else if (fieldType == long.class) {
            return SimpleLongProperty.class;
        } else if (fieldType == float.class) {
            return SimpleFloatProperty.class;
        } else if (fieldType == double.class) {
            return SimpleDoubleProperty.class;
        } else if (fieldType == List.class || fieldType == ObservableList.class) {
            return SimpleListProperty.class;
        } else if (fieldType == Map.class) {
            return SimpleMapProperty.class;
        } else {
            return SimpleObjectProperty.class;
        }
    }

    /**
     * Field lookup in a class given its name
     * <p>Note: this is cached for performance</p>
     *
     * @return the Field
     */
    private static Field getField(Class<?> clazz, String fieldName) {
        String key = getModelClassName(clazz) + "::" + fieldName;
        Field field = assignedFields.get(key);
        if (field == null) {
            while (field == null) {
                try {
                    field = clazz.getDeclaredField(fieldName);
                } catch (NoSuchFieldException e) {
                    if (clazz.getSuperclass() == clazz) {
                        throw new RuntimeException(e);
                    } else {
                        clazz = clazz.getSuperclass();
                    }
                }
            }
            field.setAccessible(true);
            assignedFields.put(key, field);
        }
        return field;
    }

    public static boolean isObservable(Object obj) {
        return obj.getClass()
                .getName()
                .endsWith("$ObservableModel");
    }

    private static void invokeSetterOnJavaFXThread(Method propertySetter, Object property, Object observableValue) {
        runOnJavaFXThread(() -> {
            try {
                propertySetter.invoke(property, observableValue);
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new RuntimeException(e);
            }
        });
    }

    private static void runOnJavaFXThread(Runnable code) {
        if (Platform.isFxApplicationThread()) {
            code.run();
        } else {
            Platform.runLater(code);
        }
    }

    private static Method getObservablePropertySetter(Object property, String fieldName) {
        Method propertySetter = propertySetters.get(fieldName);
        if (propertySetter == null) {
            propertySetter = Arrays.stream(property.getClass()
                            .getMethods())
                    .filter(m -> m.getName()
                            .equals("set"))
                    .findFirst()
                    .orElseThrow();
            propertySetters.put(fieldName, propertySetter);
        }
        return propertySetter;
    }

    private static Object getObservablePropertyInstance(Object observableModel, String fieldName) throws IllegalAccessException, NoSuchFieldException {
        return getObservableProperty(observableModel, fieldName)
                .get(observableModel);
    }

    private static Field getObservableProperty(Object observableModel, String fieldName) throws NoSuchFieldException {
        Class<?> observableModelClass = observableModel.getClass();
        String key = getModelClassName(observableModelClass) + "::" + fieldName;
        Field field = observableProperties.get(key);
        if (field == null) {
            field = observableModelClass
                    .getDeclaredField(fieldName + "Property");
            field.setAccessible(true);
            observableProperties.put(key, field);
        }
        return field;
    }

    private static Method getObservableSetter(Object observableModel, String name, Class<?> clazz) throws NoSuchMethodException {
        Class<?> observableModelClass = observableModel.getClass();
        String key = getModelClassName(observableModelClass) + "::" + name;
        Method setter = observableSetters.get(key);
        if (setter == null) {
            String regularSetter = "set" + name.substring(0, 1)
                    .toUpperCase() + name.substring(1);
            String fluentSetter = name;
            setter = Arrays.stream(observableModelClass
                            .getMethods())
                    .filter(m -> (m.getName()
                            .equals(regularSetter) && m.getReturnType() == Void.TYPE) || (m.getName()
                            .equals(fluentSetter) && m.getReturnType() == m.getDeclaringClass()) && m.getParameterCount() == 1)
                    .findFirst()
                    .orElseThrow(() -> new ModelHelperException("There is no observable setter for field '%s' of type '%s' in class %s".formatted(name, clazz.getName(), observableModelClass.getName())));
            observableSetters.put(key, setter);
        }
        return setter;
    }

    private static String getModelClassName(Class<?> observableModelClass) {
        return observableModelClass.getName();
    }

    /**
     * Called by the generated setter. If the value is a List, wrap it in a JavaFX ObservableList;
     * if the field is an object property, forge the value into an observable one as well.
     */
    public static void setObservableField(Object observableModel, String fieldName, Object value) {
        try {
            var property = getObservablePropertyInstance(observableModel, fieldName);
            Method propertySetter = getObservablePropertySetter(property, fieldName);
            if (value instanceof List && !(value instanceof ObservableList<?>)) {
                List<?> newList = new ArrayList<>(((List<?>) value).stream()
                        .map(ModelHelper::forgeMMVM)
                        .toList());
                var observableValue = FXCollections.observableList(newList);
                getField(observableModel.getClass(), fieldName).set(observableModel, observableValue);
                // at this point the JavaFX SimplePropertyList will call the getter for some reason...
                invokeSetterOnJavaFXThread(propertySetter, property, observableValue);
            } else if (property instanceof SimpleObjectProperty<?>) {
                var observableObject = forgeMMVM(value);
                getField(observableModel.getClass(), fieldName).set(observableModel, observableObject);
                invokeSetterOnJavaFXThread(propertySetter, property, observableObject);
            } else {
                getField(observableModel.getClass(), fieldName).set(observableModel, value);
                invokeSetterOnJavaFXThread(propertySetter, property, value);
            }
        } catch (IllegalAccessException | NoSuchFieldException e) {
            throw new RuntimeException(e);
        }
    }
}
