package com.crmbank.erp.ars.service;

import com.crmbank.erp.ars.dto.ArsNodeDto;
import com.crmbank.erp.ars.dto.ArsScenarioRequestDto;
import com.crmbank.erp.ars.mapper.ArsAutomationMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArsAutomationService {

    private final ArsAutomationMapper arsAutomationMapper;
    private final ArsCompilerService arsCompilerService;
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

    public String checkOpenStatus() {
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Asia/Seoul"));
        DayOfWeek dow = now.getDayOfWeek();
        int hour = now.getHour();

        log.info("⏰ [ARS Time Check API] Current KST time: {}, dow: {}, hour: {}", now, dow, hour);

        if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
            return "CLOSING_HOLIDAY";
        }
        if (hour < 9 || hour >= 18) {
            return "CLOSING_WEEKDAY";
        }
        return "OPEN";
    }

    @Transactional
    public void saveScenario(ArsScenarioRequestDto payload, String cmpycd, String userid) {
        log.info("🚀 [ARS Service] saveScenario ENTRY. cmpycd={}, userid={}, payload={}", cmpycd, userid, payload);
        if (payload == null) {
            log.error("❌ [ARS Service] payload is NULL!");
            throw new IllegalArgumentException("ARS 시나리오 페이로드가 비어있습니다.");
        }

        try {
            log.info("📥 [ARS DTO Payload JSON] {}", objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.warn("⚠️ [ARS JSON Serialization failed]: {}", e.getMessage());
        }

        String scenarioId = payload.getScenarioId();
        if (scenarioId == null || scenarioId.trim().isEmpty()) {
            scenarioId = "SCN_" + System.currentTimeMillis();
        }

        String scenarioNm = payload.getScenarioNm();
        if (scenarioNm == null || scenarioNm.trim().isEmpty()) {
            scenarioNm = "기본 ARS 시나리오";
        }

        String isActive = payload.getIsActive();
        if (isActive == null || isActive.trim().isEmpty()) {
            isActive = "Y";
        }

        List<ArsNodeDto> nodes = payload.getNodes();
        log.info("📊 [ARS Service] Parsed scenarioId={}, scenarioNm={}, isActive={}, nodesCount={}", 
            scenarioId, scenarioNm, isActive, (nodes != null ? nodes.size() : 0));

        Map<String, Object> masterParams = new HashMap<>();
        masterParams.put("scenario_id", scenarioId);
        masterParams.put("cmpycd", cmpycd);
        masterParams.put("scenario_nm", scenarioNm);
        masterParams.put("is_active", isActive);
        arsAutomationMapper.insertScenarioMaster(masterParams);
        log.info("💾 [ARS Service] Master saved successfully.");

        if ("Y".equals(isActive)) {
            arsAutomationMapper.deactivateOtherScenarios(cmpycd, scenarioId);
            log.info("🔄 [ARS Service] Deactivated other scenarios for cmpycd={}", cmpycd);
        }

        // 기존 노드 삭제 후 재생성
        arsAutomationMapper.deleteScenarioNodes(scenarioId);
        log.info("🗑️ [ARS Service] Deleted existing nodes for scenarioId={}", scenarioId);

        if (nodes != null) {
            int dspord = 0;
            for (ArsNodeDto node : nodes) {
                if (node.getNode_id() == null || node.getNode_id().trim().isEmpty()) {
                    node.setNode_id("NODE_" + UUID.randomUUID().toString().substring(0, 8));
                }
                node.setScenario_id(scenarioId);
                if (node.getDtmf_key() == null || node.getDtmf_key().trim().isEmpty()) {
                    node.setDtmf_key("DEFAULT");
                }
                if (node.getNode_type() == null || node.getNode_type().trim().isEmpty()) {
                    node.setNode_type("MENU");
                }
                if (node.getNode_title() == null || node.getNode_title().trim().isEmpty()) {
                    node.setNode_title("새 블록");
                }
                if (node.getTimeout() == null) {
                    node.setTimeout(25);
                }
                if (node.getFallback_action() == null || node.getFallback_action().trim().isEmpty()) {
                    node.setFallback_action("AD_HOLD");
                }

                node.setAudio_file(node.getNode_id() + ".wav");
                node.setDspord(dspord++);

                log.info("➕ [ARS Service] Inserting node: id={}, title={}, type={}, dtmf={}, tts={}", 
                    node.getNode_id(), node.getNode_title(), node.getNode_type(), node.getDtmf_key(), node.getTts_text());

                // TTS 음원 생성 실행
                if (node.getTts_text() != null && !node.getTts_text().trim().isEmpty()) {
                    generateTtsFile(node.getNode_id(), node.getTts_text());
                }
                if (node.getAbsence_tts_text() != null && !node.getAbsence_tts_text().trim().isEmpty()) {
                    generateTtsFile(node.getNode_id() + "_abs", node.getAbsence_tts_text());
                }
                if (node.getAd_tts_text() != null && !node.getAd_tts_text().trim().isEmpty()) {
                    generateTtsFile(node.getNode_id() + "_ad", node.getAd_tts_text());
                }

                arsAutomationMapper.insertNode(node);
            }
        }
        log.info("✨ [ARS Service] All nodes inserted successfully.");

        // 컴파일 및 아스테리스크 다이얼플랜 동적 반영 실행
        try {
            arsCompilerService.compileAndApply(scenarioId);
        } catch (Exception e) {
            log.error("❌ [ARS Compiler] 아스테리스크 다이얼플랜 컴파일 적용 실패: {}", e.getMessage(), e);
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
