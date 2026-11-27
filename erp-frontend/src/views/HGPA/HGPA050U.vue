<!--
	=============================================================
	프로그램명	  : ARS 시나리오 자동생성 관리 (HGPA050U)
	작성일자	    : 2026.11.13
	작성자	      : AI Assistant
	Description	: 레고 블록 방식으로 ARS 메뉴 구조를 설계하고 TTS 음원 및 시나리오를 자동 생성·적용하는 표준 화면 (부재중 멘트 및 홍보/광고 반복 멘트 분리 관리 포함)
	=============================================================
-->

<template>
	<AppAlert :show="showAlert" :error="showError" :message="alertMessage" />

	<div class="erp-container d-flex flex-column h-100 bg-white" style="overflow: hidden;">
		<!-- 🚀 1. 상단 표준 액션 바 (버튼 영역과 처리 영역 명확한 구분) -->
		<div class="erp-header d-flex justify-content-between align-items-center flex-shrink-0 border-bottom px-3 py-2 bg-white sticky-top shadow-sm">
			<div class="fw-bold text-dark d-flex align-items-center" style="font-size: 14px;">
				<i class="bi bi-puzzle-fill me-2 text-primary" style="font-size: 18px;"></i>
				부속 관리 <i class="bi bi-chevron-right mx-1 small opacity-50"></i>
				<span class="text-primary fw-bolder">ARS 시나리오 자동생성 (HGPA050U)</span>
			</div>
			<div class="btn-group-erp d-flex gap-1">
				<button class="btn-erp btn-init" @click="loadScenarios">새로고침</button>
				<button class="btn-erp btn-search" @click="addNewScenario">신규생성</button>
				<button class="btn-erp btn-save" @click="saveScenario">저장및적용</button>
				<button class="btn btn-sm btn-info text-white px-3 fw-bold me-2" @click="loadStandardTemplate"><i class="bi bi-file-earmark-text me-1"></i>표준시나리오</button>
				<button class="btn btn-sm btn-warning text-dark px-3 fw-bold" @click="resetToDefault"><i class="bi bi-arrow-counterclockwise me-1"></i>기본값 초기화</button>
			</div>
		</div>

		<!-- 💡 2. 메인 컨텐츠 영역 (처리 영역 - 자연스러운 상하 스크롤 지원) -->
		<div class="flex-grow-1 p-3 d-flex flex-column gap-3 bg-light main-content-wrapper" style="overflow-y: auto !important;">

			<!-- [상단] 조건 및 마스터 설정 영역 -->
			<div class="card border shadow-sm flex-shrink-0 bg-white">
				<div class="card-body p-3 px-4">
					<div class="row g-3 align-items-center">
						<div class="col-auto">
							<label class="small fw-bold me-2">시나리오 선택:</label>
							<select v-model="selectedScenarioId" class="form-select form-select-sm d-inline-block" style="width: 350px;" @change="onScenarioChange">
								<option value="">-- 시나리오 선택 --</option>
								<option v-for="s in scenarioList" :key="s.scenario_id" :value="s.scenario_id">
									{{ s.scenario_nm }} ({{ s.is_active === 'Y' ? '사용중' : '중지' }})
								</option>
							</select>
						</div>
						<div class="col-auto">
							<label class="small fw-bold me-2 ms-3">시나리오명:</label>
							<input type="text" v-model="currentMaster.scenarioNm" class="form-control form-control-sm d-inline-block" style="width: 350px;" placeholder="예: 2026년 기본 ARS">
						</div>
						<div class="col-auto">
							<label class="small fw-bold me-2 ms-3">활성 상태:</label>
							<select v-model="currentMaster.isActive" class="form-select form-select-sm d-inline-block" style="width: 150px;">
								<option value="Y">사용 (Y)</option>
								<option value="N">중지 (N)</option>
							</select>
						</div>
					</div>
				</div>
			</div>

			<!-- [하단] 레고 블록 편집 영역 -->
			<div class="card border shadow-sm bg-white border-top border-3 border-primary mb-4">
				<div class="card-header bg-white py-2 px-3 fw-bold small border-bottom d-flex justify-content-between align-items-center">
					<span><i class="bi bi-diagram-3-fill me-2 text-primary"></i>ARS 레고 블록 체계도</span>
					<button class="btn btn-sm btn-outline-primary py-1 px-3 fw-bold shadow-sm" @click="addBlock('MENU')"><i class="bi bi-plus-circle me-1"></i>+ 메뉴 블록 추가</button>
				</div>
				<div class="card-body p-3 bg-light">
					<div v-if="blocks.length === 0" class="text-center text-muted py-5">
						등록된 ARS 블록이 없습니다. [+ 메뉴 블록 추가] 버튼을 누르거나 [표준시나리오]를 불러오세요.
					</div>

					<div class="d-flex flex-column gap-3">
						<div v-for="(block, index) in blocks" :key="block.nodeId" class="card border shadow-sm block-card bg-white">
							<div class="card-header bg-white py-2 px-3 d-flex justify-content-between align-items-center">
								<div class="d-flex align-items-center gap-2">
									<span class="badge bg-primary">Step {{ index + 1 }}</span>
									<select v-model="block.nodeType" class="form-select form-select-sm" style="width: 150px;">
										<option value="GREETING">인사말</option>
										<option value="MENU">메뉴선택</option>
										<option value="QUEUE">대기열 연결</option>
										<option value="CLOSING_WEEKDAY">평일 업무종료</option>
										<option value="CLOSING_HOLIDAY">공휴일/주말 종료</option>
										<option value="FORWARD">당직자/핸드폰연결</option>
										<option value="REPEAT">다시듣기 (Repeat)</option>
										<option value="CALLBACK">콜백 접수</option>
										<option value="EMERGENCY">긴급장애 요청</option>
										<option value="ANNOUNCE">회사정보 안내</option>
									</select>
									<input type="text" v-model="block.nodeTitle" class="form-control form-control-sm" style="width: 180px;" placeholder="블록 명칭">
								</div>
								<div class="d-flex align-items-center gap-2">
									<label class="small fw-bold">DTMF:</label>
									<select v-model="block.dtmfKey" class="form-select form-select-sm" style="width: 90px;">
										<option value="DEFAULT">DEFAULT</option>
										<option value="1">1번</option>
										<option value="2">2번</option>
										<option value="3">3번</option>
										<option value="4">4번</option>
										<option value="5">5번</option>
										<option value="6">6번</option>
										<option value="7">7번</option>
										<option value="8">8번</option>
										<option value="9">9번</option>
										<option value="*">별표(*)</option>
										<option value="#">우물정(#)</option>
									</select>
									<button class="btn btn-sm btn-outline-danger py-0 px-2" @click="removeBlock(index)"><i class="bi bi-trash"></i></button>
								</div>
							</div>
							<div class="card-body p-3 px-3">
								<div class="row g-2">
									<div class="col-12">
										<label class="extra-small fw-bold text-muted mb-1">TTS 안내 텍스트 (자동 음원 변환):</label>
										<textarea v-model="block.ttsText" class="form-control form-control-sm" rows="2" style="min-height: 40px;" placeholder="고객에게 안내할 음성 멘트를 입력하세요..."></textarea>
									</div>
									<div class="col-md-4" v-if="block.nodeType === 'QUEUE'">
										<label class="extra-small fw-bold text-muted mb-1">연결 대기열 (Queue):</label>
										<select v-model="block.targetQueue" class="form-select form-select-sm">
											<option value="sales_group">영업지원 (sales_group)</option>
											<option value="support_group">고객지원 (support_group)</option>
											<option value="management_group">경영지원 (management_group)</option>
											<option value="etc_group">기타 (etc_group)</option>
										</select>
									</div>
									<div class="col-md-4" v-if="block.nodeType === 'FORWARD' || block.nodeType === 'EMERGENCY'">
										<label class="extra-small fw-bold text-muted mb-1">당직자/핸드폰 착신번호:</label>
										<input type="text" v-model="block.targetExten" class="form-control form-control-sm" placeholder="내선(101) 또는 휴대폰(01012345678)">
									</div>

									<!-- 🚀 2단계 스마트 홀딩 설정 (QUEUE 블록 전용) -->
									<div class="col-12 border-top pt-2 mt-2" v-if="block.nodeType === 'QUEUE'">
										<div class="d-flex align-items-center gap-3 flex-wrap">
											<span class="extra-small fw-bold text-primary"><i class="bi bi-shield-check me-1"></i>[스마트 홀딩] 대기 무응답(부재중) 시나리오 설정:</span>
											<div class="d-flex align-items-center gap-1">
												<span class="extra-small text-muted">타임아웃(초):</span>
												<input type="number" v-model.number="block.timeout" class="form-control form-control-sm text-center" style="width: 70px;" placeholder="25">
											</div>
											<div class="d-flex align-items-center gap-1">
												<span class="extra-small text-muted">대기 종료/유지 분기:</span>
												<select v-model="block.fallbackAction" class="form-select form-select-sm" style="width: 230px;">
													<option value="AD_HOLD">계속대기(홍보멘트반복) 또는 #종료문의</option>
													<option value="CALLBACK">콜백 접수 전환 (발신번호 자동)</option>
													<option value="DUTY">당직자 연결 (당직모드)</option>
													<option value="HANGUP">안내 멘트 후 통화 종료</option>
												</select>
											</div>
										</div>
										<div class="mt-2 d-flex flex-column gap-1">
											<input type="text" v-model="block.absenceTtsText" class="form-control form-control-sm" placeholder="[1차 부재중 멘트] 모든 상담원이 통화중입니다. 종료하시려면 우물정 번호를 눌러주세요">
											<input type="text" v-model="block.adTtsText" class="form-control form-control-sm" placeholder="[2차 홍보 멘트] 반복 송출할 회사 홍보/광고 멘트 (예: 언제나 고객과 함께하는 스마트 ERP입니다.)">
										</div>
									</div>
								</div>
							</div>
						</div>
					</div>
				</div>
			</div>
		</div>
	</div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useAlerts } from '@/composables/useAlerts'
