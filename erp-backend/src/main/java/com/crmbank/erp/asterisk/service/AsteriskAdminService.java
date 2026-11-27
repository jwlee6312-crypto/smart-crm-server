package com.crmbank.erp.asterisk.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.crmbank.erp.asterisk.mapper.AsteriskMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AsteriskAdminService {

    private final AsteriskMapper asteriskMapper;
    private final org.asteriskjava.manager.ManagerConnection managerConnection;

    @Transactional
    public void savePjsip(List<Map<String, Object>> list) {
        if (list == null) return;
        for (Map<String, Object> data : list) {
            String id = String.valueOf(data.getOrDefault("id", ""));
            data.put("id", id);
            // 🚀 비밀번호: 내선번호 + "password"
            data.put("secret", id + "password");
            data.putIfAbsent("callerid", "");
            asteriskMapper.insertPjsipAuth(data);
            asteriskMapper.insertPjsipAor(data);
            asteriskMapper.insertPjsipEndpoint(data);
        }
    }

    @Transactional
    public void saveQueues(List<Map<String, Object>> list) {
        if (list == null) return;
        for (Map<String, Object> data : list) {
            data.putIfAbsent("name", "");
            // 🚀 기본 전략: linear (우선순위 순차 분배)
            data.putIfAbsent("strategy", "linear");
            data.putIfAbsent("timeout", 15);
            data.putIfAbsent("ringinuse", "no");
            data.putIfAbsent("context", "from-internal");
            data.putIfAbsent("musiconhold", "default");
            data.putIfAbsent("failover_dest", "");
            asteriskMapper.upsertQueue(data);
        }
    }

    @Transactional
    public void saveQueueMembers(String queueName, List<Map<String, Object>> members) {
        if (queueName == null || queueName.trim().isEmpty()) return;
        asteriskMapper.deleteQueueMembers(queueName);
        if (members == null) return;
        for (Map<String, Object> member : members) {
            member.put("queue_name", queueName);
            member.putIfAbsent("interface_no", member.getOrDefault("interface_no", ""));
            member.putIfAbsent("membername", member.getOrDefault("membername", ""));
            member.putIfAbsent("penalty", 0);
            member.putIfAbsent("paused", 0);
            member.putIfAbsent("wrapuptime", 0);
            asteriskMapper.insertQueueMember(member);

            // 🚀 AMI 실시간 QueueAdd 연동 (아스테리스크 메모리 즉시 반영)
            try {
                if (managerConnection != null && managerConnection.getState() == org.asteriskjava.manager.ManagerConnectionState.CONNECTED) {
                    org.asteriskjava.manager.action.QueueAddAction addAction = new org.asteriskjava.manager.action.QueueAddAction();
                    addAction.setQueue(queueName);
                    String interfaceNo = String.valueOf(member.getOrDefault("interface_no", ""));
                    addAction.setInterface(interfaceNo.startsWith("SIP/") || interfaceNo.startsWith("PJSIP/") ? interfaceNo : "PJSIP/" + interfaceNo);
                    addAction.setMemberName(String.valueOf(member.getOrDefault("membername", "")));
                    managerConnection.sendAction(addAction);
                    log.info("📞 [AMI QueueAdd] 큐: {}, 인터페이스: {} 추가 성공", queueName, addAction.getInterface());
                }
            } catch (Exception e) {
                log.warn("⚠️ [AMI QueueAdd 실패]: {}", e.getMessage());
            }
        }
    }

    @Transactional
    public void saveExtensions(List<Map<String, Object>> list) {
        for (Map<String, Object> data : list) {
            asteriskMapper.deleteExtensions(data);
            asteriskMapper.insertExtension(data);
        }
    }

    @Transactional
    public void saveArsScripts(List<Map<String, Object>> list, String userId) {
        for (Map<String, Object> data : list) {
            data.put("upd_user", userId);
            asteriskMapper.upsertArsScript(data);
            
            String scriptId = String.valueOf(data.get("id"));
            String text = String.valueOf(data.get("script_text"));
            generateTtsFile(scriptId, text);
        }
    }

    @Value("${asterisk.tts.script.path:/app/scripts/generate_tts.py}")
    private String ttsScriptPath;

    private void generateTtsFile(String scriptId, String text) {
        try {
            log.info("🎙️ [TTS 생성 시작] scriptId: {}, text: {}, path: {}", scriptId, text, ttsScriptPath);
            ProcessBuilder pb = new ProcessBuilder("python3", ttsScriptPath, scriptId, text);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            
            java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                log.info("🎙️ [Python TTS Output] {}", line);
            }
            
            int exitCode = process.waitFor();
            log.info("🎙️ [TTS 생성 완료] exitCode: {}", exitCode);
        } catch (Exception e) {
            log.error("❌ [TTS 생성 실패]: {}", e.getMessage(), e);
        }
    }

    @Value("${backend.internal.url:http://erp-backend:8080}")
    private String backendInternalUrl;

    public List<Map<String, Object>> getStandardIvrTemplate() {
        List<Map<String, Object>> template = new ArrayList<>();
        addExten(template, "from-internal", "999", 1, "NoOp", "### IVR Entry ###");
        addExten(template, "from-internal", "999", 2, "Answer", "");
        addExten(template, "from-internal", "999", 3, "Goto", "ivr-main,s,1");
        return template;
    }

    private void addExten(List<Map<String, Object>> list, String ctx, String ext, int pri, String app, String arg) {
        Map<String, Object> row = new HashMap<>();
        row.put("context", ctx);
        row.put("exten", ext);
        row.put("priority", pri);
        row.put("app", app);
        row.put("appdata", arg);
        list.add(row);
    }
}
