import { http } from "msw";
import { store, getCurrentUser } from "./state";

function withAuth(request) {
  const user = getCurrentUser(request);
  const unauthorized = () =>
    new Response(JSON.stringify({ message: "未登录" }), {
      status: 401,
      headers: { "Content-Type": "application/json" },
    });
  if (!user) return { ok: false, res: unauthorized() };
  return { ok: true, user };
}

export const userHandlers = [
  // ── 搜索用户（按昵称/学号）──
  http.get("/api/users/search", ({ request }) => {
    const auth = withAuth(request);
    if (!auth.ok) return auth.res;

    const url = new URL(request.url);
    const keyword = (url.searchParams.get("keyword") || "").toLowerCase().trim();
    if (!keyword) {
      return new Response(
        JSON.stringify({ data: [] }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    }

    const results = store.users
      .filter((u) =>
        u.userId !== auth.user.userId &&
        (u.nickname.toLowerCase().includes(keyword) ||
         u.studentId.toLowerCase().includes(keyword))
      )
      .map((u) => ({
        userId: u.userId,
        studentId: u.studentId,
        nickname: u.nickname,
        campus: u.campus,
        avatarUrl: u.avatarUrl,
      }));

    return new Response(
      JSON.stringify({ data: results }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取当前用户信息 ──
  http.get("/api/users/me", ({ request }) => {
    const auth = withAuth(request);
    if (!auth.ok) return auth.res;
    const u = auth.user;
    return new Response(
      JSON.stringify({
        data: {
          userId: u.userId,
          studentId: u.studentId,
          nickname: u.nickname,
          identity: u.isAdmin ? "ADMIN" : "STUDENT",
          campus: u.campus,
          email: u.email,
          avatarUrl: u.avatarUrl,
          isAdmin: u.isAdmin || false,
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取收藏列表（必须在 :userId 之前）──
  http.get("/api/users/favorites", ({ request }) => {
    const auth = withAuth(request);
    if (!auth.ok) return auth.res;

    const userId = auth.user.userId;
    const favIds = store.favorites[userId] || [];

    // 合并需求和信息，筛选出被收藏的项
    const allContent = [...store.demands, ...store.informations];
    const items = allContent.filter((c) => favIds.includes(c.contentId));

    return new Response(
      JSON.stringify({
        data: { items, total: items.length, page: 1, pageSize: 100 },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取指定用户信息 ──
  http.get("/api/users/:userId", ({ request, params }) => {
    const auth = withAuth(request);
    if (!auth.ok) return auth.res;

    const userId =
      params.userId === "current" || params.userId === "me"
        ? auth.user.userId
        : params.userId;
    const user = store.users.find((u) => u.userId === userId);
    if (!user) {
      return new Response(JSON.stringify({ message: "用户不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }
    return new Response(
      JSON.stringify({
        data: {
          userId: user.userId,
          studentId: user.studentId,
          nickname: user.nickname,
          campus: user.campus,
          email: user.email,
          avatarUrl: user.avatarUrl,
          identity: "普通用户",
          credit: 100,
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 更新个人资料 ──
  http.put("/api/users/:userId/profile", async ({ request, params }) => {
    const auth = withAuth(request);
    if (!auth.ok) return auth.res;
    const user = store.users.find((u) => u.userId === params.userId);
    if (!user) {
      return new Response(JSON.stringify({ message: "用户不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }
    const { nickname, campus, email, avatarUrl } = await request.json();
    if (nickname) user.nickname = nickname;
    if (campus) user.campus = campus;
    if (email) user.email = email;
    if (avatarUrl) user.avatarUrl = avatarUrl;
    return new Response(
      JSON.stringify({
        data: {
          userId: user.userId,
          studentId: user.studentId,
          nickname: user.nickname,
          campus: user.campus,
          email: user.email,
          avatarUrl: user.avatarUrl,
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 修改密码 ──
  http.put("/api/users/:userId/password", async ({ request, params }) => {
    const auth = withAuth(request);
    if (!auth.ok) return auth.res;
    const user = store.users.find((u) => u.userId === params.userId);
    if (!user) {
      return new Response(JSON.stringify({ message: "用户不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }
    const { oldPassword, newPassword, confirmPassword } = await request.json();
    if (user.password !== oldPassword) {
      return new Response(JSON.stringify({ message: "旧密码错误" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }
    if (newPassword !== confirmPassword) {
      return new Response(JSON.stringify({ message: "新密码两次输入不一致" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }
    user.password = newPassword;
    return new Response(JSON.stringify({ data: null }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 注销账户 ──
  http.delete("/api/users/:userId", ({ request, params }) => {
    const auth = withAuth(request);
    if (!auth.ok) return auth.res;
    const idx = store.users.findIndex((u) => u.userId === params.userId);
    if (idx === -1) {
      return new Response(JSON.stringify({ message: "用户不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }
    store.users.splice(idx, 1);
    return new Response(JSON.stringify({ data: null }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 获取用户发布的需求列表 ──
  http.get("/api/users/:userId/demands", ({ request, params }) => {
    const auth = withAuth(request);
    if (!auth.ok) return auth.res;

    const userId =
      params.userId === "current" || params.userId === "me"
        ? auth.user.userId
        : params.userId;

    const items = store.demands
      .filter((d) => d.authorId === userId)
      .sort((a, b) => b.contentId.localeCompare(a.contentId));

    return new Response(
      JSON.stringify({
        data: { items, total: items.length, page: 1, pageSize: 100 },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取用户发布的资讯列表 ──
  http.get("/api/users/:userId/information", ({ request, params }) => {
    const auth = withAuth(request);
    if (!auth.ok) return auth.res;

    const userId =
      params.userId === "current" || params.userId === "me"
        ? auth.user.userId
        : params.userId;

    const items = store.informations
      .filter((i) => i.authorId === userId)
      .sort((a, b) => b.contentId.localeCompare(a.contentId));

    return new Response(
      JSON.stringify({
        data: { items, total: items.length, page: 1, pageSize: 100 },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取用户收藏列表 ──
  http.get("/api/users/:userId/favorites", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const targetUserId =
      params.userId === "current" ||
      params.userId === "me" ||
      params.userId === "favorites"
        ? user.userId
        : params.userId;
    const favIds = store.favorites[targetUserId] || [];

    // 合并需求和信息，筛选出被收藏的项
    const allContent = [...store.demands, ...store.informations];
    const items = allContent.filter((c) => favIds.includes(c.contentId));

    return new Response(
      JSON.stringify({
        data: { items, total: items.length, page: 1, pageSize: 100 },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),
];
