package chat.common.modules.id

import chat.common.constant.ChatConstants
import chat.common.db.DbGlobal
import chat.common.modules.config.module.GlobalConfigModule
import chat.common.mongo.Db
import chat.common.service.IService

/*
 功能：全局唯一 ID 发号服务（对齐 SimpleKtActor IdService），统一通过 DbGlobal 强类型 SeqType 原子递增分配各类业务 ID。
 */
object IdService : IService {

    /*
     功能：原子递增玩家序列号并叠加起始偏移基数，返回新玩家 ID。
     */
    suspend fun newPlayerId(): Long {
        val seq = Db.dbGlobal.inc(DbGlobal.ID, DbGlobal::seq, DbGlobal.SeqType.Player, 1L)
        return ChatConstants.PLAYER_ID_BASE + seq
    }

    /*
     功能：原子递增群聊房间序列号并跳过常驻大厅 ID，返回新群聊 roomId。
     */
    suspend fun newRoomId(): Long {
        val seq = Db.dbGlobal.inc(DbGlobal.ID, DbGlobal::seq, DbGlobal.SeqType.Room, 1L)
        return GlobalConfigModule.global.lobbyRoomId + seq
    }

    /*
     功能：原子递增聊天消息序列号，返回全局唯一 messageId（供群聊、私聊与系统消息使用）。
     */
    suspend fun newMessageId(): Long {
        return Db.dbGlobal.inc(DbGlobal.ID, DbGlobal::seq, DbGlobal.SeqType.Message, 1L)
    }

    /*
     功能：原子递增朋友圈动态序列号，返回全局唯一 postId。
     */
    suspend fun newMomentId(): Long {
        return Db.dbGlobal.inc(DbGlobal.ID, DbGlobal::seq, DbGlobal.SeqType.Moment, 1L)
    }
}
