package com.hypercube.util.javafx.view.properties;

import com.hypercube.util.javafx.controller.Controller;
import com.hypercube.util.javafx.view.View;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.TextInputControl;
import javafx.stage.Stage;
import javafx.stage.Window;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * <p>This class handle the lifecycle of a {@link Node} for you, and avoid memory leaks related to properties listener
 * <p>Every instance of {@link View} own an instance of this helper
 * <ul>
 *     <li>Detect scene attach and detach</li>
 *     <li>Make sure the user can't resize the window to 0, computing properly minWidth and minHeight for the stage</li>
 *     <li>Make sure listeners are released if detached from the scene</li>
 *     <li>Reattach listeners if reattached to the scene</li>
 *     <li>Your controller can implement {@link SceneListener} to be notified of scene attach/detach</li>
 * </ul>
 * <p>Side Note:</p>
 * <p>The way we handle min stage size is not really optimized and could be improved</p>
 * <ul>
 *     <li>All {@link View} try to set the min stage size because any {@link View} can be used as a window</li>
 *     <li>The root widget is always the first to set the min stage size, so everything works fine</li>
 *     <li>Nevertheless, we should do that only for {@link View} used as a window</li>
 * </ul>
 */
@RequiredArgsConstructor
@Slf4j
public class PropertiesHelper implements SceneListener {
    private final List<PropertyListener> listeners = new ArrayList<>();
    private final View<?> view;
    /**
     * Tells if the stage minHeight is set or not
     */
    private boolean stageMinWidthSet = false;
    /**
     * Tells if the stage minWidth is set or not
     */
    private boolean stageMinHeightSet = false;
    /**
     * Tells if the scene is already attached or not
     */
    private boolean sceneAttached = false;

    /**
     * Observe a property and receive both the old and the new value.
     * <p>Use it to observe user input in a controller. Unlike {@link #declareListener(String, StringProperty)},
     * the listener is not tracked by the scene lifecycle: it lives as long as the observed property.</p>
     *
     * @param property the observed property
     * @param listener receives {@code (oldValue, newValue)}
     */
    public static <T> void onChange(ObservableValue<T> property, BiConsumer<T, T> listener) {
        property.addListener((observableValue, oldValue, newValue) -> listener.accept(oldValue, newValue));
    }

    /**
     * Observe the text of a text input control.
     *
     * @param control  a {@link TextInputControl} ({@code TextField}, {@code PasswordField}, {@code TextArea})
     * @param listener receives {@code (oldValue, newValue)}
     */
    public static void onChange(TextInputControl control, BiConsumer<String, String> listener) {
        onChange(control.textProperty(), listener);
    }

    /**
     * Observe the text of a text input control with a no-argument handler.
     * <p>Typical use: {@code PropertiesHelper.onChange(hostField, this::onFormChange);}</p>
     *
     * @param control  a {@link TextInputControl}
     * @param listener called on every text change
     */
    public static void onChange(TextInputControl control, Runnable listener) {
        onChange(control.textProperty(), (oldValue, newValue) -> listener.run());
    }

    /**
     * Observe the selected value of a combo box.
     *
     * @param control  a {@link ComboBoxBase}
     * @param listener receives {@code (oldValue, newValue)}
     */
    public static <T> void onChange(ComboBoxBase<T> control, BiConsumer<T, T> listener) {
        onChange(control.valueProperty(), listener);
    }

    /**
     * Observe the selected state of a check box.
     *
     * @param control  a {@link CheckBox}
     * @param listener receives {@code (oldValue, newValue)}
     */
    public static void onChange(CheckBox control, BiConsumer<Boolean, Boolean> listener) {
        onChange(control.selectedProperty(), listener);
    }

    /**
     * This method must be called in all views to observe the scene change
     */
    public void installSceneObserver() {
        Node node = (Node) view;
        node.sceneProperty()
                .addListener(this::onSceneWindowChange);
        // If the scene is already set, we immediately execute the listener
        if (node.getScene() != null) {
            onSceneWindowChange(node.sceneProperty(), null, node.getScene());
        }
    }

    /**
     * This method must be used to observe any property change in a view ({@link StringProperty} only)
     * <p>The controller will be automatically notified via {@link Controller#onPropertyChange}</p>
     */
    public void declareListener(String propertyName, StringProperty property) {
        final Method m = getEventHandler(propertyName, String.class);
        ChangeListener<String> stringChangeListener = (observableValue, oldValue, newValue) -> {
            view.getCtrl()
                    .onPropertyChange(view, propertyName, observableValue, oldValue, newValue);
            try {
                if (m != null) {
                    m.invoke(view.getCtrl(), oldValue, newValue);
                }
            } catch (IllegalAccessException | InvocationTargetException ignored) {
            }
        };
        listeners.add(new PropertyListener(propertyName, property, stringChangeListener));
    }

