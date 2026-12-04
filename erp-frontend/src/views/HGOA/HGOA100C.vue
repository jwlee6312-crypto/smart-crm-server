<!--
	=============================================================
	프로그램명	  : 캠페인 상담 워크스페이스 (고객용 모바일)
    프로그램 ID	: HGOA100C
	작성일자	    : 25.03.05
	작성자	      : AI Assistant
	=============================================================
-->

<template>
	<div class="mobile-lobby-wrapper d-flex align-items-center justify-content-center min-vh-100 p-2 p-md-3 bg-light">
		<div class="phone-frame shadow-2xl border border-dark rounded-5 overflow-hidden d-flex flex-column bg-black position-relative mx-auto">
			<div class="phone-notch"></div>
			<div class="phone-status-bar d-flex justify-content-between align-items-center px-4 pt-3 pb-1 bg-white flex-shrink-0">
				<div class="small fw-bold text-dark">{{ currentTime }}</div>
				<div class="d-flex gap-1 small text-dark"><i class="bi bi-reception-4"></i><i class="bi bi-wifi"></i><i class="bi bi-battery-full"></i></div>
			</div>

			<div class="phone-app-content d-flex flex-column bg-white flex-grow-1 overflow-hidden">
				<header class="app-header p-3 text-white d-flex align-items-center flex-shrink-0">
					<div class="avatar-circle bg-white text-primary rounded-circle me-3 d-flex align-items-center justify-content-center shadow-sm" style="width: 40px; height: 40px;">
						<i class="bi bi-headset fs-4"></i>
					</div>
					<div class="flex-grow-1 text-start">
						<h6 class="fw-bold mb-0">상담센터</h6>
						<div class="d-flex align-items-center"><span class="online-dot me-1"></span><span style="font-size: 0.65rem; opacity: 0.9;">실시간 상담원 연결 중</span></div>
					</div>
				</header>

				<main class="chat-timeline flex-grow-1 p-3 overflow-auto bg-light d-flex flex-column" ref="scrollRef">
					<div v-for="(msg, idx) in chatHistory" :key="idx" class="message-wrapper d-flex mb-3 animate-fade-in" :class="msg.isSystem ? 'justify-content-center' : (msg.isMe ? 'justify-content-end' : 'justify-content-start')">
						<div v-if="msg.isSystem" class="alert alert-info py-1 px-3 extra-small mb-1 text-center rounded-3 shadow-sm border-info-subtle opacity-75" style="font-size: 0.7rem;">
							{{ msg.text }}
						</div>
						<div v-else class="message-group" :class="msg.isMe ? 'text-end' : 'text-start'">
							<div class="message-bubble p-2 px-3 shadow-sm" :class="msg.isMe ? 'bg-primary text-white user-msg' : 'bg-white text-dark agent-msg'">{{ msg.text }}</div>
							<div class="message-time mt-1 text-muted" style="font-size: 0.6rem;">{{ msg.time }}</div>
						</div>
					</div>
				</main>

				<footer class="app-input-area p-3 border-top bg-white flex-shrink-0">
					<div class="input-pill-container d-flex align-items-center bg-light rounded-pill px-2 py-1 border border-secondary border-opacity-25">
						<input type="text" v-model="messageInput" class="form-control border-0 bg-transparent shadow-none px-2 small" placeholder="메시지 입력..." @keyup.enter="handleSend">
						<button class="btn btn-primary rounded-circle d-flex align-items-center justify-content-center shadow-sm" style="width: 34px; height: 34px;" @click="handleSend" :disabled="isSending">
							<i v-if="!isSending" class="bi bi-arrow-up fs-5"></i>
							<span v-else class="spinner-border spinner-border-sm text-white"></span>
						</button>
					</div>
				</footer>
			</div>
		</div>
	</div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/utils/axios'

const route = useRoute(); const scrollRef = ref<HTMLElement | null>(null)
const customerName = ref((route.query.name as string || '고객').trim())
const customerEmail = ref((route.query.email as string || '').trim().toLowerCase())
const messageInput = ref(''); const isSending = ref(false); const chatHistory = ref<any[]>([])
let pollInterval: any = null; const currentTime = ref(new Date().toLocaleTimeString([], {hour: '2-digit', minute:'2-digit', hour12: false}))

