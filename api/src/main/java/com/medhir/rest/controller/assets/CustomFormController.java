package com.medhir.rest.controller.assets;

import com.medhir.rest.model.assets.CustomForm;
import com.medhir.rest.model.assets.CustomForm.CustomFormData;
import com.medhir.rest.dto.assets.CustomFormDTO;
import com.medhir.rest.dto.assets.CustomFormFieldDTO;
import com.medhir.rest.dto.assets.CustomFormCreateRequest;
import com.medhir.rest.dto.assets.CustomFormResponseDTO;
import com.medhir.rest.service.assets.CustomFormService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import java.util.HashMap;

@RestController
@RequestMapping("/api/asset-settings/custom-forms")
public class CustomFormController {
    
    @Autowired
    private CustomFormService customFormService;
    
    // Form Management Endpoints
    
    /**
     * Get custom forms for the authenticated user's company
     * @param categoryId Optional category ID filter
     * @return List of custom forms for the user's company only
     */
    @GetMapping
    public ResponseEntity<List<CustomForm>> getCustomForms(
            @RequestParam(required = false) String categoryId) {
        String companyId = extractCompanyIdFromJWT();
        List<CustomForm> forms = customFormService.getCustomFormsByCompany(companyId, categoryId);
        return ResponseEntity.ok(forms);
    }
    
    /**
     * Get custom form by ID for the authenticated user's company
     * @param formId Form ID
     * @return Custom form only if it belongs to the user's company
     */
    @GetMapping("/{formId}")
    public ResponseEntity<CustomForm> getCustomFormById(@PathVariable String formId) {
        String companyId = extractCompanyIdFromJWT();
        CustomForm form = customFormService.getCustomFormByIdForCompany(companyId, formId);
        return ResponseEntity.ok(form);
    }
    
