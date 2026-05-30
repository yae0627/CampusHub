import "./assets/main.css";

const startApp = async () => {
  // VITE_USE_MOCK=true 时启动 MSW mock，否则走真实后端
  if (import.meta.env.VITE_USE_MOCK === "true") {
    const { worker } = await import("./tests/browser");
    await worker.start({
      onUnhandledRequest: "bypass",
      serviceWorker: {
        url: "/mockServiceWorker.js",
      },
    });
  }

  const { createApp } = await import("vue");
  const { default: App } = await import("./App.vue");
  const { default: router } = await import("./router");

  createApp(App).use(router).mount("#app");
};

startApp();
