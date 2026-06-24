import { createRouter, createWebHistory } from "vue-router";

const routes = [
  {
    path: "/",
    redirect: "/home",
  },
  {
    path: "/home",
    name: "home",
    component: () => import("../views/HomeView.vue"),
  },
  {
    path: "/auth",
    name: "auth",
    component: () => import("../views/AuthView.vue"),
  },
  {
    path: "/profile",
    name: "profile",
    component: () => import("../views/ProfileView.vue"),
  },
  {
    path: "/favorites",
    name: "favorites",
    component: () => import("../views/FavoritesView.vue"),
    meta: { title: "收藏夹" },
  },
  {
    path: "/directory",
    name: "directory",
    component: () => import("../views/DirectoryView.vue"),
    meta: { title: "目录" },
  },
  {
    path: "/messages",
    name: "messages",
    component: () => import("../views/MessagesView.vue"),
    meta: { title: "消息中心" },
  },
  {
    path: "/messages/:participantId",
    name: "chat-detail",
    component: () => import("../views/ChatDetailView.vue"),
    meta: { title: "聊天" },
  },
  {
    path: "/notifications/:id",
    name: "notification-detail",
    component: () => import("../views/NotificationDetailView.vue"),
    meta: { title: "通知详情" },
  },
  {
    path: "/disputes",
    name: "disputes",
    component: () => import("../views/DisputeView.vue"),
    meta: { title: "纠纷中心" },
  },
  {
    path: "/credit",
    name: "credit",
    component: () => import("../views/CreditCenterView.vue"),
    meta: { title: "信用中心" },
  },
  {
    path: "/personal-space/:userId?",
    name: "personal-space",
    component: () => import("../views/PersonalSpaceView.vue"),
    meta: { title: "个人空间" },
  },
  {
    path: "/publish",
    name: "publish",
    component: () => import("../views/PublishView.vue"),
    meta: { title: "发布页面" },
  },
  {
    path: "/information/:id",
    name: "information-detail",
    component: () => import("../views/InformationDetailView.vue"),
    meta: { title: "咨询详情" },
  },
  {
    path: "/demand/:id",
    name: "demand-detail",
    component: () => import("../views/DemandDetailView.vue"),
    meta: { title: "需求详情" },
  },
  {
    path: "/orders/:id",
    name: "order-detail",
    component: () => import("../views/OrderDetailView.vue"),
    meta: { title: "订单详情" },
  },
  {
    path: "/disputes/:id",
    name: "dispute-detail",
    component: () => import("../views/DisputeDetailView.vue"),
    meta: { title: "纠纷详情" },
  },
  {
    path: "/chat/:conversationId/:participantId?",
    name: "chat",
    component: () => import("../views/PlaceholderView.vue"),
    meta: { title: "会话详情" },
  },
  {
    path: "/admin",
    name: "admin",
    component: () => import("../views/AdminView.vue"),
    meta: { title: "管理中心", requiresAdmin: true },
  },
  {
    path: "/:pathMatch(.*)*",
    name: "not-found",
    component: () => import("../views/PlaceholderView.vue"),
    meta: { title: "页面未找到" },
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

router.beforeEach((to, _from, next) => {
  if (to.meta.requiresAdmin) {
    const raw = localStorage.getItem("campushub_user");
    if (raw) {
      try {
        const user = JSON.parse(raw);
        if (user.isAdmin || user.identity === "ADMIN") {
          next();
          return;
        }
      } catch {
        // fall through to redirect
      }
    }
    next("/home");
    return;
  }
  next();
});

export default router;
