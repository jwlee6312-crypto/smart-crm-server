<!--
	=============================================================
	프로그램명	  : 전사 운영 캘린더 일정 관리 (HBAA200U)
    프로그램 ID	: HBAA200U
	작성일자	    : 2026.12.11
	작성자	      : AI Assistant
	Description	: tb_schedule 테이블 연동 전사 운영 캘린더 일정 등록 및 관리
	=============================================================
-->

<template>
	<AppAlert :show="showAlert" :error="showError" :message="alertMessage" />

	<div class="erp-container d-flex flex-column h-100 bg-white">
		<!-- 🚀 1. 상단 글로벌 표준 액션 바 -->
		<div class="erp-header d-flex justify-content-between align-items-center flex-shrink-0 border-bottom bg-white py-2 px-3 sticky-top shadow-sm">
			<div class="fw-bold ps-1 text-dark d-flex align-items-center" style="font-size: 14px;">
				<i class="bi bi-calendar3 me-2 text-primary" style="font-size: 18px;"></i>
				부속 관리 <i class="bi bi-chevron-right mx-2 small opacity-50"></i>
				게시판 관리 <i class="bi bi-chevron-right mx-2 small opacity-50"></i>
				<span class="text-primary fw-bolder">전사 운영 캘린더 일정 관리 (HBAA200U)</span>
			</div>
			<div class="btn-group-erp d-flex gap-1 pe-3">
				<button class="btn-erp btn-init" @click="initialize">초기화</button>
				<button class="btn-erp btn-search" @click="loadScheduleList">조회</button>
				<button class="btn-erp btn-add" @click="openAddForm">신규등록</button>
				<button class="btn-erp btn-save" @click="handleSave">저장</button>
				<button class="btn-erp btn-delete" @click="handleDelete" :disabled="!form.id">삭제</button>
			</div>
		</div>

		<!-- 💡 2. 검색 필터 영역 -->
		<div class="p-2 bg-light border-bottom flex-shrink-0">
			<div class="card border shadow-sm">
				<div class="card-body p-2 bg-white">
					<div class="d-flex align-items-center flex-wrap gap-3 small">
						<div class="d-flex align-items-center gap-1">
							<span class="erp-label fw-bold me-1"><i class="bi bi-calendar-range me-1 text-primary"></i>조회기간:</span>
							<input type="date" v-model="filter.frdt" class="form-control form-control-sm" style="width: 140px;" />
							<span>~</span>
							<input type="date" v-model="filter.todt" class="form-control form-control-sm" style="width: 140px;" />
						</div>
						<div class="d-flex align-items-center gap-1 ms-3">
							<span class="erp-label fw-bold me-1"><i class="bi bi-search me-1 text-primary"></i>검색어:</span>
							<input type="text" v-model="filter.keyword" class="form-control form-control-sm" style="width: 200px;" placeholder="제목 또는 내용 검색" @keyup.enter="loadScheduleList">
						</div>
						<button class="btn btn-sm btn-dark px-3 fw-bold ms-auto" @click="loadScheduleList"><i class="bi bi-search me-1"></i>검색</button>
					</div>
				</div>
			</div>
		</div>

		<!-- 📑 3. 메인 분할 영역 (좌: 스케줄 목록 / 우: 일정 상세 등록 폼) -->
		<div class="flex-grow-1 p-2 bg-light overflow-hidden d-flex flex-row gap-2">
			<!-- 좌측 (60%): 일정 목록 그리드 -->
			<div class="card border shadow-sm flex-grow-1 overflow-hidden d-flex flex-column bg-white" style="width: 60%;">
				<div class="card-header bg-white py-2 px-3 border-bottom d-flex justify-content-between align-items-center">
					<span class="fw-bold small text-dark"><i class="bi bi-list-stars me-1 text-primary"></i>전사 일정 목록 (행 클릭 시 우측에 상세 표시)</span>
					<span class="badge bg-primary-subtle text-primary">총 {{ scheduleCount }} 건</span>
				</div>
				<div class="card-body p-0 flex-grow-1 bg-white overflow-hidden d-flex flex-column">
					<div ref="gridRef" class="tabulator-instance flex-grow-1"></div>
				</div>
			</div>

			<!-- 우측 (40%): 일정 등록 및 수정 폼 -->
			<div class="card border shadow-sm overflow-hidden d-flex flex-column bg-white" style="width: 40%;">
				<div class="card-header bg-white py-2 px-3 border-bottom d-flex justify-content-between align-items-center">
					<span class="fw-bold small text-primary"><i class="bi bi-pencil-square me-1"></i>{{ form.id ? '일정 상세 및 수정' : '신규 일정 등록' }}</span>
					<span class="badge bg-secondary-subtle text-secondary" v-if="form.id">ID: {{ form.id }}</span>
				</div>
				<div class="card-body p-3 bg-white overflow-auto d-flex flex-column gap-3">
					<div class="row g-2">
						<div class="col-md-7">
							<label class="erp-label fw-bold text-dark mb-1"><i class="bi bi-asterisk text-danger me-1"></i>약속일자 (sch_date)</label>
							<input type="date" v-model="form.sch_date" class="form-control form-control-sm fw-bold">
						</div>
						<div class="col-md-5">
							<label class="erp-label fw-bold text-dark mb-1">시간 (sch_time)</label>
							<input type="time" v-model="form.sch_time" class="form-control form-control-sm text-center">
						</div>
					</div>

					<div>
						<label class="erp-label fw-bold text-dark mb-1"><i class="bi bi-asterisk text-danger me-1"></i>일정 제목 (title)</label>
						<input type="text" v-model="form.title" class="form-control form-control-sm fw-bold border-primary-subtle" placeholder="예: 2026년 주간 운영 회의">
					</div>

					<div class="flex-grow-1 d-flex flex-column">
						<label class="erp-label fw-bold text-dark mb-1">상세 내용 (content)</label>
						<textarea v-model="form.content" class="form-control form-control-sm flex-grow-1" style="min-height: 180px; resize: none;" placeholder="일정 상세 내용 및 공유할 메모 항목을 입력하세요..."></textarea>
					</div>

					<div class="row g-2 pt-2 border-top">
						<div class="col-6">
							<label class="extra-small text-muted mb-1">등록자 (userid)</label>
							<input type="text" v-model="form.userid" class="form-control form-control-sm bg-light" readonly>
						</div>
						<div class="col-6">
							<label class="extra-small text-muted mb-1">등록일시 (addtime)</label>
							<input type="text" v-model="form.addtime" class="form-control form-control-sm bg-light" readonly placeholder="저장 시 자동 기록">
						</div>
					</div>
				</div>
			</div>
		</div>
	</div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { TabulatorFull as Tabulator } from 'tabulator-tables'
