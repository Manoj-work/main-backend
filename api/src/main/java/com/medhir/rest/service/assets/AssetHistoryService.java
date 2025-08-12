package com.medhir.rest.service.assets;

import com.medhir.rest.model.assets.Asset;
import com.medhir.rest.model.assets.AssetHistoryEvent;
import com.medhir.rest.model.assets.StatusLabel;
import com.medhir.rest.model.assets.Location;
import com.medhir.rest.model.employee.EmployeeModel;
import com.medhir.rest.model.settings.DepartmentModel;
import com.medhir.rest.repository.assets.AssetHistoryEventRepository;
import com.medhir.rest.repository.assets.StatusLabelRepository;
import com.medhir.rest.repository.assets.LocationRepository;
import com.medhir.rest.repository.employee.EmployeeRepository;
import com.medhir.rest.repository.settings.DepartmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AssetHistoryService {

    @Autowired
    private AssetHistoryEventRepository repository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private StatusLabelRepository statusLabelRepository;

    @Autowired
    private LocationRepository locationRepository;

    public void recordCreation(Asset asset, String actorUserId) {
        AssetHistoryEvent event = new AssetHistoryEvent();
        event.setCompanyId(asset.getCompanyId());
        event.setAssetId(asset.getAssetId());
        event.setEventType("CREATED");
        event.setField("asset");
        event.setActorUserId(actorUserId);
        event.setTimestamp(LocalDateTime.now());
        repository.save(event);
    }

    public void recordChange(String companyId, String assetId, String field, String oldValue, String newValue, String actorUserId) {
        if (oldValue == null && newValue == null) {
            return; // nothing to record
        }
        if (oldValue != null && oldValue.equals(newValue)) {
            return; // unchanged
        }
        AssetHistoryEvent event = new AssetHistoryEvent();
        event.setCompanyId(companyId);
        event.setAssetId(assetId);
        event.setField(field);
        // Default, will refine below
        // Default, will refine by presence of fields
        event.setEventType("UPDATE");

        // Populate structured diffs for known fields, resolving names when possible
        if ("assignedEmployeeId".equals(field)) {
            String oldName = resolveEmployeeName(companyId, oldValue);
            String newName = resolveEmployeeName(companyId, newValue);
            event.setAssignedOldEmployee(oldName);
            event.setAssignedNewEmployee(newName);
            event.setField("Assigned Employee");
        } else if ("assignedTo".equals(field)) {
            // assignedTo already carries name
            event.setAssignedOldEmployee(oldValue);
            event.setAssignedNewEmployee(newValue);
            event.setField("Assigned Employee");
        } else if ("assignedDepartment".equals(field) || "assignedDepartmentId".equals(field)) {
            String oldDept = "assignedDepartment".equals(field) ? oldValue : resolveDepartmentName(oldValue);
            String newDept = "assignedDepartment".equals(field) ? newValue : resolveDepartmentName(newValue);
            event.setAssignedOldDepartment(oldDept);
            event.setAssignedNewDepartment(newDept);
            event.setField("Assigned Department");
        } else if ("statusLabelId".equals(field)) {
            String oldStatusName = resolveStatusName(companyId, oldValue);
            String newStatusName = resolveStatusName(companyId, newValue);
            event.setOldStatus(oldStatusName);
            event.setNewStatus(newStatusName);
            event.setField("Status");
            event.setEventType("Status Changed");
        } else if ("locationId".equals(field)) {
            String oldLocationName = resolveLocationName(companyId, oldValue);
            String newLocationName = resolveLocationName(companyId, newValue);
            event.setOldLocation(oldLocationName);
            event.setNewLocation(newLocationName);
            event.setField("Location");
            event.setEventType("Location Changed");
        } else if ("assignedEmployeeId".equals(field) || "assignedTo".equals(field) ||
                   "assignedDepartment".equals(field) || "assignedDepartmentId".equals(field)) {
            // Any assignment-related single-field change should be labeled uniformly
            event.setEventType("Assignment Changed");
        }
        event.setActorUserId(actorUserId);
        event.setTimestamp(LocalDateTime.now());
        repository.save(event);
    }

    /**
     * Record a single UPDATE event containing multiple structured diffs.
     * The maps should include raw values (ids or names). This method will resolve names when possible.
     * Supported keys in maps: assignedEmployeeId, assignedTo, assignedDepartment, assignedDepartmentId, statusLabelId, locationId
     */
    public void recordCombinedUpdate(
            String companyId,
            String assetId,
            String actorUserId,
            java.util.Map<String, String> oldValues,
            java.util.Map<String, String> newValues
    ) {
        if ((oldValues == null || oldValues.isEmpty()) && (newValues == null || newValues.isEmpty())) {
            return;
        }
        AssetHistoryEvent event = new AssetHistoryEvent();
        event.setCompanyId(companyId);
        event.setAssetId(assetId);
        event.setEventType("UPDATE");

        // Assigned employee
        String oldEmp = pick(oldValues, "assignedTo", "assignedEmployeeId");
        String newEmp = pick(newValues, "assignedTo", "assignedEmployeeId");
        if (oldEmp != null || newEmp != null) {
            event.setAssignedOldEmployee(resolveEmployeeName(companyId, oldEmp));
            event.setAssignedNewEmployee(resolveEmployeeName(companyId, newEmp));
            event.setField("Assigned Employee");
            event.setEventType("Assignment Changed");
        }

        // Assigned department
        String oldDept = pick(oldValues, "assignedDepartment", "assignedDepartmentId");
        String newDept = pick(newValues, "assignedDepartment", "assignedDepartmentId");
        if (oldDept != null || newDept != null) {
            event.setAssignedOldDepartment(resolveDepartmentName(oldDept));
            event.setAssignedNewDepartment(resolveDepartmentName(newDept));
            // If field already set by employee above, keep it generic; else set department label
            if (event.getField() == null) event.setField("Assigned Department");
            // If not already set by employee, mark department change
            if ("UPDATE".equals(event.getEventType())) event.setEventType("Assignment Changed");
        }

        // Status
        String oldStatus = valueOrNull(oldValues, "statusLabelId");
        String newStatus = valueOrNull(newValues, "statusLabelId");
        if (oldStatus != null || newStatus != null) {
            event.setOldStatus(resolveStatusName(companyId, oldStatus));
            event.setNewStatus(resolveStatusName(companyId, newStatus));
            if (event.getField() == null) event.setField("Status");
            if ("UPDATE".equals(event.getEventType())) event.setEventType("Status Changed");
        }

        // Location
        String oldLoc = valueOrNull(oldValues, "locationId");
        String newLoc = valueOrNull(newValues, "locationId");
        if (oldLoc != null || newLoc != null) {
            event.setOldLocation(resolveLocationName(companyId, oldLoc));
            event.setNewLocation(resolveLocationName(companyId, newLoc));
            if (event.getField() == null) event.setField("Location");
            if ("UPDATE".equals(event.getEventType())) event.setEventType("Location Changed");
        }

        // Skip if nothing meaningful was added
        if (event.getAssignedOldEmployee() == null && event.getAssignedNewEmployee() == null
                && event.getAssignedOldDepartment() == null && event.getAssignedNewDepartment() == null
                && event.getOldStatus() == null && event.getNewStatus() == null
                && event.getOldLocation() == null && event.getNewLocation() == null) {
            return;
        }

        event.setActorUserId(actorUserId);
        event.setTimestamp(LocalDateTime.now());
        repository.save(event);
    }

    private String pick(java.util.Map<String, String> map, String primaryKey, String fallbackKey) {
        if (map == null) return null;
        String v = map.get(primaryKey);
        if (v != null) return v;
        return map.get(fallbackKey);
    }

    private String valueOrNull(java.util.Map<String, String> map, String key) {
        return map == null ? null : map.get(key);
    }

    private String resolveEmployeeName(String companyId, String employeeId) {
        if (employeeId == null || employeeId.isBlank()) return null;
        try {
            Optional<EmployeeModel> emp = employeeRepository.findByCompanyIdAndEmployeeId(companyId, employeeId);
            return emp.map(EmployeeModel::getName).orElse(employeeId);
        } catch (Exception e) {
            return employeeId;
        }
    }

    private String resolveDepartmentName(String departmentId) {
        if (departmentId == null || departmentId.isBlank()) return null;
        try {
            Optional<DepartmentModel> dept = departmentRepository.findByDepartmentId(departmentId);
            return dept.map(DepartmentModel::getName).orElse(departmentId);
        } catch (Exception e) {
            return departmentId;
        }
    }

    private String resolveStatusName(String companyId, String statusLabelId) {
        if (statusLabelId == null || statusLabelId.isBlank()) return null;
        try {
            Optional<StatusLabel> label = statusLabelRepository.findByStatusLabelIdAndCompanyId(statusLabelId, companyId);
            return label.map(StatusLabel::getName).orElse(statusLabelId);
        } catch (Exception e) {
            return statusLabelId;
        }
    }

    private String resolveLocationName(String companyId, String locationId) {
        if (locationId == null || locationId.isBlank()) return null;
        try {
            Optional<Location> loc = locationRepository.findByLocationIdAndCompanyId(locationId, companyId);
            return loc.map(Location::getName).orElse(locationId);
        } catch (Exception e) {
            return locationId;
        }
    }

    public List<AssetHistoryEvent> getHistory(String companyId, String assetId) {
        return repository.findByCompanyIdAndAssetIdOrderByTimestampAsc(companyId, assetId);
    }
}

