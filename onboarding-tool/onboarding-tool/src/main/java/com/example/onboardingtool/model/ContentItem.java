package com.example.onboardingtool.model;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;

import java.util.HashSet;
import java.util.Set;

@Entity
public class ContentItem extends PanacheEntity {

    public String title;

    @Column(length = 4000)
    public String description;

    @Enumerated(EnumType.STRING)
    public Category category;

    @Enumerated(EnumType.STRING)
    public ContentType type;

    // For PDF: filename in resources; for LINK: external URL
    public String resource;

    @ElementCollection
    @CollectionTable(name = "content_item_role_tag", joinColumns = @JoinColumn(name = "content_item_id"))
    @Column(name = "role_tag")
    public Set<String> roleTags = new HashSet<>();

    public Integer sortOrder;

    public boolean active = true;

}
