package com.example.onboardingtool.dto;

import java.util.List;

public class CreateUserRequest {
    public String username;
    public String password;
    public String firstName;
    public String lastName;

    // optional onboarding info (admin may provide)
    public String functionName;
    public List<String> roleTags;
    public String buddyName;
}