const fetchMessages = async () => {
    if (!customerEmail.value) return;
    try {
        const res = await api.get('/common/chat/messages', { params: { email: customerEmail.value } });
        const list = Array.isArray(res.data) ? res.data : (res.data?.data || []);
        const newHistory = list.map((m: any) => {
            const t = String(m.message_type).toLowerCase();
            const isMe = t === '0' || t.includes('incoming');
            const txt = m.content || '';
            const isSys = m.is_system || txt.includes('[고객 입장]') || txt.includes('[고객 퇴장]') || txt.includes('[시스템]');
            const timeStr = m.created_at
                ? (typeof m.created_at === 'number' ? new Date(m.created_at).toLocaleTimeString([], {hour:'2-digit', minute:'2-digit', hour12: false}) : new Date(m.created_at).toLocaleTimeString([], {hour:'2-digit', minute:'2-digit', hour12: false}))
                : new Date().toLocaleTimeString([], {hour:'2-digit', minute:'2-digit', hour12: false});
            return {
                text: txt,
                isMe: isMe,
                isSystem: isSys,
                time: timeStr
            };
        });
        // 🚀 기존 화면 메시지를 절대 덮어쓰지 않고, 새로운 메시지만 병합 추가합니다.
        const combined = [...chatHistory.value];
        for (const msg of newHistory) {
            if (!combined.some(c => c.text === msg.text)) {
                combined.push(msg);
            }
        }
        chatHistory.value = combined;
        nextTick(scrollToBottom);
    } catch (e) {}
}

const handleSend = async () => {
    const content = messageInput.value.trim();
    if (!content || isSending.value || !customerEmail.value) return;
    const optimisticMsg = { text: content, isMe: true, isOptimistic: true, time: new Date().toLocaleTimeString([], {hour: '2-digit', minute:'2-digit', hour12: false}) };
    chatHistory.value.push(optimisticMsg); messageInput.value = ''; nextTick(scrollToBottom);
    isSending.value = true;
    try {
        // 🚀 [100% 웹소켓 실시간 전송] 버튼/엔터 클릭 시 즉시 실시간 소켓으로 상담원에게 패킷 송신
        if (customerSocket && customerSocket.readyState === WebSocket.OPEN) {
            customerSocket.send(JSON.stringify({
                type: 'CHAT_MESSAGE',
                email: customerEmail.value,
                name: customerName.value,
                content: content,
                message_type: '0'
            }));
        }

        await api.post('/common/chat/inquiry', { email: customerEmail.value, name: customerName.value, content: content });
        await fetchMessages();
    } catch (e) {} finally { isSending.value = false; }
}

const scrollToBottom = () => { if (scrollRef.value) scrollRef.value.scrollTop = scrollRef.value.scrollHeight; }

let customerSocket: WebSocket | null = null;
let customerPingInterval: any = null;

const notifyCustomerJoin = async () => {
    if (!customerEmail.value) return;
    try {
        await api.post('/common/chat/inquiry', {
            email: customerEmail.value,
            name: customerName.value,
            content: `👋 [고객 입장] 고객(${customerName.value})님이 실시간 상담실에 접속하셨습니다.`
        });
    } catch (e) {}
}

const initCustomerSocket = () => {
    if (!customerEmail.value) return;
    try {
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        const host = window.location.host;
        const wsUrl = `${protocol}//${host}/api/ws/cti?exten=cust_${encodeURIComponent(customerEmail.value)}`;

        customerSocket = new WebSocket(wsUrl);

        customerSocket.onopen = async () => {
            console.log('✅ [고객 모바일] 웹소켓 실시간 상호 통신 연결 확정 완료!');
            if (customerSocket && customerSocket.readyState === WebSocket.OPEN) {
                customerSocket.send(JSON.stringify({
                    type: 'CUSTOMER_JOIN',
                    email: customerEmail.value,
                    name: customerName.value,
                    content: `👋 [고객 소켓연결 성공] 고객(${customerName.value})님이 실시간 웹소켓 통신 연결에 성공했습니다.`
                }));
            }

            // 🚀 [25초 핑퐁 하트비트] 상담 자료 검색 및 무응답 타임아웃 완벽 방어
            if (customerPingInterval) clearInterval(customerPingInterval);
            customerPingInterval = setInterval(() => {
                if (customerSocket && customerSocket.readyState === WebSocket.OPEN) {
                    customerSocket.send(JSON.stringify({ type: 'PING' }));
                }
            }, 25000);

            await notifyCustomerJoin();
            await fetchMessages();
        };

        customerSocket.onmessage = (event) => {
            try {
                const data = JSON.parse(event.data);
                console.log('📡 [고객 모바일 WS 수신]:', data);

                if (data.type === 'CHAT_MESSAGE') {
                    const incomingEmail = (data.email || '').trim().toLowerCase();
                    const currentEmail = (customerEmail.value || '').trim().toLowerCase();

                    if (incomingEmail && incomingEmail === currentEmail && data.content) {
                        if (data.message_type === '1' || data.message_type === 1) {
                            if (!chatHistory.value.some(c => c.text === data.content)) {
                                chatHistory.value.push({
                                    text: data.content,
                                    isMe: false,
                                    isSystem: false,
                                    time: new Date().toLocaleTimeString([], {hour: '2-digit', minute:'2-digit', hour12: false})
                                });
                                nextTick(scrollToBottom);
                            }
                        }
                    }
                }
                fetchMessages();
            } catch (e) {
                fetchMessages();
            }
        };

        customerSocket.onclose = () => {
            console.log('⚠️ [고객 모바일] 웹소켓 해제 -> 2초 후 즉시 자동 재연결');
            if (customerPingInterval) clearInterval(customerPingInterval);
            setTimeout(() => {
                if (!customerSocket || customerSocket.readyState === WebSocket.CLOSED) {
                    initCustomerSocket();
                }
            }, 2000);
        };

        customerSocket.onerror = (err) => {
            console.error('❌ [고객 모바일] 웹소켓 연결 에러:', err);
        };
    } catch (e) {
        console.error('❌ [고객 모바일] 웹소켓 생성 실패:', e);
    }
}

