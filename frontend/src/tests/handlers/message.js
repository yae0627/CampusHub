import { http } from "msw";
import { store, getCurrentUser } from "./state";

function unauthRes() {
  return new Response(JSON.stringify({ error: "未认证" }), {
    status: 401,
    headers: { "Content-Type": "application/json" },
  });
}

function notFoundRes() {
  return new Response(JSON.stringify({ error: "资源不存在" }), {
    status: 404,
    headers: { "Content-Type": "application/json" },
  });
}

export const messageHandlers = [
  // ── 获取系统通知列表 ──
  http.get("/api/notifications", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const url = new URL(request.url);
    const type = url.searchParams.get("type"); // 通知类型过滤
    const isRead = url.searchParams.get("isRead"); // 已读状态过滤

    // 获取当前用户的所有通知
    let notifications = store.notifications.filter(
      (n) => n.userId === user.userId,
    );

    // 根据类型过滤
    if (type) {
      notifications = notifications.filter((n) => n.type === type);
    }

    // 根据已读状态过滤
    if (isRead !== null && isRead !== undefined) {
      const readStatus = isRead === "true";
      notifications = notifications.filter((n) => n.isRead === readStatus);
    }

    // 按时间倒序排列
    notifications = notifications.sort(
      (a, b) => new Date(b.createdDate) - new Date(a.createdDate),
    );

    return new Response(
      JSON.stringify({
        data: notifications,
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 标记通知已读 ──
  http.patch(
    "/api/notifications/:notificationId/read",
    ({ request, params }) => {
      const user = getCurrentUser(request);
      if (!user) return unauthRes();

      const notificationId = params.notificationId;
      const notification = store.notifications.find(
        (n) => n.notificationId === notificationId,
      );

      if (!notification) {
        return new Response(JSON.stringify({ error: "通知不存在" }), {
          status: 404,
          headers: { "Content-Type": "application/json" },
        });
      }

      if (notification.userId !== user.userId) {
        return new Response(JSON.stringify({ error: "无权限" }), {
          status: 403,
          headers: { "Content-Type": "application/json" },
        });
      }

      notification.isRead = true;

      return new Response(
        JSON.stringify({
          data: notification,
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    },
  ),

  // ── 标记全部通知已读 ──
  http.patch("/api/notifications/read-all", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    store.notifications
      .filter((n) => n.userId === user.userId)
      .forEach((n) => {
        n.isRead = true;
      });

    return new Response(
      JSON.stringify({
        data: { message: "已标记全部通知为已读" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取未读通知数量 ──
  http.get("/api/notifications/unread-count", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const unreadCount = store.notifications.filter(
      (n) => n.userId === user.userId && !n.isRead,
    ).length;

    return new Response(
      JSON.stringify({
        data: { unreadCount },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取会话列表（私聊列表） ──
  http.get("/api/conversations", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const url = new URL(request.url);
    const keyword = url.searchParams.get("keyword") || ""; // 搜索关键词
    const keywordLower = keyword.toLowerCase();

    // 获取当前用户的所有对话
    let conversations = store.conversations.slice();

    // 根据昵称搜索过滤
    if (keyword.trim()) {
      conversations = conversations.filter((conv) =>
        conv.participantName.toLowerCase().includes(keywordLower),
      );
    }

    // 按最后消息时间排序（最新优先）
    conversations = conversations.sort(
      (a, b) => new Date(b.lastMessageTime) - new Date(a.lastMessageTime),
    );

    // 获取参与者详细信息并补充数据，动态计算未读数
    const enrichedConversations = conversations.map((conv) => {
      const participant = store.users.find(
        (u) => u.userId === conv.participantId,
      );

      // 动态计算该对话的未读消息数
      const unreadCount = store.messages.filter(
        (m) =>
          m.conversationId === conv.conversationId &&
          m.status === "UNREAD" &&
          m.senderId !== user.userId,
      ).length;

      return {
        ...conv,
        participantName: participant?.nickname || conv.participantName,
        participantAvatar: participant?.avatarUrl || null,
        unreadCount: unreadCount,
      };
    });

    return new Response(
      JSON.stringify({
        data: enrichedConversations,
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取特定会话的消息 ──
  http.get("/api/conversations/:id/messages", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const id = params.id;
    const url = new URL(request.url);
    const pageSize = parseInt(url.searchParams.get("pageSize") || "20");
    const pageNum = parseInt(url.searchParams.get("pageNum") || "1");

    let conversation, conversationId;

    // 判断 id 是 conversationId 还是 participantId
    if (id.startsWith("conv-")) {
      // 直接使用 conversationId
      conversationId = id;
      conversation = store.conversations.find(
        (c) => c.conversationId === conversationId,
      );
    } else {
      // 使用 participantId，计算对应的 conversationId
      const participantId = id;
      conversationId =
        user.userId < participantId
          ? `conv-${user.userId}-${participantId}`
          : `conv-${participantId}-${user.userId}`;
      conversation = store.conversations.find(
        (c) => c.conversationId === conversationId,
      );
    }

    // 如果会话不存在，返回空消息列表
    if (!conversation) {
      return new Response(
        JSON.stringify({
          data: {
            conversationId,
            participantId: id,
            participantName: "未知用户",
            messages: [],
            total: 0,
            pageNum: 1,
            pageSize: 20,
          },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    }

    // 获取该会话的所有消息
    const allMessages = store.messages
      .filter((m) => m.conversationId === conversationId)
      .sort((a, b) => new Date(a.createdDate) - new Date(b.createdDate));

    // 分页处理
    const start = (pageNum - 1) * pageSize;
    const messages = allMessages.slice(start, start + pageSize);

    // 获取参与者信息
    const participantId = conversation.participantId;
    const participant = store.users.find((u) => u.userId === participantId);

    return new Response(
      JSON.stringify({
        data: {
          conversationId,
          participantId,
          participantName: participant?.nickname || "未知用户",
          participantAvatar: participant?.avatarUrl || null,
          messages,
          total: allMessages.length,
          pageNum,
          pageSize,
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 发送消息 ──
  http.post("/api/messages", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    return request.json().then((body) => {
      const { participantId, content, type = "TEXT" } = body;

      if (!participantId || !content) {
        return new Response(JSON.stringify({ error: "参数不完整" }), {
          status: 400,
          headers: { "Content-Type": "application/json" },
        });
      }

      // 创建新消息
      const messageId = `msg-${Date.now()}`;
      // 设置为系统参考时间 16:00 （与 ChatDetailView 中的 formatTime 参考时间对应）
      const now = new Date("2026-05-22T16:00:00Z").toISOString();

      // 确定会话ID（user_id1 < user_id2 的规范）
      const conversationId =
        user.userId < participantId
          ? `conv-${user.userId}-${participantId}`
          : `conv-${participantId}-${user.userId}`;

      const newMessage = {
        messageId,
        conversationId,
        senderId: user.userId,
        senderName: user.nickname,
        content,
        type,
        createdDate: now,
        status: "UNREAD",
        deletedBySender: false,
        deletedByReceiver: false,
      };

      store.messages.push(newMessage);

      // 更新或创建会话
      let conversation = store.conversations.find(
        (c) => c.conversationId === conversationId,
      );

      if (!conversation) {
        const participant = store.users.find((u) => u.userId === participantId);
        conversation = {
          conversationId,
          participantId,
          participantName: participant?.nickname || "对方",
          participantAvatar: participant?.avatarUrl || null,
          lastMessage: content,
          lastMessageTime: now,
          unreadCount: 1,
        };
        store.conversations.push(conversation);
      } else {
        conversation.lastMessage = content;
        conversation.lastMessageTime = now;
        // 如果接收者是当前用户以外的人，增加未读数
        conversation.unreadCount = (conversation.unreadCount || 0) + 1;
      }

      return new Response(
        JSON.stringify({
          data: newMessage,
        }),
        { status: 201, headers: { "Content-Type": "application/json" } },
      );
    });
  }),

  // ── 标记消息已读 ──
  http.patch("/api/messages/:messageId/read", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const messageId = params.messageId;
    const message = store.messages.find((m) => m.messageId === messageId);

    if (!message) return notFoundRes();

    message.status = "READ";

    return new Response(
      JSON.stringify({
        data: message,
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 标记会话全部已读 ──
  http.patch(
    "/api/conversations/:conversationId/read-all",
    ({ request, params }) => {
      const user = getCurrentUser(request);
      if (!user) return unauthRes();

      const conversationId = params.conversationId;
      const conversation = store.conversations.find(
        (c) => c.conversationId === conversationId,
      );

      if (!conversation) return notFoundRes();

      // 将该会话的所有消息标记为已读
      store.messages
        .filter((m) => m.conversationId === conversationId)
        .forEach((m) => {
          m.status = "READ";
        });

      conversation.unreadCount = 0;

      return new Response(
        JSON.stringify({
          data: { conversationId, unreadCount: 0 },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    },
  ),

  // ── 撤回消息（2分钟内，双方都看不到） ──
  http.patch("/api/messages/:messageId/recall", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const messageId = params.messageId;
    const message = store.messages.find((m) => m.messageId === messageId);

    if (!message) return notFoundRes();

    if (message.senderId !== user.userId) {
      return new Response(JSON.stringify({ error: "无权限撤回" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    // 检查是否超过2分钟
    const now = new Date("2026-05-22T16:00:00Z");
    const msgTime = new Date(message.createdDate);
    const diffMinutes = (now - msgTime) / (1000 * 60);

    if (diffMinutes > 2) {
      return new Response(
        JSON.stringify({ error: "撤回失败，消息已超过两分钟，无法撤回" }),
        {
          status: 400,
          headers: { "Content-Type": "application/json" },
        },
      );
    }

    // 标记为已撤回，不修改原内容
    message.isRecalled = true;

    return new Response(
      JSON.stringify({
        data: message,
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 删除消息（仅对自己隐藏，对方仍可见） ──
  http.delete("/api/messages/:messageId", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const messageId = params.messageId;
    const message = store.messages.find((m) => m.messageId === messageId);

    if (!message) return notFoundRes();

    if (message.senderId !== user.userId) {
      return new Response(JSON.stringify({ error: "无权限删除" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    // 初始化 deletedByUserIds 数组，不修改原内容
    if (!message.deletedByUserIds) {
      message.deletedByUserIds = [];
    }
    if (!message.deletedByUserIds.includes(user.userId)) {
      message.deletedByUserIds.push(user.userId);
    }

    return new Response(
      JSON.stringify({
        data: message,
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取未读消息总数 ──
  http.get("/api/messages/unread-count", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    // 统计所有未读消息
    const unreadCount = store.messages.filter(
      (m) => m.status === "UNREAD" && m.senderId !== user.userId,
    ).length;

    return new Response(
      JSON.stringify({
        data: { unreadCount },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),
];
