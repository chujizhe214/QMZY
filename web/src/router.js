import { createRouter, createWebHashHistory } from 'vue-router'
import { routeAllowed, state } from './store'

import OverviewView from './views/OverviewView.vue'
import MonitoringView from './views/MonitoringView.vue'
import InsightsView from './views/InsightsView.vue'
import WritingView from './views/WritingView.vue'
import DistributionView from './views/DistributionView.vue'
import AttributionView from './views/AttributionView.vue'
import AgentView from './views/AgentView.vue'
import CommerceView from './views/CommerceView.vue'
import DiagnosisView from './views/DiagnosisView.vue'
import WorkspacesView from './views/WorkspacesView.vue'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', redirect: '/overview' },
    { path: '/overview', name: 'overview', component: OverviewView },
    { path: '/monitoring', name: 'monitoring', component: MonitoringView },
    { path: '/insights', name: 'insights', component: InsightsView },
    { path: '/writing', name: 'writing', component: WritingView },
    { path: '/distribution', name: 'distribution', component: DistributionView },
    { path: '/attribution', name: 'attribution', component: AttributionView },
    { path: '/agent', name: 'agent', component: AgentView },
    { path: '/commerce', name: 'commerce', component: CommerceView },
    { path: '/diagnosis', name: 'diagnosis', component: DiagnosisView },
    { path: '/workspaces', name: 'workspaces', component: WorkspacesView },
    { path: '/:pathMatch(.*)*', redirect: '/overview' }
  ]
})

router.beforeEach(to => {
  if (state.ready && !routeAllowed(to.name)) return { name: 'overview' }
  return true
})

export default router
