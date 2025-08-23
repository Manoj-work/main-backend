package com.medhir.rest.repository.sales;

import com.medhir.rest.model.sales.LeadModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface LeadRepository extends MongoRepository<LeadModel, String> {
    // Find leads by stage ID (changed from status for better data integrity)
    List<LeadModel> findByStageId(String stageId);
    List<LeadModel> findBySalesRep(String salesRep);
    List<LeadModel> findBySalesRepAndStageId(String salesRep, String stageId);

    // Count leads by stage ID (for pipeline stage management)
    long countByStageId(String stageId);

    // If you have a manager/team field, add:
    // List<LeadModel> findByManagerId(String managerId);

    // Find by custom Snowflake leadId
    Optional<LeadModel> findByLeadId(String leadId);
    Optional<LeadModel> findByProjectId(String leadId);

    List<KanbanLeadProjection> findAllBy(Class<KanbanLeadProjection> type);
    // Projection interface (already present): KanbanLeadProjection

    // When assignedSalesRep is not provided
    List<KanbanLeadProjection> findByCompanyId(String companyId, Class<KanbanLeadProjection> clazz);

    // ========== DATE OF CREATION FILTERING (for pipeline metrics) ==========

    // Company-level date of creation filtering
    List<KanbanLeadProjection> findByCompanyIdAndDateOfCreationBetween(
            String companyId, String startDate, String endDate, Class<KanbanLeadProjection> clazz);

    List<KanbanLeadProjection> findByCompanyIdAndDateOfCreationGreaterThanEqual(
            String companyId, String startDate, Class<KanbanLeadProjection> clazz);

    List<KanbanLeadProjection> findByCompanyIdAndDateOfCreationLessThanEqual(
            String companyId, String endDate, Class<KanbanLeadProjection> clazz);

    // When assignedSalesRep is provided
    List<KanbanLeadProjection> findByCompanyIdAndSalesRep(String companyId, String salesRep, Class<KanbanLeadProjection> clazz);

    // Sales rep date of creation filtering
    List<KanbanLeadProjection> findByCompanyIdAndSalesRepAndDateOfCreationBetween(
            String companyId, String salesRep, String startDate, String endDate, Class<KanbanLeadProjection> clazz);

    List<KanbanLeadProjection> findByCompanyIdAndSalesRepAndDateOfCreationGreaterThanEqual(
            String companyId, String salesRep, String startDate, Class<KanbanLeadProjection> clazz);

    List<KanbanLeadProjection> findByCompanyIdAndSalesRepAndDateOfCreationLessThanEqual(
            String companyId, String salesRep, String endDate, Class<KanbanLeadProjection> clazz);

    // ========== PAYMENT DATE FILTERING (for performance metrics) ==========

    // Company-level payment date filtering
    List<KanbanLeadProjection> findByCompanyIdAndPaymentDateBetween(
            String companyId, String startDate, String endDate, Class<KanbanLeadProjection> clazz);

    List<KanbanLeadProjection> findByCompanyIdAndPaymentDateGreaterThanEqual(
            String companyId, String startDate, Class<KanbanLeadProjection> clazz);

    List<KanbanLeadProjection> findByCompanyIdAndPaymentDateLessThanEqual(
            String companyId, String endDate, Class<KanbanLeadProjection> clazz);

    // Sales rep payment date filtering
    List<KanbanLeadProjection> findByCompanyIdAndSalesRepAndPaymentDateBetween(
            String companyId, String salesRep, String startDate, String endDate, Class<KanbanLeadProjection> clazz);

    List<KanbanLeadProjection> findByCompanyIdAndSalesRepAndPaymentDateGreaterThanEqual(
            String companyId, String salesRep, String startDate, Class<KanbanLeadProjection> clazz);

    List<KanbanLeadProjection> findByCompanyIdAndSalesRepAndPaymentDateLessThanEqual(
            String companyId, String salesRep, String endDate, Class<KanbanLeadProjection> clazz);

    // ========== ADDITIONAL COMBINATIONS ==========

    // Additional combinations for stage filtering with dates
    List<KanbanLeadProjection> findByCompanyIdAndStageIdAndDateOfCreationBetween(
            String companyId, String stageId, String startDate, String endDate, Class<KanbanLeadProjection> clazz);

    List<KanbanLeadProjection> findByCompanyIdAndSalesRepAndStageIdAndDateOfCreationBetween(
            String companyId, String salesRep, String stageId, String startDate, String endDate, Class<KanbanLeadProjection> clazz);

    // ========== EXISTING METHODS ==========

    Optional<LeadModel> findByProjectName(String projectName);
    List<LeadModel> findAllByLeadIdIn(Set<String> leadIds);
    List<LeadModel> findAllByProjectIdIn(Set<String> projectIds);
    List<LeadModel> findByCompanyId(String companyId);
    Optional<LeadModel> findByCompanyIdAndLeadId(String companyId, String leadId);
    List<LeadModel> findByCompanyIdAndStageId(String companyId, String stageId);
    List<LeadModel> findByCompanyIdAndSalesRep(String companyId, String salesRep);
    List<LeadModel> findByCompanyIdAndSalesRepAndStageId(String companyId, String salesRep, String stageId);
    List<LeadModel> findAllByCompanyId(String companyId);
}




