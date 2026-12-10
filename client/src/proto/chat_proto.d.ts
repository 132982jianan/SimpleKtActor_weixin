import * as $protobuf from "protobufjs";
import Long = require("long");
/** Namespace proto. */
export namespace proto {

    /** Properties of a ChatSendReq. */
    interface IChatSendReq {

        /** ChatSendReq channel */
        channel?: (proto.ChatChannel|null);

        /** ChatSendReq roomId */
        roomId?: (number|Long|null);

        /** ChatSendReq targetPlayerId */
        targetPlayerId?: (number|Long|null);

        /** ChatSendReq targetUsername */
        targetUsername?: (string|null);

        /** ChatSendReq content */
        content?: (string|null);
    }

    /** Represents a ChatSendReq. */
    class ChatSendReq implements IChatSendReq {

        /**
         * Constructs a new ChatSendReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatSendReq);

        /** ChatSendReq channel. */
        public channel: proto.ChatChannel;

        /** ChatSendReq roomId. */
        public roomId: (number|Long);

        /** ChatSendReq targetPlayerId. */
        public targetPlayerId: (number|Long);

        /** ChatSendReq targetUsername. */
        public targetUsername: string;

        /** ChatSendReq content. */
        public content: string;

        /**
         * Creates a new ChatSendReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatSendReq instance
         */
        public static create(properties?: proto.IChatSendReq): proto.ChatSendReq;

        /**
         * Encodes the specified ChatSendReq message. Does not implicitly {@link proto.ChatSendReq.verify|verify} messages.
         * @param message ChatSendReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatSendReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatSendReq message, length delimited. Does not implicitly {@link proto.ChatSendReq.verify|verify} messages.
         * @param message ChatSendReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatSendReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatSendReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatSendReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatSendReq;

        /**
         * Decodes a ChatSendReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatSendReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatSendReq;

        /**
         * Verifies a ChatSendReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatSendReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatSendReq
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatSendReq;

        /**
         * Creates a plain object from a ChatSendReq message. Also converts values to other types if specified.
         * @param message ChatSendReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatSendReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatSendReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatSendReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ChatSendResp. */
    interface IChatSendResp {

        /** ChatSendResp code */
        code?: (proto.ErrorCode|null);

        /** ChatSendResp message */
        message?: (string|null);

        /** ChatSendResp chatMessage */
        chatMessage?: (proto.IChatMessage|null);
    }

    /** Represents a ChatSendResp. */
    class ChatSendResp implements IChatSendResp {

        /**
         * Constructs a new ChatSendResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatSendResp);

        /** ChatSendResp code. */
        public code: proto.ErrorCode;

        /** ChatSendResp message. */
        public message: string;

        /** ChatSendResp chatMessage. */
        public chatMessage?: (proto.IChatMessage|null);

        /**
         * Creates a new ChatSendResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatSendResp instance
         */
        public static create(properties?: proto.IChatSendResp): proto.ChatSendResp;

        /**
         * Encodes the specified ChatSendResp message. Does not implicitly {@link proto.ChatSendResp.verify|verify} messages.
         * @param message ChatSendResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatSendResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatSendResp message, length delimited. Does not implicitly {@link proto.ChatSendResp.verify|verify} messages.
         * @param message ChatSendResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatSendResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatSendResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatSendResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatSendResp;

        /**
         * Decodes a ChatSendResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatSendResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatSendResp;

        /**
         * Verifies a ChatSendResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatSendResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatSendResp
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatSendResp;

        /**
         * Creates a plain object from a ChatSendResp message. Also converts values to other types if specified.
         * @param message ChatSendResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatSendResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatSendResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatSendResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ChatHistoryReq. */
    interface IChatHistoryReq {

        /** ChatHistoryReq channel */
        channel?: (proto.ChatChannel|null);

        /** ChatHistoryReq roomId */
        roomId?: (number|Long|null);

        /** ChatHistoryReq targetPlayerId */
        targetPlayerId?: (number|Long|null);

        /** ChatHistoryReq targetUsername */
        targetUsername?: (string|null);

        /** ChatHistoryReq limit */
        limit?: (number|null);
    }

    /** Represents a ChatHistoryReq. */
    class ChatHistoryReq implements IChatHistoryReq {

        /**
         * Constructs a new ChatHistoryReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatHistoryReq);

        /** ChatHistoryReq channel. */
        public channel: proto.ChatChannel;

        /** ChatHistoryReq roomId. */
        public roomId: (number|Long);

        /** ChatHistoryReq targetPlayerId. */
        public targetPlayerId: (number|Long);

        /** ChatHistoryReq targetUsername. */
        public targetUsername: string;

        /** ChatHistoryReq limit. */
        public limit: number;

        /**
         * Creates a new ChatHistoryReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatHistoryReq instance
         */
        public static create(properties?: proto.IChatHistoryReq): proto.ChatHistoryReq;

        /**
         * Encodes the specified ChatHistoryReq message. Does not implicitly {@link proto.ChatHistoryReq.verify|verify} messages.
         * @param message ChatHistoryReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatHistoryReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatHistoryReq message, length delimited. Does not implicitly {@link proto.ChatHistoryReq.verify|verify} messages.
         * @param message ChatHistoryReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatHistoryReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatHistoryReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatHistoryReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatHistoryReq;

        /**
         * Decodes a ChatHistoryReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatHistoryReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatHistoryReq;

        /**
         * Verifies a ChatHistoryReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatHistoryReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatHistoryReq
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatHistoryReq;

        /**
         * Creates a plain object from a ChatHistoryReq message. Also converts values to other types if specified.
         * @param message ChatHistoryReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatHistoryReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatHistoryReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatHistoryReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ChatHistoryResp. */
    interface IChatHistoryResp {

        /** ChatHistoryResp code */
        code?: (proto.ErrorCode|null);

        /** ChatHistoryResp message */
        message?: (string|null);

        /** ChatHistoryResp channel */
        channel?: (proto.ChatChannel|null);

        /** ChatHistoryResp roomId */
        roomId?: (number|Long|null);

        /** ChatHistoryResp targetUsername */
        targetUsername?: (string|null);

        /** ChatHistoryResp messages */
        messages?: (proto.IChatMessage[]|null);

        /** ChatHistoryResp targetPlayerId */
        targetPlayerId?: (number|Long|null);
    }

    /** Represents a ChatHistoryResp. */
    class ChatHistoryResp implements IChatHistoryResp {

        /**
         * Constructs a new ChatHistoryResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatHistoryResp);

        /** ChatHistoryResp code. */
        public code: proto.ErrorCode;

        /** ChatHistoryResp message. */
        public message: string;

        /** ChatHistoryResp channel. */
        public channel: proto.ChatChannel;

        /** ChatHistoryResp roomId. */
        public roomId: (number|Long);

        /** ChatHistoryResp targetUsername. */
        public targetUsername: string;

        /** ChatHistoryResp messages. */
        public messages: proto.IChatMessage[];

        /** ChatHistoryResp targetPlayerId. */
        public targetPlayerId: (number|Long);

        /**
         * Creates a new ChatHistoryResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatHistoryResp instance
         */
        public static create(properties?: proto.IChatHistoryResp): proto.ChatHistoryResp;

        /**
         * Encodes the specified ChatHistoryResp message. Does not implicitly {@link proto.ChatHistoryResp.verify|verify} messages.
         * @param message ChatHistoryResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatHistoryResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatHistoryResp message, length delimited. Does not implicitly {@link proto.ChatHistoryResp.verify|verify} messages.
         * @param message ChatHistoryResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatHistoryResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatHistoryResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatHistoryResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatHistoryResp;

        /**
         * Decodes a ChatHistoryResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatHistoryResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatHistoryResp;

        /**
         * Verifies a ChatHistoryResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatHistoryResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatHistoryResp
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatHistoryResp;

        /**
         * Creates a plain object from a ChatHistoryResp message. Also converts values to other types if specified.
         * @param message ChatHistoryResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatHistoryResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatHistoryResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatHistoryResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ChatMessagePush. */
    interface IChatMessagePush {

        /** ChatMessagePush chatMessage */
        chatMessage?: (proto.IChatMessage|null);
    }

    /** Represents a ChatMessagePush. */
    class ChatMessagePush implements IChatMessagePush {

        /**
         * Constructs a new ChatMessagePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatMessagePush);

        /** ChatMessagePush chatMessage. */
        public chatMessage?: (proto.IChatMessage|null);

        /**
         * Creates a new ChatMessagePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatMessagePush instance
         */
        public static create(properties?: proto.IChatMessagePush): proto.ChatMessagePush;

        /**
         * Encodes the specified ChatMessagePush message. Does not implicitly {@link proto.ChatMessagePush.verify|verify} messages.
         * @param message ChatMessagePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatMessagePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatMessagePush message, length delimited. Does not implicitly {@link proto.ChatMessagePush.verify|verify} messages.
         * @param message ChatMessagePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatMessagePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatMessagePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatMessagePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatMessagePush;

        /**
         * Decodes a ChatMessagePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatMessagePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatMessagePush;

        /**
         * Verifies a ChatMessagePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatMessagePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatMessagePush
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatMessagePush;

        /**
         * Creates a plain object from a ChatMessagePush message. Also converts values to other types if specified.
         * @param message ChatMessagePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatMessagePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatMessagePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatMessagePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ClientMsg. */
    interface IClientMsg {

        /** ClientMsg msgId */
        msgId?: (proto.MsgId|null);

        /** ClientMsg body */
        body?: (Uint8Array|null);
    }

    /** Represents a ClientMsg. */
    class ClientMsg implements IClientMsg {

        /**
         * Constructs a new ClientMsg.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IClientMsg);

        /** ClientMsg msgId. */
        public msgId: proto.MsgId;

        /** ClientMsg body. */
        public body: Uint8Array;

        /**
         * Creates a new ClientMsg instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ClientMsg instance
         */
        public static create(properties?: proto.IClientMsg): proto.ClientMsg;

        /**
         * Encodes the specified ClientMsg message. Does not implicitly {@link proto.ClientMsg.verify|verify} messages.
         * @param message ClientMsg message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IClientMsg, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ClientMsg message, length delimited. Does not implicitly {@link proto.ClientMsg.verify|verify} messages.
         * @param message ClientMsg message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IClientMsg, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ClientMsg message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ClientMsg
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ClientMsg;

        /**
         * Decodes a ClientMsg message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ClientMsg
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ClientMsg;

        /**
         * Verifies a ClientMsg message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ClientMsg message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ClientMsg
         */
        public static fromObject(object: { [k: string]: any }): proto.ClientMsg;

        /**
         * Creates a plain object from a ClientMsg message. Also converts values to other types if specified.
         * @param message ClientMsg
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ClientMsg, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ClientMsg to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ClientMsg
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** LoginType enum. */
    enum LoginType {
        LoginUnknown = 0,
        LoginDebug = 1
    }

    /** RoomRole enum. */
    enum RoomRole {
        RoomRoleMember = 0,
        RoomRoleAdmin = 1,
        RoomRoleOwner = 2
    }

    /** ChatChannel enum. */
    enum ChatChannel {
        ChatChannelUnknown = 0,
        ChatChannelRoom = 1,
        ChatChannelPrivate = 2
    }

    /** ChatMessageType enum. */
    enum ChatMessageType {
        ChatMessageText = 0,
        ChatMessageSystem = 1
    }

    /** Properties of a PlayerBrief. */
    interface IPlayerBrief {

        /** PlayerBrief playerId */
        playerId?: (number|Long|null);

        /** PlayerBrief username */
        username?: (string|null);

        /** PlayerBrief gameId */
        gameId?: (string|null);

        /** PlayerBrief online */
        online?: (boolean|null);

        /** PlayerBrief loginTime */
        loginTime?: (number|Long|null);
    }

    /** Represents a PlayerBrief. */
    class PlayerBrief implements IPlayerBrief {

        /**
         * Constructs a new PlayerBrief.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IPlayerBrief);

        /** PlayerBrief playerId. */
        public playerId: (number|Long);

        /** PlayerBrief username. */
        public username: string;

        /** PlayerBrief gameId. */
        public gameId: string;

        /** PlayerBrief online. */
        public online: boolean;

        /** PlayerBrief loginTime. */
        public loginTime: (number|Long);

        /**
         * Creates a new PlayerBrief instance using the specified properties.
         * @param [properties] Properties to set
         * @returns PlayerBrief instance
         */
        public static create(properties?: proto.IPlayerBrief): proto.PlayerBrief;

        /**
         * Encodes the specified PlayerBrief message. Does not implicitly {@link proto.PlayerBrief.verify|verify} messages.
         * @param message PlayerBrief message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IPlayerBrief, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified PlayerBrief message, length delimited. Does not implicitly {@link proto.PlayerBrief.verify|verify} messages.
         * @param message PlayerBrief message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IPlayerBrief, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a PlayerBrief message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns PlayerBrief
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.PlayerBrief;

        /**
         * Decodes a PlayerBrief message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns PlayerBrief
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.PlayerBrief;

        /**
         * Verifies a PlayerBrief message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a PlayerBrief message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns PlayerBrief
         */
        public static fromObject(object: { [k: string]: any }): proto.PlayerBrief;

        /**
         * Creates a plain object from a PlayerBrief message. Also converts values to other types if specified.
         * @param message PlayerBrief
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.PlayerBrief, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this PlayerBrief to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for PlayerBrief
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomMemberBrief. */
    interface IRoomMemberBrief {

        /** RoomMemberBrief player */
        player?: (proto.IPlayerBrief|null);

        /** RoomMemberBrief role */
        role?: (proto.RoomRole|null);
    }

    /** Represents a RoomMemberBrief. */
    class RoomMemberBrief implements IRoomMemberBrief {

        /**
         * Constructs a new RoomMemberBrief.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomMemberBrief);

        /** RoomMemberBrief player. */
        public player?: (proto.IPlayerBrief|null);

        /** RoomMemberBrief role. */
        public role: proto.RoomRole;

        /**
         * Creates a new RoomMemberBrief instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomMemberBrief instance
         */
        public static create(properties?: proto.IRoomMemberBrief): proto.RoomMemberBrief;

        /**
         * Encodes the specified RoomMemberBrief message. Does not implicitly {@link proto.RoomMemberBrief.verify|verify} messages.
         * @param message RoomMemberBrief message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomMemberBrief, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomMemberBrief message, length delimited. Does not implicitly {@link proto.RoomMemberBrief.verify|verify} messages.
         * @param message RoomMemberBrief message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomMemberBrief, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomMemberBrief message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomMemberBrief
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomMemberBrief;

        /**
         * Decodes a RoomMemberBrief message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomMemberBrief
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomMemberBrief;

        /**
         * Verifies a RoomMemberBrief message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomMemberBrief message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomMemberBrief
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomMemberBrief;

        /**
         * Creates a plain object from a RoomMemberBrief message. Also converts values to other types if specified.
         * @param message RoomMemberBrief
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomMemberBrief, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomMemberBrief to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomMemberBrief
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomBrief. */
    interface IRoomBrief {

        /** RoomBrief roomId */
        roomId?: (number|Long|null);

        /** RoomBrief roomName */
        roomName?: (string|null);

        /** RoomBrief isLobby */
        isLobby?: (boolean|null);

        /** RoomBrief memberCount */
        memberCount?: (number|null);

        /** RoomBrief joined */
        joined?: (boolean|null);

