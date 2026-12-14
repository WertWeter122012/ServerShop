// MainApp.java
package com.ServerShop.app;

import com.ServerShop.app.service.XmlBackupService;
import com.ServerShop.app.service.PdfExportService;
import com.ServerShop.app.service.AnalyticsService;
import com.ServerShop.app.exceptions.ValidationException;
import com.ServerShop.app.models.Client;
import com.ServerShop.app.models.Contract;
import com.ServerShop.app.models.ContractItem;
import com.ServerShop.app.models.Equipment;
import com.ServerShop.app.models.Lead;
import com.ServerShop.app.util.Validator;
import com.ServerShop.app.threads.ReportPipelineService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.util.StringConverter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

public class MainApp extends Application {

    private EntityManagerFactory emf;
    private EntityManager em;
    private BorderPane rootLayout;
    private VBox contentArea;
    private VBox sidebarBox;
    private String currentTheme = "light";
    private String currentPage = "dashboard";
    private static final Logger LOG = LogManager.getLogger(MainApp.class);

    private record ActionDef<T>(String label, String style, Consumer<T> handler) {}

    @Override
    public void init() {
        LOG.info("Инициализация приложения ServerShop");
        try {
            emf = Persistence.createEntityManagerFactory("kurs_persistence_h2");
            em = emf.createEntityManager();
            LOG.info("Подключение к базе данных установлено");
        } catch (Exception e) {
            LOG.error("Не удалось инициализировать базу данных", e);
            throw new RuntimeException("Не удалось инициализировать базу данных", e);
        }
    }

    @Override
    public void start(Stage primaryStage) {
        rootLayout = new BorderPane();
        rootLayout.getStyleClass().add("root");
        sidebarBox = createSidebar();
        rootLayout.setLeft(sidebarBox);

        contentArea = new VBox(20);
        contentArea.getStyleClass().add("content-pane");
        contentArea.setMinWidth(Region.USE_COMPUTED_SIZE);

        ScrollPane scroll = new ScrollPane(contentArea);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("content-scroll");
        rootLayout.setCenter(scroll);

        showDashboard();

        Scene scene = new Scene(rootLayout, 1100, 700);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        scene.widthProperty().addListener((o, old, w) -> applyCompact(w.doubleValue()));
        applyCompact(scene.getWidth());

        primaryStage.setTitle("ServerShop Management");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(360);
        primaryStage.setMinHeight(480);
        primaryStage.show();
    }

    @Override
    public void stop() {
        LOG.info("Завершение работы приложения");
        if (em != null) { em.close(); LOG.debug("EntityManager закрыт"); }
        if (emf != null) { emf.close(); LOG.debug("EntityManagerFactory закрыт"); }
    }

    private void applyCompact(double width) {
        boolean compact = width < 900;
        boolean narrow = width < 620;
        if (compact) { if (!rootLayout.getStyleClass().contains("compact")) rootLayout.getStyleClass().add("compact"); }
        else rootLayout.getStyleClass().remove("compact");
        if (narrow) { if (!rootLayout.getStyleClass().contains("narrow")) rootLayout.getStyleClass().add("narrow"); }
        else rootLayout.getStyleClass().remove("narrow");
        if (narrow) { sidebarBox.setMinWidth(96); sidebarBox.setPrefWidth(104); sidebarBox.setMaxWidth(112); }
        else if (compact) { sidebarBox.setMinWidth(140); sidebarBox.setPrefWidth(150); sidebarBox.setMaxWidth(160); }
        else { sidebarBox.setMinWidth(200); sidebarBox.setMaxWidth(300); sidebarBox.setPrefWidth(Math.min(300, Math.max(200, width * 0.22))); }
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(10);
        sidebar.getStyleClass().add("sidebar");

        Label title = new Label("SERVER");
        title.getStyleClass().add("sidebar-title");
        Label titleHighlight = new Label("SHOP");
        titleHighlight.getStyleClass().addAll("sidebar-title", "highlight");
        sidebar.getChildren().add(new HBox(0, title, titleHighlight));
        sidebar.getChildren().add(new Separator());

        String[][] menuItems = {
                {"Главная", "dashboard"},
                {"Клиенты", "clients"},
                {"Оборудование", "equipment"},
                {"Контракты", "contracts"},
                {"Лиды", "leads"}
        };

        for (String[] item : menuItems) {
            Button btn = new Button(item[0]);
            btn.getStyleClass().add("nav-button");
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setOnAction(e -> {
                sidebar.getChildren().stream()
                        .filter(node -> node instanceof Button)
                        .forEach(node -> node.getStyleClass().remove("active"));
                btn.getStyleClass().add("active");
                currentPage = item[1];
                switch (item[1]) {
                    case "dashboard" -> showDashboard();
                    case "clients" -> showClients();
                    case "equipment" -> showEquipment();
                    case "contracts" -> showContracts();
                    case "leads" -> showLeads();
                }
            });
            sidebar.getChildren().add(btn);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        sidebar.getChildren().add(spacer);

        Button themeBtn = new Button(currentTheme.equals("light") ? "Тёмная тема" : "Светлая тема");
        themeBtn.getStyleClass().add("nav-button");
        themeBtn.setMaxWidth(Double.MAX_VALUE);
        themeBtn.setOnAction(e -> {
            toggleTheme();
            themeBtn.setText(currentTheme.equals("light") ? "Тёмная тема" : "Светлая тема");
        });
        sidebar.getChildren().add(themeBtn);

        Button exitBtn = new Button("Выход");
        exitBtn.getStyleClass().addAll("nav-button", "exit-btn");
        exitBtn.setMaxWidth(Double.MAX_VALUE);
        exitBtn.setOnAction(e -> {
            em.close();
            emf.close();
            System.exit(0);
        });
        sidebar.getChildren().add(exitBtn);

        return sidebar;
    }

    private void toggleTheme() {
        Scene scene = rootLayout.getScene();
        FadeTransition fadeOut = new FadeTransition(Duration.millis(200), contentArea);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setOnFinished(e -> {
            String css = currentTheme.equals("light") ? "/style-dark.css" : "/style.css";
            var url = getClass().getResource(css);
            if (url != null) {
                scene.getStylesheets().clear();
                scene.getStylesheets().add(url.toExternalForm());
            }
            currentTheme = currentTheme.equals("light") ? "dark" : "light";
            switch (currentPage) {
                case "dashboard" -> showDashboard();
                case "clients" -> showClients();
                case "equipment" -> showEquipment();
                case "contracts" -> showContracts();
                case "leads" -> showLeads();
            }
            FadeTransition fadeIn = new FadeTransition(Duration.millis(200), contentArea);
            fadeIn.setFromValue(0.0);
            fadeIn.setToValue(1.0);
            fadeIn.play();
        });
        fadeOut.play();
    }

    private void fadeInNode(Node node) {
        node.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(300), node);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.play();
    }

    private void scaleTo(Button b, double v) {
        ScaleTransition st = new ScaleTransition(Duration.millis(100), b);
        st.setToX(v);
        st.setToY(v);
        st.play();
    }

    private void wireHover(Button b) {
        b.setOnMouseEntered(e -> scaleTo(b, 1.1));
        b.setOnMouseExited(e -> scaleTo(b, 1.0));
    }

    private Button topButton(String text, String styleClass, Runnable r) {
        Button b = new Button(text);
        b.getStyleClass().addAll("action-btn", styleClass);
        b.setOnAction(e -> r.run());
        wireHover(b);
        return b;
    }

    private Button topButton(String text, Runnable r) {
        Button b = new Button(text);
        b.getStyleClass().add("action-btn");
        b.setOnAction(e -> r.run());
        wireHover(b);
        return b;
    }

    private FlowPane topButtons(Button... buttons) {
        FlowPane pane = new FlowPane(15, 15);
        pane.setAlignment(Pos.CENTER_LEFT);
        pane.getChildren().addAll(buttons);
        return pane;
    }

    private void wireValidation(Dialog<?> dialog, ButtonType saveType, Runnable check) {
        Button okButton = (Button) dialog.getDialogPane().lookupButton(saveType);
        okButton.addEventFilter(ActionEvent.ACTION, e -> {
            try {
                check.run();
            } catch (ValidationException ex) {
                e.consume();
                showError("Ошибка валидации", ex.getMessage());
            }
        });
    }

    private <T> TableView<T> createTable(ObservableList<T> items) {
        TableView<T> table = new TableView<>(items);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setMinHeight(480);
        table.setMaxHeight(Double.MAX_VALUE);
        table.setMaxWidth(Double.MAX_VALUE);
        return table;
    }

