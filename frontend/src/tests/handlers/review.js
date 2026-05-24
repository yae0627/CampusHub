import { http } from "msw";
import { store, getCurrentUser } from "./state";

function unauthRes() {
  return new Response(JSON.stringify({ message: "未登录" }), {
    status: 401,
    headers: { "Content-Type": "application/json" },
  });
}

export const reviewHandlers = [
  // ── 提交评价 ──
  http.post("/api/reviews", async ({ request }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const body = await request.json();
    const { orderId, score, content } = body;

    const order = store.orders.find((o) => o.orderId === orderId);
    if (!order) {
      return new Response(JSON.stringify({ message: "订单不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }

    const reviewId = `rev-${Date.now()}`;
    const newReview = {
      reviewId,
      orderId,
      fromUserId: user.userId,
      fromUserName: user.nickname,
      score,
      content,
      createdDate: new Date().toISOString(),
    };

    store.reviews.push(newReview);

    // 检查是否双方都评价了
    // 逻辑：找到该订单的所有评价
    const allReviewsForOrder = store.reviews.filter(
      (r) => r.orderId === orderId,
    );
    // 假设订单参与者只有 publisher 和 taker
    const hasPublisherRated = allReviewsForOrder.some(
      (r) => r.fromUserId === order.publisherId,
    );
    const hasTakerRated = allReviewsForOrder.some(
      (r) => r.fromUserId === order.takerId,
    );

    if (hasPublisherRated && hasTakerRated) {
      order.status = "已完成";
      order.rated = true; // 虽然这个 rated 在前端是针对当前用户的，但后端标记下总态
    } else {
      order.status = "待评价";
    }

    return new Response(
      JSON.stringify({
        data: {
          reviewId,
          message: "评价提交成功",
        },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 更新评价 ──
  http.put("/api/reviews/:reviewId", async ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const body = await request.json();
    const review = store.reviews.find((r) => r.reviewId === params.reviewId);
    if (!review) {
      return new Response(JSON.stringify({ message: "评价不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }

    if (review.fromUserId !== user.userId) {
      return new Response(JSON.stringify({ message: "无权修改他人评价" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    review.score = body.score ?? review.score;
    review.content = body.content ?? review.content;

    return new Response(
      JSON.stringify({
        data: { review, message: "评价更新成功" },
      }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  }),

  // ── 删除评价 ──
  http.delete("/api/reviews/:reviewId", async ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const index = store.reviews.findIndex(
      (r) => r.reviewId === params.reviewId,
    );
    if (index === -1) {
      return new Response(JSON.stringify({ message: "评价不存在" }), {
        status: 404,
        headers: { "Content-Type": "application/json" },
      });
    }

    if (store.reviews[index].fromUserId !== user.userId) {
      return new Response(JSON.stringify({ message: "无权删除他人评价" }), {
        status: 403,
        headers: { "Content-Type": "application/json" },
      });
    }

    store.reviews.splice(index, 1);
    return new Response(JSON.stringify({ message: "评价撤回成功" }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 获取订单的双方评价 ──
  http.get("/api/orders/:orderId/reviews", ({ request, params }) => {
    const user = getCurrentUser(request);
    if (!user) return unauthRes();

    const orderId = params.orderId;
    const order = store.orders.find((o) => o.orderId === orderId);
    if (!order) return notFoundRes();

    const allReviews = store.reviews.filter((r) => r.orderId === orderId);

    // 逻辑：当双方都评价完成后才能看到双方内容
    const hasPublisherRated = allReviews.some(
      (r) => r.fromUserId === order.publisherId,
    );
    const hasTakerRated = allReviews.some(
      (r) => r.fromUserId === order.takerId,
    );

    let visibleReviews = [];
    if (hasPublisherRated && hasTakerRated) {
      // 双方都评了，看到全部
      visibleReviews = allReviews;
    } else {
      // 只有一方评了，请求者只能看到自己的
      visibleReviews = allReviews.filter((r) => r.fromUserId === user.userId);
    }

    return new Response(JSON.stringify({ data: visibleReviews }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),
];
