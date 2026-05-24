import "./assets/main.css";

const startApp = async () => {
  if (import.meta.env.DEV) {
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
