package com.example.onboardingtool.service;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.example.onboardingtool.model.UserAccount;
import com.example.onboardingtool.model.Role;
import com.example.onboardingtool.model.OnboardingCase;
import com.example.onboardingtool.model.Status;
import com.example.onboardingtool.dto.CreateUserRequest;
import com.example.onboardingtool.dto.CreateUserResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.HashSet;
import java.util.Collections;

@ApplicationScoped
public class UserService {

    public Optional<UserAccount> findByUsername(String username) {
        return UserAccount.find("username", username).firstResultOptional();
    }

    @Transactional
    public UserAccount createUser(String username, String plainPassword, String firstName, String lastName) {
        if (findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("username exists");
        }
        String hash = BCrypt.withDefaults().hashToString(12, plainPassword.toCharArray());
        UserAccount u = new UserAccount();
        u.username = username;
        u.passwordHash = hash;
        u.firstName = firstName;
        u.lastName = lastName;
        u.role = Role.USER;
        u.active = true;
        u.persist();
        return u;
    }

    @Transactional
    public CreateUserResponse createUserWithOnboarding(CreateUserRequest req) {
        if (req == null || req.username == null || req.password == null) {
            throw new IllegalArgumentException("invalid request");
        }
        if (findByUsername(req.username).isPresent()) {
            throw new IllegalArgumentException("username exists");
        }

        // functionName is required for normal USER accounts
        if (req.functionName == null || req.functionName.isBlank()) {
            throw new IllegalArgumentException("functionName required");
        }

        String hash = BCrypt.withDefaults().hashToString(12, req.password.toCharArray());
        UserAccount u = new UserAccount();
        u.username = req.username;
        u.passwordHash = hash;
        u.firstName = req.firstName;
        u.lastName = req.lastName;
        u.role = Role.USER;
        u.active = true;
        u.persist();

        // Always create an OnboardingCase for USER
        OnboardingCase oc = new OnboardingCase();
        oc.user = u;
        oc.function = req.functionName;
        oc.roleTags = req.roleTags == null ? new HashSet<>() : new HashSet<>(req.roleTags);
        oc.buddy = req.buddyName;
        oc.status = Status.PREPARED;
        oc.persist();

        CreateUserResponse resp = new CreateUserResponse();
        resp.userId = u.id;
        resp.username = u.username;
        resp.firstName = u.firstName;
        resp.lastName = u.lastName;
        resp.onboardingId = oc.id;
        resp.functionName = oc.function;
        resp.roleTags = List.copyOf(oc.roleTags);
        resp.buddyName = oc.buddy;
        resp.status = oc.status == null ? null : oc.status.name();
        return resp;
    }

    public Optional<UserAccount> authenticate(String username, String plainPassword) {
        Optional<UserAccount> uo = findByUsername(username);
        if (uo.isEmpty()) return Optional.empty();
        UserAccount u = uo.get();
        BCrypt.Result res = BCrypt.verifyer().verify(plainPassword.toCharArray(), u.passwordHash);
        if (res.verified && u.active) return Optional.of(u);
        return Optional.empty();
    }

    public List<UserAccount> listUsers() {
        return UserAccount.listAll();
    }
}