        /** RoomBrief creatorPlayerId */
        creatorPlayerId?: (number|Long|null);

        /** RoomBrief creatorName */
        creatorName?: (string|null);

        /** RoomBrief createdAt */
        createdAt?: (number|Long|null);

        /** RoomBrief notice */
        notice?: (string|null);
    }

    /** Represents a RoomBrief. */
    class RoomBrief implements IRoomBrief {

        /**
         * Constructs a new RoomBrief.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomBrief);

        /** RoomBrief roomId. */
        public roomId: (number|Long);

        /** RoomBrief roomName. */
        public roomName: string;

        /** RoomBrief isLobby. */
        public isLobby: boolean;

        /** RoomBrief memberCount. */
        public memberCount: number;

        /** RoomBrief joined. */
        public joined: boolean;

        /** RoomBrief creatorPlayerId. */
        public creatorPlayerId: (number|Long);

        /** RoomBrief creatorName. */
        public creatorName: string;

        /** RoomBrief createdAt. */
        public createdAt: (number|Long);

        /** RoomBrief notice. */
        public notice: string;

        /**
         * Creates a new RoomBrief instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomBrief instance
         */
        public static create(properties?: proto.IRoomBrief): proto.RoomBrief;

        /**
         * Encodes the specified RoomBrief message. Does not implicitly {@link proto.RoomBrief.verify|verify} messages.
         * @param message RoomBrief message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomBrief, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomBrief message, length delimited. Does not implicitly {@link proto.RoomBrief.verify|verify} messages.
         * @param message RoomBrief message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomBrief, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomBrief message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomBrief
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomBrief;

        /**
         * Decodes a RoomBrief message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomBrief
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomBrief;

        /**
         * Verifies a RoomBrief message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomBrief message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomBrief
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomBrief;

        /**
         * Creates a plain object from a RoomBrief message. Also converts values to other types if specified.
         * @param message RoomBrief
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomBrief, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomBrief to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomBrief
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a ChatMessage. */
    interface IChatMessage {

        /** ChatMessage messageId */
        messageId?: (number|Long|null);

        /** ChatMessage channel */
        channel?: (proto.ChatChannel|null);

        /** ChatMessage messageType */
        messageType?: (proto.ChatMessageType|null);

        /** ChatMessage roomId */
        roomId?: (number|Long|null);

        /** ChatMessage senderPlayerId */
        senderPlayerId?: (number|Long|null);

        /** ChatMessage senderName */
        senderName?: (string|null);

        /** ChatMessage targetPlayerId */
        targetPlayerId?: (number|Long|null);

        /** ChatMessage targetUsername */
        targetUsername?: (string|null);

        /** ChatMessage content */
        content?: (string|null);

        /** ChatMessage timestamp */
        timestamp?: (number|Long|null);
    }

    /** Represents a ChatMessage. */
    class ChatMessage implements IChatMessage {

        /**
         * Constructs a new ChatMessage.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IChatMessage);

        /** ChatMessage messageId. */
        public messageId: (number|Long);

        /** ChatMessage channel. */
        public channel: proto.ChatChannel;

        /** ChatMessage messageType. */
        public messageType: proto.ChatMessageType;

        /** ChatMessage roomId. */
        public roomId: (number|Long);

        /** ChatMessage senderPlayerId. */
        public senderPlayerId: (number|Long);

        /** ChatMessage senderName. */
        public senderName: string;

        /** ChatMessage targetPlayerId. */
        public targetPlayerId: (number|Long);

        /** ChatMessage targetUsername. */
        public targetUsername: string;

        /** ChatMessage content. */
        public content: string;

        /** ChatMessage timestamp. */
        public timestamp: (number|Long);

        /**
         * Creates a new ChatMessage instance using the specified properties.
         * @param [properties] Properties to set
         * @returns ChatMessage instance
         */
        public static create(properties?: proto.IChatMessage): proto.ChatMessage;

        /**
         * Encodes the specified ChatMessage message. Does not implicitly {@link proto.ChatMessage.verify|verify} messages.
         * @param message ChatMessage message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IChatMessage, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified ChatMessage message, length delimited. Does not implicitly {@link proto.ChatMessage.verify|verify} messages.
         * @param message ChatMessage message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IChatMessage, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a ChatMessage message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns ChatMessage
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.ChatMessage;

        /**
         * Decodes a ChatMessage message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns ChatMessage
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.ChatMessage;

        /**
         * Verifies a ChatMessage message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a ChatMessage message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns ChatMessage
         */
        public static fromObject(object: { [k: string]: any }): proto.ChatMessage;

        /**
         * Creates a plain object from a ChatMessage message. Also converts values to other types if specified.
         * @param message ChatMessage
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.ChatMessage, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this ChatMessage to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for ChatMessage
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** MsgId enum. */
    enum MsgId {
        MsgNone = 0,
        MsgHeartBeatReq = 101,
        MsgHeartBeatResp = 102,
        MsgLoginReq = 103,
        MsgLoginResp = 104,
        MsgLogoutReq = 105,
        MsgLogoutResp = 106,
        MsgAccountLogoutPush = 150,
        MsgPlayerOnlinePush = 152,
        MsgRoomListReq = 201,
        MsgRoomListResp = 202,
        MsgRoomCreateReq = 203,
        MsgRoomCreateResp = 204,
        MsgRoomJoinReq = 205,
        MsgRoomJoinResp = 206,
        MsgRoomLeaveReq = 207,
        MsgRoomLeaveResp = 208,
        MsgRoomMembersReq = 209,
        MsgRoomMembersResp = 210,
        MsgRoomSetRoleReq = 211,
        MsgRoomSetRoleResp = 212,
        MsgRoomKickReq = 213,
        MsgRoomKickResp = 214,
        MsgRoomUpdateNoticeReq = 215,
        MsgRoomUpdateNoticeResp = 216,
        MsgRoomUpdatePush = 250,
        MsgRoomMemberEventPush = 252,
        MsgRoomNoticePush = 254,
        MsgChatSendReq = 301,
        MsgChatSendResp = 302,
        MsgChatHistoryReq = 303,
        MsgChatHistoryResp = 304,
        MsgChatMessagePush = 350,
        MsgFriendDataReq = 401,
        MsgFriendDataResp = 402,
        MsgFriendApplyReq = 403,
        MsgFriendApplyResp = 404,
        MsgFriendHandleApplyReq = 405,
        MsgFriendHandleApplyResp = 406,
        MsgFriendDeleteReq = 407,
        MsgFriendDeleteResp = 408,
        MsgFriendGroupCreateReq = 409,
        MsgFriendGroupCreateResp = 410,
        MsgFriendGroupRenameReq = 411,
        MsgFriendGroupRenameResp = 412,
        MsgFriendGroupDeleteReq = 413,
        MsgFriendGroupDeleteResp = 414,
        MsgFriendMoveGroupReq = 415,
        MsgFriendMoveGroupResp = 416,
        MsgMomentFeedReq = 417,
        MsgMomentFeedResp = 418,
        MsgMomentPublishReq = 419,
        MsgMomentPublishResp = 420,
        MsgMomentLikeReq = 421,
        MsgMomentLikeResp = 422,
        MsgMomentCommentReq = 423,
        MsgMomentCommentResp = 424,
        MsgMomentDeleteReq = 425,
        MsgMomentDeleteResp = 426,
        MsgFriendSyncPush = 450,
        MsgMomentPush = 452
    }

    /** ErrorCode enum. */
    enum ErrorCode {
        ErrOk = 0,
        ErrInvalidParam = 1001,
        ErrNotLoggedIn = 1002,
        ErrDuplicateLoginConflict = 1003,
        ErrServerUnavailable = 1004,
        ErrRoomNotFound = 2001,
        ErrRoomNameExists = 2002,
        ErrRoomCannotLeaveLobby = 2003,
        ErrNotInRoom = 2004,
        ErrNoPermission = 2005,
        ErrTargetPlayerOffline = 3001,
        ErrCannotPrivateSelf = 3002,
        ErrFriendNotFound = 4001,
        ErrFriendAlready = 4002,
        ErrFriendCannotSelf = 4003,
        ErrFriendApplyNotFound = 4004,
        ErrFriendGroupExists = 4005,
        ErrFriendGroupCannotDeleteDefault = 4006
    }

    /** Properties of a FriendDataReq. */
    interface IFriendDataReq {
    }

    /** Represents a FriendDataReq. */
    class FriendDataReq implements IFriendDataReq {

        /**
         * Constructs a new FriendDataReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendDataReq);

        /**
         * Creates a new FriendDataReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendDataReq instance
         */
        public static create(properties?: proto.IFriendDataReq): proto.FriendDataReq;

        /**
         * Encodes the specified FriendDataReq message. Does not implicitly {@link proto.FriendDataReq.verify|verify} messages.
         * @param message FriendDataReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendDataReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendDataReq message, length delimited. Does not implicitly {@link proto.FriendDataReq.verify|verify} messages.
         * @param message FriendDataReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendDataReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendDataReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendDataReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendDataReq;

        /**
         * Decodes a FriendDataReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendDataReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendDataReq;

        /**
         * Verifies a FriendDataReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendDataReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendDataReq
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendDataReq;

        /**
         * Creates a plain object from a FriendDataReq message. Also converts values to other types if specified.
         * @param message FriendDataReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendDataReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendDataReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendDataReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendDataResp. */
    interface IFriendDataResp {

        /** FriendDataResp code */
        code?: (proto.ErrorCode|null);

        /** FriendDataResp message */
        message?: (string|null);

        /** FriendDataResp groups */
        groups?: (string[]|null);

        /** FriendDataResp friends */
        friends?: (proto.IFriendItem[]|null);

        /** FriendDataResp incomingApplies */
        incomingApplies?: (proto.IFriendApplyItem[]|null);

        /** FriendDataResp outgoingApplies */
        outgoingApplies?: (proto.IFriendApplyItem[]|null);
    }

    /** Represents a FriendDataResp. */
    class FriendDataResp implements IFriendDataResp {

        /**
         * Constructs a new FriendDataResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendDataResp);

        /** FriendDataResp code. */
        public code: proto.ErrorCode;

        /** FriendDataResp message. */
        public message: string;

        /** FriendDataResp groups. */
        public groups: string[];

        /** FriendDataResp friends. */
        public friends: proto.IFriendItem[];

        /** FriendDataResp incomingApplies. */
        public incomingApplies: proto.IFriendApplyItem[];

        /** FriendDataResp outgoingApplies. */
        public outgoingApplies: proto.IFriendApplyItem[];

        /**
         * Creates a new FriendDataResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendDataResp instance
         */
        public static create(properties?: proto.IFriendDataResp): proto.FriendDataResp;

        /**
         * Encodes the specified FriendDataResp message. Does not implicitly {@link proto.FriendDataResp.verify|verify} messages.
         * @param message FriendDataResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendDataResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendDataResp message, length delimited. Does not implicitly {@link proto.FriendDataResp.verify|verify} messages.
         * @param message FriendDataResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendDataResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendDataResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendDataResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendDataResp;

        /**
         * Decodes a FriendDataResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendDataResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendDataResp;

        /**
         * Verifies a FriendDataResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendDataResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendDataResp
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendDataResp;

        /**
         * Creates a plain object from a FriendDataResp message. Also converts values to other types if specified.
         * @param message FriendDataResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendDataResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendDataResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendDataResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendApplyReq. */
    interface IFriendApplyReq {

        /** FriendApplyReq targetPlayerId */
        targetPlayerId?: (number|Long|null);

        /** FriendApplyReq targetUsername */
        targetUsername?: (string|null);

        /** FriendApplyReq groupName */
        groupName?: (string|null);

        /** FriendApplyReq remark */
        remark?: (string|null);
    }

    /** Represents a FriendApplyReq. */
    class FriendApplyReq implements IFriendApplyReq {

        /**
         * Constructs a new FriendApplyReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendApplyReq);

        /** FriendApplyReq targetPlayerId. */
        public targetPlayerId: (number|Long);

        /** FriendApplyReq targetUsername. */
        public targetUsername: string;

        /** FriendApplyReq groupName. */
        public groupName: string;

        /** FriendApplyReq remark. */
        public remark: string;

        /**
         * Creates a new FriendApplyReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendApplyReq instance
         */
        public static create(properties?: proto.IFriendApplyReq): proto.FriendApplyReq;

        /**
         * Encodes the specified FriendApplyReq message. Does not implicitly {@link proto.FriendApplyReq.verify|verify} messages.
         * @param message FriendApplyReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendApplyReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendApplyReq message, length delimited. Does not implicitly {@link proto.FriendApplyReq.verify|verify} messages.
         * @param message FriendApplyReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendApplyReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendApplyReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendApplyReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendApplyReq;

        /**
         * Decodes a FriendApplyReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendApplyReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendApplyReq;

        /**
         * Verifies a FriendApplyReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendApplyReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendApplyReq
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendApplyReq;

        /**
         * Creates a plain object from a FriendApplyReq message. Also converts values to other types if specified.
         * @param message FriendApplyReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendApplyReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendApplyReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendApplyReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendApplyResp. */
    interface IFriendApplyResp {

        /** FriendApplyResp code */
        code?: (proto.ErrorCode|null);

        /** FriendApplyResp message */
        message?: (string|null);
    }

    /** Represents a FriendApplyResp. */
    class FriendApplyResp implements IFriendApplyResp {

        /**
         * Constructs a new FriendApplyResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendApplyResp);

        /** FriendApplyResp code. */
        public code: proto.ErrorCode;

        /** FriendApplyResp message. */
        public message: string;

        /**
         * Creates a new FriendApplyResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendApplyResp instance
         */
        public static create(properties?: proto.IFriendApplyResp): proto.FriendApplyResp;

        /**
         * Encodes the specified FriendApplyResp message. Does not implicitly {@link proto.FriendApplyResp.verify|verify} messages.
         * @param message FriendApplyResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendApplyResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendApplyResp message, length delimited. Does not implicitly {@link proto.FriendApplyResp.verify|verify} messages.
         * @param message FriendApplyResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendApplyResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendApplyResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendApplyResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendApplyResp;

        /**
         * Decodes a FriendApplyResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendApplyResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendApplyResp;

        /**
         * Verifies a FriendApplyResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendApplyResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendApplyResp
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendApplyResp;

        /**
         * Creates a plain object from a FriendApplyResp message. Also converts values to other types if specified.
         * @param message FriendApplyResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendApplyResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendApplyResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendApplyResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendHandleApplyReq. */
    interface IFriendHandleApplyReq {

        /** FriendHandleApplyReq fromPlayerId */
        fromPlayerId?: (number|Long|null);

        /** FriendHandleApplyReq accept */
        accept?: (boolean|null);

        /** FriendHandleApplyReq groupName */
        groupName?: (string|null);
    }

    /** Represents a FriendHandleApplyReq. */
    class FriendHandleApplyReq implements IFriendHandleApplyReq {

        /**
         * Constructs a new FriendHandleApplyReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendHandleApplyReq);

        /** FriendHandleApplyReq fromPlayerId. */
        public fromPlayerId: (number|Long);

        /** FriendHandleApplyReq accept. */
        public accept: boolean;

        /** FriendHandleApplyReq groupName. */
        public groupName: string;

        /**
         * Creates a new FriendHandleApplyReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendHandleApplyReq instance
         */
        public static create(properties?: proto.IFriendHandleApplyReq): proto.FriendHandleApplyReq;

