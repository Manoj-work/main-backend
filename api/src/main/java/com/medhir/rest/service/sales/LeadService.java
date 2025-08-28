package com.medhir.rest.service.sales;

import com.medhir.rest.dto.sales.KanbanLeadDTO;
import com.medhir.rest.dto.sales.KanbanStageGroupDTO;
import com.medhir.rest.dto.sales.PendingActivityDTO;
import com.medhir.rest.dto.sales.lead.*;
import com.medhir.rest.model.accountantModule.Customer;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.model.sales.*;
import com.medhir.rest.repository.accountantModule.CustomerRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.dto.sales.activity.ActivityDTO;
import com.medhir.rest.dto.sales.activity.ActivityLogRequestDTO;
import com.medhir.rest.dto.sales.activity.NoteDTO;
import com.medhir.rest.repository.sales.KanbanLeadProjection;
import com.medhir.rest.repository.sales.LeadRepository;
import com.medhir.rest.repository.sales.PipelineStageRepository;
import com.medhir.rest.service.accountantModule.CustomerService;
import com.medhir.rest.service.employee.EmployeeService;
import com.medhir.rest.utils.GeneratedId;
import com.medhir.rest.utils.MinioService;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

@Slf4j

@Service
public class LeadService {

    @Autowired
    private CustomerRepository customerRepository;


    @Autowired
    private LeadRepository leadRepository;

    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;

    @Autowired
    private MinioService minioService;

    @Autowired
    private PipelineStageService pipelineStageService;

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private GeneratedId generatedId;
    @Autowired
    private  PipelineStageRepository pipelineStageRepository;

    @Autowired
    private CustomerService customerService;

    public List<LeadModel> getAllLeads() {
        return leadRepository.findAll();
    }

    public LeadModel getLeadByLeadId(String leadId) {
        return leadRepository.findByLeadId(leadId)

                .orElseThrow(() -> new RuntimeException(" Lead not found with leadId: " + leadId));

    }

    // Helper: Validate stageId exists
    private void validateStageId(String stageId) {
        if (!pipelineStageService.stageExistsById(stageId)) {

            throw new RuntimeException(" Invalid stageId: " + stageId + ". Please use a valid pipeline stage ID.");

        }
    }

    // Helper: Assign fields from LeadRequestDTO to LeadModel
    private void assignLeadFields(LeadModel lead, LeadRequestDTO dto) {
        if (dto.getName() != null) lead.setName(dto.getName());
        if (dto.getContactNumber() != null) lead.setContactNumber(dto.getContactNumber());
        if (dto.getEmail() != null) lead.setEmail(dto.getEmail());
        if (dto.getPropertyType() != null) lead.setPropertyType(dto.getPropertyType());

        if (dto.getAddress() != null) lead.setAddress(dto.getAddress());
        if (dto.getArea() != 0.0f) lead.setArea(dto.getArea());
        if (dto.getBudget() != null) lead.setBudget(dto.getBudget());
        if (dto.getDesignStyle() != null) lead.setDesignStyle(dto.getDesignStyle());
        if (dto.getLeadSource() != null) lead.setLeadSource(dto.getLeadSource());
        if (dto.getNotes() != null) lead.setNotes(dto.getNotes());
        if (dto.getStageId() != null) lead.setStageId(dto.getStageId());
        if (dto.getPriority() != null) lead.setPriority(dto.getPriority());
        if (dto.getSalesRep() != null) {
            if (!employeeService.getEmployeeById(dto.getSalesRep()).isPresent()) {
                throw new RuntimeException("SalesRep with ID " + dto.getSalesRep() + " does not exist.");
            }
            lead.setSalesRep(dto.getSalesRep());
        }
        if (dto.getDesigner() != null) {
            if (!employeeService.getEmployeeById(dto.getDesigner()).isPresent()) {
                throw new RuntimeException("Designer with ID " + dto.getDesigner() + " does not exist.");
            }
            lead.setDesigner(dto.getDesigner());
        }

        if (dto.getFinalQuotation() != 0.0f) lead.setFinalQuotation(dto.getFinalQuotation());
        if (dto.getSignupAmount() != 0.0f) lead.setSignupAmount(dto.getSignupAmount());
        if (dto.getPaymentDate() != null) lead.setPaymentDate(dto.getPaymentDate());
        if (dto.getPaymentMode() != null) lead.setPaymentMode(dto.getPaymentMode());
        if (dto.getPanNumber() != null) lead.setPanNumber(dto.getPanNumber());
        if (dto.getDiscount() != 0.0f) lead.setDiscount(dto.getDiscount());
        if (dto.getReasonForLost() != null) lead.setReasonForLost(dto.getReasonForLost());
        if (dto.getReasonForJunk() != null) lead.setReasonForJunk(dto.getReasonForJunk());
        if (dto.getSubmittedBy() != null) lead.setSubmittedBy(dto.getSubmittedBy());
        if (dto.getPaymentDetailsFileName() != null) lead.setPaymentDetailsFileName(dto.getPaymentDetailsFileName());
        if (dto.getBookingFormFileName() != null) lead.setBookingFormFileName(dto.getBookingFormFileName());
        if (dto.getInitialQuote() != 0.0f) lead.setInitialQuote(dto.getInitialQuote());
        if (dto.getCompletionTimeline() != null) lead.setCompletionTimeline(dto.getCompletionTimeline());
        if (dto.getAssignedSalesRep() != null) lead.setAssignedSalesRep(dto.getAssignedSalesRep());
        if (dto.getAssignedDesigner() != null) lead.setAssignedDesigner(dto.getAssignedDesigner());
        if (dto.getDateOfCreation() != null) lead.setDateOfCreation(dto.getDateOfCreation());
        if (dto.getDateOfLost() != null) lead.setDateOfLost(dto.getDateOfLost());
        if (dto.getDateOfJunk() != null) lead.setDateOfJunk(dto.getDateOfJunk());
        if (dto.getReferralName() != null) lead.setReferralName(dto.getReferralName());
        if (dto.getAlternateContactNumber() != null) lead.setAlternateContactNumber(dto.getAlternateContactNumber());
        if (dto.getFirstMeetingDate() != null) lead.setFirstMeetingDate(dto.getFirstMeetingDate());
        if (dto.getFreezingAmount() != 0.0f) lead.setFreezingAmount(dto.getFreezingAmount());
        if (dto.getFirstCallDate() != null) lead.setFirstCallDate(dto.getFirstCallDate());
        if (dto.getFreezingAmountProof() != null) lead.setFreezingAmountProof(dto.getFreezingAmountProof());
        if (dto.getFreezingPaymentDate() != null) lead.setFreezingPaymentDate(dto.getFreezingPaymentDate());
        if (dto.getFreezingPaymentMode() != null) lead.setFreezingPaymentMode(dto.getFreezingPaymentMode());
        if (dto.getIsFreeze() != null) lead.setIsFreeze(dto.getIsFreeze());
        if (dto.getDesignTimeline() != null) lead.setDesignTimeline(dto.getDesignTimeline());
        if (dto.getFloorPlan() != null) lead.setFloorPlan(dto.getFloorPlan());
        if (dto.getPropertyName() != null) lead.setPropertyName(dto.getPropertyName());
        if (dto.getCompanyId() != null) lead.setCompanyId(dto.getCompanyId());
        if (dto.getRequirements() != null) lead.setRequirements(dto.getRequirements());
        if (dto.getGst() != null) lead.setGst(dto.getGst());






    }

    // Helper: Set default stageId if not provided
    private void setDefaultStageIdIfMissing(LeadModel lead) {
        if (lead.getStageId() == null || lead.getStageId().trim().isEmpty()) {
            List<String> stageNames = pipelineStageService.getStageNames();
            if (!stageNames.isEmpty()) {
                String defaultStageName = stageNames.get(0); // "New"
                var defaultStage = pipelineStageService.getStageByName(defaultStageName);
                if (defaultStage.isPresent()) {
                    lead.setStageId(defaultStage.get().getStageId());
                }
            }
        }
    }

    // Helper: Create a new LeadModel from LeadRequestDTO
    private LeadModel createLeadModelFromDTO(LeadRequestDTO dto) {
        LeadModel lead = new LeadModel();
        assignLeadFields(lead, dto);
        return lead;
    }
    
    /**
     * Handle customer ID generation based on phone number
     * - If phone number exists in customers table, use existing customer ID
     * - If phone number is new, create new customer and generate new customer ID
     */
    private void handleCustomerIdGeneration(LeadModel lead) {
        // Skip if contact number is null or empty
        if (lead.getContactNumber() == null || lead.getContactNumber().trim().isEmpty()) {
            return;
        }
        
        // Check if customer with this phone number already exists
        Optional<Customer> existingCustomer = customerRepository.findByContactNumber(lead.getContactNumber());
        
        if (existingCustomer.isPresent()) {
            // Customer exists with this phone number - use existing customer ID
            Customer customer = existingCustomer.get();
            lead.setCustomerId(customer.getCustomerId());
            
            // Update customer information if lead has newer data
            boolean customerUpdated = false;
            if (lead.getName() != null && !lead.getName().trim().isEmpty() &&
                    !lead.getName().equals(customer.getCustomerName())) {
                customer.setCustomerName(lead.getName());
                customerUpdated = true;
            }
            if (lead.getEmail() != null && !lead.getEmail().trim().isEmpty() &&
                    !lead.getEmail().equals(customer.getEmail())) {
                customer.setEmail(lead.getEmail());
                customerUpdated = true;
            }
            if (lead.getGst() != null && !lead.getGst().trim().isEmpty() &&
                    !lead.getGst().equals(customer.getGst())) {
                customer.setGst(lead.getGst());
                customerUpdated = true;
            }

            
            // Save updated customer if any changes were made
            if (customerUpdated) {
                customerRepository.save(customer);
            }
        } else {
            // New customer - generate new customer ID and create customer record
            String newCustomerId = "CUS-" + snowflakeIdGenerator.nextId();
            lead.setCustomerId(newCustomerId);
            
            Customer newCustomer = Customer.builder()
                    .customerId(newCustomerId)
                    .companyId(lead.getCompanyId())
                    .customerName(lead.getName())
                    .email(lead.getEmail())
                    .contactNumber(lead.getContactNumber())
                    .gst(lead.getGst())
                    .build();
            customerRepository.save(newCustomer);
        }
    }

