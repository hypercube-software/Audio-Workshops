# JavaFX Applications

These instructions apply to every JavaFX application under `apps/`.

The reference implementation is `apps/midi-preset-manager` (MPM): read it before writing a
new widget. Its FXML, controllers and CSS are the canonical form; a new application must copy
that design, not reinvent it.

The shared JavaFX toolkit lives in
`apps/midi-preset-manager/src/main/java/com/hypercube/util/javafx` (base controller, property
engine, MVVM forge, event helper, binding manager, dialogs, workers). It is not a library yet:
when a second JavaFX application is added, extract it into a shared module **together with**
`src/main/scripts/JavaFXGenerator.java`, and make both applications depend on it. Until then,
do not duplicate it and do not refactor it opportunistically.

## 1. Widget anatomy

One widget = one package containing, side by side:

```
src/main/java/com/acme/app/javafx/widgets/<area>/
    Xxx.fxml            declarative view
    XxxController.java  behaviour, @JavaFXSpringController
    Xxx.css             optional, styles owned by this widget
    star.png            optional assets (same package)
    Xxx.java            GENERATED in target/generated-sources, never written or committed
```

| File | Owner | Rule |
|------|-------|------|
| `Xxx.fxml` | developer | `<fx:root type="...">`, declares the widget public properties |
| `XxxController.java` | developer | extends `Controller<Xxx, M>`, one per view |
| `Xxx.css` | developer | loaded from the FXML with a relative path |
| `Xxx.java` | `JavaFXGenerator` | never edited by hand |

Hard constraints:

- FXML and CSS live in `src/main/java`, **in the same package as the view class**.
  `ControllerHelper.loadFXML` resolves `Xxx.fxml` with `viewClass.getResource(...)`, and
  `JavaFXGenerator` scans `src/main/java`.
- `Xxx.fxml` gives the generated class `Xxx`, which extends the `type` of `fx:root` and
  implements `View<XxxController>`. The controller is named `XxxController` and is referenced
  by `fx:controller`.
- `Xxx.java` and the listener glue are produced at `generate-sources`. Rebuild after any FXML
  change: a stale generated class does not know a newly declared property, and the parent FXML
  then fails to load at runtime.

## 2. Build wiring

The application POM must copy FXML/CSS from `src/main/java`, generate the views, then add the
generated source root:

```xml
<resources>
    <resource>
        <filtering>true</filtering>
        <directory>${project.basedir}/src/main/java</directory>
        <excludes><exclude>**/*.java</exclude></excludes>
    </resource>
    <!-- resources/ stays for application.properties, fonts, native-image config -->
</resources>
<plugin>
    <groupId>org.codehaus.mojo</groupId>
    <artifactId>exec-maven-plugin</artifactId>
    <executions><execution>
        <id>generate-fxml-views</id>
        <phase>generate-sources</phase>
        <goals><goal>exec</goal></goals>
        <configuration>
            <executable>${java.home}/bin/java</executable>
            <arguments><argument>${project.basedir}/src/main/scripts/JavaFXGenerator.java</argument></arguments>
        </configuration>
    </execution></executions>
</plugin>
<plugin>
    <groupId>org.codehaus.mojo</groupId>
    <artifactId>build-helper-maven-plugin</artifactId>
    <executions><execution>
        <id>test</id>
        <phase>generate-sources</phase>
        <goals><goal>add-source</goal></goals>
        <configuration><sources><source>${basedir}/target/generated-sources</source></sources></configuration>
    </execution></executions>
</plugin>
```

`JavaFXGenerator` walks `src/main/java`, keeps only files ending in `.fxml`, and skips any file
without `<fx:root type="...">` with a warning. A skipped file is a bug, except the documented
`AppMenu` fragment (section 11).

JavaFX is pinned in the POM (`javafx.version` = 21) with the `javafx.classifier` property
(`win`, `mac`, `mac-aarch64`). The property is not named `javafx.platform` on purpose: the
openjfx parent POM has a self-referencing profile on that name which breaks Maven 3.9
resolution. Build with:

```bash
mvn -pl apps/midi-preset-manager -am package
```

## 3. FXML rules

### 3.1 Canonical root

Every widget FXML starts with `fx:root`, the JavaFX superclass in `type`, and the controller:

```xml
<fx:root xmlns:fx="http://javafx.com/fxml/1" type="GridPane" styleClass="header"
         fx:controller="com.acme.app.javafx.widgets.attribute.AttributeSelectorController"
         xmlns="http://javafx.com/javafx/17.0.12">
    <!-- DEFINE PROPERTY title -->
    <!-- DEFINE PROPERTY Boolean:editButtons -->
</fx:root>
```

- No `fx:id` on the root: the generated class **is** the root. `ControllerHelper` calls
  `loader.setRoot(widget)` and asserts that the loaded root is the same instance.
- The root stylesheet is declared here: `stylesheets="@AttributeSelector.css"` (relative to the
  FXML). Several files are separated by commas.
- The `xmlns="http://javafx.com/javafx/17.0.12"` line is the SceneBuilder marker. Leave it as
  SceneBuilder writes it.
- Use `styleClass`, never `id`, for styling.

### 3.2 Widget API: `DEFINE PROPERTY`

A reusable widget exposes its parameters through comment instructions placed as **direct
children of `fx:root`** (the generator only scans `fxRoot.getChildNodes()`):

| Declaration | Generated member | Handler on the controller |
|-------------|------------------|---------------------------|
| `<!-- DEFINE PROPERTY title -->` | `StringProperty title` | `public void onTitleChange(String oldValue, String newValue)` |
| `<!-- DEFINE PROPERTY Boolean:editButtons -->` | `BooleanProperty editButtons` | `public void onEditButtonsChange(Boolean oldValue, Boolean newValue)` |
| `<!-- DEFINE PROPERTY Integer:gridHeight -->` | `IntegerProperty gridHeight` | `public void onGridHeightChange(Integer oldValue, Integer newValue)` |
| `<!-- DEFINE PROPERTY com.acme.app.Foo:data -->` | `ObjectProperty<Foo> data` | `public void onDataChange(Foo oldValue, Foo newValue)` |
| `<!-- DEFINE PROPERTY javafx.event.EventHandler<javafx.event.ActionEvent>:onEditButtonClick -->` | `ObjectProperty<EventHandler<ActionEvent>>` | `public void onOnEditButtonClickChange(EventHandler oldValue, EventHandler newValue)` |

Rules:

- The declaration grammar is `[A-Za-z0-9><:.]+`: no dash, no underscore, one space after
  `DEFINE PROPERTY`. No type means `String`.
- Always use the explicit type for non-strings: `Boolean:editButtons`, never
  `editButtons="true"` on a `StringProperty` (the handler would receive `String`).
- Only these property types are supported: `String` (default), `Boolean`, `Integer`, an object
  class (`SimpleObjectProperty`), and `EventHandler<...>`. `Long`, `Float` and `Double` have no
  `declareListener` overload and will not compile.
- Object types must be fully qualified (`com.acme.app.Foo:data`); the generator does not emit
  imports for them.
- An `EventHandler` property **must start with `on`**, otherwise `PropertiesHelper` throws
  `IllegalArgumentException` (JavaFX would fail with
  `Unable to coerce to interface javafx.event.EventHandler.`).
- `<fx:define>` children are also exported as widget properties by the generator, but no FXML
  uses this today. Prefer `DEFINE PROPERTY` for the widget API.
- The generated view exposes `getXxx()`, `setXxx(...)` and `xxxProperty()`, so the FXML of a
  parent can bind to them (`${controller.view.hexaValue}`).

### 3.3 Declarative bindings

Be as declarative as possible in FXML: anything that can be expressed in the FXML must not be
written in Java. Imperative Java is the last resort.

- One-way display: `${controller.model.info}`, `${controller.view.hexaValue}`. These are
  observable expression bindings; they work because `ModelHelper` forges `infoProperty()` and
  because `DEFINE PROPERTY` generates `xxxProperty()`.
