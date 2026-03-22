package see.hashtag.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import see.hashtag.service.ApiService;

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
            String idLabel,
            String relatedLabel,
            String relatedEndpoint) {}

    public void setApiService(ApiService apiService) {
        this.apiService = apiService;
    }

    @FXML
    public void initialize() {
        List<ResourceConfig> resources = List.of(
            new ResourceConfig("Departments",       "/api/departments",       "Department Name",  "Employees",         "/api/departments/{departmentName}/employees"),
            new ResourceConfig("Employees",         "/api/employees",         "Employee No",       "Devices",           "/api/employees/{employeeNo}/devices"),
            new ResourceConfig("Devices",           "/api/devices",           "Serial Number",     "Incidents",         "/api/devices/{serialNumber}/incidents"),
            new ResourceConfig("Incidents",         "/api/incidents",         "ID",                "Security Measures", "/api/incidents/{id}/security-measures"),
                new ResourceConfig("Security Measures", "/api/security-measures", "ID",                null,                null)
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
        idField.setPromptText(config.idLabel());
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
        Button fetchByIdBtn = new Button("Fetch Single");

        fetchAllBtn.setOnAction(e -> fetchAndDisplay(config.endpoint(), table, statusLabel, pageField, pageSizeField));
        fetchByIdBtn.setOnAction(e -> {
            String id = idField.getText().trim();
            if (id.isEmpty()) { statusLabel.setText("Enter an ID first"); return; }
            fetchAndDisplay(config.endpoint() + "/" + id, table, statusLabel, pageField, pageSizeField);
        });

        HBox controls = new HBox(8, fetchAllBtn, new Label(config.idLabel() + ":"), idField, fetchByIdBtn,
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
                    flattenObject(obj, "", row);
                    for (String key : row.keySet()) {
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

    private void flattenObject(JsonObject obj, String prefix, Map<String, String> row) {
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            flattenElement(entry.getValue(), key, row);
        }
    }

    private void flattenElement(JsonElement element, String key, Map<String, String> row) {
        if (element == null || element.isJsonNull()) {
            row.put(key, "");
            return;
        }
        if (element.isJsonObject()) {
            flattenObject(element.getAsJsonObject(), key, row);
            return;
        }
        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            row.put(key, summarizeArray(array));
            return;
        }
        row.put(key, primitiveToString(element.getAsJsonPrimitive()));
    }

    private String summarizeArray(JsonArray array) {
        if (array.isEmpty()) {
            return "";
        }
        boolean allPrimitives = true;
        for (JsonElement item : array) {
            if (item == null || item.isJsonNull() || !item.isJsonPrimitive()) {
                allPrimitives = false;
                break;
            }
        }
        if (allPrimitives) {
            List<String> parts = new ArrayList<>();
            for (JsonElement item : array) {
                parts.add(primitiveToString(item.getAsJsonPrimitive()));
            }
            return String.join(", ", parts);
        }
        return "[" + array.size() + " items]";
    }

    private String primitiveToString(JsonPrimitive primitive) {
        if (primitive.isString()) {
            return primitive.getAsString();
        }
        return primitive.getAsString();
    }
}
