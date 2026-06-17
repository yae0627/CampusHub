import { http } from "msw";
import { store, getCurrentUser } from "./state";

export const adminHandlers = [
  // ── 获取用户列表 ──
  http.get("/api/admin/users", ({ request }) => {
    const user = getCurrentUser(request);
    // 检查权限：仅管理员可以访问
    if (!user || !user.isAdmin) {
      return new Response(JSON.stringify({ message: "无权限访问" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    const url = new URL(request.url);
    const search = url.searchParams.get("search") || "";
    const page = parseInt(url.searchParams.get("page")) || 1;
    const pageSize = parseInt(url.searchParams.get("pageSize")) || 20;

    // 模糊搜索：学号、用户ID或昵称
    let filtered = store.users.filter((u) => {
      if (!search) return true;
      const searchLower = search.toLowerCase();
      return (
        u.userId.toLowerCase().includes(searchLower) ||
        u.studentId.toLowerCase().includes(searchLower) ||
        u.nickname.toLowerCase().includes(searchLower)
      );
    });

    // 按ID排序
    filtered.sort((a, b) => a.userId.localeCompare(b.userId));

    // 分页
    const total = filtered.length;
    const start = (page - 1) * pageSize;
    const items = filtered.slice(start, start + pageSize);

    // 补充用户数据（信用分数等）
    const enriched = items.map((u) => ({
      ...u,
      creditScore: store.credits[u.userId]?.creditScore || 80,
      level: store.credits[u.userId]?.level || "★★★★☆",
      status: store.userStatus?.[u.userId] || "normal", // 'normal' | 'banned' | 'restricted'
    }));

    return new Response(
      JSON.stringify({
        data: { items: enriched, total, page, pageSize },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取用户详情 ──
  http.get("/api/admin/users/:userId", ({ params, request }) => {
    const user = getCurrentUser(request);
    if (!user || !user.isAdmin) {
      return new Response(JSON.stringify({ message: "无权限访问" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    const targetUser = store.users.find((u) => u.userId === params.userId);
    if (!targetUser) {
      return new Response(JSON.stringify({ message: "用户不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }

    const enriched = {
      ...targetUser,
      creditScore: store.credits[targetUser.userId]?.creditScore || 80,
      level: store.credits[targetUser.userId]?.level || "★★★★☆",
      violationCount: store.credits[targetUser.userId]?.violationCount || 0,
      completedOrderCount:
        store.credits[targetUser.userId]?.completedOrderCount || 0,
      status: store.userStatus?.[targetUser.userId] || "normal",
    };

    return new Response(JSON.stringify({ data: enriched }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 更新用户状态 ──
  http.patch("/api/admin/users/:userId/status", async ({ params, request }) => {
    const user = getCurrentUser(request);
    if (!user || !user.isAdmin) {
      return new Response(JSON.stringify({ message: "无权限访问" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    const targetUser = store.users.find((u) => u.userId === params.userId);
    if (!targetUser) {
      return new Response(JSON.stringify({ message: "用户不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }

    const body = await request.json();
    const { action } = body;

    if (!store.userStatus) store.userStatus = {};
    const currentStatus = store.userStatus[params.userId] || "normal";

    // 检查状态冲突
    if (
      (action === "ban" && currentStatus === "banned") ||
      (action === "unban" && currentStatus !== "banned") ||
      (action === "restrict" && currentStatus === "restricted") ||
      (action === "unrestrict" && currentStatus !== "restricted")
    ) {
      return new Response(
        JSON.stringify({ message: "操作失败，用户已处于该状态" }),
        { status: 400, headers: { "Content-Type": "application/json" } },
      );
    }

    // 更新状态，并同步调整信用分
    if (action === "ban") {
      store.userStatus[params.userId] = "banned";
      if (!store.credits[params.userId]) store.credits[params.userId] = {};
      store.credits[params.userId].creditScore = 30;
    } else if (action === "unban") {
      store.userStatus[params.userId] = "normal";
      if (!store.credits[params.userId]) store.credits[params.userId] = {};
      store.credits[params.userId].creditScore = 70;
    } else if (action === "restrict") {
      store.userStatus[params.userId] = "restricted";
      if (!store.credits[params.userId]) store.credits[params.userId] = {};
      store.credits[params.userId].creditScore = 30;
    } else if (action === "unrestrict") {
      store.userStatus[params.userId] = "normal";
      if (!store.credits[params.userId]) store.credits[params.userId] = {};
      store.credits[params.userId].creditScore = 70;
    }

    return new Response(JSON.stringify({ message: "操作成功" }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 获取纠纷列表 ──
  http.get("/api/admin/disputes", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user || !user.isAdmin) {
      return new Response(JSON.stringify({ message: "无权限访问" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    const url = new URL(request.url);
    const search = url.searchParams.get("search") || "";
    const page = parseInt(url.searchParams.get("page")) || 1;
    const pageSize = parseInt(url.searchParams.get("pageSize")) || 20;
    const status = url.searchParams.get("status") || ""; // 'closed' 表示只显示已关闭的纠纷

    // 获取当前时间
    const now = new Date("2026-05-22T00:00:00Z"); // 当前日期为2026-05-22

    // 检查并更新过期纠纷的状态（创建48小时后自动关闭）
    store.disputes.forEach((d) => {
      const createdTime = new Date(d.createdDate);
      const hoursDiff = (now - createdTime) / (1000 * 60 * 60);
      if (hoursDiff >= 48 && d.status !== "已解决" && d.status !== "已驳回") {
        d.status = "已关闭";
      }
    });

    // 模糊搜索：纠纷ID或相关订单ID
    let filtered = store.disputes.filter((d) => {
      // 管理中心只显示已关闭的纠纷
      if (status === "closed" && d.status !== "已关闭") {
        return false;
      }

      if (!search) return true;
      const searchLower = search.toLowerCase();
      return (
        d.disputeId.toLowerCase().includes(searchLower) ||
        d.orderId.toLowerCase().includes(searchLower) ||
        d.title.toLowerCase().includes(searchLower)
      );
    });

    // 按创建时间倒序
    filtered.sort((a, b) => new Date(b.createdDate) - new Date(a.createdDate));

    // 分页
    const total = filtered.length;
    const start = (page - 1) * pageSize;
    const items = filtered.slice(start, start + pageSize);

    // 补充投票统计
    const enriched = items.map((d) => ({
      ...d,
      agreementVotes: d.agreementVotes || 0,
      disagreementVotes: d.disagreementVotes || 0,
    }));

    return new Response(
      JSON.stringify({
        data: { items: enriched, total, page, pageSize },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取纠纷详情 ──
  http.get("/api/admin/disputes/:disputeId", ({ params, request }) => {
    const user = getCurrentUser(request);
    if (!user || !user.isAdmin) {
      return new Response(JSON.stringify({ message: "无权限访问" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    const dispute = store.disputes.find(
      (d) => d.disputeId === params.disputeId,
    );
    if (!dispute) {
      return new Response(JSON.stringify({ message: "纠纷不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }

    // 获取关联订单和用户信息
    const order = store.orders.find((o) => o.orderId === dispute.orderId);
    const publisherUser = store.users.find(
      (u) => u.userId === dispute.publisherId,
    );
    const takerUser = store.users.find((u) => u.userId === dispute.takerId);

    const enriched = {
      ...dispute,
      orderDetail: order,
      publisherInfo: {
        userId: publisherUser?.userId,
        nickname: publisherUser?.nickname,
      },
      takerInfo: { userId: takerUser?.userId, nickname: takerUser?.nickname },
      agreementVotes: dispute.agreementVotes || 0,
      disagreementVotes: dispute.disagreementVotes || 0,
    };

    return new Response(JSON.stringify({ data: enriched }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 裁定纠纷 ──
  http.post(
    "/api/admin/disputes/:disputeId/adjudicate",
    async ({ params, request }) => {
      const user = getCurrentUser(request);
      if (!user || !user.isAdmin) {
        return new Response(JSON.stringify({ message: "无权限访问" }), {
          status: 403,
          headers: { "Content-Type": "application/json" },
        });
      }

      const dispute = store.disputes.find(
        (d) => d.disputeId === params.disputeId,
      );
      if (!dispute) {
        return new Response(JSON.stringify({ message: "纠纷不存在" }), {
          status: 404,
          headers: { "Content-Type": "application/json" },
        });
      }

      const body = await request.json();
      const { decision, reason } = body;

      // 更新纠纷状态
      dispute.status = "adjudicated";
      dispute.adjudication = {
        decision,
        reason,
        adjudicatedBy: user.userId,
        adjudicatedDate: new Date().toISOString(),
      };

      return new Response(JSON.stringify({ message: "裁定成功" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    },
  ),

  // ── 获取举报列表 ──
  http.get("/api/admin/reports", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user || !user.isAdmin) {
      return new Response(JSON.stringify({ message: "无权限访问" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    const url = new URL(request.url);
    const search = url.searchParams.get("search") || "";
    const page = parseInt(url.searchParams.get("page")) || 1;
    const pageSize = parseInt(url.searchParams.get("pageSize")) || 20;

    // 模糊搜索：举报ID或相关内容ID
    let filtered = (store.reports || []).filter((r) => {
      if (!search) return true;
      const searchLower = search.toLowerCase();
      return (
        r.reportId.toLowerCase().includes(searchLower) ||
        r.targetId.toLowerCase().includes(searchLower) ||
        r.reason.toLowerCase().includes(searchLower)
      );
    });

    // 按创建时间倒序
    filtered.sort((a, b) => new Date(b.createdDate) - new Date(a.createdDate));

    // 分页
    const total = filtered.length;
    const start = (page - 1) * pageSize;
    const items = filtered.slice(start, start + pageSize);

    return new Response(
      JSON.stringify({
        data: { items, total, page, pageSize },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取举报详情 ──
  http.get("/api/admin/reports/:reportId", ({ params, request }) => {
    const user = getCurrentUser(request);
    if (!user || !user.isAdmin) {
      return new Response(JSON.stringify({ message: "无权限访问" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    const report = (store.reports || []).find(
      (r) => r.reportId === params.reportId,
    );
    if (!report) {
      return new Response(JSON.stringify({ message: "举报不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }

    // 获取举报人信息
    const reporter = store.users.find((u) => u.userId === report.reporterId);

    return new Response(
      JSON.stringify({
        data: {
          ...report,
          reporterInfo: {
            userId: reporter?.userId,
            nickname: reporter?.nickname,
          },
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 裁定举报 ──
  http.post(
    "/api/admin/reports/:reportId/adjudicate",
    async ({ params, request }) => {
      const user = getCurrentUser(request);
      if (!user || !user.isAdmin) {
        return new Response(JSON.stringify({ message: "无权限访问" }), {
          status: 403,
          headers: { "Content-Type": "application/json" },
        });
      }

      const report = (store.reports || []).find(
        (r) => r.reportId === params.reportId,
      );
      if (!report) {
        return new Response(JSON.stringify({ message: "举报不存在" }), {
          status: 404,
          headers: { "Content-Type": "application/json" },
        });
      }

      const body = await request.json();
      const { decision, reason } = body;

      // 更新举报状态
      report.status = "adjudicated";
      report.adjudication = {
        decision,
        reason,
        adjudicatedBy: user.userId,
        adjudicatedDate: new Date().toISOString(),
      };

      return new Response(JSON.stringify({ message: "处理成功" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    },
  ),
];
