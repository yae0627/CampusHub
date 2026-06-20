import { http } from "msw";
import { store, getCurrentUser } from "./state";

function unauthRes() {
  return new Response(JSON.stringify({ message: "未登录" }), {
    status: 401,
    headers: { "Content-Type": "application/json" },
  });
}

function notFoundRes() {
  return new Response(JSON.stringify({ message: "纠纷不存在" }), {
    status: 404,
    headers: { "Content-Type": "application/json" },
  });
}

function badRes(msg) {
  return new Response(JSON.stringify({ message: msg }), {
    status: 400,
    headers: { "Content-Type": "application/json" },
  });
}

export const disputeHandlers = [
  // ── 获取纠纷列表 ──
  http.get("/api/disputes", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const url = new URL(request.url);
    const scope = url.searchParams.get("scope"); // 'my' | 'all'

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

    let disputes = store.disputes;

    // 根据 scope 筛选（我的纠纷 vs 全部纠纷）
    // 前端已经负责过滤，这里返回所有数据让前端处理
    // 但仍然保持此逻辑以保证数据一致性
    if (scope === "my") {
      disputes = disputes.filter(
        (d) => d.publisherId === user.userId || d.takerId === user.userId,
      );
    }

    // 补充参与者信息和投票统计
    const enrichedDisputes = disputes.map((d) => {
      // 获取发布方（甲方）和接单方（乙方）信息
      const pub = store.users.find((u) => u.userId === d.publisherId);
      const taker = store.users.find((u) => u.userId === d.takerId);

      // 确定投诉人（complainant）和被投诉人（respondent）
      // 发起人 = 投诉人，对方当事人 = 被投诉人
      const complainantId = d.initiatorId;
      const respondentId =
        d.initiatorId === d.publisherId ? d.takerId : d.publisherId;
      const complainant = d.initiatorId === d.publisherId ? pub : taker;
      const respondent = d.initiatorId === d.publisherId ? taker : pub;

      // 获取关联订单和需求信息
      const order = store.orders.find((o) => o.orderId === d.orderId);
      const demand = order
        ? store.demands.find((dm) => dm.contentId === order.demandId)
        : null;

      // 状态转换：中文 -> 英文码
      const statusMap = {
        投票中: "OPEN",
        处理中: "PROCESSING",
        已解决: "RESOLVED",
        已驳回: "REJECTED",
        已关闭: "RESOLVED",
      };
      const englishStatus = statusMap[d.status] || d.status;

      return {
        ...d,
        // 用于 DisputeCard 显示的字段
        disputeId: d.disputeId,
        demandTitle: demand?.title || "未知需求",
        demandId: order?.demandId, // 添加demandId用于跳转需求详情
        orderId: d.orderId,
        status: englishStatus,
        complainantId,
        complainantName: complainant?.nickname || "未知用户",
        complainantAvatar: complainant?.avatarUrl || null,
        respondentId,
        respondentName: respondent?.nickname || "未知用户",
        respondentAvatar: respondent?.avatarUrl || null,
        supportCount: d.agreementVotes,
        opposeCount: d.disagreementVotes,
        // 保留原始字段以兼容其他部分
        publisherName: pub?.nickname || "未知用户",
        takerName: taker?.nickname || "未知用户",
      };
    });

    return new Response(
      JSON.stringify({
        data: enrichedDisputes,
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取纠纷详情 ──
  http.get("/api/disputes/:disputeId", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const dispute = store.disputes.find(
      (d) => d.disputeId === params.disputeId,
    );
    if (!dispute) return notFoundRes();

    // 获取关联的订单和需求信息
    const order = store.orders.find((o) => o.orderId === dispute.orderId);
    const demand = store.demands.find((d) => d.contentId === order?.demandId);

    // 补充用户信息 - complainant是投诉人（initiatorId），respondent是被投诉人（对方）
    const complainant = store.users.find(
      (u) => u.userId === dispute.initiatorId,
    );
    const respondent = store.users.find(
      (u) =>
        u.userId ===
        (dispute.initiatorId === dispute.publisherId
          ? dispute.takerId
          : dispute.publisherId),
    );

    // 获取当前用户的投票信息
    const userVote = store.disputeVotes.find(
      (v) => v.disputeId === params.disputeId && v.voterId === user.userId,
    );

    // 状态转换：中文转英文
    const statusMap = {
      投票中: "OPEN",
      已处理: "RESOLVED",
      申诉中: "PROCESSING",
    };

    const enrichedDispute = {
      disputeId: dispute.disputeId,
      orderId: dispute.orderId,
      demandId: order?.demandId, // 添加demandId用于跳转需求详情
      status: statusMap[dispute.status] || "OPEN",
      title: dispute.title,
      reason: dispute.description, // reason用description字段
      demandTitle: demand?.title || "未知需求",

      // 当事人信息
      complainantId: dispute.initiatorId,
      complainantName: complainant?.nickname || "未知用户",
      complainantAvatar: complainant?.avatarUrl || "/default-avatar.png",

      respondentId:
        dispute.initiatorId === dispute.publisherId
          ? dispute.takerId
          : dispute.publisherId,
      respondentName: respondent?.nickname || "未知用户",
      respondentAvatar: respondent?.avatarUrl || "/default-avatar.png",

      // 投票数据：agreement投票映射到supporting，disagreement映射到opposing
      supportCount: dispute.agreementVotes || 0,
      opposeCount: dispute.disagreementVotes || 0,

      // 投票状态
      myVote: userVote?.choice || null,
    };

    return new Response(JSON.stringify({ data: enrichedDispute }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 投票 ──
  http.post("/api/disputes/:disputeId/votes", async ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const dispute = store.disputes.find(
      (d) => d.disputeId === params.disputeId,
    );
    if (!dispute) return notFoundRes();

    const { type } = await request.json(); // 'SUPPORT' | 'OPPOSE'

    // 检查是否已投票
    const existingVote = store.disputeVotes.find(
      (v) => v.disputeId === params.disputeId && v.voterId === user.userId,
    );
    if (existingVote) {
      return badRes("您已经投过票了");
    }

    // 检查是否为当事人（不能投票）
    if (user.userId === dispute.initiatorId) {
      // initiatorId是投诉方，也不能投票
      return badRes("当事人不能投票");
    }
    const otherParty =
      dispute.initiatorId === dispute.publisherId
        ? dispute.takerId
        : dispute.publisherId;
    if (user.userId === otherParty) {
      return badRes("当事人不能投票");
    }

    const voteId = `vote-${Date.now()}`;
    // 映射投票类型：SUPPORT -> agreement, OPPOSE -> disagreement
    const choice =
      type === "SUPPORT"
        ? "agreement"
        : type === "OPPOSE"
          ? "disagreement"
          : "abstain";

    const vote = {
      voteId,
      disputeId: params.disputeId,
      voterId: user.userId,
      choice,
      createdDate: new Date().toISOString(),
    };

    store.disputeVotes.push(vote);

    // 更新纠纷投票统计
    if (choice === "agreement") dispute.agreementVotes++;
    else if (choice === "disagreement") dispute.disagreementVotes++;
    else if (choice === "abstain") dispute.abstainVotes++;

    return new Response(
      JSON.stringify({
        data: { voteId, message: "投票成功" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 撤销投票 ──
  http.delete("/api/disputes/:disputeId/votes", async ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const dispute = store.disputes.find(
      (d) => d.disputeId === params.disputeId,
    );
    if (!dispute) return notFoundRes();

    // 找到用户的投票
    const voteIndex = store.disputeVotes.findIndex(
      (v) => v.disputeId === params.disputeId && v.voterId === user.userId,
    );
    if (voteIndex === -1) {
      return badRes("您还未投票，无法撤销");
    }

    const vote = store.disputeVotes[voteIndex];

    // 更新纠纷投票统计（撤销）
    if (vote.choice === "agreement") dispute.agreementVotes--;
    else if (vote.choice === "disagreement") dispute.disagreementVotes--;
    else if (vote.choice === "abstain") dispute.abstainVotes--;

    // 删除投票
    store.disputeVotes.splice(voteIndex, 1);

    return new Response(
      JSON.stringify({
        data: { message: "已撤销投票" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取纠纷讨论（评论）列表 ──
  http.get("/api/disputes/:disputeId/comments", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const dispute = store.disputes.find(
      (d) => d.disputeId === params.disputeId,
    );
    if (!dispute) return notFoundRes();

    // 从统一的 comments 表中根据 targetId 和 targetType 筛选
    const comments = store.comments.filter(
      (c) => c.targetId === params.disputeId && c.targetType === "dispute",
    );

    return new Response(
      JSON.stringify({
        data: { items: comments, total: comments.length },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 发布纠纷讨论（评论）──
  http.post(
    "/api/disputes/:disputeId/comments",
    async ({ request, params }) => {
      const user = getCurrentUser(request);
      if (!user) return unauthRes();

      const dispute = store.disputes.find(
        (d) => d.disputeId === params.disputeId,
      );
      if (!dispute) return notFoundRes();

      const { content } = await request.json();

      const commentId = `c-dis-${Date.now()}`;
      let role = "neutral"; // 默认角色
      if (user.userId === dispute.publisherId) role = "publisher";
      else if (user.userId === dispute.takerId) role = "taker";

      const comment = {
        commentId,
        targetId: params.disputeId,
        targetType: "dispute",
        authorId: user.userId,
        authorName: user.nickname,
        authorAvatar: user.avatarUrl || null,
        content,
        createdDate: new Date().toISOString(),
        likeCount: 0,
        role,
      };

      store.comments.push(comment);
      dispute.discussionCount++;

      return new Response(
        JSON.stringify({
          data: { commentId, message: "评论成功" },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    },
  ),

  // ── 点赞纠纷评论 ──
  http.post(
    "/api/disputes/:disputeId/comments/:commentId/like",
    async ({ request, params }) => {
      const user = getCurrentUser(request);
      if (!user) return unauthRes();

      const comment = store.comments.find(
        (c) => c.commentId === params.commentId && c.targetType === "dispute",
      );
      if (!comment) {
        return new Response(JSON.stringify({ message: "评论不存在" }), {
          status: 404,
          headers: { "Content-Type": "application/json" },
        });
      }

      comment.likeCount++;

      return new Response(
        JSON.stringify({
          data: { message: "点赞成功" },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    },
  ),

  // ── 获取纠纷统计 ──
  http.get("/api/disputes/stats", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const stats = {
      total: store.disputes.length,
      voting: store.disputes.filter((d) => d.status === "投票中").length,
      resolved: store.disputes.filter((d) => d.status === "已处理").length,
      appealing: store.disputes.filter((d) => d.status === "申诉中").length,
    };

    return new Response(JSON.stringify({ data: stats }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 投诉方和解 ──
  http.post("/api/disputes/:disputeId/reconcile", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const dispute = store.disputes.find((d) => d.disputeId === params.disputeId);
    if (!dispute) return notFoundRes();
    if (dispute.status !== "投票中" && dispute.status !== "OPEN") {
      return badRes("纠纷不在投票阶段");
    }
    if (dispute.initiatorId !== user.userId) {
      return badRes("只有投诉方可以发起和解");
    }

    dispute.status = "已解决";
    return new Response(JSON.stringify({
      data: { disputeId: dispute.disputeId, status: "RESOLVED", resolvedDate: new Date().toISOString() },
    }), { status: 200, headers: { "Content-Type": "application/json" } });
  }),

  // ── 投诉方撤回 ──
  http.post("/api/disputes/:disputeId/withdraw", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const dispute = store.disputes.find((d) => d.disputeId === params.disputeId);
    if (!dispute) return notFoundRes();
    if (dispute.status !== "投票中" && dispute.status !== "OPEN") {
      return badRes("纠纷不在投票阶段");
    }
    if (dispute.initiatorId !== user.userId) {
      return badRes("只有投诉方可以撤回纠纷");
    }

    dispute.status = "已驳回";
    return new Response(JSON.stringify({
      data: { disputeId: dispute.disputeId, status: "REJECTED", resolvedDate: new Date().toISOString() },
    }), { status: 200, headers: { "Content-Type": "application/json" } });
  }),
];
