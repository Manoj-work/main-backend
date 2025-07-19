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

    Optional<LeadModel> findByProjectName(String projectName);
    List<LeadModel> findAllByLeadIdIn(Set<String> leadIds);
    List<LeadModel> findAllByProjectIdIn(Set<String> projectIds);


}