- Model paths passed to widgets as strings:
  `dataSource="model.midiInPorts"`, `selectedItems="model.currentDeviceState.id.mode"`,
  `selectedItem="model.selectedDevice"`. The path is resolved by the controller's
  `BindingManager` against the controller itself, so it always starts with `model.`.
- FXML expressions are read-only. Use `${controller.model.xxx}` for derived state only
  (`text`, `visible`, `managed`, `disable`), never to edit data.
- FXML expression language caveats: `x == null` / `x != null` throws a `NullPointerException`
  at load time when the left side is `null`, and integer literals are parsed as `Long` while
  properties such as `selectedIndex` are `Integer` (a `ClassCastException`). Prefer a boolean
  model property; for selection state expose a typed sentinel getter on the controller (for
  example `getNoSelectionIndex()` returning `-1`) and compare with
  `selectionModel.selectedIndex == controller.noSelectionIndex`.
- All derived UI state (`text`, `visible`, `managed`, `disable`, `selected`, `opacity`, ...)
  is bound in the FXML with an expression, including expressions on another control:
  `disable="${controller.statesList.selectionModel.selectedItem == null}"`. Never call
  `disableProperty().bind(...)`, `visibleProperty().bind(...)`, `textProperty().bind(...)` and
  similar in a controller. Expose the target of a cross-control expression with a getter
  (Lombok `@Getter`) so the FXML can follow the path. Reach for a Java binding or listener only
  when the FXML expression language cannot express the rule at all.
- Editable controls are unidirectional: observe them with `PropertiesHelper.onChange` in
  `onViewLoaded()`, validate the draft in the handler, then commit it to the model only when the
  whole form is valid. Never `bindBidirectional` an editable control.

### 3.4 Layout

Layout, sizing and grid constraints are declared in the FXML (`GridPane.rowIndex`,
`GridPane.hgrow`, `<columnConstraints>`, `<padding>`). Java only contains behaviour: no
`setHgrow`, no `getChildren().add(...)` for static content, no inline `style="..."`.

### 3.5 Inclusion versus instantiation

- A reusable widget is instantiated by its class name: `<PatchBrowser GridPane.rowIndex="1"/>`.
  This uses the generated class and lets Spring create its controller.
- `<fx:include source="..."/>` is reserved for a plain FXML fragment without widget properties.
  The only accepted case is `MainWindow.fxml` including `menu/AppMenu.fxml`; see section 11.
- A widget never contains its parent's logic. It fires typed events; the owner decides.

### 3.6 SceneBuilder and its IntelliJ plugin

- Controllers must have a public no-argument constructor. When Spring is absent, the loader
  instantiates them with `getConstructor().newInstance()`; a controller with only an injected
  constructor cannot be previewed.
- Spring injection therefore uses fields (`@Autowired`), never constructor injection.
- No Spring call in a controller constructor, no event listener installation, no I/O. All of it
  goes in `onViewLoaded()` and is guarded at runtime.
- SceneBuilder instantiates nested custom widgets too. Their constructors run
  `ControllerHelper.loadFXML`, find no Spring context, and must stay harmless.
- Opening `Xxx.fxml` alone must render: the root type, the controller and the stylesheet are
  enough. A missing generated class breaks parent FXML previews, so build before previewing a
  screen that nests custom widgets.
- The `fx:root` `type` must be a concrete class with a public no-argument constructor:
  SceneBuilder instantiates it directly with `FXMLLoader` (an abstract base class fails with
  `InstantiationException`). This is why `MpmDialog` is concrete even though the application
  only uses its generated subclasses.

## 4. Controller rules

### 4.1 Declaration

```java
@Slf4j
@JavaFXSpringController
public class PatchBrowserController extends Controller<PatchBrowser, Void> {
    @FXML
    AttributeSelector bank;
    @FXML
    AttributeComboBox device;
    @Autowired
    DeviceToolBox deviceToolBox;

    @FXML
    public void onEditButtonClick(EditButtonClickedEvent event) {
        ...
    }
}
```

