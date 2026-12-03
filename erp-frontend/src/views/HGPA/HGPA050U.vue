<!--
	=============================================================
	프로그램명	  : 레고 블록형 ARS 시나리오 자동 생성 관리
    프로그램 ID	: HGPA050U
	작성일자	    : 2026.11.13
	작성자	      : AI Assistant
	Description	: 레고 블록 방식으로 ARS 메뉴 구조를 설계하고 TTS 음원 및 시나리오를 자동 생성·적용하는 화면
	=============================================================
-->

<template>
	<AppAlert :show="showAlert" :error="showError" :message="alertMessage" />

	<div class="hgpa050u-wrapper bg-light text-start d-flex flex-column h-100 overflow-hidden p-2 gap-2">
		<!-- 1. 상단 표준 버튼 바 -->
		<div class="mb-1 btn-line flex-shrink-0 d-flex justify-content-between align-items-center">
			<div>
				<button class="btn btn-sm btn-outline-secondary px-3 me-2" @click="loadScenarios">새로고침</button>
				<button class="btn btn-sm btn-primary px-3 me-2" @click="addNewScenario">신규 시나리오</button>
				<button class="btn btn-sm btn-success px-3" @click="saveScenario">💾 저장 및 적용</button>
			</div>
			<div class="d-flex align-items-center gap-2">
				<label class="small fw-bold">선택 시나리오:</label>
				<select v-model="selectedScenarioId" class="form-select form-select-sm" style="width: 200px;" @change="onScenarioChange">
					<option value="">-- 시나리오 선택 --sch</option>
					<option v-for="s in scenarioList" :key="s.scenario_id" :value="s.scenario_id">
						{{ s.scenario_nm }} ({{ s.is_active === 'Y' ? '사용중' : '중지' }})
					</option>
				</select>
			</div>
		</div>

		<!-- 2. 시나리오 마스터 정보 영역 -->
		<div class="card shadow-sm border-0 mb-1 flex-shrink-0">
			<div class="card-body p-2 px-3">
				<div class="row g-3 align-items-center">
					<div class="col-auto">
						<label class="small fw-bold me-2">시나리오명:</label>
						<input type="text" v-model="currentMaster.scenarioNm" class="form-control form-control-sm d-inline-block" style="width: 250px;" placeholder="예: 2026년 기본 ARS">
					</div>
					<div class="col-auto">
						<label class="small fw-bold me-2 ms-3">활성 상태:</label>
						<select v-model="currentMaster.isActive" class="form-select form-select-sm d-inline-block" style="width: 100px;">
							<option value="Y">사용 (Y)</option>
							<option value="N">중지 (N)</option>
						</select>
					</div>
					<div class="col-auto ms-auto">
						<button class="btn btn-sm btn-outline-dark" @click="addBlock('MENU')"><i class="bi bi-plus-circle me-1"></i>+ 메뉴 블록 추가</button>
					</div>
				</div>
			</div>
		</div>

		<!-- 3. 레고 블록 조립 영역 (메인 캔버스) -->
		<div class="card shadow-sm border-0 flex-grow-1 overflow-auto border-top border-3 border-primary p-3 bg-white">
			<div class="fw-bold small mb-3 text-secondary"><i class="bi bi-puzzle-fill me-2 text-primary"></i>ARS 레고 블록 체계도 (Workflow Blocks)</div>

			<div v-if="blocks.length === 0" class="text-center text-muted py-5">
				등록된 ARS 블록이 없습니다. [+ 메뉴 블록 추가] 버튼을 눌러 시나리오를 구성하세요.
			</div>

			<div class="d-flex flex-column gap-3">
				<div v-for="(block, index) in blocks" :key="block.nodeId" class="card border shadow-sm block-card">
					<div class="card-header bg-light py-1 px-3 d-flex justify-content-between align-items-center">
						<div class="d-flex align-items-center gap-2">
							<span class="badge bg-primary">Step {{ index + 1 }}</span>
							<select v-model="block.nodeType" class="form-select form-select-sm" style="width: 130px;">
								<option value="GREETING">인사말</option>
								<option value="MENU">메뉴선택</option>
								<option value="QUEUE">대기열 연결</option>
								<option value="ANNOUNCE">안내 멘트</option>
								<option value="CALLBACK">콜백 접수</option>
								<option value="EMERGENCY">긴급장애</option>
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
								<option value="9">9번</option>
								<option value="*">별표(*)</option>
								<option value="#">우물정(#)</option>
							</select>
							<button class="btn btn-sm btn-outline-danger py-0 px-2" @click="removeBlock(index)"><i class="bi bi-trash"></i></button>
						</div>
					</div>
					<div class="card-body p-2 px-3">
						<div class="row g-2">
							<div class="col-md-8">
								<label class="extra-small fw-bold text-muted mb-1">TTS 안내 텍스트 (자동 음원 변환):</label>
								<textarea v-model="block.ttsText" class="form-control form-control-sm" rows="2" placeholder="고객에게 안내할 음성 멘트를 입력하세요..."></textarea>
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
							<div class="col-md-4" v-if="block.nodeType === 'EMERGENCY' || block.nodeType === 'CALLBACK'">
								<label class="extra-small fw-bold text-muted mb-1">연결 내선/특수번호:</label>
								<input type="text" v-model="block.targetExten" class="form-control form-control-sm" placeholder="내선번호 또는 착신번호">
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
import DateForm from '@/components/DateForm.vue'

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
			targetExten: ''
		}
	]
}

const onScenarioChange = async () => {
	if (!selectedScenarioId.value) return
	try {
		const res = await api.get('/crm/ars/scenario-detail', { params: { scenarioId: selectedScenarioId.value } })
		const master = res.data.master || {}
		const nodeList = res.data.nodes || []

		currentMaster.scenarioId = master.scenario_id || ''
		currentMaster.scenarioNm = master.scenario_nm || ''
		currentMaster.isActive = master.is_active || 'Y'

		blocks.value = nodeList.map((n: any) => ({
			nodeId: n.node_id,
			parentNodeId: n.parent_node_id,
			dtmfKey: n.dtmf_key,
			nodeType: n.node_type,
			nodeTitle: n.node_title,
			ttsText: n.tts_text,
			targetQueue: n.target_queue,
			targetExten: n.target_exten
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
		targetExten: ''
	})
}

const removeBlock = (index: number) => {
	blocks.value.splice(index, 1)
}

const saveScenario = async () => {
	if (!currentMaster.scenarioNm.trim()) {
		vAlertError('시나리오명을 입력해주세요.')
		return
	}
	try {
		const payload = {
			scenarioId: currentMaster.scenarioId,
			scenarioNm: currentMaster.scenarioNm,
			isActive: currentMaster.isActive,
			nodes: blocks.value
		}
		const res = await api.post('/crm/ars/scenario-save', payload)
		vAlert(res.data.message || '저장되었습니다.')
		loadScenarios()
	} catch (e: any) {
		vAlertError(e.response?.data?.message || '저장 실패')
	}
}

onMounted(() => {
	loadScenarios()
})
</script>

<style scoped>
.hgpa050u-wrapper { height: calc(100vh - 110px); font-family: 'Pretendard', sans-serif; }
.btn-line button { background: #fff; border: 1px solid #dee2e6; padding: 2px 15px; font-size: 0.85rem; border-radius: 4px; margin-right: 4px; transition: all 0.2s; }
.block-card { border-radius: 8px; border-left: 4px solid #0d6efd !important; }
.extra-small { font-size: 0.75rem; }
</style>