    //  Create a new lead
    public LeadModel createLead(LeadModel lead) {
        if (lead.getLeadId() == null || lead.getLeadId().isBlank()) {
            lead.setLeadId("LEAD-" + snowflakeIdGenerator.nextId());
        }




        setDefaultStageIdIfMissing(lead);
        validateStageId(lead.getStageId());
        // Add initial note to notesList if notes field is not empty
        if (lead.getNotes() != null && !lead.getNotes().trim().isEmpty()) {
            if (lead.getNotesList() == null) {
                lead.setNotesList(new ArrayList<>());
            }
            Note note = new Note();
            note.setId("NOTE-" + snowflakeIdGenerator.nextId());
            note.setContent(lead.getNotes());
            note.setUser(lead.getSubmittedBy() != null ? lead.getSubmittedBy() : lead.getName());
            note.setTimestamp(java.time.LocalDateTime.now().toString());
            lead.getNotesList().add(note);
        }
        return leadRepository.save(lead);
    }

    // Overload: Create a new lead from DTO
    public LeadModel createLead(LeadRequestDTO dto) {
        LeadModel lead = createLeadModelFromDTO(dto);
//        if (lead.getLeadId() == null || lead.getCustomerId().isBlank()) {
//            lead.setLeadId("CUS" + snowflakeIdGenerator.nextId());
//        }
        return createLead(lead);
    }

    // Update existing lead
    public LeadModel updateLead(String id, LeadModel updatedLead) {
        LeadModel existingLead = getLeadByLeadId(id); // Ensures lead exists
        updatedLead.setLeadId(existingLead.getLeadId()); // Retain original ID
        if (updatedLead.getStageId() != null && !updatedLead.getStageId().trim().isEmpty()) {
            validateStageId(updatedLead.getStageId());
        }
        return leadRepository.save(updatedLead);
    }

//    // Overload: Update lead from DTO
//    public LeadModel updateLead(String leadId, LeadRequestDTO dto,MultipartFile floorPlanFile,MultipartFile freezingAmountProofFile,MultipartFile bookingFormFile,MultipartFile paymentDetailsFile) {
//        LeadModel existingLead = getLeadByLeadId(leadId);
//        assignLeadFields(existingLead, dto);
//        if (floorPlanFile != null && !floorPlanFile.isEmpty()) {
//            String floorPlanFileUrl = minioService.uploadDocumentsImg(floorPlanFile, leadId);
//            existingLead.setFloorPlan(floorPlanFileUrl);
//        }
//        if (freezingAmountProofFile != null && !freezingAmountProofFile.isEmpty()) {
//            String freezingAmountProofFileUrl = minioService.uploadDocumentsImg(freezingAmountProofFile, leadId);
//            existingLead.setFreezingAmountProof(freezingAmountProofFileUrl);
//        }
//        if (bookingFormFile != null && !bookingFormFile.isEmpty()) {
//            String bookingFileUrl = minioService.uploadDocumentsImg(bookingFormFile, leadId);
//            existingLead.setBookingFormFileName(bookingFileUrl);
//        }
//        if (paymentDetailsFile != null && !paymentDetailsFile.isEmpty()) {
//            String paymentFileUrl = minioService.uploadDocumentsImg(paymentDetailsFile, leadId);
//            existingLead.setPaymentDetailsFileName(paymentFileUrl);
//        }
//        if (existingLead.getStageId() != null && !existingLead.getStageId().trim().isEmpty()) {
//            validateStageId(existingLead.getStageId());
//        }
//        return leadRepository.save(existingLead);
//    }
public LeadModel updateLead(String leadId, LeadRequestDTO dto, MultipartFile floorPlanFile,
                            MultipartFile freezingAmountProofFile, MultipartFile bookingFormFile,
                            MultipartFile paymentDetailsFile) {
    LeadModel existingLead = getLeadByLeadId(leadId);
    String oldStageId = existingLead.getStageId();

    // Update lead fields with DTO data
    assignLeadFields(existingLead, dto);

    // Handle file uploads
    if (floorPlanFile != null && !floorPlanFile.isEmpty()) {
        String floorPlanFileUrl = minioService.uploadDocumentsImg(floorPlanFile, leadId);
        existingLead.setFloorPlan(floorPlanFileUrl);
    }
    if (freezingAmountProofFile != null && !freezingAmountProofFile.isEmpty()) {
        String freezingAmountProofFileUrl = minioService.uploadDocumentsImg(freezingAmountProofFile, leadId);
        existingLead.setFreezingAmountProof(freezingAmountProofFileUrl);
    }
    if (bookingFormFile != null && !bookingFormFile.isEmpty()) {
        String bookingFileUrl = minioService.uploadDocumentsImg(bookingFormFile, leadId);
        existingLead.setBookingFormFileName(bookingFileUrl);
    }
    if (paymentDetailsFile != null && !paymentDetailsFile.isEmpty()) {
        String paymentFileUrl = minioService.uploadDocumentsImg(paymentDetailsFile, leadId);
        existingLead.setPaymentDetailsFileName(paymentFileUrl);
    }

    // Determine appropriate FormType based on filled fields
    FormType detectedFormType = detectFormTypeFromFields(existingLead);

    // If we detected a form type, update the stage accordingly
    if (detectedFormType != null) {
        Optional<PipelineStage> matchingStage = pipelineStageService.findByFormType(detectedFormType);
        if (matchingStage.isPresent()) {
            String newStageId = matchingStage.get().getStageId();
            existingLead.setStageId(newStageId);

            // Log the stage change
            if (!newStageId.equals(oldStageId)){
            logStageChange(existingLead, oldStageId, newStageId,
                    existingLead.getSubmittedBy() != null ? existingLead.getSubmittedBy() : "System");}
            // Generate Project ID and Customer ID only for CONVERTED leads
            if (detectedFormType == FormType.CONVERTED) {
                existingLead.setProjectId(generatedId.generateProjectId("GW-", LeadModel.class, "projectId"));
                handleCustomerIdGeneration(existingLead);
            }
        }
    }

    // Validate stage ID if present
    if (existingLead.getStageId() != null && !existingLead.getStageId().trim().isEmpty()) {
        validateStageId(existingLead.getStageId());
    }

    return leadRepository.save(existingLead);
}

    // New helper method to detect form type based on filled fields
    private FormType detectFormTypeFromFields(LeadModel lead) {
        if (lead.getReasonForLost() != null && !lead.getReasonForLost().isEmpty() &&
                lead.getDateOfLost() != null && !lead.getDateOfLost().isEmpty()) {
            return FormType.LOST;
        }
        // CONVERTED form type detection
        if (lead.getFinalQuotation() > 0 && lead.getSignupAmount() > 0 &&
                lead.getPaymentDate() != null && lead.getPaymentMode() != null && lead.getPaymentDetailsFileName() != null && lead.getBookingFormFileName() != null  ) {
            return FormType.CONVERTED;
        }

        // SEMICONVERTED detection
        if (lead.getFreezingAmount() > 0 && lead.getFreezingPaymentDate() != null && lead.getFreezingAmountProof() != null &&
                lead.getFreezingPaymentMode() != null ) {
            return FormType.SEMICONVERTED;
        }
        // HIGHPOTENTIAL detection (adjust these conditions based on your business logic)
        if (lead.getFinalQuotation() > 0 && lead.getDiscount() > 0  && lead.getDesignTimeline() != null && lead.getCompletionTimeline() != null ) {
            return FormType.HIGHPOTENTIAL;
        }
        // POTENTIAL detection (adjust these conditions based on your business logic)
        if (lead.getInitialQuote() > 0 && lead.getFirstMeetingDate() != null && lead.getDesignStyle() != null &&
                lead.getRequirements() != null ) {
            return FormType.POTENTIAL;
        }

        if (lead.getFirstCallDate()!= null && lead.getBudget() != null && lead.getFloorPlan() != null ) {
            return FormType.SEMI;
        }
        if (lead.getReasonForJunk() != null && !lead.getReasonForJunk().isEmpty() &&
                lead.getDateOfJunk() != null && !lead.getDateOfJunk().isEmpty()) {
            return FormType.JUNK;
        }


        return FormType.NEW; // Return null if no form type matches
    }
    public LeadModel updateLeadAgain(String leadId, LeadRequestDTO dto,MultipartFile freezingAmountProofFile) {
        LeadModel existingLead = getLeadByLeadId(leadId);
        assignLeadFields(existingLead, dto);
        if (freezingAmountProofFile != null && !freezingAmountProofFile.isEmpty()) {
            String freezingAmountProofFileUrl = minioService.uploadDocumentsImg(freezingAmountProofFile, leadId);
            existingLead.setFreezingAmountProof(freezingAmountProofFileUrl);
        }
        // Set isFreeze based on freezingAmount
        if (existingLead.getFreezingAmount() != 0.0f && existingLead.getFreezingAmount() > 0) {
            existingLead.setIsFreeze(true);
        } else {
            existingLead.setIsFreeze(false);
        }
        if (existingLead.getStageId() != null && !existingLead.getStageId().trim().isEmpty()) {
            validateStageId(existingLead.getStageId());
        }
        return leadRepository.save(existingLead);
    }

    //  Delete lead
    public void deleteLead(String id) {
        if (!leadRepository.existsById(id)) {
            throw new RuntimeException(" Cannot delete. Lead not found with id: " + id);
        }
        leadRepository.deleteById(id);
    }

    // Get leads by stageId (changed from status for better data integrity)
    public List<LeadModel> getLeadsByStageId(String stageId) {
        return leadRepository.findByStageId(stageId);
    }