A controller that owns the model sets it in `onViewLoaded()`:
`setModel(MainModel.getObservableInstance())` (see `MainWindowController`).

- `Controller<V, M>`: `V` is the generated view class, `M` is the model type (`Void` when the
  widget only fires events).
- `@JavaFXSpringController` is mandatory on every controller. It is a `@Component` scoped
  `prototype`; a plain `@Component` would share one controller between views, and
  `ControllerHelper` rejects that.
- `@FXML` fields are injected by `fx:id`. Keep them package-private; `public` is legacy.
- Call `getView()` once and keep the result in a local variable when it is used more than once:
  `var view = getView();`. The same applies to `getModel()`.
- Observe user input with `PropertiesHelper.onChange(control, ...)` in `onViewLoaded()`. The
  `BiConsumer` form receives `(oldValue, newValue)`; the `Runnable` form calls a no-argument
  handler such as `this::onFormChange`. Overloads exist for `TextInputControl`, `ComboBoxBase`,
  `CheckBox` and any `ObservableValue`. Do not write ad-hoc `addListener` calls. These listeners
  are not tracked by the scene lifecycle; they live as long as the control.
- One controller instance per view, never reused.
- Never instantiate a controller yourself; Spring provides it through the FXML loader.

### 4.2 Lifecycle

1. `new Xxx()` → `ControllerHelper.loadFXML(this)`.
2. `FXMLLoader` creates the controller (Spring bean or no-arg fallback), injects `@FXML`
   fields, calls `initialize(URL, ResourceBundle)`.
3. `setView(view)`, `view.setUserData(controller)`, then `onViewLoaded()`.
4. Back in the generated constructor: it installs the scene observer and declares the property
   listeners.
5. When the window is shown, `PropertiesHelper` attaches the listeners and replays the current
   property values, which calls `onXxxChange`/`onPropertyChange`.

Consequences:

- `initialize` is for pure JavaFX setup only. Model binding, event registration and wiring go
  in `onViewLoaded()`.
- A widget must not read its own properties in `onViewLoaded()`: the parent FXML sets them
  after the constructor, and they are delivered later through `onXxxChange`.
- The scene observer and the listener declarations are generated. Do not call
  `propertiesHelper` by hand.

### 4.3 Property change handlers

- The convention is `public void onXxxChange(T oldValue, T newValue)`, resolved by reflection
  with `getMethod`, so it **must be public**. It is optional: a missing method is not an error.
- For a property named `editButtons`, the method is `onEditButtonsChange(Boolean, Boolean)`.
  For `onEditButtonClick`, it is `onOnEditButtonClickChange(EventHandler, EventHandler)`.
- Use `onPropertyChange(View<?> widget, String property, ObservableValue<?> observable,
  Object oldValue, Object newValue)` (with `super.onPropertyChange(...)` first) when several
  properties share one reaction, as `AttributeSelectorController` does for `editButtons`.
- Handlers run in declaration order, on the JavaFX thread. The first invocation happens when
  the window is shown; listeners are detached when it is hidden.
- These handlers are for **view properties** set by the parent FXML. User input (text,
  selection, check box) is observed with `PropertiesHelper.onChange`, never with `onXxxChange`.

### 4.4 Threading

- Never `new Thread`, never `Platform.runLater` scattered in business code.
- `runOnJavaFXThread(Runnable)` blocks until the FX thread ran the code.
- `runLaterOnJavaFXThread(Runnable)` posts and returns.
- `runLongTask(new LongWork<>("threadName", () -> ...))` runs off the FX thread and manages the
  wait cursor.
- `runLongTaskWithDialog(progressDialogController, longWork)` runs off the FX thread and closes
  the dialog on success, failure or cancel.
- Any UI update triggered by MIDI, files, timers or Spring events is wrapped in one of these.

### 4.5 Dialogue controllers

