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

    // Build tabs and wire UI controls when the view is loaded.
    @FXML
    public void initialize() {
        // Configuration for each tab: API path, labels, and related-resource lookup.
        List<ResourceConfig> resourceConfigs = List.of(
            new ResourceConfig("Departments",       "/api/departments",       "Department Name",  "Employees",         "/api/departments/{departmentName}/employees"),
            new ResourceConfig("Employees",         "/api/employees",         "Employee No",       "Devices",           "/api/employees/{employeeNo}/devices"),
            new ResourceConfig("Devices",           "/api/devices",           "Serial Number",     "Incidents",         "/api/devices/{serialNumber}/incidents"),
            new ResourceConfig("Incidents",         "/api/incidents",         "ID",                "Security Measures", "/api/incidents/{id}/security-measures"),
                new ResourceConfig("Security Measures", "/api/security-measures", "ID",                null,                null)
        );

        for (ResourceConfig config : resourceConfigs) {
            tabPane.getTabs().add(createTab(config));
        }
    }

    private Tab createTab(ResourceConfig config) {
        TableView<Map<String, String>> tableView = new TableView<>();
        tableView.setPlaceholder(new Label("Press a button to load data"));
        VBox.setVgrow(tableView, Priority.ALWAYS);

        Label statusLabel = new Label("Ready");
        statusLabel.setPadding(new Insets(2, 4, 2, 4));

        TextField idInput = new TextField();
        idInput.setPromptText(config.idLabel());
        idInput.setPrefWidth(110);
        idInput.setMaxWidth(110);

        TextField pageInput = new TextField("1");
        pageInput.setPromptText("Page");
        pageInput.setPrefWidth(55);
        pageInput.setMaxWidth(55);

        TextField pageSizeInput = new TextField("10");
        pageSizeInput.setPromptText("Size");
        pageSizeInput.setPrefWidth(55);
        pageSizeInput.setMaxWidth(55);

        Button fetchAllButton  = new Button("Fetch All");
        Button fetchByIdButton = new Button("Fetch Single");

        // Wire button handlers to API requests.
        fetchAllButton.setOnAction(e ->
                fetchAndDisplay(config.endpoint(), tableView, statusLabel, pageInput, pageSizeInput));
        fetchByIdButton.setOnAction(e -> {
            String id = idInput.getText().trim();
            if (id.isEmpty()) {
                statusLabel.setText("Enter an ID first");
                return;
            }
            String endpoint = config.endpoint() + "/" + id;
            fetchAndDisplay(endpoint, tableView, statusLabel, pageInput, pageSizeInput);
        });

        HBox controls = new HBox(8,
                fetchAllButton,
                new Label(config.idLabel() + ":"),
                idInput,
                fetchByIdButton,
                new Label("Page:"),
                pageInput,
                new Label("Size:"),
                pageSizeInput);

        if (config.relatedLabel() != null) {
            Button fetchRelatedButton = new Button("Fetch " + config.relatedLabel());
            fetchRelatedButton.setOnAction(e -> {
                String id = idInput.getText().trim();
                if (id.isEmpty()) {
                    statusLabel.setText("Enter an ID first");
                    return;
                }
                String endpoint = config.relatedEndpoint().replaceAll("\\{[^}]+}", id);
                fetchAndDisplay(endpoint, tableView, statusLabel, pageInput, pageSizeInput);
            });
            controls.getChildren().add(fetchRelatedButton);
        }

        controls.setPadding(new Insets(8));
        controls.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(4, controls, statusLabel, tableView);
        content.setPadding(new Insets(4));

        return new Tab(config.name(), content);
    }

    // Fetch JSON from the API, flatten it, and render it into the table.
    private void fetchAndDisplay(String path, TableView<Map<String, String>> table, Label statusLabel,
                                 TextField pageField, TextField pageSizeField) {
        String fullPath = withPaging(path, pageField.getText().trim(), pageSizeField.getText().trim());
        statusLabel.setText("Loading " + fullPath + " ...");
        table.setDisable(true);

        executor.submit(() -> {
            try {
                // Fetch and flatten results on a background thread to keep the UI responsive.
                List<JsonObject> objects = apiService.fetch(fullPath);

                List<String> columnOrder = new ArrayList<>();
                List<Map<String, String>> rows = new ArrayList<>();

                for (JsonObject obj : objects) {
                    Map<String, String> rowValues = new LinkedHashMap<>();
                    // Flatten JSON to a dot-separated map so it fits a simple table view.
                    flattenObject(obj, "", rowValues);
                    for (String key : rowValues.keySet()) {
                        if (!columnOrder.contains(key)) {
                            columnOrder.add(key);
                        }
                    }
                    rows.add(rowValues);
                }

                Platform.runLater(() -> {
                    // Rebuild columns every time because the API shape can vary.
                    table.getColumns().clear();
                    for (String col : columnOrder) {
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

    // Add paging parameters to the endpoint if page and/or pageSize are provided.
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

    // Flatten a JSON object into a map of dot-separated keys to string values.
    private void flattenObject(JsonObject obj, String prefix, Map<String, String> row) {
        // Recursively flatten nested JSON objects into dot-separated keys.
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            flattenElement(entry.getValue(), key, row);
        }
    }

    // Flatten any JSON element (object, array, or primitive) into a single cell value.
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

    // Summarize arrays for table display (inline primitives or a count).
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

    // Convert a JSON primitive into a display string.
    private String primitiveToString(JsonPrimitive primitive) {
        // Gson exposes all primitives as strings; keep it simple for display.
        return primitive.getAsString();
    }
}
