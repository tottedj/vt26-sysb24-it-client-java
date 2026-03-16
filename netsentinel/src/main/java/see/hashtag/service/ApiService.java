package see.hashtag.service;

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

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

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
        return gson.fromJson(json, listType);
    }

    public List<EmployeeDto> getAllEmployees() throws Exception {
        String json = apiClient.get("/api/employees");
        Type listType = new TypeToken<List<EmployeeDto>>() {}.getType();
        return gson.fromJson(json, listType);
    }

    public List<DeviceDto> getAllDevices() throws Exception {
        String json = apiClient.get("/api/devices");
        Type listType = new TypeToken<List<DeviceDto>>() {}.getType();
        return gson.fromJson(json, listType);
    }

    public List<IncidentDto> getAllIncidents() throws Exception {
        String json = apiClient.get("/api/incidents");
        Type listType = new TypeToken<List<IncidentDto>>() {}.getType();
        return gson.fromJson(json, listType);
    }

    public List<SecurityMeasureDto> getAllSecurityMeasures() throws Exception {
        String json = apiClient.get("/api/security-measures");
        Type listType = new TypeToken<List<SecurityMeasureDto>>() {}.getType();
        return gson.fromJson(json, listType);
    }

    public List<JsonObject> fetch(String path) throws Exception {
        String json = apiClient.get(path);
        JsonElement root = JsonParser.parseString(json);
        List<JsonObject> result = new ArrayList<>();
        if (root.isJsonArray()) {
            JsonArray array = root.getAsJsonArray();
            for (JsonElement element : array) {
                result.add(element.getAsJsonObject());
            }
        } else if (root.isJsonObject()) {
            result.add(root.getAsJsonObject());
        }
        return result;
    }
}
