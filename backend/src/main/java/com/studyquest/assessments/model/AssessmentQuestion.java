package com.studyquest.assessments.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "assessment_questions")
public class AssessmentQuestion {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    private Assessment assessment;

    @Column(nullable = false, length = 1000)
    private String prompt;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private int points;

    protected AssessmentQuestion() {
    }

    public AssessmentQuestion(Assessment assessment, String prompt, int sortOrder, int points) {
        this.id = UUID.randomUUID();
        this.assessment = assessment;
        this.prompt = prompt;
        this.sortOrder = sortOrder;
        this.points = points;
    }

    public UUID getId() { return id; }
    public Assessment getAssessment() { return assessment; }
    public String getPrompt() { return prompt; }
    public int getSortOrder() { return sortOrder; }
    public int getPoints() { return points; }
}
