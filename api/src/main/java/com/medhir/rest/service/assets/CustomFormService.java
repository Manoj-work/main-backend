package com.medhir.rest.service.assets;

import com.medhir.rest.model.assets.CustomForm;
import com.medhir.rest.model.assets.CustomForm.CustomFormData;
import com.medhir.rest.model.assets.CustomForm.CustomFormField;
import com.medhir.rest.repository.assets.CustomFormRepository;
import com.medhir.rest.repository.assets.CustomFormDataRepository;
import com.medhir.rest.mapper.assets.CustomFormMapper;
import com.medhir.rest.mapper.assets.CustomFormDataMapper;
import com.medhir.rest.dto.assets.CustomFormDTO;
import com.medhir.rest.dto.assets.CustomFormFieldDTO;
import com.medhir.rest.dto.assets.CustomFormDataDTO;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import com.medhir.rest.utils.MinioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.util.HashMap;

@Service
public class CustomFormService {
    
    @Autowired
    private CustomFormRepository customFormRepository;
    
    @Autowired
    private CustomFormDataRepository customFormDataRepository;
    
    @Autowired
    private CustomFormMapper customFormMapper;
    
    @Autowired
    private CustomFormDataMapper customFormDataMapper;
    
    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;
    
    @Autowired
    private MinioService minioService;
    
    // Form Management Methods
    
    public List<CustomForm> getCustomFormsByCompany(String companyId, String categoryId) {
        if (categoryId != null && !categoryId.isEmpty()) {
            return customFormRepository.findByCompanyIdAndAssignedCategoryId(companyId, categoryId)
                .stream()
                .filter(form -> form.isActive() != null && form.isActive())
                .collect(Collectors.toList());
        }
        return customFormRepository.findByCompanyId(companyId)
            .stream()
            .filter(form -> form.isActive() != null && form.isActive())
            .collect(Collectors.toList());
    }
    
    public CustomForm getCustomFormById(String formId) {
        return customFormRepository.findByFormId(formId)
            .orElseThrow(() -> new RuntimeException("Custom form not found with id: " + formId));
    }
    
    public CustomForm createCustomForm(CustomFormDTO formDTO) {
        // Validate form name uniqueness within company
        Optional<CustomForm> existingForm = customFormRepository.findByCompanyIdAndName(
            formDTO.getCompanyId(), formDTO.getName());
        if (existingForm.isPresent()) {
            throw new RuntimeException("Form name must be unique within a company");
        }
        
        CustomForm form = customFormMapper.toEntity(formDTO);
        
        // Generate IDs consistently - use the same snowflake ID for both fields
        long snowflakeId = snowflakeIdGenerator.nextId();
        form.setId(String.valueOf(snowflakeId));
        form.setFormId("FORM-" + snowflakeId);
        
        form.setActive(true);
        form.setCreatedAt(LocalDateTime.now());
        form.setUpdatedAt(LocalDateTime.now());
        
        // Generate IDs for fields and set field order
        if (form.getFields() != null) {
            for (int i = 0; i < form.getFields().size(); i++) {
                CustomFormField field = form.getFields().get(i);
                // Always generate a new ID for fields during creation, regardless of DTO
                field.setId(String.valueOf(snowflakeIdGenerator.nextId()));
                field.setActive(true);
                
                // Set field order if not already set
                if (field.getFieldOrder() == 0) {
                    field.setFieldOrder(i + 1);
                }
            }
        }
        
        return customFormRepository.save(form);
    }
    
