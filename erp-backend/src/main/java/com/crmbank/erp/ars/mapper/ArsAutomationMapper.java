package com.crmbank.erp.ars.mapper;

import com.crmbank.erp.ars.dto.ArsNodeDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

@Mapper
public interface ArsAutomationMapper {
    List<Map<String, Object>> selectScenarioList(String cmpycd);
    Map<String, Object> selectScenarioMaster(String scenarioId);
    List<ArsNodeDto> selectScenarioNodes(String scenarioId);
    
    void insertScenarioMaster(Map<String, Object> params);
    void updateScenarioMaster(Map<String, Object> params);
    void deleteScenarioNodes(String scenarioId);
    void insertNode(ArsNodeDto nodeDto);
    void deactivateOtherScenarios(@Param("cmpycd") String cmpycd, @Param("scenarioId") String scenarioId);
    
    void insertCompileHistory(Map<String, Object> params);
}
