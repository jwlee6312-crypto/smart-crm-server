<!--
	=============================================================
	프로그램명	  : 캠페인 옴니채널 상담 워크스페이스 (Premium Design)
    프로그램 ID	: HGOA100U
	작성일자	    : 2026.07.08
	작성자	      : AI Assistant
	Description	: 캠페인 고객 상담 및 결과 저장 (고급형 UI/UX 적용)
	=============================================================
-->

<template>
	<AppAlert :show="showAlert" :error="showError" :message="alertMessage" />

	<div class="omni-workspace bg-soft-gray text-start d-flex flex-column h-100 overflow-hidden">
        <!-- 1. 고밀도 상단 헤더 -->
		<header class="omni-header shadow-sm bg-white border-bottom py-1 px-3 d-flex align-items-center justify-content-between flex-shrink-0">
			<div class="d-flex align-items-center gap-3">
				<div class="logo-badge bg-primary text-white rounded-3 px-2 py-1 me-2">
                    <i class="bi bi-headset fs-5"></i>
                </div>
                <div class="campaign-selector">
					<select v-model="selected_camp_no" class="form-select form-select-sm fw-bold border-0 bg-light-blue shadow-none" style="min-width: 280px;" @change="handle_camp_change">
						<option value="">대상 캠페인을 선택하세요</option>
						<option v-for="cp in campaigns" :key="cp.camp_no" :value="cp.camp_no">
							[{{ cp.survgbnm || '유형' }}] {{ cp.camp_nm }}
						</option>
					</select>
				</div>
                <div class="stats-group d-flex gap-2 align-items-center ms-4 overflow-auto hide-scrollbar flex-nowrap">
					<div class="stat-badge pointer" :class="{active: current_filter === ''}" @click="apply_filter('')">
						<span class="label">전체</span><span class="value">{{ stats.tot_cnt || 0 }}</span>
					</div>
					<div v-for="item in detail_stats" :key="item.rslt_cd"
						 class="stat-badge pointer" :class="{active: current_filter === item.rslt_cd}" @click="apply_filter(item.rslt_cd)">
						<span class="label">{{ item.rslt_nm }}</span><span class="value">{{ item.cnt }}</span>
					</div>
				</div>
			</div>
			<div class="agent-info-box d-flex align-items-center gap-3">
                <div v-if="ctiStore.isTalking" class="rec-indicator"><span class="dot red"></span> 녹음중</div>
				<div class="inner-badge">내선: {{ authStore.inner_no || '101' }}</div>
			</div>
		</header>

		<main class="omni-body row g-2 p-2 flex-grow-1 overflow-hidden">
            <!-- [좌측] 고객 리스트 및 이력 -->
			<aside class="col-md-3 col-lg-2 d-flex flex-column h-100 gap-2 overflow-hidden">
				<div class="card shadow-sm border-0 flex-grow-1 overflow-hidden d-flex flex-column">
					<div class="card-header bg-white py-2 px-3 border-bottom d-flex gap-1 align-items-center">
						<i class="bi bi-people-fill text-primary"></i>
                        <input type="text" v-model="search_keyword" class="form-control form-control-sm border-0 bg-light" placeholder="고객 검색..." @keyup.enter="load_customer_list">
						<i class="bi bi-search text-muted pointer" @click="load_customer_list"></i>
					</div>
					<div class="flex-grow-1 position-relative">
						<div ref="customer_table_ref" class="tabulator-omni"></div>
					</div>
				</div>
				<div class="card shadow-sm border-0 h-40 overflow-hidden d-flex flex-column bg-white">
					<div class="card-header bg-light-gray py-2 px-3 fw-bold small border-bottom">상담 타임라인</div>
					<div class="p-2 timeline-scroll overflow-auto flex-grow-1">
						<div v-for="(log, idx) in timeline_data" :key="idx" class="timeline-box">
                            <div class="time">{{ format_date(log.addtime) }}</div>
                            <div class="desc"><span class="badge bg-soft-blue text-primary">{{ log.rslt_nm }}</span> {{ log.remark || log.memo }}</div>
						</div>
                        <div v-if="timeline_data.length === 0" class="text-center py-4 text-muted small">이력이 없습니다.</div>
					</div>
				</div>
			</aside>

            <!-- [중앙] 메인 상담 영역 -->
			<section class="col-md-6 col-lg-7 d-flex flex-column h-100 gap-2 overflow-hidden">
                <!-- 선택된 고객 헤더 -->
				<div class="card shadow-sm border-0 overflow-hidden customer-active-card" v-if="selected_customer">
					<!-- 🚀 [실시간 통화 & 스테레오 녹취 상태 인디케이터 배너] -->
					<div v-if="is_calling || ctiStore.isTalking || current_rec_file" class="call-active-banner text-white px-3 py-2 d-flex align-items-center justify-content-between rounded-top shadow-sm">
						<div class="d-flex align-items-center gap-2 fw-bold small">
							<span class="pulse-dot"></span>
							<i class="bi bi-telephone-fill"></i>
							<span>{{ call_status_text || '통화 진행 중 (CTI Active)' }}</span>
						</div>
						<div class="d-flex align-items-center gap-2 small">
							<span class="badge bg-white text-danger fw-bolder px-2 py-1"><i class="bi bi-mic-fill me-1"></i>녹취작동 (Stereo REC)</span>
							<span class="x-small opacity-90 ms-2 text-warning fw-bold" v-if="current_rec_file">REC: {{ current_rec_file }}</span>
						</div>
					</div>

					<div class="card-body p-3 d-flex align-items-center justify-content-between">
                        <div class="d-flex align-items-center gap-4">
                            <div class="avatar-large bg-primary text-white">{{ selected_customer.cust_nm?.[0] }}</div>
                            <div>
                                <h4 class="fw-bold mb-0">{{ selected_customer.cust_nm }} <small class="text-muted ms-2 fs-6">{{ customer_info.tel_no }}</small></h4>
                                <div class="text-muted small mt-1">{{ customer_info.email }}</div>
                            </div>
                        </div>
                        <div class="d-flex gap-2">
                            <!-- 🚀 [해결] 통화 중 또는 전화 연결 시도 중일 때 빨간색 [전화끊기] 버튼 노출 -->
                            <button v-if="ctiStore.isTalking || is_calling" class="btn btn-danger rounded-pill px-4 fw-bold shadow-sm" @click="hangup_call">
								<i class="bi bi-telephone-x-fill me-1"></i>전화끊기
							</button>
                            <button v-else class="btn btn-primary rounded-pill px-4 fw-bold" @click="make_call">
								<i class="bi bi-telephone-outbound-fill me-1"></i>전화하기
							</button>
                            <button class="btn btn-outline-info rounded-pill px-4" @click="handle_invite" :disabled="!customer_info.email || !customer_info.email.trim()" :title="!customer_info.email ? '고객 이메일 정보 없음' : '채팅 상담 초대장 발송'">초대</button>
                        </div>
					</div>
                    <div class="ext-data-strip px-3 py-2 bg-light d-flex gap-3 overflow-auto hide-scrollbar">
                        <div v-for="(val, key) in filtered_ext_data" :key="key" class="ext-item">
                            <span class="key">{{ key }}</span><span class="val">{{ val }}</span>
                        </div>
                    </div>
				</div>

				<div class="card shadow-sm border-0 flex-grow-1 overflow-hidden d-flex flex-column bg-white rounded-3">
					<!-- 선택 전 대시보드 화면 -->
                    <div v-if="!selected_customer" class="empty-dashboard d-flex flex-column align-items-center justify-content-center h-100 text-center p-5">
                        <div class="empty-icon-wrap mb-4">
                            <i class="bi bi-ui-checks-grid display-1 text-light-blue"></i>
                        </div>
                        <h4 class="fw-bold text-dark">캠페인을 선택한 다음 조회된 고객을 선택하여 상담을 시작하세요</h4>
                        <p class="text-muted">좌측 목록에서 상담 대상을 클릭하면 설문 및 채팅이 활성화됩니다.</p>
                        <div class="row g-3 mt-4 w-75">
                            <div class="col-4">
                                <div class="p-3 border rounded bg-light">
                                    <div class="text-muted extra-small">진행률</div>
                                    <div class="h5 fw-bold mb-0">{{ Math.round((stats.tot_cnt - stats.ready_cnt) / (stats.tot_cnt || 1) * 100) }}%</div>
                                </div>
                            </div>
                            <div class="col-4">
                                <div class="p-3 border rounded bg-light">
                                    <div class="text-muted extra-small">잔여 대상</div>
                                    <div class="h5 fw-bold mb-0">{{ stats.ready_cnt || 0 }}건</div>
                                </div>
                            </div>
                            <div class="col-4">
                                <div class="p-3 border rounded bg-light">
                                    <div class="text-muted extra-small">나의 실적</div>
                                    <div class="h5 fw-bold mb-0">12건</div>
                                </div>
                            </div>
                        </div>
                    </div>

                    <!-- 설문 영역 -->
                    <template v-else>
                        <div class="card-header bg-white py-2 px-3 fw-bold text-primary border-bottom d-flex align-items-center">
                            <i class="bi bi-clipboard2-check me-2"></i> 상담 설문 조사
                        </div>
                        <div class="card-body p-4 overflow-auto flex-grow-1">
                            <div v-for="(q, idx) in survey_questions" :key="q.surv_no" class="survey-card mb-4 p-3 border rounded-3 shadow-sm-hover">
                                <div class="q-header d-flex gap-2 mb-3">
                                    <span class="q-no">Q{{ idx + 1 }}</span>
                                    <span class="q-text fw-bold">{{ q.question }}</span>
                                </div>
                                <div class="ans-group d-flex flex-wrap gap-2 mb-2">
                                    <div v-for="sample in q.sample_list" :key="sample.no"
                                          class="ans-chip"
                                          :class="{selected: q.user_ans_no === sample.no}"
                                          @click="q.user_ans_no = sample.no; q.user_essay = sample.text">
                                        {{ sample.text }}
                                    </div>
                                </div>
                                <input type="text" v-model="q.user_essay" class="form-control form-control-sm border-0 bg-light" placeholder="기타 답변이 있다면 입력하세요...">
                            </div>
                        </div>
                        <!-- 결과 저장 하단 바 -->
                        <div class="card-footer bg-white p-3 border-top shadow-sm">
                            <div class="row g-2">
                                <div class="col-md-3">
                                    <select v-model="call_result.rslt_cd" class="form-select border-primary-subtle fw-bold">
                                        <option value="">결과 선택</option>
                                        <option v-for="code in result_codes" :key="code.codecd" :value="code.codecd">{{ code.codenm }}</option>
                                    </select>
                                </div>
                                <div class="col-md-6">
                                    <input type="text" v-model="call_result.memo" class="form-control" placeholder="상담 중요 내용을 메모하세요 (AI 요약에 활용됩니다)">
                                </div>
                                <div class="col-md-3">
                                    <button class="btn btn-primary w-100 fw-bold py-2 shadow-sm" @click="handle_save_all" :disabled="is_saving">
                                        상담 통합 저장 완료
                                    </button>
                                </div>
                            </div>
                        </div>
                    </template>
				</div>
			</section>

			<!-- [우측] 채팅 상담 영역 -->
			<aside class="col-md-3 col-lg-3 d-flex flex-column h-100 overflow-hidden">
				<div class="card shadow-sm border-0 h-100 d-flex flex-column bg-white rounded-3">
                    <div class="card-header bg-dark text-white py-3 px-3 d-flex justify-content-between align-items-center">
                        <div class="d-flex align-items-center gap-2">
                            <h6 class="fw-bold mb-0 small"><i class="bi bi-chat-dots-fill me-1 text-info"></i>실시간 옴니채널 상담</h6>
                            <span v-if="is_customer_left" class="badge bg-danger extra-small px-2"><i class="bi bi-person-x-fill me-1"></i>고객 퇴장함</span>
                            <span v-else-if="is_customer_joined" class="badge bg-success animate-pulse extra-small px-2"><i class="bi bi-person-check-fill me-1"></i>고객 입장완료</span>
                            <span v-else-if="is_chat_ready" class="badge bg-warning text-dark extra-small px-2"><i class="bi bi-hourglass-split me-1"></i>초대 대기중</span>
                        </div>
                        <button class="btn btn-xs btn-outline-info" @click="handle_clear_chat">초기화</button>
                    </div>
                    <!-- 💡 고객 입장/퇴장 상태 안내 바 -->
                    <div v-if="is_customer_left" class="bg-danger-subtle text-danger p-2 px-3 border-bottom extra-small fw-bold d-flex align-items-center justify-content-between">
                        <span><i class="bi bi-door-closed-fill me-1"></i>고객님이 상담실에서 퇴장하셨습니다. (상담을 마무리하세요)</span>
                        <span class="badge bg-danger text-white">LEFT</span>
                    </div>
                    <div v-else-if="is_customer_joined" class="bg-success-subtle text-success p-2 px-3 border-bottom extra-small fw-bold d-flex align-items-center justify-content-between">
                        <span><i class="bi bi-person-circle me-1"></i>고객님이 실시간 상담실에 접속하셨습니다! 대화를 시작하세요.</span>
                        <span class="badge bg-success text-white">ONLINE</span>
                    </div>
                    <div v-else-if="is_chat_ready" class="bg-warning-subtle text-dark p-2 px-3 border-bottom extra-small fw-bold d-flex align-items-center justify-content-between">
                        <span><i class="bi bi-envelope-check-fill me-1"></i>초대장 발송 완료! 고객 접속 대기 중...</span>
                        <span class="badge bg-warning text-dark">WAITING</span>
                    </div>
                    <div class="chat-log flex-grow-1 p-3 bg-light-blue-subtle overflow-auto" ref="agent_scroll_ref">
                        <div v-for="(msg, idx) in agent_chat_history" :key="idx" class="message-wrapper mb-2">
                            <div v-if="msg.is_system" class="alert alert-info py-2 px-3 extra-small mb-2 text-center rounded-3 shadow-sm border-info-subtle">
                                <i class="bi bi-info-circle-fill me-1"></i>{{ msg.text }}
                            </div>
                            <div v-else class="message-bubble shadow-sm" :class="msg.is_me ? 'bg-primary text-white ms-auto' : 'bg-white text-dark me-auto'">{{ msg.text }}</div>
                        </div>
                        <div v-if="agent_chat_history.length === 0" class="chat-empty text-center text-muted py-5 mt-5">
                            <i class="bi bi-chat-square-quote display-4 opacity-25"></i>
                            <div class="small mt-2">채팅 상담 내역이 없습니다.</div>
                        </div>
                    </div>
                    <div class="chat-input-area p-3 bg-white border-top">
                        <div class="input-group">
                            <input type="text" v-model="agent_reply_input" class="form-control border-0 bg-light px-3" placeholder="메시지를 입력하세요..." @keyup.enter="send_agent_reply">
                            <button class="btn btn-primary" @click="send_agent_reply"><i class="bi bi-send-fill"></i></button>
                        </div>
                    </div>
                </div>
			</aside>
		</main>
	</div>
