package com.medhir.rest.service.employee;

import com.medhir.rest.dto.*;
import com.medhir.rest.dto.zitadel.HumanUserRequest;
import com.medhir.rest.event.DepartmentModulesUpdatedEvent;
import com.medhir.rest.exception.BadRequestException;
import com.medhir.rest.exception.PermissionDeniedException;
import com.medhir.rest.mapper.zitadel.ZitadelUserMapper;
import com.medhir.rest.service.auth.EmployeeAuthService;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.exception.DuplicateResourceException;
import com.medhir.rest.exception.ResourceNotFoundException;
import com.medhir.rest.model.company.CompanyModel;
import com.medhir.rest.model.ModuleModel;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.repository.ModuleRepository;
import com.medhir.rest.model.settings.DepartmentModel;
import com.medhir.rest.service.auth.JwtService;
import com.medhir.rest.service.company.CompanyService;
import com.medhir.rest.service.settings.DepartmentService;
import com.medhir.rest.model.settings.DesignationModel;
import com.medhir.rest.service.settings.DesignationService;
import com.medhir.rest.model.settings.LeaveTypeModel;
import com.medhir.rest.service.settings.LeaveTypeService;
import com.medhir.rest.model.settings.LeavePolicyModel;
import com.medhir.rest.service.settings.LeavePolicyService;
import com.medhir.rest.service.zitadel.ZitadelUserService;
import com.medhir.rest.utils.GeneratedId;
import com.medhir.rest.utils.MinioService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.AccessDeniedException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.Map;
import com.medhir.rest.dto.EmployeeDTO;
import com.medhir.rest.mapper.employee.EmployeeMapper;
import com.medhir.rest.repository.settings.DesignationRepository;


@Service
@Slf4j
public class EmployeeService {

//    @Value("${auth.service.url}")
//    String authServiceUrl;
    @Value("${zitadel.projectId}")
    String projectId;

    @Autowired
    private EmployeeRepository employeeRepository;
    @Autowired
    private DesignationRepository designationRepository;

    @Autowired
    private MinioService minioService;
    @Autowired
    private GeneratedId generatedId;
    @Autowired
    private CompanyService companyService;
    @Autowired
    ModuleRepository moduleRepository;
    @Autowired
    private DesignationService designationService;
    @Autowired
    private DepartmentService departmentService;
    @Autowired
    private EmployeeAuthService employeeAuthService;
    @Autowired
    private LeavePolicyService leavePolicyService;
    @Autowired
    private LeaveTypeService leaveTypeService;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ZitadelUserService zitadelUserService;

    // Create Employee
    public EmployeeWithLeaveDetailsDTO createEmployee(EmployeeDTO employeeDTO,
                                                      MultipartFile profileImage,
                                                      MultipartFile aadharImage,
                                                      MultipartFile panImage,
                                                      MultipartFile passportImage,
                                                      MultipartFile drivingLicenseImage,
                                                      MultipartFile voterIdImage,
                                                      MultipartFile passbookImage) {

        EmployeeModel employee = EmployeeMapper.toEmployeeModel(employeeDTO);

        employee.setEmployeeId(generateEmployeeId(employee.getCompanyId()));

        if (employeeRepository.findByEmployeeId(employee.getEmployeeId()).isPresent()) {
            throw new DuplicateResourceException("Employee ID already exists: " + employee.getEmployeeId());
        }
        if (employee.getEmailPersonal() != null) {
            if (employeeRepository.findByEmailPersonal(employee.getEmailPersonal()).isPresent()) {
                throw new DuplicateResourceException("Employee with this email already exists: " + employee.getEmailPersonal());
            }
        }

        if (employeeRepository.findByPhone(employee.getPhone()).isPresent()) {
            throw new DuplicateResourceException("Employee with this Phone number already exists : " + employee.getPhone());
        }

        // Set roles based on designation (will be updated after designation is set)
        employee.setRoles(Set.of("EMPLOYEE"));

        if ((employee.getDepartment() == null || employee.getDepartment().isEmpty()) &&
                (employee.getDesignation() != null && !employee.getDesignation().isEmpty())) {
            throw new BadRequestException("Department must be provided when a designation is specified.");
        }

        if (employee.getDepartment() != null && !employee.getDepartment().isEmpty()) {

            DepartmentModel department = departmentService.getDepartmentById(employee.getDepartment());

            if (department != null) {

                if (department.getLeavePolicy() != null && !department.getLeavePolicy().isEmpty()) {
                    employee.setLeavePolicyId(department.getLeavePolicy());
                }

                if (employee.getDesignation() != null && !employee.getDesignation().isEmpty()) {
                    DesignationModel designation = designationService.getDesignationById(employee.getDesignation());

                    if (designation == null) {
                        throw new BadRequestException("Designation not found: " + employee.getDesignation());
                    }

                    if (!designation.getDepartment().equals(department.getDepartmentId())) {
                        throw new BadRequestException("The given designation does not belong to the selected department.");
                    }
                }
            }
        }

        List<String> nameParts = new ArrayList<>();
        if (employee.getFirstName() != null && !employee.getFirstName().trim().isEmpty()) {
            nameParts.add(employee.getFirstName().trim());
        }
        if (employee.getMiddleName() != null && !employee.getMiddleName().trim().isEmpty()) {
            nameParts.add(employee.getMiddleName().trim());
        }
        if (employee.getLastName() != null && !employee.getLastName().trim().isEmpty()) {
            nameParts.add(employee.getLastName().trim());
        }

        employee.setName(String.join(" ", nameParts));

        // Generate image URLs only after validation passes
        if (profileImage != null) {
            employee.setEmployeeImgUrl(minioService.uploadProfileImage(profileImage, employee.getEmployeeId()));
        }
        if (aadharImage != null) {
            employee.getIdProofs()
                    .setAadharImgUrl(minioService.uploadDocumentsImg(aadharImage, employee.getEmployeeId()));
        }
        if (panImage != null) {
            employee.getIdProofs()
                    .setPancardImgUrl(minioService.uploadDocumentsImg(panImage, employee.getEmployeeId()));
        }
        if (passportImage != null) {
            employee.getIdProofs()
                    .setPassportImgUrl(minioService.uploadDocumentsImg(passportImage, employee.getEmployeeId()));
        }
        if (drivingLicenseImage != null) {
            employee.getIdProofs().setDrivingLicenseImgUrl(
                    minioService.uploadDocumentsImg(drivingLicenseImage, employee.getEmployeeId()));
        }
        if (voterIdImage != null) {
            employee.getIdProofs()
                    .setVoterIdImgUrl(minioService.uploadDocumentsImg(voterIdImage, employee.getEmployeeId()));
        }
        if (passbookImage != null) {
            employee.getBankDetails()
                    .setPassbookImgUrl(minioService.uploadDocumentsImg(passbookImage, employee.getEmployeeId()));
        }

        EmployeeModel savedEmployee = employeeRepository.save(employee);

        // Update roles based on designation
        if (savedEmployee.getDesignation() != null && !savedEmployee.getDesignation().isEmpty()) {
            Set<String> designationRoles = new HashSet<>(getDesignationBasedRoles(savedEmployee.getDesignation()));
            savedEmployee.setRoles(designationRoles);
            savedEmployee = employeeRepository.save(savedEmployee); // Save updated roles
        }

        // Update reporting manager's assignTo list if a reporting manager is set
        if (savedEmployee.getReportingManager() != null && !savedEmployee.getReportingManager().isEmpty()) {
            updateManagerAssignTo(savedEmployee.getReportingManager());
        }

        try {
            // Username = employeeId (already generated and saved)
            String username = savedEmployee.getEmployeeId();
            if (username == null || username.isEmpty()) {
                throw new IllegalArgumentException("Employee ID cannot be empty for Zitadel username");
            }
            if (username.length() > 200) {
                username = username.substring(0, 200); // truncate if too long
            }
            username = username.replaceAll("[^a-zA-Z0-9_.-]", ""); // safe characters

            // Full name
            String firstName = savedEmployee.getFirstName();
            String lastName = ((savedEmployee.getMiddleName() != null ? savedEmployee.getMiddleName() + " " : "")
                    + (savedEmployee.getLastName() != null ? savedEmployee.getLastName() : "")).trim();

            // Gender
            String gender = savedEmployee.getGender();

            // Email
            String email = savedEmployee.getEmailPersonal();

            // Phone
            String phone = "+91" + savedEmployee.getPhone();

            // Initial password = first 3 chars of firstName + "@" + last 4 digits of phone
            String prefix = firstName.length() >= 3 ? firstName.substring(0, 3) : firstName;
            prefix = prefix.substring(0, 1).toUpperCase() + prefix.substring(1).toLowerCase();
            String last4 = savedEmployee.getPhone().substring(savedEmployee.getPhone().length() - 4);
            String initialPassword = prefix + "@" + last4;

            // Create the Zitadel request directly (same approach as company head)
            HumanUserRequest zitadelRequest = HumanUserRequest.builder()
                    .profile(HumanUserRequest.Profile.builder()
                            .firstName(firstName)
                            .lastName(lastName)
                            .gender(gender)
                            .build())
                    .email(HumanUserRequest.Email.builder()
                            .email(email)
                            .emailVerified(true)
                            .build())
                    .phone(HumanUserRequest.Phone.builder()
                            .phone(phone)
                            .phoneVerified(true)
                            .build())
                    .initialPassword(initialPassword)
                    .userName(username)
                    .build();

            // Create the user in ZITADEL
            String userId = zitadelUserService.createHumanUser(
                    zitadelRequest.getProfile().getFirstName(),
                    zitadelRequest.getProfile().getLastName(),
                    zitadelRequest.getProfile().getGender(),
                    zitadelRequest.getEmail().getEmail(),
                    true, // emailVerified - hardcode to true for employees
                    zitadelRequest.getPhone().getPhone(),
                    true, // phoneVerified - hardcode to true for employees
                    zitadelRequest.getInitialPassword(),
                    zitadelRequest.getUserName()
            );

            savedEmployee.setUserId(userId);
            savedEmployee = employeeRepository.save(savedEmployee); // overwrite with userId

            // Assign roles based on designation
            List<String> rolesToAssign = getDesignationBasedRoles(savedEmployee.getDesignation());
            log.info("Normal Employee - Roles to assign: {} for employeeId: {}", rolesToAssign, savedEmployee.getEmployeeId());
            log.info("Normal Employee - Zitadel userId: {}, orgId: {}", savedEmployee.getUserId(), projectId);
            
            try {
                zitadelUserService.assignUserRoles(savedEmployee.getUserId(), projectId, rolesToAssign.toArray(new String[0]));
                log.info("Normal Employee - Successfully assigned roles in Zitadel for userId: {}", savedEmployee.getUserId());
            } catch (Exception e) {
                log.error("Normal Employee - Failed to assign roles in Zitadel for userId: {}", savedEmployee.getUserId(), e);
            }

            // Add company metadata
            Map<String, String> metadata = new HashMap<>();
            metadata.put("companyId", savedEmployee.getCompanyId() != null ? savedEmployee.getCompanyId() : "COMP123");
            metadata.put("companyName", getCompanyName(savedEmployee.getCompanyId()));
            metadata.put("employeeId",savedEmployee.getEmployeeId());
            metadata.put("employeeName",savedEmployee.getName());
            metadata.put("modules", getDepartmentModules(savedEmployee.getDepartment())); // Dynamic modules from department
            metadata.put("companyColorCode", getCompanyColorCode(savedEmployee.getCompanyId()));
//            metadata.put("role", "EMPLOYEE");
            
            log.info("Normal Employee - Metadata to set: {} for userId: {}", metadata, userId);
            log.info("Normal Employee - Company ID: {}, Company Name: {}, Color Code: {}, Department: {}", 
                    savedEmployee.getCompanyId(), getCompanyName(savedEmployee.getCompanyId()), 
                    getCompanyColorCode(savedEmployee.getCompanyId()), savedEmployee.getDepartment());
            log.info("Normal Employee - Modules format: {} (type: {})", 
                    getDepartmentModules(savedEmployee.getDepartment()), 
                    getDepartmentModules(savedEmployee.getDepartment()).getClass().getSimpleName());
            
            try {
                zitadelUserService.updateUserMetadata(userId, metadata);
                log.info("Normal Employee - Successfully set metadata in Zitadel for userId: {}", userId);
            } catch (Exception e) {
                log.error("Normal Employee - Failed to set metadata in Zitadel for userId: {}", userId, e);
            }

            log.info("Zitadel user created: {}", userId);

        } catch (Exception e) {
            log.error("Failed to create Zitadel user for employeeId={}", savedEmployee.getEmployeeId(), e);
        }

        // Create response DTO with leave details
        EmployeeWithLeaveDetailsDTO response = EmployeeMapper.toEmployeeWithLeaveDetailsDTO(savedEmployee);

        // Populate leave policy and type names
        if (savedEmployee.getLeavePolicyId() != null) {
            try {
                LeavePolicyModel leavePolicy = leavePolicyService.getLeavePolicyById(savedEmployee.getLeavePolicyId());
                response.setLeavePolicyName(leavePolicy.getName());

                // Get all leave type names and IDs from the policy
                List<String> leaveTypeNames = new ArrayList<>();
                List<String> leaveTypeIds = new ArrayList<>();

                leavePolicy.getLeaveAllocations().forEach(allocation -> {
                    try {
                        LeaveTypeModel leaveType = leaveTypeService.getLeaveTypeById(allocation.getLeaveTypeId());
                        leaveTypeNames.add(leaveType.getLeaveTypeName());
                        leaveTypeIds.add(leaveType.getLeaveTypeId());
                    } catch (Exception e) {
                        // Skip if leave type not found
                    }
                });

                response.setLeaveTypeNames(leaveTypeNames);
                response.setLeaveTypeIds(leaveTypeIds);
            } catch (Exception e) {
                // If leave policy not found, leave names and IDs as null
            }
        }

        return response;
    }

