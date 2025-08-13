package com.medhir.rest.repository.sales;


import com.medhir.rest.model.sales.FormType;

public interface KanbanLeadProjection {
    String getLeadId();
    String getCompanyId();
    String getName();
    String getSalesRep();
    String getDesigner();
    String getPriority();
    String getDateOfCreation();
    String getStageId();
    Float getBudget();
    Boolean getIsFreeze();
    Float getFinalQuotation();
    Float getFreezingAmount();
     String getAddress();
}