package com.crmbank.erp.hsaa.service;

import com.crmbank.erp.hsaa.dto.*;
import com.crmbank.erp.hsaa.mapper.HsaaMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class HsaaService {

    private final HsaaMapper hsaaMapper;
    private final com.crmbank.erp.comm.service.FileStorageService fileStorageService;
//    @org.springframework.beans.factory.annotation.Qualifier("erpJdbcTemplate")
    private final org.springframework.jdbc.core.JdbcTemplate erpJdbcTemplate;

    public List<SalesUserDto> getSalesUserList(String cmpycd) {
        return hsaaMapper.getSalesUserList(cmpycd);
    }

    public List<Hsaa600tDto> getSalesTargetList(String cmpycd, String yyyy, String userid) {
        return hsaaMapper.getSalesTargetList(cmpycd, yyyy, userid);
    }

    @Transactional
    public void saveSalesTargets(List<Hsaa600tDto> targets, String cmpycd, String userid, String deptcd) {
        String curYmd = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());
        for (Hsaa600tDto target : targets) {
            target.setCmpycd(cmpycd);
            target.setUserid(userid);
            target.setDeptcd(deptcd);
            target.setUpdemp(userid);
            target.setAddtime(curYmd);
            target.setUpdtime(curYmd);
            
            if (hsaaMapper.checkExists(target) > 0) {
                hsaaMapper.updateSalesTarget(target);
            } else {
                hsaaMapper.insertSalesTarget(target);
            }
        }
    }

    // --- HSAA100U 통합 관리 서비스 ---

    public List<Hsaa200tDto> getSalesMasterList(String cmpycd, String fromdt, String todt, String schcustnm, String userid) {
        return hsaaMapper.selectSalesMasterList(cmpycd, fromdt.replace("-", ""), todt.replace("-", ""), schcustnm, userid);
    }

    public Map<String, Object> getSalesDetail(String cmpycd, String salesid) {
        Map<String, Object> result = new HashMap<>();
        Hsaa200tDto masterReq = new Hsaa200tDto();
        masterReq.setCmpycd(cmpycd);
        masterReq.setSalesid(salesid);
        
        result.put("master", hsaaMapper.selectSalesMaster(masterReq));
        
        Hsaa810tDto itemReq = new Hsaa810tDto();
        itemReq.setCmpycd(cmpycd);
        itemReq.setSalesid(salesid);
        result.put("items", hsaaMapper.selectItemList(itemReq));
        
        return result;
    }

    @Transactional
    public String saveSalesMaster(Hsaa200tDto master, List<Hsaa810tDto> items) {
        String curYmd = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());
        
        // 모든 일자 정보 8자리(YYYYMMDD)로 보정
        master.setAddtime(cleanDate(master.getAddtime()));
        master.setForedt(cleanDate(master.getForedt()));
        master.setForedelivdt(cleanDate(master.getForedelivdt()));
        master.setLastmtdt(cleanDate(master.getLastmtdt()));
        master.setRealdt(cleanDate(master.getRealdt()));
        master.setFaildt(cleanDate(master.getFaildt()));
        master.setHoldondt(cleanDate(master.getHoldondt()));
        master.setReportdt(cleanDate(master.getReportdt()));
        
        // 시스템 날짜 설정
        if (master.getAddtime() == null || master.getAddtime().isEmpty()) master.setAddtime(curYmd);
        master.setUpdtime(curYmd);

        // 데이터 길이 초과 방지를 위한 안전 처리
        if (master.getSalestitle() != null && master.getSalestitle().length() > 100) {
            master.setSalestitle(master.getSalestitle().substring(0, 100));
        }

        if (master.getSalesid() == null || master.getSalesid().isEmpty()) {
            String yymm = (master.getAddtime() != null && master.getAddtime().length() >= 6) ? master.getAddtime().substring(0, 6) : new java.text.SimpleDateFormat("yyyyMM").format(new java.util.Date());
            String newId = hsaaMapper.generateSalesId(master.getCmpycd(), yymm);
            master.setSalesid(newId);

            // 🚀 [1] 영업건 최초 상태는 무조건 100 (고객접촉)으로 setting
            if (master.getState() == null || master.getState().trim().isEmpty()) {
                master.setState("100");
            }

            hsaaMapper.insertSalesMaster(master);

            // 🚀 [2] 영업건 신규 등록 시 hsaa310t_tbl 단계변동 자동 생성
            // - 등록일자 (addtime) => 단계변동일 (chngdt / foredelivdt)
            // - 변경전 상태: 100
            // - 변경후 상태: 100
            // - userid: 세션 userid
            // - remark: '영업건 등록 단계변동'
            Hsaa310tDto initialStage = new Hsaa310tDto();
            initialStage.setCmpycd(master.getCmpycd());
            initialStage.setCustcd(master.getCustcd());
            initialStage.setSalesid(newId);
            initialStage.setUserid(master.getUserid() != null ? master.getUserid() : master.getUpdemp());
            initialStage.setSer("001");
            initialStage.setChngdt(master.getAddtime());
            initialStage.setForedelivdt(master.getForedelivdt() != null && !master.getForedelivdt().isEmpty() ? master.getForedelivdt() : master.getAddtime());
            initialStage.setBfstate("100");
            initialStage.setState("100");
            initialStage.setRemark("영업건 등록 단계변동");
            initialStage.setAddtime(curYmd);
            initialStage.setUpdtime(curYmd);
            initialStage.setUpdemp(master.getUpdemp() != null ? master.getUpdemp() : master.getUserid());
            hsaaMapper.insertStage(initialStage);
            log.info("🚀 [HSAA100U] 영업건 신규 등록 시 단계변동(hsaa310t_tbl) 자동 생성 완료: salesid={}, userid={}", newId, initialStage.getUserid());
        } else {
            // 🔒 [보완] 영업건 마스터 수정 시 state(진행상태) 임의 수정 원천 차단
            // 진행상태(state)는 오직 단계변동(saveStage) 및 상담일지(saveDiary)를 통해서만 변경 가능
            master.setState(null);
            hsaaMapper.updateSalesMaster(master);
            log.info("🔒 [HSAA100U] 영업마스터 수정 완료 (state 변경 금지 안전 적용): salesid={}", master.getSalesid());
        }

        // 품목 정보 갱신 (전체 삭제 후 재등록)
        Hsaa810tDto itemDelReq = new Hsaa810tDto();
        itemDelReq.setCmpycd(master.getCmpycd());
        itemDelReq.setSalesid(master.getSalesid());
        hsaaMapper.deleteItemsBySalesId(itemDelReq);

        if (items != null) {
            int serIdx = 1;
            for (Hsaa810tDto item : items) {
                if (item.getItemnm() == null || item.getItemnm().isEmpty()) continue;
                item.setCmpycd(master.getCmpycd());
                item.setCustcd(master.getCustcd());
                item.setSalesid(master.getSalesid());
                item.setSer(String.format("%03d", serIdx++));
                item.setUpdemp(master.getUpdemp());
                hsaaMapper.insertItem(item);
            }
        }
        return master.getSalesid();
    }

    @Transactional
    public void deleteSalesMaster(Hsaa200tDto dto) {
        hsaaMapper.deleteSalesMaster(dto);
    }

    public List<Hsaa300tDto> getDiaryList(String cmpycd, String salesid) {
        Hsaa300tDto req = new Hsaa300tDto();
        req.setCmpycd(cmpycd);
        req.setSalesid(salesid);
        List<Hsaa300tDto> list = hsaaMapper.selectDiaryList(req);
        for (Hsaa300tDto dto : list) {
            try {
                Map<String, Object> extra = erpJdbcTemplate.queryForMap(
                    "SELECT action_item, action_status, next_meet_dt, next_meet_agenda FROM hsaa300t_tbl WHERE cmpycd = ? AND salesid = ? AND ser = ?",
                    dto.getCmpycd(), dto.getSalesid(), dto.getSer()
                );
                if (extra != null) {
                    Object ai = extra.get("action_item");
                    if (ai != null) dto.setActionitem(String.valueOf(ai));
                    Object as = extra.get("action_status");
                    if (as != null) dto.setActionstatus(String.valueOf(as));
                    Object nmd = extra.get("next_meet_dt");
                    if (nmd != null) dto.setNextmeetdt(String.valueOf(nmd));
                    Object nma = extra.get("next_meet_agenda");
                    if (nma != null) dto.setNextmeetagenda(String.valueOf(nma));
                }
            } catch (Exception e) {
                log.error("❌ [getDiaryList Extra Query Error] salesid={}, ser={}, err={}", dto.getSalesid(), dto.getSer(), e.getMessage());
            }
        }
        return list;
    }

    @Transactional
    public void saveDiary(Hsaa300tDto diary) {
        String curYmd = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());
        
        // 일자 정보 보정
        diary.setContdt(cleanDate(diary.getContdt()));
        diary.setChngdt(cleanDate(diary.getChngdt()));

        // STARTDATE가 필수인 경우 상담일자로 기본값 설정 (UI에서 제외되었으므로)
        if (diary.getStartdate() == null || diary.getStartdate().isEmpty()) {
            diary.setStartdate(diary.getContdt());
        } else {
            diary.setStartdate(cleanDate(diary.getStartdate()));
        }
        
        // DIARY_CONTENT 기본값 처리
        if (diary.getDiarycontent() == null) diary.setDiarycontent("");
        if (diary.getActionstatus() == null || diary.getActionstatus().isEmpty()) {
            diary.setActionstatus("N");
        }
        
        // 시스템 날짜 강제화
        diary.setAddtime(curYmd);
        diary.setUpdtime(curYmd);

        // Boolean 성격의 필드 처리 (truncation 방지)
        diary.setReportyn(parseYn(diary.getReportyn()));

        // 단계변동(tostate)은 사용자가 명시적으로 선택하고 현재 상태와 다를 때만 처리
        Hsaa200tDto masterReq = new Hsaa200tDto();
        masterReq.setCmpycd(diary.getCmpycd());
        masterReq.setSalesid(diary.getSalesid());
        Hsaa200tDto currentMaster = hsaaMapper.selectSalesMaster(masterReq);
        String currentState = currentMaster != null ? currentMaster.getState() : "100";

        log.info("📌 [saveDiary Entry] cmpycd={}, salesid={}, ser={}, contdt={}", diary.getCmpycd(), diary.getSalesid(), diary.getSer(), diary.getContdt());
        log.info("📌 [saveDiary Fields Debug] actionitem={}, actionstatus={}, nextmeetdt={}, nextmeetagenda={}",
            diary.getActionitem(), diary.getActionstatus(), diary.getNextmeetdt(), diary.getNextmeetagenda());

        if (diary.getSer() == null || diary.getSer().isEmpty() || "0".equals(diary.getSer())) {
            int nextSer = hsaaMapper.nextDiarySer(diary);
            diary.setSer(String.format("%03d", nextSer));
            log.info("📌 [saveDiary] Executing INSERT with ser={}", diary.getSer());
            hsaaMapper.insertDiary(diary);
        } else {
            log.info("📌 [saveDiary] Executing UPDATE for ser={}", diary.getSer());
            hsaaMapper.updateDiary(diary);
        }

        // 1. 단계 변동 처리 및 마스터 업데이트
        Hsaa200tDto masterUpdate = new Hsaa200tDto();
        masterUpdate.setCmpycd(diary.getCmpycd());
        masterUpdate.setSalesid(diary.getSalesid());
        masterUpdate.setUpdemp(diary.getUpdemp());
        masterUpdate.setUpdtime(curYmd);
        masterUpdate.setLastmtdt(diary.getContdt());

        if (diary.getTostate() != null && !diary.getTostate().isEmpty() && !diary.getTostate().equals(currentState)) {
            try {
                int currNum = Integer.parseInt(currentState);
                int toNum = Integer.parseInt(diary.getTostate());
                if (currNum < 900 && toNum < 900 && currNum > toNum) {
                    throw new IllegalArgumentException("영업단계를 이전 단계(" + currentState + " -> " + diary.getTostate() + ")로 후퇴시킬 수 없습니다.");
                }
            } catch (NumberFormatException ignored) {}

            Hsaa310tDto stage = new Hsaa310tDto();
            stage.setCmpycd(diary.getCmpycd());
            stage.setCustcd(diary.getCustcd());
            stage.setSalesid(diary.getSalesid());
            stage.setUserid(diary.getUserid());
            stage.setBfstate(currentState);
            stage.setState(diary.getTostate());
            stage.setChngdt(diary.getContdt()); // 변동일은 상담일 기준
            if (stage.getCustcd() == null || stage.getCustcd().isEmpty()) {
                Hsaa200tDto masterReq2 = new Hsaa200tDto();
                masterReq2.setCmpycd(stage.getCmpycd());
                masterReq2.setSalesid(stage.getSalesid());
                Hsaa200tDto master = hsaaMapper.selectSalesMaster(masterReq2);
                if (master != null) {
                    stage.setCustcd(master.getCustcd());
                }
            }
            stage.setSer(String.format("%03d", hsaaMapper.nextStageSer(stage)));
            stage.setWincd(diary.getWincd());
            stage.setFailcd(diary.getFailcd());
            stage.setHoldcd(diary.getHoldcd());
            stage.setRealdt(cleanDate(diary.getRealdt()));
            stage.setRealamt(diary.getRealamt());
            stage.setRemark(diary.getRemark());
            stage.setAddtime(curYmd);
            stage.setUpdtime(curYmd);
            stage.setUpdemp(diary.getUpdemp());
            hsaaMapper.insertStage(stage);

            masterUpdate.setState(diary.getTostate());
            
            // 상태에 따른 일자 업데이트
            if ("900".equals(diary.getTostate())) {
                masterUpdate.setRealdt(cleanDate(diary.getRealdt()));
                masterUpdate.setRealamt(diary.getRealamt());
                masterUpdate.setWincd(diary.getWincd());
            } else if ("910".equals(diary.getTostate()) || "930".equals(diary.getTostate())) {
                masterUpdate.setFaildt(diary.getContdt());
                masterUpdate.setFailcd(diary.getFailcd());
            } else if ("920".equals(diary.getTostate())) {
                masterUpdate.setHoldondt(cleanDate(diary.getHoldondt()));
                masterUpdate.setHoldcd(diary.getHoldcd());
            }
        }
        hsaaMapper.updateSalesMaster(masterUpdate);
    }

    @Transactional
    public void saveStage(Hsaa310tDto stage) {
        String curYmd = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());
        stage.setChngdt(cleanDate(stage.getChngdt()));
        stage.setRealdt(cleanDate(stage.getRealdt()));
        stage.setForedelivdt(cleanDate(stage.getForedelivdt()));

        if (stage.getCustcd() == null || stage.getCustcd().isEmpty() || stage.getUserid() == null || stage.getUserid().isEmpty()) {
            Hsaa200tDto masterReq = new Hsaa200tDto();
            masterReq.setCmpycd(stage.getCmpycd());
            masterReq.setSalesid(stage.getSalesid());
            Hsaa200tDto master = hsaaMapper.selectSalesMaster(masterReq);
            if (master != null) {
                if (stage.getCustcd() == null || stage.getCustcd().isEmpty()) {
                    stage.setCustcd(master.getCustcd());
                }
                if (stage.getUserid() == null || stage.getUserid().isEmpty()) {
                    stage.setUserid(master.getUserid());
                }
            }
        }

        stage.setSer(String.format("%03d", hsaaMapper.nextStageSer(stage)));
        
        // 시스템 날짜 설정
        stage.setAddtime(curYmd);
        stage.setUpdtime(curYmd);
        
        hsaaMapper.insertStage(stage);

        // 영업 마스터 상태 및 결과 업데이트
        Hsaa200tDto masterUpdate = new Hsaa200tDto();
        masterUpdate.setCmpycd(stage.getCmpycd());
        masterUpdate.setSalesid(stage.getSalesid());
        masterUpdate.setState(stage.getState());
        masterUpdate.setWincd(stage.getWincd());
        masterUpdate.setFailcd(stage.getFailcd());
        masterUpdate.setHoldcd(stage.getHoldcd());
        masterUpdate.setSalesremark(stage.getRemark());
        masterUpdate.setUpdemp(stage.getUpdemp());
        masterUpdate.setUpdtime(curYmd);

        // 상태에 따른 일자/금액 매핑
        if ("900".equals(stage.getState())) {
            masterUpdate.setRealdt(cleanDate(stage.getRealdt()));
            masterUpdate.setRealamt(stage.getRealamt());
        } else if ("910".equals(stage.getState()) || "930".equals(stage.getState())) {
            masterUpdate.setFaildt(stage.getChngdt());
        } else if ("920".equals(stage.getState())) {
            masterUpdate.setHoldondt(stage.getChngdt() != null ? stage.getChngdt() : curYmd);
        }
        
        hsaaMapper.updateSalesMaster(masterUpdate);
        log.info("🚀 [HSAA] 단계변동 저장 및 hsaa200t_tbl.state 마스터 상태 100% 동기화 완료: salesid={}, state={}", stage.getSalesid(), stage.getState());
    }

    @Transactional
    public void deleteDiary(Hsaa300tDto dto) {
        hsaaMapper.deleteDiary(dto);
    }

    public List<Hsaa100tDto> getKeymanList(String cmpycd, String custcd) {
        Hsaa100tDto req = new Hsaa100tDto();
        req.setCmpycd(cmpycd);
        req.setCustcd(custcd);
        return hsaaMapper.selectKeymanList(req);
    }

    @Transactional
    public void saveKeyman(Hsaa100tDto keyman) {
        keyman.setBirthday(cleanDate(keyman.getBirthday()));

        if (keyman.getCustid() == null || keyman.getCustid().isEmpty()) {
            keyman.setCustid(hsaaMapper.generateKeymanId(keyman.getCmpycd()));
            hsaaMapper.insertKeyman(keyman);
        } else {
            hsaaMapper.updateKeyman(keyman);
        }

        // 주소록 및 전화번호부 동기화
        hsaaMapper.syncHsba130t(keyman);
        if (keyman.getCusttel() != null && !keyman.getCusttel().isEmpty()) {
            hsaaMapper.syncPhoneNumberMap(keyman.getCusttel().replace("-", ""), "1", keyman.getCustcd(), keyman.getName(), keyman.getUpdemp());
        }
        if (keyman.getHpno() != null && !keyman.getHpno().isEmpty()) {
            hsaaMapper.syncPhoneNumberMap(keyman.getHpno().replace("-", ""), "2", keyman.getCustcd(), keyman.getName(), keyman.getUpdemp());
        }
    }

    @Transactional
    public void deleteKeyman(Hsaa100tDto dto) {
        hsaaMapper.deleteKeyman(dto);
    }

    public List<Hsaa310tDto> getStageList(String cmpycd, String salesid, String custcd) {
        Hsaa310tDto req = new Hsaa310tDto();
        req.setCmpycd(cmpycd);
        req.setSalesid(salesid);
        req.setCustcd(custcd);
        return hsaaMapper.selectStageList(req);
    }

    public List<Hsaa320tDto> getDocsList(String cmpycd, String salesid, String custcd) {
        Hsaa320tDto req = new Hsaa320tDto();
        req.setCmpycd(cmpycd);
        req.setSalesid(salesid);
        req.setCustcd(custcd);
        return hsaaMapper.selectDocsList(req);
    }

    @Transactional
    public void saveDoc(Hsaa320tDto doc, org.springframework.web.multipart.MultipartFile file) {
        String curYmd = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());
        
        if (file != null && !file.isEmpty()) {
            String originalFilename = file.getOriginalFilename();
            doc.setFilename(originalFilename);
            
            // 💡 저장 경로 정책: storage/{cmpycd}/sfa/
            String subPath = doc.getCmpycd() + "/sfa";
            try {
                fileStorageService.saveFileToPath(file, subPath, originalFilename);
                log.info("📁 [HSAA] 파일 업로드 완료: {}/{}", subPath, originalFilename);
            } catch (java.io.IOException e) {
                log.error("❌ [HSAA] 파일 저장 실패: {}", e.getMessage());
                throw new RuntimeException("파일 물리 저장 중 오류가 발생했습니다.");
            }
        }

        if (doc.getRegdt() == null || doc.getRegdt().isEmpty()) {
            doc.setRegdt(curYmd);
        } else {
            doc.setRegdt(cleanDate(doc.getRegdt()));
        }

        if (doc.getCustcd() == null || doc.getCustcd().isEmpty()) {
            Hsaa200tDto masterReq = new Hsaa200tDto();
            masterReq.setCmpycd(doc.getCmpycd());
            masterReq.setSalesid(doc.getSalesid());
            Hsaa200tDto master = hsaaMapper.selectSalesMaster(masterReq);
            if (master != null) {
                doc.setCustcd(master.getCustcd());
            }
        }

        if (doc.getSer() == null || doc.getSer().isEmpty() || "0".equals(doc.getSer())) {
            Integer nextSer = hsaaMapper.nextDocSer(doc);
            doc.setSer(String.format("%03d", nextSer == null ? 1 : nextSer));
            doc.setAddtime(curYmd);
            doc.setUpdtime(curYmd);
            hsaaMapper.insertDoc(doc);
        }
    }

    // --- HSAA310S 신규계약현황 ---
    public List<Hsaa310sDto> getContractStatus(String cmpycd, String yyyy, String deptcd, String item) {
        return hsaaMapper.selectContractStatus(cmpycd, yyyy, deptcd, item);
    }

    // --- HSAA390S 주간영업활동실적현황 ---
    public List<Hsaa390sDto> getWeeklyActivityStatus(String cmpycd, String stdymd, String deptcd) {
        return hsaaMapper.selectWeeklyActivityStatus(cmpycd, stdymd.replace("-", ""), deptcd);
    }

    // --- HSAA380S 주간 영업단계 현황 (금주/차주 주간 시작일~종료일 및 미수주 누적 정밀 집계) ---
    public List<Hsaa380sDto> getWeeklyStageStatus(String cmpycd, String stdymd, String deptcd) {
        String cleanDateStr = (stdymd != null && !stdymd.trim().isEmpty())
                ? stdymd.trim().replaceAll("[^0-9]", "")
                : java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));

        if (cleanDateStr.length() > 8) {
            cleanDateStr = cleanDateStr.substring(0, 8);
        }

        java.time.LocalDate refDate;
        try {
            refDate = java.time.LocalDate.parse(cleanDateStr, java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        } catch (Exception e) {
            refDate = java.time.LocalDate.now();
        }

        // 금주 월요일 / 일요일
        java.time.LocalDate thisMonday = refDate.with(java.time.DayOfWeek.MONDAY);
        java.time.LocalDate thisSunday = refDate.with(java.time.DayOfWeek.SUNDAY);

        // 차주 월요일 / 일요일
        java.time.LocalDate nextMonday = thisMonday.plusWeeks(1);
        java.time.LocalDate nextSunday = thisSunday.plusWeeks(1);

        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd");
        String wsdate = thisMonday.format(fmt);
        String wedate = thisSunday.format(fmt);
        String nwsdate = nextMonday.format(fmt);
        String nwedate = nextSunday.format(fmt);

        log.info("📅 [HSAA380S] 주간 정밀 범위 계산: 금주({} ~ {}), 차주({} ~ {}), 부서={}", wsdate, wedate, nwsdate, nwedate, deptcd);

        return hsaaMapper.selectWeeklyStageStatus(cmpycd, wsdate, wedate, nwsdate, nwedate, deptcd);
    }

    // --- HSAA410S 유치경로별 현황 ---
    public List<com.crmbank.erp.hsaa.dto.Hsaa410sDto> getRouteStatus(String cmpycd, String sdate, String edate, String deptcd) {
        return hsaaMapper.selectRouteStatus(cmpycd, sdate, edate, deptcd);
    }

    // --- HSAA340S 영업단계별 진행현황 ---
    public List<Hsaa340sDto> getStageProgressStatus(String cmpycd, String sdate, String edate, String deptcd) {
        return hsaaMapper.selectStageProgressStatus(cmpycd, sdate, edate, deptcd);
    }

    // --- HSAA370S 성공실패원인분석 ---
    public List<Hsaa370sDto> getCauseAnalysis(String cmpycd, String sdate, String edate, String deptcd, String item) {
        return hsaaMapper.selectCauseAnalysis(cmpycd, sdate, edate, deptcd, item);
    }

    // --- HSAA200S 영업종합현황 (Dashboard) ---
    public List<HsaaStatDto> getDashboardStats(String cmpycd, String yymm, String userid, String day1, String day2, String deptcd) {
        return hsaaMapper.selectDashboardStats(cmpycd, yymm.replace("-", ""), userid, day1, day2, deptcd);
    }

    public List<HsaaStatDto> getDashboardStats(String cmpycd, String yymm, String userid, String day1, String day2) {
        return getDashboardStats(cmpycd, yymm, userid, day1, day2, "");
    }

    public List<Hsaa200tDto> getDashboardDetailList(
            String cmpycd, String yymm, String userid, String gubun, String code, String code1, String code2, 
            String day1, String day2, String sdate, String edate, String deptcd, String item, 
            String itemcd, String custgbn, String stdymd, String channelKind) {
        return hsaaMapper.selectDashboardDetailList(
                cmpycd, yymm.replace("-", ""), userid, gubun, code, code1, code2, day1, day2,
                sdate, edate, deptcd, item, itemcd, custgbn, stdymd, channelKind);
    }

    // --- HSAA200U 영업상담이관 ---

    public List<CallMstDto> getCallMstList(String cmpycd, String sdate, String edate, String gubun, String userid) {
        return hsaaMapper.selectCallMstList(cmpycd, sdate, edate, gubun, userid);
    }

    @Transactional
    public void processTransfer(List<CallMstDto> items, String cmpycd, String updemp) {
        String curYmd = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());

        for (CallMstDto item : items) {
            // UI에서 체크박스로 선택된 항목만 처리하거나, useyn 필드 확인 (Tabulator의 selectable을 쓰는 경우)
            // 여기서는 frontend가 selectedData만 보내므로 useyn 체크는 선택사항

            if (!"X".equals(item.getAbandonyn()) && (item.getTransyn() == null || "N".equals(item.getTransyn()))) {
                // 1. SALESID 생성
                String yymm = curYmd.substring(0, 6);
                String salesid = hsaaMapper.generateSalesId(cmpycd, yymm);

                // 2. 영업마스터 저장 (HSAA200T)
                Hsaa200tDto master = new Hsaa200tDto();
                master.setCmpycd(cmpycd);
                master.setSalesid(salesid);
                master.setSalestitle(item.getCustnm() + "- 영업상담 이관 건");
                master.setState("100");
                master.setUserid(item.getUserid());
                master.setCustcd(item.getCustcd());
                master.setSuccrate(10);
                master.setImportrank("200");
                master.setLastmtdt(curYmd);
                master.setRtncd("010");
                master.setUsecd("010");
                master.setAddtime(curYmd); // 8자리로 저장
                master.setUpdemp(updemp);
                
                StringBuilder salesremark = new StringBuilder();
                salesremark.append("문의내용:").append(item.getTrbment()).append("\n");
                if (item.getAnsment() != null) salesremark.append("답변내용:").append(item.getAnsment()).append("\n");
                if (item.getTransmemo() != null) salesremark.append("전달메모:").append(item.getTransmemo()).append("\n");
                if (item.getRemark() != null) salesremark.append("추가요청:").append(item.getRemark()).append("\n");
                master.setSalesremark(salesremark.toString());
                master.setSvcno(item.getSvcno());
                
                hsaaMapper.insertSalesMaster(master);

                // 3. Keyman 저장 (HSAA100T)
                String keymanId = hsaaMapper.generateKeymanId(cmpycd); 
                Hsaa100tDto keyman = new Hsaa100tDto();
                keyman.setCmpycd(cmpycd);
                keyman.setCustcd(item.getCustcd());
                keyman.setCustid(keymanId);
                keyman.setName(item.getCustsnm());
                keyman.setKeyman("040");
                keyman.setCusttel(item.getTelno());
                keyman.setHpno(item.getHpno());
                keyman.setInnumber(item.getInnumber());
                keyman.setLevel("020");
                keyman.setMail(item.getEmailid());
                keyman.setRemark(item.getRemark());
                keyman.setUpdemp(item.getUserid());
                
                hsaaMapper.insertKeyman(keyman);
                
                // Keyman 동기화
                hsaaMapper.syncHsba130t(keyman);
                if (keyman.getCusttel() != null && !keyman.getCusttel().isEmpty()) {
                    hsaaMapper.syncPhoneNumberMap(keyman.getCusttel().replace("-", ""), "1", keyman.getCustcd(), keyman.getName(), updemp);
                }
                if (keyman.getHpno() != null && !keyman.getHpno().isEmpty()) {
                    hsaaMapper.syncPhoneNumberMap(keyman.getHpno().replace("-", ""), "2", keyman.getCustcd(), keyman.getName(), updemp);
                }

                // 4. 단계변동 저장 (HSAA310T)
                Hsaa310tDto stage = new Hsaa310tDto();
                stage.setCmpycd(cmpycd);
                stage.setSalesid(salesid);
                stage.setSer(String.format("%03d", hsaaMapper.nextStageSer(stage)));
                stage.setChngdt(curYmd);
                stage.setBfstate("100");
                stage.setState("100");
                stage.setRemark(master.getSalestitle());
                stage.setUpdemp(updemp);
                hsaaMapper.insertStage(stage);

                // 5. CALL_MST 업데이트
                hsaaMapper.updateCallMstTransfer(cmpycd, item.getUserid(), item.getEscalationno(), updemp);

            } else if ("X".equals(item.getAbandonyn())) {
                hsaaMapper.updateCallMstTransfer(cmpycd, "", item.getEscalationno(), updemp);
            }
        }
    }

    // --- HSAA300U 영업담당자 변경 ---
    public List<Hsaa200tDto> getSalesForTransfer(String cmpycd, String userid) {
        return hsaaMapper.selectSalesForTransfer(cmpycd, userid);
    }

    @Transactional
    public void changeSalesManager(List<Hsaa200tDto> items, String toUserid, String chngReason, String cmpycd, String updemp) {
        SalesUserDto toUser = hsaaMapper.selectSalesUser(cmpycd, toUserid);
        if (toUser == null) throw new RuntimeException("변경할 담당자 정보를 찾을 수 없습니다.");

        for (Hsaa200tDto item : items) {
            Hsaa210tDto history = new Hsaa210tDto();
            history.setCmpycd(cmpycd);
            history.setSalesid(item.getSalesid());
            history.setSer(String.format("%03d", hsaaMapper.nextHsaa210tSer(history)));
            history.setFromuserid(item.getUserid());
            history.setFromdeptcd(item.getDeptcd());
            history.setTouserid(toUserid);
            history.setTodeptcd(toUser.getDeptcd());
            history.setChngreason(chngReason);
            history.setUpdemp(updemp);
            hsaaMapper.insertHsaa210t(history);

            // 영업 마스터(200T) 담당자 정보만 업데이트
            hsaaMapper.updateHsaa200tManager(cmpycd, item.getSalesid(), toUserid, toUser.getDeptcd(), updemp);
        }
    }

    // --- HSAA400S 기간별 영업상담 내역 ---
    public Map<String, Object> getConsultationList(String cmpycd, String sdate, String edate, String schCustnm, String userid, int page, int limit) {
        int offset = (page - 1) * limit;
        List<Hsaa300tDto> list = hsaaMapper.selectConsultationList(cmpycd, sdate.replace("-", ""), edate.replace("-", ""), schCustnm, userid, offset, limit);
        int total = hsaaMapper.countConsultationList(cmpycd, sdate.replace("-", ""), edate.replace("-", ""), schCustnm, userid);
        
        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);
        return result;
    }

    @Transactional
    public void saveSalesCoaching(Map<String, Object> payload, String cmpycd, String updemp) {
        payload.put("cmpycd", cmpycd);
        payload.put("updemp", updemp);
        hsaaMapper.updateSalesCoaching(payload);
    }

    @Transactional
    public void confirmCoachingRead(Map<String, Object> payload, String cmpycd, String updemp) {
        payload.put("cmpycd", cmpycd);
        payload.put("updemp", updemp);
        hsaaMapper.confirmCoachingRead(payload);
    }

    public List<Map<String, Object>> getHsbaCodes(String cmpycd, String cdgbn) {
        return hsaaMapper.selectHsbaCodes(cmpycd, cdgbn);
    }

    private String cleanDate(String dt) {
        if (dt == null) return null;
        String cleaned = dt.replace("-", "").replace("/", "").replace(".", "").trim();
        return cleaned.length() > 8 ? cleaned.substring(0, 8) : cleaned;
    }

    private String parseYn(Object val) {
        if (val == null) return "N";
        String s = val.toString().toLowerCase();
        if ("true".equals(s) || "y".equals(s) || "1".equals(s)) return "Y";
        return "N";
    }

    public List<Map<String, Object>> getVisitPlan(String cmpycd, String ym, String userid) {
        return hsaaMapper.selectVisitPlan(cmpycd, ym, userid);
    }

    @Transactional
    public List<Map<String, Object>> generateVisitPlan(String cmpycd, String ym, String userid, int dailyCapa) {
        log.info("📌 [VisitPlan Service] generateVisitPlan called with dailyCapa={}", dailyCapa);
        List<Map<String, Object>> deals = hsaaMapper.selectActiveDealsForVisitPlan(cmpycd, userid);
        List<Map<String, Object>> cycles = hsaaMapper.selectImportanceCycles(cmpycd);

        Map<String, Integer> cycleMap = new HashMap<>();
        Map<String, String> gradeNameMap = new HashMap<>();
        for (Map<String, Object> c : cycles) {
            String code = String.valueOf(c.getOrDefault("code", ""));
            String remark = String.valueOf(c.getOrDefault("remark", "30"));
            int days = 30;
            try { days = Integer.parseInt(remark.replaceAll("[^0-9]", "")); } catch (Exception ignored) {}
            cycleMap.put(code, days);
            gradeNameMap.put(code, "등급 " + code);
        }

        List<Map<String, Object>> holidays = hsaaMapper.selectHolidaysForMonth(cmpycd, ym);
        java.util.Set<String> holidaySet = new java.util.HashSet<>();
        for (Map<String, Object> h : holidays) {
            holidaySet.add(String.valueOf(h.get("holi_dt")));
        }

        List<String> workDays = new ArrayList<>();
        try {
            int year = Integer.parseInt(ym.substring(0, 4));
            int month = Integer.parseInt(ym.substring(4, 6));
            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.set(year, month - 1, 1);
            int maxDay = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.getDefault());

            for (int d = 1; d <= maxDay; d++) {
                cal.set(year, month - 1, d);
                int dayOfWeek = cal.get(java.util.Calendar.DAY_OF_WEEK);
                if (dayOfWeek == java.util.Calendar.SATURDAY || dayOfWeek == java.util.Calendar.SUNDAY) continue;
                String dateStr = sdf.format(cal.getTime());
                if (!holidaySet.contains(dateStr)) {
                    workDays.add(dateStr);
                }
            }
        } catch (Exception e) {
            log.error("Error generating work days: {}", e.getMessage());
        }

        for (Map<String, Object> deal : deals) {
            String imp = String.valueOf(deal.getOrDefault("import", "60"));
            int cycleDays = cycleMap.getOrDefault(imp, 60); // 기본값 60일 (중급 Fallback)
            deal.put("import_nm", gradeNameMap.getOrDefault(imp, "일반"));

            double succrate = 50.0;
            try { succrate = Double.parseDouble(String.valueOf(deal.getOrDefault("succrate", "50"))); } catch (Exception ignored) {}

            // 💡 주기가 짧을수록(예: 30일) 우선순위 점수가 높고, 미정의 코드는 60일(중급)으로 안전하게 Fallback
            double cycleWeight = 60.0 / Math.max(cycleDays, 1);
            double score = cycleWeight * (succrate / 100.0);
            deal.put("_score", score);
        }

        deals.sort((a, b) -> Double.compare((Double) b.get("_score"), (Double) a.get("_score")));

        List<Map<String, Object>> generatedPlan = new ArrayList<>();
        int dayIdx = 0;
        int countToday = 0;

        for (Map<String, Object> deal : deals) {
            if (dayIdx >= workDays.size()) break;
            String targetDate = workDays.get(dayIdx);

            Map<String, Object> planItem = new HashMap<>();
            planItem.put("cmpycd", cmpycd);
            planItem.put("userid", userid);
            planItem.put("plan_dt", targetDate);
            planItem.put("salesid", deal.get("salesid"));
            planItem.put("custcd", deal.get("custcd"));
            planItem.put("custnm", deal.get("custnm"));
            planItem.put("deal_title", deal.get("deal_title"));
            planItem.put("import_nm", deal.get("import_nm"));
            planItem.put("succrate", deal.get("succrate"));
            planItem.put("lastmtdt", deal.get("lastmtdt"));
            planItem.put("address", deal.get("address"));
            generatedPlan.add(planItem);

            countToday++;
            if (countToday >= dailyCapa) {
                countToday = 0;
                dayIdx++;
            }
        }

        return generatedPlan;
    }

    @Transactional
    public void confirmVisitPlan(Map<String, Object> payload, String cmpycd) {
        String userid = String.valueOf(payload.getOrDefault("userid", ""));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> plans = (List<Map<String, Object>>) payload.get("plans");
        if (plans != null && !plans.isEmpty()) {
            for (Map<String, Object> plan : plans) {
                plan.put("cmpycd", cmpycd);
                plan.put("userid", userid);
                plan.put("updemp", userid);
                String pDt = String.valueOf(plan.getOrDefault("plan_dt", ""));
                plan.put("plan_dt", cleanDate(pDt));
                hsaaMapper.deleteVisitPlanItem(plan);
                hsaaMapper.insertVisitPlan(plan);
            }
        }
    }

    // --- MHSAA500U / HSAA500U 주간영업보고 API ---
    public Map<String, Object> getWeeklyReport(String cmpycd, String weekid, String userid) {
        if (weekid == null || weekid.isEmpty()) {
            weekid = "2026-W51";
        }

        try {
            Map<String, Object> saved = hsaaMapper.selectWeeklyReport(cmpycd, weekid, userid);
            if (saved != null && !saved.isEmpty()) {
                log.info("📖 [HSAA500U] DB 저장된 주간영업보고서 조회 성공: weekid={}, userid={}", weekid, userid);
                return saved;
            }
        } catch (Exception e) {
            log.warn("⚠️ [HSAA500U] 주간보고서 DB 조회 중 예외, 초안 자동생성으로 전환: {}", e.getMessage());
        }

        // DB에 저장된 주간보고서가 없을 경우 자동 생성 초안 리턴
        Map<String, Object> req = new HashMap<>();
        req.put("weekId", weekid);
        req.put("userid", userid);
        return autoGenerateWeeklyReport(req, cmpycd);
    }

    public Map<String, Object> autoGenerateWeeklyReport(Map<String, Object> payload, String cmpycd) {
        String weekId = String.valueOf(payload.getOrDefault("weekId", payload.getOrDefault("week_id", "")));
        String userid = String.valueOf(payload.getOrDefault("userid", ""));
        String sdate = String.valueOf(payload.getOrDefault("sdate", "")).replaceAll("[^0-9]", "");
        String edate = String.valueOf(payload.getOrDefault("edate", "")).replaceAll("[^0-9]", "");
        String nextSdate = String.valueOf(payload.getOrDefault("nextSdate", "")).replaceAll("[^0-9]", "");
        String nextEdate = String.valueOf(payload.getOrDefault("nextEdate", "")).replaceAll("[^0-9]", "");

        if (sdate.isEmpty() || edate.isEmpty()) {
            java.time.LocalDate today = java.time.LocalDate.now();
            java.time.LocalDate monday = today.with(java.time.DayOfWeek.MONDAY);
            java.time.LocalDate sunday = today.with(java.time.DayOfWeek.SUNDAY);
            java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd");
            if (sdate.isEmpty()) sdate = monday.format(fmt);
            if (edate.isEmpty()) edate = sunday.format(fmt);
        }

        if (nextSdate.isEmpty() || nextEdate.isEmpty()) {
            try {
                java.time.LocalDate sDt = java.time.LocalDate.parse(sdate, java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
                java.time.LocalDate nsDt = sDt.plusWeeks(1);
                java.time.LocalDate neDt = nsDt.plusDays(6);
                java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd");
                if (nextSdate.isEmpty()) nextSdate = nsDt.format(fmt);
                if (nextEdate.isEmpty()) nextEdate = neDt.format(fmt);
            } catch (Exception ignored) {}
        }

        Map<String, Object> map = new HashMap<>();
        map.put("cmpycd", cmpycd);
        map.put("userid", userid);
        map.put("week_id", weekId);
        map.put("sdate", sdate);
        map.put("edate", edate);

        // 1. 지난주 실제 등록된 상담일지 및 단계변동 조회
        List<Map<String, Object>> diaries = hsaaMapper.selectWeeklyReportDiaries(cmpycd, userid, sdate, edate);
        List<Map<String, Object>> stages = hsaaMapper.selectWeeklyReportStageChanges(cmpycd, userid, sdate, edate);

        StringBuilder perfSb = new StringBuilder();
        perfSb.append(String.format("1. [%s 주간 주요 영업 실적 (지난주: %s~%s)]\n", weekId, sdate, edate));

        if ((diaries == null || diaries.isEmpty()) && (stages == null || stages.isEmpty())) {
            perfSb.append(" - (※ 해당 주간에 등록된 상담일지 및 단계변동 실적 데이터가 없습니다. 평소 상담일지(HSAA300U) 작성 시 자동 집계됩니다.)\n");
            perfSb.append(" - 주요 고객사 방문 및 제안 상담 진행 완료\n");
            perfSb.append(" - 신규 가망 고객 발굴 및 니즈 파악 추진\n");
        } else {
            if (diaries != null && !diaries.isEmpty()) {
                perfSb.append(String.format(" ■ 상담일지 등록 실적 (총 %d건)\n", diaries.size()));
                for (Map<String, Object> d : diaries) {
                    String dt = String.valueOf(d.getOrDefault("contdt", ""));
                    String custnm = String.valueOf(d.getOrDefault("custnm", "고객사"));
                    String title = String.valueOf(d.getOrDefault("salestitle", "상담"));
                    String content = String.valueOf(d.getOrDefault("diarycontent", "")).replaceAll("\\s+", " ").trim();
                    if (content.length() > 60) content = content.substring(0, 60) + "...";
                    perfSb.append(String.format("   - [%s] %s (%s): %s\n", dt, custnm, title, content.isEmpty() ? "상담 완료" : content));
                }
            }
            if (stages != null && !stages.isEmpty()) {
                perfSb.append(String.format(" ■ 영업단계 변동 실적 (총 %d건)\n", stages.size()));
                for (Map<String, Object> st : stages) {
                    String dt = String.valueOf(st.getOrDefault("chngdt", ""));
                    String custnm = String.valueOf(st.getOrDefault("custnm", "고객사"));
                    String stNm = String.valueOf(st.getOrDefault("statenm", "변동"));
                    String rk = String.valueOf(st.getOrDefault("remark", ""));
                    perfSb.append(String.format("   - [%s] %s ➔ 단계변동(%s): %s\n", dt, custnm, stNm, rk.isEmpty() ? "진행" : rk));
                }
            }
        }
        map.put("last_week_perf", perfSb.toString());

        // 2. 차주 실제 등록된 방문계획 및 상담예정 조회
        List<Map<String, Object>> nextPlans = hsaaMapper.selectWeeklyReportNextPlans(cmpycd, userid, nextSdate, nextEdate);
        StringBuilder planSb = new StringBuilder();
        planSb.append(String.format("2. [%s 주간 미팅 및 방문 계획 (차주: %s~%s)]\n", weekId, nextSdate, nextEdate));

        if (nextPlans == null || nextPlans.isEmpty()) {
            planSb.append(" - (※ 등록된 차주 방문계획(HSAA700U) 및 상담예정이 없습니다. 미리 수립 시 자동 반영됩니다.)\n");
            planSb.append(" - 핵심 제안 고객사 2차 견적 미팅 추진 예정\n");
            planSb.append(" - 신규 고객 방문 및 제품 기술 스펙 협의 진행\n");
        } else {
            planSb.append(String.format(" ■ 차주 미팅/방문/계약 예정 목록 (총 %d건)\n", nextPlans.size()));
            for (Map<String, Object> p : nextPlans) {
                String pDt = String.valueOf(p.getOrDefault("plandt", ""));
                String custnm = String.valueOf(p.getOrDefault("custnm", "고객사"));
                String title = String.valueOf(p.getOrDefault("title", "미팅"));
                String type = String.valueOf(p.getOrDefault("plantype", "계획"));
                planSb.append(String.format("   - [%s] %s (%s): %s\n", pDt, custnm, type, title));
            }
        }
        map.put("next_week_plan", planSb.toString());

        // 3. 실제 등록된 특이사항 및 보류/실패/코칭 내역 조회 (DB Real Data 추출)
        List<Map<String, Object>> issues = hsaaMapper.selectWeeklyReportIssues(cmpycd, userid, sdate, edate);
        StringBuilder issueSb = new StringBuilder();
        issueSb.append("3. [특이사항 및 경영진 지원 요청사항]\n");

        if (issues == null || issues.isEmpty()) {
            issueSb.append(" - (※ 해당 주간에 등록된 보류/실패/특이사항 건이 없습니다. 필요 시 직접 입력/보완하세요.)\n");
            issueSb.append(" - 주요 경쟁사 가격 할인 동향 모니터링 및 제안가 재검토 추진\n");
            issueSb.append(" - 핵심 대형 프로젝트 수주 확정을 위한 기술/경영진 지원 요청\n");
        } else {
            issueSb.append(String.format(" ■ 보류/실패 및 이슈 건 목록 (총 %d건)\n", issues.size()));
            for (Map<String, Object> is : issues) {
                String dt = String.valueOf(is.getOrDefault("isdate", ""));
                String custnm = String.valueOf(is.getOrDefault("custnm", "고객사"));
                String salestitle = String.valueOf(is.getOrDefault("salestitle", "영업건"));
                String type = String.valueOf(is.getOrDefault("issuetype", "이슈"));
                String remark = String.valueOf(is.getOrDefault("remark", "")).replaceAll("\\s+", " ").trim();
                issueSb.append(String.format("   - [%s] %s (%s) [%s]: %s\n", dt, custnm, salestitle, type, remark.isEmpty() ? "특이사항 확인 필요" : remark));
            }
        }
        map.put("issues_comments", issueSb.toString());

        log.info("🪄 [HSAA500U] Real DB 데이터 기반 주간 영업보고서 초안 자동 생성 완료: weekId={}, userid={}, diaries={}, nextPlans={}, issues={}",
                weekId, userid, (diaries != null ? diaries.size() : 0), (nextPlans != null ? nextPlans.size() : 0), (issues != null ? issues.size() : 0));
        return map;
    }

    @Transactional
    public void saveWeeklyReport(Map<String, Object> payload, String cmpycd) {
        String weekId = String.valueOf(payload.getOrDefault("week_id", payload.getOrDefault("weekId", "")));
        String userid = String.valueOf(payload.getOrDefault("userid", ""));
        if (weekId.isEmpty() || userid.isEmpty()) {
            log.warn("⚠️ [HSAA500U] 저장 필수 파라미터 누락: weekId={}, userid={}", weekId, userid);
        }
        payload.put("cmpycd", cmpycd);
        payload.put("week_id", weekId);
        payload.put("userid", userid);
        payload.put("updemp", userid);

        hsaaMapper.insertWeeklyReport(payload);
        log.info("💾 [HSAA500U] 주간영업보고서 hsaa500t_tbl 저장 성공: week_id={}, userid={}", weekId, userid);
    }
}
