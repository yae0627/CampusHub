package com.campushub.campusbackend.common.exception;

/**
 * 业务错误码枚举。
 */
public enum ErrorCode {
    // 用户相关错误码
    // 令牌
    AUTH_TOKEN_INVALID(40100, "认证令牌非法"),
    AUTH_TOKEN_MISSING(40101, "认证令牌缺失"),
    AUTH_TOKEN_EXPIRED(40102, "认证令牌过期"),
    AUTH_TOKEN_REVOKED(40103, "认证令牌已被登出失效"),

    // 用户状态
    USER_NOT_FOUND(40110, "未找到该用户"),
    USER_LOCKED(40111, "用户已被锁定"),
    USER_BANNED(40112, "该账户已被封禁"),
    USER_ACCESS_DENIED(40113, "无权进行该操作"),

    // 登录
    AUTH_LOGIN_FAILED(40150, "请输入正确的学号或密码"),
    AUTH_LOGIN_INPUT_BLANK(40151, "输入不能为空"),

    // 注册
    AUTH_STUDENT_ID_EXISTS(40152, "账户已存在"),
    AUTH_PASSWORD_MISMATCH(40153, "密码不匹配"),
    AUTH_REGISTER_INPUT_BLANK(40154, "输入不能为空"),
    VALIDATION_STUDENT_ID_FORMAT(40155, "学号格式错误"),
    VALIDATION_PASSWORD_WEAK(40156, "密码不符合要求"),

    // 修改密码
    AUTH_OLD_PASSWORD_INCORRECT(40157, "旧密码错误"),
    AUTH_NEW_PASSWORD_MISMATCH(40158, "新输入的两次密码不匹配"),
    AUTH_PASSWORD_INPUT_BLANK(40159, "输入不能为空"),

    // 账户注销
    USER_HAS_UNFINISHED_ORDERS(40160, "用户存在未完成的订单"),
    USER_HAS_PENDING_DISPUTES(40161, "用户存在未完成的纠纷"),
    AUTH_PASSWORD_VERIFICATION_FAILED(40162, "密码校验失败"),

    // 内容相关错误码
    // 内容状态
    CONTENT_NOT_FOUND(40200, "内容不存在"),
    CONTENT_DELETED(40202, "内容已被删除"),
    CONTENT_ACCESS_DENIED(40201, "无权进行该操作"),
    
    // 内容发布
    CONTENT_TITLE_BLANK(40250, "标题不能为空"),
    CONTENT_TITLE_TOO_LONG(40251, "标题长度不能超过100字符"),
    CONTENT_DESCRIPTION_BLANK(40252, "描述不能为空"),
    CONTENT_DESCRIPTION_TOO_LONG(40253, "描述长度不能超过1000字符"),

    // 需求发布
    DEMAND_LOCATION_BLANK(40260, "位置不能为空"),
    DEMAND_LOCATION_TOO_LONG(40261, "位置长度不能超过100字符"),
    DEMAND_REWARD_NEGATIVE(40262, "金额不能为负数"),
    DEMAND_DEADLINE_PAST(40263, "截止时间必须是未来的时间"),

    // 需求删除
    DEMAND_ALREADY_ASSIGNED(40264, "需求正处于进行中，无法删除"),

    // 评论发布
    COMMENT_CONTENT_BLANK(40270, "评论内容不能为空"),
    COMMENT_CONTENT_TOO_LONG(40271, "评论内容长度不能超过500字符"),

    // 图片相关错误码
    IMAGE_NOT_FOUND(40500, "图片不存在"),
    IMAGE_ACCESS_DENIED(40501, "无权进行该操作"),
    IMAGE_INVALID_TYPE(40502, "图片类型不合法"),
    IMAGE_TOO_LARGE(40503, "图片大小超出限制"),
    IMAGE_BASE64_INVALID(40504, "图片Base64内容非法"),
    IMAGE_STORAGE_ERROR(40505, "图片存储失败"),

    // 信用相关错误码
    CREDIT_NOT_FOUND(40600, "信用记录不存在"),

    // 纠纷相关错误码
    // 纠纷状态
    DISPUTE_NOT_FOUND(40700, "纠纷不存在"),
    DISPUTE_ACCESS_DENIED(40701, "无权进行该操作"),
    DISPUTE_ALREADY_EXISTS(40702, "该订单已存在进行中的纠纷"),

    // 纠纷投票
    DISPUTE_NOT_OPEN(40703, "纠纷不在投票阶段"),
    DISPUTE_PARTY_CANNOT_VOTE(40704, "纠纷当事人不能投票"),
    DISPUTE_ALREADY_VOTED(40705, "您已经投过票了"),
    DISPUTE_VOTE_NOT_FOUND(40706, "未找到投票记录"),

