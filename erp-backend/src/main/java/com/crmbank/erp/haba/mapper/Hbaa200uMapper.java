package com.crmbank.erp.haba.mapper;

import com.crmbank.erp.haba.dto.ScheduleDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface Hbaa200uMapper {
    List<Map<String, Object>> selectScheduleList(Map<String, Object> params);
    Map<String, Object> selectScheduleDetail(@Param("id") Long id);
    
    void insertSchedule(ScheduleDto scheduleDto);
    void updateSchedule(ScheduleDto scheduleDto);
    void deleteSchedule(@Param("id") Long id, @Param("cmpycd") String cmpycd);
    
    List<Map<String, Object>> selectMonthlySchedules(@Param("cmpycd") String cmpycd, @Param("ym") String ym);
}