    public EmployeeModel createCompanyHeadEmployee(
            String companyId,
            String departmentId,
            String designationId,
            String firstName,
            String middleName,
            String lastName,
            String email,
            String phone,
            LocalDate joiningDate
    ) {
        EmployeeModel employee = new EmployeeModel();
        employee.setCompanyId(companyId);
        employee.setDepartment(departmentId);
        employee.setDesignation(designationId);
        employee.setFirstName(firstName);
        employee.setMiddleName(middleName);
        employee.setLastName(lastName);
        employee.setEmailPersonal(email);
        employee.setPhone(phone);
        employee.setJoiningDate(joiningDate);
        String employeeId= generateAdminsId(companyId);
        employee.setEmployeeId(employeeId);
        employee.setReportingManager(employeeId);

        if (employeeRepository.findByEmployeeId(employee.getEmployeeId()).isPresent()) {
            throw new DuplicateResourceException("Employee ID already exists: " + employee.getEmployeeId());
        }

        if (employeeRepository.findByEmailPersonal(email).isPresent()) {
            throw new DuplicateResourceException("Employee with this email already exists: " + email);
        }

        if (employeeRepository.findByPhone(phone).isPresent()) {
            throw new DuplicateResourceException("Employee with this phone number already exists: " + phone);
        }

        // Full name
        List<String> nameParts = new ArrayList<>();
        if (firstName != null && !firstName.trim().isEmpty()) {
            nameParts.add(firstName.trim());
        }
        if (middleName != null && !middleName.trim().isEmpty()) {
            nameParts.add(middleName.trim());
        }
        if (lastName != null && !lastName.trim().isEmpty()) {
            nameParts.add(lastName.trim());
        }
        employee.setName(String.join(" ", nameParts));

        // Mark role as COMPANY_HEAD and designation-based roles
        Set<String> roles = new HashSet<>();
        roles.add("COMPANY_HEAD");
        roles.add("EMPLOYEE");
        
        // Add designation-based roles if designation is set
        if (designationId != null && !designationId.isEmpty()) {
            roles.addAll(getDesignationBasedRoles(designationId));
        }
        
        employee.setRoles(roles);

        // Save
        EmployeeModel saved = employeeRepository.save(employee);

        // Register user in ZITADEL with COMPANY_HEAD and EMPLOYEE roles
        try {
            // Username = employeeId
            String username = saved.getEmployeeId();
            if (username == null || username.isEmpty()) {
                throw new IllegalArgumentException("Employee ID cannot be empty for Zitadel username");
            }
            if (username.length() > 200) {
                username = username.substring(0, 200); // truncate if too long
            }
            username = username.replaceAll("[^a-zA-Z0-9_.-]", ""); // safe characters

            // Full name
             firstName = saved.getFirstName();
             lastName = ((saved.getMiddleName() != null ? saved.getMiddleName() + " " : "")
                    + (saved.getLastName() != null ? saved.getLastName() : "")).trim();

            // Gender
            String gender = saved.getGender();

            // Email
             email = saved.getEmailPersonal();

            // Phone
             phone = "+91" + saved.getPhone();

            // Initial password = first 3 chars of firstName + "@" + last 4 digits of phone
            String prefix = firstName.length() >= 3 ? firstName.substring(0, 3) : firstName;
            prefix = prefix.substring(0, 1).toUpperCase() + prefix.substring(1).toLowerCase();
            String last4 = saved.getPhone().substring(saved.getPhone().length() - 4);
            String initialPassword = prefix + "@" + last4;

            // Create the Zitadel request directly
            HumanUserRequest zitadelRequest = HumanUserRequest.builder()
                    .profile(HumanUserRequest.Profile.builder()
                            .firstName(firstName)
                            .lastName(lastName)
                            .gender(gender)
                            .build())
                    .email(HumanUserRequest.Email.builder()
                            .email(email)
                            .emailVerified(true)
                            .build())
                    .phone(HumanUserRequest.Phone.builder()
                            .phone(phone)
                            .phoneVerified(true)
                            .build())
                    .initialPassword(initialPassword)
                    .userName(username)
                    .build();

            // Create the user in ZITADEL
            String userId = zitadelUserService.createHumanUser(
                    zitadelRequest.getProfile().getFirstName(),
                    zitadelRequest.getProfile().getLastName(),
                    zitadelRequest.getProfile().getGender(),
                    zitadelRequest.getEmail().getEmail(),
                    true, // emailVerified - hardcode to true for company head
                    zitadelRequest.getPhone().getPhone(),
                    true, // phoneVerified - hardcode to true for company head
                    zitadelRequest.getInitialPassword(),
                    zitadelRequest.getUserName()
            );

            // Update saved employee with ZITADEL userId
            saved.setUserId(userId);
            saved = employeeRepository.save(saved);

            // Assign roles based on designation (including COMPANY_HEAD)
            List<String> rolesToAssign = getDesignationBasedRoles(saved.getDesignation());
            rolesToAssign.add("COMPANY_HEAD"); // Always add COMPANY_HEAD role
            log.info("Company Head - Roles to assign: {} for employeeId: {}", rolesToAssign, saved.getEmployeeId());
            log.info("Company Head - Zitadel userId: {}, orgId: {}", saved.getUserId(), projectId);
            
            try {
                zitadelUserService.assignUserRoles(saved.getUserId(), projectId, rolesToAssign.toArray(new String[0]));
                log.info("Company Head - Successfully assigned roles in Zitadel for userId: {}", saved.getUserId());
            } catch (Exception e) {
                log.error("Company Head - Failed to assign roles in Zitadel for userId: {}", saved.getUserId(), e);
            }

            // Add company metadata
            Map<String, String> metadata = new HashMap<>();
            metadata.put("companyId", companyId);
            metadata.put("companyName", getCompanyName(companyId));
            metadata.put("employeeId",saved.getEmployeeId());
            metadata.put("employeeName",saved.getName());
            metadata.put("modules", getDepartmentModules(departmentId)); // Dynamic modules from department
            metadata.put("companyColorCode", getCompanyColorCode(companyId));
//            metadata.put("role", "COMPANY_HEAD");
            
            log.info("Company Head - Metadata to set: {} for userId: {}", metadata, userId);
            log.info("Company Head - Company ID: {}, Company Name: {}, Color Code: {}, Department: {}", 
                    companyId, getCompanyName(companyId), getCompanyColorCode(companyId), departmentId);
            log.info("Company Head - Modules format: {} (type: {})", 
                    getDepartmentModules(departmentId), 
                    getDepartmentModules(departmentId).getClass().getSimpleName());
            
            try {
                zitadelUserService.updateUserMetadata(userId, metadata);
                log.info("Company Head - Successfully set metadata in Zitadel for userId: {}", userId);
            } catch (Exception e) {
                log.error("Company Head - Failed to set metadata in Zitadel for userId: {}", userId, e);
            }

            log.info("ZITADEL user created for company head: {} with userId: {}", saved.getEmployeeId(), userId);

        } catch (Exception e) {
            log.error("Failed to create ZITADEL user for company head employeeId={}", saved.getEmployeeId(), e);
        }


        return saved;
    }

