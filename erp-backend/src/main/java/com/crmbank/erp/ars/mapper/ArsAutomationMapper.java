package com.crmbank.erp.ars.mapper;

import com.crmbank.erp.ars.dto.ArsNodeDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

@Mapper
public interface ArsAutomationMapper {
    List<Map<String, Object>> selectScenarioList(String cmpycd);
    Map<String, Object> selectScenarioMaster(@Param("scenario_id") String scenario_id);
    List<ArsNodeDto> selectScenarioNodes(@Param("scenario_id") String scenario_id);
    
    void insertScenarioMaster(Map<String, Object> params);
    void updateScenarioMaster(Map<String, Object> params);
    void deleteScenarioNodes(@Param("scenario_id") String scenario_id);
    void insertNode(ArsNodeDto nodeDto);
    void deactivateOtherScenarios(@Param("cmpycd") String cmpycd, @Param("scenario_id") String scenario_id);
    
    void insertCompileHistory(Map<String, Object> params);
}
