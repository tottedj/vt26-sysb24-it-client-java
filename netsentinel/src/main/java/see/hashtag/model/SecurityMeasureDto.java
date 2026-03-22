package see.hashtag.model;

import java.time.LocalDateTime;

public class SecurityMeasureDto {
    public String id;
    public String description;
    public String result;
    public IncidentDto incident;
    public EmployeeDto employee;
    public LocalDateTime performedAt;
}