        /**
         * Encodes the specified FriendHandleApplyReq message. Does not implicitly {@link proto.FriendHandleApplyReq.verify|verify} messages.
         * @param message FriendHandleApplyReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendHandleApplyReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendHandleApplyReq message, length delimited. Does not implicitly {@link proto.FriendHandleApplyReq.verify|verify} messages.
         * @param message FriendHandleApplyReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendHandleApplyReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendHandleApplyReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendHandleApplyReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendHandleApplyReq;

        /**
         * Decodes a FriendHandleApplyReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendHandleApplyReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendHandleApplyReq;

        /**
         * Verifies a FriendHandleApplyReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendHandleApplyReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendHandleApplyReq
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendHandleApplyReq;

        /**
         * Creates a plain object from a FriendHandleApplyReq message. Also converts values to other types if specified.
         * @param message FriendHandleApplyReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendHandleApplyReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendHandleApplyReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendHandleApplyReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendHandleApplyResp. */
    interface IFriendHandleApplyResp {

        /** FriendHandleApplyResp code */
        code?: (proto.ErrorCode|null);

        /** FriendHandleApplyResp message */
        message?: (string|null);
    }

    /** Represents a FriendHandleApplyResp. */
    class FriendHandleApplyResp implements IFriendHandleApplyResp {

        /**
         * Constructs a new FriendHandleApplyResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendHandleApplyResp);

        /** FriendHandleApplyResp code. */
        public code: proto.ErrorCode;

        /** FriendHandleApplyResp message. */
        public message: string;

        /**
         * Creates a new FriendHandleApplyResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendHandleApplyResp instance
         */
        public static create(properties?: proto.IFriendHandleApplyResp): proto.FriendHandleApplyResp;

        /**
         * Encodes the specified FriendHandleApplyResp message. Does not implicitly {@link proto.FriendHandleApplyResp.verify|verify} messages.
         * @param message FriendHandleApplyResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendHandleApplyResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendHandleApplyResp message, length delimited. Does not implicitly {@link proto.FriendHandleApplyResp.verify|verify} messages.
         * @param message FriendHandleApplyResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendHandleApplyResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendHandleApplyResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendHandleApplyResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendHandleApplyResp;

        /**
         * Decodes a FriendHandleApplyResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendHandleApplyResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendHandleApplyResp;

        /**
         * Verifies a FriendHandleApplyResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendHandleApplyResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendHandleApplyResp
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendHandleApplyResp;

        /**
         * Creates a plain object from a FriendHandleApplyResp message. Also converts values to other types if specified.
         * @param message FriendHandleApplyResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendHandleApplyResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendHandleApplyResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendHandleApplyResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendDeleteReq. */
    interface IFriendDeleteReq {

        /** FriendDeleteReq targetPlayerId */
        targetPlayerId?: (number|Long|null);
    }

    /** Represents a FriendDeleteReq. */
    class FriendDeleteReq implements IFriendDeleteReq {

        /**
         * Constructs a new FriendDeleteReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendDeleteReq);

        /** FriendDeleteReq targetPlayerId. */
        public targetPlayerId: (number|Long);

        /**
         * Creates a new FriendDeleteReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendDeleteReq instance
         */
        public static create(properties?: proto.IFriendDeleteReq): proto.FriendDeleteReq;

        /**
         * Encodes the specified FriendDeleteReq message. Does not implicitly {@link proto.FriendDeleteReq.verify|verify} messages.
         * @param message FriendDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendDeleteReq message, length delimited. Does not implicitly {@link proto.FriendDeleteReq.verify|verify} messages.
         * @param message FriendDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendDeleteReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendDeleteReq;

        /**
         * Decodes a FriendDeleteReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendDeleteReq;

        /**
         * Verifies a FriendDeleteReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendDeleteReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendDeleteReq
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendDeleteReq;

        /**
         * Creates a plain object from a FriendDeleteReq message. Also converts values to other types if specified.
         * @param message FriendDeleteReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendDeleteReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendDeleteReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendDeleteReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendDeleteResp. */
    interface IFriendDeleteResp {

        /** FriendDeleteResp code */
        code?: (proto.ErrorCode|null);

        /** FriendDeleteResp message */
        message?: (string|null);
    }

    /** Represents a FriendDeleteResp. */
    class FriendDeleteResp implements IFriendDeleteResp {

        /**
         * Constructs a new FriendDeleteResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendDeleteResp);

        /** FriendDeleteResp code. */
        public code: proto.ErrorCode;

        /** FriendDeleteResp message. */
        public message: string;

        /**
         * Creates a new FriendDeleteResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendDeleteResp instance
         */
        public static create(properties?: proto.IFriendDeleteResp): proto.FriendDeleteResp;

        /**
         * Encodes the specified FriendDeleteResp message. Does not implicitly {@link proto.FriendDeleteResp.verify|verify} messages.
         * @param message FriendDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendDeleteResp message, length delimited. Does not implicitly {@link proto.FriendDeleteResp.verify|verify} messages.
         * @param message FriendDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendDeleteResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendDeleteResp;

        /**
         * Decodes a FriendDeleteResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendDeleteResp;

        /**
         * Verifies a FriendDeleteResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendDeleteResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendDeleteResp
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendDeleteResp;

        /**
         * Creates a plain object from a FriendDeleteResp message. Also converts values to other types if specified.
         * @param message FriendDeleteResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendDeleteResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendDeleteResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendDeleteResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendGroupCreateReq. */
    interface IFriendGroupCreateReq {

        /** FriendGroupCreateReq groupName */
        groupName?: (string|null);
    }

    /** Represents a FriendGroupCreateReq. */
    class FriendGroupCreateReq implements IFriendGroupCreateReq {

        /**
         * Constructs a new FriendGroupCreateReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendGroupCreateReq);

        /** FriendGroupCreateReq groupName. */
        public groupName: string;

        /**
         * Creates a new FriendGroupCreateReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendGroupCreateReq instance
         */
        public static create(properties?: proto.IFriendGroupCreateReq): proto.FriendGroupCreateReq;

        /**
         * Encodes the specified FriendGroupCreateReq message. Does not implicitly {@link proto.FriendGroupCreateReq.verify|verify} messages.
         * @param message FriendGroupCreateReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendGroupCreateReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendGroupCreateReq message, length delimited. Does not implicitly {@link proto.FriendGroupCreateReq.verify|verify} messages.
         * @param message FriendGroupCreateReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendGroupCreateReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendGroupCreateReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendGroupCreateReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendGroupCreateReq;

        /**
         * Decodes a FriendGroupCreateReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendGroupCreateReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendGroupCreateReq;

        /**
         * Verifies a FriendGroupCreateReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendGroupCreateReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendGroupCreateReq
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendGroupCreateReq;

        /**
         * Creates a plain object from a FriendGroupCreateReq message. Also converts values to other types if specified.
         * @param message FriendGroupCreateReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendGroupCreateReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendGroupCreateReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendGroupCreateReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendGroupCreateResp. */
    interface IFriendGroupCreateResp {

        /** FriendGroupCreateResp code */
        code?: (proto.ErrorCode|null);

        /** FriendGroupCreateResp message */
        message?: (string|null);
    }

    /** Represents a FriendGroupCreateResp. */
    class FriendGroupCreateResp implements IFriendGroupCreateResp {

        /**
         * Constructs a new FriendGroupCreateResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendGroupCreateResp);

        /** FriendGroupCreateResp code. */
        public code: proto.ErrorCode;

        /** FriendGroupCreateResp message. */
        public message: string;

        /**
         * Creates a new FriendGroupCreateResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendGroupCreateResp instance
         */
        public static create(properties?: proto.IFriendGroupCreateResp): proto.FriendGroupCreateResp;

        /**
         * Encodes the specified FriendGroupCreateResp message. Does not implicitly {@link proto.FriendGroupCreateResp.verify|verify} messages.
         * @param message FriendGroupCreateResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendGroupCreateResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendGroupCreateResp message, length delimited. Does not implicitly {@link proto.FriendGroupCreateResp.verify|verify} messages.
         * @param message FriendGroupCreateResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendGroupCreateResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendGroupCreateResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendGroupCreateResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendGroupCreateResp;

        /**
         * Decodes a FriendGroupCreateResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendGroupCreateResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendGroupCreateResp;

        /**
         * Verifies a FriendGroupCreateResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendGroupCreateResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendGroupCreateResp
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendGroupCreateResp;

        /**
         * Creates a plain object from a FriendGroupCreateResp message. Also converts values to other types if specified.
         * @param message FriendGroupCreateResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendGroupCreateResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendGroupCreateResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendGroupCreateResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendGroupRenameReq. */
    interface IFriendGroupRenameReq {

        /** FriendGroupRenameReq oldName */
        oldName?: (string|null);

        /** FriendGroupRenameReq newName */
        newName?: (string|null);
    }

    /** Represents a FriendGroupRenameReq. */
    class FriendGroupRenameReq implements IFriendGroupRenameReq {

        /**
         * Constructs a new FriendGroupRenameReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendGroupRenameReq);

        /** FriendGroupRenameReq oldName. */
        public oldName: string;

        /** FriendGroupRenameReq newName. */
        public newName: string;

        /**
         * Creates a new FriendGroupRenameReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendGroupRenameReq instance
         */
        public static create(properties?: proto.IFriendGroupRenameReq): proto.FriendGroupRenameReq;

        /**
         * Encodes the specified FriendGroupRenameReq message. Does not implicitly {@link proto.FriendGroupRenameReq.verify|verify} messages.
         * @param message FriendGroupRenameReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendGroupRenameReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendGroupRenameReq message, length delimited. Does not implicitly {@link proto.FriendGroupRenameReq.verify|verify} messages.
         * @param message FriendGroupRenameReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendGroupRenameReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendGroupRenameReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendGroupRenameReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendGroupRenameReq;

        /**
         * Decodes a FriendGroupRenameReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendGroupRenameReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendGroupRenameReq;

        /**
         * Verifies a FriendGroupRenameReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendGroupRenameReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendGroupRenameReq
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendGroupRenameReq;

        /**
         * Creates a plain object from a FriendGroupRenameReq message. Also converts values to other types if specified.
         * @param message FriendGroupRenameReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendGroupRenameReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendGroupRenameReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendGroupRenameReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendGroupRenameResp. */
    interface IFriendGroupRenameResp {

        /** FriendGroupRenameResp code */
        code?: (proto.ErrorCode|null);

        /** FriendGroupRenameResp message */
        message?: (string|null);
    }

    /** Represents a FriendGroupRenameResp. */
    class FriendGroupRenameResp implements IFriendGroupRenameResp {

        /**
         * Constructs a new FriendGroupRenameResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendGroupRenameResp);

        /** FriendGroupRenameResp code. */
        public code: proto.ErrorCode;

        /** FriendGroupRenameResp message. */
        public message: string;

        /**
         * Creates a new FriendGroupRenameResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendGroupRenameResp instance
         */
        public static create(properties?: proto.IFriendGroupRenameResp): proto.FriendGroupRenameResp;

        /**
         * Encodes the specified FriendGroupRenameResp message. Does not implicitly {@link proto.FriendGroupRenameResp.verify|verify} messages.
         * @param message FriendGroupRenameResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendGroupRenameResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendGroupRenameResp message, length delimited. Does not implicitly {@link proto.FriendGroupRenameResp.verify|verify} messages.
         * @param message FriendGroupRenameResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendGroupRenameResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendGroupRenameResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendGroupRenameResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendGroupRenameResp;

        /**
         * Decodes a FriendGroupRenameResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendGroupRenameResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendGroupRenameResp;

        /**
         * Verifies a FriendGroupRenameResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendGroupRenameResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendGroupRenameResp
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendGroupRenameResp;

        /**
         * Creates a plain object from a FriendGroupRenameResp message. Also converts values to other types if specified.
         * @param message FriendGroupRenameResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendGroupRenameResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendGroupRenameResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendGroupRenameResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendGroupDeleteReq. */
    interface IFriendGroupDeleteReq {

        /** FriendGroupDeleteReq groupName */
        groupName?: (string|null);
    }

    /** Represents a FriendGroupDeleteReq. */
    class FriendGroupDeleteReq implements IFriendGroupDeleteReq {

        /**
         * Constructs a new FriendGroupDeleteReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendGroupDeleteReq);

        /** FriendGroupDeleteReq groupName. */
        public groupName: string;

        /**
         * Creates a new FriendGroupDeleteReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendGroupDeleteReq instance
         */
        public static create(properties?: proto.IFriendGroupDeleteReq): proto.FriendGroupDeleteReq;

        /**
         * Encodes the specified FriendGroupDeleteReq message. Does not implicitly {@link proto.FriendGroupDeleteReq.verify|verify} messages.
         * @param message FriendGroupDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendGroupDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendGroupDeleteReq message, length delimited. Does not implicitly {@link proto.FriendGroupDeleteReq.verify|verify} messages.
         * @param message FriendGroupDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendGroupDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendGroupDeleteReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendGroupDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendGroupDeleteReq;

        /**
         * Decodes a FriendGroupDeleteReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendGroupDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendGroupDeleteReq;

        /**
         * Verifies a FriendGroupDeleteReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendGroupDeleteReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendGroupDeleteReq
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendGroupDeleteReq;

        /**
         * Creates a plain object from a FriendGroupDeleteReq message. Also converts values to other types if specified.
         * @param message FriendGroupDeleteReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendGroupDeleteReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendGroupDeleteReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendGroupDeleteReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendGroupDeleteResp. */
    interface IFriendGroupDeleteResp {

        /** FriendGroupDeleteResp code */
        code?: (proto.ErrorCode|null);

        /** FriendGroupDeleteResp message */
        message?: (string|null);
    }

    /** Represents a FriendGroupDeleteResp. */
    class FriendGroupDeleteResp implements IFriendGroupDeleteResp {

        /**
         * Constructs a new FriendGroupDeleteResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendGroupDeleteResp);

        /** FriendGroupDeleteResp code. */
        public code: proto.ErrorCode;

        /** FriendGroupDeleteResp message. */
        public message: string;

        /**
         * Creates a new FriendGroupDeleteResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendGroupDeleteResp instance
         */
        public static create(properties?: proto.IFriendGroupDeleteResp): proto.FriendGroupDeleteResp;

        /**
         * Encodes the specified FriendGroupDeleteResp message. Does not implicitly {@link proto.FriendGroupDeleteResp.verify|verify} messages.
         * @param message FriendGroupDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendGroupDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendGroupDeleteResp message, length delimited. Does not implicitly {@link proto.FriendGroupDeleteResp.verify|verify} messages.
         * @param message FriendGroupDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendGroupDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendGroupDeleteResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendGroupDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendGroupDeleteResp;

        /**
         * Decodes a FriendGroupDeleteResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendGroupDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendGroupDeleteResp;

        /**
         * Verifies a FriendGroupDeleteResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendGroupDeleteResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendGroupDeleteResp
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendGroupDeleteResp;

        /**
         * Creates a plain object from a FriendGroupDeleteResp message. Also converts values to other types if specified.
         * @param message FriendGroupDeleteResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendGroupDeleteResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendGroupDeleteResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendGroupDeleteResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendMoveGroupReq. */
    interface IFriendMoveGroupReq {

