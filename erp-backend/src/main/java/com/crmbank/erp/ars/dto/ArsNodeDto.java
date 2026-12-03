package com.crmbank.erp.ars.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class ArsNodeDto {
    private String nodeId;
    private String parentNodeId;
    private String dtmfKey;
    private String nodeType;
    private String nodeTitle;
    private String ttsText;
    private String targetQueue;
    private String targetExten;
    private Integer timeout;
    private String fallbackAction;
    private String absenceTtsText;
    private String adTtsText;
}