    // Get All Employees
    public List<EmployeeWithLeaveDetailsDTO> getAllEmployees() {
        List<EmployeeModel> employees = employeeRepository.findAll();

        Set<String> departmentIds = employees.stream()
                .map(EmployeeModel::getDepartment)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toSet());

        Set<String> designationIds = employees.stream()
                .map(EmployeeModel::getDesignation)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toSet());

        Set<String> leavePolicyIds = employees.stream()
                .map(EmployeeModel::getLeavePolicyId)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toSet());

        Map<String, String> departmentNameMap = departmentService.getDepartmentsByIds(departmentIds).stream()
                .collect(Collectors.toMap(DepartmentModel::getDepartmentId, DepartmentModel::getName));

        Map<String, String> designationNameMap = designationService.getDesignationsByIds(designationIds).stream()
                .collect(Collectors.toMap(DesignationModel::getDesignationId, DesignationModel::getName));

        Map<String, LeavePolicyModel> leavePolicyMap = leavePolicyService.getLeavePoliciesByIds(leavePolicyIds).stream()
                .collect(Collectors.toMap(LeavePolicyModel::getLeavePolicyId, lp -> lp));

        Set<String> leaveTypeIds = leavePolicyMap.values().stream()
                .flatMap(lp -> lp.getLeaveAllocations().stream())
                .map(LeavePolicyModel.LeaveAllocation::getLeaveTypeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<String, String> leaveTypeNameMap = leaveTypeService.getLeaveTypesByIds(leaveTypeIds).stream()
                .collect(Collectors.toMap(LeaveTypeModel::getLeaveTypeId, LeaveTypeModel::getLeaveTypeName));

        return employees.stream().map(employee -> {
            EmployeeWithLeaveDetailsDTO dto = new EmployeeWithLeaveDetailsDTO(employee);

            // Department name
            dto.setDepartmentName(
                    departmentNameMap.getOrDefault(employee.getDepartment(), employee.getDepartment())
            );

            // Designation name
            dto.setDesignationName(
                    designationNameMap.getOrDefault(employee.getDesignation(), employee.getDesignation())
            );

            // Leave policy & leave types
            if (employee.getLeavePolicyId() != null && !employee.getLeavePolicyId().isEmpty()) {
                LeavePolicyModel leavePolicy = leavePolicyMap.get(employee.getLeavePolicyId());
                if (leavePolicy != null) {
                    dto.setLeavePolicyName(leavePolicy.getName());

                    List<String> leaveTypeNames = new ArrayList<>();
                    List<String> leaveTypeIdList = new ArrayList<>();
                    for (LeavePolicyModel.LeaveAllocation allocation : leavePolicy.getLeaveAllocations()) {
                        String leaveTypeId = allocation.getLeaveTypeId();
                        String leaveTypeName = leaveTypeNameMap.get(leaveTypeId);
                        if (leaveTypeName != null) {
                            leaveTypeNames.add(leaveTypeName);
                            leaveTypeIdList.add(leaveTypeId);
                        }
                    }
                    dto.setLeaveTypeNames(leaveTypeNames);
                    dto.setLeaveTypeIds(leaveTypeIdList);
                }
            }

            return dto;
        }).collect(Collectors.toList());
    }

    // Get All Employees with minimal fields (name and employeeId)
    public List<Map<String, String>> getAllEmployeesMinimal() {
        List<EmployeeModel> employees = employeeRepository.findAll();
        return employees.stream()
                .map(employee -> Map.of(
                        "name", employee.getName(),
                        "employeeId", employee.getEmployeeId()))
                .collect(Collectors.toList());
    }

    // Get All Employees by Company ID
    public List<EmployeeWithLeaveDetailsDTO> getEmployeesByCompanyId(String companyId) {
        List<EmployeeModel> employees = employeeRepository.findByCompanyId(companyId);
        return employees.stream().map(employee -> {
            EmployeeWithLeaveDetailsDTO dto = EmployeeMapper.toEmployeeWithLeaveDetailsDTO(employee);

            // Get department name
            try {
                if (employee.getDepartment() != null && !employee.getDepartment().isEmpty()) {
                    dto.setDepartmentName(departmentService.getDepartmentById(employee.getDepartment()).getName());
                }
            } catch (Exception e) {
                dto.setDepartmentName(employee.getDepartment());
            }

            // Get designation name
            try {
                Optional<DesignationModel> designation = Optional
                        .ofNullable(designationService.getDesignationById(employee.getDesignation()));
                designation.ifPresent(d -> dto.setDesignationName(d.getName()));
                if (designation.isEmpty()) {
                    dto.setDesignationName(employee.getDesignation());
                }
            } catch (Exception e) {
                dto.setDesignationName(employee.getDesignation());
            }

            // Get leave policy name if available
            if (employee.getLeavePolicyId() != null) {
                try {
                    LeavePolicyModel leavePolicy = leavePolicyService.getLeavePolicyById(employee.getLeavePolicyId());
                    dto.setLeavePolicyName(leavePolicy.getName());

                    // Get all leave type names and IDs from the policy
                    List<String> leaveTypeNames = new ArrayList<>();
                    List<String> leaveTypeIds = new ArrayList<>();

                    leavePolicy.getLeaveAllocations().forEach(allocation -> {
                        try {
                            LeaveTypeModel leaveType = leaveTypeService.getLeaveTypeById(allocation.getLeaveTypeId());
                            leaveTypeNames.add(leaveType.getLeaveTypeName());
                            leaveTypeIds.add(leaveType.getLeaveTypeId());
                        } catch (Exception e) {
                            // Skip if leave type not found
                        }
                    });

                    dto.setLeaveTypeNames(leaveTypeNames);
                    dto.setLeaveTypeIds(leaveTypeIds);
                } catch (Exception e) {
                    // If leave policy not found, leave names and IDs as null
                }
            }

            return dto;
        }).collect(Collectors.toList());
    }

    // Get Employee By EmployeeId
    public Optional<EmployeeWithLeaveDetailsDTO> getEmployeeById(String employeeId) {
        return employeeRepository.findByEmployeeId(employeeId).map(employee -> {
            EmployeeWithLeaveDetailsDTO dto = EmployeeMapper.toEmployeeWithLeaveDetailsDTO(employee);

            // Get department name
            try {
                if (employee.getDepartment() != null && !employee.getDepartment().isEmpty()) {
                    dto.setDepartmentName(departmentService.getDepartmentById(employee.getDepartment()).getName());
                }
            } catch (Exception e) {
                dto.setDepartmentName(employee.getDepartment());
            }

            // Get designation name
            try {
                Optional<DesignationModel> designation = Optional
                        .ofNullable(designationService.getDesignationById(employee.getDesignation()));
                designation.ifPresent(d -> dto.setDesignationName(d.getName()));
                if (designation.isEmpty()) {
                    dto.setDesignationName(employee.getDesignation());
                }
            } catch (Exception e) {
                dto.setDesignationName(employee.getDesignation());
            }

            // Get leave policy name if available
            if (employee.getLeavePolicyId() != null) {
                try {
                    LeavePolicyModel leavePolicy = leavePolicyService.getLeavePolicyById(employee.getLeavePolicyId());
                    dto.setLeavePolicyName(leavePolicy.getName());

                    // Get all leave type names and IDs from the policy
                    List<String> leaveTypeNames = new ArrayList<>();
                    List<String> leaveTypeIds = new ArrayList<>();

                    leavePolicy.getLeaveAllocations().forEach(allocation -> {
                        try {
                            LeaveTypeModel leaveType = leaveTypeService.getLeaveTypeById(allocation.getLeaveTypeId());
                            leaveTypeNames.add(leaveType.getLeaveTypeName());
                            leaveTypeIds.add(leaveType.getLeaveTypeId());
                        } catch (Exception e) {
                            // Skip if leave type not found
                        }
                    });

                    dto.setLeaveTypeNames(leaveTypeNames);
                    dto.setLeaveTypeIds(leaveTypeIds);
                } catch (Exception e) {
                    // If leave policy not found, leave names and IDs as null
                }
            }

            return dto;
        });
    }

    // Get Employees by Manager
    public List<ManagerEmployeeDTO> getEmployeesByManager(String managerId) {
        List<EmployeeModel> employees = employeeRepository.findByReportingManager(managerId);

        return employees.stream()
                .map(employee -> {
                    ManagerEmployeeDTO dto = new ManagerEmployeeDTO();
                    dto.setEmployeeId(employee.getEmployeeId());
                    dto.setName(employee.getName());
                    dto.setFathersName(employee.getFathersName());
                    dto.setPhone(employee.getPhone());
                    dto.setEmailOfficial(employee.getEmailOfficial());
                    dto.setJoiningDate(employee.getJoiningDate());
                    dto.setCurrentAddress(employee.getCurrentAddress());
                    dto.setRoles(employee.getRoles());

                    // Get designation name from designation service
                    try {
                        Optional<DesignationModel> designation = Optional
                                .ofNullable(designationService.getDesignationById(employee.getDesignation()));
                        designation.ifPresent(d -> dto.setDesignationName(d.getName()));
                        if (designation.isEmpty()) {
                            dto.setDesignationName(employee.getDesignation());
                        }
                    } catch (Exception e) {
                        dto.setDesignationName(employee.getDesignation());
                    }

                    // Get department name from department service
                    try {
                        if (employee.getDepartment() != null && !employee.getDepartment().isEmpty()) {
                            dto.setDepartmentName(
                                    departmentService.getDepartmentById(employee.getDepartment()).getName());
                        }
                    } catch (Exception e) {
                        dto.setDepartmentName(employee.getDepartment());
                    }

                    return dto;
                })
                .collect(Collectors.toList());
    }

    // Delete Employee by Employee ID
    public void deleteEmployee(String employeeId) {
        Optional<EmployeeModel> employeeOpt = employeeRepository.findByEmployeeId(employeeId);
        if (employeeOpt.isEmpty()) {
            throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
        }

        // Delete the employee
        employeeRepository.delete(employeeOpt.get());
    }

    // Update Employee
    public EmployeeWithLeaveDetailsDTO updateEmployee(String loggedInEmployeeId,String employeeId, EmployeeDTO updatedEmployeeDTO,
                                                      MultipartFile profileImage,
                                                      MultipartFile aadharImage,
                                                      MultipartFile panImage,
                                                      MultipartFile passportImage,
                                                      MultipartFile drivingLicenseImage,
                                                      MultipartFile voterIdImage,
                                                      MultipartFile passbookImage,
                                                      List<String> role) {
        return employeeRepository.findByEmployeeId(employeeId).map(existingEmployee -> {

            Optional<EmployeeModel> employeeIDExists = employeeRepository
                    .findByEmployeeId(updatedEmployeeDTO.getEmployeeId());
            if (employeeIDExists.isPresent() && !employeeIDExists.get().getEmployeeId().equals(employeeId)) {
                throw new DuplicateResourceException("Employee ID already exists: " + updatedEmployeeDTO.getEmployeeId());
            }

            // Allow COMPANY_HEAD to approve their own request
            boolean isSelfUpdate = employeeId.equals(loggedInEmployeeId);
            List<String> roles = role;

            if (isSelfUpdate && !roles.contains("COMPANY_HEAD")) {
                throw new PermissionDeniedException("You are not allowed to update your own details");
            }

            if (updatedEmployeeDTO.getEmailPersonal() != null) {
                Optional<EmployeeModel> emailExists = employeeRepository
                        .findByEmailPersonal(updatedEmployeeDTO.getEmailPersonal());
                if (emailExists.isPresent() && !emailExists.get().getEmployeeId().equals(employeeId)) {
                    throw new DuplicateResourceException(
                            emailExists.get().getEmailPersonal() + " : Email is already in use by another Employee");
                }
            }

            Optional<EmployeeModel> phoneExists = employeeRepository.findByPhone(updatedEmployeeDTO.getPhone());
            if (phoneExists.isPresent() && !phoneExists.get().getEmployeeId().equals(employeeId)) {
                throw new DuplicateResourceException(
                        phoneExists.get().getPhone() + " : Phone number is already in use by another Employee");
            }

            // Store old reporting manager and department for comparison
            String oldReportingManager = existingEmployee.getReportingManager();
            String oldDepartment = existingEmployee.getDepartment();

            StringBuilder fullName = new StringBuilder();

            if (updatedEmployeeDTO.getFirstName() != null && !updatedEmployeeDTO.getFirstName().trim().isEmpty()) {
                fullName.append(updatedEmployeeDTO.getFirstName().trim());
            }

            if (updatedEmployeeDTO.getMiddleName() != null && !updatedEmployeeDTO.getMiddleName().trim().isEmpty()) {
                if (fullName.length() > 0) fullName.append(" ");
                fullName.append(updatedEmployeeDTO.getMiddleName().trim());
            }

            if (updatedEmployeeDTO.getLastName() != null && !updatedEmployeeDTO.getLastName().trim().isEmpty()) {
                if (fullName.length() > 0) fullName.append(" ");
                fullName.append(updatedEmployeeDTO.getLastName().trim());
            }

            updatedEmployeeDTO.setName(fullName.toString());


            // Update basic details
            existingEmployee.setName(updatedEmployeeDTO.getName());
            existingEmployee.setDesignation(updatedEmployeeDTO.getDesignation());
            existingEmployee.setFathersName(updatedEmployeeDTO.getFathersName());
            existingEmployee.setOvertimeEligibile(updatedEmployeeDTO.isOvertimeEligibile());
            existingEmployee.setPfEnrolled(updatedEmployeeDTO.isPfEnrolled());
            existingEmployee.setUanNumber(updatedEmployeeDTO.getUanNumber());
            existingEmployee.setEsicEnrolled(updatedEmployeeDTO.isEsicEnrolled());
            existingEmployee.setEsicNumber(updatedEmployeeDTO.getEsicNumber());
            existingEmployee.setWeeklyOffs(updatedEmployeeDTO.getWeeklyOffs());
            existingEmployee.setEmailPersonal(updatedEmployeeDTO.getEmailPersonal());

            existingEmployee.setEmailOfficial(updatedEmployeeDTO.getEmailOfficial());
            existingEmployee.setPhone(updatedEmployeeDTO.getPhone());
            existingEmployee.setAlternatePhone(updatedEmployeeDTO.getAlternatePhone());
            existingEmployee.setDepartment(updatedEmployeeDTO.getDepartment());
            existingEmployee.setGender(updatedEmployeeDTO.getGender());
            existingEmployee.setReportingManager(updatedEmployeeDTO.getReportingManager());
            existingEmployee.setPermanentAddress(updatedEmployeeDTO.getPermanentAddress());
            existingEmployee.setCurrentAddress(updatedEmployeeDTO.getCurrentAddress());
            existingEmployee.setSalaryDetails(EmployeeMapper.toModel(updatedEmployeeDTO.getSalaryDetails()));
            existingEmployee.setJoiningDate(updatedEmployeeDTO.getJoiningDate());
            existingEmployee.setFirstName(updatedEmployeeDTO.getFirstName());
            existingEmployee.setMiddleName(updatedEmployeeDTO.getMiddleName());
            existingEmployee.setLastName(updatedEmployeeDTO.getLastName());

            // Update leave policy based on department
            if (updatedEmployeeDTO.getDepartment() != null && !updatedEmployeeDTO.getDepartment().isEmpty()) {
                DepartmentModel department = departmentService.getDepartmentById(updatedEmployeeDTO.getDepartment());

                // Only update leave policy if department has one assigned
                if (department.getLeavePolicy() != null) {
                    LeavePolicyModel leavePolicy = leavePolicyService.getLeavePolicyById(department.getLeavePolicy());

                    // Set the leave policy ID
                    existingEmployee.setLeavePolicyId(department.getLeavePolicy());
                } else {
                    // Optionally clear or skip setting the leavePolicyId
                    System.out.println("Department does not have a leave policy assigned.");
                    existingEmployee.setLeavePolicyId(null); // or leave as-is
                }
            }


            // Update Bank Details
            if (updatedEmployeeDTO.getBankDetails() != null) {
                if (existingEmployee.getBankDetails() == null) {
                    existingEmployee.setBankDetails(new EmployeeModel.BankDetails());
                }
                existingEmployee.setBankDetails(EmployeeMapper.toModel(updatedEmployeeDTO.getBankDetails()));
            }

            // Update ID Proofs
            if (updatedEmployeeDTO.getIdProofs() != null) {
                if (existingEmployee.getIdProofs() == null) {
                    existingEmployee.setIdProofs(new EmployeeModel.IdProofs());
                }
                existingEmployee.setIdProofs(EmployeeMapper.toModel(updatedEmployeeDTO.getIdProofs()));
            }

            // Update Salary Details
            if (updatedEmployeeDTO.getSalaryDetails() != null) {
                existingEmployee.setSalaryDetails(EmployeeMapper.toModel(updatedEmployeeDTO.getSalaryDetails()));
            }

            // Preserve existing images or update if a new image is uploaded
            if (profileImage != null) {
                existingEmployee.setEmployeeImgUrl(
                        minioService.uploadProfileImage(profileImage, existingEmployee.getEmployeeId()));
            }

            if (existingEmployee.getIdProofs() == null) {
                existingEmployee.setIdProofs(new EmployeeModel.IdProofs());
            }

            if (aadharImage != null) {
                existingEmployee.getIdProofs().setAadharImgUrl(
                        minioService.uploadDocumentsImg(aadharImage, existingEmployee.getEmployeeId()));
            }

            if (panImage != null) {
                existingEmployee.getIdProofs()
                        .setPancardImgUrl(minioService.uploadDocumentsImg(panImage, existingEmployee.getEmployeeId()));
            }

            if (passportImage != null) {
                existingEmployee.getIdProofs().setPassportImgUrl(
                        minioService.uploadDocumentsImg(passportImage, existingEmployee.getEmployeeId()));
            }

            if (drivingLicenseImage != null) {
                existingEmployee.getIdProofs().setDrivingLicenseImgUrl(
                        minioService.uploadDocumentsImg(drivingLicenseImage, existingEmployee.getEmployeeId()));
            }

            if (voterIdImage != null) {
                existingEmployee.getIdProofs().setVoterIdImgUrl(
                        minioService.uploadDocumentsImg(voterIdImage, existingEmployee.getEmployeeId()));
            }

            if (existingEmployee.getBankDetails() == null) {
                existingEmployee.setBankDetails(new EmployeeModel.BankDetails());
            }

            if (passbookImage != null) {
                existingEmployee.getBankDetails().setPassbookImgUrl(
                        minioService.uploadDocumentsImg(passbookImage, existingEmployee.getEmployeeId()));
            }

            // existingEmployee = setDefaultValues(existingEmployee);

//            // call Attendance Service to update user for face verification
//            updateEmployeeInAttendanceService(existingEmployee);

            EmployeeModel savedEmployee = employeeRepository.save(existingEmployee);

            // Create response DTO with leave details
            EmployeeWithLeaveDetailsDTO response = EmployeeMapper.toEmployeeWithLeaveDetailsDTO(savedEmployee);

            // Populate leave policy and type names
            if (savedEmployee.getLeavePolicyId() != null) {
                try {
                    LeavePolicyModel leavePolicy = leavePolicyService
                            .getLeavePolicyById(savedEmployee.getLeavePolicyId());
                    response.setLeavePolicyName(leavePolicy.getName());

                    // Get all leave type names and IDs from the policy
                    List<String> leaveTypeNames = new ArrayList<>();
                    List<String> leaveTypeIds = new ArrayList<>();

                    leavePolicy.getLeaveAllocations().forEach(allocation -> {
                        try {
                            LeaveTypeModel leaveType = leaveTypeService.getLeaveTypeById(allocation.getLeaveTypeId());
                            leaveTypeNames.add(leaveType.getLeaveTypeName());
                            leaveTypeIds.add(leaveType.getLeaveTypeId());
                        } catch (Exception e) {
                            // Skip if leave type not found
                        }
                    });

                    response.setLeaveTypeNames(leaveTypeNames);
                    response.setLeaveTypeIds(leaveTypeIds);
                } catch (Exception e) {
                    // If leave policy not found, leave names and IDs as null
                }
            }

            // If reporting manager changed, update both old and new manager's assignTo lists
            String newReportingManager = updatedEmployeeDTO.getReportingManager() != null ? updatedEmployeeDTO.getReportingManager() : "";
            if (!newReportingManager.equals(oldReportingManager)) {
                // Update old manager's assignTo list (remove this employee)
                updateManagerAssignTo(oldReportingManager);
                // Update new manager's assignTo list (add this employee)
                updateManagerAssignTo(newReportingManager);
            }

            // If department changed, update modules in Zitadel
            String newDepartment = updatedEmployeeDTO.getDepartment() != null ? updatedEmployeeDTO.getDepartment() : "";
            if (!newDepartment.equals(oldDepartment)) {
                updateEmployeeModulesInZitadel(employeeId, newDepartment);
            }

            return response;
        }).orElseThrow(() -> new ResourceNotFoundException("Employee with ID " + employeeId + " not found"));
    }

    public String generateEmployeeId(String companyId) {
        CompanyModel company = companyService.getCompanyById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));

        String prefix = company.getPrefixForEmpID();

        return generatedId.generateId(prefix, EmployeeModel.class, "employeeId");
    }
    public String generateAdminsId(String companyId) {
        CompanyModel company = companyService.getCompanyById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + companyId));

        String prefix = company.getPrefixForEmpID();

        return generatedId.generateAdminId(prefix, EmployeeModel.class, "employeeId");
    }

    public List<UserCompanyDTO> getEmployeeCompanies(String employeeId) {
        EmployeeModel employee = employeeRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee with ID " + employeeId + " not found"));

        if (employee.getModuleIds() == null || employee.getModuleIds().isEmpty()) {
            return List.of();
        }

        // Get all modules for the employee
        List<ModuleModel> modules = employee.getModuleIds().stream()
                .map(moduleId -> moduleRepository.findByModuleId(moduleId))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();

        // Get unique company IDs from modules
        Set<String> companyIds = modules.stream()
                .filter(module -> module.getCompanyId() != null)
                .map(ModuleModel::getCompanyId)
                .collect(Collectors.toSet());

        // Get company details for each company ID
        return companyIds.stream()
                .map(companyId -> {
                    try {
                        Optional<CompanyModel> company = companyService.getCompanyById(companyId);
                        return new UserCompanyDTO(
                                company.get().getCompanyId(),
                                company.get().getName(),
                                company.get().getColorCode());
                    } catch (ResourceNotFoundException e) {
                        return new UserCompanyDTO(companyId, "Unknown Company", "Unknown Color");
                    }
                })
                .collect(Collectors.toList());
    }

    public List<Map<String, String>> getManagersByDepartment(String departmentId) {
        // Get all designations in the department that have isManager=true
        List<DesignationModel> managerDesignations = designationService.getDesignationsByDepartment(departmentId)
                .stream()
                .filter(DesignationModel::isManager)
                .collect(Collectors.toList());

        // Get all designation IDs
        List<String> managerDesignationIds = managerDesignations.stream()
                .map(DesignationModel::getDesignationId)
                .collect(Collectors.toList());

        // Get all employees with these designations
        List<EmployeeModel> managers = employeeRepository.findByDepartmentAndDesignationIn(departmentId,
                managerDesignationIds);

        // Map to required format (name and employeeId)
        return managers.stream()
                .map(manager -> Map.of(
                        "name", manager.getName(),
                        "employeeId", manager.getEmployeeId()))
                .collect(Collectors.toList());
    }
    public List<Map<String, String>> getAllEmployeesWithManagerDesignations(String companyId, String excludeEmployeeId) {
        // Step 0: Check if the employeeId belongs to COMPANY_HEAD
        if (excludeEmployeeId != null && !excludeEmployeeId.isBlank()) {
            Optional<EmployeeModel> optionalEmployee = employeeRepository.findByEmployeeId(excludeEmployeeId);

            if (optionalEmployee.isPresent()) {
                EmployeeModel employee = optionalEmployee.get();

                //  Check if "COMPANY_HEAD" is one of the roles
                if (employee.getRoles() != null && employee.getRoles().stream()
                        .anyMatch(role -> "COMPANY_HEAD".equalsIgnoreCase(role))) {
                    Map<String, String> result = new HashMap<>();
                    result.put("employeeId", employee.getEmployeeId());
                    result.put("name", employee.getFirstName() + " " + employee.getLastName());
                    return List.of(result); //  Only return this one
                }
            }
        }

        // Step 1: Get all manager designations (global)
        List<DesignationModel> managerDesignations = designationRepository.findByIsManagerTrue();

        // Step 2: Extract designation IDs
        List<String> managerDesignationIds = managerDesignations.stream()
                .map(DesignationModel::getDesignationId)
                .collect(Collectors.toList());

        // Step 3: Fetch employees with those manager designations in the given company
        List<EmployeeModel> managers = employeeRepository.findByDesignationInAndCompanyId(managerDesignationIds, companyId);

        // Step 4: Exclude the specific employeeId (if provided)
        if (excludeEmployeeId != null && !excludeEmployeeId.isBlank()) {
            managers = managers.stream()
                    .filter(emp -> !emp.getEmployeeId().equals(excludeEmployeeId))
                    .collect(Collectors.toList());
        }

        // Step 5: Map to ID and name
        return managers.stream().map(emp -> {
            Map<String, String> map = new HashMap<>();
            map.put("employeeId", emp.getEmployeeId());
            map.put("name", emp.getFirstName() + " " + emp.getLastName());
            return map;
        }).collect(Collectors.toList());
    }

    // Get All Employees by Company ID with additional details
    public List<CompanyEmployeeDTO> getAllEmployeesByCompanyIdWithDetails(String companyId, String requesterEmployeeId, List<String> requesterRoles) {
        // If requester is company head, keep logic unchanged
        if (requesterRoles != null && requesterRoles.contains("COMPANY_HEAD")) {
            return getAllEmployeesByCompanyIdWithDetailsInternal(companyId);
        }

        // Fetch requester employee
        EmployeeModel requester = employeeRepository.findByEmployeeId(requesterEmployeeId).orElse(null);
       log.info("requester {}",requester);
        if (requester == null) {
            return new ArrayList<>();
        }
        String requesterDept = requester.getDepartment();
        List<String> assignToList = requester.getAssignTo();

        // Fetch all employees in the company
        List<EmployeeModel> allEmployees = employeeRepository.findByCompanyId(companyId);

        log.info("company employees : {}",allEmployees);
        
        // Get all departments with HR module
        List<DepartmentModel> allDepartments = departmentService.getDepartmentsByCompanyId(companyId);
        Set<String> hrDepartmentIds = allDepartments.stream()
                .filter(dept -> dept.getAssignedModules() != null)
                .filter(dept -> dept.getAssignedModules().stream()
                        .anyMatch(module -> "MOD_HR".equals(module.getModuleId())))
                .map(DepartmentModel::getDepartmentId)
                .collect(Collectors.toSet());
        
        log.info("HR department IDs: {}", hrDepartmentIds);
        
        // Filter: exclude COMPANY_HEAD role and HR department employees not reporting to requester
        List<EmployeeModel> filtered = allEmployees.stream()
                .filter(e -> e.getRoles() == null || !e.getRoles().contains("COMPANY_HEAD"))
                .filter(e -> {
                    // If employee is in HR department, check if they report to requester
                    if (hrDepartmentIds.contains(e.getDepartment())) {
                        return requesterEmployeeId.equals(e.getReportingManager());
                    }
                    // If not in HR department, include them
                    return true;
                })
                .collect(Collectors.toList());

        return getAllEmployeesByCompanyIdWithDetailsInternal(companyId, filtered);
    }

    // Private method with original logic
    private List<CompanyEmployeeDTO> getAllEmployeesByCompanyIdWithDetailsInternal(String companyId) {
        List<EmployeeModel> employees = employeeRepository.findByCompanyId(companyId);
        return getAllEmployeesByCompanyIdWithDetailsInternal(companyId, employees);
    }

    // Private method with original logic for filtered employees
    private List<CompanyEmployeeDTO> getAllEmployeesByCompanyIdWithDetailsInternal(String companyId, List<EmployeeModel> employees) {
        // Batch fetch: Departments, Designations, Leave Policies, Reporting Managers, Leave Types
        Set<String> departmentIds = employees.stream()
                .map(EmployeeModel::getDepartment)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toSet());

        Set<String> designationIds = employees.stream()
                .map(EmployeeModel::getDesignation)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toSet());

        Set<String> reportingManagerIds = employees.stream()
                .map(EmployeeModel::getReportingManager)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toSet());

        Set<String> leavePolicyIds = employees.stream()
                .map(EmployeeModel::getLeavePolicyId)
                .filter(s -> s != null && !s.isEmpty())
                .collect(Collectors.toSet());

        // Get data maps
        Map<String, String> departmentNameMap = departmentService.getDepartmentsByIds(departmentIds).stream()
                .collect(Collectors.toMap(DepartmentModel::getDepartmentId, DepartmentModel::getName));

        Map<String, String> designationNameMap = designationService.getDesignationsByIds(designationIds).stream()
                .collect(Collectors.toMap(DesignationModel::getDesignationId, DesignationModel::getName));

        Map<String, EmployeeModel> managerMap = employeeRepository.findByEmployeeIdIn(reportingManagerIds).stream()
                .collect(Collectors.toMap(EmployeeModel::getEmployeeId, e -> e));

        Map<String, LeavePolicyModel> leavePolicyMap = leavePolicyService.getLeavePoliciesByIds(leavePolicyIds).stream()
                .collect(Collectors.toMap(LeavePolicyModel::getLeavePolicyId, lp -> lp));

        // Collect ALL unique leave type IDs
        Set<String> leaveTypeIds = leavePolicyMap.values().stream()
                .flatMap(lp -> lp.getLeaveAllocations().stream())
                .map(LeavePolicyModel.LeaveAllocation::getLeaveTypeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<String, String> leaveTypeNameMap = leaveTypeService.getLeaveTypesByIds(leaveTypeIds).stream()
                .collect(Collectors.toMap(LeaveTypeModel::getLeaveTypeId, LeaveTypeModel::getLeaveTypeName));

        // Final DTO mapping
        return employees.stream().map(employee -> {
            CompanyEmployeeDTO dto = new CompanyEmployeeDTO(employee);

            // Department name
            dto.setDepartmentName(
                    departmentNameMap.getOrDefault(employee.getDepartment(), employee.getDepartment())
            );

            // Designation name
            dto.setDesignationName(
                    designationNameMap.getOrDefault(employee.getDesignation(), employee.getDesignation())
            );

            // Reporting manager name
            if (employee.getReportingManager() != null && !employee.getReportingManager().isEmpty()) {
                dto.setReportingManagerName(
                        managerMap.getOrDefault(employee.getReportingManager(), new EmployeeModel())
                                .getName()
                );
            }

            // Leave policy & types
            if (employee.getLeavePolicyId() != null && !employee.getLeavePolicyId().isEmpty()) {
                LeavePolicyModel policy = leavePolicyMap.get(employee.getLeavePolicyId());
                if (policy != null) {
                    dto.setLeavePolicyName(policy.getName());

                    List<String> leaveTypeNames = new ArrayList<>();
                    List<String> leaveTypeIdList = new ArrayList<>();

                    for (LeavePolicyModel.LeaveAllocation alloc : policy.getLeaveAllocations()) {
                        String ltId = alloc.getLeaveTypeId();
                        String ltName = leaveTypeNameMap.get(ltId);
                        if (ltName != null) {
                            leaveTypeIdList.add(ltId);
                            leaveTypeNames.add(ltName);
                        }
                    }
                    dto.setLeaveTypeNames(leaveTypeNames);
                    dto.setLeaveTypeIds(leaveTypeIdList);
                }
            }

            // Keep assignTo list
            dto.setAssignTo(employee.getAssignTo());

            return dto;
        }).collect(Collectors.toList());
    }

    public EmployeeModel updateEmployeeRole(String employeeId, List<String> roles, String operation, String companyId) {
        if (roles == null || roles.isEmpty()) {
            throw new IllegalArgumentException("Roles list cannot be null or empty");
        }

        // Get the employee
        EmployeeModel employee = employeeRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + employeeId));

        // Get current roles or initialize
        Set<String> currentRoles = Optional.ofNullable(employee.getRoles())
                .map(HashSet::new)
                .orElseGet(HashSet::new);

        // Normalize operation
        String op = operation == null ? "" : operation.trim().toUpperCase();

        // Find all HR modules for the provided companyId
        List<ModuleModel> hrModules = moduleRepository.findAll().stream()
                .filter(m -> m.getCompanyId() != null && m.getCompanyId().equals(companyId)
                        && m.getModuleName() != null && m.getModuleName().toUpperCase().contains("HR"))
                .collect(Collectors.toList());

        switch (op) {
            case "ADD":
                currentRoles.addAll(roles);
                // If HRADMIN is being added, attach HR modules
                if (roles.contains("HRADMIN")) {
                    if (employee.getModuleIds() == null) {
                        employee.setModuleIds(new ArrayList<>());
                    }
                    for (ModuleModel hrModule : hrModules) {
                        if (!employee.getModuleIds().contains(hrModule.getModuleId())) {
                            employee.getModuleIds().add(hrModule.getModuleId());
                        }
                        // Also add this employee to the module's employeeIds if not present
                        if (hrModule.getEmployeeIds() == null) {
                            hrModule.setEmployeeIds(new ArrayList<>());
                        }
                        if (!hrModule.getEmployeeIds().contains(employeeId)) {
                            hrModule.getEmployeeIds().add(employeeId);
                            moduleRepository.save(hrModule);
                        }
                    }
                }
                break;
            case "REMOVE":
                currentRoles.removeAll(roles);
                // If HRADMIN is being removed, detach HR modules
                if (roles.contains("HRADMIN")) {
                    if (employee.getModuleIds() != null) {
                        for (ModuleModel hrModule : hrModules) {
                            employee.getModuleIds().remove(hrModule.getModuleId());
                            // Remove this employee from the module's employeeIds
                            if (hrModule.getEmployeeIds() != null) {
                                hrModule.getEmployeeIds().remove(employeeId);
                                // Save the module even if employeeIds is now empty
                                moduleRepository.save(hrModule);
                            }
                            // No error or exception if no admin remains
                        }
                    }
                }
                break;
            default:
                throw new IllegalArgumentException("Invalid operation. Must be 'ADD' or 'REMOVE'");
        }

        employee.setRoles(currentRoles);
        return employeeRepository.save(employee);
    }

    public EmployeeAttendanceDetailsDTO getEmployeeAttendanceDetails(String employeeId) {
        EmployeeModel employee = employeeRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + employeeId));

        EmployeeAttendanceDetailsDTO dto = new EmployeeAttendanceDetailsDTO();
        dto.setName(employee.getName());
        dto.setEmployeeImgUrl(employee.getEmployeeImgUrl());
        dto.setJoiningDate(employee.getJoiningDate());
        dto.setWeeklyOffs(employee.getWeeklyOffs());

        return dto;
    }

    // Add this new method
    private void updateAllManagersAssignTo() {
        // Get all employees
        List<EmployeeModel> allEmployees = employeeRepository.findAll();

        // Create a map of reporting manager to their team members
        Map<String, List<String>> managerToTeamMap = new HashMap<>();

        // First, collect all team members for each manager based on reportingManager
        // field
        for (EmployeeModel employee : allEmployees) {
            if (employee.getReportingManager() != null && !employee.getReportingManager().isEmpty()) {
                managerToTeamMap.computeIfAbsent(employee.getReportingManager(), k -> new ArrayList<>())
                        .add(employee.getEmployeeId());
            }
        }

        // Then update each manager's assignTo list and add MANAGER role
        for (Map.Entry<String, List<String>> entry : managerToTeamMap.entrySet()) {
            String managerId = entry.getKey();
            List<String> teamMembers = entry.getValue();

            employeeRepository.findByEmployeeId(managerId).ifPresent(manager -> {
                boolean needsUpdate = false;

                // Update assignTo list
                if (!teamMembers.equals(manager.getAssignTo())) {
                    manager.setAssignTo(teamMembers);
                    needsUpdate = true;
                }

                // Add MANAGER role if not already present
                Set<String> roles = manager.getRoles();
                if (roles == null) {
                    roles = new HashSet<>();
                }
                if (!roles.contains("MANAGER")) {
                    roles.add("MANAGER");
                    manager.setRoles(roles);
                    needsUpdate = true;
                }

                // Save if any changes were made
                if (needsUpdate) {
                    employeeRepository.save(manager);
                }
            });
        }

        // Also handle direct assignTo relationships
        for (EmployeeModel employee : allEmployees) {
            if (employee.getAssignTo() != null && !employee.getAssignTo().isEmpty()) {
                boolean needsUpdate = false;

                // Add MANAGER role if not already present
                Set<String> roles = employee.getRoles();
                if (roles == null) {
                    roles = new HashSet<>();
                }
                if (!roles.contains("MANAGER")) {
                    roles.add("MANAGER");
                    employee.setRoles(roles);
                    needsUpdate = true;
                }

                // Save if any changes were made
                if (needsUpdate) {
                    employeeRepository.save(employee);
                }
            }
        }
    }

    // Add this new method
    private void updateManagerAssignTo(String managerId) {
        if (managerId == null || managerId.isEmpty()) {
            return;
        }

        // Get all employees who report to this manager
        List<EmployeeModel> teamMembers = employeeRepository.findByReportingManager(managerId);

        // Get the manager
        employeeRepository.findByEmployeeId(managerId).ifPresent(manager -> {
            boolean needsUpdate = false;

            // Create list of team member IDs
            List<String> teamMemberIds = teamMembers.stream()
                    .map(EmployeeModel::getEmployeeId)
                    .collect(Collectors.toList());

            // Update assignTo list if different
            if (!teamMemberIds.equals(manager.getAssignTo())) {
                manager.setAssignTo(teamMemberIds);
                needsUpdate = true;
            }

            // Handle MANAGER role based on assignTo list
            Set<String> roles = manager.getRoles();
            if (roles == null) {
                roles = new HashSet<>();
            }

            if (teamMemberIds.isEmpty()) {
                // Remove MANAGER role if assignTo is empty
                if (roles.contains("MANAGER")) {
                    roles.remove("MANAGER");
                    manager.setRoles(roles);
                    needsUpdate = true;
                }
            } else {
                // Add MANAGER role if not already present and assignTo is not empty
                if (!roles.contains("MANAGER")) {
                    roles.add("MANAGER");
                    manager.setRoles(roles);
                    needsUpdate = true;
                }
            }

            // Save if any changes were made
            if (needsUpdate) {
                employeeRepository.save(manager);
            }
        });
    }

    public EmployeeLeavePolicyWeeklyOffsDTO getEmployeeLeavePolicy(String employeeId) {
        EmployeeModel employee = employeeRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + employeeId));

        EmployeeLeavePolicyWeeklyOffsDTO dto = new EmployeeLeavePolicyWeeklyOffsDTO();
        dto.setEmployeeId(employee.getEmployeeId());
        dto.setEmployeeName(employee.getName());

        if (employee.getDepartment() != null) {
            DepartmentModel departmentModel = departmentService.getDepartmentById(employee.getDepartment());
            dto.setWeeklyOffs(departmentModel.getWeeklyHolidays());
        } else {
            dto.setWeeklyOffs(Collections.emptyList()); // or null, based on your logic
        }

        dto.setEmployeeId(employee.getEmployeeId());
        dto.setEmployeeName(employee.getName());

        if (employee.getLeavePolicyId() != null) {
            try {
                LeavePolicyModel leavePolicy = leavePolicyService.getLeavePolicyById(employee.getLeavePolicyId());
                dto.setLeavePolicyId(leavePolicy.getLeavePolicyId());
                dto.setLeavePolicyName(leavePolicy.getName());
                dto.setLeaveAllocations(leavePolicy.getLeaveAllocations());
            } catch (Exception e) {
                // If leave policy not found, leave policy details will be null
            }
        }

        return dto;
    }
    public void addRoleToEmployee(String empId, String role) {
        EmployeeModel employee = employeeRepository.findByEmployeeId(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
        employee.getRoles().add(role);
        employeeRepository.save(employee);
    }

    public void removeRoleFromEmployee(String empId, String role) {
        EmployeeModel employee = employeeRepository.findByEmployeeId(empId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
        employee.getRoles().remove(role);
        employeeRepository.save(employee);
    }

    public Map<String, Boolean> checkEmployeeExists(String emailPersonal, String phone) {
        Map<String, Boolean> result = new HashMap<>();
        if (phone != null) result.put("phone", employeeRepository.existsByPhone(phone));
        if(emailPersonal != null) result.put("emailPersonal",employeeRepository.existsByEmailPersonal(emailPersonal));
        return result;
    }

    // Helper methods to fetch company details
    private String getCompanyName(String companyId) {
        if (companyId == null || companyId.isEmpty()) {
            return "Unknown Company";
        }
        try {
            Optional<CompanyModel> company = companyService.getCompanyById(companyId);
            return company.map(CompanyModel::getName).orElse("Unknown Company");
        } catch (Exception e) {
            log.warn("Failed to fetch company name for companyId: {}", companyId, e);
            return "Unknown Company";
        }
    }

    private String getCompanyColorCode(String companyId) {
        if (companyId == null || companyId.isEmpty()) {
            return "#FFFFFF"; // Default color
        }
        try {
            Optional<CompanyModel> company = companyService.getCompanyById(companyId);
            return company.map(CompanyModel::getColorCode).orElse("#FFFFFF");
        } catch (Exception e) {
            log.warn("Failed to fetch company color code for companyId: {}", companyId, e);
            return "#FFFFFF"; // Default color
        }
    }

    /**
     * Get department modules as a comma-separated string
     * @param departmentId The department ID to check
     * @return Comma-separated string of module names, or default modules if none found
     */
    private String getDepartmentModules(String departmentId) {
        if (departmentId == null || departmentId.isEmpty()) {
            log.info("No department provided, returning empty modules array: []");
            return "[]"; // Empty array when no department
        }
        
        try {
            DepartmentModel department = departmentService.getDepartmentById(departmentId);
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

    /**
     * Update employee modules in Zitadel when department changes
     * @param employeeId The employee ID
     * @param newDepartmentId The new department ID
     */
    public void updateEmployeeModulesInZitadel(String employeeId, String newDepartmentId) {
        try {
            // Get employee to retrieve userId
            EmployeeModel employee = employeeRepository.findByEmployeeId(employeeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + employeeId));
            
            if (employee.getUserId() == null || employee.getUserId().isEmpty()) {
                log.warn("Employee {} has no Zitadel userId, skipping modules update", employeeId);
                return;
            }
            
            // Get new modules from the new department
            String newModules = getDepartmentModules(newDepartmentId);
            
            log.info("Updating modules in Zitadel for employee: {}, userId: {}, newDepartment: {}, newModules: {}", 
                    employeeId, employee.getUserId(), newDepartmentId, newModules);
            
            // Update only modules metadata in Zitadel
            zitadelUserService.updateUserModulesMetadata(employee.getUserId(), newModules);
            
            log.info("Successfully updated modules in Zitadel for employee: {}", employeeId);
            
        } catch (Exception e) {
            log.error("Failed to update modules in Zitadel for employee: {}", employeeId, e);
        }
    }

    /**
     * Update modules metadata in Zitadel for all employees in a department
     * @param departmentId The department ID whose modules were updated
     */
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
     * Get roles based on designation properties (isAdmin, isManager)
     * @param designationId The designation ID to check
     * @return List of roles to assign
     */
    private List<String> getDesignationBasedRoles(String designationId) {
        List<String> roles = new ArrayList<>();
        roles.add("EMPLOYEE"); // Base role for all employees
        
        log.info("Getting designation-based roles for designationId: {}", designationId);
        
        if (designationId == null || designationId.isEmpty()) {
            log.info("No designation provided, returning base EMPLOYEE role only");
            return roles; // Return only EMPLOYEE role if no designation
        }
        
        try {
            DesignationModel designation = designationService.getDesignationById(designationId);
            if (designation != null) {
                log.info("Found designation: {}, isAdmin: {}, isManager: {}", 
                        designation.getDesignationId(), designation.isAdmin(), designation.isManager());
                
                // Check if designation has admin privileges
                if (designation.isAdmin()) {
                    roles.add("ADMIN");
                    log.info("Added ADMIN role for designation: {}", designationId);
                }
                
                // Check if designation has manager privileges
                if (designation.isManager()) {
                    roles.add("MANAGER");
                    log.info("Added MANAGER role for designation: {}", designationId);
                }
            } else {
                log.warn("Designation not found for designationId: {}", designationId);
            }
        } catch (Exception e) {
            log.warn("Failed to fetch designation details for designationId: {}", designationId, e);
            // Return base EMPLOYEE role if there's an error
        }
        
        log.info("Final roles determined: {} for designationId: {}", roles, designationId);
        return roles;
    }

    /**
     * Event listener to handle department modules updates
     * This method is called when a DepartmentModulesUpdatedEvent is published
     */
    @EventListener
    @Async
    public void handleDepartmentModulesUpdated(DepartmentModulesUpdatedEvent event) {
        log.info("Received DepartmentModulesUpdatedEvent for department: {}", event.getDepartmentId());
        updateAllEmployeesModulesInDepartment(event.getDepartmentId());
    }
}