        /** FriendMoveGroupReq targetPlayerId */
        targetPlayerId?: (number|Long|null);

        /** FriendMoveGroupReq targetGroupName */
        targetGroupName?: (string|null);
    }

    /** Represents a FriendMoveGroupReq. */
    class FriendMoveGroupReq implements IFriendMoveGroupReq {

        /**
         * Constructs a new FriendMoveGroupReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendMoveGroupReq);

        /** FriendMoveGroupReq targetPlayerId. */
        public targetPlayerId: (number|Long);

        /** FriendMoveGroupReq targetGroupName. */
        public targetGroupName: string;

        /**
         * Creates a new FriendMoveGroupReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendMoveGroupReq instance
         */
        public static create(properties?: proto.IFriendMoveGroupReq): proto.FriendMoveGroupReq;

        /**
         * Encodes the specified FriendMoveGroupReq message. Does not implicitly {@link proto.FriendMoveGroupReq.verify|verify} messages.
         * @param message FriendMoveGroupReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendMoveGroupReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendMoveGroupReq message, length delimited. Does not implicitly {@link proto.FriendMoveGroupReq.verify|verify} messages.
         * @param message FriendMoveGroupReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendMoveGroupReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendMoveGroupReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendMoveGroupReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendMoveGroupReq;

        /**
         * Decodes a FriendMoveGroupReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendMoveGroupReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendMoveGroupReq;

        /**
         * Verifies a FriendMoveGroupReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendMoveGroupReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendMoveGroupReq
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendMoveGroupReq;

        /**
         * Creates a plain object from a FriendMoveGroupReq message. Also converts values to other types if specified.
         * @param message FriendMoveGroupReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendMoveGroupReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendMoveGroupReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendMoveGroupReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendMoveGroupResp. */
    interface IFriendMoveGroupResp {

        /** FriendMoveGroupResp code */
        code?: (proto.ErrorCode|null);

        /** FriendMoveGroupResp message */
        message?: (string|null);
    }

    /** Represents a FriendMoveGroupResp. */
    class FriendMoveGroupResp implements IFriendMoveGroupResp {

        /**
         * Constructs a new FriendMoveGroupResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendMoveGroupResp);

        /** FriendMoveGroupResp code. */
        public code: proto.ErrorCode;

        /** FriendMoveGroupResp message. */
        public message: string;

        /**
         * Creates a new FriendMoveGroupResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendMoveGroupResp instance
         */
        public static create(properties?: proto.IFriendMoveGroupResp): proto.FriendMoveGroupResp;

        /**
         * Encodes the specified FriendMoveGroupResp message. Does not implicitly {@link proto.FriendMoveGroupResp.verify|verify} messages.
         * @param message FriendMoveGroupResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendMoveGroupResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendMoveGroupResp message, length delimited. Does not implicitly {@link proto.FriendMoveGroupResp.verify|verify} messages.
         * @param message FriendMoveGroupResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendMoveGroupResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendMoveGroupResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendMoveGroupResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendMoveGroupResp;

        /**
         * Decodes a FriendMoveGroupResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendMoveGroupResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendMoveGroupResp;

        /**
         * Verifies a FriendMoveGroupResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendMoveGroupResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendMoveGroupResp
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendMoveGroupResp;

        /**
         * Creates a plain object from a FriendMoveGroupResp message. Also converts values to other types if specified.
         * @param message FriendMoveGroupResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendMoveGroupResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendMoveGroupResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendMoveGroupResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentFeedReq. */
    interface IMomentFeedReq {

        /** MomentFeedReq limit */
        limit?: (number|null);
    }

    /** Represents a MomentFeedReq. */
    class MomentFeedReq implements IMomentFeedReq {

        /**
         * Constructs a new MomentFeedReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentFeedReq);

        /** MomentFeedReq limit. */
        public limit: number;

        /**
         * Creates a new MomentFeedReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentFeedReq instance
         */
        public static create(properties?: proto.IMomentFeedReq): proto.MomentFeedReq;

        /**
         * Encodes the specified MomentFeedReq message. Does not implicitly {@link proto.MomentFeedReq.verify|verify} messages.
         * @param message MomentFeedReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentFeedReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentFeedReq message, length delimited. Does not implicitly {@link proto.MomentFeedReq.verify|verify} messages.
         * @param message MomentFeedReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentFeedReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentFeedReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentFeedReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentFeedReq;

        /**
         * Decodes a MomentFeedReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentFeedReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentFeedReq;

        /**
         * Verifies a MomentFeedReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentFeedReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentFeedReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentFeedReq;

        /**
         * Creates a plain object from a MomentFeedReq message. Also converts values to other types if specified.
         * @param message MomentFeedReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentFeedReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentFeedReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentFeedReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentFeedResp. */
    interface IMomentFeedResp {

        /** MomentFeedResp code */
        code?: (proto.ErrorCode|null);

        /** MomentFeedResp message */
        message?: (string|null);

        /** MomentFeedResp posts */
        posts?: (proto.IMomentPost[]|null);
    }

    /** Represents a MomentFeedResp. */
    class MomentFeedResp implements IMomentFeedResp {

        /**
         * Constructs a new MomentFeedResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentFeedResp);

        /** MomentFeedResp code. */
        public code: proto.ErrorCode;

        /** MomentFeedResp message. */
        public message: string;

        /** MomentFeedResp posts. */
        public posts: proto.IMomentPost[];

        /**
         * Creates a new MomentFeedResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentFeedResp instance
         */
        public static create(properties?: proto.IMomentFeedResp): proto.MomentFeedResp;

        /**
         * Encodes the specified MomentFeedResp message. Does not implicitly {@link proto.MomentFeedResp.verify|verify} messages.
         * @param message MomentFeedResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentFeedResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentFeedResp message, length delimited. Does not implicitly {@link proto.MomentFeedResp.verify|verify} messages.
         * @param message MomentFeedResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentFeedResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentFeedResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentFeedResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentFeedResp;

        /**
         * Decodes a MomentFeedResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentFeedResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentFeedResp;

        /**
         * Verifies a MomentFeedResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentFeedResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentFeedResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentFeedResp;

        /**
         * Creates a plain object from a MomentFeedResp message. Also converts values to other types if specified.
         * @param message MomentFeedResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentFeedResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentFeedResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentFeedResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentPublishReq. */
    interface IMomentPublishReq {

        /** MomentPublishReq content */
        content?: (string|null);
    }

    /** Represents a MomentPublishReq. */
    class MomentPublishReq implements IMomentPublishReq {

        /**
         * Constructs a new MomentPublishReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentPublishReq);

        /** MomentPublishReq content. */
        public content: string;

        /**
         * Creates a new MomentPublishReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentPublishReq instance
         */
        public static create(properties?: proto.IMomentPublishReq): proto.MomentPublishReq;

        /**
         * Encodes the specified MomentPublishReq message. Does not implicitly {@link proto.MomentPublishReq.verify|verify} messages.
         * @param message MomentPublishReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentPublishReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentPublishReq message, length delimited. Does not implicitly {@link proto.MomentPublishReq.verify|verify} messages.
         * @param message MomentPublishReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentPublishReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentPublishReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentPublishReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentPublishReq;

        /**
         * Decodes a MomentPublishReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentPublishReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentPublishReq;

        /**
         * Verifies a MomentPublishReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentPublishReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentPublishReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentPublishReq;

        /**
         * Creates a plain object from a MomentPublishReq message. Also converts values to other types if specified.
         * @param message MomentPublishReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentPublishReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentPublishReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentPublishReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentPublishResp. */
    interface IMomentPublishResp {

        /** MomentPublishResp code */
        code?: (proto.ErrorCode|null);

        /** MomentPublishResp message */
        message?: (string|null);

        /** MomentPublishResp post */
        post?: (proto.IMomentPost|null);
    }

    /** Represents a MomentPublishResp. */
    class MomentPublishResp implements IMomentPublishResp {

        /**
         * Constructs a new MomentPublishResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentPublishResp);

        /** MomentPublishResp code. */
        public code: proto.ErrorCode;

        /** MomentPublishResp message. */
        public message: string;

        /** MomentPublishResp post. */
        public post?: (proto.IMomentPost|null);

        /**
         * Creates a new MomentPublishResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentPublishResp instance
         */
        public static create(properties?: proto.IMomentPublishResp): proto.MomentPublishResp;

        /**
         * Encodes the specified MomentPublishResp message. Does not implicitly {@link proto.MomentPublishResp.verify|verify} messages.
         * @param message MomentPublishResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentPublishResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentPublishResp message, length delimited. Does not implicitly {@link proto.MomentPublishResp.verify|verify} messages.
         * @param message MomentPublishResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentPublishResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentPublishResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentPublishResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentPublishResp;

        /**
         * Decodes a MomentPublishResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentPublishResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentPublishResp;

        /**
         * Verifies a MomentPublishResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentPublishResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentPublishResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentPublishResp;

        /**
         * Creates a plain object from a MomentPublishResp message. Also converts values to other types if specified.
         * @param message MomentPublishResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentPublishResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentPublishResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentPublishResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentLikeReq. */
    interface IMomentLikeReq {

        /** MomentLikeReq postId */
        postId?: (number|Long|null);
    }

    /** Represents a MomentLikeReq. */
    class MomentLikeReq implements IMomentLikeReq {

        /**
         * Constructs a new MomentLikeReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentLikeReq);

        /** MomentLikeReq postId. */
        public postId: (number|Long);

        /**
         * Creates a new MomentLikeReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentLikeReq instance
         */
        public static create(properties?: proto.IMomentLikeReq): proto.MomentLikeReq;

        /**
         * Encodes the specified MomentLikeReq message. Does not implicitly {@link proto.MomentLikeReq.verify|verify} messages.
         * @param message MomentLikeReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentLikeReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentLikeReq message, length delimited. Does not implicitly {@link proto.MomentLikeReq.verify|verify} messages.
         * @param message MomentLikeReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentLikeReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentLikeReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentLikeReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentLikeReq;

        /**
         * Decodes a MomentLikeReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentLikeReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentLikeReq;

        /**
         * Verifies a MomentLikeReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentLikeReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentLikeReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentLikeReq;

        /**
         * Creates a plain object from a MomentLikeReq message. Also converts values to other types if specified.
         * @param message MomentLikeReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentLikeReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentLikeReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentLikeReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentLikeResp. */
    interface IMomentLikeResp {

        /** MomentLikeResp code */
        code?: (proto.ErrorCode|null);

        /** MomentLikeResp message */
        message?: (string|null);

        /** MomentLikeResp post */
        post?: (proto.IMomentPost|null);
    }

    /** Represents a MomentLikeResp. */
    class MomentLikeResp implements IMomentLikeResp {

        /**
         * Constructs a new MomentLikeResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentLikeResp);

        /** MomentLikeResp code. */
        public code: proto.ErrorCode;

        /** MomentLikeResp message. */
        public message: string;

        /** MomentLikeResp post. */
        public post?: (proto.IMomentPost|null);

        /**
         * Creates a new MomentLikeResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentLikeResp instance
         */
        public static create(properties?: proto.IMomentLikeResp): proto.MomentLikeResp;

        /**
         * Encodes the specified MomentLikeResp message. Does not implicitly {@link proto.MomentLikeResp.verify|verify} messages.
         * @param message MomentLikeResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentLikeResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentLikeResp message, length delimited. Does not implicitly {@link proto.MomentLikeResp.verify|verify} messages.
         * @param message MomentLikeResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentLikeResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentLikeResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentLikeResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentLikeResp;

        /**
         * Decodes a MomentLikeResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentLikeResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentLikeResp;

        /**
         * Verifies a MomentLikeResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentLikeResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentLikeResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentLikeResp;

        /**
         * Creates a plain object from a MomentLikeResp message. Also converts values to other types if specified.
         * @param message MomentLikeResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentLikeResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentLikeResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentLikeResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentCommentReq. */
    interface IMomentCommentReq {

        /** MomentCommentReq postId */
        postId?: (number|Long|null);

        /** MomentCommentReq content */
        content?: (string|null);
    }

    /** Represents a MomentCommentReq. */
    class MomentCommentReq implements IMomentCommentReq {

        /**
         * Constructs a new MomentCommentReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentCommentReq);

        /** MomentCommentReq postId. */
        public postId: (number|Long);

        /** MomentCommentReq content. */
        public content: string;

        /**
         * Creates a new MomentCommentReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentCommentReq instance
         */
        public static create(properties?: proto.IMomentCommentReq): proto.MomentCommentReq;

        /**
         * Encodes the specified MomentCommentReq message. Does not implicitly {@link proto.MomentCommentReq.verify|verify} messages.
         * @param message MomentCommentReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentCommentReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentCommentReq message, length delimited. Does not implicitly {@link proto.MomentCommentReq.verify|verify} messages.
         * @param message MomentCommentReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentCommentReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentCommentReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentCommentReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentCommentReq;

        /**
         * Decodes a MomentCommentReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentCommentReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentCommentReq;

        /**
         * Verifies a MomentCommentReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentCommentReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentCommentReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentCommentReq;

        /**
         * Creates a plain object from a MomentCommentReq message. Also converts values to other types if specified.
         * @param message MomentCommentReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentCommentReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentCommentReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentCommentReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentCommentResp. */
    interface IMomentCommentResp {

        /** MomentCommentResp code */
        code?: (proto.ErrorCode|null);

        /** MomentCommentResp message */
        message?: (string|null);

        /** MomentCommentResp post */
        post?: (proto.IMomentPost|null);
    }

    /** Represents a MomentCommentResp. */
    class MomentCommentResp implements IMomentCommentResp {

        /**
         * Constructs a new MomentCommentResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentCommentResp);

        /** MomentCommentResp code. */
        public code: proto.ErrorCode;

        /** MomentCommentResp message. */
        public message: string;

        /** MomentCommentResp post. */
        public post?: (proto.IMomentPost|null);

        /**
         * Creates a new MomentCommentResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentCommentResp instance
         */
        public static create(properties?: proto.IMomentCommentResp): proto.MomentCommentResp;

        /**
         * Encodes the specified MomentCommentResp message. Does not implicitly {@link proto.MomentCommentResp.verify|verify} messages.
         * @param message MomentCommentResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentCommentResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentCommentResp message, length delimited. Does not implicitly {@link proto.MomentCommentResp.verify|verify} messages.
         * @param message MomentCommentResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentCommentResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentCommentResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentCommentResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentCommentResp;

        /**
         * Decodes a MomentCommentResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentCommentResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentCommentResp;

        /**
         * Verifies a MomentCommentResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentCommentResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentCommentResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentCommentResp;

        /**
         * Creates a plain object from a MomentCommentResp message. Also converts values to other types if specified.
         * @param message MomentCommentResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentCommentResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentCommentResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentCommentResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentDeleteReq. */
    interface IMomentDeleteReq {

        /** MomentDeleteReq postId */
        postId?: (number|Long|null);
    }

    /** Represents a MomentDeleteReq. */
    class MomentDeleteReq implements IMomentDeleteReq {

