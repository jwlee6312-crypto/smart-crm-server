package com.crmbank.erp.ars.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ArsScenarioRequestDto {
    @JsonAlias({"scenarioId", "scenario_id", "scenarioid"})
    private String scenarioId;

    @JsonAlias({"scenarioNm", "scenario_nm", "scenarionm"})
    private String scenarioNm;

    @JsonAlias({"isActive", "is_active", "isactive"})
    private String isActive;

    @JsonAlias({"nodes"})
    private List<ArsNodeDto> nodes;
}
