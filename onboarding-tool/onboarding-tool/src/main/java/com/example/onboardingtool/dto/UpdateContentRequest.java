package com.example.onboardingtool.dto;

import com.example.onboardingtool.model.Category;
import com.example.onboardingtool.model.ContentType;

import java.util.List;

public class UpdateContentRequest {
    public String title;
    public String description;
    public Category category;
    public ContentType contentType;
    public String resource;
    public List<String> targetRoleTags;
    public Integer sortOrder;
    public Boolean active;
}