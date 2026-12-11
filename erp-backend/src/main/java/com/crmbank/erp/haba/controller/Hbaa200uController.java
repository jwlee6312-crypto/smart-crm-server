package com.crmbank.erp.haba.controller;

import com.crmbank.erp.comm.dto.UserSession;
import com.crmbank.erp.haba.dto.ScheduleDto;
import com.crmbank.erp.haba.service.Hbaa200uService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/haba/schedule")
@RequiredArgsConstructor
public class Hbaa200uController {

    private final Hbaa200uService hbaa200uService;

    @GetMapping("/list")
    public ResponseEntity<?> getScheduleList(
            @RequestParam(required = false) String sch_date,
            @RequestParam(required = false) String frdt,
            @RequestParam(required = false) String todt,
            @RequestParam(required = false) String keyword,
            HttpSession session) {
        UserSession user = (UserSession) session.getAttribute("user_session");
        String cmpycd = user != null ? user.getCmpycd() : "COIT";

        Map<String, Object> params = new HashMap<>();
        params.put("cmpycd", cmpycd);
        params.put("sch_date", sch_date);
        params.put("frdt", frdt);
        params.put("todt", todt);
        params.put("keyword", keyword);

        log.info("📋 [HBAA200U Controller] getScheduleList: params={}", params);
        return ResponseEntity.ok(hbaa200uService.getScheduleList(params));
    }

    @GetMapping("/monthly")
    public ResponseEntity<?> getMonthlySchedules(@RequestParam String ym, HttpSession session) {
        UserSession user = (UserSession) session.getAttribute("user_session");
        String cmpycd = user != null ? user.getCmpycd() : "COIT";

        log.info("📅 [HBAA200U Controller] getMonthlySchedules: cmpycd={}, ym={}", cmpycd, ym);
        return ResponseEntity.ok(hbaa200uService.getMonthlySchedules(cmpycd, ym));
    }

    @PostMapping("/save")
    public ResponseEntity<?> saveSchedule(@RequestBody ScheduleDto payload, HttpSession session) {
        UserSession user = (UserSession) session.getAttribute("user_session");
        String cmpycd = user != null ? user.getCmpycd() : "COIT";
        String userid = user != null ? user.getUserid() : "admin";

        log.info("💾 [HBAA200U Controller] saveSchedule: cmpycd={}, userid={}, payload={}", cmpycd, userid, payload);

        try {
            hbaa200uService.saveSchedule(payload, cmpycd, userid);
            return ResponseEntity.ok(Map.of("success", true, "message", "일정이 정상적으로 저장되었습니다."));
        } catch (Exception e) {
            log.error("❌ [HBAA200U Controller] saveSchedule Error: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PostMapping("/delete")
    public ResponseEntity<?> deleteSchedule(@RequestBody Map<String, Object> payload, HttpSession session) {
        UserSession user = (UserSession) session.getAttribute("user_session");
        String cmpycd = user != null ? user.getCmpycd() : "COIT";
        
        Object idObj = payload.get("id");
        if (idObj == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "삭제할 일정 ID가 없습니다."));
        }

        Long id = Long.parseLong(idObj.toString());
        log.info("🗑️ [HBAA200U Controller] deleteSchedule: cmpycd={}, id={}", cmpycd, id);

        try {
            hbaa200uService.deleteSchedule(id, cmpycd);
            return ResponseEntity.ok(Map.of("success", true, "message", "일정이 정상적으로 삭제되었습니다."));
        } catch (Exception e) {
            log.error("❌ [HBAA200U Controller] deleteSchedule Error: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
