package com.campushub.campusbackend.domain.communication.enums;

/**
 * 消息类型，覆盖用户聊天与系统通知。
 */
public enum MessageType {
    /** 文本消息（用户聊天）。 */
    TEXT,
    /** 订单相关通知。 */
    ORDER_NOTIFICATION,
    /** 信用分变动通知。 */
    CREDIT_NOTIFICATION,
    /** 系统通知。 */
    SYSTEM_NOTIFICATION,
    /** 冲突通知（纠纷和举报相关）。 */
    CONFLICT_NOTIFICATION,
    /** 图片消息（用户聊天）。 */
    IMAGE
}