import { api } from '@/utils/axios'
import AppAlert from '@/components/AppAlert.vue'

const { showAlert, showError, vAlert, vAlertError, alertMessage } = useAlerts()

const scenarioList = ref<any[]>([])
const selectedScenarioId = ref('')

const currentMaster = reactive({
	scenarioId: '',
	scenarioNm: '',
	isActive: 'Y'
})

const blocks = ref<any[]>([])

const loadScenarios = async () => {
	try {
		const res = await api.get('/crm/ars/scenario-list')
		scenarioList.value = res.data || []
		if (scenarioList.value.length === 0) {
			loadStandardTemplate()
		} else {
			const activeScenario = scenarioList.value.find((s: any) => s.is_active === 'Y')
			if (activeScenario) {
				selectedScenarioId.value = activeScenario.scenario_id
				onScenarioChange()
			} else {
				selectedScenarioId.value = scenarioList.value[0].scenario_id
				onScenarioChange()
			}
		}
	} catch (e) {
		vAlertError('시나리오 목록 조회 실패')
	}
}

const addNewScenario = () => {
	selectedScenarioId.value = ''
	currentMaster.scenarioId = ''
	currentMaster.scenarioNm = '신규 ARS 시나리오'
	currentMaster.isActive = 'Y'
	blocks.value = [
		{
			nodeId: 'NODE_' + Math.random().toString(36).substr(2, 6),
			parentNodeId: null,
			dtmfKey: 'DEFAULT',
			nodeType: 'GREETING',
			nodeTitle: '기본 인사말',
			ttsText: '저희 회사에 연락주셔서 감사합니다. 영업지원은 1번, 고객지원은 2번을 눌러주세요.',
			targetQueue: '',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'AD_HOLD',
			absenceTtsText: '',
			adTtsText: ''
		}
	]
}

