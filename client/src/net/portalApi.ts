export interface IGameAddressResponse {
  ip?: string
  port?: number
  nodeId?: number
  processName?: string
  wsUrl?: string
}

export interface IGameNodeItem {
  nodeId: number
  processName: string
  ip: string
  port: number
  wsUrl: string
}

export interface IGameListResponse {
  ready: boolean
  chatCount: number
  games: IGameNodeItem[]
}

export interface IHealthResponse {
  status: string
  gameCount: number
  centerCount: number
  chatCount: number
  portalCount: number
}

function buildUrl(path: string, portalBaseUrl = ''): string {
  const base = portalBaseUrl.trim().replace(/\/+$/, '')
  return base ? `${base}${path}` : path
}

/**
 * 请求单点 Portal 分配一个健康的 Game 节点 WebSocket 地址（GET /game）。
 */
export async function fetchAllocatedGame(portalBaseUrl = ''): Promise<{ wsUrl: string; processName: string }> {
  const response = await fetch(buildUrl('/game', portalBaseUrl), { method: 'GET' })
  if (!response.ok) {
    throw new Error(`请求 Portal 失败: HTTP ${response.status}`)
  }
  const data = (await response.json()) as IGameAddressResponse
  if (!data.ip || !data.port) {
    throw new Error('集群尚未就绪（Portal 未发现可用 Game/Chat 节点，请确认 Docker 集群已全部启动）')
  }
  const host = data.ip.includes(':') && !data.ip.startsWith('[') ? `[${data.ip}]` : data.ip
  const wsUrl = data.wsUrl || `ws://${host}:${data.port}/ws`
  return {
    wsUrl,
    processName: data.processName || `game${data.nodeId ?? ''}`,
  }
}

/**
 * 查询 Portal 发现的全部健康 Game 节点列表（GET /games）。
 */
export async function fetchGameList(portalBaseUrl = ''): Promise<IGameListResponse> {
  const response = await fetch(buildUrl('/games', portalBaseUrl), { method: 'GET' })
  if (!response.ok) {
    throw new Error(`查询 Game 节点列表失败: HTTP ${response.status}`)
  }
  return (await response.json()) as IGameListResponse
}

/**
 * 查询 Portal 集群健康概览（GET /health）。
 */
export async function fetchPortalHealth(portalBaseUrl = ''): Promise<IHealthResponse> {
  const response = await fetch(buildUrl('/health', portalBaseUrl), { method: 'GET' })
  if (!response.ok) {
    throw new Error(`查询 Portal 健康状态失败: HTTP ${response.status}`)
  }
  return (await response.json()) as IHealthResponse
}