    // Update lead stageId (changed from status for better data integrity)
    public LeadModel updateLeadStageId(String leadId, String stageId) {
        LeadModel lead = getLeadByLeadId(leadId);
        String oldStageId = lead.getStageId();
        
        // Validate that the new stageId exists in pipeline stages
        validateStageId(stageId);
        
        lead.setStageId(stageId);
        
        // Log stage change
        logStageChange(lead, oldStageId, stageId, lead.getSubmittedBy() != null ? lead.getSubmittedBy() : "System");
        
        return leadRepository.save(lead);
    }
    public LeadModel updateLeadStageByFormType(String leadId, FormType formType,String reasonForLost,String dateOfLost, String reasonForJunk,String dateOfJunk) {
        LeadModel lead = getLeadByLeadId(leadId);

        // Find the stage that matches the given formType and is active
        PipelineStage stage = pipelineStageService.findByFormType(formType)
                .orElseThrow(() -> new RuntimeException("No stage found with formType: " + formType));

        String oldStageId = lead.getStageId();
        lead.setStageId(stage.getStageId());
        //  Set reasons if provided
        if (reasonForLost != null && !reasonForLost.trim().isEmpty()) {
            lead.setReasonForLost(reasonForLost.trim());
        }
        if (dateOfLost != null && !dateOfLost.trim().isEmpty()) {
            lead.setDateOfLost (dateOfLost.trim());
        }
        if (dateOfJunk != null && !dateOfJunk.trim().isEmpty()) {
            lead.setDateOfJunk (dateOfJunk.trim());
        }
        if (reasonForJunk != null && !reasonForJunk.trim().isEmpty()) {
            lead.setReasonForJunk(reasonForJunk.trim());
        }

        logStageChange(lead, oldStageId, stage.getStageId(), lead.getSubmittedBy() != null ? lead.getSubmittedBy() : "System");

        return leadRepository.save(lead);
    }


    public void logStageChange(LeadModel lead, String oldStageId, String newStageId, String user) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("oldStageId", oldStageId);
        metadata.put("newStageId", newStageId);
        
        // Get stage names for better logging
        String oldStageName = "Unknown";
        String newStageName = "Unknown";
        
        var oldStage = pipelineStageService.getStageByIdOptional(oldStageId);
        var newStage = pipelineStageService.getStageByIdOptional(newStageId);
        
        if (oldStage.isPresent()) {
            oldStageName = oldStage.get().getName();
        }
        if (newStage.isPresent()) {
            newStageName = newStage.get().getName();
        }
        
        ActivityLog log = new ActivityLog();
        log.setId("LOG-" + snowflakeIdGenerator.nextId());
        log.setAction("Stage changed");
        log.setDetails(oldStageName + " → " + newStageName);
        log.setUser(user);
        log.setTimestamp(LocalDateTime.now().toString());
        log.setActivityType("STATUS_CHANGE");
        log.setMetadata(metadata);
        
        if (lead.getActivityLogs() == null) {
            lead.setActivityLogs(new ArrayList<>());
        }
        lead.getActivityLogs().add(log);
    }

    public void logActivityCompletion(LeadModel lead, Activity activity, String user) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("activityId", activity.getId());
        metadata.put("activityType", activity.getType());
        metadata.put("activityTitle", activity.getTitle());
        metadata.put("activityNotes", activity.getNotes());
        
        ActivityLog log = new ActivityLog();
        log.setId("LOG-" + snowflakeIdGenerator.nextId());
        log.setAction("Activity completed");
        log.setDetails(activity.getNotes());
        log.setUser(user);
        log.setTimestamp(LocalDateTime.now().toString());
        log.setActivityType("ACTIVITY_COMPLETION");
        log.setMetadata(metadata);
        
        if (lead.getActivityLogs() == null) {
            lead.setActivityLogs(new ArrayList<>());
        }
        lead.getActivityLogs().add(log);
    }

    public List<LeadModel> getLeadsForSales(String employeeId) {
        return leadRepository.findBySalesRep(employeeId);
    }

    public List<LeadModel> getLeadsForSalesByStageId(String employeeId, String stageId) {
        return leadRepository.findBySalesRepAndStageId(employeeId, stageId);
    }

    // If you have a manager/team field, implement filtering by team/department here
    public List<LeadModel> getLeadsForManager(String managerId) {
        // For now, return all leads (or filter by team if you have that info)
        return leadRepository.findAll();
        // If you have a manager/team field:
        // return leadRepository.findByManagerId(managerId);
    }

    // Lead Conversion Method
    public LeadModel convertLead(String leadId, ConvertLeadRequestDTO conversionData, String user) {
        LeadModel lead = getLeadByLeadId(leadId);
        String oldStageId = lead.getStageId();

        // Get the "Converted" stage ID
        var convertedStage = pipelineStageService.findByFormType(FormType.CONVERTED);
        if (convertedStage.isEmpty()) {

            throw new RuntimeException(" 'Converted' stage not found in pipeline");

        }
        String convertedStageId = convertedStage.get().getStageId();
        
        // Validate lead can be converted
        if (convertedStageId.equals(lead.getStageId())) {

            throw new RuntimeException(" Lead is already converted");

        }
        
        var lostStage = pipelineStageService.findByFormType(FormType.LOST);
        if (lostStage.isPresent() && lostStage.get().getStageId().equals(lead.getStageId())) {

            throw new RuntimeException(" Cannot convert a lost lead");

        }
        
        // Validate required lead information
        if (lead.getName() == null || lead.getName().trim().isEmpty()) {

            throw new RuntimeException(" Lead name is required for conversion");
        }
        
        if (lead.getContactNumber() == null || lead.getContactNumber().trim().isEmpty()) {
            throw new RuntimeException(" Contact number is required for conversion");
        }

        // Email is optional for conversion - removed validation
        



        if ( conversionData.getSignupAmount() <=0 ) {
            throw new RuntimeException("Sign-up amount is required for conversion");
        }
        
        // Update lead with conversion data

        lead.setSignupAmount(conversionData.getSignupAmount());
        lead.setPaymentDate(conversionData.getPaymentDate());
        lead.setPaymentMode(conversionData.getPaymentMode());
        lead.setPanNumber(conversionData.getPanNumber());
        lead.setDiscount(conversionData.getDiscount());
        lead.setGst(conversionData.getGst());


        lead.setProjectId(generatedId.generateProjectId("GW-", LeadModel.class, "projectId"));


        // Change stageId to CONVERTED
        lead.setStageId(convertedStageId);
        logStageChange(lead, oldStageId, convertedStageId, lead.getSubmittedBy() != null ? lead.getSubmittedBy() : "System");
        handleCustomerIdGeneration(lead);


        return leadRepository.save(lead);
    }

    public LeadModel updateLeadAssignment(String leadId, LeadAssignmentRequestDTO assignmentData, String manager) {
        LeadModel lead = getLeadByLeadId(leadId);
        // Validate salesRep
        String salesRepId = assignmentData.getAssignedSalesRep();
        if (salesRepId != null && !employeeService.getEmployeeById(salesRepId).isPresent()) {
            throw new RuntimeException("SalesRep with ID " + salesRepId + " does not exist.");
        }
        // Validate designer
        String designerId = assignmentData.getAssignedDesigner();
        if (designerId != null && !employeeService.getEmployeeById(designerId).isPresent()) {
            throw new RuntimeException("Designer with ID " + designerId + " does not exist.");
        }
        lead.setSalesRep(salesRepId);
        lead.setDesigner(designerId);
        return leadRepository.save(lead);
    }

    public LeadModel addActivity(String leadId, ActivityDTO activityDTO, String user) {
        LeadModel lead = getLeadByLeadId(leadId);
        
        if (lead.getActivities() == null) {
            lead.setActivities(new ArrayList<>());
        }
        
        Activity activity = new Activity();
        activity.setId("ACT-" + snowflakeIdGenerator.nextId());
        activity.setType(activityDTO.getType());
        activity.setTitle(activityDTO.getTitle());
        activity.setNotes(activityDTO.getNotes());
        activity.setDueDate(activityDTO.getDueDate());
        activity.setDueTime(activityDTO.getDueTime());
        activity.setUser(user);
        activity.setStatus(activityDTO.getStatus());
        activity.setMeetingLink(activityDTO.getMeetingLink());
        activity.setAttendees(activityDTO.getAttendees());
        activity.setCallPurpose(activityDTO.getCallPurpose());
        activity.setCallOutcome(activityDTO.getCallOutcome());
        activity.setNextFollowUpDate(activityDTO.getNextFollowUpDate());
        activity.setNextFollowUpTime(activityDTO.getNextFollowUpTime());
        activity.setMeetingVenue(activityDTO.getMeetingVenue());
        activity.setNote(activityDTO.getNote());
        activity.setAttachment(activityDTO.getAttachment());
        
        lead.getActivities().add(activity);
        // Log activity creation
        if (lead.getActivityLogs() == null) {
            lead.setActivityLogs(new ArrayList<>());
        }
        ActivityLog log = new ActivityLog();
        log.setId("LOG-" + snowflakeIdGenerator.nextId());
        log.setAction("Activity created");
        log.setDetails(activity.getTitle());
        log.setUser(user);
        log.setTimestamp(LocalDateTime.now().toString());
        log.setActivityType(activity.getType());
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("activityId", activity.getId());
        metadata.put("activityTitle", activity.getTitle());
        metadata.put("activityNotes", activity.getNotes());
        metadata.put("activityType", activity.getType());
        log.setMetadata(metadata);
        lead.getActivityLogs().add(log);
        
        return leadRepository.save(lead);
    }

