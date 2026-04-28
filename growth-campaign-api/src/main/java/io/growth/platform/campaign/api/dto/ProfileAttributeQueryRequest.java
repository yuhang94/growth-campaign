package io.growth.platform.campaign.api.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProfileAttributeQueryRequest {

    private String userId;
    private LocalDateTime contextTime;
    private List<String> attributeKeys;
}