</template>

<script lang="ts">
export default {
    name: 'HGOA100U' // 💡 Keep-alive 캐싱을 위한 명시적 이름
}
</script>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import { TabulatorFull as Tabulator } from 'tabulator-tables'
import 'tabulator-tables/dist/css/tabulator_bootstrap5.min.css'
import { useAlerts } from '@/composables/useAlerts'
import { api } from '@/utils/axios'
import { useAuthStore } from '@/stores/authStore'
import { useCtiStore } from '@/stores/ctiStore'
import { fetchCrmSelectData } from '@/composables/useFetchSelectData'
import AppAlert from '@/components/AppAlert.vue'

const { showAlert, showError, vAlert, vAlertError, alertMessage } = useAlerts()
const authStore = useAuthStore(); const ctiStore = useCtiStore()

const current_filter = ref(''); const session_start_time = ref('');
const stats = reactive<any>({ tot_cnt: 0, ready_cnt: 0 }); const detail_stats = ref<any[]>([])
const campaigns = ref<any[]>([]); const selected_camp_no = ref('')
const search_keyword = ref(''); const selected_customer = ref<any>(null)
const customer_info = reactive({ email: '', tel_no: '' })
const filtered_ext_data = ref<any>({}); const result_codes = ref<any[]>([])
const survey_questions = ref<any[]>([]);
const call_result = reactive({ rslt_cd: '', memo: '' })
const agent_chat_history = ref<any[]>([]); const agent_reply_input = ref('')
const is_chat_ready = ref(false); // 💡 초대 성공 후 대기 상태
const is_customer_joined = ref(false); // 💡 고객 실시간 접속 완료 상태
const is_customer_left = ref(false); // 💡 고객 실시간 퇴장 상태
const timeline_data = ref<any[]>([])
const is_saving = ref(false)
const current_rec_file = ref('') // 🚀 [추가] 현재 발신 중인 녹취파일명 보관용

