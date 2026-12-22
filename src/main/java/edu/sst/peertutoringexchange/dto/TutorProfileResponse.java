package edu.sst.peertutoringexchange.dto;

import java.util.Set;

public class TutorProfileResponse {

    private Long id;
    private String name;
    private String email;
    private String bio;
    private Set<String> tags;

    public TutorProfileResponse() {
    }

    public TutorProfileResponse(Long id, String name, String email, String bio, Set<String> tags) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.bio = bio;
        this.tags = tags;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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