    public CustomForm updateCustomForm(String formId, CustomFormDTO formDTO) {
        CustomForm existingForm = getCustomFormById(formId);
        
        // Check if name is being changed and if it conflicts
        if (!existingForm.getName().equals(formDTO.getName())) {
            Optional<CustomForm> conflictingForm = customFormRepository.findByCompanyIdAndName(
                formDTO.getCompanyId(), formDTO.getName());
            if (conflictingForm.isPresent()) {
                throw new RuntimeException("Form name must be unique within a company");
            }
        }
        
        customFormMapper.updateEntityFromDTO(formDTO, existingForm);
        existingForm.setUpdatedAt(LocalDateTime.now());
        
        // Update field IDs and field order if they don't have one
        if (existingForm.getFields() != null) {
            for (int i = 0; i < existingForm.getFields().size(); i++) {
                CustomFormField field = existingForm.getFields().get(i);
                if (field.getId() == null || field.getId().isEmpty()) {
                    field.setId(String.valueOf(snowflakeIdGenerator.nextId()));
                }
                field.setActive(true);
                
                // Set field order if not already set
                if (field.getFieldOrder() == 0) {
                    field.setFieldOrder(i + 1);
                }
            }
        }
        
        return customFormRepository.save(existingForm);
    }
    
    public void deleteCustomForm(String formId) {
        CustomForm form = getCustomFormById(formId);
        
        // Delete associated form data
        customFormDataRepository.deleteByFormId(formId);
        
        // Delete the form by formId (not MongoDB _id)
        customFormRepository.deleteByFormId(formId);
    }
    
    // Field Management Methods
    
    public CustomFormFieldDTO addFieldToForm(String formId, CustomFormFieldDTO fieldDTO) {
        CustomForm form = getCustomFormById(formId);
        
        CustomFormField field = new CustomFormField(
            fieldDTO.getFieldName(),
            fieldDTO.getFieldType(),
            fieldDTO.getFieldLabel(),
            fieldDTO.isRequired(),
            fieldDTO.getFieldOrder()
        );
        field.setId(String.valueOf(snowflakeIdGenerator.nextId()));
        field.setActive(true);
        field.setDefaultValue(fieldDTO.getDefaultValue());
        field.setValidationRules(fieldDTO.getValidationRules());
        field.setOptions(fieldDTO.getOptions());
        field.setAllowedFileTypes(fieldDTO.getAllowedFileTypes());
        field.setMaxFileSize(fieldDTO.getMaxFileSize());
        
        if (form.getFields() == null) {
            form.setFields(new ArrayList<>());
        }
        form.getFields().add(field);
        
        customFormRepository.save(form);
        return mapFieldToDTO(field);
    }
    
    public CustomFormFieldDTO updateField(String formId, String fieldId, CustomFormFieldDTO fieldDTO) {
        CustomForm form = getCustomFormById(formId);
        
        CustomFormField field = form.getFields().stream()
            .filter(f -> f.getId().equals(fieldId))
            .findFirst()
            .orElseThrow(() -> new RuntimeException("Field not found with id: " + fieldId));
        
        // Update field properties
        field.setFieldName(fieldDTO.getFieldName());
        field.setFieldType(fieldDTO.getFieldType());
        field.setFieldLabel(fieldDTO.getFieldLabel());
        field.setRequired(fieldDTO.isRequired());
        field.setFieldOrder(fieldDTO.getFieldOrder());
        field.setDefaultValue(fieldDTO.getDefaultValue());
        field.setValidationRules(fieldDTO.getValidationRules());
        field.setOptions(fieldDTO.getOptions());
        field.setAllowedFileTypes(fieldDTO.getAllowedFileTypes());
        field.setMaxFileSize(fieldDTO.getMaxFileSize());
        customFormRepository.save(form);
        return mapFieldToDTO(field);
    }
    
    public CustomForm deleteField(String formId, String fieldId) {
        CustomForm form = getCustomFormById(formId);
        
        form.getFields().removeIf(field -> field.getId().equals(fieldId));
        
        return customFormRepository.save(form);
    }
    
