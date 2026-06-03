import { http } from "msw";
import { store, getCurrentUser } from "./state";

export const creditHandlers = [
  // ── 获取当前用户信用信息 ──
  http.get("/api/credits/me", ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const credit = store.credits[user.userId] || {
      creditScore: 60,
      level: "★★★☆☆",
      violationCount: 0,
      completedOrderCount: 0,
    };
    return new Response(JSON.stringify({ data: credit }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 获取指定用户信用信息 ──
  http.get("/api/credits/:userId", ({ params, request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const credit = store.credits[params.userId];
    if (!credit) return notFoundRes();

    return new Response(JSON.stringify({ data: credit }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 获取用户信用变动记录 ──
  http.get("/api/credits/:userId/records", ({ params, request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    // 返回符合 CreditCenterView.vue 预期的分页对象结构 { items: [], ... }
    return new Response(JSON.stringify({ data: { items: [], total: 0 } }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),
];

function unauthRes() {
  return new Response(JSON.stringify({ message: "未授权，请先登录" }), {
    status: 401,
    headers: { "Content-Type": "application/json" },
  });
}

function notFoundRes() {
  return new Response(JSON.stringify({ message: "未找到该用户的信用信息" }), {
    status: 404,
    headers: { "Content-Type": "application/json" },
  });
}
