package chat.common.actor

import com.google.protobuf.MessageLite
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import java.util.concurrent.ConcurrentHashMap

private val logger = KotlinLogging.logger {}

/**
 * 同类 ActorId 的运行时实例组，使用 ConcurrentHashMap + putIfAbsent 保证 Actor 原子创建（移植自 SimpleKtActor）。
 */
class ActorGroup<ActorId : ActorIdBase, ActorState : ActorStateBase<ActorId>>(
    private val registry: ActorRegistry<ActorId, ActorState>,
    private val capacity: Int = Channel.UNLIMITED,
    private val onBufferOverflow: BufferOverflow = BufferOverflow.SUSPEND,
) {
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val actorId2ActorMap = ConcurrentHashMap<ActorId, Actor<ActorId, ActorState>>()

    @Volatile
    private var acceptingSpawn: Boolean = true

    fun <Ask : MessageLite> postProto(
        actorId: ActorId,
        proto: Ask,
        initialState: ActorState? = null,
    ): Unit? {
        // 1. 按消息类型查找已注册的 ActorTask
        val task = registry.getProtoTask<Ask, MessageLite>(proto::class)
        if (task == null) {
            logger.warn { "未找到 Protobuf 消息处理器: actorId=$actorId, proto=${proto::class.simpleName}" }
            return null
        }
        // 2. 校验初始状态仅允许随纯创建型消息传入
        require(initialState == null || (task.spawn && !task.request)) { "初始状态只能随创建 Actor 的消息传入" }
        // 3. 封装执行单元并异步投递至目标 Actor
        val invoke = ActorInvoke(req = proto, task = task)
        if (!dispatch(actorId, invoke, initialState)) {
            return null
        }
        return Unit
    }

    suspend fun <Ask : MessageLite, Answer : MessageLite> callProto(actorId: ActorId, proto: Ask): Answer? {
        // 1. 按消息类型查找已注册的 ActorTask
        val task = registry.getProtoTask<Ask, Answer>(proto::class)
        if (task == null) {
            logger.warn { "未找到 Protobuf 消息处理器: actorId=$actorId, proto=${proto::class.simpleName}" }
            return null
        }
        // 2. 创建带挂起回调的执行单元并投递至目标 Actor
        val invoke = ActorInvoke(req = proto, task = task)
        invoke.callPrepare()
        if (!dispatch(actorId, invoke)) {
            return null
        }
        // 3. 挂起等待执行结果，若目标 Actor 已关闭则返回 null
        return try {
            invoke.callAwait()
        } catch (_: ActorNotFoundException) {
            null
        }
    }

    private fun dispatch(
        actorId: ActorId,
        invoke: ActorInvokeBase<ActorId, ActorState>,
        initialState: ActorState? = null,
    ): Boolean {
        // 1. 优先路由到已存在的 Actor，允许普通请求时直接入队
        val existingActor = actorId2ActorMap[actorId]
        if (existingActor != null) {
            if (!invoke.canRequest()) {
                return false
            }
            if (existingActor.send(invoke)) {
                return true
            }
        }

        // 2. 目标不存在或已关闭时，校验消息与分组是否允许创建新 Actor
        if (!invoke.canSpawn() || !acceptingSpawn) {
            return false
        }

        // 3. 构造候选 Actor 并通过 putIfAbsent 原子抢占注册，胜出者启动主循环
        val candidateActor = Actor(actorId, this, capacity, onBufferOverflow)
        if (initialState != null) {
            candidateActor.state = initialState
        }
        val racedActor = actorId2ActorMap.putIfAbsent(actorId, candidateActor)
        if (racedActor == null) {
            candidateActor.start(invoke)
            return true
        }

        // 4. 并发竞争失败时复用胜出者实例，校验权限后投递消息
        if (!invoke.canRequest()) {
            return false
        }
        return racedActor.send(invoke)
    }

    fun <Ask : MessageLite> broadcastProto(proto: Ask): Int {
        // 1. 查找消息处理器，未注册时直接返回 0
        val task = registry.getProtoTask<Ask, MessageLite>(proto::class)
        if (task == null) {
            return 0
        }
        // 2. 遍历当前活跃 Actor 集合并逐个投递消息，统计成功数
        var count = 0
        for (actor in actorId2ActorMap.values) {
            if (actor.send(ActorInvoke(proto, task))) {
                count++
            }
        }
        return count
    }

    internal fun remove(actorId: ActorId, actor: Actor<ActorId, ActorState>) {
        actorId2ActorMap.remove(actorId, actor)
    }

    fun closeAccepting() {
        acceptingSpawn = false
    }

    suspend fun join() {
        val actorSnapshot = actorId2ActorMap.values.toList()
        for (actor in actorSnapshot) {
            actor.join()
        }
    }
}