const resetToDefault = () => {
	if (confirm('설정이 잘못되었거나 초기화가 필요하신가요? 최초 표준 기본 설정값으로 되돌립니다.')) {
		loadStandardTemplate();
	}
}

const loadStandardTemplate = () => {
	selectedScenarioId.value = ''
	currentMaster.scenarioId = ''
	currentMaster.scenarioNm = '표준 인바운드 ARS 시나리오 (1~9 순서형)'
	currentMaster.isActive = 'Y'
	blocks.value = [
		{
			nodeId: 'NODE_1_GREETING',
			parentNodeId: null,
			dtmfKey: 'DEFAULT',
			nodeType: 'GREETING',
			nodeTitle: '1. 인사말',
			ttsText: '안녕하세요. 정성을 다하는 스마트 CRM입니다..',
			targetQueue: '',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'AD_HOLD',
			absenceTtsText: '',
			adTtsText: ''
		},
		{
			nodeId: 'NODE_2_HOLIDAY',
			parentNodeId: null,
			dtmfKey: 'TIME_HOLIDAY',
			nodeType: 'CLOSING_HOLIDAY',
			nodeTitle: '2. 공휴일 종료 안내',
			ttsText: '죄송합니다. 지금은 상담시간이 종료되었습니다. 저희 고객센터는 토요일과 국공휴일은 휴무입니다. 이용해 주셔서 감사합니다.',
			targetQueue: '',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'AD_HOLD',
			absenceTtsText: '',
			adTtsText: ''
		},
		{
			nodeId: 'NODE_3_WEEKDAY',
			parentNodeId: null,
			dtmfKey: 'TIME_WEEKDAY_CLOSE',
			nodeType: 'CLOSING_WEEKDAY',
			nodeTitle: '3. 평일 업무종료 안내',
			ttsText: '죄송합니다. 지금은 상담시간이 종료되었습니다. 저희 고객센터는 월요일부터 금요일까지 오전 9시부터 오후 6시까지 입니다. 이용해 주셔서 감사합니다.',
			targetQueue: '',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'AD_HOLD',
			absenceTtsText: '',
			adTtsText: ''
		},
		{
			nodeId: 'NODE_4_MENU',
			parentNodeId: 'NODE_1_GREETING',
			dtmfKey: 'DEFAULT',
			nodeType: 'MENU',
			nodeTitle: '4. 메뉴선택 안내',
			ttsText: '원하는 내선번호를 눌러주세요. 신규개통 및 영업문의는 1번, 장애 및 기술관련 문의는 2번, 요금납부 및 변경문의는 3번,  콜백요청은 9번, 다시 들으시려면 별표를 눌러주세요.',
			targetQueue: '',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'AD_HOLD',
			absenceTtsText: '',
			adTtsText: ''
		},
		{
			nodeId: 'NODE_5_REPEAT',
			parentNodeId: 'NODE_4_MENU',
			dtmfKey: '*',
			nodeType: 'REPEAT',
			nodeTitle: '5. 다시듣기',
			ttsText: '안내 멘트를 다시 들려드립니다.',
			targetQueue: '',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'AD_HOLD',
			absenceTtsText: '',
			adTtsText: ''
		},
		{
			nodeId: 'NODE_6_SALES',
			parentNodeId: 'NODE_4_MENU',
			dtmfKey: '1',
			nodeType: 'QUEUE',
			nodeTitle: '6. 대기열 영업부 (부재처리 포함)',
			ttsText: '영업부서로 연결해 드리겠습니다. 잠시만 기다려주세요.',
			targetQueue: 'sales_group',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'AD_HOLD',
			absenceTtsText: '모든 영업 담당자가 통화 중입니다. 계속 대기하시려면 잠시 기다려주시고, 종료하시려면 우물정 번호를 눌러주세요.',
			adTtsText: '언제나 고객과 함께하는 스마트 ERP입니다. 국내외 전용선 최저 이용요금과 최상의 서비스를 만나보세요.'
		},
		{
			nodeId: 'NODE_7_SUPPORT',
			parentNodeId: 'NODE_4_MENU',
			dtmfKey: '2',
			nodeType: 'QUEUE',
			nodeTitle: '7. 대기열 고객지원 (부재처리 포함)',
			ttsText: '고객지원 부서로 연결해 드리겠습니다. 잠시만 기다려주세요.',
			targetQueue: 'support_group',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'AD_HOLD',
			absenceTtsText: '고객지원 상담원 연결이 지연되고 있습니다. 계속 대기하시려면 잠시 기다려주시고, 종료하시려면 우물정 번호를 눌러주세요.',
			adTtsText: '신속하고 친절한 고객지원을 위해 최선을 다하고 있습니다. '
		},
		{
			nodeId: 'NODE_8_MGMT',
			parentNodeId: 'NODE_4_MENU',
			dtmfKey: '3',
			nodeType: 'QUEUE',
			nodeTitle: '8. 대기열 경영지원 (부재처리 포함)',
			ttsText: '경영지원 부서로 연결해 드리겠습니다. 잠시만 기다려주세요.',
			targetQueue: 'management_group',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'CALLBACK',
			absenceTtsText: '현재 경영지원 부서 통화 중으로, 별도의 번호 입력 없이 현재 번호로 콜백이 접수됩니다.',
			adTtsText: ''
		},
		{
			nodeId: 'NODE_9_CALLBACK',
			parentNodeId: 'NODE_4_MENU',
			dtmfKey: '9',
			nodeType: 'CALLBACK',
			nodeTitle: '9. 콜백요청',
			ttsText: '콜백 요청이 접수되었습니다. 남겨주신 발신번호로 신속하게 연락드리겠습니다.',
			targetQueue: '',
			targetExten: '',
			timeout: 25,
			fallbackAction: 'AD_HOLD',
			absenceTtsText: '',
			adTtsText: ''
		}
	];
	vAlert('제시하신 1~9단계 순서의 표준 ARS 시나리오가 로드되었습니다.');
}