    /**
     * Create custom form for the authenticated user's company
     * @param request Custom form creation request
     * @return Created custom form
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createCustomForm(@Valid @RequestBody CustomFormCreateRequest request, BindingResult bindingResult) {
        try {
            // Check for validation errors
            if (bindingResult.hasErrors()) {
                Map<String, String> errors = new HashMap<>();
                for (FieldError error : bindingResult.getFieldErrors()) {
                    errors.put(error.getField(), error.getDefaultMessage());
                }
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Validation failed",
                    "details", errors
                ));
            }
            
            String companyId = extractCompanyIdFromJWT();
            
            // Convert the request to CustomFormDTO
            CustomFormDTO formDTO = request.toCustomFormDTO();
            formDTO.setCompanyId(companyId); // Ensure companyId is set from JWT
            
            CustomForm createdForm = customFormService.createCustomForm(formDTO);
            return ResponseEntity.ok(Map.of(
                "message", "Custom form created successfully",
                "formId", createdForm.getFormId(), // Use custom formId, not MongoDB _id
                "id", createdForm.getId(), // MongoDB _id for reference
                "form", createdForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // Legacy endpoint for direct DTO format
    @PostMapping("/dto")
    public ResponseEntity<Map<String, Object>> createCustomFormFromDTO(@RequestBody CustomFormDTO formDTO) {
        try {
            CustomForm createdForm = customFormService.createCustomForm(formDTO);
            return ResponseEntity.ok(Map.of(
                "message", "Custom form created successfully",
                "formId", createdForm.getFormId(), // Use custom formId, not MongoDB _id
                "id", createdForm.getId(), // MongoDB _id for reference
                "form", createdForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Update custom form for the authenticated user's company
     * @param formId Form ID
     * @param request Custom form update request
     * @return Updated custom form
     */
    @PutMapping("/{formId}")
    public ResponseEntity<Map<String, Object>> updateCustomForm(
            @PathVariable String formId, 
            @Valid @RequestBody CustomFormCreateRequest request, 
            BindingResult bindingResult) {
        try {
            // Check for validation errors
            if (bindingResult.hasErrors()) {
                Map<String, String> errors = new HashMap<>();
                for (FieldError error : bindingResult.getFieldErrors()) {
                    errors.put(error.getField(), error.getDefaultMessage());
                }
                return ResponseEntity.badRequest().body(Map.of(
                    "error", "Validation failed",
                    "details", errors
                ));
            }
            
            String companyId = extractCompanyIdFromJWT();
            CustomForm updatedForm = customFormService.updateCustomFormForCompany(companyId, formId, request.toCustomFormDTO());
            
            // Convert to response DTO to exclude unused fields
            CustomFormResponseDTO responseForm = customFormService.getCustomFormMapper().toResponseDTO(updatedForm);
            
            return ResponseEntity.ok(Map.of(
                "message", "Custom form updated successfully",
                "formId", updatedForm.getId(),
                "form", responseForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // Legacy endpoint for direct DTO format update
    @PutMapping("/{formId}/dto")
    public ResponseEntity<Map<String, Object>> updateCustomFormFromDTO(
            @PathVariable String formId,
            @RequestBody CustomFormDTO formDTO) {
        try {
            CustomForm updatedForm = customFormService.updateCustomForm(formId, formDTO);
            return ResponseEntity.ok(Map.of(
                "message", "Custom form updated successfully",
                "formId", updatedForm.getId(),
                "form", updatedForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Delete custom form for the authenticated user's company
     * @param formId Form ID
     * @return Success message
     */
    @DeleteMapping("/{formId}")
    public ResponseEntity<Map<String, String>> deleteCustomForm(@PathVariable String formId) {
        try {
            String companyId = extractCompanyIdFromJWT();
            customFormService.deleteCustomFormForCompany(companyId, formId);
            return ResponseEntity.ok(Map.of("message", "Custom form deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // Enhanced Field Management Endpoints
    
    /**
     * Get form fields for the authenticated user's company
     * @param formId Form ID
     * @return Form fields only if form belongs to user's company
     */
    @GetMapping("/{formId}/fields")
    public ResponseEntity<List<CustomFormFieldDTO>> getFormFields(@PathVariable String formId) {
        try {
            String companyId = extractCompanyIdFromJWT();
            List<CustomFormFieldDTO> fields = customFormService.getFormFieldsForCompany(companyId, formId);
            return ResponseEntity.ok(fields);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }
    
    @PostMapping("/{formId}/fields")
    public ResponseEntity<Map<String, Object>> addFieldToForm(
            @PathVariable String formId,
            @RequestBody CustomFormFieldDTO fieldDTO) {
        try {
            CustomFormFieldDTO addedField = customFormService.addFieldToForm(formId, fieldDTO);
            return ResponseEntity.ok(Map.of(
                "message", "Field added to form successfully",
                "fieldId", addedField.getId(),
                "field", addedField
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PutMapping("/{formId}/fields/{fieldId}")
    public ResponseEntity<Map<String, Object>> updateField(
            @PathVariable String formId,
            @PathVariable String fieldId,
            @RequestBody CustomFormFieldDTO fieldDTO) {
        try {
            CustomFormFieldDTO updatedField = customFormService.updateField(formId, fieldId, fieldDTO);
            return ResponseEntity.ok(Map.of(
                "message", "Field updated successfully",
                "fieldId", updatedField.getId(),
                "field", updatedField
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @DeleteMapping("/{formId}/fields/{fieldId}")
    public ResponseEntity<Map<String, String>> deleteField(
            @PathVariable String formId,
            @PathVariable String fieldId) {
        try {
            customFormService.deleteField(formId, fieldId);
            return ResponseEntity.ok(Map.of("message", "Field deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // Batch Field Operations
    @PostMapping("/{formId}/fields/batch")
    public ResponseEntity<Map<String, Object>> addFieldsBatch(
            @PathVariable String formId,
            @RequestBody List<CustomFormFieldDTO> fieldDTOs) {
        try {
            List<CustomFormFieldDTO> addedFields = customFormService.addFieldsBatch(formId, fieldDTOs);
            return ResponseEntity.ok(Map.of(
                "message", "Fields added to form successfully",
                "fields", addedFields
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PutMapping("/{formId}/fields/batch")
    public ResponseEntity<Map<String, String>> updateFieldsBatch(
            @PathVariable String formId,
            @RequestBody List<CustomFormFieldDTO> fieldDTOs) {
        try {
            customFormService.updateFieldsBatch(formId, fieldDTOs);
            return ResponseEntity.ok(Map.of("message", "Fields updated successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // Enhanced Category Assignment Endpoints
    
    @PutMapping("/{formId}/assign")
    public ResponseEntity<Map<String, Object>> assignFormToCategory(
            @PathVariable String formId,
            @RequestBody Map<String, String> request) {
        try {
            String categoryId = request.get("categoryId");
            CustomForm assignedForm = customFormService.assignFormToCategory(formId, categoryId);
            return ResponseEntity.ok(Map.of(
                "message", "Form assigned to category successfully",
                "formId", assignedForm.getId(),
                "categoryId", categoryId,
                "form", assignedForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{formId}/assign-subcategory")
    public ResponseEntity<Map<String, Object>> assignFormToSubCategory(
            @PathVariable String formId,
            @RequestBody Map<String, String> request) {
        try {
            String companyId = extractCompanyIdFromJWT();
            String subCategoryId = request.get("subCategoryId");
            CustomForm assignedForm = customFormService.assignFormToSubCategory(formId, subCategoryId, companyId);
            return ResponseEntity.ok(Map.of(
                "message", "Form assigned to sub-category successfully",
                "formId", assignedForm.getId(),
                "subCategoryId", subCategoryId,
                "form", assignedForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @DeleteMapping("/{formId}/assign")
    public ResponseEntity<Map<String, String>> unassignFormFromCategory(@PathVariable String formId) {
        try {
            customFormService.unassignFormFromCategory(formId);
            return ResponseEntity.ok(Map.of("message", "Form unassigned from category successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<CustomForm>> getFormsByCategory(@PathVariable String categoryId) {
        try {
            List<CustomForm> forms = customFormService.getFormsByCategory(categoryId);
            return ResponseEntity.ok(forms);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }
    
    // Form Builder Specific Endpoints
    
    @GetMapping("/{formId}/preview")
    public ResponseEntity<Map<String, Object>> previewForm(@PathVariable String formId) {
        try {
            Map<String, Object> preview = customFormService.previewForm(formId);
            return ResponseEntity.ok(preview);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PostMapping("/{formId}/duplicate")
    public ResponseEntity<Map<String, Object>> duplicateForm(@PathVariable String formId) {
        try {
            CustomForm duplicatedForm = customFormService.duplicateForm(formId);
            return ResponseEntity.ok(Map.of(
                "message", "Form duplicated successfully",
                "newFormId", duplicatedForm.getId(),
                "form", duplicatedForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PatchMapping("/{formId}/toggle-status")
    public ResponseEntity<Map<String, Object>> toggleFormStatus(
            @PathVariable String formId,
            @RequestBody Map<String, Object> request) {
        try {
            String companyId = extractCompanyIdFromJWT();
            
            // Extract the enabled status from request body
            Boolean enabled = null;
            if (request.containsKey("enabled")) {
                Object enabledObj = request.get("enabled");
                if (enabledObj instanceof Boolean) {
                    enabled = (Boolean) enabledObj;
                } else if (enabledObj instanceof String) {
                    enabled = Boolean.parseBoolean((String) enabledObj);
                }
            }
            
            if (enabled == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "enabled field is required and must be a boolean"));
            }
            
            CustomForm updatedForm = customFormService.updateFormStatus(formId, enabled, companyId);
            return ResponseEntity.ok(Map.of(
                "message", "Form status updated successfully",
                "enabled", updatedForm.isActive(),
                "form", updatedForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Set form status explicitly (alternative to toggle-status)
     * @param formId Form ID
     * @param request Request containing enabled status and companyId
     * @return Updated custom form
     */
    @PatchMapping("/{formId}/status")
    public ResponseEntity<Map<String, Object>> setFormStatus(
            @PathVariable String formId,
            @RequestBody Map<String, Object> request) {
        try {
            String companyId = extractCompanyIdFromJWT();
            
            // Extract the enabled status from request body
            Boolean enabled = null;
            if (request.containsKey("enabled")) {
                Object enabledObj = request.get("enabled");
                if (enabledObj instanceof Boolean) {
                    enabled = (Boolean) enabledObj;
                } else if (enabledObj instanceof String) {
                    enabled = Boolean.parseBoolean((String) enabledObj);
                }
            }
            
            if (enabled == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "enabled field is required and must be a boolean"));
            }
            
            CustomForm updatedForm = customFormService.updateFormStatus(formId, enabled, companyId);
            return ResponseEntity.ok(Map.of(
                "message", "Form status updated successfully",
                "enabled", updatedForm.isActive(),
                "form", updatedForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    /**
     * Alternative endpoint using native MongoDB update (bypasses entity mapping issues)
     * @param formId Form ID
     * @param request Request containing enabled status and companyId
     * @return Success message
     */
    @PatchMapping("/{formId}/status-native")
    public ResponseEntity<Map<String, Object>> setFormStatusNative(
            @PathVariable String formId,
            @RequestBody Map<String, Object> request) {
        try {
            String companyId = extractCompanyIdFromJWT();
            
            // Extract the enabled status from request body
            Boolean enabled = null;
            if (request.containsKey("enabled")) {
                Object enabledObj = request.get("enabled");
                if (enabledObj instanceof Boolean) {
                    enabled = (Boolean) enabledObj;
                } else if (enabledObj instanceof String) {
                    enabled = Boolean.parseBoolean((String) enabledObj);
                }
            }
            
            if (enabled == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "enabled field is required and must be a boolean"));
            }
            
            customFormService.updateFormStatusNative(formId, enabled, companyId);
            return ResponseEntity.ok(Map.of(
                "message", "Form status updated successfully using native update",
                "enabled", enabled
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // Form Data Endpoints
    
    @PostMapping("/{formId}/submit")
    public ResponseEntity<Map<String, Object>> submitFormData(
            @PathVariable String formId,
            @RequestParam String assetId,
            @RequestParam String createdBy,
            @RequestParam Map<String, Object> fieldData,
            @RequestParam(required = false) Map<String, MultipartFile> files) {
        try {
            CustomFormData submittedData = customFormService.submitFormData(formId, assetId, fieldData, files, createdBy);
            return ResponseEntity.ok(Map.of(
                "message", "Form data submitted successfully",
                "dataId", submittedData.getId(),
                "data", submittedData
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/{formId}/data/{assetId}")
    public ResponseEntity<CustomFormData> getFormDataForAsset(
            @PathVariable String formId,
            @PathVariable String assetId) {
        CustomFormData formData = customFormService.getFormDataForAsset(formId, assetId);
        if (formData == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(formData);
    }
    
    @GetMapping("/data/asset/{assetId}")
    public ResponseEntity<List<CustomFormData>> getAllFormDataForAsset(@PathVariable String assetId) {
        try {
            List<CustomFormData> allFormData = customFormService.getAllFormDataForAsset(assetId);
            return ResponseEntity.ok(allFormData);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }
    
    @DeleteMapping("/data/{dataId}")
    public ResponseEntity<Map<String, String>> deleteFormData(@PathVariable String dataId) {
        try {
            customFormService.deleteFormData(dataId);
            return ResponseEntity.ok(Map.of("message", "Form data deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Extract company ID from JWT token
     * @return Company ID from authentication
     */
    private String extractCompanyIdFromJWT() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                throw new RuntimeException("Authentication not found - user may not be logged in");
            }
            
            Object details = authentication.getDetails();
            if (!(details instanceof Map)) {
                throw new RuntimeException("Invalid authentication details format");
            }
            
            String companyId = (String) ((Map<?, ?>) details).get("companyId");
            if (companyId == null || companyId.trim().isEmpty()) {
                throw new RuntimeException("Company ID not found in authentication details");
            }
            
            return companyId;
        } catch (Exception e) {
            throw new RuntimeException("Error extracting company ID from JWT: " + e.getMessage());
        }
    }
} 