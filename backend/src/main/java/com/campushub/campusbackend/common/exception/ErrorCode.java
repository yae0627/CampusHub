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
    AUTH_OLD_PASSWORD_INCORRECT(40159, "旧密码错误"),
    AUTH_NEW_PASSWORD_MISMATCH(40160, "新输入的两次密码不匹配"),
    AUTH_PASSWORD_INPUT_BLANK(40162, "输入不能为空"),

    // 账户注销
    USER_HAS_UNFINISHED_ORDERS(40159, "用户存在未完成的订单"),
    USER_HAS_PENDING_DISPUTES(40160, "用户存在未完成的纠纷"),
    AUTH_PASSWORD_VERIFICATION_FAILED(40161, "密码校验失败"),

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

    // 订单相关错误码
    // 订单状态
    ORDER_NOT_FOUND(40300, "订单不存在"),
    ORDER_ACCESS_DENIED(40301, "无权进行该操作"),

    // 发起接单请求
    DEMEND_CLOSED(40350, "需求已关闭"),
    DEMEND_ORDER_LIMIT_REACHED(40351, "需求已达接单上限"),
    CANNOT_REQUEST_OWN_DEMAND(40352, "无法对自己的需求发起接单请求"),
    
    // 同意请求
    REQUEST_ALREADY_CANCELLED(40353, "接单请求已被取消"),
    
    // 撤销请求
    REQUEST_ALREADY_ACCEPTED(40354, "接单请求已被接受"),

    // 订单完成与取消状态冲突
    ORDER_STATUS_CONFLICT(40355, "订单状态冲突，无法选择完成/取消订单"),
    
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