const onScenarioChange = async () => {
	if (!selectedScenarioId.value) return
	try {
		const res = await api.get('/crm/ars/scenario-detail', { params: { scenarioId: selectedScenarioId.value } })
		const master = res.data.master || {}
		const nodeList = res.data.nodes || []

		currentMaster.scenarioId = master.scenarioid || master.scenarioId || master.scenario_id || ''
		currentMaster.scenarioNm = master.scenarionm || master.scenarioNm || master.scenario_nm || ''
		currentMaster.isActive = master.isactive || master.isActive || master.is_active || 'Y'

		blocks.value = nodeList.map((n: any) => ({
			nodeId: n.nodeid || n.nodeId || n.node_id || '',
			parentNodeId: n.parentnodeid || n.parentNodeId || n.parent_node_id || null,
			dtmfKey: n.dtmfkey || n.dtmfKey || n.dtmf_key || 'DEFAULT',
			nodeType: n.nodetype || n.nodeType || n.node_type || 'MENU',
			nodeTitle: n.nodetitle || n.nodeTitle || n.node_title || '새 블록',
			ttsText: n.ttstext || n.ttsText || n.tts_text || '',
			targetQueue: n.targetqueue || n.targetQueue || n.target_queue || '',
			targetExten: n.targetexten || n.targetExten || n.target_exten || '',
			timeout: n.timeout !== undefined ? n.timeout : 25,
			fallbackAction: n.fallbackaction || n.fallbackAction || n.fallback_action || 'AD_HOLD',
			absenceTtsText: n.absencettstext || n.absenceTtsText || n.absence_tts_text || '',
			adTtsText: n.adttstext || n.adTtsText || n.ad_tts_text || ''
		}))
	} catch (e) {
		vAlertError('시나리오 상세 조회 실패')
	}
}