        /**
         * Constructs a new MomentDeleteReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentDeleteReq);

        /** MomentDeleteReq postId. */
        public postId: (number|Long);

        /**
         * Creates a new MomentDeleteReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentDeleteReq instance
         */
        public static create(properties?: proto.IMomentDeleteReq): proto.MomentDeleteReq;

        /**
         * Encodes the specified MomentDeleteReq message. Does not implicitly {@link proto.MomentDeleteReq.verify|verify} messages.
         * @param message MomentDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentDeleteReq message, length delimited. Does not implicitly {@link proto.MomentDeleteReq.verify|verify} messages.
         * @param message MomentDeleteReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentDeleteReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentDeleteReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentDeleteReq;

        /**
         * Decodes a MomentDeleteReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentDeleteReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentDeleteReq;

        /**
         * Verifies a MomentDeleteReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentDeleteReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentDeleteReq
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentDeleteReq;

        /**
         * Creates a plain object from a MomentDeleteReq message. Also converts values to other types if specified.
         * @param message MomentDeleteReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentDeleteReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentDeleteReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentDeleteReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentDeleteResp. */
    interface IMomentDeleteResp {

        /** MomentDeleteResp code */
        code?: (proto.ErrorCode|null);

        /** MomentDeleteResp message */
        message?: (string|null);

        /** MomentDeleteResp postId */
        postId?: (number|Long|null);
    }

    /** Represents a MomentDeleteResp. */
    class MomentDeleteResp implements IMomentDeleteResp {

        /**
         * Constructs a new MomentDeleteResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentDeleteResp);

        /** MomentDeleteResp code. */
        public code: proto.ErrorCode;

        /** MomentDeleteResp message. */
        public message: string;

        /** MomentDeleteResp postId. */
        public postId: (number|Long);

        /**
         * Creates a new MomentDeleteResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentDeleteResp instance
         */
        public static create(properties?: proto.IMomentDeleteResp): proto.MomentDeleteResp;

        /**
         * Encodes the specified MomentDeleteResp message. Does not implicitly {@link proto.MomentDeleteResp.verify|verify} messages.
         * @param message MomentDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentDeleteResp message, length delimited. Does not implicitly {@link proto.MomentDeleteResp.verify|verify} messages.
         * @param message MomentDeleteResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentDeleteResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentDeleteResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentDeleteResp;

        /**
         * Decodes a MomentDeleteResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentDeleteResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentDeleteResp;

        /**
         * Verifies a MomentDeleteResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentDeleteResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentDeleteResp
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentDeleteResp;

        /**
         * Creates a plain object from a MomentDeleteResp message. Also converts values to other types if specified.
         * @param message MomentDeleteResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentDeleteResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentDeleteResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentDeleteResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendSyncPush. */
    interface IFriendSyncPush {

        /** FriendSyncPush groups */
        groups?: (string[]|null);

        /** FriendSyncPush friends */
        friends?: (proto.IFriendItem[]|null);

        /** FriendSyncPush incomingApplies */
        incomingApplies?: (proto.IFriendApplyItem[]|null);

        /** FriendSyncPush outgoingApplies */
        outgoingApplies?: (proto.IFriendApplyItem[]|null);

        /** FriendSyncPush notice */
        notice?: (string|null);
    }

    /** Represents a FriendSyncPush. */
    class FriendSyncPush implements IFriendSyncPush {

        /**
         * Constructs a new FriendSyncPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendSyncPush);

        /** FriendSyncPush groups. */
        public groups: string[];

        /** FriendSyncPush friends. */
        public friends: proto.IFriendItem[];

        /** FriendSyncPush incomingApplies. */
        public incomingApplies: proto.IFriendApplyItem[];

        /** FriendSyncPush outgoingApplies. */
        public outgoingApplies: proto.IFriendApplyItem[];

        /** FriendSyncPush notice. */
        public notice: string;

        /**
         * Creates a new FriendSyncPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendSyncPush instance
         */
        public static create(properties?: proto.IFriendSyncPush): proto.FriendSyncPush;

        /**
         * Encodes the specified FriendSyncPush message. Does not implicitly {@link proto.FriendSyncPush.verify|verify} messages.
         * @param message FriendSyncPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendSyncPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendSyncPush message, length delimited. Does not implicitly {@link proto.FriendSyncPush.verify|verify} messages.
         * @param message FriendSyncPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendSyncPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendSyncPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendSyncPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendSyncPush;

        /**
         * Decodes a FriendSyncPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendSyncPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendSyncPush;

        /**
         * Verifies a FriendSyncPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendSyncPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendSyncPush
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendSyncPush;

        /**
         * Creates a plain object from a FriendSyncPush message. Also converts values to other types if specified.
         * @param message FriendSyncPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendSyncPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendSyncPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendSyncPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentPush. */
    interface IMomentPush {

        /** MomentPush post */
        post?: (proto.IMomentPost|null);

        /** MomentPush deleted */
        deleted?: (boolean|null);

        /** MomentPush deletedPostId */
        deletedPostId?: (number|Long|null);
    }

    /** Represents a MomentPush. */
    class MomentPush implements IMomentPush {

        /**
         * Constructs a new MomentPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentPush);

        /** MomentPush post. */
        public post?: (proto.IMomentPost|null);

        /** MomentPush deleted. */
        public deleted: boolean;

        /** MomentPush deletedPostId. */
        public deletedPostId: (number|Long);

        /**
         * Creates a new MomentPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentPush instance
         */
        public static create(properties?: proto.IMomentPush): proto.MomentPush;

        /**
         * Encodes the specified MomentPush message. Does not implicitly {@link proto.MomentPush.verify|verify} messages.
         * @param message MomentPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentPush message, length delimited. Does not implicitly {@link proto.MomentPush.verify|verify} messages.
         * @param message MomentPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentPush;

        /**
         * Decodes a MomentPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentPush;

        /**
         * Verifies a MomentPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentPush
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentPush;

        /**
         * Creates a plain object from a MomentPush message. Also converts values to other types if specified.
         * @param message MomentPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendItem. */
    interface IFriendItem {

        /** FriendItem playerId */
        playerId?: (number|Long|null);

        /** FriendItem username */
        username?: (string|null);

        /** FriendItem groupName */
        groupName?: (string|null);

        /** FriendItem online */
        online?: (boolean|null);

        /** FriendItem gameId */
        gameId?: (string|null);

        /** FriendItem addedAt */
        addedAt?: (number|Long|null);
    }

    /** Represents a FriendItem. */
    class FriendItem implements IFriendItem {

        /**
         * Constructs a new FriendItem.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendItem);

        /** FriendItem playerId. */
        public playerId: (number|Long);

        /** FriendItem username. */
        public username: string;

        /** FriendItem groupName. */
        public groupName: string;

        /** FriendItem online. */
        public online: boolean;

        /** FriendItem gameId. */
        public gameId: string;

        /** FriendItem addedAt. */
        public addedAt: (number|Long);

        /**
         * Creates a new FriendItem instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendItem instance
         */
        public static create(properties?: proto.IFriendItem): proto.FriendItem;

        /**
         * Encodes the specified FriendItem message. Does not implicitly {@link proto.FriendItem.verify|verify} messages.
         * @param message FriendItem message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendItem, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendItem message, length delimited. Does not implicitly {@link proto.FriendItem.verify|verify} messages.
         * @param message FriendItem message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendItem, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendItem message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendItem
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendItem;

        /**
         * Decodes a FriendItem message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendItem
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendItem;

        /**
         * Verifies a FriendItem message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendItem message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendItem
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendItem;

        /**
         * Creates a plain object from a FriendItem message. Also converts values to other types if specified.
         * @param message FriendItem
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendItem, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendItem to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendItem
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a FriendApplyItem. */
    interface IFriendApplyItem {

        /** FriendApplyItem fromPlayerId */
        fromPlayerId?: (number|Long|null);

        /** FriendApplyItem fromUsername */
        fromUsername?: (string|null);

        /** FriendApplyItem toPlayerId */
        toPlayerId?: (number|Long|null);

        /** FriendApplyItem toUsername */
        toUsername?: (string|null);

        /** FriendApplyItem remark */
        remark?: (string|null);

        /** FriendApplyItem createdAt */
        createdAt?: (number|Long|null);
    }

    /** Represents a FriendApplyItem. */
    class FriendApplyItem implements IFriendApplyItem {

        /**
         * Constructs a new FriendApplyItem.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IFriendApplyItem);

        /** FriendApplyItem fromPlayerId. */
        public fromPlayerId: (number|Long);

        /** FriendApplyItem fromUsername. */
        public fromUsername: string;

        /** FriendApplyItem toPlayerId. */
        public toPlayerId: (number|Long);

        /** FriendApplyItem toUsername. */
        public toUsername: string;

        /** FriendApplyItem remark. */
        public remark: string;

        /** FriendApplyItem createdAt. */
        public createdAt: (number|Long);

        /**
         * Creates a new FriendApplyItem instance using the specified properties.
         * @param [properties] Properties to set
         * @returns FriendApplyItem instance
         */
        public static create(properties?: proto.IFriendApplyItem): proto.FriendApplyItem;

        /**
         * Encodes the specified FriendApplyItem message. Does not implicitly {@link proto.FriendApplyItem.verify|verify} messages.
         * @param message FriendApplyItem message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IFriendApplyItem, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified FriendApplyItem message, length delimited. Does not implicitly {@link proto.FriendApplyItem.verify|verify} messages.
         * @param message FriendApplyItem message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IFriendApplyItem, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a FriendApplyItem message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns FriendApplyItem
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.FriendApplyItem;

        /**
         * Decodes a FriendApplyItem message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns FriendApplyItem
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.FriendApplyItem;

        /**
         * Verifies a FriendApplyItem message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a FriendApplyItem message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns FriendApplyItem
         */
        public static fromObject(object: { [k: string]: any }): proto.FriendApplyItem;

        /**
         * Creates a plain object from a FriendApplyItem message. Also converts values to other types if specified.
         * @param message FriendApplyItem
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.FriendApplyItem, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this FriendApplyItem to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for FriendApplyItem
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentComment. */
    interface IMomentComment {

        /** MomentComment commentId */
        commentId?: (string|null);

        /** MomentComment playerId */
        playerId?: (number|Long|null);

        /** MomentComment username */
        username?: (string|null);

        /** MomentComment content */
        content?: (string|null);

        /** MomentComment createdAt */
        createdAt?: (number|Long|null);
    }

    /** Represents a MomentComment. */
    class MomentComment implements IMomentComment {

        /**
         * Constructs a new MomentComment.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentComment);

        /** MomentComment commentId. */
        public commentId: string;

        /** MomentComment playerId. */
        public playerId: (number|Long);

        /** MomentComment username. */
        public username: string;

        /** MomentComment content. */
        public content: string;

        /** MomentComment createdAt. */
        public createdAt: (number|Long);

        /**
         * Creates a new MomentComment instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentComment instance
         */
        public static create(properties?: proto.IMomentComment): proto.MomentComment;

        /**
         * Encodes the specified MomentComment message. Does not implicitly {@link proto.MomentComment.verify|verify} messages.
         * @param message MomentComment message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentComment, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentComment message, length delimited. Does not implicitly {@link proto.MomentComment.verify|verify} messages.
         * @param message MomentComment message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentComment, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentComment message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentComment
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentComment;

        /**
         * Decodes a MomentComment message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentComment
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentComment;

        /**
         * Verifies a MomentComment message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentComment message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentComment
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentComment;

        /**
         * Creates a plain object from a MomentComment message. Also converts values to other types if specified.
         * @param message MomentComment
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentComment, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentComment to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentComment
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a MomentPost. */
    interface IMomentPost {

        /** MomentPost postId */
        postId?: (number|Long|null);

        /** MomentPost authorPlayerId */
        authorPlayerId?: (number|Long|null);

        /** MomentPost authorUsername */
        authorUsername?: (string|null);

        /** MomentPost content */
        content?: (string|null);

        /** MomentPost createdAt */
        createdAt?: (number|Long|null);

        /** MomentPost likedUsernames */
        likedUsernames?: (string[]|null);

        /** MomentPost comments */
        comments?: (proto.IMomentComment[]|null);

        /** MomentPost likedPlayerIds */
        likedPlayerIds?: ((number|Long)[]|null);
    }

    /** Represents a MomentPost. */
    class MomentPost implements IMomentPost {

        /**
         * Constructs a new MomentPost.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IMomentPost);

        /** MomentPost postId. */
        public postId: (number|Long);

        /** MomentPost authorPlayerId. */
        public authorPlayerId: (number|Long);

        /** MomentPost authorUsername. */
        public authorUsername: string;

        /** MomentPost content. */
        public content: string;

        /** MomentPost createdAt. */
        public createdAt: (number|Long);

        /** MomentPost likedUsernames. */
        public likedUsernames: string[];

        /** MomentPost comments. */
        public comments: proto.IMomentComment[];

        /** MomentPost likedPlayerIds. */
        public likedPlayerIds: (number|Long)[];

        /**
         * Creates a new MomentPost instance using the specified properties.
         * @param [properties] Properties to set
         * @returns MomentPost instance
         */
        public static create(properties?: proto.IMomentPost): proto.MomentPost;

        /**
         * Encodes the specified MomentPost message. Does not implicitly {@link proto.MomentPost.verify|verify} messages.
         * @param message MomentPost message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IMomentPost, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified MomentPost message, length delimited. Does not implicitly {@link proto.MomentPost.verify|verify} messages.
         * @param message MomentPost message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IMomentPost, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a MomentPost message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns MomentPost
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.MomentPost;

        /**
         * Decodes a MomentPost message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns MomentPost
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.MomentPost;

        /**
         * Verifies a MomentPost message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a MomentPost message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns MomentPost
         */
        public static fromObject(object: { [k: string]: any }): proto.MomentPost;

        /**
         * Creates a plain object from a MomentPost message. Also converts values to other types if specified.
         * @param message MomentPost
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.MomentPost, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this MomentPost to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for MomentPost
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a HeartBeatReq. */
    interface IHeartBeatReq {

        /** HeartBeatReq clientTime */
        clientTime?: (number|Long|null);
    }

    /** Represents a HeartBeatReq. */
    class HeartBeatReq implements IHeartBeatReq {

        /**
         * Constructs a new HeartBeatReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IHeartBeatReq);

        /** HeartBeatReq clientTime. */
        public clientTime: (number|Long);

        /**
         * Creates a new HeartBeatReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns HeartBeatReq instance
         */
        public static create(properties?: proto.IHeartBeatReq): proto.HeartBeatReq;

        /**
         * Encodes the specified HeartBeatReq message. Does not implicitly {@link proto.HeartBeatReq.verify|verify} messages.
         * @param message HeartBeatReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IHeartBeatReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified HeartBeatReq message, length delimited. Does not implicitly {@link proto.HeartBeatReq.verify|verify} messages.
         * @param message HeartBeatReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IHeartBeatReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a HeartBeatReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns HeartBeatReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.HeartBeatReq;

        /**
         * Decodes a HeartBeatReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns HeartBeatReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.HeartBeatReq;

        /**
         * Verifies a HeartBeatReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a HeartBeatReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns HeartBeatReq
         */
        public static fromObject(object: { [k: string]: any }): proto.HeartBeatReq;

        /**
         * Creates a plain object from a HeartBeatReq message. Also converts values to other types if specified.
         * @param message HeartBeatReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.HeartBeatReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this HeartBeatReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for HeartBeatReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a HeartBeatResp. */
    interface IHeartBeatResp {

