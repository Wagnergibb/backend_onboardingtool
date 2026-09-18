package com.example.onboardingtool.model;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.util.HashSet;
import java.util.Set;

@Entity
public class OnboardingCase extends PanacheEntity {

    public String firstName;
    public String lastName;
    public String function;

    @ElementCollection
    @CollectionTable(name = "onboarding_case_role_tag", joinColumns = @JoinColumn(name = "onboarding_case_id"))
    @Column(name = "role_tag")
    public Set<String> roleTags = new HashSet<>();

    public String buddy;

    @Enumerated(EnumType.STRING)
    public Status status;

    @OneToOne
    @JoinColumn(name = "user_id", unique = true)
    public com.example.onboardingtool.model.UserAccount user;

}