    // Enhanced Field Management Methods
    public List<CustomFormFieldDTO> getFormFields(String formId) {
        CustomForm form = getCustomFormById(formId);
        if (form.getFields() == null) {
            return List.of();
        }
        return form.getFields().stream()
            .map(this::mapFieldToDTO)
            .collect(Collectors.toList());
    }
    

    
    public List<CustomFormFieldDTO> addFieldsBatch(String formId, List<CustomFormFieldDTO> fieldDTOs) {
        CustomForm form = getCustomFormById(formId);
        List<CustomFormFieldDTO> addedFields = new ArrayList<>();
        
        if (form.getFields() == null) {
            form.setFields(new ArrayList<>());
        }
        
        for (CustomFormFieldDTO fieldDTO : fieldDTOs) {
            CustomFormField field = new CustomFormField(
                fieldDTO.getFieldName(),
                fieldDTO.getFieldType(),
                fieldDTO.getFieldLabel(),
                fieldDTO.isRequired(),
                fieldDTO.getFieldOrder()
            );
            field.setId(String.valueOf(snowflakeIdGenerator.nextId()));
            field.setActive(true);
            field.setDefaultValue(fieldDTO.getDefaultValue());
            field.setValidationRules(fieldDTO.getValidationRules());
            field.setOptions(fieldDTO.getOptions());
            field.setAllowedFileTypes(fieldDTO.getAllowedFileTypes());
            field.setMaxFileSize(fieldDTO.getMaxFileSize());
            
            form.getFields().add(field);
            addedFields.add(mapFieldToDTO(field));
        }
        
        customFormRepository.save(form);
        
        return addedFields;
    }
    