        /** HeartBeatResp clientTime */
        clientTime?: (number|Long|null);

        /** HeartBeatResp serverTime */
        serverTime?: (number|Long|null);
    }

    /** Represents a HeartBeatResp. */
    class HeartBeatResp implements IHeartBeatResp {

        /**
         * Constructs a new HeartBeatResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IHeartBeatResp);

        /** HeartBeatResp clientTime. */
        public clientTime: (number|Long);

        /** HeartBeatResp serverTime. */
        public serverTime: (number|Long);

        /**
         * Creates a new HeartBeatResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns HeartBeatResp instance
         */
        public static create(properties?: proto.IHeartBeatResp): proto.HeartBeatResp;

        /**
         * Encodes the specified HeartBeatResp message. Does not implicitly {@link proto.HeartBeatResp.verify|verify} messages.
         * @param message HeartBeatResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IHeartBeatResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified HeartBeatResp message, length delimited. Does not implicitly {@link proto.HeartBeatResp.verify|verify} messages.
         * @param message HeartBeatResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IHeartBeatResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a HeartBeatResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns HeartBeatResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.HeartBeatResp;

        /**
         * Decodes a HeartBeatResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns HeartBeatResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.HeartBeatResp;

        /**
         * Verifies a HeartBeatResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a HeartBeatResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns HeartBeatResp
         */
        public static fromObject(object: { [k: string]: any }): proto.HeartBeatResp;

        /**
         * Creates a plain object from a HeartBeatResp message. Also converts values to other types if specified.
         * @param message HeartBeatResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.HeartBeatResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this HeartBeatResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for HeartBeatResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a LoginReq. */
    interface ILoginReq {

        /** LoginReq loginType */
        loginType?: (proto.LoginType|null);

        /** LoginReq loginName */
        loginName?: (string|null);

        /** LoginReq token */
        token?: (string|null);
    }

    /** Represents a LoginReq. */
    class LoginReq implements ILoginReq {

        /**
         * Constructs a new LoginReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ILoginReq);

        /** LoginReq loginType. */
        public loginType: proto.LoginType;

        /** LoginReq loginName. */
        public loginName: string;

        /** LoginReq token. */
        public token: string;

        /**
         * Creates a new LoginReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns LoginReq instance
         */
        public static create(properties?: proto.ILoginReq): proto.LoginReq;

        /**
         * Encodes the specified LoginReq message. Does not implicitly {@link proto.LoginReq.verify|verify} messages.
         * @param message LoginReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ILoginReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified LoginReq message, length delimited. Does not implicitly {@link proto.LoginReq.verify|verify} messages.
         * @param message LoginReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ILoginReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a LoginReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns LoginReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.LoginReq;

        /**
         * Decodes a LoginReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns LoginReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.LoginReq;

        /**
         * Verifies a LoginReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a LoginReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns LoginReq
         */
        public static fromObject(object: { [k: string]: any }): proto.LoginReq;

        /**
         * Creates a plain object from a LoginReq message. Also converts values to other types if specified.
         * @param message LoginReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.LoginReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this LoginReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for LoginReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a LoginResp. */
    interface ILoginResp {

        /** LoginResp code */
        code?: (proto.ErrorCode|null);

        /** LoginResp message */
        message?: (string|null);

        /** LoginResp self */
        self?: (proto.IPlayerBrief|null);

        /** LoginResp rooms */
        rooms?: (proto.IRoomBrief[]|null);

        /** LoginResp onlinePlayers */
        onlinePlayers?: (proto.IPlayerBrief[]|null);

        /** LoginResp lobbyHistory */
        lobbyHistory?: (proto.IChatMessage[]|null);

        /** LoginResp lobbyMembers */
        lobbyMembers?: (proto.IPlayerBrief[]|null);

        /** LoginResp accountId */
        accountId?: (string|null);

        /** LoginResp recentPrivatePeers */
        recentPrivatePeers?: (string[]|null);
    }

    /** Represents a LoginResp. */
    class LoginResp implements ILoginResp {

        /**
         * Constructs a new LoginResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ILoginResp);

        /** LoginResp code. */
        public code: proto.ErrorCode;

        /** LoginResp message. */
        public message: string;

        /** LoginResp self. */
        public self?: (proto.IPlayerBrief|null);

        /** LoginResp rooms. */
        public rooms: proto.IRoomBrief[];

        /** LoginResp onlinePlayers. */
        public onlinePlayers: proto.IPlayerBrief[];

        /** LoginResp lobbyHistory. */
        public lobbyHistory: proto.IChatMessage[];

        /** LoginResp lobbyMembers. */
        public lobbyMembers: proto.IPlayerBrief[];

        /** LoginResp accountId. */
        public accountId: string;

        /** LoginResp recentPrivatePeers. */
        public recentPrivatePeers: string[];

        /**
         * Creates a new LoginResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns LoginResp instance
         */
        public static create(properties?: proto.ILoginResp): proto.LoginResp;

        /**
         * Encodes the specified LoginResp message. Does not implicitly {@link proto.LoginResp.verify|verify} messages.
         * @param message LoginResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ILoginResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified LoginResp message, length delimited. Does not implicitly {@link proto.LoginResp.verify|verify} messages.
         * @param message LoginResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ILoginResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a LoginResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns LoginResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.LoginResp;

        /**
         * Decodes a LoginResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns LoginResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.LoginResp;

        /**
         * Verifies a LoginResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a LoginResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns LoginResp
         */
        public static fromObject(object: { [k: string]: any }): proto.LoginResp;

        /**
         * Creates a plain object from a LoginResp message. Also converts values to other types if specified.
         * @param message LoginResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.LoginResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this LoginResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for LoginResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a LogoutReq. */
    interface ILogoutReq {
    }

    /** Represents a LogoutReq. */
    class LogoutReq implements ILogoutReq {

        /**
         * Constructs a new LogoutReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ILogoutReq);

        /**
         * Creates a new LogoutReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns LogoutReq instance
         */
        public static create(properties?: proto.ILogoutReq): proto.LogoutReq;

        /**
         * Encodes the specified LogoutReq message. Does not implicitly {@link proto.LogoutReq.verify|verify} messages.
         * @param message LogoutReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ILogoutReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified LogoutReq message, length delimited. Does not implicitly {@link proto.LogoutReq.verify|verify} messages.
         * @param message LogoutReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ILogoutReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a LogoutReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns LogoutReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.LogoutReq;

        /**
         * Decodes a LogoutReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns LogoutReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.LogoutReq;

        /**
         * Verifies a LogoutReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a LogoutReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns LogoutReq
         */
        public static fromObject(object: { [k: string]: any }): proto.LogoutReq;

        /**
         * Creates a plain object from a LogoutReq message. Also converts values to other types if specified.
         * @param message LogoutReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.LogoutReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this LogoutReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for LogoutReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a LogoutResp. */
    interface ILogoutResp {

        /** LogoutResp code */
        code?: (proto.ErrorCode|null);

        /** LogoutResp message */
        message?: (string|null);
    }

    /** Represents a LogoutResp. */
    class LogoutResp implements ILogoutResp {

        /**
         * Constructs a new LogoutResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.ILogoutResp);

        /** LogoutResp code. */
        public code: proto.ErrorCode;

        /** LogoutResp message. */
        public message: string;

        /**
         * Creates a new LogoutResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns LogoutResp instance
         */
        public static create(properties?: proto.ILogoutResp): proto.LogoutResp;

        /**
         * Encodes the specified LogoutResp message. Does not implicitly {@link proto.LogoutResp.verify|verify} messages.
         * @param message LogoutResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.ILogoutResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified LogoutResp message, length delimited. Does not implicitly {@link proto.LogoutResp.verify|verify} messages.
         * @param message LogoutResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.ILogoutResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a LogoutResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns LogoutResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.LogoutResp;

        /**
         * Decodes a LogoutResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns LogoutResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.LogoutResp;

        /**
         * Verifies a LogoutResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a LogoutResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns LogoutResp
         */
        public static fromObject(object: { [k: string]: any }): proto.LogoutResp;

        /**
         * Creates a plain object from a LogoutResp message. Also converts values to other types if specified.
         * @param message LogoutResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.LogoutResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this LogoutResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for LogoutResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of an AccountLogoutPush. */
    interface IAccountLogoutPush {

        /** AccountLogoutPush reason */
        reason?: (proto.LogoutReason|null);

        /** AccountLogoutPush message */
        message?: (string|null);
    }

    /** Represents an AccountLogoutPush. */
    class AccountLogoutPush implements IAccountLogoutPush {

        /**
         * Constructs a new AccountLogoutPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IAccountLogoutPush);

        /** AccountLogoutPush reason. */
        public reason: proto.LogoutReason;

        /** AccountLogoutPush message. */
        public message: string;

        /**
         * Creates a new AccountLogoutPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns AccountLogoutPush instance
         */
        public static create(properties?: proto.IAccountLogoutPush): proto.AccountLogoutPush;

        /**
         * Encodes the specified AccountLogoutPush message. Does not implicitly {@link proto.AccountLogoutPush.verify|verify} messages.
         * @param message AccountLogoutPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IAccountLogoutPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified AccountLogoutPush message, length delimited. Does not implicitly {@link proto.AccountLogoutPush.verify|verify} messages.
         * @param message AccountLogoutPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IAccountLogoutPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes an AccountLogoutPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns AccountLogoutPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.AccountLogoutPush;

        /**
         * Decodes an AccountLogoutPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns AccountLogoutPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.AccountLogoutPush;

        /**
         * Verifies an AccountLogoutPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates an AccountLogoutPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns AccountLogoutPush
         */
        public static fromObject(object: { [k: string]: any }): proto.AccountLogoutPush;

        /**
         * Creates a plain object from an AccountLogoutPush message. Also converts values to other types if specified.
         * @param message AccountLogoutPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.AccountLogoutPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this AccountLogoutPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for AccountLogoutPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a PlayerOnlinePush. */
    interface IPlayerOnlinePush {

        /** PlayerOnlinePush player */
        player?: (proto.IPlayerBrief|null);

        /** PlayerOnlinePush online */
        online?: (boolean|null);
    }

    /** Represents a PlayerOnlinePush. */
    class PlayerOnlinePush implements IPlayerOnlinePush {

        /**
         * Constructs a new PlayerOnlinePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IPlayerOnlinePush);

        /** PlayerOnlinePush player. */
        public player?: (proto.IPlayerBrief|null);

        /** PlayerOnlinePush online. */
        public online: boolean;

        /**
         * Creates a new PlayerOnlinePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns PlayerOnlinePush instance
         */
        public static create(properties?: proto.IPlayerOnlinePush): proto.PlayerOnlinePush;

        /**
         * Encodes the specified PlayerOnlinePush message. Does not implicitly {@link proto.PlayerOnlinePush.verify|verify} messages.
         * @param message PlayerOnlinePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IPlayerOnlinePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified PlayerOnlinePush message, length delimited. Does not implicitly {@link proto.PlayerOnlinePush.verify|verify} messages.
         * @param message PlayerOnlinePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IPlayerOnlinePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a PlayerOnlinePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns PlayerOnlinePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.PlayerOnlinePush;

        /**
         * Decodes a PlayerOnlinePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns PlayerOnlinePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.PlayerOnlinePush;

        /**
         * Verifies a PlayerOnlinePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a PlayerOnlinePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns PlayerOnlinePush
         */
        public static fromObject(object: { [k: string]: any }): proto.PlayerOnlinePush;

        /**
         * Creates a plain object from a PlayerOnlinePush message. Also converts values to other types if specified.
         * @param message PlayerOnlinePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.PlayerOnlinePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this PlayerOnlinePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for PlayerOnlinePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** LogoutReason enum. */
    enum LogoutReason {
        LogoutUnknown = 0,
        LogoutDuplicateConflict = 1,
        LogoutServerUnavailable = 2,
        LogoutSystemKick = 3
    }

    /** Properties of a RoomListReq. */
    interface IRoomListReq {
    }

    /** Represents a RoomListReq. */
    class RoomListReq implements IRoomListReq {

        /**
         * Constructs a new RoomListReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomListReq);

        /**
         * Creates a new RoomListReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomListReq instance
         */
        public static create(properties?: proto.IRoomListReq): proto.RoomListReq;

        /**
         * Encodes the specified RoomListReq message. Does not implicitly {@link proto.RoomListReq.verify|verify} messages.
         * @param message RoomListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomListReq message, length delimited. Does not implicitly {@link proto.RoomListReq.verify|verify} messages.
         * @param message RoomListReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomListReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomListReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomListReq;

        /**
         * Decodes a RoomListReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomListReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomListReq;

        /**
         * Verifies a RoomListReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomListReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomListReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomListReq;

        /**
         * Creates a plain object from a RoomListReq message. Also converts values to other types if specified.
         * @param message RoomListReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomListReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomListReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomListReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomListResp. */
    interface IRoomListResp {

        /** RoomListResp code */
        code?: (proto.ErrorCode|null);

        /** RoomListResp message */
        message?: (string|null);

        /** RoomListResp rooms */
        rooms?: (proto.IRoomBrief[]|null);
    }

    /** Represents a RoomListResp. */
    class RoomListResp implements IRoomListResp {

        /**
         * Constructs a new RoomListResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomListResp);

        /** RoomListResp code. */
        public code: proto.ErrorCode;

        /** RoomListResp message. */
        public message: string;

        /** RoomListResp rooms. */
        public rooms: proto.IRoomBrief[];

        /**
         * Creates a new RoomListResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomListResp instance
         */
        public static create(properties?: proto.IRoomListResp): proto.RoomListResp;

        /**
         * Encodes the specified RoomListResp message. Does not implicitly {@link proto.RoomListResp.verify|verify} messages.
         * @param message RoomListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomListResp message, length delimited. Does not implicitly {@link proto.RoomListResp.verify|verify} messages.
         * @param message RoomListResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomListResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomListResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomListResp;

        /**
         * Decodes a RoomListResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomListResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomListResp;

        /**
         * Verifies a RoomListResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomListResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomListResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomListResp;

        /**
         * Creates a plain object from a RoomListResp message. Also converts values to other types if specified.
         * @param message RoomListResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomListResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomListResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomListResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomCreateReq. */
    interface IRoomCreateReq {

        /** RoomCreateReq roomName */
        roomName?: (string|null);
    }

    /** Represents a RoomCreateReq. */
    class RoomCreateReq implements IRoomCreateReq {

        /**
         * Constructs a new RoomCreateReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomCreateReq);

        /** RoomCreateReq roomName. */
        public roomName: string;

        /**
         * Creates a new RoomCreateReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomCreateReq instance
         */
        public static create(properties?: proto.IRoomCreateReq): proto.RoomCreateReq;

        /**
         * Encodes the specified RoomCreateReq message. Does not implicitly {@link proto.RoomCreateReq.verify|verify} messages.
         * @param message RoomCreateReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomCreateReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomCreateReq message, length delimited. Does not implicitly {@link proto.RoomCreateReq.verify|verify} messages.
         * @param message RoomCreateReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomCreateReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomCreateReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomCreateReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomCreateReq;

        /**
         * Decodes a RoomCreateReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomCreateReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomCreateReq;

        /**
         * Verifies a RoomCreateReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomCreateReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomCreateReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomCreateReq;

        /**
         * Creates a plain object from a RoomCreateReq message. Also converts values to other types if specified.
         * @param message RoomCreateReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomCreateReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomCreateReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomCreateReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomCreateResp. */
    interface IRoomCreateResp {

