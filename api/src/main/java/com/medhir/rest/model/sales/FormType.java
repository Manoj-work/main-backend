package com.medhir.rest.model.sales;

public enum FormType {
    CONVERTED("CONVERTED", "ConvertLeadModal", "Opens ConvertLeadModal - Collects conversion data (final quotation, signup amount, payment details, etc.)"),
    JUNK("JUNK", "JunkReasonModal", "Opens JunkReasonModal - Collects reason for marking lead as junk"),
    LOST("LOST", "LostLeadModal", "Opens LostLeadModal - Collects reason for marking lead as lost"),
    SEMI("SEMI", "SemiForm", "For onboarding forms - Generic onboarding form type"),
    CUSTOM("CUSTOM", "CustomForm", "For custom forms - Generic custom form type"),
    POTENTIAL("POTENTIAL", "PotentialForm", "For approval forms - Generic approval form type"),
    HIGHPOTENTIAL("HIGH POTENTIAL", "HighPotentialForm", "For approval forms - Generic approval form type"),
    SEMICONVERTED("SEMI CONVERTED", "SemiConvertedForm", "For approval forms - Generic approval form type"),
    NEW("NEW", "NewForm", "For approval forms - Generic approval form type");

    private final String value;
    private final String modalName;
    private final String description;

    FormType(String value, String modalName, String description) {
        this.value = value;
        this.modalName = modalName;
        this.description = description;
    }

    public String getValue() {
        return value;
    }

    public String getModalName() {
        return modalName;
    }

    public String getDescription() {
        return description;
    }

    public static FormType fromValue(String value) {
        for (FormType formType : FormType.values()) {
            if (formType.value.equals(value)) {
                return formType;
            }
        }
        throw new IllegalArgumentException("Unknown FormType: " + value);
    }
} 