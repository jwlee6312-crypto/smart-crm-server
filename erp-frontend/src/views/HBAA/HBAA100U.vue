<!--
	=============================================================
	프로그램명	  : 공통 게시판 관리 (HBAA100U - HBAA200U 분할 표준 레이아웃 적용)
    프로그램 ID	: HBAA100U
	작성일자	    : 2026.12.11
	작성자	      : AI Assistant
	Description	: 게시판 목록 및 상세 작성 분할 관제 레이아웃
	=============================================================
-->

<template>
	<AppAlert :show="showAlert" :error="showError" :message="alertMessage" />

	<div class="erp-container d-flex flex-column h-100 bg-white">
		<!-- 🚀 1. 상단 글로벌 표준 액션 바 -->
		<div class="erp-header d-flex justify-content-between align-items-center flex-shrink-0 border-bottom bg-white py-2 px-3 sticky-top shadow-sm">
			<div class="fw-bold ps-1 text-dark d-flex align-items-center" style="font-size: 14px;">
				<i class="bi bi-clipboard-data-fill me-2 text-primary" style="font-size: 18px;"></i>
				부속 관리 <i class="bi bi-chevron-right mx-2 small opacity-50"></i>
				게시판 관리 <i class="bi bi-chevron-right mx-2 small opacity-50"></i>
				<span class="text-primary fw-bolder">공통 게시판 관리 (HBAA100U)</span>
			</div>
			<div class="btn-group-erp d-flex gap-1 pe-3">
				<button class="btn-erp btn-init" @click="initialize">초기화</button>
				<button class="btn-erp btn-search" @click="loadList">조회</button>
				<button class="btn-erp btn-add" @click="openWriteForm">신규글쓰기</button>
				<button class="btn-erp btn-save" @click="handleSave">저장</button>
				<button class="btn-erp btn-delete" @click="handleDelete" :disabled="!bbsForm.boardid">삭제</button>
			</div>
		</div>

		<!-- 💡 2. 검색 필터 영역 -->
		<div class="p-2 bg-light border-bottom flex-shrink-0">
			<div class="card border shadow-sm">
				<div class="card-body p-2 bg-white">
					<div class="d-flex align-items-center flex-wrap gap-3 small">
						<div class="d-flex align-items-center gap-1">
							<span class="erp-label fw-bold me-1"><i class="bi bi-folder2-open me-1 text-primary"></i>게시판 구분:</span>
							<select v-model="searchParam.fancode" class="form-select form-select-sm" style="width: 150px;" @change="loadList">
								<option value="010">공지사항 (010)</option>
								<option value="020">자유게시판 (020)</option>
								<option value="030">자료실 (030)</option>
								<option value="040">Q&A게시판 (040)</option>
							</select>
						</div>
						<div class="d-flex align-items-center gap-1 ms-2">
							<span class="erp-label fw-bold me-1"><i class="bi bi-funnel me-1 text-primary"></i>검색구분:</span>
							<select v-model="searchParam.sfi" class="form-select form-select-sm" style="width: 120px;">
								<option value="ALL">전체</option>
								<option value="SUBJECT">제목</option>
								<option value="MEMO">내용</option>
								<option value="USERID">작성자</option>
							</select>
						</div>
						<div class="d-flex align-items-center gap-1 ms-2 flex-grow-1" style="max-width: 350px;">
							<span class="erp-label fw-bold me-1"><i class="bi bi-search me-1 text-primary"></i>검색어:</span>
							<input type="text" v-model="searchParam.stx" class="form-control form-control-sm" placeholder="검색어를 입력하세요..." @keyup.enter="loadList">
						</div>
						<button class="btn btn-sm btn-dark px-3 fw-bold ms-auto" @click="loadList"><i class="bi bi-search me-1"></i>검색</button>
					</div>
				</div>
			</div>
		</div>

		<!-- 📑 3. 메인 분할 영역 (좌: 게시글 목록 / 우: 게시글 상세 및 작성 폼) -->
		<div class="flex-grow-1 p-2 bg-light overflow-hidden d-flex flex-row gap-2">
			<!-- 좌측 (60%): 게시글 목록 그리드 -->
			<div class="card border shadow-sm flex-grow-1 overflow-hidden d-flex flex-column bg-white" style="width: 60%;">
				<div class="card-header bg-white py-2 px-3 border-bottom d-flex justify-content-between align-items-center">
					<span class="fw-bold small text-dark"><i class="bi bi-list-task me-1 text-primary"></i>게시글 목록 (행 클릭 시 우측에 상세 표시)</span>
					<span class="badge bg-primary-subtle text-primary">총 {{ totalCount }} 건</span>
				</div>
				<div class="card-body p-0 flex-grow-1 bg-white overflow-hidden d-flex flex-column">
					<div ref="gridRef" class="tabulator-instance flex-grow-1"></div>
				</div>
			</div>

			<!-- 우측 (40%): 게시글 상세보기 및 작성 폼 -->
			<div class="card border shadow-sm overflow-hidden d-flex flex-column bg-white" style="width: 40%;">
				<div class="card-header bg-white py-2 px-3 border-bottom d-flex justify-content-between align-items-center">
					<span class="fw-bold small text-primary"><i class="bi bi-pencil-square me-1"></i>{{ bbsForm.boardid ? '게시글 상세 및 수정' : '신규 게시글 작성' }}</span>
					<span class="badge bg-secondary-subtle text-secondary" v-if="bbsForm.boardid">NO: {{ bbsForm.boardid }}</span>
				</div>
				<div class="card-body p-3 bg-white overflow-auto d-flex flex-column gap-3">
					<div class="row g-2">
						<div class="col-md-8">
							<label class="erp-label fw-bold text-dark mb-1"><i class="bi bi-asterisk text-danger me-1"></i>제목 (subject)</label>
							<input type="text" v-model="bbsForm.subject" class="form-control form-control-sm fw-bold border-primary-subtle" placeholder="게시글 제목을 입력하세요">
						</div>
						<div class="col-md-4">
							<label class="erp-label fw-bold text-dark mb-1">게시판 분류</label>
							<select v-model="bbsForm.fancode" class="form-select form-select-sm fw-bold">
								<option value="010">공지사항 (010)</option>
								<option value="020">자유게시판 (020)</option>
								<option value="030">자료실 (030)</option>
								<option value="040">Q&A게시판 (040)</option>
							</select>
						</div>
					</div>

					<div class="flex-grow-1 d-flex flex-column">
						<label class="erp-label fw-bold text-dark mb-1"><i class="bi bi-asterisk text-danger me-1"></i>본문 내용 (memo)</label>
						<textarea v-model="bbsForm.memo" class="form-control form-control-sm flex-grow-1" style="min-height: 220px; resize: none;" placeholder="게시글 본문 내용을 입력하세요..."></textarea>
					</div>

					<div class="row g-2 pt-2 border-top">
						<div class="col-4">
							<label class="extra-small text-muted mb-1">작성자 (usernm)</label>
							<input type="text" v-model="bbsForm.usernm" class="form-control form-control-sm bg-light" readonly placeholder="자동 기록">
						</div>
						<div class="col-4">
							<label class="extra-small text-muted mb-1">작성일시 (addtime)</label>
							<input type="text" v-model="bbsForm.addtime" class="form-control form-control-sm bg-light" readonly placeholder="저장 시 자동 기록">
						</div>
						<div class="col-4">
							<label class="extra-small text-muted mb-1">조회수 (readcnt)</label>
							<input type="text" v-model="bbsForm.readcnt" class="form-control form-control-sm bg-light text-center" readonly placeholder="0">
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

