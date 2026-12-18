package com.crmbank.erp.hmet.service;

import com.crmbank.erp.hmet.mapper.HmetMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class HmetService {

    private final HmetMapper hmetMapper;

    public List<Map<String, Object>> getMeetingMaster(Map<String, Object> params) {
        return hmetMapper.selectMeetingMaster(params);
    }

    public List<Map<String, Object>> getMeetingAttendees(Map<String, Object> params) {
        return hmetMapper.selectMeetingAttendees(params);
    }

    public List<Map<String, Object>> getMeetingFiles(Map<String, Object> params) {
        return hmetMapper.selectMeetingFiles(params);
    }

    @Transactional
    public String saveMeeting(Map<String, Object> payload) {
        @SuppressWarnings("unchecked")
        Map<String, Object> master = (Map<String, Object>) payload.get("master");
        if (master == null) {
            master = payload;
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> attendees = (List<Map<String, Object>>) payload.get("attendees");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> files = (List<Map<String, Object>>) payload.get("files");

        String cmpycd = String.valueOf(master.getOrDefault("cmpycd", "COIT"));
        if (cmpycd == null || cmpycd.isEmpty() || "null".equalsIgnoreCase(cmpycd)) {
            cmpycd = "COIT";
        }

        // 1. meetingdt 8자리 YYYYMMDD 보정 (meetdt / meetingdt / addtime 호환)
        String rawDt = String.valueOf(master.getOrDefault("meetingdt", master.getOrDefault("meetdt", ""))).replaceAll("[^0-9]", "");
        if (rawDt.length() < 8) {
            rawDt = new java.text.SimpleDateFormat("yyyyMMdd").format(new java.util.Date());
        } else {
            rawDt = rawDt.substring(0, 8);
        }
        master.put("cmpycd", cmpycd);
        master.put("meetingdt", rawDt);

        // 2. meetingtit 회의제목 필드 보정 (title / meetingtit)
        String meetingtit = String.valueOf(master.getOrDefault("meetingtit", master.getOrDefault("title", "수기 회의록")));
        if (meetingtit == null || meetingtit.isEmpty() || "null".equalsIgnoreCase(meetingtit)) {
            meetingtit = "수기 회의록";
        }
        master.put("meetingtit", meetingtit);

        // 3. stt_text 및 summary 및 hostnm 보정
        String sttText = String.valueOf(master.getOrDefault("stt_text", master.getOrDefault("sttText", "")));
        String summaryText = String.valueOf(master.getOrDefault("summary", master.getOrDefault("aiSummary", "")));
        String hostnmStr = String.valueOf(master.getOrDefault("hostnm", master.getOrDefault("attendees", master.getOrDefault("updemp", "담당자"))));
        String contentStr = String.valueOf(master.getOrDefault("content", master.getOrDefault("sttText", "")));

        master.put("stt_text", "null".equalsIgnoreCase(sttText) ? "" : sttText);
        master.put("summary", "null".equalsIgnoreCase(summaryText) ? "" : summaryText);
        master.put("hostnm", "null".equalsIgnoreCase(hostnmStr) ? "담당자" : hostnmStr);
        master.put("content", "null".equalsIgnoreCase(contentStr) ? "" : contentStr);

        // 4. meetingid 채번 및 저장/수정 판단
        String meetingid = String.valueOf(master.getOrDefault("meetingid", master.getOrDefault("meetno", "")));
        String actKind = String.valueOf(master.getOrDefault("actkind", ""));

        if ("A".equalsIgnoreCase(actKind) || meetingid == null || meetingid.isEmpty() || "null".equalsIgnoreCase(meetingid) || "NEW".equalsIgnoreCase(meetingid)) {
            meetingid = hmetMapper.selectMaxMeetingId(cmpycd, rawDt);
            if (meetingid == null || meetingid.isEmpty() || "null".equalsIgnoreCase(meetingid)) {
                meetingid = rawDt + "-001";
            }
            master.put("meetingid", meetingid);
            hmetMapper.insertMeetingMaster(master);
            log.info("🚀 [HMET100U] 회의록 신규 저장 성공: meetingid={}, meetingdt={}, meetingtit={}", meetingid, rawDt, meetingtit);
        } else {
            hmetMapper.updateMeetingMaster(master);
            log.info("🚀 [HMET100U] 회의록 수정 완료: meetingid={}, meetingdt={}, meetingtit={}", meetingid, rawDt, meetingtit);
        }

        // 참석자 갱신
        hmetMapper.deleteMeetingAttendees(cmpycd, meetingid);
        if (attendees != null) {
            int ser = 1;
            for (Map<String, Object> att : attendees) {
                att.put("cmpycd", cmpycd);
                att.put("meetingid", meetingid);
                att.put("ser", String.format("%03d", ser++));
                hmetMapper.insertMeetingAttendee(att);
            }
        }

        // 첨부파일 갱신
        if (files != null && !files.isEmpty()) {
            hmetMapper.deleteMeetingFiles(cmpycd, meetingid);
            int fileid = 1;
            for (Map<String, Object> file : files) {
                file.put("cmpycd", cmpycd);
                file.put("meetingid", meetingid);
                file.put("fileid", fileid++);
                hmetMapper.insertMeetingFile(file);
            }
        }

        return meetingid;
    }

    @Transactional
    public void deleteMeeting(Map<String, Object> params) {
        String cmpycd = String.valueOf(params.get("cmpycd"));
        String meetingid = String.valueOf(params.get("meetingid"));
        hmetMapper.deleteMeetingAttendees(cmpycd, meetingid);
        hmetMapper.deleteMeetingFiles(cmpycd, meetingid);
        hmetMapper.deleteMeetingMaster(params);
    }
}
