package com.medhir.rest.controller.sales;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medhir.rest.dto.sales.KanbanStageGroupDTO;
import com.medhir.rest.dto.sales.SalesRepMetricsDTO;
import com.medhir.rest.dto.sales.activity.ActivityDTO;
import com.medhir.rest.dto.sales.activity.ActivityLogDTO;
import com.medhir.rest.dto.sales.activity.ActivityLogRequestDTO;
import com.medhir.rest.dto.sales.activity.NoteDTO;
import com.medhir.rest.dto.sales.lead.*;
import com.medhir.rest.mapper.sales.LeadMapper;
import com.medhir.rest.model.sales.Activity;
import com.medhir.rest.model.sales.FormType;
import com.medhir.rest.model.sales.LeadModel;
import com.medhir.rest.repository.sales.LeadRepository;
import com.medhir.rest.service.sales.DashboardService;
import com.medhir.rest.service.sales.LeadService;
import com.medhir.rest.service.sales.PipelineStageService;
import com.medhir.rest.service.employee.EmployeeService;
import com.medhir.rest.utils.MinioService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/leads")
@CrossOrigin
public class LeadController {

    @Autowired
    private LeadService leadService;

//    just testing
    @Autowired
    private PipelineStageService pipelineStageService;
    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private LeadRepository leadRepository;
    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private MinioService minioService;

    @GetMapping("/my")
    public List<LeadResponseDTO> getMyLeads(@RequestParam String employeeId) {
        return leadService.getLeadsForSales(employeeId).stream()
            .map(lead -> LeadMapper.mapToResponseDTO(lead, pipelineStageService, employeeService))
            .toList();
    }

    @GetMapping("/my/stage/{stageId}")
    public List<LeadResponseDTO> getMyLeadsByStageIdPath(@RequestParam String employeeId, @PathVariable String stageId) {
        return leadService.getLeadsForSalesByStageId(employeeId, stageId).stream()
            .map(lead -> LeadMapper.mapToResponseDTO(lead, pipelineStageService, employeeService))
            .toList();
    }

    @GetMapping
    public List<LeadResponseDTO> getAllLeadsForManager(@RequestParam(value = "stageId", required = false) String stageId,
                                                                       @RequestParam(value = "employeeId", required = false) String employeeId) {
        return leadService.getLeadsWithFilters(stageId, employeeId).stream()
            .map(lead -> LeadMapper.mapToResponseDTO(lead, pipelineStageService, employeeService))
            .toList();
    }

    @PostMapping
    public LeadResponseDTO createLead(@Valid @RequestBody LeadRequestDTO dto) {
        return LeadMapper.mapToResponseDTO(leadService.createLead(dto), pipelineStageService, employeeService);
    }



//    @PutMapping("/{leadId}")
//    public LeadResponseDTO updateLeadJson(@PathVariable String leadId, @Valid @RequestBody LeadRequestDTO dto) {
//        return LeadMapper.mapToResponseDTO(leadService.updateLead(leadId, dto,null), pipelineStageService, employeeService);
//    }
@PutMapping(path = "/semi/{leadId}", consumes = {"multipart/form-data"})
public LeadResponseDTO updateLead(
        @PathVariable String leadId,
        @RequestParam("leadData") String leadDataJson,
        @RequestParam(value = "floorPlanFile", required = false) MultipartFile floorPlanFile
) throws Exception {
    ObjectMapper objectMapper = new ObjectMapper();
    LeadRequestDTO leadData = objectMapper.readValue(leadDataJson, LeadRequestDTO.class);
    
    return LeadMapper.mapToResponseDTO(
            leadService.updateLead(leadId, leadData, floorPlanFile),
            pipelineStageService, employeeService
    );
}
    @PutMapping(path = "/freeze/{leadId}", consumes = {"multipart/form-data"})
    public LeadResponseDTO updateLeadagain(
            @PathVariable String leadId,
            @RequestParam("leadData") String leadDataJson,
            @RequestParam(value = "freezingAmountProofFile", required = false) MultipartFile freezingAmountProofFile
    ) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        LeadRequestDTO leadData = objectMapper.readValue(leadDataJson, LeadRequestDTO.class);

