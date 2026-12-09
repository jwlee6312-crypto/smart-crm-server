package com.crmbank.erp.ars.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 💡 ARS 노드 테이블 (ars_node_tbl) DTO
 * DB 컬럼명과 100% 일치하는 단일 소문자(snake_case) 규격
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ArsNodeDto {
    @JsonProperty("node_id")
    private String node_id;

    @JsonProperty("scenario_id")
    private String scenario_id;

    @JsonProperty("parent_node_id")
    private String parent_node_id;

    @JsonProperty("dtmf_key")
    private String dtmf_key;

    @JsonProperty("node_type")
    private String node_type;

    @JsonProperty("node_title")
    private String node_title;

    @JsonProperty("tts_text")
    private String tts_text;

    @JsonProperty("audio_file")
    private String audio_file;

    @JsonProperty("target_queue")
    private String target_queue;

    @JsonProperty("target_exten")
    private String target_exten;

    @JsonProperty("timeout")
    private Integer timeout;

    @JsonProperty("fallback_action")
    private String fallback_action;

    @JsonProperty("absence_tts_text")
    private String absence_tts_text;

    @JsonProperty("ad_tts_text")
    private String ad_tts_text;

    @JsonProperty("dspord")
    private Integer dspord;
}
