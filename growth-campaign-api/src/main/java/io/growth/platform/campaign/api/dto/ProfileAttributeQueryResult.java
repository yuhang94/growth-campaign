package io.growth.platform.campaign.api.dto;

import lombok.Data;

import java.util.Map;

@Data
public class ProfileAttributeQueryResult {

    private String userId;
    private Map<String, String> attributes;
}