        return LeadMapper.mapToResponseDTO(
                leadService.updateLeadAgain(leadId, leadData, freezingAmountProofFile),
                pipelineStageService, employeeService
        );
    }

    @GetMapping("/{leadId}")
    public LeadResponseDTO getLeadById(@PathVariable String leadId) {
        return LeadMapper.mapToResponseDTO(leadService.getLeadByLeadId(leadId), pipelineStageService, employeeService);
    }

    @DeleteMapping("/{leadId}")
    public void deleteLead(@PathVariable String leadId) {
        leadService.deleteLead(leadId);
    }

    @PostMapping("/{leadId}/activities")
    public LeadResponseDTO addActivity(@PathVariable String leadId, @RequestBody ActivityDTO activityDTO) {
        return LeadMapper.mapToResponseDTO(leadService.addActivity(leadId, activityDTO, "Public User"), pipelineStageService, employeeService);
    }

//    @PutMapping("/{leadId}/activities/{activityId}")
//    public LeadResponseDTO updateActivity(@PathVariable String leadId, @PathVariable String activityId,
//                                   @RequestBody ActivityDTO activityDTO) {
//        return LeadMapper.mapToResponseDTO(leadService.updateActivity(leadId, activityId, activityDTO, "Public User"), pipelineStageService, employeeService);
//    }
    @PutMapping(path = "/{leadId}/activities/{activityId}", consumes = {"multipart/form-data"})
    public LeadResponseDTO updateActivityWithFile(
        @PathVariable String leadId,
        @PathVariable String activityId,
        @RequestParam("activity") String activityJson,
        @RequestParam(value = "file", required = false) MultipartFile file
    ) throws Exception {
    ObjectMapper objectMapper = new ObjectMapper();
    ActivityDTO activityDTO = objectMapper.readValue(activityJson, ActivityDTO.class);

    return LeadMapper.mapToResponseDTO(
            leadService.updateActivityWithFile(leadId, activityId, activityDTO, file, "Public User"),
            pipelineStageService, employeeService
    );
    }


    @DeleteMapping("/{leadId}/activities/{activityId}")
    public LeadResponseDTO deleteActivity(@PathVariable String leadId, @PathVariable String activityId) {
        return LeadMapper.mapToResponseDTO(leadService.deleteActivity(leadId, activityId), pipelineStageService, employeeService);
    }

    @GetMapping("/{leadId}/activities/{activityId}/status")
    public String getActivityStatus(@PathVariable String leadId, @PathVariable String activityId) {
        return leadService.getActivityStatus(leadId, activityId);
    }

    @PatchMapping("/{leadId}/activities/{activityId}/status")
    public LeadResponseDTO updateActivityStatus(@PathVariable String leadId, @PathVariable String activityId, 
                                        @RequestBody String status) {
        // Remove extra quotes if present
        if (status != null && status.startsWith("\"") && status.endsWith("\"")) {
            status = status.substring(1, status.length() - 1);
        }
        return LeadMapper.mapToResponseDTO(leadService.updateActivityStatus(leadId, activityId, status), pipelineStageService, employeeService);
    }

    @PostMapping("/{leadId}/notes")
    public LeadResponseDTO addNote(@PathVariable String leadId, @RequestBody NoteDTO noteDTO) {
        String leadName = leadService.getLeadByLeadId(leadId).getName();
        return LeadMapper.mapToResponseDTO(leadService.addNote(leadId, noteDTO, leadName), pipelineStageService, employeeService);
    }

    @PutMapping("/{leadId}/notes/{noteId}")
    public LeadResponseDTO updateNote(@PathVariable String leadId, @PathVariable String noteId, @RequestBody NoteDTO noteDTO) {
        String leadName = leadService.getLeadByLeadId(leadId).getName();
        return LeadMapper.mapToResponseDTO(leadService.updateNote(leadId, noteId, noteDTO, leadName), pipelineStageService, employeeService);
    }

    @DeleteMapping("/{leadId}/notes/{noteId}")
    public LeadResponseDTO deleteNote(@PathVariable String leadId, @PathVariable String noteId) {
        return LeadMapper.mapToResponseDTO(leadService.deleteNote(leadId, noteId), pipelineStageService, employeeService);
    }

    @PatchMapping("/{leadId}/stage/{stageId}")
    public LeadResponseDTO updateLeadStageId(@PathVariable String leadId, @PathVariable String stageId) {
        if (stageId == null || stageId.trim().isEmpty()) {
            throw new RuntimeException("Stage ID is required");
        }
        return LeadMapper.mapToResponseDTO(leadService.updateLeadStageId(leadId, stageId.trim()), pipelineStageService, employeeService);
    }
    @PatchMapping("/{leadId}/stage")
    public LeadResponseDTO updateLeadStageByFormType(
            @PathVariable String leadId,
            @RequestParam FormType formType ,
            @RequestParam(required = false) String reasonForLost,
            @RequestParam(required = false) String dateOfLost,
            @RequestParam(required = false) String reasonForJunk,
            @RequestParam(required = false) String dateOfJunk) {

        if (formType == null) {
            throw new RuntimeException("Form Type is required");
        }

        return LeadMapper.mapToResponseDTO(
                leadService.updateLeadStageByFormType(leadId, formType, reasonForLost,dateOfLost,reasonForJunk,dateOfJunk),
                pipelineStageService,
                employeeService);
    }


    @PostMapping("/{leadId}/convert")
    public LeadConversionResponseDTO convertLead(@PathVariable String leadId, @Valid @RequestBody ConvertLeadRequestDTO conversionData) {
        return leadService.convertLeadWithResponse(leadId, conversionData, "Public User");
    }

    @PostMapping(path = "/{leadId}/convert-with-docs", consumes = {"multipart/form-data"})
    public LeadConversionResponseDTO convertLeadWithDocs(
        @PathVariable String leadId,
        @RequestParam(value = "conversionData", required = false) String conversionDataJson,
        @RequestParam(value = "signupAmount", required = false) float signupAmount,
        @RequestParam(value = "paymentDate", required = false) String paymentDate,
        @RequestParam(value = "paymentMode", required = false) String paymentMode,
        @RequestParam(value = "panNumber", required = false) String panNumber,
        @RequestParam(value = "discount", required = false) float discount,
        @RequestParam(value = "conversionNotes", required = false) String conversionNotes,
        @RequestParam(value = "paymentDetailsFile", required = false) MultipartFile paymentDetailsFile,
        @RequestParam(value = "bookingFormFile", required = false) MultipartFile bookingFormFile,
        @RequestParam(value = "gst", required = false) String gst
    ) throws Exception {
        ConvertLeadRequestDTO conversionData;
        
        if (conversionDataJson != null && !conversionDataJson.trim().isEmpty()) {
            // Handle JSON string approach
            ObjectMapper objectMapper = new ObjectMapper();
            try {
                conversionData = objectMapper.readValue(conversionDataJson, ConvertLeadRequestDTO.class);
            } catch (Exception e) {
                throw new RuntimeException("Invalid JSON format for conversionData: " + e.getMessage());
            }
        } else {
            // Handle individual form fields approach
            conversionData = new ConvertLeadRequestDTO();
            conversionData.setSignupAmount(signupAmount);
            conversionData.setPaymentDate(paymentDate);
            conversionData.setPaymentMode(paymentMode);
            conversionData.setPanNumber(panNumber);
            conversionData.setDiscount(discount);
            conversionData.setConversionNotes(conversionNotes);
            conversionData.setGst(gst);
            
            // Validate required fields

            if (signupAmount == 0.0f ) {
                throw new RuntimeException("signupAmount is required");
            }
        }
        
        return leadService.convertLeadWithDocs(leadId, conversionData, paymentDetailsFile, bookingFormFile, "Public User");
    }

    @GetMapping("/{leadId}/activity-logs")
    public List<ActivityLogDTO> getActivityLogs(@PathVariable String leadId) {
        return leadService.getActivityLogs(leadId).stream()
            .map(log -> new ActivityLogDTO(log.getId(), log.getAction(), log.getDetails(), log.getUser(), log.getTimestamp(), log.getActivityType(), log.getMetadata()))
            .toList();
    }

    @PostMapping("/{leadId}/activity-logs")
    public LeadResponseDTO addActivityLog(@PathVariable String leadId, @Valid @RequestBody ActivityLogRequestDTO activityLogDTO) {
        return LeadMapper.mapToResponseDTO(leadService.addActivityLog(leadId, activityLogDTO, "Public User"), pipelineStageService, employeeService);
    }

    @GetMapping("/my/activities/completed")
    public List<LeadService.CompletedActivityResponse> getMyCompletedActivities(@RequestParam String employeeId) {
        return leadService.getCompletedActivitiesForSales(employeeId);
    }

    @GetMapping("/activities/completed")
    public List<LeadService.CompletedActivityResponse> getAllCompletedActivities() {
        return leadService.getAllCompletedActivities();
    }

    @PostMapping("/{leadId}/upload-payment-details")
    public LeadResponseDTO uploadPaymentDetails(@PathVariable String leadId, @RequestParam("file") MultipartFile file) {
        LeadModel lead = leadService.getLeadByLeadId(leadId);
        String fileUrl = minioService.uploadDocumentsImg(file, leadId);
        lead.setPaymentDetailsFileName(fileUrl);
        leadRepository.save(lead); // Save updated lead
        return LeadMapper.mapToResponseDTO(lead, pipelineStageService, employeeService);
    }

    @PostMapping("/{leadId}/upload-booking-form")
    public LeadResponseDTO uploadBookingForm(@PathVariable String leadId, @RequestParam("file") MultipartFile file) {
        LeadModel lead = leadService.getLeadByLeadId(leadId);
        String fileUrl = minioService.uploadDocumentsImg(file, leadId);
        lead.setBookingFormFileName(fileUrl);
        leadRepository.save(lead); // Save updated lead
        return LeadMapper.mapToResponseDTO(lead, pipelineStageService, employeeService);
    }

    @GetMapping("/stage/{stageId}")
    public List<LeadResponseDTO> getLeadsByStageId(@PathVariable String stageId) {
        return leadService.getLeadsByStageId(stageId).stream()
            .map(lead -> LeadMapper.mapToResponseDTO(lead, pipelineStageService, employeeService))
            .toList();
    }

    @GetMapping("/my/conversion-stats")
    public LeadService.ConversionStatsResponse getMyConversionStats(@RequestParam String employeeId) {
        return leadService.getConversionStatsForSales(employeeId);
    }

    @GetMapping("/conversion-stats")
    public LeadService.ConversionStatsResponse getConversionStats() {
        return leadService.getConversionStats();
    }

    // 👥 Assignment Management
    @PatchMapping("/{leadId}/assign")
    public LeadResponseDTO updateLeadAssignment(@PathVariable String leadId, @Valid @RequestBody LeadAssignmentRequestDTO assignmentData) {
        return LeadMapper.mapToResponseDTO(leadService.updateLeadAssignment(leadId, assignmentData, "Public User"), pipelineStageService, employeeService);
    }

    @PostMapping("/{leadId}/activities/{activityId}/upload-attachment")
    public LeadResponseDTO uploadActivityAttachment(@PathVariable String leadId, @PathVariable String activityId, @RequestParam("file") MultipartFile file) {
        LeadModel lead = leadService.getLeadByLeadId(leadId);
        String fileUrl = minioService.uploadDocumentsImg(file, leadId);
        if (lead.getActivities() != null) {
            for (Activity activity : lead.getActivities()) {
                if (activityId.equals(activity.getId())) {
                    activity.setAttachment(fileUrl);
                    break;
                }
            }
        }
        leadRepository.save(lead); // Save updated lead
        return LeadMapper.mapToResponseDTO(lead, pipelineStageService, employeeService);
    }

    @GetMapping("/{leadId}/activities")
    public List<ActivityDTO> getLeadActivities(@PathVariable String leadId) {
        LeadModel lead = leadService.getLeadByLeadId(leadId);
        if (lead.getActivities() == null) {
            return java.util.Collections.emptyList();
        }
        return lead.getActivities().stream()
            .map(activity -> new ActivityDTO(
                activity.getId(),
                activity.getType(),
                activity.getTitle(),
                activity.getNotes(),
                activity.getDueDate(),
                activity.getDueTime(),
                activity.getUser(),
                activity.getStatus(),
                activity.getMeetingLink(),
                activity.getAttendees(),
                activity.getCallPurpose(),
                activity.getCallOutcome(),
                activity.getNextFollowUpDate(),
                activity.getNextFollowUpTime(),
                activity.getMeetingVenue(),
                activity.getNote(),
                activity.getAttachment()
            ))
            .toList();
    }

    @PostMapping("/{leadId}/activities/bulk")
    public LeadResponseDTO addActivitiesBulk(@PathVariable String leadId, @RequestBody List<ActivityDTO> activities) {
        return LeadMapper.mapToResponseDTO(leadService.addActivitiesBulk(leadId, activities, "Public User"), pipelineStageService, employeeService);
    }

    @PostMapping(path = "/{leadId}/activities/bulk-with-files", consumes = {"multipart/form-data"})
    public LeadResponseDTO addActivitiesBulkWithFiles(
        @PathVariable String leadId,
        @RequestParam("activities") String activitiesJson,
        @RequestParam(value = "files", required = false) List<MultipartFile> files
    ) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        List<ActivityDTO> activities = objectMapper.readValue(
            activitiesJson, new com.fasterxml.jackson.core.type.TypeReference<List<ActivityDTO>>() {}
        );
        return LeadMapper.mapToResponseDTO(
            leadService.addActivitiesBulkWithFiles(leadId, activities, files, "Public User"),
            pipelineStageService, employeeService
        );
    }

