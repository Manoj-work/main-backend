package com.medhir.rest.event;

import org.springframework.context.ApplicationEvent;

/**
 * Event published when a department's modules are updated
 */
public class DepartmentModulesUpdatedEvent extends ApplicationEvent {
    
    private final String departmentId;
    
    public DepartmentModulesUpdatedEvent(Object source, String departmentId) {
        super(source);
        this.departmentId = departmentId;
    }
    
    public String getDepartmentId() {
        return departmentId;
    }
}
