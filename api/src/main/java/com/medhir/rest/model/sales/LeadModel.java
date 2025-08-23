package com.medhir.rest.model.sales;

import com.medhir.rest.utils.GeneratedId;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Setter;
import net.minidev.json.annotate.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "leads")
public class LeadModel {
    @Setter
    @Transient
    private GeneratedId generatedId;
    @Id
    @JsonIgnore
    private String id;
    @Indexed(unique = true)
    private String leadId;
    private String customerId;
    private String propertyName;
    private String projectId;
    private String name;
    private String contactNumber;
    private String alternateContactNumber;
    private String referralName;
    private String firstMeetingDate;
    private String firstCallDate;
    private String freezingAmountProof;
    private String freezingForm;
    private float freezingAmount;
    private String freezingPaymentDate;
    private String freezingPaymentMode;
    private Boolean isFreeze;
    private String designTimeline;
    private String floorPlan;

    private String companyId;


    private String email;
    private String propertyType;

    private String address;
    private float area;
    private String budget;
    private String designStyle;
    private String leadSource;
    private String notes;
    private String stageId;
    @Indexed
    private String priority;
    @Indexed
    private String salesRep;
    @Indexed
    private String designer;

    private float finalQuotation;
    private float signupAmount;


    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private String paymentDate;
    private String paymentMode;
    private String panNumber;
    private float discount;
    private String reasonForLost;
    private String reasonForJunk;
    private String submittedBy;
    private String paymentDetailsFileName;
    private String bookingFormFileName;
    private float initialQuote;
    private String completionTimeline;
    private String requirements;


    private String assignedSalesRep;
    private String assignedDesigner;
    @Indexed
    private String dateOfCreation;
    private String dateOfLost;
    private String dateOfJunk;
    private List<Activity> activities = new ArrayList<>();
    private List<Note> notesList = new ArrayList<>();
    private List<ActivityLog> activityLogs = new ArrayList<>();
    private String gst;


}