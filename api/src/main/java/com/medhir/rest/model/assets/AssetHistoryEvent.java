package com.medhir.rest.model.assets;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "asset_history_events")
public class AssetHistoryEvent {

    @Id
    private String id;

    @Indexed
    @Field("companyId")
    private String companyId;

    @Indexed
    @Field("assetId")
    private String assetId;

    @Field("eventType")
    private String eventType; // Always "UPDATE" (or "CREATED" for creation)

    @Field("field")
    private String field; // Optional: which field triggered this update

    // Structured diffs
    @Field("assignedOldEmployee")
    private String assignedOldEmployee;

    @Field("assignedNewEmployee")
    private String assignedNewEmployee;

    @Field("assignedOldDepartment")
    private String assignedOldDepartment;

    @Field("assignedNewDepartment")
    private String assignedNewDepartment;

    @Field("oldStatus")
    private String oldStatus;

    @Field("newStatus")
    private String newStatus;

    @Field("oldLocation")
    private String oldLocation;

    @Field("newLocation")
    private String newLocation;

    @Field("actorUserId")
    private String actorUserId;

    @Field("timestamp")
    private LocalDateTime timestamp;
}

