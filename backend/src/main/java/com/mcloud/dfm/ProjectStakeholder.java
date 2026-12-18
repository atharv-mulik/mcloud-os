package com.mcloud.dfm;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "project_stakeholders")
public class ProjectStakeholder {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 200)
    private String email;

    @Column(length = 80)
    private String role;

    @Column(nullable = false, length = 20)
    private String rights = "EDITOR";

    @Column(name = "is_primary_pm_contact", nullable = false)
    private boolean primaryPmContact;

    @Column(name = "is_cc_pm_contact", nullable = false)
    private boolean ccPmContact;

    @Column(name = "invited_at", nullable = false)
    private Instant invitedAt = Instant.now();

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getRights() { return rights; }
    public void setRights(String rights) { this.rights = rights; }
    public boolean isPrimaryPmContact() { return primaryPmContact; }
    public void setPrimaryPmContact(boolean primaryPmContact) { this.primaryPmContact = primaryPmContact; }
    public boolean isCcPmContact() { return ccPmContact; }
    public void setCcPmContact(boolean ccPmContact) { this.ccPmContact = ccPmContact; }
    public Instant getInvitedAt() { return invitedAt; }
}