const addBlock = (type: string) => {
	blocks.value.push({
		nodeId: 'NODE_' + Math.random().toString(36).substr(2, 6),
		parentNodeId: blocks.value.length > 0 ? blocks.value[blocks.value.length - 1].nodeId : null,
		dtmfKey: '1',
		nodeType: type,
		nodeTitle: type === 'QUEUE' ? '부서 대기열 연결' : '새 메뉴 블록',
		ttsText: '',
		targetQueue: 'sales_group',
		targetExten: '',
		timeout: 25,
		fallbackAction: 'AD_HOLD',
		absenceTtsText: '',
		adTtsText: ''
	})
}

const removeBlock = (index: number) => {
	blocks.value.splice(index, 1)
}

const saveScenario = async () => {
	if (!currentMaster.scenarioNm || !currentMaster.scenarioNm.trim()) {
		currentMaster.scenarioNm = '기본 ARS 시나리오';
	}
	if (!confirm('현재 구성된 ARS 시나리오를 저장하고 아스테리스크(ARS) 시스템에 즉시 적용하시겠습니까?')) {
		return;
	}
	try {
		const payload = {
			scenarioId: currentMaster.scenarioId,
			scenarioNm: currentMaster.scenarioNm,
			isActive: currentMaster.isActive,
			nodes: blocks.value
		}
		const res = await api.post('/crm/ars/scenario-save', payload)
		alert('✅ [저장 및 적용 완료]\nARS 시나리오가 성공적으로 저장되었으며, 아스테리스크(ARS) 시스템에 실시간 반영(Dialplan Reload)되었습니다!')
		loadScenarios()
	} catch (e: any) {
		vAlertError(e.response?.data?.message || '저장 실패')
	}
}

onMounted(() => {
	loadScenarios()
	addNewScenario()
})
</script>

<style scoped>
.hgpa050u-wrapper { height: calc(100vh - 110px); font-family: 'Pretendard', sans-serif; }
.block-card { border-radius: 8px; border-left: 4px solid #0d6efd !important; }
.extra-small { font-size: 0.75rem; }
</style>