let customer_table_instance: Tabulator | null = null; const customer_table_ref = ref<HTMLDivElement | null>(null)
const agent_scroll_ref = ref<HTMLElement | null>(null)

const parseExtData = (ext: any) => {
    if (!ext) return {};
    try {
        let p = ext;
        if (typeof p === 'string') { p = JSON.parse(p); if (typeof p === 'string') p = JSON.parse(p); }
        return typeof p === 'object' ? p : {};
    } catch (e) { return {}; }
}

const fetch_messages = async () => {
    const emailKey = (customer_info.email || '').trim().toLowerCase();
    if (!emailKey) return;
    try {
        const res = await api.get('/common/chat/messages', { params: { email: emailKey } });
        const list = Array.isArray(res.data) ? res.data : (res.data?.data || []);

        let hasJoin = false;
        let hasLeave = false;

        const newHistory = list.map((m: any) => {
            const t = String(m.message_type).toLowerCase();
            const isMe = t === '1' || t.includes('outgoing');
            const txt = m.content || '';
            const isSys = m.is_system || txt.includes('입장') || txt.includes('퇴장') || txt.includes('[시스템]');

            // 🚀 고객메시지(message_type: 0) 수신 시 또는 '입장' 키워드 수신 시 입장 확정
            if (txt.includes('입장') || t === '0' || t.includes('incoming')) {
                hasJoin = true;
            }
            if (txt.includes('퇴장')) {
                hasLeave = true;
            }
            return {
                text: txt,
                is_me: isMe,
                is_system: isSys
            };
        });

        if (hasJoin && !hasLeave) {
            is_customer_joined.value = true;
            is_customer_left.value = false;
            is_chat_ready.value = true;
        } else if (hasLeave) {
            is_customer_joined.value = false;
            is_customer_left.value = true;
        }

        // 🚀 기존 대기 멘트 및 메시지 유지하며 새 메시지 병합 추가
        const combined = [...agent_chat_history.value];
        for (const msg of newHistory) {
            if (!combined.some(c => c.text === msg.text)) {
                combined.push(msg);
            }
        }

        // 🚀 고객 입장 감지 시 우측 대화창에 [고객 입장] 알림 메시지 자동 보강
        if (hasJoin && !hasLeave && !combined.some(c => c.text.includes('입장하셨습니다') || c.text.includes('[고객 입장]'))) {
            combined.push({
                text: `👋 [고객 입장] 고객님이 실시간 상담실에 접속하셨습니다.`,
                is_system: true
            });
        }

        agent_chat_history.value = combined;
        nextTick(scrollChatToBottom);
    } catch (e) {}
}