    /**
     * This method must be used to observe any property change in a view ({@link BooleanProperty} only)
     * <p>The controller will be automatically notified via {@link Controller#onPropertyChange}</p>
     */
    public void declareListener(String propertyName, BooleanProperty property) {
        final Method m = getEventHandler(propertyName, Boolean.class);
        ChangeListener<Boolean> booleanChangeListener = (observableValue, oldValue, newValue) -> {
            view.getCtrl()
                    .onPropertyChange(view, propertyName, observableValue, oldValue, newValue);
            try {
                if (m != null) {
                    m.invoke(view.getCtrl(), oldValue, newValue);
                }
            } catch (IllegalAccessException | InvocationTargetException ignored) {
            }
        };
        listeners.add(new PropertyListener(propertyName, property, booleanChangeListener));
    }

    /**
     * This method must be used to observe any property change in a view ({@link BooleanProperty} only)
     * <p>The controller will be automatically notified via {@link Controller#onPropertyChange}</p>
     */
    public void declareListener(String propertyName, IntegerProperty property) {
        final Method m = getEventHandler(propertyName, Integer.class);
        ChangeListener<Integer> integerChangeListener = (observableValue, oldValue, newValue) -> {
            view.getCtrl()
                    .onPropertyChange(view, propertyName, observableValue, oldValue, newValue);
            try {
                if (m != null) {
                    m.invoke(view.getCtrl(), oldValue, newValue);
                }
            } catch (IllegalAccessException | InvocationTargetException ignored) {
            }
        };
        listeners.add(new PropertyListener(propertyName, property, integerChangeListener));
    }

    /**
     * This method must be used to observe any property change in a view ({@link ObjectProperty} only)
     * <p>The controller will be automatically notified via {@link Controller#onPropertyChange}</p>
     */
    public <T> void declareListener(String propertyName, ObjectProperty<T> property, Class<T> clazz) {
        final Method m = getEventHandler(propertyName, clazz);
        ChangeListener<T> changeListener = (observableValue, oldValue, newValue) -> {
            if (oldValue == null && newValue == null) {
                return;
            }
            view.getCtrl()
                    .onPropertyChange(view, propertyName, observableValue, oldValue, newValue);
            try {
                if (m != null) {
                    m.invoke(view.getCtrl(), oldValue, newValue);
                }
            } catch (IllegalAccessException | InvocationTargetException ignored) {
            }
        };
        listeners.add(new PropertyListener(propertyName, property, changeListener));
    }

    /**
     * Properties dedicated to event handlers are "special" in the sense they must start with "on"
     * <ul>
     *     <li>
     *         This means if you plan to detect changes, you have to declare {@code "onOnXXXChange"} for instance, not {@code "onXXXChange}"
     *     </li>
     *     <li>
     *         If "on" prefix is missing, the error 'Unable to coerce to interface javafx.event.EventHandler.' will be raised by JavaFX
     *     </li>
     * </ul>
     * <p>Note: In FXML when we use onAction="#myMethod", JavaFX wrap 'myMethod' in a {@code FXMLLoader::ControllerMethodEventHandler} before setting the property
     */
    public <T> void declareEventHandlerListener(String propertyName, ObjectProperty<T> property, Class<? extends ActionEvent> clazz) {
        if (!propertyName.startsWith("on")) {
            throw new IllegalArgumentException("EventHandler property '%s' must start with \"on\" in JavaFX, if not, an error \"Unable to coerce to interface javafx.event.EventHandler.\" will be raised".formatted(propertyName));
        }
        final Method m = getEventHandler(propertyName, EventHandler.class);
        ChangeListener<T> changeListener = (observableValue, oldValue, newValue) -> {
            if (oldValue == null && newValue == null) {
                return;
            }
            view.getCtrl()
                    .onPropertyChange(view, propertyName, observableValue, oldValue, newValue);
            try {
                if (m != null) {
                    m.invoke(view.getCtrl(), oldValue, newValue);
                }
            } catch (IllegalAccessException | InvocationTargetException ignored) {
            }
        };
        listeners.add(new PropertyListener(propertyName, property, changeListener));
    }

    public void onSceneWindowChange(ObservableValue<? extends Scene> observable, Scene oldValue, Scene newValue) {
        if (oldValue != null && newValue == null) {
            onSceneDetach(oldValue);
        } else if (newValue != null) {
            setMinSizeForStageWindow(newValue);
            setShowingListener(newValue);
        }
    }

    public void onSceneAttach(Scene newValue) {
        if (sceneAttached) {
            return;
        }
        sceneAttached = true;
        attachPropertyListener();
        if (view.getCtrl() instanceof SceneListener l) {
            l.onSceneAttach(newValue);
        }
    }

    public void onSceneDetach(Scene oldValue) {
        if (!sceneAttached) {
            return;
        }
        sceneAttached = false;
        detachPropertyListener();
        if (view.getCtrl() instanceof SceneListener l) {
            l.onSceneDetach(oldValue);
        }
    }

    /**
     * Observe the window property of the scene
     */
    private void setShowingListener(Scene scene) {
        scene.windowProperty()
                .addListener((ObservableValue<? extends Window> observableValue, Window oldValue, Window newValue) ->
                        Optional.ofNullable(newValue)
                                .ifPresent(value -> observeWindowShowing(scene, value)));
        // the scene window is already set, we execute the listener immediately
        if (scene.getWindow() != null) {
            observeWindowShowing(scene, scene.getWindow());
        }
    }

