import { http } from "msw";
import { store, getCurrentUser } from "./state";

export const contentHandlers = [
  // ── 获取需求列表 ──
  http.get("/api/contents/demands", ({ request }) => {
    const url = new URL(request.url);
    let userIdParam = url.searchParams.get("userId");
    const user = getCurrentUser(request);

    if (userIdParam === "current" || userIdParam === "self") {
      userIdParam = user?.userId;
    }

    // 按时间倒序排列，确保新发布的在最前面
    let items = [...store.demands].sort((a, b) =>
      b.contentId.localeCompare(a.contentId),
    );

    if (userIdParam) items = items.filter((d) => d.authorId === userIdParam);
    const demandStatusParam = url.searchParams.get("demandStatus");
    if (demandStatusParam) items = items.filter((d) => d.demandStatus === demandStatusParam);
    return new Response(
      JSON.stringify({
        data: { items, total: items.length, page: 1, pageSize: 100 },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取资讯列表 ──
  http.get("/api/contents/information", ({ request }) => {
    const url = new URL(request.url);
    let userIdParam = url.searchParams.get("userId");
    const user = getCurrentUser(request);

    if (userIdParam === "current" || userIdParam === "self") {
      userIdParam = user?.userId;
    }

    // 按时间倒序排列
    let items = [...store.informations].sort((a, b) =>
      b.contentId.localeCompare(a.contentId),
    );

    if (userIdParam) items = items.filter((i) => i.authorId === userIdParam);
    return new Response(
      JSON.stringify({
        data: { items, total: items.length, page: 1, pageSize: 100 },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 发布需求 ──
  http.post("/api/contents/demands", async ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const body = await request.json();
    const newDemand = {
      contentId: `d-${Date.now()}`,
      title: body.title,
      description: body.content,
      tags: body.tags || [],
      reward: body.reward,
      location: body.location,
      campus: body.campus,
      needApproval: body.needApproval,
      deadline: body.deadline || "2026-12-31",
      authorId: user.userId,
      authorName: user.nickname || "用户",
      createdDate: new Date().toISOString().split("T")[0],
      status: "接单中",
      demandStatus: "OPEN",
    };
    store.demands.push(newDemand);
    return new Response(
      JSON.stringify({
        data: { contentId: newDemand.contentId, message: "发布成功" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 发布资讯 ──
  http.post("/api/contents/information", async ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const body = await request.json();
    const newInfo = {
      contentId: `i-${Date.now()}`,
      title: body.title,
      description: body.content, // 前端传的是 content
      tags: body.tags || [],
      authorId: user.userId,
      authorName: user.nickname || "用户",
      createdDate: new Date().toISOString().split("T")[0],
      viewCount: 0,
      likeCount: 0,
      commentCount: 0,
    };
    store.informations.push(newInfo);
    return new Response(
      JSON.stringify({
        data: { contentId: newInfo.contentId, message: "发布成功" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取需求详情 ──
  http.get("/api/contents/demands/:contentId", ({ params }) => {
    const demand = store.demands.find((d) => d.contentId === params.contentId);
    if (!demand) return notFoundRes();

    // 查找关联的订单
    const associatedOrder = store.orders.find(
      (o) => o.demandId === params.contentId,
    );
    const demandWithOrder = { ...demand };
    if (associatedOrder) {
      demandWithOrder.orderId = associatedOrder.orderId;
    }

    return new Response(JSON.stringify({ data: demandWithOrder }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 获取资讯详情 ──
  http.get("/api/contents/information/:contentId", ({ params }) => {
    const info = store.informations.find(
      (i) => i.contentId === params.contentId,
    );
    if (!info) return notFoundRes();
    return new Response(JSON.stringify({ data: info }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 删除需求 ──
  http.delete("/api/contents/demands/:contentId", ({ params, request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const index = store.demands.findIndex(
      (d) => d.contentId === params.contentId,
    );
    if (index === -1) return notFoundRes();

    if (store.demands[index].authorId !== user.userId) {
      return new Response(
        JSON.stringify({ message: "无权删除他人发布的内容" }),
        { status: 403, headers: { "Content-Type": "application/json" } },
      );
    }

    store.demands.splice(index, 1);
    return new Response(JSON.stringify({ message: "删除成功" }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 删除资讯 ──
  http.delete("/api/contents/information/:contentId", ({ params, request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const index = store.informations.findIndex(
      (i) => i.contentId === params.contentId,
    );
    if (index === -1) return notFoundRes();

    if (store.informations[index].authorId !== user.userId) {
      return new Response(
        JSON.stringify({ message: "无权删除他人发布的内容" }),
        { status: 403, headers: { "Content-Type": "application/json" } },
      );
    }

    store.informations.splice(index, 1);
    return new Response(JSON.stringify({ message: "删除成功" }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),
];

function unauthRes() {
  return new Response(JSON.stringify({ message: "未登录" }), {
    status: 401,
    headers: { "Content-Type": "application/json" },
  });
}
function notFoundRes() {
  return new Response(JSON.stringify({ message: "内容不存在" }), {
    status: 404,
    headers: { "Content-Type": "application/json" },
  });
}
