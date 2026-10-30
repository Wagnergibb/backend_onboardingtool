package com.example.onboardingtool.model;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.JoinColumn;

import java.time.Instant;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"onboarding_case_id","content_item_id"}))
public class CompletionRecord extends PanacheEntity {

    @ManyToOne
    @JoinColumn(name = "onboarding_case_id")
    public OnboardingCase onboardingCase;

    @ManyToOne
    @JoinColumn(name = "content_item_id")
    public ContentItem contentItem;

    public boolean completed;

    public Instant completionTimestamp;

}
