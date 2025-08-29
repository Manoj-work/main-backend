package com.medhir.rest.service.settings;

import com.medhir.rest.config.rbac.MasterModulesLoader;
import com.medhir.rest.dto.rbac.AssignModulesRequest;
import com.medhir.rest.dto.rbac.SimpleModule;
import com.medhir.rest.event.DepartmentModulesUpdatedEvent;
import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.mapper.rbac.AssignModulesMapper;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.model.settings.DepartmentModel;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.repository.settings.DepartmentRepository;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.service.zitadel.ZitadelUserService;
import com.medhir.rest.utils.SnowflakeIdGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class DepartmentService {

    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private LeavePolicyService leavePolicyService;
    @Autowired
    private SnowflakeIdGenerator snowflakeIdGenerator;
    @Autowired
    private CompanyService companyService;
    @Autowired
    private MasterModulesLoader masterModulesLoader;
    @Autowired
    private AssignModulesMapper assignModulesMapper;
    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private ZitadelUserService zitadelUserService;

    public DepartmentModel createDepartment(DepartmentModel department) {
        // Check if company exists
        companyService.getCompanyById(department.getCompanyId())
            .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + department.getCompanyId()));

        if (departmentRepository.existsByNameAndCompanyId(department.getName(), department.getCompanyId())) {
            throw new DuplicateResourceException("Department with name " + department.getName() + " already exists in this company");
        }

        // Verify leave policy exists
        //     leavePolicyService.getLeavePolicyById(department.getLeavePolicy());
        if (department.getLeavePolicy() != null) {
            leavePolicyService.getLeavePolicyById(department.getLeavePolicy());
        }

        String newDepartmentId = "DEPT" + snowflakeIdGenerator.nextId();
        department.setDepartmentId(newDepartmentId);
        List<SimpleModule> simpleModules = department.getAssignedModules().stream()
                .map(moduleDTO -> {
                    var masterModule = masterModulesLoader.getConfig().getModules().stream()
                            .filter(m -> m.getModuleId().equals(moduleDTO.getModuleId()))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("Invalid module ID: " + moduleDTO.getModuleId()));

                    return new SimpleModule(masterModule.getModuleId(), masterModule.getModuleName());
                })
                .toList();

        department.setAssignedModules(simpleModules);
        department.setCreatedAt(LocalDateTime.now().toString());
        department.setUpdatedAt(LocalDateTime.now().toString());
        return departmentRepository.save(department);
    }

    public List<DepartmentModel> getAllDepartments() {
        return departmentRepository.findAll();
    }

    public List<DepartmentModel> getDepartmentsByCompanyId(String companyId) {
        return departmentRepository.findByCompanyId(companyId);
    }

    public DepartmentModel getDepartmentById(String id) {
        // First try to find by departmentId
        DepartmentModel department = departmentRepository.findByDepartmentId(id)
                .orElse(null);

        // If not found by departmentId, try by MongoDB id
        if (department == null) {
            department = departmentRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
        }

        return department;
    }

    public DepartmentModel updateDepartment(String id, DepartmentModel department) {
        DepartmentModel existingDepartment = getDepartmentById(id);
        
        // Check if company exists if companyId is being updated
        if (department.getCompanyId() != null && !department.getCompanyId().equals(existingDepartment.getCompanyId())) {
            companyService.getCompanyById(department.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with id: " + department.getCompanyId()));
        }
        
        if (!existingDepartment.getName().equals(department.getName()) && 
            departmentRepository.existsByNameAndCompanyId(department.getName(), department.getCompanyId())) {
            throw new DuplicateResourceException("Department with name " + department.getName() + " already exists in this company");
        }

        // Only validate leave policy if it's provided
        if (department.getLeavePolicy() != null) {
            leavePolicyService.getLeavePolicyById(department.getLeavePolicy());
        }

        //  Update all fields
        if (department.getName() != null) {
            existingDepartment.setName(department.getName());
        }

        existingDepartment.setName(department.getName());
        existingDepartment.setDescription(department.getDescription());
        existingDepartment.setDepartmentHead(department.getDepartmentHead());
        existingDepartment.setLeavePolicy(department.getLeavePolicy());
        existingDepartment.setWeeklyHolidays(department.getWeeklyHolidays());
        existingDepartment.setUpdatedAt(LocalDateTime.now().toString());
        if(department.getLeavePolicy() != null){
            existingDepartment.setLeavePolicy(department.getLeavePolicy());
        }
        // Update companyId if provided
        if (department.getCompanyId() != null) {
            existingDepartment.setCompanyId(department.getCompanyId());
        }
        //  Only update modules if explicitly provided
        boolean modulesUpdated = false;
        if (department.getAssignedModules() != null) {
            List<SimpleModule> simpleModules = department.getAssignedModules().stream()
                    .map(moduleDTO -> {
                        var masterModule = masterModulesLoader.getConfig().getModules().stream()
                                .filter(m -> m.getModuleId().equals(moduleDTO.getModuleId()))
                                .findFirst()
                                .orElseThrow(() -> new IllegalArgumentException("Invalid module ID: " + moduleDTO.getModuleId()));
                        return new SimpleModule(masterModule.getModuleId(), masterModule.getModuleName());
                    })
                    .toList();

            existingDepartment.setAssignedModules(simpleModules);
            modulesUpdated = true;
        }

        DepartmentModel savedDepartment = departmentRepository.save(existingDepartment);
        
        // Publish event to update all employees' modules in Zitadel if modules were updated
        if (modulesUpdated) {
            eventPublisher.publishEvent(new DepartmentModulesUpdatedEvent(this, savedDepartment.getDepartmentId()));
        }
        
        return savedDepartment;
    }

    public void deleteDepartment(String id) {
        DepartmentModel department = getDepartmentById(id);
        departmentRepository.deleteById(department.getId());
    }

    public List<DepartmentModel> getDepartmentsByIds(Set<String> ids) {
        return departmentRepository.findByDepartmentIdIn(ids);
    }

    public void assignModulesToDepartment(String departmentId, AssignModulesRequest request) {
        DepartmentModel department = departmentRepository.findByDepartmentId(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + departmentId));

        List<SimpleModule> simpleModules = request.getAssignedModules().stream()
                .map(moduleDTO -> {
                    var masterModule = masterModulesLoader.getConfig().getModules().stream()
                            .filter(m -> m.getModuleId().equals(moduleDTO.getModuleId()))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("Invalid module ID: " + moduleDTO.getModuleId()));

                    return new SimpleModule(masterModule.getModuleId(), masterModule.getModuleName());
                })
                .toList();

        department.setAssignedModules(simpleModules);
        departmentRepository.save(department);
        
        // update all employees' modules in Zitadel
        updateAllEmployeesModulesInDepartment(departmentId);
    }

    public List<SimpleModule> getAssignedModules(String departmentId) {
        DepartmentModel department = departmentRepository.findByDepartmentId(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + departmentId));
        return department.getAssignedModules();
    }

    public void updateAllEmployeesModulesInDepartment(String departmentId) {
        try {
            log.info("Starting to update modules for all employees in department: {}", departmentId);

            // Get all employees in the department
            List<EmployeeModel> employees = employeeRepository.findByDepartment(departmentId);

            if (employees.isEmpty()) {
                log.info("No employees found in department: {}", departmentId);
                return;
            }

            // Get new modules from the department
            String newModules = getDepartmentModules(departmentId);

            log.info("Found {} employees in department: {}. New modules: {}",
                    employees.size(), departmentId, newModules);

            int successCount = 0;
            int failureCount = 0;

            // Update modules for each employee
            for (EmployeeModel employee : employees) {
                try {
                    if (employee.getUserId() == null || employee.getUserId().isEmpty()) {
                        log.warn("Employee {} has no Zitadel userId, skipping modules update", employee.getEmployeeId());
                        continue;
                    }

                    log.debug("Updating modules for employee: {}, userId: {}",
                            employee.getEmployeeId(), employee.getUserId());

                    // Update only modules metadata in Zitadel
                    zitadelUserService.updateUserModulesMetadata(employee.getUserId(), newModules);

                    successCount++;
                    log.debug("Successfully updated modules for employee: {}", employee.getEmployeeId());

                } catch (Exception e) {
                    failureCount++;
                    log.error("Failed to update modules for employee: {}", employee.getEmployeeId(), e);
                }
            }

            log.info("Completed updating modules for department: {}. Success: {}, Failures: {}",
                    departmentId, successCount, failureCount);

        } catch (Exception e) {
            log.error("Failed to update modules for employees in department: {}", departmentId, e);
        }
    }

    /**
     * Get department modules as a comma-separated string
     * @param departmentId The department ID to check
     * @return Comma-separated string of module names, or default modules if none found
     */
    public String getDepartmentModules(String departmentId) {
        if (departmentId == null || departmentId.isEmpty()) {
            log.info("No department provided, returning empty modules array: []");
            return "[]"; // Empty array when no department
        }

        try {
            DepartmentModel department = getDepartmentById(departmentId);
            if (department != null && department.getAssignedModules() != null && !department.getAssignedModules().isEmpty()) {
                // Get module IDs and format as JSON array string
                String modules = department.getAssignedModules().stream()
                        .map(module -> "\"" + module.getModuleId() + "\"")
                        .filter(name -> name != null && !name.trim().isEmpty())
                        .collect(Collectors.joining(","));

                if (!modules.isEmpty()) {
                    String jsonArrayString = "[" + modules + "]";
                    log.info("Found {} modules for department {}: {}",
                            department.getAssignedModules().size(), departmentId, jsonArrayString);
                    log.info("Department {} has modules: {}", departmentId,
                            department.getAssignedModules().stream()
                                    .map(m -> m.getModuleId() + ":" + m.getModuleName())
                                    .collect(Collectors.joining(", ")));
                    return jsonArrayString;
                } else {
                    log.info("Department {} has no valid module names, returning empty array", departmentId);
                    return "[]";
                }
            } else {
                log.info("Department {} has no assigned modules, returning empty array", departmentId);
                return "[]";
            }
        } catch (Exception e) {
            log.warn("Failed to fetch department modules for departmentId: {}, returning empty array", departmentId, e);
            return "[]";
        }
    }

}
