package chat.common.actor

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.launch

private val logger = KotlinLogging.logger {}

/**
 * 组合式 Actor 容器（移植自 SimpleKtActor Actor）：
 * 同一 ActorId 绑定独立单并发协程与 Channel 邮箱，保证状态访问完全串行无锁。
 */
class Actor<ActorId : ActorIdBase, ActorState : ActorStateBase<ActorId>>(
    val actorId: ActorId,
    private val actorGroup: ActorGroup<ActorId, ActorState>,
    capacity: Int = Channel.UNLIMITED,
    onBufferOverflow: BufferOverflow = BufferOverflow.SUSPEND,
) {
    lateinit var state: ActorState

    private val mailboxChannel = Channel<ActorInvokeBase<ActorId, ActorState>>(capacity, onBufferOverflow)
    private lateinit var actorLoopJob: Job

    @Volatile
    private var closed: Boolean = false

    private val closeHookList = mutableListOf<suspend () -> Unit>()

    fun hasState(): Boolean {
        return ::state.isInitialized
    }

    fun isClosed(): Boolean {
        return closed
    }

    fun onClose(hook: suspend () -> Unit) {
        closeHookList.add(hook)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    internal fun start(firstInvoke: ActorInvokeBase<ActorId, ActorState>) {
        val serialDispatcher = Dispatchers.Default.limitedParallelism(1)
        actorLoopJob = actorGroup.scope.launch(
            serialDispatcher + CoroutineName("actor-$actorId"),
        ) {
            mainLoop(firstInvoke)
        }
    }

    private suspend fun mainLoop(firstInvoke: ActorInvokeBase<ActorId, ActorState>) {
        try {
            // 1. 执行触发当前 Actor 创建的首条消息
            firstInvoke.callProcess(this, true)
            // 2. 持续从邮箱拉取并串行处理后续消息，直至 Actor 关闭或邮箱关闭
            while (!closed) {
                val invoke = try {
                    mailboxChannel.receive()
                } catch (_: ClosedReceiveChannelException) {
                    break
                }
                if (closed) {
                    invoke.returnException(ActorNotFoundException(actorId))
                    break
                }
                invoke.callProcess(this, false)
            }
        } catch (ex: Throwable) {
            logger.error(ex) { "Actor[$actorId] 主循环异常退出" }
        } finally {
            // 3. 标记关闭、封闭邮箱并快速失败所有残留未处理请求
            closed = true
            mailboxChannel.close()
            drainRemaining()
            // 4. 从所属 ActorGroup 注销自身并依次执行关闭钩子
            actorGroup.remove(actorId, this)
            for (hook in closeHookList) {
                try {
                    hook()
                } catch (ex: Throwable) {
                    logger.error(ex) { "Actor[$actorId] 执行关闭钩子异常" }
                }
            }
        }
    }

    private fun drainRemaining() {
        while (true) {
            val pendingInvoke = mailboxChannel.tryReceive().getOrNull()
            if (pendingInvoke == null) {
                break
            }
            pendingInvoke.returnException(ActorNotFoundException(actorId))
        }
    }

    internal fun send(invoke: ActorInvokeBase<ActorId, ActorState>): Boolean {
        if (closed) {
            return false
        }
        return mailboxChannel.trySend(invoke).isSuccess
    }

    fun close() {
        if (!closed) {
            closed = true
            mailboxChannel.close()
        }
    }

    suspend fun join() {
        if (::actorLoopJob.isInitialized) {
            actorLoopJob.join()
        }
    }
}