const send_agent_reply = async () => {
    const content = agent_reply_input.value.trim();
    if (!content) return;
    if (!customer_info.email) {
        return vAlertError('상담 대상 고객이 선택되지 않았거나 이메일 정보가 없습니다.');
    }
    // 🚀 엔터 입력 시 화면 말풍선에 즉시 반영 (Optimistic UI Update)
    agent_chat_history.value.push({ text: content, is_me: true });
    agent_reply_input.value = '';
    nextTick(scrollChatToBottom);

    try {
        // 🚀 [100% 웹소켓 실시간 전송] 상담원 메시지 입력 시 고객 모바일로 소켓 패킷 즉시 전송
        if (agentSocket && agentSocket.readyState === WebSocket.OPEN) {
            agentSocket.send(JSON.stringify({
                type: 'CHAT_MESSAGE',
                email: customer_info.email,
                content: content,
                message_type: '1'
            }));
        }

        await api.post('/common/chat/reply', {
            email: customer_info.email,
            toemail: customer_info.email,
            content: content
        });
        await fetch_messages();
    } catch (e) {
        vAlertError('메시지 전송 실패');
    }
}

const handle_clear_chat = async () => {
    if (!customer_info.email) return vAlertError('대상 고객 없음');
    if (!confirm('대화 이력을 삭제하고 상담창을 초기화하시겠습니까?')) return;
    try {
        await api.post('/common/chat/clear', { email: customer_info.email });
        agent_chat_history.value = [];
        is_chat_ready.value = false;
        is_customer_joined.value = false;
        is_customer_left.value = false;
        vAlert('초기화되었습니다.');
    } catch (e) { vAlertError('실패'); }
}

