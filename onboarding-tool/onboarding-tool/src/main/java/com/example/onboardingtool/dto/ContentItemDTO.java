package com.example.onboardingtool.dto;

import com.example.onboardingtool.model.Category;
import com.example.onboardingtool.model.ContentType;

import java.time.Instant;
import java.util.Set;

public class ContentItemDTO {
    public Long id;
    public String title;
    public String description;
    public Category category;
    public ContentType type;
    public String resource;
    public Set<String> roleTags;
    public Integer sortOrder;
    public boolean active;
    public boolean completed;
    public Instant completionTimestamp;
}
