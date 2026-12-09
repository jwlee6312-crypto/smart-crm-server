package com.crmbank.erp.ars.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;

/**
 * 💡 ARS 시나리오 저장 요청 DTO
 * DB 컬럼명과 100% 일치하는 단일 소문자(snake_case) 규격
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ArsScenarioRequestDto {
    @JsonProperty("scenario_id")
    private String scenario_id;

    @JsonProperty("scenario_nm")
    private String scenario_nm;

    @JsonProperty("is_active")
    private String is_active;

    @JsonProperty("nodes")
    private List<ArsNodeDto> nodes;

    // 🚀 [호환 가터 메서드]
    public String getScenarioId() { return scenario_id; }
    public String getScenarioNm() { return scenario_nm; }
    public String getIsActive() { return is_active; }
}
