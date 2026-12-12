package com.studyquest.academics.model;

import com.studyquest.auth.model.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subjects")
public class Subject {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount owner;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 24)
    private String code;

    @Column(nullable = false, length = 7)
    private String color;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Subject() {
    }

    public Subject(UserAccount owner, String name, String code, String color) {
        this.id = UUID.randomUUID();
        this.owner = owner;
        this.name = name;
        this.code = code;
        this.color = color;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UserAccount getOwner() { return owner; }
    public String getName() { return name; }
    public String getCode() { return code; }
    public String getColor() { return color; }
    public Instant getCreatedAt() { return createdAt; }
}
