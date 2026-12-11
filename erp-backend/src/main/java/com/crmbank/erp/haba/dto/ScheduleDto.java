package com.crmbank.erp.haba.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * 💡 전사 운영 캘린더 일정 DTO (tb_schedule)
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScheduleDto {
    @JsonProperty("id")
    private Long id;

    @JsonProperty("cmpycd")
    private String cmpycd;

    @JsonProperty("sch_date")
    private String sch_date;

    @JsonProperty("sch_time")
    private String sch_time;

    @JsonProperty("title")
    private String title;

    @JsonProperty("content")
    private String content;

    @JsonProperty("userid")
    private String userid;

    @JsonProperty("addtime")
    private LocalDateTime addtime;

    @JsonProperty("updtime")
    private LocalDateTime updtime;
}