const scrollChatToBottom = () => { if (agent_scroll_ref.value) agent_scroll_ref.value.scrollTop = agent_scroll_ref.value.scrollHeight; }

const handle_camp_change = async () => {
    if (!selected_camp_no.value) {
        reset_consult_state();
        customer_table_instance?.clearData();
        return;
    }
    reset_consult_state();
    try {
        const res = await api.get('/crm/outbound/camp-stats', { params: { camp_no: selected_camp_no.value } });
        Object.assign(stats, res.data); detail_stats.value = res.data.details || [];
        const camp = campaigns.value.find(c => c.camp_no === selected_camp_no.value);
        if (camp) {
            const sres = await api.get('/crm/outbound/surv-form', { params: { surv_gb: camp.surv_gb } });
            const list = Array.isArray(sres.data) ? sres.data : [];
            survey_questions.value = list.map((q: any) => {
                const samples = q.answers ? q.answers.split(/ \/ |, /).map((s: string) => {
                    const p = s.split(':');
                    return {
                        no: p[0]?.trim(),
                        text: (p[1] || p[0])?.trim(),
                        point: p[2]?.trim() || '0'
                    };
                }) : [];
                return { surv_no: q.surv_no, question: q.question, user_essay: '', user_ans_no: '', sample_list: samples };
            });
        }
        load_customer_list();
    } catch (e) { vAlertError('로드 실패'); }
}

const reset_consult_state = () => {
    selected_customer.value = null;
    customer_info.email = '';
    customer_info.tel_no = '';
    filtered_ext_data.value = {};
    survey_questions.value.forEach(q => { q.user_ans_no = ''; q.user_essay = ''; });
    call_result.rslt_cd = '';
    call_result.memo = '';
    agent_chat_history.value = [];
    timeline_data.value = [];
}

const load_customer_list = async () => {
    if (!selected_camp_no.value) return;
    try {
        const { data } = await api.get('/crm/outbound/call-list', { params: { camp_no: selected_camp_no.value, keyword: search_keyword.value, filter: current_filter.value } });
        customer_table_instance?.setData(data);
    } catch (e) {}
}

const hangup_call = async () => {
    const agentExten = (authStore.inner_no || '101').toString().trim();
    try {
        await api.get('/crm/cti/hangup', { params: { exten: agentExten } });
        ctiStore.isTalking = false;
        is_calling.value = false;
        call_status_text.value = '';
        vAlert('전화 통화가 끊어졌습니다.');
    } catch (e) {
        console.warn('전화끊기 처리:', e);
        ctiStore.isTalking = false;
        is_calling.value = false;
        call_status_text.value = '';
    }
}

