package com.medhir.rest.controller.assets;

import com.medhir.rest.model.assets.CustomForm;
import com.medhir.rest.model.assets.CustomForm.CustomFormData;
import com.medhir.rest.dto.assets.CustomFormDTO;
import com.medhir.rest.dto.assets.CustomFormFieldDTO;
import com.medhir.rest.dto.assets.CustomFormCreateRequest;
import com.medhir.rest.service.assets.CustomFormService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/asset-settings/custom-forms")
public class CustomFormController {
    
    @Autowired
    private CustomFormService customFormService;
    
    // Form Management Endpoints
    
    @GetMapping
    public ResponseEntity<List<CustomForm>> getCustomForms(
            @RequestParam String companyId,
            @RequestParam(required = false) String categoryId) {
        List<CustomForm> forms = customFormService.getCustomFormsByCompany(companyId, categoryId);
        return ResponseEntity.ok(forms);
    }
    
    @GetMapping("/{formId}")
    public ResponseEntity<CustomForm> getCustomFormById(@PathVariable String formId) {
        CustomForm form = customFormService.getCustomFormById(formId);
        return ResponseEntity.ok(form);
    }
    
    @PostMapping
    public ResponseEntity<Map<String, Object>> createCustomForm(@RequestBody CustomFormCreateRequest request) {
        try {
            // Convert the request to CustomFormDTO
            CustomFormDTO formDTO = request.toCustomFormDTO();
            CustomForm createdForm = customFormService.createCustomForm(formDTO);
            return ResponseEntity.ok(Map.of(
                "message", "Custom form created successfully",
                "formId", createdForm.getId(),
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
                "formId", createdForm.getId(),
                "form", createdForm
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    @PutMapping("/{formId}")
    public ResponseEntity<Map<String, Object>> updateCustomForm(
            @PathVariable String formId, 
            @RequestBody CustomFormCreateRequest request) {
        try {
            // Convert the request to CustomFormDTO
            CustomFormDTO formDTO = request.toCustomFormDTO();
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
    
    @DeleteMapping("/{formId}")
    public ResponseEntity<Map<String, String>> deleteCustomForm(@PathVariable String formId) {
        try {
            customFormService.deleteCustomForm(formId);
            return ResponseEntity.ok(Map.of("message", "Custom form deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    // Enhanced Field Management Endpoints
    
    @GetMapping("/{formId}/fields")
    public ResponseEntity<List<CustomFormFieldDTO>> getFormFields(@PathVariable String formId) {
        try {
            List<CustomFormFieldDTO> fields = customFormService.getFormFields(formId);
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
            String subCategoryId = request.get("subCategoryId");
            CustomForm assignedForm = customFormService.assignFormToSubCategory(formId, subCategoryId);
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
    public ResponseEntity<Map<String, Object>> toggleFormStatus(@PathVariable String formId) {
        try {
            CustomForm updatedForm = customFormService.toggleFormStatus(formId);
            return ResponseEntity.ok(Map.of(
                "message", "Form status updated successfully",
                "enabled", updatedForm.isActive(),
                "form", updatedForm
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
} 