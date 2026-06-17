import { http } from "msw";
import { store, getCurrentUser } from "./state";

function unauthRes() {
  return new Response(JSON.stringify({ message: "未登录" }), {
    status: 401,
    headers: { "Content-Type": "application/json" },
  });
}
function badRes(msg) {
  return new Response(JSON.stringify({ message: msg }), {
    status: 400,
    headers: { "Content-Type": "application/json" },
  });
}
function notFoundRes() {
  return new Response(JSON.stringify({ message: "内容不存在" }), {
    status: 404,
    headers: { "Content-Type": "application/json" },
  });
}

export const orderHandlers = [
  // ── 接单（创建订单）──
  http.post("/api/orders", async ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const { demandId } = await request.json();
    const demand = store.demands.find((d) => d.contentId === demandId);
    if (!demand) return notFoundRes();

    // 检查：是否已被接单
    const existingOrder = store.orders.find((o) => o.demandId === demandId);
    if (existingOrder) {
      return badRes("该需求已被接单");
    }

    // 检查：不能接自己的单
    if (demand.authorId === user.userId) {
      return badRes("无法对自己的需求发起接单请求");
    }

    // 检查：需求是否已关闭
    if (demand.status !== "进行中") {
      return badRes("需求已关闭");
    }

    const orderId = `ord-${String(store.orderIdCounter).padStart(3, "0")}`;
    store.orderIdCounter++;

    const order = {
      orderId,
      demandId: demand.contentId,
      demandTitle: demand.title,
      publisherId: demand.authorId,
      publisherName: demand.authorName,
      takerId: user.userId,
      takerName: user.nickname,
      status: "进行中",
      createdDate: new Date().toISOString().split("T")[0],
      completedDate: null,
    };
    store.orders.push(order);

    // 更新需求状态
    demand.status = "进行中";

    return new Response(
      JSON.stringify({
        data: { orderId, message: "接单成功，已创建订单" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取当前用户订单列表（支持角色筛选）──
  http.get("/api/orders/me", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const url = new URL(request.url);
    const role = url.searchParams.get("role"); // 'publisher' | 'taker'
    const status = url.searchParams.get("status");

    let items = store.orders.filter(
      (o) => o.publisherId === user.userId || o.takerId === user.userId,
    );
    if (role === "publisher")
      items = items.filter((o) => o.publisherId === user.userId);
    if (role === "taker")
      items = items.filter((o) => o.takerId === user.userId);
    if (status) items = items.filter((o) => o.status === status);

    // 模拟后端关联查询：根据 ID 补全昵称等信息，符合数据库解耦原则
    const enrichedItems = items.map((o) => {
      const pubUser = store.users.find((u) => u.userId === o.publisherId);
      const takerUser = store.users.find((u) => u.userId === o.takerId);
      return {
        ...o,
        publisherName: pubUser?.nickname || "未知甲方",
        takerName: takerUser?.nickname || "未知乙方",
      };
    });

    return new Response(
      JSON.stringify({
        data: {
          items: enrichedItems,
          total: enrichedItems.length,
          page: 1,
          pageSize: 100,
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 根据需求 ID 查询关联订单 ──
  http.get("/api/orders/by-demand/:demandId", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const order = store.orders.find((o) => o.demandId === params.demandId);
    return new Response(
      JSON.stringify({ orderId: order ? order.orderId : null }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取订单详情 ──
  http.get("/api/orders/:orderId", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const order = store.orders.find((o) => o.orderId === params.orderId);
    if (!order) return notFoundRes();

    // 关联需求数据，补充 deadline 和 reward
    const demand = store.demands.find((d) => d.contentId === order.demandId);

    // 补充参与者名称
    const pubUser = store.users.find((u) => u.userId === order.publisherId);
    const takerUser = store.users.find((u) => u.userId === order.takerId);

    const enrichedOrder = {
      ...order,
      deadline: demand?.deadline || "无",
      reward: demand?.reward || 0,
      publisherName: order.publisherName || pubUser?.nickname || "未知用户",
      takerName: order.takerName || takerUser?.nickname || "未知用户",
      myComplete:
        user.userId === order.publisherId
          ? order.publisherComplete
          : order.takerComplete,
      peerComplete:
        user.userId === order.publisherId
          ? order.takerComplete
          : order.publisherComplete,
      myCancel:
        user.userId === order.publisherId
          ? order.publisherCancel
          : order.takerCancel,
      peerCancel:
        user.userId === order.publisherId
          ? order.takerCancel
          : order.publisherCancel,
      rated: store.reviews.some(
        (r) => r.orderId === order.orderId && r.fromUserId === user.userId,
      ),
    };

    return new Response(JSON.stringify({ data: enrichedOrder }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 获取某需求的接单请求列表 ──
  http.get("/api/demands/:demandId/order-requests", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const requests = store.orderRequests.filter(
      (r) => r.demandId === params.demandId,
    );

    return new Response(JSON.stringify({ data: requests }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 同意接单请求并创建订单 ──
  http.post(
    "/api/order-requests/:requestId/approve",
    async ({ request, params }) => {
      const user = getCurrentUser(request);
      if (!user) return unauthRes();

      const reqIndex = store.orderRequests.findIndex(
        (r) => r.requestId === params.requestId,
      );
      if (reqIndex === -1) return notFoundRes();

      const orderRequest = store.orderRequests[reqIndex];
      const demand = store.demands.find(
        (d) => d.contentId === orderRequest.demandId,
      );

      // 模拟：创建一个新订单
      const orderId = `ord-${String(store.orderIdCounter).padStart(3, "0")}`;
      store.orderIdCounter++;

      const newOrder = {
        orderId,
        demandId: orderRequest.demandId,
        demandTitle: demand?.title || "未知需求",
        publisherId: demand?.authorId || "",
        publisherName: demand?.authorName || "",
        takerId: orderRequest.takerId,
        takerName: orderRequest.takerName,
        status: "进行中",
        createdDate: new Date().toISOString().split("T")[0],
        completedDate: null,
      };

      store.orders.push(newOrder);

      // 同意后，移除该请求
      store.orderRequests.splice(reqIndex, 1);

      return new Response(JSON.stringify({ message: "同意成功，已生成订单" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    },
  ),

  // ── 拒绝接单请求 ──
  http.post(
    "/api/order-requests/:requestId/reject",
    async ({ request, params }) => {
      const user = getCurrentUser(request);
      if (!user) return unauthRes();

      const reqIndex = store.orderRequests.findIndex(
        (r) => r.requestId === params.requestId,
      );
      if (reqIndex !== -1) {
        store.orderRequests.splice(reqIndex, 1);
      }

      return new Response(JSON.stringify({ message: "已拒绝接单请求" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    },
  ),

  // ── 取消接单请求 ──
  http.post(
    "/api/order-requests/:requestId/cancel",
    async ({ request, params }) => {
      const user = getCurrentUser(request);
      if (!user) return unauthRes();

      const reqIndex = store.orderRequests.findIndex(
        (r) => r.requestId === params.requestId && r.takerId === user.userId,
      );
      if (reqIndex !== -1) {
        store.orderRequests.splice(reqIndex, 1);
        return new Response(JSON.stringify({ message: "已取消接单请求" }), {
          status: 200,
          headers: { "Content-Type": "application/json" },
        });
      }

      return notFoundRes();
    },
  ),

  // ── 发起接单请求 ──
  http.post("/api/order-requests", async ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const { demandId } = await request.json();
    const demand = store.demands.find((d) => d.contentId === demandId);
    if (!demand) return notFoundRes();

    const requestId = `req-${String(store.requestIdCounter).padStart(3, "0")}`;
    store.requestIdCounter++;

    store.orderRequests.push({
      requestId,
      demandId,
      takerId: user.userId,
      takerName: user.nickname,
      createdDate: new Date().toISOString().split("T")[0],
    });

    return new Response(
      JSON.stringify({ message: "接单请求已发送，请等待发布方确认" }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 完成订单 ──
  http.put("/api/orders/:orderId/complete", async ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const order = store.orders.find((o) => o.orderId === params.orderId);
    if (!order) return notFoundRes();

    if (user.userId === order.publisherId) {
      order.publisherComplete = true;
    } else if (user.userId === order.takerId) {
      order.takerComplete = true;
    }

    // 如果双方都点击了完成，或者按照用户要求：只要发布方确认且接单方已标记完成，就进入已完成
    if (order.publisherComplete && order.takerComplete) {
      order.status = "已完成";
      order.completedDate = new Date().toISOString().split("T")[0];
    }

    return new Response(
      JSON.stringify({ message: "操作成功", status: order.status }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 取消订单 ──
  http.put("/api/orders/:orderId/cancel", async ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const order = store.orders.find((o) => o.orderId === params.orderId);
    if (!order) return notFoundRes();

    if (user.userId === order.publisherId) {
      order.publisherCancel = true;
    } else if (user.userId === order.takerId) {
      order.takerCancel = true;
    }

    if (order.publisherCancel && order.takerCancel) {
      order.status = "已取消";
    }

    return new Response(
      JSON.stringify({ message: "已提交取消请求", status: order.status }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),
];