const notifyCustomerLeave = () => {
    if (!customerEmail.value) return;
    try {
        if (customerSocket) {
            if (customerSocket.readyState === WebSocket.OPEN) {
                customerSocket.send(JSON.stringify({
                    type: 'CUSTOMER_LEAVE',
                    email: customerEmail.value,
                    name: customerName.value,
                    content: `🚪 [고객 퇴장] 고객(${customerName.value})님이 퇴장하셨습니다.`
                }));
            }
            customerSocket.close();
            customerSocket = null;
        }
        const payload = JSON.stringify({
            email: customerEmail.value,
            name: customerName.value,
            content: `🚪 [고객 퇴장] 고객(${customerName.value})님이 실시간 상담실에서 퇴장하셨습니다.`
        });
        if (navigator.sendBeacon) {
            const blob = new Blob([payload], { type: 'application/json' });
            navigator.sendBeacon('/api/common/chat/inquiry', blob);
        } else {
            api.post('/common/chat/inquiry', JSON.parse(payload));
        }
    } catch (e) {}
}

const handleBeforeUnload = () => {
    notifyCustomerLeave();
}

const getQueryParam = (paramName: string): string => {
    const fromRoute = route.query[paramName] as string;
    if (fromRoute && fromRoute.trim()) {
        return fromRoute.trim();
    }
    try {
        const urlParams = new URLSearchParams(window.location.search);
        const val = urlParams.get(paramName);
        if (val && val.trim()) {
            return decodeURIComponent(val.trim());
        }
    } catch (e) {}
    return '';
}

onMounted(async () => {
    const email = getQueryParam('email').toLowerCase();
    const name = getQueryParam('name') || '고객';

    if (email) {
        customerEmail.value = email;
        customerName.value = name;

        window.addEventListener('beforeunload', handleBeforeUnload);
        await notifyCustomerJoin();
        initCustomerSocket();
        await fetchMessages();
        pollInterval = setInterval(fetchMessages, 3000);
    } else {
        console.warn('⚠️ [고객 모바일] URL 파라미터에서 이메일 주소를 추출할 수 없습니다.');
    }
});

onUnmounted(() => {
    window.removeEventListener('beforeunload', handleBeforeUnload);
    notifyCustomerLeave();
    if (pollInterval) clearInterval(pollInterval);
});
</script>

<style scoped>
.mobile-lobby-wrapper { font-family: -apple-system, sans-serif; overflow: hidden; }
.phone-frame { width: 100%; max-width: 380px; height: 85vh; max-height: 750px; border: 10px solid #2c2c2c !important; border-radius: 3rem !important; }
.phone-notch { position: absolute; top: 0; left: 50%; transform: translateX(-50%); width: 150px; height: 25px; background: #2c2c2c; border-bottom-left-radius: 15px; border-bottom-right-radius: 15px; z-index: 10; }
.app-header { background: linear-gradient(135deg, #0d6efd 0%, #0046b5 100%); }
.online-dot { width: 8px; height: 8px; background-color: #00ff88; border-radius: 50%; display: inline-block; }
.message-bubble { max-width: 85%; font-size: 0.85rem; border-radius: 1rem; word-break: break-all; }
.user-msg { border-bottom-right-radius: 2px; }
.agent-msg { border-bottom-left-radius: 2px; border: 1px solid #dee2e6; }
.chat-timeline { scrollbar-width: none; }
.chat-timeline::-webkit-scrollbar { display: none; }
.animate-fade-in { animation: fadeIn 0.2s ease-in-out; }
@keyframes fadeIn { from { opacity: 0; transform: translateY(5px); } to { opacity: 1; transform: translateY(0); } }
</style>
