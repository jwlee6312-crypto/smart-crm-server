package com.crmbank.erp.hsaa.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 💡 유치경로별 현황 DTO (HSAA410S 전용)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Hsaa410sDto {
    private String deptcd;
    private String deptnm;
    private String userid;
    private String usernm;
    private String rtncd;     // 유치경로 코드
    private String rtnnm;     // 유치경로 명칭
    private Long totcnt;      // 총 유입건수
    private Long s100;        // 선정
    private Long s200;        // 접촉
    private Long s300;        // 제안
    private Long s400;        // 설치
    private Long s900;        // 성공
    private Long s910;        // 실패
    private Long s920;        // 보류
}
