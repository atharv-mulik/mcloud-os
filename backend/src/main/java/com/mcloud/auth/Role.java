package com.mcloud.auth;

public enum Role {
    CUSTOMER_EDITOR,
    CUSTOMER_APPROVER,
    SALES_ENGINEER,
    PROJECT_MANAGER,
    CRM_USER,
    ADMIN;

    public boolean isInternalStaff() {
        return this == SALES_ENGINEER || this == PROJECT_MANAGER || this == CRM_USER || this == ADMIN;
    }

    public boolean isCustomer() {
        return this == CUSTOMER_EDITOR || this == CUSTOMER_APPROVER;
    }
}
