package see.hashtag.model;

import java.time.LocalDateTime;

public class IncidentDto {
    public String id;
    public String description;
    public LocalDateTime createdAt;
    public int priority;
    public int status;
    public DeviceDto device;
}
