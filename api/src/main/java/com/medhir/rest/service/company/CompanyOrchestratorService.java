package com.medhir.rest.service.company;

import com.medhir.rest.config.rbac.MasterModulesConfig;
import com.medhir.rest.config.rbac.MasterModulesLoader;
import com.medhir.rest.dto.company.CompanyHeadDetailsDTO;
import com.medhir.rest.dto.company.CreateCompanyWithHeadRequest;
import com.medhir.rest.dto.rbac.SimpleModule;
import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.company.CompanyModel;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.model.rbac.FeaturePermission;
import com.medhir.rest.model.rbac.ModulePermission;
import com.medhir.rest.model.rbac.SubFeaturePermission;
import com.medhir.rest.model.settings.DepartmentModel;
import com.medhir.rest.model.settings.DesignationModel;
import com.medhir.rest.repository.company.CompanyRepository;
import com.medhir.rest.service.employee.EmployeeService;
import com.medhir.rest.service.settings.DepartmentService;
import com.medhir.rest.service.settings.DesignationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CompanyOrchestratorService {

    private final CompanyService companyService;
    private final EmployeeService employeeService;
    private final DepartmentService departmentService;
    private final DesignationService designationService;
    private final MasterModulesLoader masterModulesLoader;
    private final CompanyRepository companyRepository;


        public CompanyModel createCompanyWithHead(CreateCompanyWithHeadRequest request) {
            var companyDto = request.getCompany();
            var headsDto = request.getCompanyHeads();

            List<ModulePermission> modulePermissions = mapMasterModulesToPermissions(
                    masterModulesLoader.getConfig().getModules()
            );

            CompanyModel company = null;
            DepartmentModel department = null;
            DesignationModel designation = null;

            try {
                // 1. Create company
                company = new CompanyModel();
                company.setName(companyDto.getName());
                company.setEmail(companyDto.getEmail());
                company.setPhone(companyDto.getPhone());
                company.setGst(companyDto.getGst());
                company.setRegAdd(companyDto.getRegAdd());
                company.setPrefixForEmpID(companyDto.getPrefixForEmpID());
                company.setColorCode(companyDto.getColorCode());
                company.setAssignedModules(modulePermissions);
                company = companyService.createCompany(company);
                log.info("Company created with ID: {}", company.getCompanyId());

                // 2. Create department
                department = new DepartmentModel();
                department.setCompanyId(company.getCompanyId());
                department.setName("Company");
                department.setWeeklyHolidays(List.of("Sunday"));

                List<SimpleModule> allModules = masterModulesLoader.getConfig().getModules().stream()
                        .map(m -> new SimpleModule(m.getModuleId(), m.getModuleName()))
                        .toList();
                department.setAssignedModules(allModules);
                department = departmentService.createDepartment(department);
                log.info("Department created with ID: {}", department.getDepartmentId());

                // 3. Create designation
                designation = new DesignationModel();
                designation.setName("Company Head");
                designation.setDepartment(department.getDepartmentId());
                designation.setAdmin(true);
                designation.setManager(true);
                designation = designationService.createDesignation(designation);
                log.info("Designation created with ID: {}", designation.getDesignationId());

                LocalDate joiningDate = LocalDate.now(ZoneId.of("Asia/Kolkata"));

                // 4. Create company head employees
                Set<String> headEmployeeIds = new HashSet<>();
                for (CompanyHeadDetailsDTO headDto : headsDto) {
                    try {
                        log.info("Creating head employee: {}", headDto.getEmail());

                        EmployeeModel headEmployee = employeeService.createCompanyHeadEmployee(
                                company.getCompanyId(),
                                department.getDepartmentId(),
                                designation.getDesignationId(),
                                headDto.getFirstName(),
                                headDto.getMiddleName(),
                                headDto.getLastName(),
                                headDto.getEmail(),
                                headDto.getPhone(),
                                joiningDate
                        );

                        headEmployeeIds.add(headEmployee.getEmployeeId());
                        log.info("Created employee with ID: {}", headEmployee.getEmployeeId());
                    } catch (Exception e) {
                        log.error("Failed to create employee: {}. Starting cleanup.", headDto.getEmail());
                        throw e;
                    }
                }

                // 5. Update company with head IDs
                company.setCompanyHeadIds(headEmployeeIds);
                CompanyModel updatedCompany = updateCompany(company.getCompanyId(), company);
                log.info("Company updated with head IDs. Final state: {}", updatedCompany.getCompanyId());
                return updatedCompany;

            } catch (Exception e) {
                log.error("Company creation process failed. Cleaning up. Input: {}", request);
                rollbackCompanyCreation(company, department, designation);
                throw e;
            }
        }

        public CompanyModel updateCompany(String companyId, CompanyModel company) {
        Optional<CompanyModel> existingCompanyOpt = companyRepository.findByCompanyId(companyId);
        if (existingCompanyOpt.isEmpty()) {
            throw new ResourceNotFoundException("Company not found with ID: " + companyId);
        }

        CompanyModel existingCompany = existingCompanyOpt.get();

        // Prevent changing companyId
        if (!companyId.equals(existingCompany.getCompanyId())) {
            throw new IllegalArgumentException("Company ID cannot be changed.");
        }

        // Check for unique email
        if (!existingCompany.getEmail().equals(company.getEmail()) &&
                companyRepository.findByEmail(company.getEmail()).isPresent()) {
            throw new DuplicateResourceException("Company with this email already exists: " + company.getEmail());
        }

        // Check for unique phone number
        if (!existingCompany.getPhone().equals(company.getPhone()) &&
                companyRepository.findByPhone(company.getPhone()).isPresent()) {
            throw new DuplicateResourceException("Company with phone number already exists: " + company.getPhone());
        }

        // Handle company head changes
        Set<String> oldHeadIds = existingCompany.getCompanyHeadIds() != null ? existingCompany.getCompanyHeadIds() : Set.of();
        Set<String> newHeadIds = company.getCompanyHeadIds() != null ? company.getCompanyHeadIds() : Set.of();

        Set<String> headsToRemove = oldHeadIds.stream()
                .filter(id -> !newHeadIds.contains(id))
                .collect(Collectors.toSet());

        Set<String> headsToAdd = newHeadIds.stream()
                .filter(id -> !oldHeadIds.contains(id))
                .collect(Collectors.toSet());

        // Remove COMPANY_HEAD role from removed heads
        for (String empId : headsToRemove) {
            employeeService.removeRoleFromEmployee(empId, "COMPANY_HEAD");
        }

        // Add COMPANY_HEAD role to new heads
        for (String empId : headsToAdd) {
            employeeService.addRoleToEmployee(empId, "COMPANY_HEAD");
        }

        // Update company fields
        existingCompany.setName(company.getName());
        existingCompany.setEmail(company.getEmail());
        existingCompany.setPhone(company.getPhone());
        existingCompany.setGst(company.getGst());
        existingCompany.setRegAdd(company.getRegAdd());
        existingCompany.setPrefixForEmpID(company.getPrefixForEmpID());
        existingCompany.setColorCode(company.getColorCode());
        existingCompany.setCompanyHeadIds(newHeadIds);

        // Replace assigned modules only if provided (not null)
        if (company.getAssignedModules() != null && !company.getAssignedModules().isEmpty()) {
            existingCompany.setAssignedModules(company.getAssignedModules());
        }

        return companyRepository.save(existingCompany);
    }



    public static List<ModulePermission> mapMasterModulesToPermissions(List<MasterModulesConfig.Module> masterModules) {
        return masterModules.stream().map(module -> {
            List<FeaturePermission> featurePermissions = Optional.ofNullable(module.getFeatures())
                    .orElse(Collections.emptyList())
                    .stream()
                    .map(feature -> {
                        List<SubFeaturePermission> subFeaturePermissions = Optional.ofNullable(feature.getSubFeatures())
                                .orElse(Collections.emptyList())
                                .stream()
                                .map(sub -> new SubFeaturePermission(
                                        sub.getSubFeatureId(),
                                        sub.getSubFeatureName(),
                                        sub.getActions()
                                ))
                                .toList();

                        return new FeaturePermission(
                                feature.getFeatureId(),
                                feature.getFeatureName(),
                                subFeaturePermissions
                        );
                    })
                    .toList();

            return new ModulePermission(
                    module.getModuleId(),
                    module.getModuleName(),
                    featurePermissions
            );
        }).toList();
    }


    private void rollbackCompanyCreation(CompanyModel company, DepartmentModel department, DesignationModel designation) {
            try {
                if (designation != null) {
                    designationService.deleteDesignation(designation.getDesignationId());
                    log.warn("Rolled back designation: {}", designation.getDesignationId());
                }
                if (department != null) {
                    departmentService.deleteDepartment(department.getDepartmentId());
                    log.warn("Rolled back department: {}", department.getDepartmentId());
                }
                if (company != null) {
                    companyService.deleteCompany(company.getCompanyId());
                    log.warn("Rolled back company: {}", company.getCompanyId());
                }
            } catch (Exception rollbackEx) {
                log.error("Rollback failed partially. Manual cleanup may be needed.");
            }
        }

    }
