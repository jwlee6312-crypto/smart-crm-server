package com.crmbank.erp.haba.service;

import com.crmbank.erp.haba.dto.ScheduleDto;
import com.crmbank.erp.haba.mapper.Hbaa200uMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class Hbaa200uService {

    private final Hbaa200uMapper hbaa200uMapper;

    public List<Map<String, Object>> getScheduleList(Map<String, Object> params) {
        return hbaa200uMapper.selectScheduleList(params);
    }

    public Map<String, Object> getScheduleDetail(Long id) {
        return hbaa200uMapper.selectScheduleDetail(id);
    }

    @Transactional
    public void saveSchedule(ScheduleDto scheduleDto, String cmpycd, String userid) {
        scheduleDto.setCmpycd(cmpycd);
        if (scheduleDto.getUserid() == null || scheduleDto.getUserid().trim().isEmpty()) {
            scheduleDto.setUserid(userid);
        }

        if (scheduleDto.getId() != null && scheduleDto.getId() > 0) {
            hbaa200uMapper.updateSchedule(scheduleDto);
            log.info("✏️ [HBAA200U] 일정 수정 완료: id={}", scheduleDto.getId());
        } else {
            hbaa200uMapper.insertSchedule(scheduleDto);
            log.info("➕ [HBAA200U] 일정 신규 저장 완료: id={}", scheduleDto.getId());
        }
    }

    @Transactional
    public void deleteSchedule(Long id, String cmpycd) {
        hbaa200uMapper.deleteSchedule(id, cmpycd);
        log.info("🗑️ [HBAA200U] 일정 삭제 완료: id={}", id);
    }

    public List<Map<String, Object>> getMonthlySchedules(String cmpycd, String ym) {
        return hbaa200uMapper.selectMonthlySchedules(cmpycd, ym);
    }
}
