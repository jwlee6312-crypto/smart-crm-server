package com.crmbank.erp.ars.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ArsNodeDto {
    @JsonAlias({"nodeId", "node_id", "nodeid"})
    private String nodeId;

    @JsonAlias({"scenarioId", "scenario_id", "scenarioid"})
    private String scenarioId;

    @JsonAlias({"parentNodeId", "parent_node_id", "parentnodeid"})
    private String parentNodeId;

    @JsonAlias({"dtmfKey", "dtmf_key", "dtmfkey"})
    private String dtmfKey;

    @JsonAlias({"nodeType", "node_type", "nodetype"})
    private String nodeType;

    @JsonAlias({"nodeTitle", "node_title", "nodetitle"})
    private String nodeTitle;

    @JsonAlias({"ttsText", "tts_text", "ttstext"})
    private String ttsText;

    @JsonAlias({"audioFile", "audio_file", "audiofile"})
    private String audioFile;

    @JsonAlias({"targetQueue", "target_queue", "targetqueue"})
    private String targetQueue;

    @JsonAlias({"targetExten", "target_exten", "targetexten"})
    private String targetExten;

    @JsonAlias({"timeout"})
    private Integer timeout;

    @JsonAlias({"fallbackAction", "fallback_action", "fallbackaction"})
    private String fallbackAction;

    @JsonAlias({"absenceTtsText", "absence_tts_text", "absencettstext"})
    private String absenceTtsText;

    @JsonAlias({"adTtsText", "ad_tts_text", "adttstext"})
    private String adTtsText;

    @JsonAlias({"dspord"})
    private Integer dspord;
}