//    @GetMapping("/kanban-cards")
//    public List<LeadService.KanbanStageGroupDTO> getKanbanLeads() {
//        return leadService.getKanbanLeadsForBoard();
//    }

//    @GetMapping("/kanban-cards/{companyId}")
//    public List<LeadService.KanbanStageGroupDTO> getKanbanLeads(
//            @PathVariable String companyId,
//            @RequestParam(value = "assignedSalesRep", required = false) String assignedSalesRep) {
//        return leadService.getKanbanLeadsForBoard(companyId, assignedSalesRep);
//    }
      @GetMapping("/kanban-cards/{companyId}")
      public List<KanbanStageGroupDTO> getKanbanLeads(
        @PathVariable String companyId,
        @RequestParam(value = "assignedSalesRep", required = false) String assignedSalesRep,
        @RequestParam(value = "formTypes", required = false) List<FormType> formTypes,
        @RequestParam(value = "startDate", required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(value = "endDate", required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
     ) {
    return leadService.getKanbanLeadsForBoard(companyId, assignedSalesRep, formTypes, startDate, endDate);
     }
//   @GetMapping("/kanban-cards/{companyId}")
//   public List<LeadService.KanbanStageGroupDTO> getKanbanLeads(
//        @PathVariable String companyId,
//        @RequestParam(value = "assignedSalesRep", required = false) String assignedSalesRep,
//        @RequestParam(value = "formTypes", required = false) List<FormType> formTypes
//) {
//    return leadService.getKanbanLeadsForBoard(companyId, assignedSalesRep, formTypes);
//}
    @GetMapping("/dashboard/{companyId}")
    public Map<String, Object> getDashboard(
            @PathVariable String companyId,
            @RequestParam(value = "salesRep", required = false) String salesRep,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate) {

        // Validate date parameters if provided
        if (startDate != null || endDate != null) {
            validateDateParameters(startDate, endDate);
        }

        if (salesRep != null && !salesRep.trim().isEmpty()) {
            // Return sales rep dashboard with date filtering
            return dashboardService.getSalesRepDashboard(companyId, salesRep, startDate, endDate);
        } else {
            // Return company dashboard with date filtering
            return dashboardService.getCompanyDashboard(companyId, startDate, endDate);
        }
    }

    // Add this validation method to your controller
    private void validateDateParameters(String startDate, String endDate) {
        String datePattern = "^\\d{4}-\\d{2}-\\d{2}$";

        // Validate startDate format
        if (startDate != null && !startDate.matches(datePattern)) {
            throw new IllegalArgumentException("Invalid startDate format. Use yyyy-MM-dd.");
        }

        // Validate endDate format
        if (endDate != null && !endDate.matches(datePattern)) {
            throw new IllegalArgumentException("Invalid endDate format. Use yyyy-MM-dd.");
        }

        // Validate date range (startDate <= endDate)
        if (startDate != null && endDate != null) {
            if (startDate.compareTo(endDate) > 0) {
                throw new IllegalArgumentException("startDate must be before or equal to endDate.");
            }
        }
    }



//    @GetMapping("/project-customer/all")
//    public ResponseEntity<List<LeadProjectCustomerResponseDTO>> getAllProjectCustomerInfo() {
//        return ResponseEntity.ok(leadService.getAllProjectCustomerInfo());
//    }
    @GetMapping("/project-customer/all")
    public ResponseEntity<List<LeadProjectCustomerResponseDTO>> getAllProjectCustomerInfo(
            @RequestParam String companyId) {
        return ResponseEntity.ok(leadService.getAllProjectCustomerInfo(companyId));
    }
    @PutMapping(path = "/{leadId}", consumes = {"multipart/form-data"})
    public ResponseEntity<?> processLead(
            @PathVariable String leadId,
            @RequestParam("operation") String operation,
            @RequestParam(value = "leadData", required = false) String leadDataJson,
            @RequestParam(value = "conversionData", required = false) String conversionDataJson,
            @RequestParam(value = "floorPlanFile", required = false) MultipartFile floorPlanFile,
            @RequestParam(value = "freezingAmountProofFile", required = false) MultipartFile freezingAmountProofFile,
            @RequestParam(value = "paymentDetailsFile", required = false) MultipartFile paymentDetailsFile,
            @RequestParam(value = "bookingFormFile", required = false) MultipartFile bookingFormFile,
            // Individual conversion fields (optional)
            @RequestParam(value = "signupAmount", required = false, defaultValue = "0") float signupAmount,
            @RequestParam(value = "paymentDate", required = false) String paymentDate,
            @RequestParam(value = "paymentMode", required = false) String paymentMode,
            @RequestParam(value = "panNumber", required = false) String panNumber,
            @RequestParam(value = "discount", required = false, defaultValue = "0") float discount,
            @RequestParam(value = "gst", required = false) String gst
    ) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();

        switch (operation.toLowerCase()) {
            case "update":
                LeadRequestDTO updateData = objectMapper.readValue(leadDataJson, LeadRequestDTO.class);
                return ResponseEntity.ok(
                        LeadMapper.mapToResponseDTO(
                                leadService.updateLead(leadId, updateData, null),
                                pipelineStageService, employeeService
                        )
                );

            case "semi":
                LeadRequestDTO semiData = objectMapper.readValue(leadDataJson, LeadRequestDTO.class);
                return ResponseEntity.ok(
                        LeadMapper.mapToResponseDTO(
                                leadService.updateLead(leadId, semiData, floorPlanFile),
                                pipelineStageService, employeeService
                        )
                );

            case "freeze":
                LeadRequestDTO freezeData = objectMapper.readValue(leadDataJson, LeadRequestDTO.class);
                return ResponseEntity.ok(
                        LeadMapper.mapToResponseDTO(
                                leadService.updateLeadAgain(leadId, freezeData, freezingAmountProofFile),
                                pipelineStageService, employeeService
                        )
                );

            case "convert":
                ConvertLeadRequestDTO conversionData;

                if (conversionDataJson != null && !conversionDataJson.trim().isEmpty()) {
                    conversionData = objectMapper.readValue(conversionDataJson, ConvertLeadRequestDTO.class);
                } else {
                    // Handle individual form fields
                    conversionData = new ConvertLeadRequestDTO();
                    conversionData.setSignupAmount(signupAmount);
                    conversionData.setPaymentDate(paymentDate);
                    conversionData.setPaymentMode(paymentMode);
                    conversionData.setPanNumber(panNumber);
                    conversionData.setDiscount(discount);
                    conversionData.setGst(gst);

                    if (signupAmount == 0.0f) {
                        throw new RuntimeException("signupAmount is required for conversion");
                    }
                }

                return ResponseEntity.ok(
                        leadService.convertLeadWithDocs(
                                leadId, conversionData, paymentDetailsFile, bookingFormFile, "Public User"
                        )
                );

            default:
                return ResponseEntity.badRequest().body("Unknown operation: " + operation);
        }
    }

    }
