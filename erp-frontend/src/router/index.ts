import { createRouter, createWebHistory } from 'vue-router'
import LoginPage from '@/views/LoginPage.vue'
import { useAuthStore } from '@/stores/authStore.ts'
import NotFound from '@/views/NotFound.vue'
import DefaultLayout from '@/layouts/DefaultLayout.vue'
import EmptyLayout from '@/layouts/EmptyLayout.vue'
import ProfilePages from '@/views/ProfilePages.vue'
import { useSession } from '@/composables/useSession'
import { nextTick } from 'vue'
import { activation } from '@/utils/menuActivation'
import { checkVer } from '@/composables/useVersionCheck'

const routes = [
	{
		path: '/',
		name: 'DefaultLayout',
		component: DefaultLayout,
		children: [
            { path: '', name: 'Home', component: () => import('@/views/DefaultPage.vue') },
			{ path: '/profile', name: '프로필수정', component: ProfilePages },

            // HGOA (캠페인/상담관리)
            {
                path: '/HGOA/HGOA100U',
                name: '옴니채널상담원',
                component: () => import('@/views/HGOA/HGOA100U.vue'),
                meta: { topMenuCode: 'CRM', sideMenuCode: 'HGOA100U', title: '옴니채널상담원' }
            },
            {
                path: '/HGOA/HGOA400U',
                name: '상담모니터링',
                component: () => import('@/views/HGOA/HGOA400U.vue'),
                meta: { topMenuCode: 'CRM', sideMenuCode: 'HGOA400U', title: '상담모니터링' }
            },
            {
                path: '/HGOA/HGOA410S',
                name: '개인별상담실적현황',
                component: () => import('@/views/HGOA/HGOA410S.vue'),
                meta: { topMenuCode: 'CRM', sideMenuCode: 'HGOA410S', title: '개인별상담실적현황' }
            },
            {
                path: '/HGOA/HGOA500U',
                name: '맞춤설문동적조회',
                component: () => import('@/views/HGOA/HGOA500U.vue'),
                meta: { topMenuCode: 'CRM', sideMenuCode: 'HGOA500U', title: '맞춤설문동적조회' }
            },
            {
                path: '/HMET/HMET100U',
                name: '회의록관리',
                component: () => import('@/views/HMET/HMET100U.vue'),
                meta: { topMenuCode: 'CRM', sideMenuCode: 'HMET100U', title: '회의록관리' }
            },


		],
	},
    // 💡 고객용 상담실 (로그인 세션 없이 접근 가능)
    {
        path: '/HGOA/HGOA100C',
        name: '고객상담실',
        component: () => import('@/views/HGOA/HGOA100C.vue')
    },
	{
		path: '/auth',
		component: EmptyLayout,
		children: [{ path: 'login', name: 'Login', component: LoginPage }],
	},
    // 📱 모바일 전용 메인 런처 추가
    {
        path: '/mobile',
        name: 'MobileMain',
        component: () => import('@/views/MobileMain.vue'),
        meta: { title: '모바일 메인' }
    },
	{ path: '/manual:fileName', component: () => import('@/layouts/ManualLayout.vue'), props: true },
	{ path: '/:pathMatch(.*)*', component: NotFound },
]

const router = createRouter({ history: createWebHistory(), routes })

const isPublicRoute = (path: string) => {
    return path.startsWith('/auth/login') ||
           path.startsWith('/HGOA/HGOA100C') ||
           path.includes('HGOA100C') ||
           path.startsWith('/manual');
}

// 💡 직접 접속 시에도 튕기지 않도록 패턴 허용 (H로 시작하는 업무 페이지 허용)
router.beforeEach(async (to, from, next) => {
	const authStore = useAuthStore();
    const { checkSession } = useSession()

	// 1. 버전 체크
	const versionOk = await checkVer()
	if (!versionOk) {
        alert('버전이 업데이트 되었습니다.');
        await authStore.logout();
        return next('/auth/login')
    }

	// 🚀 [해결 핵심] 고객 모바일 상담실(/HGOA/HGOA100C) 및 로그인 경로는 로그인 체크 없이 무조건 즉시 진입!
	if (isPublicRoute(to.path) || to.meta?.isPublic) {
		return next();
	}

    // 2. 직원 전용 ERP 페이지 세션 검증
	const active = await checkSession()
	if (active && authStore.cmpycd && authStore.userid) {
        return next()
    }

    // 정보가 하나라도 누락되면(세션 유실) 즉시 추방
    console.warn('🚫 [보안] 세션 정보(회사코드/ID) 유실로 인한 강제 로그아웃');
	authStore.resetState();
    sessionStorage.clear();
    return next('/auth/login')
})

router.afterEach(async (to) => {
	await nextTick()
    // 4. 메뉴 활성화 로직 복구
	const { topMenuCode, sideMenuCode, title } = to.meta
	if (topMenuCode && sideMenuCode && title) {
        await activation(topMenuCode as string, sideMenuCode as string, title as string)
    }
})

export default router
