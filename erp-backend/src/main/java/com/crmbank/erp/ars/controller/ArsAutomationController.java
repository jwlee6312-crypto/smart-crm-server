package com.crmbank.erp.ars.controller;

import com.crmbank.erp.ars.dto.ArsScenarioRequestDto;
import com.crmbank.erp.ars.service.ArsAutomationService;
import com.crmbank.erp.comm.dto.UserSession;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/crm/ars")
@RequiredArgsConstructor
public class ArsAutomationController {

    private final ArsAutomationService arsAutomationService;

    @GetMapping("/scenario-list")
    public ResponseEntity<?> getScenarioList(HttpSession session) {
        UserSession user = (UserSession) session.getAttribute("user_session");
        String cmpycd = user != null ? user.getCmpycd() : "COIT";
        log.info("📋 [ARS Controller] getScenarioList called for cmpycd: {}", cmpycd);
        return ResponseEntity.ok(arsAutomationService.getScenarioList(cmpycd));
    }

    @GetMapping("/scenario-detail")
    public ResponseEntity<?> getScenarioDetail(
            @RequestParam(required = false) String scenarioId,
            @RequestParam(required = false) String scenarioid) {
        String id = scenarioId != null && !scenarioId.isEmpty() ? scenarioId : scenarioid;
        log.info("🔍 [ARS Controller] getScenarioDetail called for scenarioId: {}", id);
        return ResponseEntity.ok(arsAutomationService.getScenarioDetail(id));
    }

    @GetMapping("/check-open")
    public ResponseEntity<String> checkOpen() {
        return ResponseEntity.ok(arsAutomationService.checkOpenStatus());
    }

    @PostMapping("/scenario-save")
    public ResponseEntity<?> saveScenario(@RequestBody ArsScenarioRequestDto payload, HttpSession session) {
        UserSession user = (UserSession) session.getAttribute("user_session");
        String cmpycd = user != null ? user.getCmpycd() : "COIT";
        String userid = user != null ? user.getUserid() : "system";

        log.info("🚀 [ARS Controller] /scenario-save requested. cmpycd: {}, userid: {}, payload: {}", cmpycd, userid, payload);

        try {
            arsAutomationService.saveScenario(payload, cmpycd, userid);
            log.info("✅ [ARS Controller] /scenario-save completed successfully.");
            return ResponseEntity.ok(Map.of("success", true, "message", "ARS 시나리오가 성공적으로 저장 및 적용되었습니다."));
        } catch (Exception e) {
            log.error("❌ [ARS Controller] /scenario-save FAILED: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
