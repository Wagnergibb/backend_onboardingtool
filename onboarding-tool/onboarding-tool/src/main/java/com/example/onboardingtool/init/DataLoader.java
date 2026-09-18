package com.example.onboardingtool.init;

import com.example.onboardingtool.model.Category;
import com.example.onboardingtool.model.ContentItem;
import com.example.onboardingtool.model.ContentType;
import com.example.onboardingtool.model.CompletionRecord;
import com.example.onboardingtool.model.OnboardingCase;
import com.example.onboardingtool.model.Status;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.enterprise.event.Observes;
import io.quarkus.runtime.StartupEvent;
import org.jboss.logging.Logger;

import java.time.Instant;
import java.util.Set;

@ApplicationScoped
public class DataLoader {

    private static final Logger LOG = Logger.getLogger(DataLoader.class);

    @Transactional
    public void load(@Observes StartupEvent ev) {
        LOG.info("DataLoader started");
        boolean createdCases = false;
        if (OnboardingCase.count() == 0) {
            createdCases = true;
            LOG.info("Creating onboarding cases and sample content");
            // Create onboarding cases
            OnboardingCase mia = new OnboardingCase();
            mia.firstName = "Mia";
            mia.lastName = "Muster";
            mia.function = "Software Developer";
            mia.roleTags = Set.of("IT", "Developer", "Backend");
            mia.buddy = "Luca Beispiel";
            mia.status = Status.IN_PROGRESS;
            mia.persist();
            LOG.info("Created OnboardingCase for Mia (pending user link)");

            OnboardingCase max = new OnboardingCase();
            max.firstName = "Max";
            max.lastName = "Mustermann";
            max.function = "HR Specialist";
            max.roleTags = Set.of("HR");
            max.buddy = "Anna Beispiel";
            max.status = Status.PREPARED;
            max.persist();
            LOG.info("Created OnboardingCase for Max");

            // Create content items
            ContentItem c1 = new ContentItem();
            c1.title = "Welcome Document";
            c1.description = "Welcome to the company! Read this document to get started.";
            c1.category = Category.HR;
            c1.type = ContentType.PDF;
            c1.resource = "pdfs/welcome.pdf"; // will be served from resources
            c1.roleTags = Set.of();
            c1.sortOrder = 10;
            c1.active = true;
            c1.persist();

            ContentItem c2 = new ContentItem();
            c2.title = "IT Access";
            c2.description = "How to get access to required IT systems.";
            c2.category = Category.IT;
            c2.type = ContentType.LINK;
            c2.resource = "https://example.com/it-access";
            c2.roleTags = Set.of("IT");
            c2.sortOrder = 20;
            c2.active = true;
            c2.persist();

            ContentItem c3 = new ContentItem();
            c3.title = "Workstation Setup";
            c3.description = "Guide to set up your workplace and ergonomics.";
            c3.category = Category.WORKPLACE;
            c3.type = ContentType.PDF;
            c3.resource = "pdfs/workstation.pdf";
            c3.roleTags = Set.of("Developer");
            c3.sortOrder = 30;
            c3.active = true;
            c3.persist();

            ContentItem c4 = new ContentItem();
            c4.title = "Security Training";
            c4.description = "Mandatory security awareness training.";
            c4.category = Category.SECURITY;
            c4.type = ContentType.LINK;
            c4.resource = "https://example.com/security";
            c4.roleTags = Set.of(); // global
            c4.sortOrder = 40;
            c4.active = true;
            c4.persist();

            // Completion records for Mia: mark c1 and c2 completed
            CompletionRecord r1 = new CompletionRecord();
            r1.onboardingCase = mia;
            r1.contentItem = c1;
            r1.completed = true;
            r1.completionTimestamp = Instant.now();
            r1.persist();

            CompletionRecord r2 = new CompletionRecord();
            r2.onboardingCase = mia;
            r2.contentItem = c2;
            r2.completed = true;
            r2.completionTimestamp = Instant.now();
            r2.persist();

            // For Max none completed
        }

        // Create admin user if not exists (idempotent)
        try {
            LOG.info("Checking/creating admin user");
            if (com.example.onboardingtool.model.UserAccount.count("username", "admin") == 0) {
                LOG.info("Creating admin user");
                com.example.onboardingtool.model.UserAccount ua = new com.example.onboardingtool.model.UserAccount();
                ua.username = "admin";
                ua.firstName = "Admin";
                ua.lastName = "User";
                ua.role = com.example.onboardingtool.model.Role.ADMIN;
                ua.active = true;
                // hash password using bcrypt (at.favre.lib)
                ua.passwordHash = at.favre.lib.crypto.bcrypt.BCrypt.withDefaults().hashToString(12, "admin123".toCharArray());
                ua.persist();
                LOG.info("Admin user created");
            } else {
                LOG.info("Admin user already exists");
            }
        } catch (Exception e) {
            LOG.error("Failed to create admin user: " + e.getMessage(), e);
        }

        // Ensure Mia user exists and link to Mia onboarding case (idempotent)
        try {
            LOG.info("Ensuring Mia user and link to onboarding case");
            com.example.onboardingtool.model.OnboardingCase miaCase = OnboardingCase.find("firstName", "Mia").firstResult();
            if (miaCase != null) {
                LOG.info("Found Mia onboarding case id=" + miaCase.id);
                com.example.onboardingtool.model.UserAccount miaUser = com.example.onboardingtool.model.UserAccount.find("username", "mia").firstResult();
                if (miaUser == null) {
                    LOG.info("Creating Mia user");
                    miaUser = new com.example.onboardingtool.model.UserAccount();
                    miaUser.username = "mia";
                    miaUser.firstName = "Mia";
                    miaUser.lastName = "Muster";
                    miaUser.role = com.example.onboardingtool.model.Role.USER;
                    miaUser.active = true;
                    miaUser.passwordHash = at.favre.lib.crypto.bcrypt.BCrypt.withDefaults().hashToString(12, "test123".toCharArray());
                    miaUser.persist();
                    LOG.info("Mia user created");
                } else {
                    LOG.info("Mia user already exists id=" + miaUser.id);
                }
                if (miaCase.user == null) {
                    miaCase.user = miaUser;
                    miaCase.persist();
                    LOG.info("Linked Mia user to Mia onboarding case");
                } else {
                    LOG.info("Mia onboarding case already linked to user id=" + (miaCase.user == null ? "null" : miaCase.user.id));
                }
            } else {
                LOG.warn("Mia onboarding case not found; cannot create/link Mia user");
            }
        } catch (Exception e) {
            LOG.error("Failed to ensure Mia user/link: " + e.getMessage(), e);
        }

        LOG.info("DataLoader finished");
    }
}