const handle_save_all = async () => {
    if (!selected_customer.value) return vAlertError('대상 선택 필요');
    if (!call_result.rslt_cd) return vAlertError('결과 선택 필요');
    is_saving.value = true;
    try {
        const chat_log_str = agent_chat_history.value.map(m => `[${m.is_me?'상담원':'고객'}] ${m.text}`).join('\n');
        await api.post('/crm/outbound/save-consolidated', {
            cmpycd: authStore.cmpycd || '',
            camp_no: selected_camp_no.value,
            call_seq: selected_customer.value.call_seq,
            cust_email: customer_info.email,
            cust_nm: selected_customer.value.cust_nm,
            call_telno: customer_info.tel_no,
            rslt_cd: call_result.rslt_cd,
            memo: call_result.memo,
            userid: authStore.userid,
            line_num: authStore.inner_no,
            start_time: session_start_time.value,
            end_time: new Date().toISOString().replace('T', ' ').substring(0, 19),
            media_type: agent_chat_history.value.length > 0 ? 'chat' : 'call',
            chat_history: chat_log_str,
            rec_file: current_rec_file.value || '', // 🚀 [해결] 백엔드 필드명(rec_file)에 맞춰 전달
            surveys: survey_questions.value.map(q => {
                const selectedSample = q.sample_list.find(s => s.no === q.user_ans_no);
                return {
                    surv_no: q.surv_no,
                    ans_no: q.user_ans_no || '001',
                    remark: q.user_essay,
                    point: selectedSample ? selectedSample.point : '0'
                };
            })
        });

        // 🚀 [해결] 상담 통합 저장 완료 시 CTI 전화 통화 자동 끊기 실행
        if (ctiStore.isTalking || is_calling.value) {
            await hangup_call();
        }

        vAlert('정상적으로 저장되었습니다.');
        handle_camp_change();
    } catch (e) { vAlertError('저장 실패'); } finally { is_saving.value = false; }
}

const init_customer_table = () => {
    if (customer_table_instance) customer_table_instance.destroy();
    customer_table_instance = new Tabulator(customer_table_ref.value!, {
        layout: "fitColumns", height: "100%", selectable: 1, placeholder: "No Data",
        columns: [
            { title: "고객명", field: "cust_nm", hozAlign: "left", formatter: (cell:any) => {
                const d = cell.getRow().getData();
                return `<div class="py-1"><div class="fw-bold small text-dark">${d.cust_nm}</div><div class="text-muted" style="font-size:0.65rem">${d.tel_no || ''}</div></div>`;
            }},
            { title: "결과", field: "rslt_nm", hozAlign: "center", width: 70, formatter: (c:any) => `<span class="badge ${c.getValue()==='완료'?'bg-primary':'bg-light text-dark border'}">${c.getValue() || '대기'}</span>` }
        ]
    });
    customer_table_instance.on("rowClick", (e, row) => {
        const d = row.getData();
        selected_customer.value = d;
        customer_info.tel_no = (d.tel_no || '').trim();
        customer_info.email = (d.email || '').trim().toLowerCase();
        filtered_ext_data.value = parseExtData(d.ext_data);
        session_start_time.value = new Date().toISOString().replace('T', ' ').substring(0, 19);
        fetch_messages();
    });
}

const apply_filter = (code: string) => { current_filter.value = code; load_customer_list(); }
const format_date = (dt: any) => dt ? new Date(dt).toLocaleString() : '';
const is_calling = ref(false)
const call_status_text = ref('')

const make_call = async () => {
    if (!selected_customer.value) {
        return vAlertError('상담 대상을 먼저 선택해 주세요.');
    }
    const destNumber = (customer_info.tel_no || '').replace(/-/g, '').trim();
    if (!destNumber) {
        return vAlertError('고객의 전화번호 정보가 존재하지 않습니다.');
    }

    // 🚀 [해결] 내선번호 빈값 방지 (없을 시 내선 101 기본 세팅)
    const agentExten = (authStore.inner_no || '101').toString().trim();

    try {
        is_calling.value = true;
        call_status_text.value = `내선 ${agentExten}번 ➔ 고객 ${destNumber}번 CTI 전화 발신 연결 중...`;
        vAlert(`내선 ${agentExten}번에서 ${destNumber}번으로 CTI 전화 발신 연결을 시도합니다...`);

        const res = await api.get('/crm/cti/make-call', {
            params: {
                exten: agentExten,
                dest: destNumber,
                context: 'outbound-call'
            }
        });

        if (res.data && (res.data.recFile || res.data.recfile)) {
            current_rec_file.value = res.data.recFile || res.data.recfile;
            ctiStore.isTalking = true;
            call_status_text.value = `🔴 통화 진행 중 (스테레오 녹취 가동 중)`;
            vAlert(`[통화 연결 완료] 고객(${destNumber})님과 CTI 통화 및 스테레오 녹취가 진행 중입니다.`);
        }
    } catch (e) {
        is_calling.value = false;
        call_status_text.value = '';
        vAlertError('발신 요청 실패 - 내선 전화기 연결 상태를 확인하세요.');
    }
}
const handle_invite = async () => {
    const email = (customer_info.email || '').trim();
    if (!email) {
        return vAlertError('고객의 이메일 정보가 존재하지 않아 초대를 진행할 수 없습니다.');
    }
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(email)) {
        return vAlertError('올바른 이메일 주소 형식이 아닙니다.');
    }
    try {
        const res = await api.post('/mail/send-invite', {
            toemail: email,
            custnm: selected_customer.value?.cust_nm || '',
            custcd: selected_customer.value?.call_seq ? selected_customer.value.call_seq.toString() : ''
        });
        if (res.data && res.data.status === 200) {
            vAlert('초대장이 성공적으로 발송되었습니다.');
            is_chat_ready.value = true;
            agent_chat_history.value.push({
                text: `[시스템] 고객(${email})님께 실시간 상담 초대 메일을 발송했습니다. 고객이 초대 링크를 클릭할 때까지 잠시 대기해 주세요.`,
                is_system: true
            });
            nextTick(scrollChatToBottom);
        } else {
            vAlertError(res.data?.message || '초대장 발송에 실패했습니다.');
        }
    } catch (e: any) {
        const errorMsg = e.response?.data?.message || e.message || '초대장 발송 중 오류가 발생했습니다.';
        vAlertError(errorMsg);
    }
}

