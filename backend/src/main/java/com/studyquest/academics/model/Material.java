package com.studyquest.academics.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "materials")
public class Material {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_subject_id", nullable = false)
    private SemesterSubject semesterSubject;

    @Column(nullable = false, length = 140)
    private String title;

    @Column(name = "resource_url", nullable = false, length = 2048)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type", nullable = false, length = 20)
    private ResourceType resourceType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Material() {
    }

    public Material(SemesterSubject semesterSubject, String title, String url, ResourceType resourceType) {
        this.id = UUID.randomUUID();
        this.semesterSubject = semesterSubject;
        this.title = title;
        this.url = url;
        this.resourceType = resourceType;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public SemesterSubject getSemesterSubject() { return semesterSubject; }
    public String getTitle() { return title; }
    public String getUrl() { return url; }
    public ResourceType getResourceType() { return resourceType; }
    public Instant getCreatedAt() { return createdAt; }
}
