package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * Partial update DTO for TutoringOffer.
 * Omitted fields and explicit null values both leave the existing stored value unchanged.
 */
public class TutoringOfferPatchRequest {

    @Size(max = 150, message = "Title must be at most 150 characters")
    private String title;

    @Size(max = 1000, message = "Description must be at most 1000 characters")
    private String description;

    private Set<String> tags;

    private Long ownerId;

    public TutoringOfferPatchRequest() {
    }

    public TutoringOfferPatchRequest(String title, String description, Set<String> tags, Long ownerId) {
        this.title = title;
        this.description = description;
        this.tags = tags;
        this.ownerId = ownerId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
