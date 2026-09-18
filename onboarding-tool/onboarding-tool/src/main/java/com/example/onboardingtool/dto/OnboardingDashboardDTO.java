package com.example.onboardingtool.dto;

import java.util.Set;

public class OnboardingDashboardDTO {
    public Long id;
    public String firstName;
    public String lastName;
    public String function;
    public Set<String> roleTags;
    public String buddy;
    public String status;

    public int totalRelevant;
    public int completed;
    public double progressPercentage;

    public ContentItemDTO nextContent;
}
