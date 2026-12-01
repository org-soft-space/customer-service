package org.softspace.customer.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Set;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UserProfileClientResponse(
        Set<UUID> guids
) {
}
