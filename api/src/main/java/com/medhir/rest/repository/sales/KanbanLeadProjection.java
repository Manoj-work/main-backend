package com.medhir.rest.repository.sales;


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

} 