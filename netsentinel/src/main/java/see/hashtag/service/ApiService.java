package see.hashtag.service;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import see.hashtag.model.ApiClient;
import see.hashtag.model.DepartmentDto;
import see.hashtag.model.DeviceDto;
import see.hashtag.model.EmployeeDto;
import see.hashtag.model.IncidentDto;
import see.hashtag.model.SecurityMeasureDto;

public class ApiService {

    private final ApiClient apiClient;
    private final Gson gson;

    public ApiService(ApiClient apiClient) {
        this.apiClient = apiClient;
        this.gson = new Gson();
    }

    public List<DepartmentDto> getAllDepartments() throws Exception {
        String json = apiClient.get("/api/departments");
        Type listType = new TypeToken<List<DepartmentDto>>() {}.getType();
        return parseList(json, listType);
    }

    public List<EmployeeDto> getAllEmployees() throws Exception {
        String json = apiClient.get("/api/employees");
        Type listType = new TypeToken<List<EmployeeDto>>() {}.getType();
        return parseList(json, listType);
    }

    public List<DeviceDto> getAllDevices() throws Exception {
        String json = apiClient.get("/api/devices");
        Type listType = new TypeToken<List<DeviceDto>>() {}.getType();
        return parseList(json, listType);
    }

    public List<IncidentDto> getAllIncidents() throws Exception {
        String json = apiClient.get("/api/incidents");
        Type listType = new TypeToken<List<IncidentDto>>() {}.getType();
        return parseList(json, listType);
    }

    public List<SecurityMeasureDto> getAllSecurityMeasures() throws Exception {
        String json = apiClient.get("/api/security-measures");
        Type listType = new TypeToken<List<SecurityMeasureDto>>() {}.getType();
        return parseList(json, listType);
    }

    public List<JsonObject> fetch(String path) throws Exception {
        String json = apiClient.get(path);
        JsonElement root = JsonParser.parseString(json);
        List<JsonObject> result = new ArrayList<>();
        JsonArray items = extractItemsArray(root);
        if (items != null) {
            for (JsonElement element : items) {
                result.add(element.getAsJsonObject());
            }
        } else if (root.isJsonObject()) {
            result.add(root.getAsJsonObject());
        }
        return result;
    }

    private <T> List<T> parseList(String json, Type listType) {
        JsonElement root = JsonParser.parseString(json);
        JsonArray items = extractItemsArray(root);
        if (items != null) {
            return gson.fromJson(items, listType);
        }
        if (root.isJsonArray()) {
            return gson.fromJson(root, listType);
        }
        return new ArrayList<>();
    }

    private JsonArray extractItemsArray(JsonElement root) {
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            if (obj.has("items") && obj.get("items").isJsonArray()) {
                return obj.getAsJsonArray("items");
            }
        }
        return root.isJsonArray() ? root.getAsJsonArray() : null;
    }
}
