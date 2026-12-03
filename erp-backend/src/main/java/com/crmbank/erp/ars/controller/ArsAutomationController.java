package com.crmbank.erp.ars.controller;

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
        return ResponseEntity.ok(arsAutomationService.getScenarioList(cmpycd));
    }

    @GetMapping("/scenario-detail")
    public ResponseEntity<?> getScenarioDetail(@RequestParam String scenarioId) {
        return ResponseEntity.ok(arsAutomationService.getScenarioDetail(scenarioId));
    }

    @PostMapping("/scenario-save")
    public ResponseEntity<?> saveScenario(@RequestBody Map<String, Object> payload, HttpSession session) {
        UserSession user = (UserSession) session.getAttribute("user_session");
        String cmpycd = user != null ? user.getCmpycd() : "COIT";
        String userid = user != null ? user.getUserid() : "system";

        try {
            arsAutomationService.saveScenario(payload, cmpycd, userid);
            return ResponseEntity.ok(Map.of("success", true, "message", "ARS 시나리오가 성공적으로 저장 및 적용되었습니다."));
        } catch (Exception e) {
            log.error("❌ [ARS 저장 실패] {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
