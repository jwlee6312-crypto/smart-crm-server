package com.crmbank.erp.ars.mapper;

import org.apache.ibatis.annotations.Mapper;
import java.util.List;
import java.util.Map;

@Mapper
public interface ArsAutomationMapper {
    List<Map<String, Object>> selectScenarioList(String cmpycd);
    Map<String, Object> selectScenarioMaster(String scenarioId);
    List<Map<String, Object>> selectScenarioNodes(String scenarioId);
    
    void insertScenarioMaster(Map<String, Object> params);
    void updateScenarioMaster(Map<String, Object> params);
    void deleteScenarioNodes(String scenarioId);
    void insertNode(Map<String, Object> params);
    
    void insertCompileHistory(Map<String, Object> params);
}