    public void updateFieldsBatch(String formId, List<CustomFormFieldDTO> fieldDTOs) {
        CustomForm form = getCustomFormById(formId);
        
        for (CustomFormFieldDTO fieldDTO : fieldDTOs) {
            CustomFormField field = form.getFields().stream()
                .filter(f -> f.getId().equals(fieldDTO.getId()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Field not found with id: " + fieldDTO.getId()));
            
            // Update field properties
            field.setFieldName(fieldDTO.getFieldName());
            field.setFieldType(fieldDTO.getFieldType());
            field.setFieldLabel(fieldDTO.getFieldLabel());
            field.setRequired(fieldDTO.isRequired());
            field.setFieldOrder(fieldDTO.getFieldOrder());
            field.setDefaultValue(fieldDTO.getDefaultValue());
            field.setValidationRules(fieldDTO.getValidationRules());
            field.setOptions(fieldDTO.getOptions());
            field.setAllowedFileTypes(fieldDTO.getAllowedFileTypes());
            field.setMaxFileSize(fieldDTO.getMaxFileSize());
        }
        customFormRepository.save(form);
    }
    
    // Category Assignment Methods
    
    public CustomForm assignFormToCategory(String formId, String categoryId) {
        CustomForm form = getCustomFormById(formId);
        form.setAssignedCategoryId(categoryId);
        form.setCategoryId(categoryId);
        return customFormRepository.save(form);
    }

    public CustomForm assignFormToSubCategory(String formId, String subCategoryId, String companyId) {
        CustomForm form = getCustomFormByIdForCompany(companyId, formId);
        form.setAssignedSubCategoryId(subCategoryId);
        return customFormRepository.save(form);
    }
    
    // Enhanced Category Assignment Methods
    public void unassignFormFromCategory(String formId) {
        CustomForm form = getCustomFormById(formId);
        form.setAssignedCategoryId(null);
        form.setCategoryId(null);
        customFormRepository.save(form);
    }
    
    public List<CustomForm> getFormsByCategory(String categoryId) {
        return customFormRepository.findByAssignedCategoryId(categoryId);
    }
    
    // Form Builder Specific Methods
    public Map<String, Object> previewForm(String formId) {
        CustomForm form = getCustomFormById(formId);
        Map<String, Object> preview = new HashMap<>();
        preview.put("formId", form.getId());
        preview.put("title", form.getTitle());
        preview.put("name", form.getName());

        preview.put("fields", form.getFields());
        preview.put("fieldCount", form.getFields() != null ? form.getFields().size() : 0);
        preview.put("isActive", form.isActive());
        return preview;
    }
    
    public CustomForm duplicateForm(String formId) {
        CustomForm originalForm = getCustomFormById(formId);
        
        CustomForm duplicatedForm = new CustomForm();
        duplicatedForm.setId(String.valueOf(snowflakeIdGenerator.nextId()));
        duplicatedForm.setFormId("FORM-" + snowflakeIdGenerator.nextId());
        duplicatedForm.setTitle(originalForm.getTitle() + " (Copy)");
        duplicatedForm.setName(originalForm.getName() + " (Copy)");
        duplicatedForm.setCompanyId(originalForm.getCompanyId());
        duplicatedForm.setCategoryType(originalForm.getCategoryType());
        duplicatedForm.setFormConfig(originalForm.getFormConfig());
        duplicatedForm.setActive(true);
        duplicatedForm.setCreatedBy(originalForm.getCreatedBy());
        duplicatedForm.setCreatedAt(LocalDateTime.now());
        duplicatedForm.setUpdatedAt(LocalDateTime.now());
        
        // Duplicate fields
        if (originalForm.getFields() != null) {
            List<CustomFormField> duplicatedFields = originalForm.getFields().stream()
                .map(this::duplicateField)
                .collect(Collectors.toList());
            duplicatedForm.setFields(duplicatedFields);
        }
        
        return customFormRepository.save(duplicatedForm);
    }
    
    public CustomForm toggleFormStatus(String formId) {
        CustomForm form = getCustomFormById(formId);
        form.setActive(!form.isActive());
        form.setUpdatedAt(LocalDateTime.now());
        return customFormRepository.save(form);
    }
    
    /**
     * Update form status for a specific company (company-isolated)
     * @param formId Form ID
     * @param enabled Desired status (true for active, false for inactive)
     * @param companyId Company ID to validate ownership
     * @return Updated custom form
     */
    public CustomForm updateFormStatus(String formId, Boolean enabled, String companyId) {
        CustomForm form = getCustomFormByIdForCompany(companyId, formId);
        
        // Debug: Log the current values
        System.out.println("=== DEBUG: Form Status Update ===");
        System.out.println("Form ID: " + formId);
        System.out.println("Company ID: " + companyId);
        System.out.println("Current isActive value: " + form.isActive());
        System.out.println("Current isActive type: " + (form.isActive() != null ? form.isActive().getClass().getName() : "null"));
        System.out.println("Setting isActive to: " + enabled);
        System.out.println("Enabled type: " + (enabled != null ? enabled.getClass().getName() : "null"));
        
        form.setActive(enabled);
        form.setUpdatedAt(LocalDateTime.now());
        
        // Debug: Log after setting
        System.out.println("After setActive, isActive value: " + form.isActive());
        System.out.println("After setActive, isActive type: " + (form.isActive() != null ? form.isActive().getClass().getName() : "null"));
        
        CustomForm savedForm = customFormRepository.save(form);
        
        // Debug: Log after saving
        System.out.println("After save, isActive value: " + savedForm.isActive());
        System.out.println("After save, isActive type: " + (savedForm.isActive() != null ? savedForm.isActive().getClass().getName() : "null"));
        System.out.println("=== END DEBUG ===");
        
        return savedForm;
    }
    
    /**
     * Alternative method to update form status using MongoDB native update
     * This bypasses potential entity mapping issues
     */
    public void updateFormStatusNative(String formId, Boolean enabled, String companyId) {
        // First validate that the form exists and belongs to the company
        CustomForm form = getCustomFormByIdForCompany(companyId, formId);
        
        // Update the form status and save
        form.setActive(enabled);
        form.setUpdatedAt(LocalDateTime.now());
        customFormRepository.save(form);
    }
    
    // Form Data Methods
    
    public CustomFormData submitFormData(String formId, String assetId, Map<String, Object> fieldData, 
                                       Map<String, MultipartFile> files, String createdBy) {
        CustomForm form = getCustomFormById(formId);
        
        // Validate required fields
        validateFormSubmission(form, fieldData);
        
        // Handle file uploads
        Map<String, String> filePaths = handleFileUploads(files, form);
        
        // Create or update form data
        Optional<CustomFormData> existingData = customFormDataRepository.findByFormIdAndAssetId(formId, assetId);
        CustomFormData formData;
        
        if (existingData.isPresent()) {
            formData = existingData.get();
            formData.setFieldData(fieldData);
            formData.setFileData(filePaths);
            formData.setUpdatedAt(LocalDateTime.now());
        } else {
            formData = new CustomFormData(formId, assetId, createdBy);
            formData.setFieldData(fieldData);
            formData.setFileData(filePaths);
        }
        
        return customFormDataRepository.save(formData);
    }
    
    public CustomFormData getFormDataForAsset(String formId, String assetId) {
        return customFormDataRepository.findByFormIdAndAssetId(formId, assetId)
            .orElse(null);
    }
    
    // Enhanced Form Data Methods
    public List<CustomFormData> getAllFormDataForAsset(String assetId) {
        return customFormDataRepository.findByAssetId(assetId);
    }
    
    public void deleteFormData(String dataId) {
        CustomFormData formData = customFormDataRepository.findById(dataId)
            .orElseThrow(() -> new RuntimeException("Form data not found with id: " + dataId));
        customFormDataRepository.deleteById(dataId);
    }
    
    // Private helper methods
    
    private void validateFormSubmission(CustomForm form, Map<String, Object> fieldData) {
        for (CustomFormField field : form.getFields()) {
            if (field.isRequired() && field.isActive()) {
                Object value = fieldData.get(field.getId());
                if (value == null || (value instanceof String && ((String) value).trim().isEmpty())) {
                    throw new RuntimeException("Required field '" + field.getFieldLabel() + "' is missing");
                }
            }
        }
    }
    
    private Map<String, String> handleFileUploads(Map<String, MultipartFile> files, CustomForm form) {
        Map<String, String> filePaths = new HashMap<>();
        
        if (files != null) {
            for (Map.Entry<String, MultipartFile> entry : files.entrySet()) {
                String fieldId = entry.getKey();
                MultipartFile file = entry.getValue();
                
                if (file != null && !file.isEmpty()) {
                    try {
                        // Validate file type and size
                        CustomFormField field = form.getFields().stream()
                            .filter(f -> f.getId().equals(fieldId))
                            .findFirst()
                            .orElse(null);
                        
                        if (field != null) {
                            validateFileUpload(file, field);
                        }
                        
                        // Upload to MinIO
                        String filePath = minioService.uploadFile("custom-forms", file, "custom-forms");
                        filePaths.put(fieldId, filePath);
                        
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to upload file for field " + fieldId + ": " + e.getMessage());
                    }
                }
            }
        }
        
        return filePaths;
    }
    
    private void validateFileUpload(MultipartFile file, CustomFormField field) {
        // Check file size
        if (field.getMaxFileSize() != null && file.getSize() > field.getMaxFileSize()) {
            throw new RuntimeException("File size exceeds maximum allowed size");
        }
        
        // Check file type
        if (field.getAllowedFileTypes() != null && field.getAllowedFileTypes().length > 0) {
            String fileExtension = getFileExtension(file.getOriginalFilename());
            boolean isValidType = false;
            
            for (String allowedType : field.getAllowedFileTypes()) {
                if (allowedType.equalsIgnoreCase(fileExtension)) {
                    isValidType = true;
                    break;
                }
            }
            
            if (!isValidType) {
                throw new RuntimeException("File type not allowed. Allowed types: " + 
                    String.join(", ", field.getAllowedFileTypes()));
            }
        }
    }
    
    private String getFileExtension(String filename) {
        if (filename == null || filename.lastIndexOf(".") == -1) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
    }
    
    // Helper methods
    private CustomFormFieldDTO mapFieldToDTO(CustomFormField field) {
        CustomFormFieldDTO dto = new CustomFormFieldDTO();
        dto.setId(field.getId());
        dto.setFieldName(field.getFieldName());
        dto.setFieldType(field.getFieldType());
        dto.setFieldLabel(field.getFieldLabel());
        dto.setRequired(field.isRequired());
        dto.setDefaultValue(field.getDefaultValue());
        dto.setValidationRules(field.getValidationRules());
        dto.setFieldOrder(field.getFieldOrder());
        dto.setActive(field.isActive());
        dto.setOptions(field.getOptions());
        dto.setAllowedFileTypes(field.getAllowedFileTypes());
        dto.setMaxFileSize(field.getMaxFileSize());
        return dto;
    }
    
    private CustomFormField duplicateField(CustomFormField originalField) {
        CustomFormField duplicatedField = new CustomFormField(
            originalField.getFieldName(),
            originalField.getFieldType(),
            originalField.getFieldLabel(),
            originalField.isRequired(),
            originalField.getFieldOrder()
        );
        duplicatedField.setId(String.valueOf(snowflakeIdGenerator.nextId()));
        duplicatedField.setActive(true);
        duplicatedField.setDefaultValue(originalField.getDefaultValue());
        duplicatedField.setValidationRules(originalField.getValidationRules());
        duplicatedField.setOptions(originalField.getOptions());
        duplicatedField.setAllowedFileTypes(originalField.getAllowedFileTypes());
        duplicatedField.setMaxFileSize(originalField.getMaxFileSize());
        return duplicatedField;
    }

    /**
     * Get custom form by ID for a specific company (company-isolated)
     * @param companyId Company ID to validate
     * @param formId Form ID
     * @return Custom form only if it belongs to the specified company
     */
    public CustomForm getCustomFormByIdForCompany(String companyId, String formId) {
        CustomForm form = customFormRepository.findByFormIdAndCompanyId(formId, companyId)
            .orElseThrow(() -> new RuntimeException("Custom form not found with id: " + formId));
        
        return form;
    }

    /**
     * Update custom form for a specific company (company-isolated)
     * @param companyId Company ID to validate
     * @param formId Form ID
     * @param formDTO Updated form data
     * @return Updated custom form
     */
    public CustomForm updateCustomFormForCompany(String companyId, String formId, CustomFormDTO formDTO) {
        CustomForm existingForm = getCustomFormByIdForCompany(companyId, formId);
        
        // Update form fields
        if (formDTO.getName() != null) {
            existingForm.setName(formDTO.getName());
        }
        if (formDTO.getDescription() != null) {
            existingForm.setDescription(formDTO.getDescription());
        }
        if (formDTO.getFields() != null) {
            List<CustomFormField> entityFields = formDTO.getFields().stream()
                .map(this::convertFieldDTOToEntity)
                .collect(Collectors.toList());
            existingForm.setFields(entityFields);
        }
        
        existingForm.setUpdatedAt(LocalDateTime.now());
        return customFormRepository.save(existingForm);
    }

    /**
     * Delete custom form for a specific company (company-isolated)
     * @param companyId Company ID to validate
     * @param formId Form ID
     */
    public void deleteCustomFormForCompany(String companyId, String formId) {
        CustomForm form = getCustomFormByIdForCompany(companyId, formId);
        customFormRepository.delete(form);
    }

    /**
     * Get form fields for a specific company (company-isolated)
     * @param companyId Company ID to validate
     * @param formId Form ID
     * @return Form fields only if form belongs to the company
     */
    public List<CustomFormFieldDTO> getFormFieldsForCompany(String companyId, String formId) {
        CustomForm form = getCustomFormByIdForCompany(companyId, formId);
        return form.getFields().stream()
            .map(this::mapFieldToDTO)
            .collect(Collectors.toList());
    }

    private CustomFormField convertFieldDTOToEntity(CustomFormFieldDTO fieldDTO) {
        CustomFormField field = new CustomFormField();
        field.setId(fieldDTO.getId());
        field.setFieldName(fieldDTO.getFieldName());
        field.setFieldType(fieldDTO.getFieldType());
        field.setFieldLabel(fieldDTO.getFieldLabel());
        field.setRequired(fieldDTO.isRequired());
        field.setDefaultValue(fieldDTO.getDefaultValue());
        field.setValidationRules(fieldDTO.getValidationRules());
        field.setFieldOrder(fieldDTO.getFieldOrder());
        field.setActive(fieldDTO.isActive());
        field.setOptions(fieldDTO.getOptions());
        field.setAllowedFileTypes(fieldDTO.getAllowedFileTypes());
        field.setMaxFileSize(fieldDTO.getMaxFileSize());
        return field;
    }
} 