const gridRef = ref<HTMLElement | null>(null)
let gridInstance: Tabulator | null = null

const searchParam = reactive({
	fancode: '010',
	sfi: 'ALL',
	stx: '',
	page: 1,
	limit: 100
})

const totalCount = ref(0)
const bbsForm = reactive({
	boardid: '',
	fancode: '010',
	subject: '',
	memo: '',
	usernm: '',
	addtime: '',
	readcnt: 0
})

const initialize = () => {
	searchParam.fancode = '010'
	searchParam.sfi = 'ALL'
	searchParam.stx = ''
	openWriteForm()
	loadList()
}

const openWriteForm = () => {
	Object.assign(bbsForm, {
		boardid: '',
		fancode: searchParam.fancode || '010',
		subject: '',
		memo: '',
		usernm: authStore.usernm || '상담원',
		addtime: '',
		readcnt: 0
	})
}

const loadList = async () => {
	try {
		const res = await api.get('/bbs/list', { params: searchParam })
		if (res.data) {
			const list = res.data.list || res.data || []
			totalCount.value = res.data.total || list.length
			gridInstance?.setData(list)
		}
	} catch (e) {
		vAlertError('목록 로드 실패')
	}
}

const openDetail = async (id: string) => {
	try {
		const res = await api.get('/bbs/detail', { params: { boardid: id } })
		if (res.data) {
			Object.assign(bbsForm, res.data)
		}
	} catch (e) {
		vAlertError('상세 정보 로드 실패')
	}
}

const handleSave = async () => {
	if (!bbsForm.subject.trim()) return vAlertError('제목을 입력하세요.')
	if (!bbsForm.memo.trim()) return vAlertError('본문 내용을 입력하세요.')

	try {
		const payload = {
			boardid: bbsForm.boardid,
			fancode: bbsForm.fancode || searchParam.fancode,
			subject: bbsForm.subject,
			memo: bbsForm.memo
		}

		await api.post('/bbs/save', payload)
		vAlert('게시글이 정상적으로 저장되었습니다.')
		openWriteForm()
		loadList()
	} catch (e) {
		vAlertError('저장 실패')
	}
}

const handleDelete = async () => {
	if (!bbsForm.boardid) return vAlertError('삭제할 게시글을 먼저 선택하세요.')
	if (!confirm('정말 선택한 게시글을 삭제하시겠습니까?')) return

	try {
		await api.post('/bbs/delete', { boardid: bbsForm.boardid })
		vAlert('게시글이 삭제되었습니다.')
		openWriteForm()
		loadList()
	} catch (e) {
		vAlertError('삭제 실패')
	}
}

const initGrid = () => {
	if (!gridRef.value) return
	gridInstance = new Tabulator(gridRef.value, {
		layout: "fitColumns",
		height: "100%",
		selectable: 1,
		placeholder: "등록된 게시글이 없습니다.",
		columns: [
			{ title: "NO", field: "boardid", width: 70, hozAlign: "center" },
			{ title: "제목", field: "subject", minWidth: 200, hozAlign: "left" },
			{ title: "작성자", field: "usernm", width: 100, hozAlign: "center" },
			{ title: "등록일시", field: "addtime", width: 140, hozAlign: "center" },
			{ title: "조회수", field: "readcnt", width: 70, hozAlign: "center" }
		]
	})

	gridInstance.on("rowClick", (e, row) => {
		const d = row.getData()
		openDetail(d.boardid)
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
