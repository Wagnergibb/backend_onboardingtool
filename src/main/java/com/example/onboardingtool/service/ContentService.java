package com.example.onboardingtool.service;

import com.example.onboardingtool.dto.CreateContentRequest;
import com.example.onboardingtool.dto.ContentItemDTO;
import com.example.onboardingtool.dto.UpdateContentRequest;
import com.example.onboardingtool.model.ContentItem;
import com.example.onboardingtool.model.ContentType;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@ApplicationScoped
public class ContentService {

    @Transactional
    public ContentItemDTO createContent(CreateContentRequest req) {
        if (req == null || req.title == null || req.category == null || req.contentType == null || req.resource == null) {
            throw new IllegalArgumentException("Missing required fields");
        }

        ContentItem c = new ContentItem();
        c.title = req.title;
        c.description = req.description;
        c.category = req.category;
        c.type = req.contentType;
        c.resource = req.resource;
        Set<String> tags = req.targetRoleTags == null ? new HashSet<>() : new HashSet<>(req.targetRoleTags);
        c.roleTags = tags;
        c.sortOrder = req.sortOrder == null ? 0 : req.sortOrder;
        c.active = true;
        c.persist();

        ContentItemDTO dto = toDTO(c);
        return dto;
    }

    @Transactional
    public ContentItemDTO updateContent(Long id, UpdateContentRequest req) {
        if (req == null || req.title == null || req.category == null || req.contentType == null || req.resource == null) {
            throw new IllegalArgumentException("Missing required fields");
        }
        ContentItem c = ContentItem.findById(id);
        if (c == null) return null;

        c.title = req.title;
        c.description = req.description;
        c.category = req.category;
        c.type = req.contentType;
        c.resource = req.resource;
        c.roleTags = req.targetRoleTags == null ? new HashSet<>() : new HashSet<>(req.targetRoleTags);
        c.sortOrder = req.sortOrder == null ? 0 : req.sortOrder;
        if (req.active != null) c.active = req.active;
        c.persist();

        return toDTO(c);
    }

    @Transactional
    public boolean deactivateContent(Long id) {
        ContentItem c = ContentItem.findById(id);
        if (c == null) return false;
        c.active = false;
        c.persist();
        return true;
    }

    @Transactional
    public List<ContentItemDTO> listContent() {
        List<ContentItem> items = ContentItem.list("ORDER BY sortOrder ASC, id ASC");
        return items.stream()
                .map(this::toDTO)
                .toList();
    }

    private ContentItemDTO toDTO(ContentItem c) {
        ContentItemDTO dto = new ContentItemDTO();
        dto.id = c.id;
        dto.title = c.title;
        dto.description = c.description;
        dto.category = c.category;
        dto.type = c.type;
        dto.resource = c.resource;
        dto.roleTags = c.roleTags == null ? new HashSet<>() : new HashSet<>(c.roleTags);
        dto.sortOrder = c.sortOrder;
        dto.active = c.active;
        dto.completed = false;
        dto.completionTimestamp = null;
        return dto;
    }
}