    // 纠纷发起
    DISPUTE_REASON_BLANK(40750, "投诉原因不能为空"),
    DISPUTE_REASON_TOO_LONG(40751, "投诉原因长度不能超过500字符"),
    DISPUTE_ORDER_NOT_VALID(40752, "该订单不允许发起纠纷"),
    DISPUTE_ALREADY_RESOLVED(40707, "纠纷已裁定，无法重复操作"),
    DISPUTE_NOT_ADMIN(40708, "非管理员，无权裁定纠纷"),

    // 订单相关错误码
    // 订单状态
    ORDER_NOT_FOUND(40300, "订单不存在"),
    ORDER_ACCESS_DENIED(40301, "无权进行该操作"),

    // 发起接单请求
    DEMEND_CLOSED(40350, "需求已关闭"),
    DEMEND_ORDER_ALREADY_TAKEN(40351, "需求已被接单"),
    CANNOT_REQUEST_OWN_DEMAND(40352, "无法对自己的需求发起接单请求"),
    
    // 同意请求
    REQUEST_ALREADY_CANCELLED(40353, "接单请求已被取消"),
    
    // 撤销请求
    REQUEST_ALREADY_ACCEPTED(40354, "接单请求已被接受"),

    // 订单完成与取消状态冲突
    ORDER_STATUS_CONFLICT(40355, "订单状态冲突，无法选择完成/取消订单"),
    
    // 乐观锁冲突（并发控制）
    OPTIMISTIC_LOCK_CONFLICT(40356, "并发冲突，资源版本已变更，请重新加载"),
    
    // 双方互评相关错误码
    // 评价状态码
    REVIEW_NOT_FOUND(40400, "评价不存在"),
    REVIEW_ACCESS_DENIED(40401, "无权进行该操作"),
    REVIEW_DELETED(40402, "评价已被删除"),

    // 订单评价
    ORDER_NOT_COMPLETED(40450, "订单未完成，无法评价"),
    ORDER_ALREADY_EVALUATED(40451, "订单已评价，无法重复评价"),
    REVIEW_CONTENT_BLANK(40452, "评价内容不能为空"),
    REVIEW_CONTENT_TOO_LONG(40453, "评价内容长度不能超过500字符"),
    REVIEW_RATING_OUT_OF_RANGE(40454, "评分必须在1到5之间"),

    // 更新删除
    REVIEW_CANNOT_UPDATE(40455, "评价无法修改"),
    REVIEW_CANNOT_DELETE(40456, "评价无法删除"),


    // 举报相关错误码
    // 举报状态
    REPORT_NOT_FOUND(40800, "举报不存在"),
    REPORT_ACCESS_DENIED(40801, "无权处理该举报"),
    REPORT_DUPLICATE(40802, "您已对该目标提交过举报，请等待处理"),
    REPORT_SELF_TARGET(40803, "不能举报自己的内容"),
    REPORT_TARGET_NOT_FOUND(40804, "举报目标不存在"),
    REPORT_ALREADY_HANDLED(40805, "该举报已处理"),
    REPORT_NOT_ADMIN(40806, "非管理员，无权裁定举报"),

    // 举报内容校验
    REPORT_REASON_BLANK(40850, "举报原因不能为空"),
    REPORT_REASON_TOO_LONG(40851, "举报原因长度不能超过500字符"),

    // 通知相关错误码
    NOTIFICATION_NOT_FOUND(40900, "通知不存在"),
    NOTIFICATION_ACCESS_DENIED(40901, "无权操作该通知"),

    // 消息相关错误码
    MESSAGE_NOT_FOUND(41000, "消息不存在"),
    MESSAGE_ACCESS_DENIED(41001, "无权操作该消息"),
    MESSAGE_RECALL_TIMEOUT(41002, "超过撤回时限（2分钟）"),
    MESSAGE_RECALL_NOT_SENDER(41003, "只有发送者才能撤回消息"),
    MESSAGE_ALREADY_RECALLED(41004, "消息已被撤回"),
    MESSAGE_SELF_NOT_ALLOWED(41005, "不能给自己发送消息"),

    // 会话相关错误码
    CONVERSATION_NOT_FOUND(41010, "会话不存在"),
    CONVERSATION_ACCESS_DENIED(41011, "无权操作该会话"),

    // 通用
    VALIDATION_ERROR(40000, "请求参数校验失败"),
    INTERNAL_ERROR(50000, "服务器内部错误");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