let messageInterval: any = null;
let agentSocket: WebSocket | null = null;
let agentPingInterval: any = null;

const initAgentSocket = () => {
    try {
        const exten = authStore.inner_no || '101';
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        const host = window.location.host;
        const wsUrl = `${protocol}//${host}/api/ws/cti?exten=${encodeURIComponent(exten)}`;

        agentSocket = new WebSocket(wsUrl);

        agentSocket.onopen = () => {
            console.log('✅ [상담원 화면] CTI 실시간 웹소켓 연결 성공!');
            // 🚀 [25초 주기 핑퐁 하트비트] 상담 시 자료 검색 및 장시간 대기 타임아웃 완벽 방어
            if (agentPingInterval) clearInterval(agentPingInterval);
            agentPingInterval = setInterval(() => {
                if (agentSocket && agentSocket.readyState === WebSocket.OPEN) {
                    agentSocket.send(JSON.stringify({ type: 'PING' }));
                }
            }, 25000);
        };

        agentSocket.onmessage = (event) => {
            try {
                const data = JSON.parse(event.data);
                console.log('📡 [상담원 CTI WS 수신]:', data);

                if (data.type === 'CHAT_MESSAGE') {
                    const incomingEmail = (data.email || '').trim().toLowerCase();
                    const currentEmail = (customer_info.email || '').trim().toLowerCase();

                    if (incomingEmail && incomingEmail === currentEmail && data.content) {
                        if (data.message_type === '0' || data.message_type === 0) {
                            if (!agent_chat_history.value.some(c => c.text === data.content)) {
                                agent_chat_history.value.push({
                                    text: data.content,
                                    is_me: false,
                                    is_system: false
                                });
                                nextTick(scrollChatToBottom);
                            }
                        }
                    }
                    fetch_messages();
                } else if (data.type === 'CUSTOMER_JOIN' || data.type === 'CUSTOMER_SOCKET_ACTIVE') {
                    const incomingEmail = (data.email || '').trim().toLowerCase();
                    const currentEmail = (customer_info.email || '').trim().toLowerCase();

                    if (incomingEmail && incomingEmail === currentEmail) {
                        is_customer_joined.value = true;
                        is_customer_left.value = false;
                        is_chat_ready.value = true;

                        if (!agent_chat_history.value.some(c => c.text.includes('입장하셨습니다') || c.text.includes('[고객 입장]'))) {
                            agent_chat_history.value.push({
                                text: `👋 [소켓 상호 연결 성공] 고객(${data.name || '고객'})님이 실시간 웹소켓 통신 연결에 성공했습니다!`,
                                is_system: true
                            });
                            nextTick(scrollChatToBottom);
                        }
                    }
                } else if (data.type === 'CUSTOMER_LEAVE') {
                    const incomingEmail = (data.email || '').trim().toLowerCase();
                    const currentEmail = (customer_info.email || '').trim().toLowerCase();

                    if (incomingEmail && incomingEmail === currentEmail) {
                        is_customer_joined.value = false;
                        is_customer_left.value = true;
                    }
                }
            } catch (e) {}
        };

        agentSocket.onclose = () => {
            console.log('⚠️ [상담원 화면] CTI 웹소켓 해제 -> 2초 후 자동 재연결 시도');
            if (agentPingInterval) clearInterval(agentPingInterval);
            setTimeout(() => {
                if (!agentSocket || agentSocket.readyState === WebSocket.CLOSED) {
                    initAgentSocket();
                }
            }, 2000);
        };
    } catch (e) {}
}

onMounted(() => {
    init_customer_table();
    initAgentSocket(); // 🚀 [필수] 상담원 실시간 CTI 웹소켓 엔진 가동!
    api.get('/crm/outbound/camp-list').then(res => campaigns.value = res.data);
    fetchCrmSelectData('920').then(res => result_codes.value = res);
    messageInterval = setInterval(fetch_messages, 3000);
});