//    public LeadModel updateActivity(String leadId, String activityId, ActivityDTO activityDTO, String user) {
//        LeadModel lead = getLeadByLeadId(leadId);
//
//        if (lead.getActivities() == null) {
//            throw new RuntimeException(" No activities found for this lead");
//        }
//
//        Activity activityToUpdate = lead.getActivities().stream()
//                .filter(activity -> activity.getId().equals(activityId))
//                .findFirst()
//                .orElseThrow(() -> new RuntimeException(" Activity not found with id: " + activityId));
//
//        // Update activity fields
//        if (activityDTO.getType() != null) {
//            activityToUpdate.setType(activityDTO.getType());
//        }
//        if (activityDTO.getTitle() != null) {
//            activityToUpdate.setTitle(activityDTO.getTitle());
//        }
//        if (activityDTO.getNotes() != null) {
//            activityToUpdate.setNotes(activityDTO.getNotes());
//        }
//        if (activityDTO.getDueDate() != null) {
//            activityToUpdate.setDueDate(activityDTO.getDueDate());
//        }
//        if (activityDTO.getDueTime() != null) {
//            activityToUpdate.setDueTime(activityDTO.getDueTime());
//        }
//        if (activityDTO.getStatus() != null) {
//            activityToUpdate.setStatus(activityDTO.getStatus());
//        }
//        if (activityDTO.getMeetingLink() != null) {
//            activityToUpdate.setMeetingLink(activityDTO.getMeetingLink());
//        }
//        if (activityDTO.getAttendees() != null) {
//            activityToUpdate.setAttendees(activityDTO.getAttendees());
//        }
//        if (activityDTO.getCallPurpose() != null) {
//            activityToUpdate.setCallPurpose(activityDTO.getCallPurpose());
//        }
//        if (activityDTO.getCallOutcome() != null) {
//            activityToUpdate.setCallOutcome(activityDTO.getCallOutcome());
//        }
//        if (activityDTO.getNextFollowUpDate() != null) {
//            activityToUpdate.setNextFollowUpDate(activityDTO.getNextFollowUpDate());
//        }
//        if (activityDTO.getNextFollowUpTime() != null) {
//            activityToUpdate.setNextFollowUpTime(activityDTO.getNextFollowUpTime());
//        }
//        if (activityDTO.getMeetingVenue() != null) {
//            activityToUpdate.setMeetingVenue(activityDTO.getMeetingVenue());
//        }
//        if (activityDTO.getNote() != null) {
//            activityToUpdate.setNote(activityDTO.getNote());
//        }
//        if (activityDTO.getAttachment() != null) {
//            activityToUpdate.setAttachment(activityDTO.getAttachment());
//        }
//
//        logActivityCompletion(lead, activityToUpdate, user);
//
//        return leadRepository.save(lead);
//    }
public LeadModel updateActivityWithFile(String leadId, String activityId, ActivityDTO activityDTO, MultipartFile file, String user) {
    LeadModel lead = getLeadByLeadId(leadId);

    List<Activity> activities = lead.getActivities();
    if (activities == null) {
        throw new RuntimeException("No activities found for this lead.");
    }

    Activity activity = activities.stream()
            .filter(a -> a.getId().equals(activityId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Activity not found."));

    if (activityDTO.getType() != null) activity.setType(activityDTO.getType());
    if (activityDTO.getTitle() != null) activity.setTitle(activityDTO.getTitle());
    if (activityDTO.getNotes() != null) activity.setNotes(activityDTO.getNotes());
    if (activityDTO.getDueDate() != null) activity.setDueDate(activityDTO.getDueDate());
    if (activityDTO.getDueTime() != null) activity.setDueTime(activityDTO.getDueTime());
    if (activityDTO.getStatus() != null) activity.setStatus(activityDTO.getStatus());
    if (activityDTO.getMeetingLink() != null) activity.setMeetingLink(activityDTO.getMeetingLink());
    if (activityDTO.getAttendees() != null) activity.setAttendees(activityDTO.getAttendees());
    if (activityDTO.getCallPurpose() != null) activity.setCallPurpose(activityDTO.getCallPurpose());
    if (activityDTO.getCallOutcome() != null) activity.setCallOutcome(activityDTO.getCallOutcome());
    if (activityDTO.getNextFollowUpDate() != null) activity.setNextFollowUpDate(activityDTO.getNextFollowUpDate());
    if (activityDTO.getNextFollowUpTime() != null) activity.setNextFollowUpTime(activityDTO.getNextFollowUpTime());
    if (activityDTO.getMeetingVenue() != null) activity.setMeetingVenue(activityDTO.getMeetingVenue());
    if (activityDTO.getNote() != null) activity.setNote(activityDTO.getNote());


    if (file != null && !file.isEmpty()) {
        String fileUrl = minioService.uploadDocumentsImg(file, leadId);
        activity.setAttachment(fileUrl);
    } else if (activityDTO.getAttachment() != null && activityDTO.getAttachment().isBlank()) {
        // If frontend sent blank string, user wants to remove the file
        activity.setAttachment("");
    }
// else: keep existing attachment as-is



    // Log the update
    if (lead.getActivityLogs() == null) {
        lead.setActivityLogs(new ArrayList<>());
    }
    ActivityLog log = new ActivityLog();
    log.setId("LOG-" + snowflakeIdGenerator.nextId());
    log.setAction("Activity updated");
    log.setDetails(activity.getTitle());
    log.setUser(user);
    log.setTimestamp(LocalDateTime.now().toString());
    log.setActivityType(activity.getType());
    Map<String, Object> metadata = new HashMap<>();
    metadata.put("activityId", activity.getId());
    metadata.put("activityTitle", activity.getTitle());
    metadata.put("activityNotes", activity.getNotes());
    metadata.put("activityType", activity.getType());
    log.setMetadata(metadata);
    lead.getActivityLogs().add(log);

    leadRepository.save(lead); // Save updated lead
    return lead;
}

    public LeadModel deleteActivity(String leadId, String activityId) {
        LeadModel lead = getLeadByLeadId(leadId);
        if (lead.getActivities() == null) {
            throw new RuntimeException(" No activities found for this lead");
        }
        Activity deletedActivity = lead.getActivities().stream()
            .filter(activity -> activity.getId().equals(activityId))
            .findFirst()
            .orElse(null);
        boolean removed = lead.getActivities().removeIf(activity -> activity.getId().equals(activityId));
        if (!removed) {
            throw new RuntimeException(" Activity not found with id: " + activityId);
        }
        // Add ActivityLog for deletion
        if (deletedActivity != null) {
            if (lead.getActivityLogs() == null) {
                lead.setActivityLogs(new ArrayList<>());
            }
            ActivityLog log = new ActivityLog();
            log.setId("LOG-" + snowflakeIdGenerator.nextId());
            log.setAction("Activity Deleted");
            log.setDetails(deletedActivity.getType() + ": " + (deletedActivity.getNotes() != null ? deletedActivity.getNotes() : ""));
            log.setUser(lead.getSubmittedBy() != null ? lead.getSubmittedBy() : "System");
            log.setTimestamp(LocalDateTime.now().toString());
            log.setActivityType(deletedActivity.getType());
            log.setMetadata(new HashMap<>());
            lead.getActivityLogs().add(log);
        }
        return leadRepository.save(lead);
    }

    public String getActivityStatus(String leadId, String activityId) {
        LeadModel lead = getLeadByLeadId(leadId);
        
        if (lead.getActivities() == null) {
            throw new RuntimeException(" No activities found for this lead");
        }
        
        Activity activity = lead.getActivities().stream()
                .filter(act -> act.getId().equals(activityId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException(" Activity not found with id: " + activityId));
        
        return activity.getStatus();
    }

    public LeadModel updateActivityStatus(String leadId, String activityId, String status) {
        LeadModel lead = getLeadByLeadId(leadId);
        
        if (lead.getActivities() == null) {
            throw new RuntimeException(" No activities found for this lead");
        }
        
        Activity activity = lead.getActivities().stream()
                .filter(act -> act.getId().equals(activityId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException(" Activity not found with id: " + activityId));
        
        String oldStatus = activity.getStatus();
        activity.setStatus(status);
        // Log when activity is completed or done
        if (("completed".equalsIgnoreCase(status) || "done".equalsIgnoreCase(status)) &&
            !("completed".equalsIgnoreCase(oldStatus) || "done".equalsIgnoreCase(oldStatus))) {
            logActivityCompletion(lead, activity, lead.getSubmittedBy() != null ? lead.getSubmittedBy() : "System");
        }
        
        return leadRepository.save(lead);
    }

    public LeadModel addNote(String leadId, NoteDTO noteDTO, String user) {
        LeadModel lead = getLeadByLeadId(leadId);
        
        if (lead.getNotesList() == null) {
            lead.setNotesList(new ArrayList<>());
        }
        
        Note note = new Note();
        note.setId("NOTE-" + snowflakeIdGenerator.nextId());
        note.setContent(noteDTO.getContent());
        note.setUser(user);
        note.setTimestamp(LocalDateTime.now().toString());
        
        lead.getNotesList().add(note);
        
        return leadRepository.save(lead);
    }

    public LeadModel updateNote(String leadId, String noteId, NoteDTO noteDTO, String user) {
        LeadModel lead = getLeadByLeadId(leadId);
        
        if (lead.getNotesList() == null) {
            throw new RuntimeException(" No notes found for this lead");
        }
        
        Note noteToUpdate = lead.getNotesList().stream()
                .filter(note -> note.getId().equals(noteId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException(" Note not found with id: " + noteId));
        
        if (noteDTO.getContent() != null) {
            noteToUpdate.setContent(noteDTO.getContent());
        }
        noteToUpdate.setUser(user);
        return leadRepository.save(lead);
    }

    public LeadModel deleteNote(String leadId, String noteId) {
        LeadModel lead = getLeadByLeadId(leadId);
        
        if (lead.getNotesList() == null) {
            throw new RuntimeException(" No notes found for this lead");
        }
        
        boolean removed = lead.getNotesList().removeIf(note -> note.getId().equals(noteId));
        
        if (!removed) {
            throw new RuntimeException(" Note not found with id: " + noteId);
        }
        
        return leadRepository.save(lead);
    }

    public List<ActivityLog> getActivityLogs(String leadId) {
        LeadModel lead = getLeadByLeadId(leadId);
        return lead.getActivityLogs() != null ? lead.getActivityLogs() : new ArrayList<>();
    }

    public LeadModel addActivityLog(String leadId, ActivityLogRequestDTO activityLogDTO, String user) {
        LeadModel lead = getLeadByLeadId(leadId);
        
        if (lead.getActivityLogs() == null) {
            lead.setActivityLogs(new ArrayList<>());
        }
        
        ActivityLog log = new ActivityLog();
        log.setId(activityLogDTO.getId() != null ? activityLogDTO.getId() : "LOG-" + snowflakeIdGenerator.nextId());
        log.setAction(activityLogDTO.getAction());
        log.setDetails(activityLogDTO.getDetails());
        log.setUser(activityLogDTO.getUser() != null ? activityLogDTO.getUser() : user);
        log.setTimestamp(activityLogDTO.getTimestamp() != null ? activityLogDTO.getTimestamp() : LocalDateTime.now().toString());
        log.setActivityType(activityLogDTO.getActivityType() != null ? activityLogDTO.getActivityType() : "USER_ACTION");
        if (activityLogDTO.getMetadata() != null) {
            log.setMetadata(activityLogDTO.getMetadata());
        }
        
        lead.getActivityLogs().add(log);
        
        return leadRepository.save(lead);
    }

    public LeadModel uploadPaymentDetails(String leadId, MultipartFile file, String user) {
        LeadModel lead = getLeadByLeadId(leadId);
        
        String fileName = file.getOriginalFilename();
        minioService.uploadFile("documents", file, leadId);
        
        lead.setPaymentDetailsFileName(fileName);
        
        return leadRepository.save(lead);
    }

    public LeadModel uploadBookingForm(String leadId, MultipartFile file, String user) {
        LeadModel lead = getLeadByLeadId(leadId);
        
        String fileName = file.getOriginalFilename();
        minioService.uploadFile("documents", file, leadId);
        
        lead.setBookingFormFileName(fileName);
        
        return leadRepository.save(lead);
    }

    public ConversionStatsResponse getConversionStats() {
        return getConversionStats(null);
    }

    public ConversionStatsResponse getConversionStatsForSales(String employeeId) {
        return getConversionStats(employeeId);
    }

    // Consolidated statistics method
    public ConversionStatsResponse getConversionStats(String employeeId) {
        List<LeadModel> leads = employeeId != null ? 
            getLeadsForSales(employeeId) : getAllLeads();
        
        ConversionStatsResponse stats = new ConversionStatsResponse();
        stats.setTotalLeads(leads.size());
        
        // Get stage names for counting
        var newStage = pipelineStageService.getStageByName("New");
        var assignedStage = pipelineStageService.getStageByName("Assigned");
        var semiStage = pipelineStageService.getStageByName("Semi");
        var potentialStage = pipelineStageService.getStageByName("Potential");
        var highpotentialStage = pipelineStageService.getStageByName("High Potential");
        var freezeStage = pipelineStageService.getStageByName("Freeze");
        var convertedStage = pipelineStageService.getStageByName("Converted");
        var junkStage = pipelineStageService.getStageByName("Junk");
        var lostStage = pipelineStageService.getStageByName("Lost");
        
        for (LeadModel lead : leads) {

            if (assignedStage.isPresent() && assignedStage.get().getStageId().equals(lead.getStageId())) {
                stats.setAssignedLeads(stats.getAssignedLeads() + 1);
            }  else if (newStage.isPresent() && newStage.get().getStageId().equals(lead.getStageId())) {
                stats.setNewLeads(stats.getNewLeads() + 1);
            }else if (semiStage.isPresent() && semiStage.get().getStageId().equals(lead.getStageId())) {
                stats.setSemiLeads(stats.getSemiLeads() + 1);
            } else if (potentialStage.isPresent() && potentialStage.get().getStageId().equals(lead.getStageId())) {
                stats.setPotentialLeads(stats.getPotentialLeads() + 1);
            } else if (highpotentialStage.isPresent() && highpotentialStage.get().getStageId().equals(lead.getStageId())) {
                stats.setHighPotentialLeads(stats.getHighPotentialLeads() + 1);
            } else if (convertedStage.isPresent() && convertedStage.get().getStageId().equals(lead.getStageId())) {
                stats.setConvertedLeads(stats.getConvertedLeads() + 1);
            } else if (lostStage.isPresent() && lostStage.get().getStageId().equals(lead.getStageId())) {
                stats.setLostLeads(stats.getLostLeads() + 1);
            }else if (junkStage.isPresent() && junkStage.get().getStageId().equals(lead.getStageId())) {
                stats.setJunkLeads(stats.getJunkLeads() + 1);
            }else if (freezeStage.isPresent() && freezeStage.get().getStageId().equals(lead.getStageId())) {
                stats.setFreezeLeads(stats.getFreezeLeads() + 1);
            }
        }
        
        // Calculate conversion rate
        if (stats.getTotalLeads() > 0) {
            stats.setConversionRate((double) stats.getConvertedLeads() / stats.getTotalLeads() * 100);
        }
        
        return stats;
    }

    public List<CompletedActivityResponse> getAllCompletedActivities() {
        return getCompletedActivitiesForSales(null);
    }

    public List<CompletedActivityResponse> getCompletedActivitiesForSales(String employeeId) {
        List<LeadModel> leads = employeeId != null ? 
            getLeadsForSales(employeeId) : getAllLeads();
        List<CompletedActivityResponse> completedActivities = new ArrayList<>();
        
        for (LeadModel lead : leads) {
            if (lead.getActivities() != null) {
                for (Activity activity : lead.getActivities()) {
                    if ("completed".equalsIgnoreCase(activity.getStatus())) {
                        CompletedActivityResponse response = new CompletedActivityResponse();
                        response.setLeadId(lead.getLeadId());
                        response.setLeadName(lead.getName());
                        response.setActivity(activity);
                        completedActivities.add(response);
                    }
                }
            }
        }
        
        return completedActivities;
    }

    public static class CompletedActivityResponse {
        private String leadId;
        private String leadName;
        private Activity activity;

        // Getters and setters
        public String getLeadId() { return leadId; }
        public void setLeadId(String leadId) { this.leadId = leadId; }
        public String getLeadName() { return leadName; }
        public void setLeadName(String leadName) { this.leadName = leadName; }
        public Activity getActivity() { return activity; }
        public void setActivity(Activity activity) { this.activity = activity; }
    }

    public static class ConversionStatsResponse {
        private int totalLeads;
        private int newLeads;
        private int convertedLeads;
        private int semiLeads;
        private int freezeLeads;
        private int assignedLeads;
        private int junkLeads;
        private int lostLeads;
        private int potentialLeads;
        private int highpotentialLeads;
        private double conversionRate;

        // Getters and setters
        public int getTotalLeads() { return totalLeads; }
        public void setTotalLeads(int totalLeads) { this.totalLeads = totalLeads; }
        public int getNewLeads() { return newLeads; }
        public void setNewLeads(int newLeads) { this.newLeads = newLeads; }
        public int getConvertedLeads() { return convertedLeads; }
        public void setConvertedLeads(int convertedLeads) { this.convertedLeads = convertedLeads; }
        public int getSemiLeads() { return semiLeads; }
        public void setSemiLeads(int semiLeads) { this.semiLeads = semiLeads; }
        public int getFreezeLeads() { return freezeLeads; }
        public void setFreezeLeads(int freezeLeads) { this.freezeLeads = freezeLeads; }
        public int getAssignedLeads() { return assignedLeads; }
        public void setAssignedLeads(int assignedLeads) { this.assignedLeads = assignedLeads; }
        public int getJunkLeads() { return junkLeads; }
        public void setJunkLeads(int junkLeads) { this.junkLeads = junkLeads; }
        public int getLostLeads() { return lostLeads; }
        public void setLostLeads(int lostLeads) { this.lostLeads = lostLeads; }
        public int getPotentialLeads() { return potentialLeads; }
        public void setPotentialLeads(int potentialLeads) { this.potentialLeads = potentialLeads; }
        public int getHighPotentialLeads() { return highpotentialLeads; }
        public void setHighPotentialLeads(int highpotentialLeads) { this.highpotentialLeads = highpotentialLeads; }
        public double getConversionRate() { return conversionRate; }
        public void setConversionRate(double conversionRate) { this.conversionRate = conversionRate; }
    }

    public List<LeadModel> getLeadsWithFilters(String stageId, String employeeId) {
        if (stageId != null && employeeId != null) {
            return getLeadsForSalesByStageId(employeeId, stageId);
        } else if (stageId != null) {
            return getLeadsByStageId(stageId);
        } else if (employeeId != null) {
            return getLeadsForSales(employeeId);
        } else {
            return getAllLeads();
        }
    }

    public LeadConversionResponseDTO convertLeadWithResponse(String leadId, ConvertLeadRequestDTO conversionData, String user) {
        LeadModel convertedLead = convertLead(leadId, conversionData, user);
        
        LeadConversionResponseDTO response = new LeadConversionResponseDTO();
        response.setLeadId(convertedLead.getLeadId());
        response.setLeadName(convertedLead.getName());
        response.setSignupAmount(convertedLead.getSignupAmount());
        response.setPaymentDate(convertedLead.getPaymentDate());
        response.setPaymentMode(convertedLead.getPaymentMode());
        response.setPanNumber(convertedLead.getPanNumber());
        response.setDiscount(convertedLead.getDiscount());
        response.setGst(convertedLead.getGst());
        response.setConversionNoteId(findConversionNoteId(convertedLead));
        response.setConversionTimestamp(LocalDateTime.now().toString());
        response.setConvertedBy(user);
        
        return response;
    }

    private String findConversionNoteId(LeadModel convertedLead) {
        if (convertedLead.getNotesList() != null) {
            for (Note note : convertedLead.getNotesList()) {
                if (note.getContent().startsWith(" LEAD CONVERTED:")) {
                    return note.getId();
                }
            }
        }
        return null;
    }

    public LeadModel addActivitiesBulk(String leadId, List<ActivityDTO> activities, String user) {
        LeadModel lead = getLeadByLeadId(leadId);
        if (lead.getActivities() == null) {
            lead.setActivities(new ArrayList<>());
        }
        for (ActivityDTO activityDTO : activities) {
            Activity activity = new Activity();
            activity.setId("ACT-" + snowflakeIdGenerator.nextId());
            activity.setType(activityDTO.getType());
            activity.setTitle(activityDTO.getTitle());
            activity.setNotes(activityDTO.getNotes());
            activity.setDueDate(activityDTO.getDueDate());
            activity.setDueTime(activityDTO.getDueTime());
            activity.setUser(user);
            activity.setStatus(activityDTO.getStatus());
            activity.setMeetingLink(activityDTO.getMeetingLink());
            activity.setAttendees(activityDTO.getAttendees());
            activity.setCallPurpose(activityDTO.getCallPurpose());
            activity.setCallOutcome(activityDTO.getCallOutcome());
            activity.setNextFollowUpDate(activityDTO.getNextFollowUpDate());
            activity.setNextFollowUpTime(activityDTO.getNextFollowUpTime());
            activity.setMeetingVenue(activityDTO.getMeetingVenue());
            activity.setNote(activityDTO.getNote());
            activity.setAttachment(activityDTO.getAttachment());
            lead.getActivities().add(activity);
            // Log activity creation
            if (lead.getActivityLogs() == null) {
                lead.setActivityLogs(new ArrayList<>());
            }
            ActivityLog log = new ActivityLog();
            log.setId("LOG-" + snowflakeIdGenerator.nextId());
            log.setAction("Activity created");
            log.setDetails(activity.getTitle());
            log.setUser(user);
            log.setTimestamp(LocalDateTime.now().toString());
            log.setActivityType(activity.getType());
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("activityId", activity.getId());
            metadata.put("activityTitle", activity.getTitle());
            metadata.put("activityNotes", activity.getNotes());
            metadata.put("activityType", activity.getType());
            log.setMetadata(metadata);
            lead.getActivityLogs().add(log);
        }
        leadRepository.save(lead); // Save updated lead
        return lead;
    }

    public LeadModel addActivitiesBulkWithFiles(String leadId, List<ActivityDTO> activities, List<MultipartFile> files, String user) {
        LeadModel lead = getLeadByLeadId(leadId);
        if (lead.getActivities() == null) {
            lead.setActivities(new ArrayList<>());
        }
        for (int i = 0; i < activities.size(); i++) {
            ActivityDTO activityDTO = activities.get(i);
            Activity activity = new Activity();
            activity.setId("ACT-" + snowflakeIdGenerator.nextId());
            activity.setType(activityDTO.getType());
            activity.setTitle(activityDTO.getTitle());
            activity.setNotes(activityDTO.getNotes());
            activity.setDueDate(activityDTO.getDueDate());
            activity.setDueTime(activityDTO.getDueTime());
            activity.setUser(user);
            activity.setStatus(activityDTO.getStatus());
            activity.setMeetingLink(activityDTO.getMeetingLink());
            activity.setAttendees(activityDTO.getAttendees());
            activity.setCallPurpose(activityDTO.getCallPurpose());
            activity.setCallOutcome(activityDTO.getCallOutcome());
            activity.setNextFollowUpDate(activityDTO.getNextFollowUpDate());
            activity.setNextFollowUpTime(activityDTO.getNextFollowUpTime());
            activity.setMeetingVenue(activityDTO.getMeetingVenue());
            activity.setNote(activityDTO.getNote());
            // Handle file upload if file is provided for this activity
            if (files != null && files.size() > i && files.get(i) != null && !files.get(i).isEmpty()) {
                String fileUrl = minioService.uploadDocumentsImg(files.get(i), leadId);
                activity.setAttachment(fileUrl);
            } else {
                activity.setAttachment(activityDTO.getAttachment());
            }
            lead.getActivities().add(activity);
            // Log activity creation
            if (lead.getActivityLogs() == null) {
                lead.setActivityLogs(new ArrayList<>());
            }
            ActivityLog log = new ActivityLog();
            log.setId("LOG-" + snowflakeIdGenerator.nextId());
            log.setAction("Activity created");
            log.setDetails(activity.getTitle());
            log.setUser(user);
            log.setTimestamp(LocalDateTime.now().toString());
            log.setActivityType(activity.getType());
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("activityId", activity.getId());
            metadata.put("activityTitle", activity.getTitle());
            metadata.put("activityNotes", activity.getNotes());
            metadata.put("activityType", activity.getType());
            log.setMetadata(metadata);
            lead.getActivityLogs().add(log);
        }
        leadRepository.save(lead); // Save updated lead
        return lead;
    }

    public LeadConversionResponseDTO convertLeadWithDocs(
        String leadId,
        ConvertLeadRequestDTO conversionData,
        MultipartFile paymentDetailsFile,
        MultipartFile bookingFormFile,
        String user
    ) {
        LeadModel lead = getLeadByLeadId(leadId);

        // Upload and set payment details file
        if (paymentDetailsFile != null && !paymentDetailsFile.isEmpty()) {
            String paymentFileUrl = minioService.uploadDocumentsImg(paymentDetailsFile, leadId);
            lead.setPaymentDetailsFileName(paymentFileUrl);
        }

        // Upload and set booking form file
        if (bookingFormFile != null && !bookingFormFile.isEmpty()) {
            String bookingFileUrl = minioService.uploadDocumentsImg(bookingFormFile, leadId);
            lead.setBookingFormFileName(bookingFileUrl);
        }
        // Call handleCustomerIdGeneration to set/update customerId and possibly customer data
        handleCustomerIdGeneration(lead);
        // Save the lead after setting file fields
        leadRepository.save(lead);

        // Existing conversion logic
        LeadModel convertedLead = convertLead(leadId, conversionData, user);


        // Build and return response DTO as before
        LeadConversionResponseDTO response = new LeadConversionResponseDTO();
        response.setLeadId(convertedLead.getLeadId());
        response.setLeadName(convertedLead.getName());
        response.setSignupAmount(convertedLead.getSignupAmount());
        response.setPaymentDate(convertedLead.getPaymentDate());
        response.setPaymentMode(convertedLead.getPaymentMode());
        response.setPanNumber(convertedLead.getPanNumber());
        response.setDiscount(convertedLead.getDiscount());
        response.setGst(convertedLead.getGst());
        response.setConversionNoteId(findConversionNoteId(convertedLead));
        response.setConversionTimestamp(LocalDateTime.now().toString());
        response.setConvertedBy(user);
        return response;
    }

//    public static class KanbanLeadDTO {
//        private String leadId;
//        private String companyId;
//        private String name;
//        private String salesRep;
//        private String designer;
//        private String priority;
//        private String dateOfCreation;
//        private String budget;
//        private Boolean isFreeze;
//        private String address;
//        private String contactNumber;
//        private String email;
//        private String paymentDate;
//        private String dateOfLost;
//        private String dateOfJunk;
//        private float finalQuotation;
//        private float signupAmount;
//        // getters and setters
//        public String getLeadId() { return leadId; }
//        public void setLeadId(String leadId) { this.leadId = leadId; }
//        public String getCompanyId() { return companyId; }
//        public void setCompanyId(String companyId) { this.companyId = companyId; }
//        public String getName() { return name; }
//        public void setName(String name) { this.name = name; }
//        public String getEmail() { return email; }
//        public void setEmail(String email) { this.email = email; }
//        public String getContactNumber() { return contactNumber; }
//        public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
//        public String getSalesRep() { return salesRep; }
//        public void setSalesRep(String salesRep) { this.salesRep = salesRep; }
//        public String getDesigner() { return designer; }
//        public void setDesigner(String designer) { this.designer = designer; }
//        public String getPriority() { return priority; }
//        public void setPriority(String priority) { this.priority = priority; }
//        public String getDateOfCreation() { return dateOfCreation; }
//        public void setDateOfCreation(String dateOfCreation) { this.dateOfCreation = dateOfCreation; }
//        public String getBudget() { return budget; }
//        public void setBudget(String budget) { this.budget = budget; }
//        public Boolean getIsFreeze() { return isFreeze; }
//        public void setIsFreeze(Boolean isFreeze) { this.isFreeze = isFreeze; }
//        public String getAddress() { return address; }
//        public void setAddress(String address) { this.address = address; }
//        public String getPaymentDate(){return paymentDate;}
//        public void setPaymentDate(String paymentDate) { this.paymentDate = paymentDate; }
//        public String getDateOfLost() { return dateOfLost; }
//        public void setDateOfLost(String dateOfLost) { this.dateOfLost = dateOfLost; }
//        public String getDateOfJunk() { return dateOfJunk; }
//        public void setDateOfJunk(String dateOfJunk) { this.dateOfJunk = dateOfJunk; }
//        public float getFinalQuotation() { return finalQuotation; }
//        public void setFinalQuotation(float  finalQuotation) { this.finalQuotation = finalQuotation; }
//        public float getSignupAmount() { return signupAmount; }
//        public void setSignupAmount(float  signupAmount) { this.signupAmount = signupAmount; }
//    }
//
//    public static class KanbanStageGroupDTO {
//        private String stageId;
//        private FormType formType;
//        private int orderIndex;
//        private List<KanbanLeadDTO> leads;
//        public KanbanStageGroupDTO(String stageId,FormType formType,int orderIndex, List<KanbanLeadDTO> leads) {
//            this.stageId = stageId;
//            this.formType = formType;
//            this.orderIndex = orderIndex;
//            this.leads = leads;
//        }
//        public String getStageId() { return stageId; }
//        public void setStageId(String stageId) { this.stageId = stageId; }
//        public FormType getFormType() { return formType; }
//        public void setFormType(FormType formType) { this.formType = formType; }
//        public int getOrderIndex() { return orderIndex; }
//        public void setOrderIndex(int orderIndex) { this.orderIndex = orderIndex; }
//        public List<KanbanLeadDTO> getLeads() { return leads; }
//        public void setLeads(List<KanbanLeadDTO> leads) { this.leads = leads; }
//    }
//

//    public List<KanbanStageGroupDTO> getKanbanLeadsForBoard(String companyId, String assignedSalesRep) {
//    return getKanbanLeadsForBoard(companyId, assignedSalesRep, null, null, null);
//    }
//
//    public List<KanbanStageGroupDTO> getKanbanLeadsForBoard(
//            String companyId,
//            String assignedSalesRep,
//            List<FormType> requestedFormTypes,
//            LocalDate startDate,
//            LocalDate endDate
//    ) {
//        System.out.println("=== Kanban Leads Request ===");
//        System.out.println("companyId: " + companyId);
//        System.out.println("assignedSalesRep: " + assignedSalesRep);
//        System.out.println("formTypes: " + requestedFormTypes);
//        System.out.println("startDate: " + startDate + ", endDate: " + endDate);
//
//        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
//            throw new IllegalArgumentException("startDate must be <= endDate");
//        }
//        boolean hasDateFilter = (startDate != null || endDate != null);
//
//        // 1) Fetch leads
//        List<KanbanLeadProjection> projections =
//                (assignedSalesRep != null && !assignedSalesRep.trim().isEmpty())
//                        ? leadRepository.findByCompanyIdAndSalesRep(companyId, assignedSalesRep, KanbanLeadProjection.class)
//                        : leadRepository.findByCompanyId(companyId, KanbanLeadProjection.class);
//        if (projections == null) projections = Collections.emptyList();
//        System.out.println("Projections found: " + projections.size());
//
//        // 2) Collect stageIds
//        Set<String> stageIds = projections.stream()
//                .map(KanbanLeadProjection::getStageId)
//                .filter(Objects::nonNull)
//                .collect(Collectors.toSet());
//
//        // 3) Fetch stages
//        List<PipelineStage> stages = stageIds.isEmpty()
//                ? Collections.emptyList()
//                : Optional.ofNullable(pipelineStageRepository.findByStageIdIn(new ArrayList<>(stageIds)))
//                .orElse(Collections.emptyList());
//        System.out.println("Stages found: " + stages.size());
//
//        // 4) Build lookups
//        Map<String, FormType> stageToFormType = stages.stream()
//                .filter(s -> s.getStageId() != null)
//                .collect(Collectors.toMap(PipelineStage::getStageId, PipelineStage::getFormType, (a, b) -> a));
//
//        Map<String, Integer> stageToOrderIndex = stages.stream()
//                .filter(s -> s.getStageId() != null)
//                .collect(Collectors.toMap(PipelineStage::getStageId,
//                        s -> Optional.ofNullable(s.getOrderIndex()).orElse(0), (a, b) -> a));
//
//        Map<String, String> leadToStage = projections.stream()
//                .collect(Collectors.toMap(KanbanLeadProjection::getLeadId, KanbanLeadProjection::getStageId, (a, b) -> a));
//
//        // 5) Map projections -> DTOs
//        List<KanbanLeadDTO> dtos = projections.stream().map(p -> {
//            KanbanLeadDTO dto = new KanbanLeadDTO();
//            dto.setLeadId(p.getLeadId());
//            dto.setCompanyId(p.getCompanyId());
//            dto.setName(p.getName());
//            dto.setEmail(p.getEmail());
//            dto.setContactNumber(p.getContactNumber());
//            dto.setSalesRep(p.getSalesRep());
//            dto.setDesigner(p.getDesigner());
//            dto.setPriority(p.getPriority());
//            dto.setDateOfCreation(p.getDateOfCreation());
//            dto.setBudget(p.getBudget());
//            dto.setAddress(p.getAddress());
//            dto.setPaymentDate(p.getPaymentDate());
//            dto.setDateOfLost(p.getDateOfLost());
//            dto.setDateOfJunk(p.getDateOfJunk());
//            dto.setSignupAmount(p.getSignupAmount());
//            dto.setFinalQuotation(p.getFinalQuotation());
//            if (p.getFinalQuotation() == 0.0f) {
//                dto.setIsFreeze(null);
//            } else if (p.getFinalQuotation() > 0 && p.getFreezingAmount() ==  0.0f) {
//                dto.setIsFreeze(false);
//            } else if (p.getFreezingAmount() != 0.0f && p.getFreezingAmount() > 0 && p.getFinalQuotation() > 0) {
//                dto.setIsFreeze(true);
//            } else {
//                dto.setIsFreeze(false);
//            }
//            // Get pending activities for this lead
//            LeadModel fullLead = leadRepository.findByLeadId(p.getLeadId()).orElse(null);
//            if (fullLead != null && fullLead.getActivities() != null) {
//                List<PendingActivityDTO> pendingActivities = fullLead.getActivities().stream()
//                        .filter(activity -> activity.getStatus() == null)
//                        .map(activity -> {
//                            PendingActivityDTO activityDTO = new PendingActivityDTO();
//                            activityDTO.setId(activity.getId());
//                            activityDTO.setTitle(activity.getTitle());
//                            activityDTO.setDueDate(activity.getDueDate());
//                            activityDTO.setType(activity.getType());
//                            return activityDTO;
//                        })
//                        .collect(Collectors.toList());
//
//                dto.setPendingActivities(pendingActivities);
//            }
//            return dto;
//        }).toList();
//
//        // 6) Filter by requested form types (if any)
//        Set<FormType> filterSet = (requestedFormTypes == null || requestedFormTypes.isEmpty())
//                ? null
//                : EnumSet.copyOf(requestedFormTypes);
//
//        // 7) Apply date-range filter for CONVERTED/LOST/JUNK (inclusive)
//        List<KanbanLeadDTO> filteredDtos = dtos.stream()
//                .filter(dto -> {
//                    // FormType filter (optional)
//                    if (filterSet == null) return true;
//                    String stageId = leadToStage.get(dto.getLeadId());
//                    if (stageId == null) return false;
//                    FormType ft = stageToFormType.get(stageId);
//                    return ft != null && filterSet.contains(ft);
//                })
//                .filter(dto -> {
//                    if (!hasDateFilter) return true;
//                    String stageId = leadToStage.get(dto.getLeadId());
//                    if (stageId == null) return false; // cannot evaluate
//                    FormType ft = stageToFormType.get(stageId);
//                    if (ft == null) return false;
//
//                    // Apply date filter only for these three; keep others unfiltered by date
//                    if (ft == FormType.CONVERTED) {
//                        LocalDate d = parseToLocalDate(dto.getPaymentDate());
//                        return inRange(d, startDate, endDate);
//                    } else if (ft == FormType.LOST) {
//                        LocalDate d = parseToLocalDate(dto.getDateOfLost());
//                        return inRange(d, startDate, endDate);
//                    } else if (ft == FormType.JUNK) {
//                        LocalDate d = parseToLocalDate(dto.getDateOfJunk());
//                        return inRange(d, startDate, endDate);
//                    } else {
//                        return true; // unchanged for other form types
//                    }
//                })
//                .toList();
//
//        // 8) Group by stageId
//        Map<String, List<KanbanLeadDTO>> grouped = new LinkedHashMap<>();
//        for (KanbanLeadDTO dto : filteredDtos) {
//            String stageId = leadToStage.get(dto.getLeadId());
//            if (stageId == null) stageId = "UNKNOWN_STAGE";
//            grouped.computeIfAbsent(stageId, k -> new ArrayList<>()).add(dto);
//        }
//
//        // 9) Build response
//        return grouped.entrySet().stream()
//                .map(e -> new KanbanStageGroupDTO(
//                        e.getKey(),
//                        stageToFormType.getOrDefault(e.getKey(), FormType.CUSTOM),
//                        stageToOrderIndex.getOrDefault(e.getKey(), -1),
//                        e.getValue()
//                ))
//                .sorted(Comparator.comparingInt(KanbanStageGroupDTO::getOrderIndex))
//                .toList();
//    }
//
//    private boolean inRange(LocalDate date, LocalDate start, LocalDate end) {
//        if (date == null) return false;
//        if (start != null && date.isBefore(start)) return false;
//        if (end != null && date.isAfter(end)) return false;
//        return true; // inclusive
//    }
//
//    // Tries multiple formats since your DTO stores dates as String
//    private LocalDate parseToLocalDate(String s) {
//        if (s == null || s.isBlank()) return null;
//        try {
//            return LocalDate.parse(s); // e.g., 2024-07-05
//        } catch (DateTimeParseException e1) {
//            try {
//                return OffsetDateTime.parse(s).toLocalDate(); // e.g., 2024-07-05T00:00:00Z
//            } catch (DateTimeParseException e2) {
//                try {
//                    return LocalDateTime.parse(s).toLocalDate(); // e.g., 2024-07-05T10:12:33
//                } catch (DateTimeParseException e3) {
//                    return null;
//                }
//            }
//        }
//    }
public List<KanbanStageGroupDTO> getKanbanLeadsForBoard(String companyId, String assignedSalesRep) {
    return getKanbanLeadsForBoard(companyId, assignedSalesRep, null, null, null);
}

    public List<KanbanStageGroupDTO> getKanbanLeadsForBoard(
            String companyId,
            String assignedSalesRep,
            List<FormType> requestedFormTypes,
            LocalDate startDate,
            LocalDate endDate
    ) {
        log.info("Kanban Leads Request - companyId: {}, salesRep: {}, formTypes: {}, dateRange: {} to {}",
                companyId, assignedSalesRep, requestedFormTypes, startDate, endDate);

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("startDate must be <= endDate");
        }
        boolean hasDateFilter = (startDate != null || endDate != null);

        // 1) Fetch leads
        List<KanbanLeadProjection> projections =
                (assignedSalesRep != null && !assignedSalesRep.trim().isEmpty())
                        ? leadRepository.findByCompanyIdAndSalesRep(companyId, assignedSalesRep, KanbanLeadProjection.class)
                        : leadRepository.findByCompanyId(companyId, KanbanLeadProjection.class);
        if (projections == null) projections = Collections.emptyList();
        log.debug("Projections found: {}", projections.size());
        // Collect all employee IDs for batch fetching
        Set<String> employeeIds = new HashSet<>();
        for (KanbanLeadProjection projection : projections) {
            if (projection.getSalesRep() != null && !projection.getSalesRep().isBlank()) {
                employeeIds.add(projection.getSalesRep());
            }
            if (projection.getDesigner() != null && !projection.getDesigner().isBlank()) {
                employeeIds.add(projection.getDesigner());
            }
        }

// Batch fetch all employee names in a single query
        Map<String, String> employeeIdToName = new HashMap<>();
        if (!employeeIds.isEmpty()) {
            try {
                List<EmployeeModel> employees = employeeRepository.findAllByEmployeeIdIn(employeeIds);
                log.debug("Fetched {} employees for name mapping", employees.size());

                for (EmployeeModel employee : employees) {
                    String employeeName = employee.getName();
                    employeeIdToName.put(
                            employee.getEmployeeId(),
                            employeeName // Or construct name from firstName + lastName
                    );
                }
            } catch (Exception e) {
                log.error("Error fetching employee names", e);
            }
        }

        // Collect all lead IDs for batch fetching
        List<String> leadIds = projections.stream()
                .map(KanbanLeadProjection::getLeadId)
                .collect(Collectors.toList());

        // Batch fetch all leads with activities in a single query
        Map<String, List<PendingActivityDTO>> leadToPendingActivities = new HashMap<>();
        if (!leadIds.isEmpty()) {
            try {
                List<LeadModel> fullLeads = leadRepository.findAllByLeadIdIn(new HashSet<>(leadIds));
                log.debug("Fetched {} full leads for activities", fullLeads.size());

                for (LeadModel lead : fullLeads) {
                    if (lead.getActivities() != null) {
                        List<PendingActivityDTO> pendingActivities = lead.getActivities().stream()
                                .filter(activity -> activity.getStatus() == null)
                                .map(activity -> {
                                    PendingActivityDTO activityDTO = new PendingActivityDTO();
                                    activityDTO.setId(activity.getId());
                                    activityDTO.setTitle(activity.getTitle());
                                    activityDTO.setDueDate(activity.getDueDate());
                                    activityDTO.setType(activity.getType());
                                    return activityDTO;
                                })
                                .collect(Collectors.toList());

                        if (!pendingActivities.isEmpty()) {
                            leadToPendingActivities.put(lead.getLeadId(), pendingActivities);
                        }
                    }
                }
            } catch (Exception e) {
                log.error("Error fetching full leads for pending activities", e);
                // Continue with empty pending activities
            }
        }

        // 2) Collect stageIds
        Set<String> stageIds = projections.stream()
                .map(KanbanLeadProjection::getStageId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // 3) Fetch stages
        List<PipelineStage> stages = stageIds.isEmpty()
                ? Collections.emptyList()
                : Optional.ofNullable(pipelineStageRepository.findByStageIdIn(new ArrayList<>(stageIds)))
                .orElse(Collections.emptyList());
        log.debug("Stages found: {}", stages.size());

        // 4) Build lookups
        Map<String, FormType> stageToFormType = stages.stream()
                .filter(s -> s.getStageId() != null)
                .collect(Collectors.toMap(PipelineStage::getStageId, PipelineStage::getFormType, (a, b) -> a));

        Map<String, Integer> stageToOrderIndex = stages.stream()
                .filter(s -> s.getStageId() != null)
                .collect(Collectors.toMap(PipelineStage::getStageId,
                        s -> Optional.ofNullable(s.getOrderIndex()).orElse(0), (a, b) -> a));

        Map<String, String> leadToStage = projections.stream()
                .collect(Collectors.toMap(KanbanLeadProjection::getLeadId, KanbanLeadProjection::getStageId, (a, b) -> a));

        // 5) Map projections -> DTOs
        List<KanbanLeadDTO> dtos = projections.stream().map(p -> {
            KanbanLeadDTO dto = new KanbanLeadDTO();
            dto.setLeadId(p.getLeadId());
            dto.setCompanyId(p.getCompanyId());
            dto.setProjectId(p.getProjectId());
            dto.setName(p.getName());
            dto.setEmail(p.getEmail());
            dto.setContactNumber(p.getContactNumber());
            dto.setSalesRep(p.getSalesRep());
            dto.setDesigner(p.getDesigner());
            dto.setSalesRepName(employeeIdToName.getOrDefault(p.getSalesRep(), ""));
            dto.setDesignerName(employeeIdToName.getOrDefault(p.getDesigner(), ""));
            dto.setPriority(p.getPriority());
            dto.setDateOfCreation(p.getDateOfCreation());
            dto.setBudget(p.getBudget());
            dto.setAddress(p.getAddress());
            dto.setPaymentDate(p.getPaymentDate());
            dto.setPropertyType(p.getPropertyType());
            dto.setDateOfLost(p.getDateOfLost());
            dto.setDateOfJunk(p.getDateOfJunk());
            dto.setSignupAmount(p.getSignupAmount());
            dto.setFinalQuotation(p.getFinalQuotation());

            // Set freeze status
            if (p.getFinalQuotation() == 0.0f) {
                dto.setIsFreeze(null);
            } else if (p.getFinalQuotation() > 0 && p.getFreezingAmount() == 0.0f) {
                dto.setIsFreeze(false);
            } else if (p.getFreezingAmount() != 0.0f && p.getFreezingAmount() > 0 && p.getFinalQuotation() > 0) {
                dto.setIsFreeze(true);
            } else {
                dto.setIsFreeze(false);
            }

            // Get pending activities from the pre-loaded map
            dto.setPendingActivities(leadToPendingActivities.getOrDefault(p.getLeadId(), Collections.emptyList()));

            return dto;
        }).toList();

        // 6) Filter by requested form types (if any)
        Set<FormType> filterSet = (requestedFormTypes == null || requestedFormTypes.isEmpty())
                ? null
                : EnumSet.copyOf(requestedFormTypes);

        // 7) Apply date-range filter for CONVERTED/LOST/JUNK (inclusive)
        List<KanbanLeadDTO> filteredDtos = dtos.stream()
                .filter(dto -> {
                    // FormType filter (optional)
                    if (filterSet == null) return true;
                    String stageId = leadToStage.get(dto.getLeadId());
                    if (stageId == null) return false;
                    FormType ft = stageToFormType.get(stageId);
                    return ft != null && filterSet.contains(ft);
                })
                .filter(dto -> {
                    if (!hasDateFilter) return true;
                    String stageId = leadToStage.get(dto.getLeadId());
                    if (stageId == null) return false; // cannot evaluate
                    FormType ft = stageToFormType.get(stageId);
                    if (ft == null) return false;

                    // Apply date filter only for these three; keep others unfiltered by date
                    if (ft == FormType.CONVERTED) {
                        LocalDate d = parseToLocalDate(dto.getPaymentDate());
                        return inRange(d, startDate, endDate);
                    } else if (ft == FormType.LOST) {
                        LocalDate d = parseToLocalDate(dto.getDateOfLost());
                        return inRange(d, startDate, endDate);
                    } else if (ft == FormType.JUNK) {
                        LocalDate d = parseToLocalDate(dto.getDateOfJunk());
                        return inRange(d, startDate, endDate);
                    } else {
                        return true; // unchanged for other form types
                    }
                })
                .toList();

        // 8) Group by stageId
        Map<String, List<KanbanLeadDTO>> grouped = new LinkedHashMap<>();
        for (KanbanLeadDTO dto : filteredDtos) {
            String stageId = leadToStage.get(dto.getLeadId());
            if (stageId == null) stageId = "UNKNOWN_STAGE";
            grouped.computeIfAbsent(stageId, k -> new ArrayList<>()).add(dto);
        }

        // 9) Build response
        return grouped.entrySet().stream()
                .map(e -> new KanbanStageGroupDTO(
                        e.getKey(),
                        stageToFormType.getOrDefault(e.getKey(), FormType.CUSTOM),
                        stageToOrderIndex.getOrDefault(e.getKey(), -1),
                        e.getValue()
                ))
                .sorted(Comparator.comparingInt(KanbanStageGroupDTO::getOrderIndex))
                .toList();
    }
    private boolean inRange(LocalDate date, LocalDate start, LocalDate end) {
        if (date == null) return false;
        if (start != null && date.isBefore(start)) return false;
        if (end != null && date.isAfter(end)) return false;
        return true; // inclusive
    }

    private LocalDate parseToLocalDate(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s); // e.g., 2024-07-05
        } catch (DateTimeParseException e1) {
            try {
                return OffsetDateTime.parse(s).toLocalDate(); // e.g., 2024-07-05T00:00:00Z
            } catch (DateTimeParseException e2) {
                try {
                    return LocalDateTime.parse(s).toLocalDate(); // e.g., 2024-07-05T10:12:33
                } catch (DateTimeParseException e3) {
                    return null;
                }
            }
        }
    }
    public List<LeadProjectCustomerResponseDTO> getAllProjectCustomerInfo(String companyId) {
        List<LeadModel> leads = leadRepository.findAllByCompanyId(companyId);

        return leads.stream()
                .filter(lead -> lead.getCustomerId() != null) // skip bad data
                .map(lead -> new LeadProjectCustomerResponseDTO(
                        lead.getLeadId(),
                        lead.getProjectId(),
                        lead.getCustomerId(),
                        lead.getName(),
                        lead.getAddress(),
                        lead.getGst(),
                        lead.getEmail()
                ))
                .collect(Collectors.toList());
    }
}