- Editing dialogs (Project Editor, Device Toolbox, Midi Device Library, Modulation Matrix, ...)
  extend the shared base class `MpmDialog` and set their title as a root attribute:
  ```xml
  <fx:root xmlns:fx="http://javafx.com/fxml/1" type="com.hypercube.mpm.javafx.widgets.dialog.MpmDialog"
           fx:controller="com.hypercube.mpm.javafx.widgets.dialog.project.ProjectDialogController"
           stylesheets="@ProjectDialog.css" title="Project Editor" vgap="10.0" minWidth="500.0">
      <!-- content rows only -->
  </fx:root>
  ```
  `DialogController.buildDialog` wraps every `MpmDialog` in the shared parent FXML
  `MpmDialogLayout.fxml`, which owns the shadow, card, `dialogTitle` header, title/content
  spacing and standard padding (outer shadow margin 20, card padding top/bottom 20 and
  left/right 24). A dialog FXML must never redeclare the shadow, card, title label, outer
  padding or horizontal margins; it only declares its content rows and its action bar.
- The title is rendered once by `MpmDialogLayout` using the shared `dialogTitle` class from
  `DialogCommon.css` (26px, `-accent-color`, left aligned). Never center the title and never
  hardcode an ad-hoc header colour or font.
- Standard action bar: `HBox alignment="CENTER_LEFT" maxWidth="Infinity" spacing="10.0"` with
  optional left actions, `<Region HBox.hgrow="ALWAYS"/>`, then `Save to disk` and
  `Cancel`/`Close` on the right.
- A dialog controller extends `DialogController<XxxDialog, M>` and is annotated
  `@JavaFXSpringController`.
- `DialogController.buildDialog(XxxDialog.class, ownerStage, DialogIcon.INFO, true)` returns the
  controller, already attached to a transparent, draggable stage.
- Overriding `onViewLoaded()` in a dialog calls `super.onViewLoaded()`, otherwise the window is
  no longer draggable.
- `SceneListener` is implemented only when the widget must react to being shown or hidden:
  `MainWindowController` (device init, key handlers) and `ProgressDialogController`
  (attached/detached flag). Everything else is handled by `PropertiesHelper`.
- Dialog forms are one-way. The controls keep the draft; the model stores the last valid state.
  A change handler validates the draft and only then commits it:

  ```java
  setModel(ModelHelper.forgeMMVM(new RemoteAccessModel()));
  PropertiesHelper.onChange(hostField, this::onFormChange);

  private void onFormChange() {
      getModel().updateFromDraft(hostField.getText(), portField.getText(), passwordField.getText());
  }
  ```

  The model exposes `invalid` and `errorMessage`; the FXML binds derived state only:

  ```xml
  <Label text="${controller.model.errorMessage}"
         visible="${controller.model.invalid}"
         managed="${controller.model.invalid}"/>
  <Button text="Ok" onAction="#onOk" disable="${controller.model.invalid}"/>
  ```

  The Ok button is disabled while the draft is invalid, so the model never holds an invalid value.

## 5. MVVM model

The model is a plain POJO. It contains **no JavaFX property**:

```java
@Getter
@Setter
public class MainModel {
    private static MainModel observableInstance = null;
    @NotObservable
    private final Map<DeviceStateId, DeviceState> deviceStates = new HashMap<>();
    private List<String> devices = new ArrayList<>();
    private DeviceState currentDeviceState;

    public static MainModel getObservableInstance() {
        if (observableInstance == null) {
            observableInstance = ModelHelper.forgeMMVM(new MainModel());
        }
        return observableInstance;
    }
}
```

- Create models with `ModelHelper.forgeMMVM(...)`, never by hand-written `SimpleStringProperty`
  fields. ByteBuddy subclasses the POJO, adds `xxxProperty()` for each field, redirects
  getters/setters to the property, wraps lists in `ObservableList`, and forges object values
  assigned through setters.
- The model class needs a default constructor, otherwise the forge throws
  `ModelHelperException`.
- `@NotObservable` marks fields that must stay untouched: static caches, final maps mutated in
  place, loggers.
