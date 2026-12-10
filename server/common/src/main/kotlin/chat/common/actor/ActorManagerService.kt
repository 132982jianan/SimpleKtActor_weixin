package chat.common.actor

import chat.common.service.IService
import com.google.protobuf.MessageLite
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass

/**
 * 全局 Actor 管理器（移植自 SimpleKtActor ActorManagerService）：
 * 实现 IService 并由 SingletonFactory 统一管理，负责所有 ActorGroup 的注册、postProto、callProto 与优雅停机。
 */
class ActorManagerService : IService {
    private val actorIdClass2ActorGroupMap = ConcurrentHashMap<KClass<out ActorIdBase>, ActorGroup<*, *>>()

    inline fun <reified ActorId : ActorIdBase, ActorState : ActorStateBase<ActorId>> serve(
        capacity: Int = Channel.UNLIMITED,
        onBufferOverflow: BufferOverflow = BufferOverflow.SUSPEND,
        block: ActorRegistryBuilder<ActorId, ActorState>.() -> Unit,
    ): ActorGroup<ActorId, ActorState> {
        val builder = ActorRegistryBuilder<ActorId, ActorState>()
        builder.block()
        val group = ActorGroup(builder.build(), capacity, onBufferOverflow)
        registerGroup(ActorId::class, group)
        return group
    }

    fun <ActorId : ActorIdBase, ActorState : ActorStateBase<ActorId>> registerGroup(
        idType: KClass<ActorId>,
        group: ActorGroup<ActorId, ActorState>,
    ) {
        actorIdClass2ActorGroupMap[idType] = group
    }

    @Suppress("UNCHECKED_CAST")
    private fun <ActorId : ActorIdBase> getGroup(idType: KClass<out ActorId>): ActorGroup<ActorId, ActorStateBase<ActorId>>? {
        return actorIdClass2ActorGroupMap[idType] as? ActorGroup<ActorId, ActorStateBase<ActorId>>
    }

    fun <ActorId : ActorIdBase, Ask : MessageLite> postProto(
        actorId: ActorId,
        proto: Ask,
        initialState: ActorStateBase<ActorId>? = null,
    ): Unit? {
        val group = getGroup(actorId::class) ?: return null
        return group.postProto(actorId, proto, initialState)
    }

    suspend fun <ActorId : ActorIdBase, Ask : MessageLite, Answer : MessageLite> callProto(
        actorId: ActorId,
        proto: Ask,
    ): Answer? {
        val group = getGroup(actorId::class) ?: return null
        return group.callProto(actorId, proto)
    }

    fun <ActorId : ActorIdBase, Ask : MessageLite> broadcastProto(
        idType: KClass<ActorId>,
        proto: Ask,
    ): Int {
        val group = getGroup(idType) ?: return 0
        return group.broadcastProto(proto)
    }

    inline fun <reified ActorId : ActorIdBase, Ask : MessageLite> broadcastProto(
        proto: Ask,
    ): Int = broadcastProto(ActorId::class, proto)

    suspend fun <ActorId : ActorIdBase, Ask : MessageLite> finalizeProto(
        idType: KClass<ActorId>,
        proto: Ask,
    ) {
        val group = getGroup(idType) ?: return
        group.closeAccepting()
        group.broadcastProto(proto)
        group.join()
    }
}
