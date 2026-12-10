package chat.common.actor

import chat.rpc.proto.ActorShutdownAnswer
import com.google.protobuf.MessageLite
import kotlin.reflect.KClass

/**
 * Actor 注册 DSL 构建器（移植自 SimpleKtActor，强制 XxxAsk / XxxAnswer 约定）。
 */
class ActorRegistryBuilder<ActorId : ActorIdBase, ActorState : ActorStateBase<ActorId>> {
    private val protoClass2ActorTaskMap = mutableMapOf<KClass<out MessageLite>, ActorTask<ActorId, ActorState, *, *>>()

    inline fun <reified Ask : MessageLite, reified Answer : MessageLite> protoSpawn(
        noinline func: suspend Ask.(Actor<ActorId, ActorState>) -> Answer,
    ) {
        registerProto(
            Ask::class,
            Answer::class,
            ActorTask<ActorId, ActorState, Answer, Ask>(
                spawn = true,
                request = false,
            ) { actor, req, _ ->
                req.func(actor)
            },
        )
    }

    inline fun <reified Ask : MessageLite, reified Answer : MessageLite> protoRequest(
        noinline func: suspend Ask.(Actor<ActorId, ActorState>) -> Answer,
    ) {
        registerProto(
            Ask::class,
            Answer::class,
            ActorTask<ActorId, ActorState, Answer, Ask>(
                spawn = false,
                request = true,
            ) { actor, req, _ ->
                req.func(actor)
            },
        )
    }

    inline fun <reified Ask : MessageLite, reified Answer : MessageLite> protoRequestSpawn(
        noinline func: suspend Ask.(Actor<ActorId, ActorState>, Boolean) -> Answer,
    ) {
        registerProto(
            Ask::class,
            Answer::class,
            ActorTask<ActorId, ActorState, Answer, Ask>(
                spawn = true,
                request = true,
            ) { actor, req, spawning ->
                req.func(actor, spawning)
            },
        )
    }

    @PublishedApi
    internal fun <Ask : MessageLite, Answer : MessageLite> registerProto(
        askType: KClass<Ask>,
        answerType: KClass<Answer>,
        task: ActorTask<ActorId, ActorState, Answer, Ask>,
    ) {
        // 1. 校验入站消息属于内部 RPC 包且以 Ask 结尾
        val rpcPackage = ActorShutdownAnswer::class.java.packageName
        val askName = askType.java.simpleName
        val answerName = answerType.java.simpleName
        require(askType.java.packageName == rpcPackage && askName.endsWith("Ask")) {
            "Actor 入站消息必须使用内部 XxxAsk，实际为 ${askType.java.name}"
        }
        // 2. 校验出站回包与入站消息按 XxxAsk/XxxAnswer 严格配对
        val expectedAnswerName = askName.removeSuffix("Ask") + "Answer"
        require(answerType.java.packageName == rpcPackage && answerName == expectedAnswerName) {
            "Actor 回包必须与入站消息严格配对，期望 $expectedAnswerName，实际为 ${answerType.java.name}"
        }
        // 3. 登记消息类型与处理器任务的映射关系
        protoClass2ActorTaskMap[askType] = task
    }

    fun build(): ActorRegistry<ActorId, ActorState> {
        return ActorRegistry(protoClass2ActorTaskMap.toMap())
    }
}