import 'tabulator-tables/dist/css/tabulator_bootstrap5.min.css'
import { api } from '@/utils/axios'
import { useAlerts } from '@/composables/useAlerts'
import { useAuthStore } from '@/stores/authStore'
import AppAlert from '@/components/AppAlert.vue'

const { showAlert, showError, vAlert, vAlertError, alertMessage } = useAlerts()
const authStore = useAuthStore()

const filter = reactive({
	frdt: '',
	todt: '',
	keyword: ''
})

const scheduleCount = ref(0)
const gridRef = ref<HTMLElement | null>(null)
let tabulatorInstance: Tabulator | null = null

const form = reactive({
	id: null as number | null,
	sch_date: '',
	sch_time: '09:00',
	title: '',
	content: '',
	userid: '',
	addtime: ''
})

const initialize = () => {
	const today = new Date()
	const firstDay = new Date(today.getFullYear(), today.getMonth(), 1).toISOString().split('T')[0]
	const lastDay = new Date(today.getFullYear(), today.getMonth() + 1, 0).toISOString().split('T')[0]

	filter.frdt = firstDay
	filter.todt = lastDay
	filter.keyword = ''

	openAddForm()
	loadScheduleList()
}

const openAddForm = () => {
	const todayStr = new Date().toISOString().split('T')[0]
	form.id = null
	form.sch_date = todayStr
	form.sch_time = '09:00'
	form.title = ''
	form.content = ''
	form.userid = authStore.userid || 'admin'
	form.addtime = ''
}

const loadScheduleList = async () => {
	try {
		const res = await api.get('/haba/schedule/list', { params: filter })
		const list = Array.isArray(res.data) ? res.data : (res.data?.data || [])

		scheduleCount.value = list.length
		if (tabulatorInstance) {
			tabulatorInstance.setData(list)
		}
	} catch (e) {
		vAlertError('일정 목록 조회 실패')
	}
}

const handleSave = async () => {
	if (!form.sch_date) return vAlertError('약속일자를 선택하세요.')
	if (!form.title.trim()) return vAlertError('일정 제목을 입력하세요.')

	try {
		const payload = {
			id: form.id,
			sch_date: form.sch_date,
			sch_time: form.sch_time || '09:00',
			title: form.title,
			content: form.content,
			userid: form.userid || authStore.userid || 'admin'
		}

		const res = await api.post('/haba/schedule/save', payload)
		vAlert(res.data.message || '저장되었습니다.')
		openAddForm()
		loadScheduleList()
	} catch (e: any) {
		vAlertError(e.response?.data?.message || '일정 저장 실패')
	}
}

const handleDelete = async () => {
	if (!form.id) return vAlertError('삭제할 일정을 먼저 선택하세요.')
	if (!confirm('현재 선택한 일정을 삭제하시겠습니까?')) return

	try {
		const res = await api.post('/haba/schedule/delete', { id: form.id })
		vAlert(res.data.message || '삭제되었습니다.')
		openAddForm()
		loadScheduleList()
	} catch (e: any) {
		vAlertError(e.response?.data?.message || '삭제 실패')
	}
}

const initGrid = () => {
	if (!gridRef.value) return
	tabulatorInstance = new Tabulator(gridRef.value, {
		layout: "fitColumns",
		height: "100%",
		selectable: 1,
		placeholder: "등록된 전사 운영 일정이 없습니다.",
		columns: [
			{ title: "No", field: "id", width: 60, hozAlign: "center" },
			{ title: "약속일자", field: "sch_date", width: 110, hozAlign: "center" },
			{ title: "시간", field: "sch_time", width: 80, hozAlign: "center" },
			{ title: "일정 제목", field: "title", minWidth: 180, hozAlign: "left" },
			{ title: "등록자", field: "userid", width: 90, hozAlign: "center" },
			{ title: "등록일시", field: "addtime", width: 140, hozAlign: "center" }
		]
	})

	tabulatorInstance.on("rowClick", (e, row) => {
		const d = row.getData()
		form.id = d.id
		form.sch_date = d.sch_date
		form.sch_time = d.sch_time || '09:00'
		form.title = d.title || ''
		form.content = d.content || ''
		form.userid = d.userid || ''
		form.addtime = d.addtime || ''
	})
}

onMounted(() => {
	initGrid()
	initialize()
})
</script>

<style scoped>
.erp-container { height: 100vh; font-family: 'Pretendard', sans-serif; }
.erp-label { font-size: 0.8rem; color: #495057; }
.extra-small { font-size: 0.72rem; }
</style>
