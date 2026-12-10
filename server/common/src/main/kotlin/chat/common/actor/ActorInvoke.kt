package chat.common.actor

import com.google.protobuf.MessageLite
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CompletableDeferred

private val logger = KotlinLogging.logger {}

/**
 * 具体的 Actor 消息执行单元，支持 fire-and-forget（postProto）与挂起等待结果（callProto）。
 */
class ActorInvoke<
    ActorId : ActorIdBase,
    ActorState : ActorStateBase<ActorId>,
    Answer : MessageLite,
    Ask : MessageLite,
>(
    val req: Ask,
    val task: ActorTask<ActorId, ActorState, Answer, Ask>,
) : ActorInvokeBase<ActorId, ActorState> {

    private var answerDeferred: CompletableDeferred<Answer>? = null

    fun callPrepare() {
        answerDeferred = CompletableDeferred()
    }

    suspend fun callAwait(): Answer {
        val pendingDeferred = answerDeferred
        if (pendingDeferred == null) {
            throw IllegalStateException("callPrepare() must be called before callAwait()")
        }
        return pendingDeferred.await()
    }

    override suspend fun callProcess(actor: Actor<ActorId, ActorState>, spawning: Boolean) {
        try {
            val answer = task.func(actor, req, spawning)
            answerDeferred?.complete(answer)
        } catch (ex: Throwable) {
            logger.error(ex) { "Actor[${actor.actorId}] 处理消息 ${req.javaClass.simpleName} 异常" }
            answerDeferred?.completeExceptionally(ex)
        }
    }

    override fun returnException(cause: Throwable) {
        answerDeferred?.completeExceptionally(cause)
    }

    override fun canSpawn(): Boolean {
        return task.spawn
    }

    override fun canRequest(): Boolean {
        return task.request
    }
}
