package com.crmbank.erp.ars.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class ArsScenarioRequestDto {
    private String scenarioId;
    private String scenarioNm;
    private String isActive;
    private List<ArsNodeDto> nodes;
}
