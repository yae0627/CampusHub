import { http } from "msw";
import { store, getCurrentUser } from "./state";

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

function findContent(contentId) {
  if (contentId.startsWith("d-"))
    return store.demands.find((d) => d.contentId === contentId);
  return store.informations.find((i) => i.contentId === contentId);
}

export const interactionHandlers = [
  // ── 点赞 ──
  http.post(
    "/api/contents/information/:contentId/like",
    ({ request, params }) => {
      if (!getCurrentUser(request)) return unauthRes();
      const info = store.informations.find(
        (i) => i.contentId === params.contentId,
      );
      if (!info) return notFoundRes();
      info.likeCount = (info.likeCount || 0) + 1;
      return new Response(
        JSON.stringify({
          data: {
            contentId: params.contentId,
            likeCount: info.likeCount,
            message: "点赞成功",
          },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    },
  ),

  http.delete(
    "/api/contents/information/:contentId/like",
    ({ request, params }) => {
      if (!getCurrentUser(request)) return unauthRes();
      const info = store.informations.find(
        (i) => i.contentId === params.contentId,
      );
      if (!info) return notFoundRes();
      info.likeCount = Math.max(0, (info.likeCount || 0) - 1);
      return new Response(
        JSON.stringify({
          data: {
            contentId: params.contentId,
            likeCount: info.likeCount,
            message: "取消点赞成功",
          },
        }),
        { status: 200, headers: { "Content-Type": "application/json" } },
      );
    },
  ),

  // ── 收藏 ──
  http.post("/api/contents/:contentId/favorites", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();
    if (!findContent(params.contentId)) return notFoundRes();

    // 初始化并添加收藏
    if (!store.favorites[user.userId]) store.favorites[user.userId] = [];
    if (!store.favorites[user.userId].includes(params.contentId)) {
      store.favorites[user.userId].push(params.contentId);
    }

    return new Response(
      JSON.stringify({
        data: { contentId: params.contentId, message: "收藏成功" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  http.delete("/api/contents/:contentId/favorites", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();
    if (!findContent(params.contentId)) return notFoundRes();

    if (store.favorites[user.userId]) {
      store.favorites[user.userId] = store.favorites[user.userId].filter(
        (id) => id !== params.contentId,
      );
    }

    return new Response(
      JSON.stringify({
        data: { contentId: params.contentId, message: "取消收藏成功" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 发布评论 (通用) ──
  http.post("/api/comments", async ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const {
      targetId,
      text: commentContent,
      parentId,
      targetUserName,
      targetType,
    } = await request.json();
    const target = findContent(targetId);
    if (!target && !parentId) return notFoundRes();

    // 将 CONTENT 类型映射回原始类型以便存储和查询
    const storeTargetType = targetType === "CONTENT"
      ? (targetId?.startsWith("d-") ? "demand" : "information")
      : (targetType || "information");

    const newComment = {
      commentId: `c-${Date.now()}`,
      targetId:
        targetId ||
        (parentId
          ? store.comments.find((c) => c.commentId === parentId)?.targetId
          : null),
      targetType: storeTargetType,
      authorId: user.userId,
      authorName: user.nickname,
      authorAvatar: user.avatarUrl || null,
      text: commentContent,
      createdDate: new Date().toISOString(),
      parentId: parentId || null,
      likeCount: 0,
    };

    if (!store.comments) store.comments = [];
    store.comments.push(newComment);

    if (target) {
      target.commentCount = (target.commentCount || 0) + 1;
    }

    return new Response(
      JSON.stringify({
        data: { ...newComment, message: "评论成功" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 获取评论列表 (通用) ──
  http.get("/api/comments", ({ request }) => {
    const url = new URL(request.url);
    const targetId = url.searchParams.get("targetId");
    const targetType = url.searchParams.get("targetType") || "information";

    const allComments = (store.comments || []).filter((c) => {
      const idMatch = c.targetId === targetId;
      if (targetType === "CONTENT") {
        return idMatch && (c.targetType === "information" || c.targetType === "demand" || c.targetType === "CONTENT");
      }
      return idMatch && c.targetType === targetType;
    });
    allComments.sort(
      (a, b) => new Date(a.createdDate) - new Date(b.createdDate),
    );

    return new Response(
      JSON.stringify({
        data: {
          items: allComments,
          total: allComments.length,
          page: 1,
          pageSize: 100,
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 评论点赞 (切换) ──
  http.post("/api/comments/:commentId/like", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();
    const comment = store.comments.find(
      (c) => c.commentId === params.commentId,
    );
    if (!comment) return notFoundRes();

    if (!store.commentLikes) store.commentLikes = {};
    if (!store.commentLikes[user.userId]) store.commentLikes[user.userId] = [];

    const alreadyLiked = store.commentLikes[user.userId].includes(
      params.commentId,
    );

    if (!alreadyLiked) {
      store.commentLikes[user.userId].push(params.commentId);
      comment.likeCount = (comment.likeCount || 0) + 1;
    }

    return new Response(
      JSON.stringify({
        data: {
          commentId: params.commentId,
          likeCount: comment.likeCount,
          liked: true,
          message: "点赞成功",
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  http.delete("/api/comments/:commentId/like", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();
    const comment = store.comments.find(
      (c) => c.commentId === params.commentId,
    );
    if (!comment) return notFoundRes();

    if (store.commentLikes && store.commentLikes[user.userId]) {
      const index = store.commentLikes[user.userId].indexOf(params.commentId);
      if (index > -1) {
        store.commentLikes[user.userId].splice(index, 1);
        comment.likeCount = Math.max(0, (comment.likeCount || 0) - 1);
      }
    }

    return new Response(
      JSON.stringify({
        data: {
          commentId: params.commentId,
          likeCount: comment.likeCount,
          liked: false,
          message: "取消点赞成功",
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),
];
