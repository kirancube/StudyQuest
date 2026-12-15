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
@Table(name = "assessment_options")
public class AssessmentOption {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private AssessmentQuestion question;

    @Column(name = "option_text", nullable = false, length = 500)
    private String text;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    protected AssessmentOption() {
    }

    public AssessmentOption(AssessmentQuestion question, String text, int sortOrder, boolean correct) {
        this.id = UUID.randomUUID();
        this.question = question;
        this.text = text;
        this.sortOrder = sortOrder;
        this.correct = correct;
    }

    public UUID getId() { return id; }
    public AssessmentQuestion getQuestion() { return question; }
    public String getText() { return text; }
    public int getSortOrder() { return sortOrder; }
    public boolean isCorrect() { return correct; }
}
