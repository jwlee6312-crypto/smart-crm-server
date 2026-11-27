SET NAMES utf8mb4;

-- =====================================================
-- 1. ARS 시나리오 마스터 테이블 (ars_scenario_mst)
-- =====================================================
CREATE TABLE IF NOT EXISTS ars_scenario_mst (
    scenario_id VARCHAR(50) NOT NULL PRIMARY KEY COMMENT '시나리오 고유 ID',
    cmpycd VARCHAR(50) NOT NULL COMMENT '회사 코드',
    scenario_nm VARCHAR(100) NOT NULL COMMENT '시나리오명',
    is_active CHAR(1) DEFAULT 'N' COMMENT '활성 시나리오 여부 (Y/N)',
    addtime DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    updtime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    INDEX idx_ars_scenario_cmpy (cmpycd, is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ARS 시나리오 마스터';

-- =====================================================
-- 2. ARS 메뉴 블록/노드 트리 테이블 (ars_node_tbl)
-- =====================================================
CREATE TABLE IF NOT EXISTS ars_node_tbl (
    node_id VARCHAR(50) NOT NULL PRIMARY KEY COMMENT '노드 고유 ID (파일명: node_id.wav와 1:1 매칭)',
    scenario_id VARCHAR(50) NOT NULL COMMENT '소속된 시나리오 ID',
    parent_node_id VARCHAR(50) DEFAULT NULL COMMENT '상위 노드 ID (최상위 루트는 NULL)',
    dtmf_key VARCHAR(30) DEFAULT 'DEFAULT' COMMENT '버튼 입력 키 (1, 2, 3, 4, 9, *, #, DEFAULT, TIME_HOLIDAY, TIME_WEEKDAY_CLOSE)',
    node_type VARCHAR(30) NOT NULL COMMENT '블록 유형 (GREETING, MENU, QUEUE, ANNOUNCE, CALLBACK, EMERGENCY)',
    node_title VARCHAR(100) NOT NULL COMMENT '관리용 블록 명칭',
    tts_text TEXT COMMENT 'TTS 안내 텍스트',
    audio_file VARCHAR(255) DEFAULT NULL COMMENT '생성된 음원 파일명 (node_id.wav)',
    target_queue VARCHAR(50) DEFAULT NULL COMMENT '연결할 대기열 코드 (sales_group 등)',
    target_exten VARCHAR(50) DEFAULT NULL COMMENT '연결할 내선/외부번호',
    timeout INT DEFAULT 25 COMMENT '무응답 타임아웃(초)',
    fallback_action VARCHAR(30) DEFAULT 'AD_HOLD' COMMENT '부재중/무응답 행동',
    absence_tts_text TEXT COMMENT '부재중 안내 멘트',
    ad_tts_text TEXT COMMENT '홍보/광고 반복 멘트',
    dspord INT DEFAULT 0 COMMENT '정렬 순서',
    addtime DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
    updtime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '수정일시',
    INDEX idx_ars_node_scenario (scenario_id),
    INDEX idx_ars_node_parent (parent_node_id),
    CONSTRAINT fk_ars_node_scenario FOREIGN KEY (scenario_id) REFERENCES ars_scenario_mst(scenario_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ARS 메뉴 트리 노드';

-- =====================================================
-- 3. ARS 시나리오 컴파일 및 적용 이력 (ars_compile_history)
-- =====================================================
CREATE TABLE IF NOT EXISTS ars_compile_history (
    compile_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '이력 순번',
    scenario_id VARCHAR(50) NOT NULL COMMENT '대상 시나리오 ID',
    compile_json LONGTEXT COMMENT '당시 구성된 전체 트리 구조 JSON 백업',
    applied_status VARCHAR(20) DEFAULT 'SUCCESS' COMMENT '적용 상태 (SUCCESS / FAIL)',
    error_msg TEXT COMMENT '실패 시 에러 로그',
    applied_by VARCHAR(50) COMMENT '적용한 사용자 ID',
    addtime DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '적용 일시',
    INDEX idx_ars_compile_scenario (scenario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ARS 컴파일 및 적용 이력';
