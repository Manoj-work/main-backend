package com.medhir.rest.repository.sales;


import com.medhir.rest.model.sales.FormType;

public interface KanbanLeadProjection {
    String getLeadId();
    String getCompanyId();
    String getProjectId();
    String getName();
    String getContactNumber();
    String getEmail();
    String getSalesRep();
    String getDesigner();
    String getPriority();
    String getPropertyType();
    String getDateOfCreation();
    String getStageId();
    String getBudget();
    Boolean getIsFreeze();
    float getFinalQuotation();
    float getSignupAmount();
    float getFreezingAmount();
    String getAddress();
    String getPaymentDate();
    String getLeadSource();
    String getDateOfLost();
    String getDateOfJunk();
}