        /** RoomCreateResp code */
        code?: (proto.ErrorCode|null);

        /** RoomCreateResp message */
        message?: (string|null);

        /** RoomCreateResp room */
        room?: (proto.IRoomBrief|null);

        /** RoomCreateResp members */
        members?: (proto.IPlayerBrief[]|null);

        /** RoomCreateResp history */
        history?: (proto.IChatMessage[]|null);

        /** RoomCreateResp detailedMembers */
        detailedMembers?: (proto.IRoomMemberBrief[]|null);
    }

    /** Represents a RoomCreateResp. */
    class RoomCreateResp implements IRoomCreateResp {

        /**
         * Constructs a new RoomCreateResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomCreateResp);

        /** RoomCreateResp code. */
        public code: proto.ErrorCode;

        /** RoomCreateResp message. */
        public message: string;

        /** RoomCreateResp room. */
        public room?: (proto.IRoomBrief|null);

        /** RoomCreateResp members. */
        public members: proto.IPlayerBrief[];

        /** RoomCreateResp history. */
        public history: proto.IChatMessage[];

        /** RoomCreateResp detailedMembers. */
        public detailedMembers: proto.IRoomMemberBrief[];

        /**
         * Creates a new RoomCreateResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomCreateResp instance
         */
        public static create(properties?: proto.IRoomCreateResp): proto.RoomCreateResp;

        /**
         * Encodes the specified RoomCreateResp message. Does not implicitly {@link proto.RoomCreateResp.verify|verify} messages.
         * @param message RoomCreateResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomCreateResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomCreateResp message, length delimited. Does not implicitly {@link proto.RoomCreateResp.verify|verify} messages.
         * @param message RoomCreateResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomCreateResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomCreateResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomCreateResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomCreateResp;

        /**
         * Decodes a RoomCreateResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomCreateResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomCreateResp;

        /**
         * Verifies a RoomCreateResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomCreateResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomCreateResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomCreateResp;

        /**
         * Creates a plain object from a RoomCreateResp message. Also converts values to other types if specified.
         * @param message RoomCreateResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomCreateResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomCreateResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomCreateResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomJoinReq. */
    interface IRoomJoinReq {

        /** RoomJoinReq roomId */
        roomId?: (number|Long|null);
    }

    /** Represents a RoomJoinReq. */
    class RoomJoinReq implements IRoomJoinReq {

        /**
         * Constructs a new RoomJoinReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomJoinReq);

        /** RoomJoinReq roomId. */
        public roomId: (number|Long);

        /**
         * Creates a new RoomJoinReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomJoinReq instance
         */
        public static create(properties?: proto.IRoomJoinReq): proto.RoomJoinReq;

        /**
         * Encodes the specified RoomJoinReq message. Does not implicitly {@link proto.RoomJoinReq.verify|verify} messages.
         * @param message RoomJoinReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomJoinReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomJoinReq message, length delimited. Does not implicitly {@link proto.RoomJoinReq.verify|verify} messages.
         * @param message RoomJoinReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomJoinReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomJoinReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomJoinReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomJoinReq;

        /**
         * Decodes a RoomJoinReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomJoinReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomJoinReq;

        /**
         * Verifies a RoomJoinReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomJoinReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomJoinReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomJoinReq;

        /**
         * Creates a plain object from a RoomJoinReq message. Also converts values to other types if specified.
         * @param message RoomJoinReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomJoinReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomJoinReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomJoinReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomJoinResp. */
    interface IRoomJoinResp {

        /** RoomJoinResp code */
        code?: (proto.ErrorCode|null);

        /** RoomJoinResp message */
        message?: (string|null);

        /** RoomJoinResp room */
        room?: (proto.IRoomBrief|null);

        /** RoomJoinResp members */
        members?: (proto.IPlayerBrief[]|null);

        /** RoomJoinResp history */
        history?: (proto.IChatMessage[]|null);

        /** RoomJoinResp detailedMembers */
        detailedMembers?: (proto.IRoomMemberBrief[]|null);
    }

    /** Represents a RoomJoinResp. */
    class RoomJoinResp implements IRoomJoinResp {

        /**
         * Constructs a new RoomJoinResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomJoinResp);

        /** RoomJoinResp code. */
        public code: proto.ErrorCode;

        /** RoomJoinResp message. */
        public message: string;

        /** RoomJoinResp room. */
        public room?: (proto.IRoomBrief|null);

        /** RoomJoinResp members. */
        public members: proto.IPlayerBrief[];

        /** RoomJoinResp history. */
        public history: proto.IChatMessage[];

        /** RoomJoinResp detailedMembers. */
        public detailedMembers: proto.IRoomMemberBrief[];

        /**
         * Creates a new RoomJoinResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomJoinResp instance
         */
        public static create(properties?: proto.IRoomJoinResp): proto.RoomJoinResp;

        /**
         * Encodes the specified RoomJoinResp message. Does not implicitly {@link proto.RoomJoinResp.verify|verify} messages.
         * @param message RoomJoinResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomJoinResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomJoinResp message, length delimited. Does not implicitly {@link proto.RoomJoinResp.verify|verify} messages.
         * @param message RoomJoinResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomJoinResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomJoinResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomJoinResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomJoinResp;

        /**
         * Decodes a RoomJoinResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomJoinResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomJoinResp;

        /**
         * Verifies a RoomJoinResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomJoinResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomJoinResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomJoinResp;

        /**
         * Creates a plain object from a RoomJoinResp message. Also converts values to other types if specified.
         * @param message RoomJoinResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomJoinResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomJoinResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomJoinResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomLeaveReq. */
    interface IRoomLeaveReq {

        /** RoomLeaveReq roomId */
        roomId?: (number|Long|null);
    }

    /** Represents a RoomLeaveReq. */
    class RoomLeaveReq implements IRoomLeaveReq {

        /**
         * Constructs a new RoomLeaveReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomLeaveReq);

        /** RoomLeaveReq roomId. */
        public roomId: (number|Long);

        /**
         * Creates a new RoomLeaveReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomLeaveReq instance
         */
        public static create(properties?: proto.IRoomLeaveReq): proto.RoomLeaveReq;

        /**
         * Encodes the specified RoomLeaveReq message. Does not implicitly {@link proto.RoomLeaveReq.verify|verify} messages.
         * @param message RoomLeaveReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomLeaveReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomLeaveReq message, length delimited. Does not implicitly {@link proto.RoomLeaveReq.verify|verify} messages.
         * @param message RoomLeaveReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomLeaveReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomLeaveReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomLeaveReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomLeaveReq;

        /**
         * Decodes a RoomLeaveReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomLeaveReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomLeaveReq;

        /**
         * Verifies a RoomLeaveReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomLeaveReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomLeaveReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomLeaveReq;

        /**
         * Creates a plain object from a RoomLeaveReq message. Also converts values to other types if specified.
         * @param message RoomLeaveReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomLeaveReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomLeaveReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomLeaveReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomLeaveResp. */
    interface IRoomLeaveResp {

        /** RoomLeaveResp code */
        code?: (proto.ErrorCode|null);

        /** RoomLeaveResp message */
        message?: (string|null);

        /** RoomLeaveResp roomId */
        roomId?: (number|Long|null);
    }

    /** Represents a RoomLeaveResp. */
    class RoomLeaveResp implements IRoomLeaveResp {

        /**
         * Constructs a new RoomLeaveResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomLeaveResp);

        /** RoomLeaveResp code. */
        public code: proto.ErrorCode;

        /** RoomLeaveResp message. */
        public message: string;

        /** RoomLeaveResp roomId. */
        public roomId: (number|Long);

        /**
         * Creates a new RoomLeaveResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomLeaveResp instance
         */
        public static create(properties?: proto.IRoomLeaveResp): proto.RoomLeaveResp;

        /**
         * Encodes the specified RoomLeaveResp message. Does not implicitly {@link proto.RoomLeaveResp.verify|verify} messages.
         * @param message RoomLeaveResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomLeaveResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomLeaveResp message, length delimited. Does not implicitly {@link proto.RoomLeaveResp.verify|verify} messages.
         * @param message RoomLeaveResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomLeaveResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomLeaveResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomLeaveResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomLeaveResp;

        /**
         * Decodes a RoomLeaveResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomLeaveResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomLeaveResp;

        /**
         * Verifies a RoomLeaveResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomLeaveResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomLeaveResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomLeaveResp;

        /**
         * Creates a plain object from a RoomLeaveResp message. Also converts values to other types if specified.
         * @param message RoomLeaveResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomLeaveResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomLeaveResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomLeaveResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomMembersReq. */
    interface IRoomMembersReq {

        /** RoomMembersReq roomId */
        roomId?: (number|Long|null);
    }

    /** Represents a RoomMembersReq. */
    class RoomMembersReq implements IRoomMembersReq {

        /**
         * Constructs a new RoomMembersReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomMembersReq);

        /** RoomMembersReq roomId. */
        public roomId: (number|Long);

        /**
         * Creates a new RoomMembersReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomMembersReq instance
         */
        public static create(properties?: proto.IRoomMembersReq): proto.RoomMembersReq;

        /**
         * Encodes the specified RoomMembersReq message. Does not implicitly {@link proto.RoomMembersReq.verify|verify} messages.
         * @param message RoomMembersReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomMembersReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomMembersReq message, length delimited. Does not implicitly {@link proto.RoomMembersReq.verify|verify} messages.
         * @param message RoomMembersReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomMembersReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomMembersReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomMembersReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomMembersReq;

        /**
         * Decodes a RoomMembersReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomMembersReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomMembersReq;

        /**
         * Verifies a RoomMembersReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomMembersReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomMembersReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomMembersReq;

        /**
         * Creates a plain object from a RoomMembersReq message. Also converts values to other types if specified.
         * @param message RoomMembersReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomMembersReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomMembersReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomMembersReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomMembersResp. */
    interface IRoomMembersResp {

        /** RoomMembersResp code */
        code?: (proto.ErrorCode|null);

        /** RoomMembersResp message */
        message?: (string|null);

        /** RoomMembersResp room */
        room?: (proto.IRoomBrief|null);

        /** RoomMembersResp members */
        members?: (proto.IRoomMemberBrief[]|null);
    }

    /** Represents a RoomMembersResp. */
    class RoomMembersResp implements IRoomMembersResp {

        /**
         * Constructs a new RoomMembersResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomMembersResp);

        /** RoomMembersResp code. */
        public code: proto.ErrorCode;

        /** RoomMembersResp message. */
        public message: string;

        /** RoomMembersResp room. */
        public room?: (proto.IRoomBrief|null);

        /** RoomMembersResp members. */
        public members: proto.IRoomMemberBrief[];

        /**
         * Creates a new RoomMembersResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomMembersResp instance
         */
        public static create(properties?: proto.IRoomMembersResp): proto.RoomMembersResp;

        /**
         * Encodes the specified RoomMembersResp message. Does not implicitly {@link proto.RoomMembersResp.verify|verify} messages.
         * @param message RoomMembersResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomMembersResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomMembersResp message, length delimited. Does not implicitly {@link proto.RoomMembersResp.verify|verify} messages.
         * @param message RoomMembersResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomMembersResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomMembersResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomMembersResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomMembersResp;

        /**
         * Decodes a RoomMembersResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomMembersResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomMembersResp;

        /**
         * Verifies a RoomMembersResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomMembersResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomMembersResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomMembersResp;

        /**
         * Creates a plain object from a RoomMembersResp message. Also converts values to other types if specified.
         * @param message RoomMembersResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomMembersResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomMembersResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomMembersResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomSetRoleReq. */
    interface IRoomSetRoleReq {

        /** RoomSetRoleReq roomId */
        roomId?: (number|Long|null);

        /** RoomSetRoleReq targetPlayerId */
        targetPlayerId?: (number|Long|null);

        /** RoomSetRoleReq role */
        role?: (proto.RoomRole|null);
    }

    /** Represents a RoomSetRoleReq. */
    class RoomSetRoleReq implements IRoomSetRoleReq {

        /**
         * Constructs a new RoomSetRoleReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomSetRoleReq);

        /** RoomSetRoleReq roomId. */
        public roomId: (number|Long);

        /** RoomSetRoleReq targetPlayerId. */
        public targetPlayerId: (number|Long);

        /** RoomSetRoleReq role. */
        public role: proto.RoomRole;

        /**
         * Creates a new RoomSetRoleReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomSetRoleReq instance
         */
        public static create(properties?: proto.IRoomSetRoleReq): proto.RoomSetRoleReq;

        /**
         * Encodes the specified RoomSetRoleReq message. Does not implicitly {@link proto.RoomSetRoleReq.verify|verify} messages.
         * @param message RoomSetRoleReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomSetRoleReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomSetRoleReq message, length delimited. Does not implicitly {@link proto.RoomSetRoleReq.verify|verify} messages.
         * @param message RoomSetRoleReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomSetRoleReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomSetRoleReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomSetRoleReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomSetRoleReq;

        /**
         * Decodes a RoomSetRoleReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomSetRoleReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomSetRoleReq;

        /**
         * Verifies a RoomSetRoleReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomSetRoleReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomSetRoleReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomSetRoleReq;

        /**
         * Creates a plain object from a RoomSetRoleReq message. Also converts values to other types if specified.
         * @param message RoomSetRoleReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomSetRoleReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomSetRoleReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomSetRoleReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomSetRoleResp. */
    interface IRoomSetRoleResp {

        /** RoomSetRoleResp code */
        code?: (proto.ErrorCode|null);

        /** RoomSetRoleResp message */
        message?: (string|null);

        /** RoomSetRoleResp roomId */
        roomId?: (number|Long|null);

        /** RoomSetRoleResp members */
        members?: (proto.IRoomMemberBrief[]|null);
    }

    /** Represents a RoomSetRoleResp. */
    class RoomSetRoleResp implements IRoomSetRoleResp {

        /**
         * Constructs a new RoomSetRoleResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomSetRoleResp);

        /** RoomSetRoleResp code. */
        public code: proto.ErrorCode;

        /** RoomSetRoleResp message. */
        public message: string;

        /** RoomSetRoleResp roomId. */
        public roomId: (number|Long);

        /** RoomSetRoleResp members. */
        public members: proto.IRoomMemberBrief[];

        /**
         * Creates a new RoomSetRoleResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomSetRoleResp instance
         */
        public static create(properties?: proto.IRoomSetRoleResp): proto.RoomSetRoleResp;