- Expose one instance per application through `getObservableInstance()`.
- `getObservableInstance()` is for the application model. A transient view model (dialog, wizard)
  is forged per instance, usually in `onViewLoaded()`:
  `setModel(ModelHelper.forgeMMVM(new XxxModel()))`.
- The forge updates the generated JavaFX property on the FX thread, but it writes the backing
  field directly. Code that reads the model to update the UI still wraps its work in
  `runOnJavaFXThread`.
- `bindingManager.observePath("a.b.c", listener)` and `resolvePath("a.b.c")` only work on a
  forged model. `resolvePropertyPath` appends `Property` and evaluates it with SpEL.
- Known limitation: an object created once and mutated in place without a setter is not
  reforged. Assign nested objects through setters when they must become observable.

### 5.1 Model thread affinity (global design choice)

Observable model setters are callable from **any thread**. Callers must not add
`Platform.runLater` around model mutations: `ModelHelper` is the single
marshalling point.

- A setter writes the backing field immediately and updates the generated
  JavaFX property through the FX thread: immediately when already on the FX
  thread, otherwise via `Platform.runLater`.
- This is required because JavaFX properties and bindings are not thread-safe:
  setting a property fires its listeners synchronously on the calling thread,
  and a listener touching the scene graph from a non-FX thread raises
  `IllegalStateException: Not on FX application thread`. JavaFX provides no
  native cross-thread notification dispatch; `Task`/`Service` ultimately post
  to the FX thread too.
- Never bypass `ModelHelper` with `xxxProperty().set(...)` from a non-FX
  thread.
- Off the FX thread, a `setX()` followed by `getX()` on the same thread can
  still read the previous value because the property update is queued. Do not
  rely on immediate read-after-write off the FX thread; when a deterministic
  barrier is required, run the block on the FX thread with
  `runOnJavaFXThread`.
- Typical valid use: a SysEx receiver thread updates the observable model
  directly; the UI follows transparently through `ModelHelper`.
- Outbound MIDI/hardware work (mode changes, patch sends, `modeLoadTimeMs`
  waits) stays off the FX thread and must never be interleaved inside a
  model/binding update phase.

## 6. Events and widget identifiers

A widget talks to its owner through typed events, never through a reference to the parent.

```java
@Getter
public class SelectionChangedEvent<T> extends Event {
    private final String widgetId;
    private final List<Integer> selectedIndexes;
    private final List<T> selectedItems;

    public SelectionChangedEvent(Object view, EventTarget target, EventType<?> eventType,
                                 String widgetId, List<Integer> selectedIndexes,
                                 List<T> selectedItems) {
        super(view, target, eventType);
        ...
    }
}
```

- The event extends `javafx.event.Event`, declares `@Getter` fields, and its constructor accepts
  `(Object source, EventTarget target, EventType<?> eventType, ...payload)` in that order.
  `EventHelper.forge` uses the first declared constructor and prepends the three standard
  arguments.
- Never declare an `EventType` constant in the event class: `EventHelper.getEventType` creates
  and caches one per class, named after the class.
- Emit with `fireEvent(XxxEvent.class, args...)`; listen with
  `addEventListener(XxxEvent.class, this::handler)` in `onViewLoaded()`.
- Both helpers are no-ops in SceneBuilder and active only in the real application.
- Any event identifying its emitter carries a `WidgetIdentifiers.WIDGET_ID_*` constant. The
  constant value is the `fx:id` of the widget in the parent FXML (`fx:id` also sets
  `Node.getId()`, which the widget sends as `getView().getId()`).
- The owner dispatches on the identifier with a `switch` (pattern matching for the payload
  type), as `MainWindowController.onSelectionChanged` does.
- Distinguish user actions from programmatic updates (`userAction` flag,
  `ListHelper.addSelectionChangeByUserListener`) and only fire on user actions. Use
  `Platform.runLater` inside a selection callback: mutating the selection during a list update
  raises `UnsupportedOperationException`.
