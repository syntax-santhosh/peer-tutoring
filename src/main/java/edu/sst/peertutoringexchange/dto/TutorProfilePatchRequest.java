package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Partial update DTO for TutorProfile.
 * Omitted fields and explicit null values both leave the existing stored value unchanged.
 */
public class TutorProfilePatchRequest {

    @Size(max = 120, message = "Name must be at most 120 characters")
    private String name;

    @Email(message = "Email must be valid")
    @Size(max = 255, message = "Email must be at most 255 characters")
    private String email;

    @Size(max = 1000, message = "Bio must be at most 1000 characters")
    private String bio;

    private Set<String> tags;

    public TutorProfilePatchRequest() {
    }

    public TutorProfilePatchRequest(String name, String email, String bio, Set<String> tags) {
        this.name = name;
        this.email = email;
        this.bio = bio;
        this.tags = tags;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }
}
