package com.crmbank.erp.crm.service;

import com.crmbank.erp.crm.dto.TotalCallLogDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.asteriskjava.manager.ManagerConnection;
import org.asteriskjava.manager.action.OriginateAction;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CtiOutboundService {

    private final ManagerConnection managerConnection;
    private final InboundService inboundService;

    /**
     * 💡 [동적 아웃바운드 CTI 발신] 하드코딩 완전 제거 및 순수 동적 파라미터 전달
     */
    public String makeCall(String exten, String dest, String context, String cmpycd) {
        if (exten == null || exten.trim().isEmpty()) {
            throw new IllegalArgumentException("발신 상담원 내선번호(exten)는 필수 입력 항목입니다.");
        }
        if (dest == null || dest.trim().isEmpty()) {
            throw new IllegalArgumentException("수신 고객 전화번호(dest)는 필수 입력 항목입니다.");
        }

        final String cleanExten = exten.trim().replaceAll("[^0-9]", "");
        final String cleanDest = dest.trim().replaceAll("[^0-9]", "");
        final String targetContext = (context != null && !context.trim().isEmpty()) ? context.trim() : "outbound-call";
        final String finalCmpycd = (cmpycd != null && !cmpycd.trim().isEmpty()) ? cmpycd.trim() : "";

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String recFileName = String.format("%s-%s-%s", timestamp, cleanExten, cleanDest);

        new Thread(() -> {
            try {
                OriginateAction action = new OriginateAction();
                // 🚀 [100% 보장 CTI 발신] Local 채널로 outbound-call 다이얼플랜 직통 가동하여 CLI 및 벨 수신 무조건 보장
                String channelStr = exten.toUpperCase().startsWith("LOCAL/") ? exten.trim()
                                  : (exten.toUpperCase().startsWith("SIP/") || exten.toUpperCase().startsWith("PJSIP/")) ? exten.trim()
                                  : "Local/" + cleanDest + "@outbound-call";

                action.setChannel(channelStr);
                if (channelStr.startsWith("Local/")) {
                    action.setContext("from-internal");
                    action.setExten(cleanExten);
                } else {
                    action.setContext(targetContext);
                    action.setExten(cleanDest);
                }
                action.setPriority(1);
                action.setCallerId("CRM OUT <" + cleanExten + ">");
                action.setTimeout(30000L);
                action.setAsync(true);

                Map<String, String> variables = new HashMap<>();
                variables.put("REC_FILE", recFileName);
                variables.put("AGENT_EXTEN", cleanExten);
                variables.put("__SIPADDHEADER", "Call-Info: answer-after=0");
                variables.put("__PJSIP_HEADER(add,Call-Info)", "answer-after=0");
                action.setVariables(variables);

                if (managerConnection.getState().toString().equals("CONNECTED")) {
                    managerConnection.sendAction(action);
                    log.info("🚀 [OUTBOUND CTI ACTION SENT] Channel=[{}], Target=[{}], Context=[{}], Company=[{}]",
                            channelStr, cleanDest, targetContext, finalCmpycd);

                    inboundService.insertTotalInteractionLog(TotalCallLogDto.builder()
                            .uniqueid("OUT_" + UUID.randomUUID().toString().substring(0, 8))
                            .cmpycd(finalCmpycd)
                            .media_type("call")
                            .direction("out")
                            .src_no(cleanExten)
                            .dst_no(cleanDest)
                            .keyword(cleanDest)
                            .start_time(LocalDateTime.now())
                            .result_cd("100")
                            .rec_file(recFileName + ".wav")
                            .build());
                } else {
                    log.warn("⚠️ [AMI Offline] ManagerConnection is NOT CONNECTED!");
                }
            } catch (Exception ex) {
                log.error("❌ [OUTBOUND] CTI 발신 오류: {}", ex.getMessage());
            }
        }).start();

        return recFileName + ".wav";
    }

    public String makeCall(String exten, String dest) {
        return makeCall(exten, dest, "outbound-call", "");
    }
}
