package com.crmbank.erp.ars.service;

import com.crmbank.erp.ars.mapper.ArsAutomationMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArsAutomationService {

    private final ArsAutomationMapper arsAutomationMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${asterisk.tts.script.path:/app/scripts/generate_tts.py}")
    private String ttsScriptPath;

    @Value("${asterisk.sounds.path:/var/lib/asterisk/sounds/custom/}")
    private String soundsPath;

    public List<Map<String, Object>> getScenarioList(String cmpycd) {
        return arsAutomationMapper.selectScenarioList(cmpycd);
    }

    public Map<String, Object> getScenarioDetail(String scenarioId) {
        Map<String, Object> result = new HashMap<>();
        result.put("master", arsAutomationMapper.selectScenarioMaster(scenarioId));
        result.put("nodes", arsAutomationMapper.selectScenarioNodes(scenarioId));
        return result;
    }

    @Transactional
    public void saveScenario(Map<String, Object> payload, String cmpycd, String userid) {
        String scenarioId = (String) payload.get("scenarioId");
        String scenarioNm = (String) payload.get("scenarioNm");
        String isActive = (String) payload.getOrDefault("isActive", "N");
        List<Map<String, Object>> nodes = (List<Map<String, Object>>) payload.get("nodes");

        if (scenarioId == null || scenarioId.trim().isEmpty()) {
            scenarioId = "SCN_" + System.currentTimeMillis();
        }

        Map<String, Object> masterParams = new HashMap<>();
        masterParams.put("scenario_id", scenarioId);
        masterParams.put("cmpycd", cmpycd);
        masterParams.put("scenario_nm", scenarioNm);
        masterParams.put("is_active", isActive);
        arsAutomationMapper.insertScenarioMaster(masterParams);

        // 기존 노드 삭제 후 재생성
        arsAutomationMapper.deleteScenarioNodes(scenarioId);

        if (nodes != null) {
            int dspord = 0;
            for (Map<String, Object> node : nodes) {
                String nodeId = (String) node.get("nodeId");
                if (nodeId == null || nodeId.trim().isEmpty()) {
                    nodeId = "NODE_" + UUID.randomUUID().toString().substring(0, 8);
                }
                String ttsText = (String) node.get("ttsText");
                String audioFile = nodeId + ".wav";

                // TTS 음원 생성 실행
                if (ttsText != null && !ttsText.trim().isEmpty()) {
                    generateTtsFile(nodeId, ttsText);
                }

                Map<String, Object> nodeParams = new HashMap<>();
                nodeParams.put("node_id", nodeId);
                nodeParams.put("scenario_id", scenarioId);
                nodeParams.put("parent_node_id", node.get("parentNodeId"));
                nodeParams.put("dtmf_key", node.getOrDefault("dtmfKey", "DEFAULT"));
                nodeParams.put("node_type", node.getOrDefault("nodeType", "MENU"));
                nodeParams.put("node_title", node.getOrDefault("nodeTitle", "새 블록"));
                nodeParams.put("tts_text", ttsText);
                nodeParams.put("audio_file", audioFile);
                nodeParams.put("target_queue", node.get("targetQueue"));
                nodeParams.put("target_exten", node.get("targetExten"));
                nodeParams.put("dspord", dspord++);

                arsAutomationMapper.insertNode(nodeParams);
            }
        }

        // 컴파일 이력 저장
        try {
            Map<String, Object> history = new HashMap<>();
            history.put("scenario_id", scenarioId);
            history.put("compile_json", objectMapper.writeValueAsString(payload));
            history.put("applied_status", "SUCCESS");
            history.put("applied_by", userid);
            arsAutomationMapper.insertCompileHistory(history);
        } catch (Exception e) {
            log.error("❌ [ARS History] 컴파일 이력 저장 실패: {}", e.getMessage());
        }
    }

    private void generateTtsFile(String nodeId, String text) {
        try {
            log.info("🎙️ [ARS TTS 생성] nodeId: {}, text: {}", nodeId, text);
            ProcessBuilder pb = new ProcessBuilder("python3", ttsScriptPath, nodeId, text);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                log.info("🎙️ [Python TTS Output] {}", line);
            }
            process.waitFor();
        } catch (Exception e) {
            log.error("❌ [ARS TTS 생성 실패] nodeId: {}, error: {}", nodeId, e.getMessage());
        }
    }
}
