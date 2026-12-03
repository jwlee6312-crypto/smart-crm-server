package com.crmbank.erp.comm.controller;

import com.crmbank.erp.comm.service.CommService;
import com.crmbank.erp.comm.dto.UserSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/comm")
@RequiredArgsConstructor
public class CommController {

    private final CommService commService;

    @RequestMapping(value = {"/login", "/login/"}, method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> login(@RequestBody(required = false) Map<String, String> data,
                                  @RequestParam(required = false) Map<String, String> params,
                                  HttpServletRequest request) {
        String cmpycd = data != null && data.containsKey("cmpycd") ? data.get("cmpycd") : (params != null ? params.get("cmpycd") : "smart");
        String userid = data != null && data.containsKey("userid") ? data.get("userid") : (params != null ? params.get("userid") : "admin");
        String passwd = data != null && data.containsKey("passwd") ? data.get("passwd") : (params != null ? params.get("passwd") : "");

        log.info("📡 [로그인 시도] IP: {}, cmpycd: {}, userid: {}", request.getRemoteAddr(), cmpycd, userid);
        try {
            UserSession user = commService.login(cmpycd, userid, passwd, request.getRemoteAddr());
            HttpSession session = request.getSession(true);
            session.setAttribute("user_session", user);
            
            // 🚀 [보안/호환성] 개별 세션 속성 누락 없이 전체 바인딩
            session.setAttribute("cmpycd", user.getCmpycd());
            session.setAttribute("cmpynm", user.getCmpynm());
            session.setAttribute("userid", user.getUserid());
            session.setAttribute("usernm", user.getUsernm());
            session.setAttribute("deptcd", user.getDeptcd());
            session.setAttribute("deptnm", user.getDeptnm());
            session.setAttribute("usergrp", user.getUsergrp());
            session.setAttribute("email", user.getEmail());
            session.setAttribute("hpno", user.getHpno());
            session.setAttribute("inner_no", user.getInner_no());
            session.setAttribute("salsyn", user.getSalsyn());
            session.setAttribute("status", user.getStatus());
            session.setAttribute("routing_mode", user.getRouting_mode());
            session.setAttribute("photo_path", user.getPhoto_path());
            
            log.info("✅ [로그인 성공] UserID: {}, UserNM: {}", user.getUserid(), user.getUsernm());
            return ResponseEntity.ok(user);
        } catch (Exception e) { 
            log.error("❌ [로그인 에러] ID: {}, Error: {}", userid, e.getMessage());
            return ResponseEntity.badRequest().body(e.getMessage()); 
        }
    }

    @RequestMapping(value = {"/logout", "/logout/"}, method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<?> logout(HttpSession session) { 
        session.invalidate(); 
        return ResponseEntity.ok("로그아웃"); 
    }

    @RequestMapping(value = {"/session", "/session/"}, method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<?> getSession(HttpSession session) {
        UserSession user = (UserSession) session.getAttribute("user_session");
        return user == null ? ResponseEntity.ok().build() : ResponseEntity.ok(user);
    }

    /** 🌐 웹 전용 대메뉴 조회 */
    @RequestMapping(value = {"/top-menus", "/top-menus/"}, method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<List<Map<String, Object>>> getTopMenus() { 
        log.info("🔍 [GET/POST /comm/top-menus] 상단 대메뉴 조회 요청 수신");
        List<Map<String, Object>> list = commService.getTopMenus();
        log.info("📦 [GET/POST /comm/top-menus] 상단 대메뉴 DB 결과: {} 건", list != null ? list.size() : 0);
        return ResponseEntity.ok(list); 
    }

    /** 📱 모바일 전용 대메뉴 조회 */
    @RequestMapping(value = {"/top-menus-mobile", "/top-menus-mobile/"}, method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<List<Map<String, Object>>> getTopMenusMobile() { 
        return ResponseEntity.ok(commService.getTopMenusMobile()); 
    }

    @RequestMapping(value = {"/HA00_200S_STR", "/HA00_200S_STR/"}, method = {RequestMethod.POST, RequestMethod.GET})
    public ResponseEntity<List<Map<String, Object>>> execLeftMenu(@RequestBody(required = false) Map<String, Object> params,
                                                                  @RequestParam(required = false) Map<String, String> queryParams,
                                                                  HttpSession session) {
        UserSession user = (UserSession) session.getAttribute("user_session");
        String cmpycd = user != null && user.getCmpycd() != null ? user.getCmpycd() : "COIT";
        String usergrp = user != null && user.getUsergrp() != null ? user.getUsergrp() : "10";
        String userid = user != null && user.getUserid() != null ? user.getUserid() : "admin";

        String upmucd = params != null && params.containsKey("upmucd") ? String.valueOf(params.get("upmucd")) 
                      : (queryParams != null ? queryParams.getOrDefault("upmucd", "") : "");
        String targetUserId = params != null && params.containsKey("userid") ? String.valueOf(params.get("userid")) 
                            : (queryParams != null ? queryParams.getOrDefault("userid", userid) : userid);

        log.info("🔍 [POST/GET /comm/HA00_200S_STR] 좌측 메뉴 조회 요청 수신 -> SessionUser: {}, Params: cmpycd={}, targetUserId={}, upmucd={}, usergrp={}", 
            user != null ? user.getUserid() : "NULL_SESSION", cmpycd, targetUserId, upmucd, usergrp);

        List<Map<String, Object>> list = commService.getLeftMenus(cmpycd, targetUserId, upmucd, usergrp);
        log.info("📦 [POST/GET /comm/HA00_200S_STR] 좌측 메뉴 DB 리턴: {} 건", list != null ? list.size() : 0);
        return ResponseEntity.ok(list);
    }

    @PostMapping("/getProgramList")
    public ResponseEntity<List<Map<String, Object>>> getProgramList(@RequestBody Map<String, Object> data) {
        return ResponseEntity.ok(commService.getProgramList(data));
    }
}