        /**
         * Encodes the specified RoomSetRoleResp message. Does not implicitly {@link proto.RoomSetRoleResp.verify|verify} messages.
         * @param message RoomSetRoleResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomSetRoleResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomSetRoleResp message, length delimited. Does not implicitly {@link proto.RoomSetRoleResp.verify|verify} messages.
         * @param message RoomSetRoleResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomSetRoleResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomSetRoleResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomSetRoleResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomSetRoleResp;

        /**
         * Decodes a RoomSetRoleResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomSetRoleResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomSetRoleResp;

        /**
         * Verifies a RoomSetRoleResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomSetRoleResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomSetRoleResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomSetRoleResp;

        /**
         * Creates a plain object from a RoomSetRoleResp message. Also converts values to other types if specified.
         * @param message RoomSetRoleResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomSetRoleResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomSetRoleResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomSetRoleResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomKickReq. */
    interface IRoomKickReq {

        /** RoomKickReq roomId */
        roomId?: (number|Long|null);

        /** RoomKickReq targetPlayerId */
        targetPlayerId?: (number|Long|null);
    }

    /** Represents a RoomKickReq. */
    class RoomKickReq implements IRoomKickReq {

        /**
         * Constructs a new RoomKickReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomKickReq);

        /** RoomKickReq roomId. */
        public roomId: (number|Long);

        /** RoomKickReq targetPlayerId. */
        public targetPlayerId: (number|Long);

        /**
         * Creates a new RoomKickReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomKickReq instance
         */
        public static create(properties?: proto.IRoomKickReq): proto.RoomKickReq;

        /**
         * Encodes the specified RoomKickReq message. Does not implicitly {@link proto.RoomKickReq.verify|verify} messages.
         * @param message RoomKickReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomKickReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomKickReq message, length delimited. Does not implicitly {@link proto.RoomKickReq.verify|verify} messages.
         * @param message RoomKickReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomKickReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomKickReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomKickReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomKickReq;

        /**
         * Decodes a RoomKickReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomKickReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomKickReq;

        /**
         * Verifies a RoomKickReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomKickReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomKickReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomKickReq;

        /**
         * Creates a plain object from a RoomKickReq message. Also converts values to other types if specified.
         * @param message RoomKickReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomKickReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomKickReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomKickReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomKickResp. */
    interface IRoomKickResp {

        /** RoomKickResp code */
        code?: (proto.ErrorCode|null);

        /** RoomKickResp message */
        message?: (string|null);

        /** RoomKickResp roomId */
        roomId?: (number|Long|null);

        /** RoomKickResp members */
        members?: (proto.IRoomMemberBrief[]|null);
    }

    /** Represents a RoomKickResp. */
    class RoomKickResp implements IRoomKickResp {

        /**
         * Constructs a new RoomKickResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomKickResp);

        /** RoomKickResp code. */
        public code: proto.ErrorCode;

        /** RoomKickResp message. */
        public message: string;

        /** RoomKickResp roomId. */
        public roomId: (number|Long);

        /** RoomKickResp members. */
        public members: proto.IRoomMemberBrief[];

        /**
         * Creates a new RoomKickResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomKickResp instance
         */
        public static create(properties?: proto.IRoomKickResp): proto.RoomKickResp;

        /**
         * Encodes the specified RoomKickResp message. Does not implicitly {@link proto.RoomKickResp.verify|verify} messages.
         * @param message RoomKickResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomKickResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomKickResp message, length delimited. Does not implicitly {@link proto.RoomKickResp.verify|verify} messages.
         * @param message RoomKickResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomKickResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomKickResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomKickResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomKickResp;

        /**
         * Decodes a RoomKickResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomKickResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomKickResp;

        /**
         * Verifies a RoomKickResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomKickResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomKickResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomKickResp;

        /**
         * Creates a plain object from a RoomKickResp message. Also converts values to other types if specified.
         * @param message RoomKickResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomKickResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomKickResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomKickResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomUpdateNoticeReq. */
    interface IRoomUpdateNoticeReq {

        /** RoomUpdateNoticeReq roomId */
        roomId?: (number|Long|null);

        /** RoomUpdateNoticeReq notice */
        notice?: (string|null);
    }

    /** Represents a RoomUpdateNoticeReq. */
    class RoomUpdateNoticeReq implements IRoomUpdateNoticeReq {

        /**
         * Constructs a new RoomUpdateNoticeReq.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomUpdateNoticeReq);

        /** RoomUpdateNoticeReq roomId. */
        public roomId: (number|Long);

        /** RoomUpdateNoticeReq notice. */
        public notice: string;

        /**
         * Creates a new RoomUpdateNoticeReq instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomUpdateNoticeReq instance
         */
        public static create(properties?: proto.IRoomUpdateNoticeReq): proto.RoomUpdateNoticeReq;

        /**
         * Encodes the specified RoomUpdateNoticeReq message. Does not implicitly {@link proto.RoomUpdateNoticeReq.verify|verify} messages.
         * @param message RoomUpdateNoticeReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomUpdateNoticeReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomUpdateNoticeReq message, length delimited. Does not implicitly {@link proto.RoomUpdateNoticeReq.verify|verify} messages.
         * @param message RoomUpdateNoticeReq message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomUpdateNoticeReq, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomUpdateNoticeReq message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomUpdateNoticeReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomUpdateNoticeReq;

        /**
         * Decodes a RoomUpdateNoticeReq message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomUpdateNoticeReq
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomUpdateNoticeReq;

        /**
         * Verifies a RoomUpdateNoticeReq message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomUpdateNoticeReq message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomUpdateNoticeReq
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomUpdateNoticeReq;

        /**
         * Creates a plain object from a RoomUpdateNoticeReq message. Also converts values to other types if specified.
         * @param message RoomUpdateNoticeReq
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomUpdateNoticeReq, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomUpdateNoticeReq to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomUpdateNoticeReq
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomUpdateNoticeResp. */
    interface IRoomUpdateNoticeResp {

        /** RoomUpdateNoticeResp code */
        code?: (proto.ErrorCode|null);

        /** RoomUpdateNoticeResp message */
        message?: (string|null);

        /** RoomUpdateNoticeResp room */
        room?: (proto.IRoomBrief|null);
    }

    /** Represents a RoomUpdateNoticeResp. */
    class RoomUpdateNoticeResp implements IRoomUpdateNoticeResp {

        /**
         * Constructs a new RoomUpdateNoticeResp.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomUpdateNoticeResp);

        /** RoomUpdateNoticeResp code. */
        public code: proto.ErrorCode;

        /** RoomUpdateNoticeResp message. */
        public message: string;

        /** RoomUpdateNoticeResp room. */
        public room?: (proto.IRoomBrief|null);

        /**
         * Creates a new RoomUpdateNoticeResp instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomUpdateNoticeResp instance
         */
        public static create(properties?: proto.IRoomUpdateNoticeResp): proto.RoomUpdateNoticeResp;

        /**
         * Encodes the specified RoomUpdateNoticeResp message. Does not implicitly {@link proto.RoomUpdateNoticeResp.verify|verify} messages.
         * @param message RoomUpdateNoticeResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomUpdateNoticeResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomUpdateNoticeResp message, length delimited. Does not implicitly {@link proto.RoomUpdateNoticeResp.verify|verify} messages.
         * @param message RoomUpdateNoticeResp message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomUpdateNoticeResp, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomUpdateNoticeResp message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomUpdateNoticeResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomUpdateNoticeResp;

        /**
         * Decodes a RoomUpdateNoticeResp message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomUpdateNoticeResp
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomUpdateNoticeResp;

        /**
         * Verifies a RoomUpdateNoticeResp message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomUpdateNoticeResp message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomUpdateNoticeResp
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomUpdateNoticeResp;

        /**
         * Creates a plain object from a RoomUpdateNoticeResp message. Also converts values to other types if specified.
         * @param message RoomUpdateNoticeResp
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomUpdateNoticeResp, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomUpdateNoticeResp to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomUpdateNoticeResp
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomUpdatePush. */
    interface IRoomUpdatePush {

        /** RoomUpdatePush room */
        room?: (proto.IRoomBrief|null);

        /** RoomUpdatePush deleted */
        deleted?: (boolean|null);
    }

    /** Represents a RoomUpdatePush. */
    class RoomUpdatePush implements IRoomUpdatePush {

        /**
         * Constructs a new RoomUpdatePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomUpdatePush);

        /** RoomUpdatePush room. */
        public room?: (proto.IRoomBrief|null);

        /** RoomUpdatePush deleted. */
        public deleted: boolean;

        /**
         * Creates a new RoomUpdatePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomUpdatePush instance
         */
        public static create(properties?: proto.IRoomUpdatePush): proto.RoomUpdatePush;

        /**
         * Encodes the specified RoomUpdatePush message. Does not implicitly {@link proto.RoomUpdatePush.verify|verify} messages.
         * @param message RoomUpdatePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomUpdatePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomUpdatePush message, length delimited. Does not implicitly {@link proto.RoomUpdatePush.verify|verify} messages.
         * @param message RoomUpdatePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomUpdatePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomUpdatePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomUpdatePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomUpdatePush;

        /**
         * Decodes a RoomUpdatePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomUpdatePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomUpdatePush;

        /**
         * Verifies a RoomUpdatePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomUpdatePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomUpdatePush
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomUpdatePush;

        /**
         * Creates a plain object from a RoomUpdatePush message. Also converts values to other types if specified.
         * @param message RoomUpdatePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomUpdatePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomUpdatePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomUpdatePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomMemberEventPush. */
    interface IRoomMemberEventPush {

        /** RoomMemberEventPush roomId */
        roomId?: (number|Long|null);

        /** RoomMemberEventPush roomName */
        roomName?: (string|null);

        /** RoomMemberEventPush player */
        player?: (proto.IPlayerBrief|null);

        /** RoomMemberEventPush joined */
        joined?: (boolean|null);

        /** RoomMemberEventPush memberCount */
        memberCount?: (number|null);

        /** RoomMemberEventPush systemMessage */
        systemMessage?: (proto.IChatMessage|null);
    }

    /** Represents a RoomMemberEventPush. */
    class RoomMemberEventPush implements IRoomMemberEventPush {

        /**
         * Constructs a new RoomMemberEventPush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomMemberEventPush);

        /** RoomMemberEventPush roomId. */
        public roomId: (number|Long);

        /** RoomMemberEventPush roomName. */
        public roomName: string;

        /** RoomMemberEventPush player. */
        public player?: (proto.IPlayerBrief|null);

        /** RoomMemberEventPush joined. */
        public joined: boolean;

        /** RoomMemberEventPush memberCount. */
        public memberCount: number;

        /** RoomMemberEventPush systemMessage. */
        public systemMessage?: (proto.IChatMessage|null);

        /**
         * Creates a new RoomMemberEventPush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomMemberEventPush instance
         */
        public static create(properties?: proto.IRoomMemberEventPush): proto.RoomMemberEventPush;

        /**
         * Encodes the specified RoomMemberEventPush message. Does not implicitly {@link proto.RoomMemberEventPush.verify|verify} messages.
         * @param message RoomMemberEventPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomMemberEventPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomMemberEventPush message, length delimited. Does not implicitly {@link proto.RoomMemberEventPush.verify|verify} messages.
         * @param message RoomMemberEventPush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomMemberEventPush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomMemberEventPush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomMemberEventPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomMemberEventPush;

        /**
         * Decodes a RoomMemberEventPush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomMemberEventPush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomMemberEventPush;

        /**
         * Verifies a RoomMemberEventPush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomMemberEventPush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomMemberEventPush
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomMemberEventPush;

        /**
         * Creates a plain object from a RoomMemberEventPush message. Also converts values to other types if specified.
         * @param message RoomMemberEventPush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomMemberEventPush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomMemberEventPush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomMemberEventPush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }

    /** Properties of a RoomNoticePush. */
    interface IRoomNoticePush {

        /** RoomNoticePush roomId */
        roomId?: (number|Long|null);

        /** RoomNoticePush notice */
        notice?: (string|null);

        /** RoomNoticePush operatorName */
        operatorName?: (string|null);

        /** RoomNoticePush kickedSelf */
        kickedSelf?: (boolean|null);

        /** RoomNoticePush members */
        members?: (proto.IRoomMemberBrief[]|null);

        /** RoomNoticePush systemMessage */
        systemMessage?: (proto.IChatMessage|null);
    }

    /** Represents a RoomNoticePush. */
    class RoomNoticePush implements IRoomNoticePush {

        /**
         * Constructs a new RoomNoticePush.
         * @param [properties] Properties to set
         */
        constructor(properties?: proto.IRoomNoticePush);

        /** RoomNoticePush roomId. */
        public roomId: (number|Long);

        /** RoomNoticePush notice. */
        public notice: string;

        /** RoomNoticePush operatorName. */
        public operatorName: string;

        /** RoomNoticePush kickedSelf. */
        public kickedSelf: boolean;

        /** RoomNoticePush members. */
        public members: proto.IRoomMemberBrief[];

        /** RoomNoticePush systemMessage. */
        public systemMessage?: (proto.IChatMessage|null);

        /**
         * Creates a new RoomNoticePush instance using the specified properties.
         * @param [properties] Properties to set
         * @returns RoomNoticePush instance
         */
        public static create(properties?: proto.IRoomNoticePush): proto.RoomNoticePush;

        /**
         * Encodes the specified RoomNoticePush message. Does not implicitly {@link proto.RoomNoticePush.verify|verify} messages.
         * @param message RoomNoticePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encode(message: proto.IRoomNoticePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Encodes the specified RoomNoticePush message, length delimited. Does not implicitly {@link proto.RoomNoticePush.verify|verify} messages.
         * @param message RoomNoticePush message or plain object to encode
         * @param [writer] Writer to encode to
         * @returns Writer
         */
        public static encodeDelimited(message: proto.IRoomNoticePush, writer?: $protobuf.Writer): $protobuf.Writer;

        /**
         * Decodes a RoomNoticePush message from the specified reader or buffer.
         * @param reader Reader or buffer to decode from
         * @param [length] Message length if known beforehand
         * @returns RoomNoticePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decode(reader: ($protobuf.Reader|Uint8Array), length?: number): proto.RoomNoticePush;

        /**
         * Decodes a RoomNoticePush message from the specified reader or buffer, length delimited.
         * @param reader Reader or buffer to decode from
         * @returns RoomNoticePush
         * @throws {Error} If the payload is not a reader or valid buffer
         * @throws {$protobuf.util.ProtocolError} If required fields are missing
         */
        public static decodeDelimited(reader: ($protobuf.Reader|Uint8Array)): proto.RoomNoticePush;

        /**
         * Verifies a RoomNoticePush message.
         * @param message Plain object to verify
         * @returns `null` if valid, otherwise the reason why it is not
         */
        public static verify(message: { [k: string]: any }): (string|null);

        /**
         * Creates a RoomNoticePush message from a plain object. Also converts values to their respective internal types.
         * @param object Plain object
         * @returns RoomNoticePush
         */
        public static fromObject(object: { [k: string]: any }): proto.RoomNoticePush;

        /**
         * Creates a plain object from a RoomNoticePush message. Also converts values to other types if specified.
         * @param message RoomNoticePush
         * @param [options] Conversion options
         * @returns Plain object
         */
        public static toObject(message: proto.RoomNoticePush, options?: $protobuf.IConversionOptions): { [k: string]: any };

        /**
         * Converts this RoomNoticePush to JSON.
         * @returns JSON object
         */
        public toJSON(): { [k: string]: any };

        /**
         * Gets the default type url for RoomNoticePush
         * @param [typeUrlPrefix] your custom typeUrlPrefix(default "type.googleapis.com")
         * @returns The default type url
         */
        public static getTypeUrl(typeUrlPrefix?: string): string;
    }
}