onUnmounted(() => {
    if (messageInterval) clearInterval(messageInterval);
    if (agentSocket) { agentSocket.close(); agentSocket = null; }
    if (customer_table_instance) { customer_table_instance.destroy(); customer_table_instance = null; }
});
</script>

<style scoped>
/* 전역 스타일 */
.omni-workspace { height: 100vh; font-family: 'Pretendard', sans-serif; }
.bg-soft-gray { background-color: #f4f7fa; }
.bg-light-blue { background-color: #eef2f7; }
.bg-light-blue-subtle { background-color: #f0f4f9; }

/* 헤더 & 통계 */
.omni-header { height: 50px; }
.logo-badge { background: linear-gradient(135deg, #005a9f, #0078d4); }
.stat-badge { padding: 3px 12px; border-radius: 20px; border: 1px solid #ddd; background: #fff; font-size: 0.7rem; cursor: pointer; transition: 0.2s; }
.stat-badge .label { color: #666; margin-right: 5px; }
.stat-badge .value { font-weight: 800; color: #333; }
.stat-badge.active { background: #005a9f; color: #fff; border-color: #005a9f; }
.stat-badge.active .label, .stat-badge.active .value { color: #fff; }
.inner-badge { background: #f8f9fa; border: 1px solid #dee2e6; border-radius: 4px; padding: 2px 10px; font-weight: bold; font-size: 0.7rem; }

/* 타임라인 */
.timeline-box { padding: 6px; border-left: 2px solid #ddd; margin-bottom: 4px; background: #fafafa; }
.timeline-box .time { font-size: 0.6rem; color: #999; }
.timeline-box .desc { font-size: 0.7rem; color: #444; margin-top: 1px; }

/* 고객 활성 카드 */
.customer-active-card { background: linear-gradient(to right, #ffffff, #f0f7ff); border-left: 5px solid #005a9f !important; }
.avatar-large { width: 40px; height: 40px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 1.2rem; font-weight: 800; }
.customer-active-card h4 { font-size: 1.1rem; }

/* 🚀 실시간 CTI 통화 중 & 스테레오 녹취 인디케이터 배너 */
.call-active-banner {
    background: linear-gradient(90deg, #dc3545 0%, #b02a37 100%) !important;
}
.pulse-dot {
    width: 10px;
    height: 10px;
    background-color: #ffffff;
    border-radius: 50%;
    display: inline-block;
    animation: blinkPulse 1.2s infinite alternate;
}
@keyframes blinkPulse {
    0% { opacity: 0.3; transform: scale(0.8); }
    100% { opacity: 1; transform: scale(1.3); }
}
.ext-item { white-space: nowrap; font-size: 0.7rem; }
.ext-item .key { color: #666; font-weight: bold; margin-right: 4px; }
.ext-item .val { color: #005a9f; font-weight: 600; }

/* 비어있는 상태 대시보드 */
.empty-dashboard { background-color: #fff; border-radius: 12px; }
.empty-dashboard h4 { font-size: 1.1rem; }
.empty-dashboard p { font-size: 0.8rem; }
.text-light-blue { color: #d1e3f8; }

/* 설문 카드 */
.survey-card { background: #fff; transition: 0.2s; padding: 12px !important; margin-bottom: 12px !important; }
.survey-card:hover { border-color: #005a9f !important; }
.q-no { background: #005a9f; color: #fff; padding: 1px 6px; border-radius: 3px; font-size: 0.65rem; }
.q-text { font-size: 0.85rem; }
.ans-chip { padding: 4px 12px; border-radius: 15px; border: 1px solid #eee; background: #f8f9fa; cursor: pointer; font-size: 0.75rem; transition: 0.2s; }
.ans-chip:hover { background: #eef2f7; }
.ans-chip.selected { background: #005a9f; color: #fff; border-color: #005a9f; font-weight: bold; }
.survey-card .form-control-sm { font-size: 0.75rem; height: 28px; }

/* 하단 바 */
.card-footer .form-select, .card-footer .form-control { font-size: 0.8rem; height: 32px; }
.card-footer .btn { font-size: 0.85rem; padding: 6px !important; }

/* 채팅 UI */
.message-bubble { max-width: 85%; padding: 6px 12px; border-radius: 12px; font-size: 0.8rem; }
.chat-header h6 { font-size: 0.8rem; }
.chat-input-area .form-control { font-size: 0.8rem; }
.chat-empty .small { font-size: 0.75rem; }

/* 애니메이션 */
.animate-pulse { animation: pulse 2s infinite; }
@keyframes pulse { 0% { opacity: 1; } 50% { opacity: 0.4; } 100% { opacity: 1; } }
.rec-indicator { color: #d9534f; font-weight: bold; font-size: 0.75rem; display: flex; align-items: center; gap: 5px; }
.dot { width: 8px; height: 8px; border-radius: 50%; display: inline-block; }
.dot.red { background: #d9534f; animation: pulse 1s infinite; }

/* 스크롤바 */
.hide-scrollbar::-webkit-scrollbar { display: none; }
</style>