    private <T> void fitColumn(TableColumn<T, ?> col, TableView<T> table, double fraction, double min) {
        col.setMinWidth(min);
        col.prefWidthProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(min, table.getWidth() * fraction - 2),
                table.widthProperty()));
    }

    private <T> TableColumn<T, Integer> intColumn(String title, String prop) {
        TableColumn<T, Integer> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        return col;
    }

    private <T> TableColumn<T, String> textColumn(String title, String prop) {
        TableColumn<T, String> col = new TableColumn<>(title);
        col.setCellValueFactory(new PropertyValueFactory<>(prop));
        return col;
    }

    private <T> TableColumn<T, Void> createActionsColumn(List<ActionDef<T>> defs) {
        TableColumn<T, Void> col = new TableColumn<>("Действия");
        col.setCellFactory(c -> new TableCell<>() {
            private final HBox pane = new HBox(8);
            {
                for (ActionDef<T> def : defs) {
                    Button b = new Button(def.label());
                    b.getStyleClass().addAll("action-btn", def.style());
                    wireHover(b);
                    b.setOnAction(e -> {
                        T value = getTableRow() == null ? null : getTableRow().getItem();
                        if (value != null) def.handler().accept(value);
                    });
                    pane.getChildren().add(b);
                }
            }
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : pane);
            }
        });
        return col;
    }

    private GridPane createGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        ColumnConstraints labelCol = new ColumnConstraints();
        labelCol.setMinWidth(140);
        labelCol.setPrefWidth(200);
        ColumnConstraints fieldCol = new ColumnConstraints();
        fieldCol.setMinWidth(160);
        fieldCol.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labelCol, fieldCol);
        return grid;
    }

    private void applyDialogStyle(Dialog<?> dialog) {
        String css = currentTheme.equals("light") ? "/style.css" : "/style-dark.css";
        var url = getClass().getResource(css);
        if (url != null) {
            dialog.getDialogPane().getStylesheets().add(url.toExternalForm());
        }
        double screen = rootLayout.getScene() != null ? rootLayout.getScene().getWidth() : 520;
        dialog.getDialogPane().setPrefWidth(Math.min(560, Math.max(320, screen - 60)));
        dialog.setResizable(true);
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        applyDialogStyle(alert);
        alert.showAndWait();
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        applyDialogStyle(alert);
        alert.showAndWait();
    }

    private void showPage(VBox container) {
        contentArea.getChildren().clear();
        VBox.setVgrow(container, Priority.ALWAYS);
        contentArea.getChildren().add(container);
        fadeInNode(container);
    }

    private VBox pageContainer(Label title, FlowPane buttons, Node searchRow, TableView<?> table) {
        VBox container = new VBox(16, title, buttons, searchRow, table);
        container.setFillWidth(true);
        VBox.setVgrow(table, Priority.ALWAYS);
        return container;
    }

    private Label pageTitle(String text) {
        Label title = new Label(text);
        title.getStyleClass().add("page-title");
        return title;
    }

    private List<ContractItem> itemsOf(Contract contract) {
        return contract != null && contract.getItems() != null ? contract.getItems() : List.of();
    }

    private boolean isOverdue(Contract c) {
        String status = c.getStatus() == null ? "" : c.getStatus().trim().toUpperCase().replace('Ё', 'Е');
        if (status.equals("ЗАВЕРШЕН")) return false;
        String due = c.getDueDate();
        if (due == null || due.isBlank()) return false;
        try {
            return LocalDate.parse(due.trim(), DateTimeFormatter.ofPattern("dd.MM.yyyy")).isBefore(LocalDate.now());
        } catch (Exception e) {
            return false;
        }
    }

    private void byIdDialog(String title, String prompt, Consumer<Integer> action) {
        TextInputDialog idDialog = new TextInputDialog();
        idDialog.setTitle(title);
        idDialog.setHeaderText(title);
        idDialog.setContentText(prompt);
        applyDialogStyle(idDialog);
        wireValidation(idDialog, ButtonType.OK, () -> Validator.validateId(idDialog.getEditor().getText()));
        idDialog.showAndWait().ifPresent(idStr -> action.accept(Integer.parseInt(idStr.trim())));
    }

    private LocalDate[] choosePeriod(String title) {
        Dialog<LocalDate[]> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText("Выберите период отчёта");
        applyDialogStyle(dialog);
        ButtonType okType = new ButtonType("Сформировать", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okType, ButtonType.CANCEL);
        GridPane grid = createGrid();
        DatePicker from = new DatePicker(LocalDate.now().minusMonths(1));
        DatePicker to = new DatePicker(LocalDate.now());
        grid.add(new Label("С:"), 0, 0); grid.add(from, 1, 0);
        grid.add(new Label("По:"), 0, 1); grid.add(to, 1, 1);
        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(b -> b == okType ? new LocalDate[]{from.getValue(), to.getValue()} : null);
        return dialog.showAndWait().orElse(null);
    }

    // ==================== ПОИСК ====================

    private static boolean matches(String query, String... values) {
        if (query == null || query.isBlank()) return true;
        String q = query.trim().toLowerCase();
        for (String v : values) {
            if (v != null && v.toLowerCase().contains(q)) return true;
        }
        return false;
    }

    private TextField searchField(String prompt) {
        TextField tf = new TextField();
        tf.getStyleClass().add("search-field");
        tf.setPromptText(prompt);
        return tf;
    }

    private HBox buildSearchRow(TextField field) {
        Button clear = new Button("✕");
        clear.getStyleClass().add("search-clear");
        clear.setTooltip(new Tooltip("Очистить поиск"));
        clear.setOnAction(e -> field.clear());
        HBox row = new HBox(8, field, clear);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(field, Priority.ALWAYS);
        return row;
    }

    // ==================== ВЫБОР СУЩНОСТИ (ID или поиск в списке) ====================

    private static final class EntityPicker<T> extends VBox {
        private final RadioButton byId = new RadioButton("По ID");
        private final RadioButton byList = new RadioButton("Поиск в списке");
        private final TextField idField = new TextField();
        private final TextField search = new TextField();
        private final ComboBox<T> combo = new ComboBox<>();
        private final Function<T, Integer> idOf;
        private final Function<T, String> labelOf;
        private final List<T> all;

        EntityPicker(List<T> all, Function<T, Integer> idOf, Function<T, String> labelOf, String searchPrompt) {
            super(8);
            this.all = all;
            this.idOf = idOf;
            this.labelOf = labelOf;

            ToggleGroup group = new ToggleGroup();
            byId.setToggleGroup(group);
            byList.setToggleGroup(group);
            byList.setSelected(true);
            HBox modeRow = new HBox(14, byId, byList);
            modeRow.setAlignment(Pos.CENTER_LEFT);

            idField.setPromptText("Введите ID");
            HBox.setHgrow(idField, Priority.ALWAYS);
            HBox idRow = new HBox(10, new Label("ID:"), idField);
            idRow.setAlignment(Pos.CENTER_LEFT);

            search.setPromptText(searchPrompt);
            search.getStyleClass().add("search-field");
            combo.setMaxWidth(Double.MAX_VALUE);
            combo.setConverter(new StringConverter<T>() {
                @Override public String toString(T t) { return t == null ? "" : labelOf.apply(t); }
                @Override public T fromString(String s) { return null; }
            });
            ObservableList<T> items = FXCollections.observableArrayList(all);
            combo.setItems(items);
            if (!items.isEmpty()) combo.getSelectionModel().selectFirst();
            search.textProperty().addListener((o, ov, nv) -> {
                String q = nv == null ? "" : nv.trim().toLowerCase();
                List<T> filtered = new ArrayList<>();
                for (T t : all) {
                    if (q.isEmpty()
                            || labelOf.apply(t).toLowerCase().contains(q)
                            || String.valueOf(idOf.apply(t)).contains(q)) {
                        filtered.add(t);
                    }
                }
                items.setAll(filtered);
                if (!items.isEmpty()) combo.getSelectionModel().selectFirst();
            });
            VBox listBox = new VBox(8, search, combo);

            idRow.visibleProperty().bind(byId.selectedProperty());
            idRow.managedProperty().bind(byId.selectedProperty());
            listBox.visibleProperty().bind(byList.selectedProperty());
            listBox.managedProperty().bind(byList.selectedProperty());

            setMaxWidth(Double.MAX_VALUE);
            getChildren().addAll(modeRow, idRow, listBox);
        }

        Integer value() {
            if (byId.isSelected()) {
                return Validator.validateId(idField.getText());
            }
            T sel = combo.getValue();
            if (sel == null) {
                throw new ValidationException("Выберите запись из списка или переключитесь на ввод ID.");
            }
            return idOf.apply(sel);
        }
    }

    // ==================== СТАТУС КОНТРАКТА ====================

    private ComboBox<String> statusBox(String current) {
        ComboBox<String> box = new ComboBox<>(FXCollections.observableArrayList("АКТИВЕН", "ЗАВЕРШЕН", "Свой статус…"));
        box.setMaxWidth(Double.MAX_VALUE);
        String norm = Validator.normalizeStatus(current);
        if (norm.equals("АКТИВЕН") || norm.equals("ЗАВЕРШЕН")) {
            box.setValue(norm);
        } else if (current != null && !current.isBlank()) {
            box.setValue("Свой статус…");
        } else {
            box.setValue("АКТИВЕН");
        }
        return box;
    }

    private String resolveStatus(ComboBox<String> box, TextField custom) {
        if ("Свой статус…".equals(box.getValue())) {
            return Validator.normalizeStatus(custom.getText());
        }
        return box.getValue() == null ? "АКТИВЕН" : box.getValue();
    }

    private void wireCustomStatus(ComboBox<String> box, TextField custom) {
        boolean isCustom = "Свой статус…".equals(box.getValue());
        custom.setVisible(isCustom);
        custom.setManaged(isCustom);
        box.valueProperty().addListener((o, ov, nv) -> {
            boolean c = "Свой статус…".equals(nv);
            custom.setVisible(c);
            custom.setManaged(c);
        });
    }

    // ==================== СТРАНИЦЫ ====================

    private void showDashboard() {
        showPage((VBox) createHomePage());
    }

    private void showClients() {
        LOG.debug("Загрузка страницы клиентов");
        FilteredList<Client> filtered = new FilteredList<>(FXCollections.observableArrayList(
                em.createQuery("SELECT c FROM Client c", Client.class).getResultList()), p -> true);
        TableView<Client> table = createTable(filtered);
        TableColumn<Client, Integer> colId = intColumn("ID", "id");
        TableColumn<Client, String> colComp = textColumn("Компания", "nameCompany");
        TableColumn<Client, String> colCont = textColumn("Контактное лицо", "contactName");
        TableColumn<Client, String> colPhone = textColumn("Телефон", "phone");
        TableColumn<Client, Void> colAct = createActionsColumn(List.of(
                new ActionDef<>("Изменить", "edit", this::editClientDialog),
                new ActionDef<>("Удалить", "delete", this::deleteClient)));
        table.getColumns().addAll(colId, colComp, colCont, colPhone, colAct);
        fitColumn(colId, table, 0.08, 50);
        fitColumn(colComp, table, 0.27, 120);
        fitColumn(colCont, table, 0.25, 120);
        fitColumn(colPhone, table, 0.20, 100);
        colAct.setMinWidth(350);
        colAct.setPrefWidth(400);

        TextField search = searchField("Поиск: компания, контакт, телефон или ID…");
        search.textProperty().addListener((o, ov, nv) -> filtered.setPredicate(c ->
                matches(nv, String.valueOf(c.getId()), c.getNameCompany(), c.getContactName(), c.getPhone())));

        showPage(pageContainer(pageTitle("Клиенты"), topButtons(
                topButton("Добавить", this::addClientDialog),
                topButton("Изменить по ID", this::editClientByIdDialog),
                topButton("Удалить по ID", this::deleteClientByIdDialog),
                topButton("Экспорт XML", "export", () -> handleExport("xml_clients")),
                topButton("Экспорт PDF", "pdf", () -> handleExport("pdf_clients"))
        ), buildSearchRow(search), table));
    }

    private void showEquipment() {
        LOG.debug("Загрузка страницы оборудования");
        FilteredList<Equipment> filtered = new FilteredList<>(FXCollections.observableArrayList(
                em.createQuery("SELECT e FROM Equipment e", Equipment.class).getResultList()), p -> true);
        TableView<Equipment> table = createTable(filtered);
        TableColumn<Equipment, Integer> colId = intColumn("ID", "id");
        TableColumn<Equipment, String> colName = textColumn("Название", "name");
        TableColumn<Equipment, String> colCat = textColumn("Категория", "category");
        TableColumn<Equipment, String> colPrice = textColumn("Цена", "basePrice");
        TableColumn<Equipment, Void> colAct = createActionsColumn(List.of(
                new ActionDef<>("Изменить", "edit", this::editEquipmentDialog),
                new ActionDef<>("Удалить", "delete", this::deleteEquipment)));
        table.getColumns().addAll(colId, colName, colCat, colPrice, colAct);
        fitColumn(colId, table, 0.08, 50);
        fitColumn(colName, table, 0.30, 130);
        fitColumn(colCat, table, 0.22, 100);
        fitColumn(colPrice, table, 0.15, 90);
        colAct.setMinWidth(350);
        colAct.setPrefWidth(400);

        TextField search = searchField("Поиск: название, категория, цена или ID…");
        search.textProperty().addListener((o, ov, nv) -> filtered.setPredicate(e ->
                matches(nv, String.valueOf(e.getId()), e.getName(), e.getCategory(), String.valueOf(e.getBasePrice()))));

        showPage(pageContainer(pageTitle("Оборудование"), topButtons(
                topButton("Добавить", this::addEquipmentDialog),
                topButton("Изменить по ID", this::editEquipmentByIdDialog),
                topButton("Удалить по ID", this::deleteEquipmentByIdDialog),
                topButton("Экспорт XML", "export", () -> handleExport("xml_equipment")),
                topButton("Экспорт PDF", "pdf", () -> handleExport("pdf_equipment"))
        ), buildSearchRow(search), table));
    }

    private void showLeads() {
        LOG.debug("Загрузка страницы лидов");
        FilteredList<Lead> filtered = new FilteredList<>(FXCollections.observableArrayList(
                em.createQuery("SELECT l FROM Lead l", Lead.class).getResultList()), p -> true);
        TableView<Lead> table = createTable(filtered);
        TableColumn<Lead, Integer> colId = intColumn("ID", "id");
        TableColumn<Lead, String> colComp = textColumn("Компания", "nameCompany");
        TableColumn<Lead, String> colCont = textColumn("Контакт", "contactName");
        TableColumn<Lead, String> colPhone = textColumn("Телефон", "phone");
        TableColumn<Lead, String> colStatus = textColumn("Статус", "status");
        TableColumn<Lead, Void> colAct = createActionsColumn(List.of(
                new ActionDef<>("Изменить", "edit", this::editLeadDialog),
                new ActionDef<>("Удалить", "delete", this::deleteLead),
                new ActionDef<>("В клиенты", "convert", this::convertLeadToClient)));
        table.getColumns().addAll(colId, colComp, colCont, colPhone, colStatus, colAct);
        fitColumn(colId, table, 0.07, 50);
        fitColumn(colComp, table, 0.22, 110);
        fitColumn(colCont, table, 0.19, 100);
        fitColumn(colPhone, table, 0.17, 100);
        fitColumn(colStatus, table, 0.14, 90);
        colAct.setMinWidth(350);
        colAct.setPrefWidth(400);

        TextField search = searchField("Поиск: компания, контакт, телефон, статус или ID…");
        search.textProperty().addListener((o, ov, nv) -> filtered.setPredicate(l ->
                matches(nv, String.valueOf(l.getId()), l.getNameCompany(), l.getContactName(), l.getPhone(), l.getStatus())));

        showPage(pageContainer(pageTitle("Лиды"), topButtons(
                topButton("Добавить", this::addLeadDialog),
                topButton("Изменить по ID", this::editLeadByIdDialog),
                topButton("Удалить по ID", this::deleteLeadByIdDialog),
                topButton("Перевести в клиента по ID", this::convertLeadByIdDialog),
                topButton("Экспорт XML", "export", () -> handleExport("xml_leads")),
                topButton("Экспорт PDF", "pdf", () -> handleExport("pdf_leads"))
        ), buildSearchRow(search), table));
    }

    private void showContracts() {
        LOG.debug("Загрузка страницы контрактов");
        FilteredList<Contract> filtered = new FilteredList<>(FXCollections.observableArrayList(
                em.createQuery("SELECT c FROM Contract c", Contract.class).getResultList()), p -> true);
        TableView<Contract> table = createTable(filtered);

        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Contract item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("overdue-row");
                if (!empty && item != null && isOverdue(item)) {
                    getStyleClass().add("overdue-row");
                }
            }
        });

        TableColumn<Contract, Integer> colId = intColumn("ID", "id");
        TableColumn<Contract, String> colClient = new TableColumn<>("Клиент");
        colClient.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getClient() != null ? d.getValue().getClient().getNameCompany() : "Не указан"));
        TableColumn<Contract, String> colSign = textColumn("Дата подписания", "signDate");
        TableColumn<Contract, String> colDue = new TableColumn<>("Дата окончания");
        colDue.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDueDate() != null && !d.getValue().getDueDate().isEmpty()
                        ? d.getValue().getDueDate() : "Бессрочно"));
        TableColumn<Contract, String> colStatus = textColumn("Статус", "status");
        TableColumn<Contract, String> colItems = new TableColumn<>("Позиций");
        colItems.setCellValueFactory(d -> new SimpleStringProperty(
                String.valueOf(itemsOf(d.getValue()).size())));
        TableColumn<Contract, Void> colAct = createActionsColumn(List.of(
                new ActionDef<>("Изменить", "edit", this::editContractDialog),
                new ActionDef<>("Удалить", "delete", this::deleteContract),
                new ActionDef<>("Позиции", "items", this::showContractItemsDialog)));
        table.getColumns().addAll(colId, colClient, colSign, colDue, colStatus, colItems, colAct);
        fitColumn(colId, table, 0.06, 50);
        fitColumn(colClient, table, 0.17, 110);
        fitColumn(colSign, table, 0.13, 100);
        fitColumn(colDue, table, 0.13, 100);
        fitColumn(colStatus, table, 0.12, 90);
        fitColumn(colItems, table, 0.08, 70);
        colAct.setMinWidth(350);
        colAct.setPrefWidth(400);

        TextField search = searchField("Поиск: клиент, даты, статус, позиций или ID…");
        search.textProperty().addListener((o, ov, nv) -> filtered.setPredicate(c ->
                matches(nv,
                        String.valueOf(c.getId()),
                        c.getClient() != null ? c.getClient().getNameCompany() : "",
                        c.getSignDate(),
                        c.getDueDate(),
                        c.getStatus(),
                        String.valueOf(itemsOf(c).size()))));

        showPage(pageContainer(pageTitle("Контракты"), topButtons(
                topButton("Сформировать контракт", this::addContractDialog),
                topButton("Изменить по ID", this::editContractByIdDialog),
                topButton("Удалить по ID", this::deleteContractByIdDialog),
                topButton("Экспорт XML", "export", () -> handleExport("xml_contracts")),
                topButton("Экспорт PDF", "pdf", () -> handleExport("pdf_contracts"))
        ), buildSearchRow(search), table));
    }

    // ==================== КЛИЕНТЫ ====================

    private void addClientDialog() {
        LOG.debug("Добавление клиента");
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Добавить клиента");
        dialog.setHeaderText("Введите данные клиента");
        applyDialogStyle(dialog);
        ButtonType saveType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        GridPane grid = createGrid();
        TextField nameCompany = new TextField();
        TextField contactName = new TextField();
        TextField phone = new TextField();
        grid.add(new Label("Название компании:"), 0, 0); grid.add(nameCompany, 1, 0);
        grid.add(new Label("Контактное лицо:"), 0, 1); grid.add(contactName, 1, 1);
        grid.add(new Label("Телефон:"), 0, 2); grid.add(phone, 1, 2);
        dialog.getDialogPane().setContent(grid);
        wireValidation(dialog, saveType, () ->
                Validator.validateClient(nameCompany.getText(), contactName.getText(), phone.getText()));
        dialog.setResultConverter(b -> b == saveType
                ? new String[]{nameCompany.getText(), contactName.getText(), phone.getText()} : null);
        dialog.showAndWait().ifPresent(data -> {
            em.getTransaction().begin();
            Client cl = new Client();
            cl.setNameCompany(data[0].trim());
            cl.setContactName(data[1].trim());
            cl.setPhone(data[2].trim());
            em.persist(cl);
            em.getTransaction().commit();
            em.clear();
            showClients();
        });
    }

    private void editClientDialog(Client client) {
        LOG.debug("Редактирование клиента ID={}", client.getId());
        if (client == null) return;
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Изменить клиента");
        dialog.setHeaderText("Текущие данные: " + client.getNameCompany());
        applyDialogStyle(dialog);
        ButtonType saveType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        GridPane grid = createGrid();
        TextField nameCompany = new TextField(client.getNameCompany());
        TextField contactName = new TextField(client.getContactName());
        TextField phone = new TextField(client.getPhone());
        grid.add(new Label("Название компании:"), 0, 0); grid.add(nameCompany, 1, 0);
        grid.add(new Label("Контактное лицо:"), 0, 1); grid.add(contactName, 1, 1);
        grid.add(new Label("Телефон:"), 0, 2); grid.add(phone, 1, 2);
        dialog.getDialogPane().setContent(grid);
        wireValidation(dialog, saveType, () ->
                Validator.validateClient(nameCompany.getText(), contactName.getText(), phone.getText()));
        dialog.setResultConverter(b -> b == saveType
                ? new String[]{nameCompany.getText(), contactName.getText(), phone.getText()} : null);
        dialog.showAndWait().ifPresent(data -> {
            em.getTransaction().begin();
            Client managed = em.find(Client.class, client.getId());
            if (managed == null) managed = client;
            managed.setNameCompany(data[0].trim());
            managed.setContactName(data[1].trim());
            managed.setPhone(data[2].trim());
            em.merge(managed);
            em.getTransaction().commit();
            em.clear();
            showClients();
        });
    }

    private void deleteClient(Client client) {
        LOG.debug("Удаление клиента ID={}", client.getId());
        if (client == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Подтверждение");
        confirm.setHeaderText("Удалить клиента " + client.getNameCompany() + "?");
        applyDialogStyle(confirm);
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            em.getTransaction().begin();
            Client managed = em.find(Client.class, client.getId());
            if (managed != null) em.remove(managed);
            em.getTransaction().commit();
            em.clear();
            showClients();
        }
    }

    private void editClientByIdDialog() {
        byIdDialog("Изменить клиента", "ID клиента:", id -> {
            Client client = em.find(Client.class, id);
            if (client == null) { showError("Ошибка", "Клиент с ID " + id + " не найден."); return; }
            editClientDialog(client);
        });
    }

    private void deleteClientByIdDialog() {
        byIdDialog("Удалить клиента", "ID клиента:", id -> {
            Client client = em.find(Client.class, id);
            if (client == null) { showError("Ошибка", "Клиент с ID " + id + " не найден."); return; }
            deleteClient(client);
        });
    }

    // ==================== ОБОРУДОВАНИЕ ====================

    private void addEquipmentDialog() {
        LOG.debug("Добавление оборудования");
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Добавить оборудование");
        dialog.setHeaderText("Введите данные оборудования");
        applyDialogStyle(dialog);
        ButtonType saveType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        GridPane grid = createGrid();
        TextField name = new TextField();
        TextField basePrice = new TextField();
        TextField category = new TextField();
        grid.add(new Label("Название:"), 0, 0); grid.add(name, 1, 0);
        grid.add(new Label("Базовая цена:"), 0, 1); grid.add(basePrice, 1, 1);
        grid.add(new Label("Категория:"), 0, 2); grid.add(category, 1, 2);
        dialog.getDialogPane().setContent(grid);
        wireValidation(dialog, saveType, () ->
                Validator.validateEquipment(name.getText(), basePrice.getText(), category.getText()));
        dialog.setResultConverter(b -> b == saveType
                ? new String[]{name.getText(), basePrice.getText(), category.getText()} : null);
        dialog.showAndWait().ifPresent(data -> {
            double price = Double.parseDouble(data[1].trim().replace(',', '.'));
            em.getTransaction().begin();
            Equipment eq = new Equipment();
            eq.setName(data[0].trim());
            eq.setBasePrice(price);
            eq.setCategory(data[2].trim());
            em.persist(eq);
            em.getTransaction().commit();
            em.clear();
            showEquipment();
        });
    }

    private void editEquipmentDialog(Equipment eq) {
        LOG.debug("Редактирование оборудования ID={}", eq.getId());
        if (eq == null) return;
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Изменить оборудование");
        dialog.setHeaderText("Текущее: " + eq.getName());
        applyDialogStyle(dialog);
        ButtonType saveType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        GridPane grid = createGrid();
        TextField name = new TextField(eq.getName());
        TextField basePrice = new TextField(String.valueOf(eq.getBasePrice()));
        TextField category = new TextField(eq.getCategory());
        grid.add(new Label("Название:"), 0, 0); grid.add(name, 1, 0);
        grid.add(new Label("Базовая цена:"), 0, 1); grid.add(basePrice, 1, 1);
        grid.add(new Label("Категория:"), 0, 2); grid.add(category, 1, 2);
        dialog.getDialogPane().setContent(grid);
        wireValidation(dialog, saveType, () ->
                Validator.validateEquipment(name.getText(), basePrice.getText(), category.getText()));
        dialog.setResultConverter(b -> b == saveType
                ? new String[]{name.getText(), basePrice.getText(), category.getText()} : null);
        dialog.showAndWait().ifPresent(data -> {
            double price = Double.parseDouble(data[1].trim().replace(',', '.'));
            em.getTransaction().begin();
            Equipment managed = em.find(Equipment.class, eq.getId());
            if (managed == null) managed = eq;
            managed.setName(data[0].trim());
            managed.setBasePrice(price);
            managed.setCategory(data[2].trim());
            em.merge(managed);
            em.getTransaction().commit();
            em.clear();
            showEquipment();
        });
    }

    private void deleteEquipment(Equipment eq) {
        LOG.debug("Удаление оборудования ID={}", eq.getId());
        if (eq == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Подтверждение");
        confirm.setHeaderText("Удалить оборудование " + eq.getName() + "?");
        applyDialogStyle(confirm);
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            em.getTransaction().begin();
            Equipment managed = em.find(Equipment.class, eq.getId());
            if (managed != null) em.remove(managed);
            em.getTransaction().commit();
            em.clear();
            showEquipment();
        }
    }

    private void editEquipmentByIdDialog() {
        byIdDialog("Изменить оборудование", "ID оборудования:", id -> {
            Equipment eq = em.find(Equipment.class, id);
            if (eq == null) { showError("Ошибка", "Оборудование с ID " + id + " не найдено."); return; }
            editEquipmentDialog(eq);
        });
    }

    private void deleteEquipmentByIdDialog() {
        byIdDialog("Удалить оборудование", "ID оборудования:", id -> {
            Equipment eq = em.find(Equipment.class, id);
            if (eq == null) { showError("Ошибка", "Оборудование с ID " + id + " не найдено."); return; }
            deleteEquipment(eq);
        });
    }

    // ==================== ЛИДЫ ====================

    private void addLeadDialog() {
        LOG.debug("Добавление лида");
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Добавить Лида");
        dialog.setHeaderText("Введите данные Лида");
        applyDialogStyle(dialog);
        ButtonType saveType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        GridPane grid = createGrid();
        TextField nameCompany = new TextField();
        TextField contactName = new TextField();
        TextField phone = new TextField();
        TextField status = new TextField();
        grid.add(new Label("Название компании:"), 0, 0); grid.add(nameCompany, 1, 0);
        grid.add(new Label("Контактное лицо:"), 0, 1); grid.add(contactName, 1, 1);
        grid.add(new Label("Телефон:"), 0, 2); grid.add(phone, 1, 2);
        grid.add(new Label("Статус (пусто = ЗАИНТЕРЕСОВАН):"), 0, 3); grid.add(status, 1, 3);
        dialog.getDialogPane().setContent(grid);
        wireValidation(dialog, saveType, () ->
                Validator.validateLead(nameCompany.getText(), contactName.getText(), phone.getText(), status.getText(), true));
        dialog.setResultConverter(b -> b == saveType
                ? new String[]{nameCompany.getText(), contactName.getText(), phone.getText(), status.getText()} : null);
        dialog.showAndWait().ifPresent(data -> {
            em.getTransaction().begin();
            Lead lead = new Lead();
            lead.setNameCompany(data[0].trim());
            lead.setContactName(data[1].trim());
            lead.setPhone(data[2].trim());
            lead.setStatus(data[3].isBlank() ? "ЗАИНТЕРЕСОВАН" : data[3].trim());
            em.persist(lead);
            em.getTransaction().commit();
            em.clear();
            showLeads();
        });
    }

    private void editLeadDialog(Lead lead) {
        LOG.debug("Редактирование лида ID={}", lead.getId());
        if (lead == null) return;
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Изменить Лида");
        dialog.setHeaderText("Текущий: " + lead.getNameCompany());
        applyDialogStyle(dialog);
        ButtonType saveType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        GridPane grid = createGrid();
        TextField nameCompany = new TextField(lead.getNameCompany());
        TextField contactName = new TextField(lead.getContactName());
        TextField phone = new TextField(lead.getPhone());
        TextField status = new TextField(lead.getStatus());
        grid.add(new Label("Название компании:"), 0, 0); grid.add(nameCompany, 1, 0);
        grid.add(new Label("Контактное лицо:"), 0, 1); grid.add(contactName, 1, 1);
        grid.add(new Label("Телефон:"), 0, 2); grid.add(phone, 1, 2);
        grid.add(new Label("Статус:"), 0, 3); grid.add(status, 1, 3);
        dialog.getDialogPane().setContent(grid);
        wireValidation(dialog, saveType, () ->
                Validator.validateLead(nameCompany.getText(), contactName.getText(), phone.getText(), status.getText(), false));
        dialog.setResultConverter(b -> b == saveType
                ? new String[]{nameCompany.getText(), contactName.getText(), phone.getText(), status.getText()} : null);
        dialog.showAndWait().ifPresent(data -> {
            em.getTransaction().begin();
            Lead managed = em.find(Lead.class, lead.getId());
            if (managed == null) managed = lead;
            managed.setNameCompany(data[0].trim());
            managed.setContactName(data[1].trim());
            managed.setPhone(data[2].trim());
            managed.setStatus(data[3].trim());
            em.merge(managed);
            em.getTransaction().commit();
            em.clear();
            showLeads();
        });
    }

    private void deleteLead(Lead lead) {
        LOG.debug("Удаление лида ID={}", lead.getId());
        if (lead == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Подтверждение");
        confirm.setHeaderText("Удалить Лида " + lead.getNameCompany() + "?");
        applyDialogStyle(confirm);
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            em.getTransaction().begin();
            Lead managed = em.find(Lead.class, lead.getId());
            if (managed != null) em.remove(managed);
            em.getTransaction().commit();
            em.clear();
            showLeads();
        }
    }

    private void convertLeadToClient(Lead lead) {
        LOG.debug("Конвертирование лида ID={}", lead.getId());
        if (lead == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Перевод в клиенты");
        confirm.setHeaderText("Перевести лида \"" + lead.getNameCompany() + "\" в клиенты?");
        confirm.setContentText("После перевода лид будет удалён из списка лидов.");
        applyDialogStyle(confirm);
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            em.getTransaction().begin();
            Lead managed = em.find(Lead.class, lead.getId());
            if (managed != null) {
                Client client = new Client();
                client.setNameCompany(managed.getNameCompany());
                client.setContactName(managed.getContactName());
                client.setPhone(managed.getPhone());
                em.persist(client);
                em.remove(managed);
            }
            em.getTransaction().commit();
            em.clear();
            showLeads();
        }
    }

    private void convertLeadByIdDialog() {
        byIdDialog("Перевести лида в клиенты", "ID лида:", id -> {
            Lead lead = em.find(Lead.class, id);
            if (lead == null) { showError("Ошибка", "Лид с ID " + id + " не найден."); return; }
            convertLeadToClient(lead);
        });
    }

    private void editLeadByIdDialog() {
        byIdDialog("Изменить Лида", "ID лида:", id -> {
            Lead lead = em.find(Lead.class, id);
            if (lead == null) { showError("Ошибка", "Лид с ID " + id + " не найден."); return; }
            editLeadDialog(lead);
        });
    }

    private void deleteLeadByIdDialog() {
        byIdDialog("Удалить Лида", "ID лида:", id -> {
            Lead lead = em.find(Lead.class, id);
            if (lead == null) { showError("Ошибка", "Лид с ID " + id + " не найден."); return; }
            deleteLead(lead);
        });
    }

    // ==================== КОНТРАКТЫ ====================

    private void addContractDialog() {
        LOG.debug("Добавление контракта");
        List<Client> clients = em.createQuery("SELECT c FROM Client c", Client.class).getResultList();
        if (clients.isEmpty()) {
            showError("Ошибка", "Сначала добавьте хотя бы одного клиента.");
            return;
        }
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Новый контракт");
        dialog.setHeaderText("Выберите клиента и параметры контракта");
        applyDialogStyle(dialog);
        ButtonType saveType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        EntityPicker<Client> clientPicker = new EntityPicker<>(clients, Client::getId,
                c -> c.getId() + " — " + c.getNameCompany() + " (" + c.getContactName() + ")",
                "Поиск клиента: название, контакт или ID…");
        TextField signDate = new TextField();
        TextField dueDate = new TextField();
        ComboBox<String> status = statusBox(null);
        TextField customStatus = new TextField();
        customStatus.setPromptText("Введите свой статус");
        wireCustomStatus(status, customStatus);

        GridPane grid = createGrid();
        grid.add(new Label("Клиент:"), 0, 0); grid.add(clientPicker, 1, 0);
        grid.add(new Label("Дата подписания (дд.мм.гггг):"), 0, 1); grid.add(signDate, 1, 1);
        grid.add(new Label("Дата окончания (необязательно):"), 0, 2); grid.add(dueDate, 1, 2);
        grid.add(new Label("Статус:"), 0, 3); grid.add(status, 1, 3);
        grid.add(new Label("Свой статус:"), 0, 4); grid.add(customStatus, 1, 4);
        dialog.getDialogPane().setContent(grid);

        wireValidation(dialog, saveType, () -> {
            clientPicker.value();
            Validator.validateContract(signDate.getText(), dueDate.getText(), resolveStatus(status, customStatus), false);
        });
        dialog.setResultConverter(b -> b == saveType
                ? new String[]{String.valueOf(clientPicker.value()), signDate.getText(), dueDate.getText(), resolveStatus(status, customStatus)}
                : null);
        dialog.showAndWait().ifPresent(data -> {
            int clientId = Integer.parseInt(data[0]);
            Client client = em.find(Client.class, clientId);
            if (client == null) { showError("Ошибка", "Клиент с ID " + clientId + " не найден."); return; }
            em.getTransaction().begin();
            Contract contract = new Contract();
            contract.setClient(client);
            contract.setSignDate(data[1].trim());
            if (!data[2].isBlank()) contract.setDueDate(data[2].trim());
            contract.setStatus(Validator.normalizeStatus(data[3]));
            em.persist(contract);
            em.getTransaction().commit();
            em.clear();
            showContractItemsDialog(contract);
        });
    }

    private void editContractDialog(Contract contract) {
        LOG.debug("Редактирование контракта ID={}", contract.getId());
        if (contract == null) return;
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Изменить контракт");
        dialog.setHeaderText("Контракт #" + contract.getId());
        applyDialogStyle(dialog);
        ButtonType saveType = new ButtonType("Сохранить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);
        GridPane grid = createGrid();
        TextField signDate = new TextField(contract.getSignDate() != null ? contract.getSignDate() : "");
        TextField dueDate = new TextField(contract.getDueDate() != null ? contract.getDueDate() : "");
        ComboBox<String> status = statusBox(contract.getStatus());
        TextField customStatus = new TextField(contract.getStatus() != null ? contract.getStatus() : "");
        wireCustomStatus(status, customStatus);
        grid.add(new Label("Дата подписания (дд.мм.гггг):"), 0, 0); grid.add(signDate, 1, 0);
        grid.add(new Label("Дата окончания:"), 0, 1); grid.add(dueDate, 1, 1);
        grid.add(new Label("Статус:"), 0, 2); grid.add(status, 1, 2);
        grid.add(new Label("Свой статус:"), 0, 3); grid.add(customStatus, 1, 3);
        dialog.getDialogPane().setContent(grid);
        wireValidation(dialog, saveType, () ->
                Validator.validateContract(signDate.getText(), dueDate.getText(), resolveStatus(status, customStatus), false));
        dialog.setResultConverter(b -> b == saveType
                ? new String[]{signDate.getText(), dueDate.getText(), resolveStatus(status, customStatus)} : null);
        dialog.showAndWait().ifPresent(data -> {
            em.getTransaction().begin();
            Contract managed = em.find(Contract.class, contract.getId());
            if (managed == null) managed = contract;
            managed.setSignDate(data[0].trim());
            managed.setDueDate(data[1].isBlank() ? null : data[1].trim());
            managed.setStatus(Validator.normalizeStatus(data[2]));
            em.merge(managed);
            em.getTransaction().commit();
            em.clear();
            showContracts();
        });
    }

    private void deleteContract(Contract contract) {
        LOG.debug("Удаление контракта ID={}", contract.getId());
        if (contract == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Подтверждение");
        confirm.setHeaderText("Удалить контракт #" + contract.getId() + "?");
        applyDialogStyle(confirm);
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            em.getTransaction().begin();
            Contract managed = em.find(Contract.class, contract.getId());
            if (managed != null) em.remove(managed);
            em.getTransaction().commit();
            em.clear();
            showContracts();
        }
    }

    private void editContractByIdDialog() {
        byIdDialog("Изменить контракт", "ID контракта:", id -> {
            Contract contract = em.find(Contract.class, id);
            if (contract == null) { showError("Ошибка", "Контракт с ID " + id + " не найден."); return; }
            editContractDialog(contract);
        });
    }

    private void deleteContractByIdDialog() {
        byIdDialog("Удалить контракт", "ID контракта:", id -> {
            Contract contract = em.find(Contract.class, id);
            if (contract == null) { showError("Ошибка", "Контракт с ID " + id + " не найден."); return; }
            deleteContract(contract);
        });
    }

    private void showContractItemsDialog(Contract contractRef) {
        final int contractId = contractRef.getId();
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Позиции контракта #" + contractId);
        dialog.setHeaderText("Поставляемое оборудование");
        applyDialogStyle(dialog);
        double screen = rootLayout.getScene() != null ? rootLayout.getScene().getWidth() : 760;
        dialog.getDialogPane().setPrefWidth(Math.min(760, Math.max(340, screen - 40)));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Contract fresh0 = em.find(Contract.class, contractId);
        if (fresh0 != null && fresh0.getItems() != null) fresh0.getItems().size();

        TableView<ContractItem> table = new TableView<>(FXCollections.observableArrayList(itemsOf(fresh0)));
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(340);
        table.setMinHeight(240);
        table.setMinWidth(620);

        TableColumn<ContractItem, String> colName = new TableColumn<>("Оборудование");
        colName.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEquipment() != null ? d.getValue().getEquipment().getName() : "-"));
        TableColumn<ContractItem, Integer> colQty = new TableColumn<>("Кол-во");
        colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        TableColumn<ContractItem, Double> colDisc = new TableColumn<>("Скидка, %");
        colDisc.setCellValueFactory(new PropertyValueFactory<>("discount"));
        TableColumn<ContractItem, String> colSum = new TableColumn<>("Сумма");
        colSum.setCellValueFactory(d -> {
            ContractItem it = d.getValue();
            double sum = it.getEquipment() != null
                    ? it.getEquipment().getBasePrice() * it.getQuantity() * (1 - it.getDiscount() / 100.0)
                    : 0;
            return new SimpleStringProperty(String.format("%.2f", sum));
        });
        TableColumn<ContractItem, Void> colDel = new TableColumn<>("");
        colDel.setCellFactory(c -> new TableCell<>() {
            private final Button del = new Button("Удалить");
            {
                del.getStyleClass().addAll("action-btn", "delete");
                wireHover(del);
                del.setOnAction(e -> {
                    ContractItem it = getTableView().getItems().get(getIndex());
                    em.getTransaction().begin();
                    ContractItem mi = em.find(ContractItem.class, it.getId());
                    Contract mc = em.find(Contract.class, contractId);
                    if (mc != null && mc.getItems() != null && mi != null) mc.getItems().remove(mi);
                    if (mi != null) em.remove(mi);
                    em.getTransaction().commit();
                    em.clear();
                    Contract f = em.find(Contract.class, contractId);
                    if (f != null && f.getItems() != null) f.getItems().size();
                    getTableView().setItems(FXCollections.observableArrayList(itemsOf(f)));
                });
            }
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : del);
            }
        });
        table.getColumns().addAll(colName, colQty, colDisc, colSum, colDel);
        fitColumn(colName, table, 0.34, 130);
        fitColumn(colQty, table, 0.12, 70);
        fitColumn(colDisc, table, 0.14, 80);
        fitColumn(colSum, table, 0.20, 90);
        fitColumn(colDel, table, 0.20, 100);

        Button addBtn = topButton("Добавить позицию", () -> {
            addContractItemDialog(contractId);
            Contract f = em.find(Contract.class, contractId);
            if (f != null && f.getItems() != null) f.getItems().size();
            table.setItems(FXCollections.observableArrayList(itemsOf(f)));
        });
        VBox box = new VBox(15, table, addBtn);
        box.setPadding(new Insets(10));
        dialog.getDialogPane().setContent(box);
        dialog.showAndWait();
        showContracts();
    }

    private void addContractItemDialog(int contractId) {
        List<Equipment> equipment = em.createQuery("SELECT e FROM Equipment e", Equipment.class).getResultList();
        if (equipment.isEmpty()) {
            showError("Ошибка", "Сначала добавьте хотя бы одну единицу оборудования.");
            return;
        }
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("Новая позиция");
        dialog.setHeaderText("Оборудование для контракта #" + contractId);
        applyDialogStyle(dialog);
        ButtonType saveType = new ButtonType("Добавить", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        EntityPicker<Equipment> eqPicker = new EntityPicker<>(equipment, Equipment::getId,
                e -> e.getId() + " — " + e.getName() + " [" + e.getCategory() + "] " + String.format("%.2f", e.getBasePrice()) + " ₽",
                "Поиск оборудования: название, категория или ID…");
        TextField qty = new TextField();
        TextField disc = new TextField();

        GridPane grid = createGrid();
        grid.add(new Label("Оборудование:"), 0, 0); grid.add(eqPicker, 1, 0);
        grid.add(new Label("Количество:"), 0, 1); grid.add(qty, 1, 1);
        grid.add(new Label("Скидка, % (можно пусто):"), 0, 2); grid.add(disc, 1, 2);
        dialog.getDialogPane().setContent(grid);

        wireValidation(dialog, saveType, () -> {
            eqPicker.value();
            Validator.validateQuantity(qty.getText());
            Validator.validateDiscount(disc.getText());
        });
        dialog.setResultConverter(b -> b == saveType
                ? new String[]{String.valueOf(eqPicker.value()), qty.getText(), disc.getText()} : null);
        dialog.showAndWait().ifPresent(data -> {
            int equipmentId = Integer.parseInt(data[0]);
            int quantity = Integer.parseInt(data[1].trim());
            double discount = data[2].isBlank() ? 0.0 : Double.parseDouble(data[2].trim().replace(',', '.'));
            em.getTransaction().begin();
            Contract managed = em.find(Contract.class, contractId);
            Equipment eq = em.find(Equipment.class, equipmentId);
            if (managed == null || eq == null) {
                em.getTransaction().rollback();
                showError("Ошибка", eq == null
                        ? "Оборудование с ID " + equipmentId + " не найдено."
                        : "Контракт с ID " + contractId + " не найден.");
                return;
            }
            ContractItem item = new ContractItem();
            item.setContract(managed);
            item.setEquipment(eq);
            item.setQuantity(quantity);
            item.setDiscount(discount);
            em.persist(item);
            if (managed.getItems() == null) managed.setItems(new ArrayList<>());
            managed.getItems().add(item);
            em.getTransaction().commit();
            em.clear();
        });
    }

    // ==================== XML ИМПОРТ ====================

    private void importAllFromXml() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Импорт данных из XML");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML files", "*.xml"));
        File file = fileChooser.showOpenDialog(rootLayout.getScene().getWindow());
        if (file != null) {
            LOG.info("Начало импорта XML: {}", file.getAbsolutePath());
            try {
                em.getTransaction().begin();
                XmlBackupService.ImportCounts counts = XmlBackupService.importFromXml(em, file);
                em.getTransaction().commit();
                em.clear();
                LOG.info("Импорт завершён. Клиентов: {}, Оборудования: {}, Лидов: {}, Контрактов: {}, Позиций: {}",
                        counts.clients(), counts.equipment(), counts.leads(), counts.contracts(), counts.contractItems());
                showAlert("Импорт успешен",
                        String.format("Клиентов: %d\nОборудования: %d\nЛидов: %d\nКонтрактов: %d\nПозиций контрактов: %d",
                                counts.clients(), counts.equipment(), counts.leads(), counts.contracts(), counts.contractItems()));
                switch (currentPage) {
                    case "clients" -> showClients();
                    case "equipment" -> showEquipment();
                    case "leads" -> showLeads();
                    case "contracts" -> showContracts();
                    default -> showDashboard();
                }
            } catch (ValidationException ex) {
                LOG.warn("Ошибка валидации при импорте: {}", ex.getMessage());
                if (em.getTransaction().isActive()) em.getTransaction().rollback();
                showError("Ошибка валидации при импорте", ex.getMessage());
            } catch (Exception e) {
                LOG.error("Ошибка импорта XML", e);
                if (em.getTransaction().isActive()) em.getTransaction().rollback();
                showError("Ошибка импорта", "Проверьте структуру XML-файла.\n" + e.getMessage());
            }
        } else {
            LOG.debug("Импорт отменён пользователем");
        }
    }

    // ==================== МНОГОПОТОЧНЫЙ ОТЧЁТ ====================

    private void runThreadedHtmlReport() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Выберите исходный XML для конвейера");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML files", "*.xml"));
        File source = chooser.showOpenDialog(rootLayout.getScene().getWindow());
        if (source == null) return;
        File edited = new File(source.getParentFile(), "server_shop_edited.xml");
        File html = new File(source.getParentFile(), "server_shop_report.html");
        File pdf = new File(source.getParentFile(), "server_shop_report.pdf");

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Многопоточный конвейер отчёта");
        dialog.setHeaderText("Поток 1 → Поток 2 → Поток 3");
        applyDialogStyle(dialog);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.getDialogPane().setPrefWidth(640);

        TextArea logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefRowCount(16);
        logArea.setWrapText(true);
        dialog.getDialogPane().setContent(logArea);

        Button closeButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.CLOSE);
        closeButton.setDisable(true);
        dialog.show();

        Consumer<String> log = message -> Platform.runLater(() -> logArea.appendText(message + "\n"));
        ReportPipelineService.start(source, edited, html, pdf, log, () -> Platform.runLater(() -> {
            logArea.appendText("\nВсе потоки завершены (join).\nHTML: " + html.getAbsolutePath()
                    + "\nPDF: " + pdf.getAbsolutePath());
            closeButton.setDisable(false);
        }));
    }

    // ==================== ГЛАВНАЯ СТРАНИЦА — АНАЛИТИКА ====================

    private Node createHomePage() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(20));
        root.getStyleClass().add("dashboard");

        Label title = new Label("Аналитика");
        title.getStyleClass().add("page-title");

        HBox topBar = new HBox(15);
        topBar.setAlignment(Pos.CENTER_LEFT);
        Button exportBtn = new Button("Экспорт данных");
        exportBtn.getStyleClass().add("btn-primary");
        exportBtn.setOnAction(e -> showExportDialog());
        Button importBtn = new Button("Импорт XML");
        importBtn.getStyleClass().add("btn-primary");
        importBtn.setOnAction(e -> importAllFromXml());
        Button pipelineBtn = new Button("отчёт (3 потока)");
        pipelineBtn.getStyleClass().add("btn-primary");
        pipelineBtn.setOnAction(e -> runThreadedHtmlReport());
        topBar.getChildren().addAll(exportBtn, importBtn, pipelineBtn);

        FlowPane periodBox = new FlowPane(10, 10);
        periodBox.setAlignment(Pos.CENTER_LEFT);
        Label fromLabel = new Label("С:");
        DatePicker fromDate = new DatePicker(LocalDate.now().minusMonths(1));
        Label toLabel = new Label("По:");
        DatePicker toDate = new DatePicker(LocalDate.now());
        Button refreshBtn = new Button("Обновить");
        refreshBtn.getStyleClass().add("btn-primary");
        periodBox.getChildren().addAll(fromLabel, fromDate, toLabel, toDate, refreshBtn);

        VBox dynamicArea = new VBox(20);
        VBox.setVgrow(dynamicArea, Priority.ALWAYS);
        refreshBtn.setOnAction(e -> refreshDashboard(dynamicArea, fromDate.getValue(), toDate.getValue()));
        root.getChildren().addAll(title, topBar, periodBox, dynamicArea);
        refreshDashboard(dynamicArea, fromDate.getValue(), toDate.getValue());
        return root;
    }

    private void refreshDashboard(VBox area, LocalDate from, LocalDate to) {
        area.getChildren().clear();
        area.getChildren().add(buildStats(from, to));

        Label overdueTitle = new Label("Просроченные контракты");
        overdueTitle.getStyleClass().add("section-title");
        overdueTitle.setWrapText(true);
        overdueTitle.setMaxWidth(Double.MAX_VALUE);
        area.getChildren().add(overdueTitle);
        area.getChildren().add(buildOverdueTable());

        Label topTitle = new Label("Топ клиентов по сумме выполненных контрактов");
        topTitle.getStyleClass().add("section-title");
        topTitle.setWrapText(true);
        topTitle.setMaxWidth(Double.MAX_VALUE);
        area.getChildren().add(topTitle);
        area.getChildren().add(buildTopClientsTable(5));

        Label eqTitle = new Label("Топ оборудования по сумме продаж");
        eqTitle.getStyleClass().add("section-title");
        eqTitle.setWrapText(true);
        eqTitle.setMaxWidth(Double.MAX_VALUE);
        area.getChildren().add(eqTitle);
        area.getChildren().add(buildTopEquipmentTable(5));
    }

    private FlowPane buildStats(LocalDate from, LocalDate to) {
        AnalyticsService.PeriodStats ps = AnalyticsService.getCompletedContractsCount(from, to);
        AnalyticsService.FinancialSummary fs = AnalyticsService.getFinancialSummary(from, to);
        List<AnalyticsService.OverdueContract> overdue = AnalyticsService.getOverdueContracts();
        VBox card1 = makeCard("Выполнено контрактов", String.valueOf(ps.count()));
        VBox card2 = makeCard("Выручка", String.format("%.2f ₽", fs.revenue()));
        VBox card3 = makeCard("Средний чек", String.format("%.2f ₽", fs.average()));
        VBox card4 = makeCard("Просрочено", String.valueOf(overdue.size()));
        FlowPane row = new FlowPane(15, 15);
        row.getChildren().addAll(card1, card2, card3, card4);
        return row;
    }

    private VBox makeCard(String label, String value) {
        VBox card = new VBox(8);
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().add("stat-card");
        Label lbl = new Label(label);
        lbl.getStyleClass().add("stat-label");
        Label val = new Label(value);
        val.getStyleClass().add("stat-value");
        card.getChildren().addAll(lbl, val);
        return card;
    }

    private TableView<AnalyticsService.OverdueContract> buildOverdueTable() {
        TableView<AnalyticsService.OverdueContract> table = new TableView<>();
        table.getStyleClass().add("data-table");
        table.setMaxWidth(Double.MAX_VALUE);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setMinHeight(420);
        table.setPrefHeight(420);

        TableColumn<AnalyticsService.OverdueContract, Integer> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(f -> new SimpleIntegerProperty(f.getValue().id()).asObject());
        TableColumn<AnalyticsService.OverdueContract, String> clientCol = new TableColumn<>("Клиент");
        clientCol.setCellValueFactory(f -> new SimpleStringProperty(f.getValue().client()));
        TableColumn<AnalyticsService.OverdueContract, String> dueCol = new TableColumn<>("Срок");
        dueCol.setCellValueFactory(f -> new SimpleStringProperty(
                f.getValue().dueDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))));
        TableColumn<AnalyticsService.OverdueContract, Long> daysCol = new TableColumn<>("Дней просрочки");
        daysCol.setCellValueFactory(f -> new SimpleLongProperty(f.getValue().daysOverdue()).asObject());
        TableColumn<AnalyticsService.OverdueContract, Double> sumCol = new TableColumn<>("Сумма");
        sumCol.setCellValueFactory(f -> new SimpleDoubleProperty(f.getValue().sum()).asObject());
        sumCol.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("%.2f", item));
            }
        });
        table.getColumns().addAll(idCol, clientCol, dueCol, daysCol, sumCol);
        fitColumn(idCol, table, 0.10, 60);
        fitColumn(clientCol, table, 0.30, 180);
        fitColumn(dueCol, table, 0.20, 120);
        fitColumn(daysCol, table, 0.20, 130);
        fitColumn(sumCol, table, 0.20, 130);
        table.getItems().addAll(AnalyticsService.getOverdueContracts());
        return table;
    }

    private TableView<AnalyticsService.TopClient> buildTopClientsTable(int limit) {
        TableView<AnalyticsService.TopClient> table = new TableView<>();
        table.getStyleClass().add("data-table");
        table.setMaxWidth(Double.MAX_VALUE);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setMinHeight(360);
        table.setPrefHeight(360);

        TableColumn<AnalyticsService.TopClient, Integer> rankCol = new TableColumn<>("#");
        rankCol.setCellValueFactory(f -> new SimpleIntegerProperty(table.getItems().indexOf(f.getValue()) + 1).asObject());
        TableColumn<AnalyticsService.TopClient, String> nameCol = new TableColumn<>("Клиент");
        nameCol.setCellValueFactory(f -> new SimpleStringProperty(f.getValue().name()));
        TableColumn<AnalyticsService.TopClient, Double> sumCol = new TableColumn<>("Сумма");
        sumCol.setCellValueFactory(f -> new SimpleDoubleProperty(f.getValue().sum()).asObject());
        sumCol.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("%.2f", item));
            }
        });
        table.getColumns().addAll(rankCol, nameCol, sumCol);
        fitColumn(rankCol, table, 0.12, 50);
        fitColumn(nameCol, table, 0.53, 220);
        fitColumn(sumCol, table, 0.35, 150);
        table.getItems().addAll(AnalyticsService.getTopClients(limit));
        return table;
    }

    private TableView<AnalyticsService.TopItem> buildTopEquipmentTable(int limit) {
        TableView<AnalyticsService.TopItem> table = new TableView<>();
        table.getStyleClass().add("data-table");
        table.setMaxWidth(Double.MAX_VALUE);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setMinHeight(360);
        table.setPrefHeight(360);

        TableColumn<AnalyticsService.TopItem, Integer> rankCol = new TableColumn<>("#");
        rankCol.setCellValueFactory(f -> new SimpleIntegerProperty(table.getItems().indexOf(f.getValue()) + 1).asObject());
        TableColumn<AnalyticsService.TopItem, String> nameCol = new TableColumn<>("Оборудование");
        nameCol.setCellValueFactory(f -> new SimpleStringProperty(f.getValue().name()));
        TableColumn<AnalyticsService.TopItem, Double> sumCol = new TableColumn<>("Сумма");
        sumCol.setCellValueFactory(f -> new SimpleDoubleProperty(f.getValue().sum()).asObject());
        sumCol.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("%.2f", item));
            }
        });
        table.getColumns().addAll(rankCol, nameCol, sumCol);
        fitColumn(rankCol, table, 0.12, 50);
        fitColumn(nameCol, table, 0.53, 220);
        fitColumn(sumCol, table, 0.35, 150);
        table.getItems().addAll(AnalyticsService.getTopEquipmentBySum(limit));
        return table;
    }

    // ==================== ДИАЛОГ ВЫБОРОЧНОГО ЭКСПОРТА ====================

    private void showExportDialog() {
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Экспорт данных");
        dialog.setHeaderText("Выберите тип выгрузки:");
        applyDialogStyle(dialog);
        dialog.getDialogPane().setPrefWidth(560);

        VBox content = new VBox(12);
        content.setPadding(new Insets(10));

        Label xmlLabel = new Label("XML:");
        xmlLabel.getStyleClass().add("export-section-label");
        FlowPane xmlButtons = new FlowPane(8, 8);
        xmlButtons.setAlignment(Pos.CENTER_LEFT);
        xmlButtons.getChildren().addAll(
                makeExportBtn("Всё", "xml_all"),
                makeExportBtn("Клиенты", "xml_clients"),
                makeExportBtn("Лиды", "xml_leads"),
                makeExportBtn("Контракты", "xml_contracts"),
                makeExportBtn("Оборудование", "xml_equipment")
        );

        Label pdfLabel = new Label("PDF:");
        pdfLabel.getStyleClass().add("export-section-label");
        FlowPane pdfButtons = new FlowPane(8, 8);
        pdfButtons.setAlignment(Pos.CENTER_LEFT);
        pdfButtons.getChildren().addAll(
                makeExportBtn("Всё", "pdf_all"),
                makeExportBtn("Клиенты", "pdf_clients"),
                makeExportBtn("Лиды", "pdf_leads"),
                makeExportBtn("Контракты", "pdf_contracts"),
                makeExportBtn("Оборудование", "pdf_equipment"),
                makeExportBtn("Фин. сводка", "pdf_financial"),
                makeExportBtn("Топ клиентов", "pdf_top_clients"),
                makeExportBtn("Топ оборудования", "pdf_top_equipment"),
                makeExportBtn("Кол-во контрактов", "pdf_period_stats")
        );

        content.getChildren().addAll(xmlLabel, xmlButtons, pdfLabel, pdfButtons);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private Button makeExportBtn(String text, String type) {
        Button btn = new Button(text);
        btn.getStyleClass().add("btn-export");
        btn.setMinWidth(Region.USE_PREF_SIZE);
        btn.setTooltip(new Tooltip(text));
        btn.setOnAction(e -> handleExport(type));
        return btn;
    }

    private void handleExport(String type) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Сохранить файл");
        try {
            switch (type) {
                case "xml_all" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML", "*.xml"));
                    chooser.setInitialFileName("server_shop_all.xml");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { XmlBackupService.exportAll(f); showSaved(f); }
                }
                case "xml_clients" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML", "*.xml"));
                    chooser.setInitialFileName("server_shop_clients.xml");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { XmlBackupService.exportClients(f); showSaved(f); }
                }
                case "xml_leads" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML", "*.xml"));
                    chooser.setInitialFileName("server_shop_leads.xml");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { XmlBackupService.exportLeads(f); showSaved(f); }
                }
                case "xml_contracts" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML", "*.xml"));
                    chooser.setInitialFileName("server_shop_contracts.xml");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { XmlBackupService.exportContracts(f); showSaved(f); }
                }
                case "xml_equipment" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML", "*.xml"));
                    chooser.setInitialFileName("server_shop_equipment.xml");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { XmlBackupService.exportEquipment(f); showSaved(f); }
                }
                case "pdf_all" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                    chooser.setInitialFileName("server_shop_all.pdf");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { PdfExportService.exportAll(f); showSaved(f); }
                }
                case "pdf_clients" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                    chooser.setInitialFileName("server_shop_clients.pdf");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { PdfExportService.exportClients(f); showSaved(f); }
                }
                case "pdf_leads" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                    chooser.setInitialFileName("server_shop_leads.pdf");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { PdfExportService.exportLeads(f); showSaved(f); }
                }
                case "pdf_contracts" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                    chooser.setInitialFileName("server_shop_contracts.pdf");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { PdfExportService.exportContracts(f); showSaved(f); }
                }
                case "pdf_equipment" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                    chooser.setInitialFileName("server_shop_equipment.pdf");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { PdfExportService.exportEquipment(f); showSaved(f); }
                }
                case "pdf_financial" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                    chooser.setInitialFileName("server_shop_financial.pdf");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) {
                        LocalDate[] period = choosePeriod("Финансовая сводка");
                        if (period != null) {
                            PdfExportService.exportFinancialSummary(f, period[0], period[1]);
                            showSaved(f);
                        }
                    }
                }
                case "pdf_top_clients" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                    chooser.setInitialFileName("server_shop_top_clients.pdf");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { PdfExportService.exportTopClients(f, 10); showSaved(f); }
                }
                case "pdf_top_equipment" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                    chooser.setInitialFileName("server_shop_top_equipment.pdf");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) { PdfExportService.exportTopEquipment(f, 10); showSaved(f); }
                }
                case "pdf_period_stats" -> {
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
                    chooser.setInitialFileName("server_shop_period.pdf");
                    File f = chooser.showSaveDialog(rootLayout.getScene().getWindow());
                    if (f != null) {
                        LocalDate[] period = choosePeriod("Контракты за период");
                        if (period != null) {
                            PdfExportService.exportPeriodStats(f, period[0], period[1]);
                            showSaved(f);
                        }
                    }
                }
            }
        } catch (Exception e) {
            showError("Ошибка экспорта", e.getMessage());
        }
    }

    private void showSaved(File file) {
        showAlert("Файл сохранён", file.getAbsolutePath());
    }

    public static void main(String[] args) {
        try {
            launch(args);
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
}