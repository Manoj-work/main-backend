package com.medhir.rest.service.assets;

import com.medhir.rest.model.assets.CustomForm;
import com.medhir.rest.model.assets.CustomForm.CustomFormField;
import com.medhir.rest.dto.assets.CustomFormDTO;
import com.medhir.rest.dto.assets.CustomFormFieldDTO;
import com.medhir.rest.repository.assets.CustomFormRepository;
import com.medhir.rest.mapper.assets.CustomFormMapper;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CustomFormServiceTest {

    @Mock
    private CustomFormRepository customFormRepository;

    @Mock
    private CustomFormMapper customFormMapper;

    @Mock
    private SnowflakeIdGenerator snowflakeIdGenerator;

    @InjectMocks
    private CustomFormService customFormService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetCustomFormsByCompany() {
        // Given
        String companyId = "company-123";
        String categoryId = "category-456";
        List<CustomForm> expectedForms = Arrays.asList(
            new CustomForm("Form 1", "asset", companyId, "user-1"),
            new CustomForm("Form 2", "asset", companyId, "user-2")
        );

        when(customFormRepository.findByCompanyIdAndAssignedCategoryId(companyId, categoryId))
            .thenReturn(expectedForms);

        // When
        List<CustomForm> result = customFormService.getCustomFormsByCompany(companyId, categoryId);

        // Then
        assertEquals(expectedForms, result);
        verify(customFormRepository).findByCompanyIdAndAssignedCategoryId(companyId, categoryId);
    }

    @Test
    void testGetCustomFormsByCompanyWithoutCategory() {
        // Given
        String companyId = "company-123";
        List<CustomForm> expectedForms = Arrays.asList(
            new CustomForm("Form 1", "asset", companyId, "user-1"),
            new CustomForm("Form 2", "asset", companyId, "user-2")
        );

        when(customFormRepository.findByCompanyId(companyId))
            .thenReturn(expectedForms);

        // When
        List<CustomForm> result = customFormService.getCustomFormsByCompany(companyId, null);

        // Then
        assertEquals(expectedForms, result);
        verify(customFormRepository).findByCompanyId(companyId);
    }

    @Test
    void testGetCustomFormById() {
        // Given
        String formId = "form-123";
        CustomForm expectedForm = new CustomForm("Test Form", "asset", "company-123", "user-1");
        expectedForm.setId(formId);

        when(customFormRepository.findById(formId))
            .thenReturn(Optional.of(expectedForm));

        // When
        CustomForm result = customFormService.getCustomFormById(formId);

        // Then
        assertEquals(expectedForm, result);
        verify(customFormRepository).findById(formId);
    }

    @Test
    void testGetCustomFormByIdNotFound() {
        // Given
        String formId = "form-123";

        when(customFormRepository.findById(formId))
            .thenReturn(Optional.empty());

        // When & Then
        assertThrows(RuntimeException.class, () -> {
            customFormService.getCustomFormById(formId);
        });
        verify(customFormRepository).findById(formId);
    }

    @Test
    void testCreateCustomForm() {
        // Given
        CustomFormDTO formDTO = new CustomFormDTO();
        formDTO.setName("Test Form");

        formDTO.setCompanyId("company-123");
        formDTO.setAssignedCategoryId("category-456");

        CustomForm mockForm = new CustomForm("Test Form", "asset", "company-123", "user-1");
        mockForm.setId("form-123");

        when(customFormRepository.findByCompanyIdAndName(anyString(), anyString()))
            .thenReturn(Optional.empty());
        when(customFormMapper.toEntity(any(CustomFormDTO.class)))
            .thenReturn(mockForm);
        when(snowflakeIdGenerator.nextId())
            .thenReturn(123L);
        when(customFormRepository.save(any(CustomForm.class)))
            .thenReturn(mockForm);

        // When
        CustomForm result = customFormService.createCustomForm(formDTO);

        // Then
        assertNotNull(result);
        assertEquals("123", result.getId());
        verify(customFormRepository).findByCompanyIdAndName(formDTO.getCompanyId(), formDTO.getName());
        verify(customFormMapper).toEntity(formDTO);
        verify(customFormRepository).save(any(CustomForm.class));
    }

    @Test
    void testCreateCustomFormWithDuplicateName() {
        // Given
        CustomFormDTO formDTO = new CustomFormDTO();
        formDTO.setName("Test Form");
        formDTO.setCompanyId("company-123");

        CustomForm existingForm = new CustomForm("Test Form", "asset", "company-123", "user-1");

        when(customFormRepository.findByCompanyIdAndName(formDTO.getCompanyId(), formDTO.getName()))
            .thenReturn(Optional.of(existingForm));

        // When & Then
        assertThrows(RuntimeException.class, () -> {
            customFormService.createCustomForm(formDTO);
        });
        verify(customFormRepository).findByCompanyIdAndName(formDTO.getCompanyId(), formDTO.getName());
    }

    @Test
    void testAddFieldToForm() {
        // Given
        String formId = "form-123";
        CustomFormFieldDTO fieldDTO = new CustomFormFieldDTO();
        fieldDTO.setFieldName("test_field");
        fieldDTO.setFieldType("text");
        fieldDTO.setFieldLabel("Test Field");
        fieldDTO.setRequired(true);
        fieldDTO.setFieldOrder(1);

        CustomForm existingForm = new CustomForm("Test Form", "asset", "company-123", "user-1");
        existingForm.setId(formId);

        when(customFormRepository.findById(formId))
            .thenReturn(Optional.of(existingForm));
        when(snowflakeIdGenerator.nextId())
            .thenReturn(456L);
        when(customFormRepository.save(any(CustomForm.class)))
            .thenReturn(existingForm);

        // When
        CustomFormFieldDTO result = customFormService.addFieldToForm(formId, fieldDTO);

        // Then
        assertNotNull(result);
        assertEquals("test_field", result.getFieldName());
        assertEquals("text", result.getFieldType());
        assertEquals("Test Field", result.getFieldLabel());
        assertTrue(result.isRequired());
        assertEquals(1, result.getFieldOrder());
        verify(customFormRepository).findById(formId);
        verify(customFormRepository).save(any(CustomForm.class));
    }
} 