- A handler declared in the parent FXML (`onEditButtonClick="#onEditButtonClick"`) is invoked
  by the widget itself through `getView().onEditButtonClickProperty()`, so the wiring stays
  declarative. The widget then re-emits its own domain event.

## 7. Spring Boot bootstrap

- `JavaFXApplication extends Application` builds the Spring context in `init()`, then calls
  `ControllerHelper.setNonSceneBuilderLaunch(true)` and
  `ControllerHelper.setSpringContext(context)`. `start()` publishes `StageReadyEvent`;
  `stop()` terminates workers, closes MIDI ports and the context.
- `StageReadyListener` is a `@Component` listening to `StageReadyEvent`. It creates the root
  view (`new MainWindow()`), wraps it in a `Scene`, applies the title from
  `@Value("${spring.application.ui.title}")` and shows the stage.
- Views are created with `new`, controllers come from Spring.
- `isNonSceneBuilderLaunch()` is `false` inside SceneBuilder and `true` in the real
  application. Despite its name, it is the "we are running for real" flag.
- Do not use `Application` as a Spring bean; the wiring above is the only supported bootstrap.

## 8. CSS

- A widget that needs its own styles ships a CSS file next to its FXML, referenced from
  `fx:root`: `stylesheets="@IconButton.css"` or, when sharing theme files,
  `stylesheets="@../../MainWindow.css,@../DialogCommon.css,@./GenericDialog.css"`.
- The root window CSS owns the theme and its variables:

```css
.root {
    -theme-color: #005678;
    -accent-color: #FF8000;
    -text-color: #FFFFFFAA;
}
.mainWindow {
    -fx-background-color: radial-gradient(center 100% 100%, radius 100%, #000000, -theme-color);
}
```

- Theme colours (`-theme-color`, `-accent-color`, ...) are declared once in the `.root` block and
  referenced through `var()` style lookups (`-fx-text-fill: -accent-color`). Never hardcode in a
  dialog/widget CSS a colour that is already exposed as a theme variable.
- Style with `styleClass`, never `id`. State changes use pseudo-classes
  (`pseudoClassStateChanged(PseudoClass.getPseudoClass("selected"), value)`), not inline styles.
- Any button with an icon reuses the `IconButton` widget:
  `<IconButton iconClass="button-icon,icon-save" text="Save to disk" tooltipText="Save to disk"/>`.
  Never build an iconic button from scratch with a `<Button><graphic><Region styleClass="icon-..."/>
  </graphic></Button>`, and never define ad-hoc `.icon-*` SVG shapes in a dialog/widget CSS. Add
  the missing SVG path to `IconButton.css` and reuse it. `IconButton` is a `Button`, so `text`,
  `onAction`, `defaultButton` and `cancelButton` work as usual.

## 9. Forbidden

- Editing `target/generated-sources/**` or committing it.
- Writing a JavaFX property by hand in a model class.
- `new XxxController()`, or a controller annotated with plain `@Component`.
- `fx:id` on the root of a generated widget.
- FXML or CSS outside `src/main/java` next to their controller.
- An FXML without `<fx:root type="...">`, except the documented `AppMenu` fragment.
- `new Thread` for application work, or UI mutations outside the FX thread helpers.
- String literals for widget identifiers instead of `WidgetIdentifiers` constants.
- Layout, sizing or static children assembly in Java.
- Binding derived UI state in Java (`disableProperty().bind(...)`, `visibleProperty().bind(...)`,
  `textProperty().bind(...)`, ...) when an FXML expression can declare it.
- Centering a dialog title or styling it outside the shared `dialogTitle` class.
- Redeclaring the dialog shadow, card, title label, outer padding or horizontal margins in an
  editing dialog FXML; extend `MpmDialog` instead.
- Creating an iconic button from scratch (custom graphic `Region` and `.icon-*` CSS in a dialog
  or widget) instead of reusing `IconButton`.
- A boolean widget property declared as `String`.
- Constructor injection in a controller.

## 10. Checklists

### Add a widget

