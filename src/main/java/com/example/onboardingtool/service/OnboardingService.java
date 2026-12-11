package com.example.onboardingtool.service;

import com.example.onboardingtool.dto.ContentItemDTO;
import com.example.onboardingtool.dto.OnboardingDashboardDTO;
import com.example.onboardingtool.model.CompletionRecord;
import com.example.onboardingtool.model.ContentItem;
import com.example.onboardingtool.model.OnboardingCase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class OnboardingService {

    public List<ContentItem> findRelevantContent(OnboardingCase oc, Optional<String> category, Optional<String> searchText) {
        List<ContentItem> all = ContentItem.listAll();
        Set<String> caseRoles = oc.roleTags;

        List<ContentItem> filtered = all.stream()
                .filter(c -> c.active)
                .filter(c -> category.map(cat -> c.category != null && c.category.name().equalsIgnoreCase(cat)).orElse(true))
                .filter(c -> searchText.map(s -> (c.title != null && c.title.toLowerCase().contains(s.toLowerCase())) || (c.description != null && c.description.toLowerCase().contains(s.toLowerCase()))).orElse(true))
                .filter(c -> c.roleTags == null || c.roleTags.isEmpty() || !caseRoles.stream().filter(c.roleTags::contains).collect(Collectors.toSet()).isEmpty())
                .sorted(Comparator.comparingInt(c -> c.sortOrder == null ? 0 : c.sortOrder))
                .collect(Collectors.toList());

        return filtered;
    }

    public OnboardingDashboardDTO buildDashboard(OnboardingCase oc) {
        OnboardingDashboardDTO dto = new OnboardingDashboardDTO();
        dto.id = oc.id;
        // Prefer the linked UserAccount name when available
        if (oc.user != null) {
            dto.firstName = oc.user.firstName;
            dto.lastName = oc.user.lastName;
        } else {
            dto.firstName = oc.firstName;
            dto.lastName = oc.lastName;
        }
        dto.function = oc.function;
        dto.roleTags = oc.roleTags;
        dto.buddy = oc.buddy;
        dto.status = oc.status == null ? null : oc.status.name();

        List<ContentItem> relevant = findRelevantContent(oc, Optional.empty(), Optional.empty());
        dto.totalRelevant = relevant.size();

        // Nur Erledigungen von Inhalten zählen, die aktuell relevant und aktiv sind.
        // Sonst steigt der Fortschritt über 100 %, wenn ein erledigter Inhalt deaktiviert wird.
        Set<Long> relevantIds = relevant.stream().map(c -> c.id).collect(Collectors.toSet());
        List<CompletionRecord> records = CompletionRecord.list("onboardingCase", oc);
        Set<Long> completedIds = records.stream()
                .filter(r -> r.completed)
                .map(r -> r.contentItem.id)
                .filter(relevantIds::contains)
                .collect(Collectors.toSet());
        dto.completed = (int) completedIds.size();
        dto.progressPercentage = dto.totalRelevant == 0 ? 100.0 : (dto.completed * 100.0 / dto.totalRelevant);

        // next incomplete
        Optional<ContentItem> next = relevant.stream().filter(c -> !completedIds.contains(c.id)).findFirst();
        if (next.isPresent()) {
            ContentItem c = next.get();
            ContentItemDTO ci = toDTOForCase(c, oc);
            dto.nextContent = ci;
        }

        return dto;
    }

    public ContentItemDTO toDTOForCase(ContentItem c, OnboardingCase oc) {
        ContentItemDTO dto = new ContentItemDTO();
        dto.id = c.id;
        dto.title = c.title;
        dto.description = c.description;
        dto.category = c.category;
        dto.type = c.type;
        dto.resource = c.resource;
        dto.roleTags = c.roleTags;
        dto.sortOrder = c.sortOrder;
        dto.active = c.active;

        Optional<CompletionRecord> rec = CompletionRecord.find("onboardingCase = ?1 and contentItem = ?2", oc, c).firstResultOptional();
        if (rec.isPresent()) {
            dto.completed = rec.get().completed;
            dto.completionTimestamp = rec.get().completionTimestamp;
        } else {
            dto.completed = false;
            dto.completionTimestamp = null;
        }
        return dto;
    }

    @Transactional
    public void markCompletion(OnboardingCase oc, ContentItem c, boolean completed) {
        Optional<CompletionRecord> existing = CompletionRecord.find("onboardingCase = ?1 and contentItem = ?2", oc, c).firstResultOptional();
        if (existing.isPresent()) {
            CompletionRecord r = existing.get();
            r.completed = completed;
            r.completionTimestamp = completed ? Instant.now() : null;
            r.persist();
        } else {
            CompletionRecord r = new CompletionRecord();
            r.onboardingCase = oc;
            r.contentItem = c;
            r.completed = completed;
            r.completionTimestamp = completed ? Instant.now() : null;
            r.persist();
        }
    }

    public Optional<OnboardingCase> findByUserId(Long userId) {
        return OnboardingCase.find("user.id", userId).firstResultOptional();
    }

}