    private void observeWindowShowing(Scene scene, Window window) {
        if (window.isShowing()) {
            onSceneAttach(scene);
        }
        window.showingProperty()
                .addListener((ObservableValue<? extends Boolean> observableValue, Boolean oldBoolValue, Boolean newBoolValue) -> {
                    if (newBoolValue) {
                        onSceneAttach(scene);
                    } else {
                        onSceneDetach(scene);
                    }
                });
    }

    /**
     * Set the min size of window is painful. We need to wait "scene" is set, then "scene.window", then "scene.window.width" and "scene.window.height"
     */
    private void setMinSizeForStageWindow(Scene scene) {
        if (scene != null) {
            scene.windowProperty()
                    .addListener((ObservableValue<? extends Window> observableWindowValue, Window oldWindowValue, Window window) ->
                            Optional.ofNullable(window)
                                    .ifPresent(this::observeWindowSize));
            // if the scene window is already set, immediate call the listener
            if (scene.getWindow() != null) {
                observeWindowSize(scene.getWindow());
            }
        }
    }

    /**
     * Update the stage minWidth and minHeight IF NOT ALREADY SET to fit the window size when the window size change
     */
    private void observeWindowSize(Window window) {
        window.widthProperty()
                .addListener((ObservableValue<? extends Number> observableValue, Number oldWidthValue, Number newWidthValue) -> {
                    if (!stageMinWidthSet && window instanceof Stage stage) {
                        if (stage.getMinWidth() == 0) {
                            stage.setMinWidth(newWidthValue.doubleValue());
                        }
                        stageMinWidthSet = true;
                    }
                });
        window.heightProperty()
                .addListener((ObservableValue<? extends Number> observableValue, Number oldHeighValue, Number newHeightValue) -> {
                    if (!stageMinHeightSet && window instanceof Stage stage) {
                        if (stage.getMinHeight() == 0) {
                            stage.setMinHeight(newHeightValue.doubleValue());
                        }
                        stageMinHeightSet = true;
                    }
                });
    }

    private Method getEventHandler(String propertyName, Class<?> propertyType) {
        Method eventHandlerMethod = null;

        // Enforce the name of the handler to make code readable
        String suffix = "Change";
        String methodName = "on" + propertyName.substring(0, 1)
                .toUpperCase() + propertyName.substring(1) + suffix;
        try {
            // look for method onXXXChange(PropertyType oldValue,PropertyType newValue) in the controller
            eventHandlerMethod = view.getCtrl()
                    .getClass()
                    .getMethod(methodName, propertyType, propertyType);
        } catch (NoSuchMethodException e) {
            // the method is not found, it is not an error, it means the controller does not need to use it
        }
        return eventHandlerMethod;
    }

    @SuppressWarnings("unchecked")
    private void attachPropertyListener() {
        listeners.forEach(pl -> {
            switch (pl.property()) {
                case StringProperty sp -> {
                    ChangeListener<? super String> listener = (ChangeListener<? super String>) pl.listener();
                    sp.addListener(listener);
                    // force a notification in case we started late
                    if (sp.get() != null) {
                        listener.changed(sp, null, sp.get());
                    }
                }
                case BooleanProperty bp -> {
                    ChangeListener<? super Boolean> listener = (ChangeListener<? super Boolean>) pl.listener();
                    bp.addListener(listener);
                    // force a notification in case we started late
                    listener.changed(bp, null, bp.get());
                }
                case IntegerProperty bp -> {
                    ChangeListener<? super Number> listener = (ChangeListener<? super Number>) pl.listener();
                    bp.addListener(listener);
                    // force a notification in case we started late
                    listener.changed(bp, null, bp.get());
                }
                case ObjectProperty<?> bp -> {
                    ChangeListener<Object> listener = (ChangeListener<Object>) pl.listener();
                    bp.addListener(listener);
                    // force a notification in case we started late
                    listener.changed(bp, null, bp.get());
                }
                case null, default -> throw new IllegalArgumentException("Unsupported listener");
            }
        });
    }

    @SuppressWarnings("unchecked")
    private void detachPropertyListener() {
        listeners.forEach(pl -> {
            switch (pl.property()) {
                case StringProperty sp -> {
                    ChangeListener<? super String> listener = (ChangeListener<? super String>) pl.listener();
                    sp.removeListener(listener);
                }
                case BooleanProperty bp -> {
                    ChangeListener<? super Boolean> listener = (ChangeListener<? super Boolean>) pl.listener();
                    bp.removeListener(listener);
                }
                case IntegerProperty bp -> {
                    ChangeListener<? super Number> listener = (ChangeListener<? super Number>) pl.listener();
                    bp.removeListener(listener);
                }
                case ObjectProperty<?> bp -> {
                    ChangeListener<Object> listener = (ChangeListener<Object>) pl.listener();
                    bp.removeListener(listener);
                }
                case null, default -> {
                }
            }
        });
    }

    private record PropertyListener(String propertyName, Object property, ChangeListener<?> listener) {
    }
}