1. Create the package under `javafx/widgets/<area>/`.
2. Write `Xxx.fxml` with `fx:root`, `type`, `fx:controller`, `styleClass` and stylesheet.
3. Declare the widget parameters as `DEFINE PROPERTY` comments directly under `fx:root`.
4. Write `XxxController` extending `Controller<Xxx, M>` with `@JavaFXSpringController` and a
   public no-argument constructor.
5. Bind the model in `onViewLoaded()`; implement `public onXxxChange` for each parameter.
6. Instantiate the widget by class name in the owner FXML.
7. If it emits an event, give it an `fx:id` and add the matching `WIDGET_ID_*` constant.
8. Build with `mvn -pl apps/midi-preset-manager -am package` and check the generator output has
   no `Warning, skip file`.

### Test an FXML view headless

Add a JUnit test that actually loads the dialog or widget through its generated view class, so
FXML syntax, `fx:id` injection, expressions and controller wiring are validated at build time:

- JavaFX 26 ships a headless Glass platform. Configure Surefire with
  `-Dglass.platform=headless -Dprism.order=sw` (already set in the MPM POM) so the test runs on
  CI without a display. `java.awt.headless` is an AWT/Swing property and has no effect on JavaFX.
- Start `Platform.startup(...)` once, load the view inside `Platform.runLater(...)`, wait with a
  `CountDownLatch`, and rethrow any stored `Throwable` from the test thread.
- Assert node/controller state (`getStatesList()`, `isDisabled()`, text, visibility), never
  rendered pixels.
- Keep JavaFX tests in one thread/JVM; do not run several JavaFX tests in parallel. Reuse
  `JavaFxTestSupport` for startup and `runOnFxThread`: it disables implicit exit with
  `Platform.setImplicitExit(false)`, otherwise closing the last test `Stage` shuts the shared
  toolkit down and every later `Platform.runLater` times out.
- Generated widget property listeners are installed only when
  `ControllerHelper.isNonSceneBuilderLaunch()` is true and are attached when the widget's
  `Stage` is shown. To test widget properties (`AttributeSelector`, `PatchScore`,
  `HexaDataViewer`, ...), set that flag before constructing the widget, show it in a `Stage`,
  close the stage, then restore the flag in a `finally` block.
- Dialogs whose controllers need `@Autowired` services can be loaded headlessly by returning a
  pre-built controller from a mocked `ConfigurableApplicationContext` set through
  `ControllerHelper.setSpringContext(...)` (also stub the layout and `IconButton` controllers
  used by the parent FXML). Restore the previous context in a `finally` block.

### Add a JavaFX application

1. First extract `com.hypercube.util.javafx` and `JavaFXGenerator.java` into a shared module,
   then depend on it (do not copy the toolkit).
2. Spring Boot parent, `javafx-base/graphics/controls/fxml` (version 21, `javafx.classifier`),
   Ikonli, ByteBuddy.
3. Add the generator execution, the generated source root and the `src/main/java` resource
   block to the POM.
4. Add the bootstrap pair: `JavaFXApplication` and `StageReadyListener`, plus the
   `StageReadyEvent`.
5. Reuse `WidgetIdentifiers` and the event classes pattern; keep one `MainModel` forged model.
6. Verify a window opens with SceneBuilder previews working on every FXML.

## 11. Known exceptions and legacy

- `AppMenu.fxml` is the only FXML without `fx:root`: it is a plain `MenuBar` fragment included
  with `<fx:include>` whose controller implements `Initializable` and calls `setView(root)`.
  This is allowed only for a fragment that has no widget property and is never instantiated by
  class name. Its controller also binds the model in `@PostConstruct` because it has no
  generated view and no `onViewLoaded()` phase.
- Legacy to avoid in new code:
  - boolean properties declared as `String` (`AttributeSelector.allowMultiSelection`),
  - `public @FXML` fields,
  - manual getters/setters in `Controller` next to Lombok annotations,
  - `GenericDialogController` binds `textValue` bidirectionally; new dialogs use the one-way form
    pattern of section 4.5.
- Existing files are not to be realigned by force: these rules apply to new code and to files
  already being modified.
