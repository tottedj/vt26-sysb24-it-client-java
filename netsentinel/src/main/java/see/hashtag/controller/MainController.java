package see.hashtag.controller;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import see.hashtag.service.ApiService;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainController {

    @FXML
    private TabPane tabPane;

    private ApiService apiService;
    private final ExecutorService executor = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r);
        t.setDaemon(true);
        return t;
    });

    private record ResourceConfig(
            String name,
            String endpoint,
            String relatedLabel,
            String relatedEndpoint) {}

    public void setApiService(ApiService apiService) {
        this.apiService = apiService;
    }

    @FXML
    public void initialize() {
        List<ResourceConfig> resources = List.of(
            new ResourceConfig("Departments",       "/api/departments",       "Employees",         "/api/departments/{departmentName}/employees"),
            new ResourceConfig("Employees",         "/api/employees",         "Devices",           "/api/employees/{employeeNo}/devices"),
            new ResourceConfig("Devices",           "/api/devices",           "Incidents",         "/api/devices/{serialNumber}/incidents"),
            new ResourceConfig("Incidents",         "/api/incidents",         "Security Measures", "/api/incidents/{id}/security-measures"),
                new ResourceConfig("Security Measures", "/api/security-measures", null,                null)
        );

        for (ResourceConfig config : resources) {
            tabPane.getTabs().add(createTab(config));
        }
    }

    private Tab createTab(ResourceConfig config) {
        TableView<Map<String, String>> table = new TableView<>();
        table.setPlaceholder(new Label("Press a button to load data"));
        VBox.setVgrow(table, Priority.ALWAYS);

        Label statusLabel = new Label("Ready");
        statusLabel.setPadding(new Insets(2, 4, 2, 4));

        TextField idField = new TextField();
        idField.setPromptText("ID");
        idField.setPrefWidth(110);
        idField.setMaxWidth(110);

        TextField pageField = new TextField("1");
        pageField.setPromptText("Page");
        pageField.setPrefWidth(55);
        pageField.setMaxWidth(55);

        TextField pageSizeField = new TextField("10");
        pageSizeField.setPromptText("Size");
        pageSizeField.setPrefWidth(55);
        pageSizeField.setMaxWidth(55);

        Button fetchAllBtn  = new Button("Fetch All");
        Button fetchByIdBtn = new Button("Fetch by ID");

        fetchAllBtn.setOnAction(e -> fetchAndDisplay(config.endpoint(), table, statusLabel, pageField, pageSizeField));
        fetchByIdBtn.setOnAction(e -> {
            String id = idField.getText().trim();
            if (id.isEmpty()) { statusLabel.setText("Enter an ID first"); return; }
            fetchAndDisplay(config.endpoint() + "/" + id, table, statusLabel, pageField, pageSizeField);
        });

        HBox controls = new HBox(8, fetchAllBtn, new Label("ID:"), idField, fetchByIdBtn,
                new Label("Page:"), pageField, new Label("Size:"), pageSizeField);

        if (config.relatedLabel() != null) {
            Button fetchRelatedBtn = new Button("Fetch " + config.relatedLabel());
            fetchRelatedBtn.setOnAction(e -> {
                String id = idField.getText().trim();
                if (id.isEmpty()) { statusLabel.setText("Enter an ID first"); return; }
                fetchAndDisplay(config.relatedEndpoint().replaceAll("\\{[^}]+}", id), table, statusLabel, pageField, pageSizeField);
            });
            controls.getChildren().add(fetchRelatedBtn);
        }

        controls.setPadding(new Insets(8));
        controls.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(4, controls, statusLabel, table);
        content.setPadding(new Insets(4));

        return new Tab(config.name(), content);
    }

    private void fetchAndDisplay(String path, TableView<Map<String, String>> table, Label statusLabel,
                                 TextField pageField, TextField pageSizeField) {
        String fullPath = withPaging(path, pageField.getText().trim(), pageSizeField.getText().trim());
        statusLabel.setText("Loading " + fullPath + " ...");
        table.setDisable(true);

        executor.submit(() -> {
            try {
                List<JsonObject> objects = apiService.fetch(fullPath);

                List<String> columns = new ArrayList<>();
                List<Map<String, String>> rows = new ArrayList<>();

                for (JsonObject obj : objects) {
                    Map<String, String> row = new LinkedHashMap<>();
                    for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                        String key = entry.getKey();
                        JsonElement val = entry.getValue();
                        String text = val.isJsonNull() ? ""
                                : (val.isJsonObject() || val.isJsonArray()) ? val.toString()
                                : val.getAsString();
                        row.put(key, text);
                        if (!columns.contains(key)) columns.add(key);
                    }
                    rows.add(row);
                }

                Platform.runLater(() -> {
                    table.getColumns().clear();
                    for (String col : columns) {
                        TableColumn<Map<String, String>, String> tc = new TableColumn<>(col);
                        tc.setCellValueFactory(data ->
                                new SimpleStringProperty(data.getValue().getOrDefault(col, "")));
                        tc.setPrefWidth(130);
                        table.getColumns().add(tc);
                    }
                    table.setItems(FXCollections.observableArrayList(rows));
                    table.setDisable(false);
                    statusLabel.setText("Loaded " + rows.size() + " record(s) from " + fullPath);
                });

            } catch (Exception ex) {
                Platform.runLater(() -> {
                    table.setDisable(false);
                    statusLabel.setText("Error: " + ex.getMessage());
                });
            }
        });
    }

    private String withPaging(String path, String page, String pageSize) {
        if (page.isEmpty() && pageSize.isEmpty()) {
            return path;
        }
        StringBuilder sb = new StringBuilder(path);
        sb.append(path.contains("?") ? "&" : "?");
        if (!page.isEmpty()) {
            sb.append("page=").append(page);
        }
        if (!pageSize.isEmpty()) {
            if (!page.isEmpty()) {
                sb.append("&");
            }
            sb.append("pageSize=").append(pageSize);
        }
        return sb.toString();
    }
}
