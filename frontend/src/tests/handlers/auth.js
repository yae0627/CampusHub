import { http } from "msw";
import { store } from "./state";

export const authHandlers = [
  // ── 注册 ──
  http.post("/api/auth/register", async ({ request }) => {
    const { studentId, password, nickname, campus } = await request.json();
    if (store.users.find((u) => u.studentId === studentId)) {
      return new Response(JSON.stringify({ message: "用户已存在" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }
    store.users.push({
      userId: "user-" + Date.now(),
      studentId,
      password,
      nickname,
      campus,
      email: "",
      avatarUrl: "",
    });
    return new Response(JSON.stringify({ message: "注册成功" }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  }),

  // ── 登录 ──
  http.post("/api/auth/login", async ({ request }) => {
    const { studentId, password } = await request.json();
    const user = store.users.find(
      (u) => u.studentId === studentId && u.password === password,
    );
    if (!user) {
      return new Response(JSON.stringify({ message: "学号或密码错误" }), {
        status: 401,
        headers: { "Content-Type": "application/json" },
      });
    }
    store.currentUserId = user.userId;
    return new Response(
      JSON.stringify({
        data: {
          token: "mock-token-" + studentId,
          userId: user.userId,
          studentId,
          nickname: user.nickname,
          campus: user.campus,
        },
      }),
      {
        status: 200,
        headers: { "Content-Type": "application/json" },
      },
    );
  }),
];
