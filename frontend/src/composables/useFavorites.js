import { ref, computed } from "vue";
import { useRoute } from "vue-router";
import { getMyFavorites } from "../services/userApi";
import { isLoggedIn as checkIsLoggedIn } from "../services/httpClient";
import { useContentMapper } from "./useContentMapper";

export function useFavorites() {
  const route = useRoute();
  const { mapDemandToCard, mapInformationToCard } = useContentMapper();

  const loading = ref(true);
  const error = ref(null);
  const notLoggedIn = ref(false);
  const activeTab = ref(route.query.tab || "demand");
  const keyword = ref("");

  const demandFavorites = ref([]);
  const infoFavorites = ref([]);

  const current = computed(() => {
    const list =
      activeTab.value === "demand"
        ? demandFavorites.value
        : infoFavorites.value;
    if (!keyword.value.trim()) return list;
    const kw = keyword.value.toLowerCase();
    return list.filter(
      (item) =>
        (item.title || "").toLowerCase().includes(kw) ||
        (item.author || "").toLowerCase().includes(kw) ||
        (item.location || "").toLowerCase().includes(kw) ||
        (item.reward || "").toLowerCase().includes(kw),
    );
  });

  async function fetchFavorites() {
    loading.value = true;
    error.value = null;
    notLoggedIn.value = false;

    if (!checkIsLoggedIn()) {
      notLoggedIn.value = true;
      loading.value = false;
      return;
    }

    try {
      const response = await getMyFavorites();
      let items = [];
      if (Array.isArray(response)) {
        items = response;
      } else if (response?.data) {
        items = Array.isArray(response.data)
          ? response.data
          : response.data.items || [];
      }

      demandFavorites.value = items
        .filter((item) => {
          const id = (item.contentId || item.id || "").toString();
          return item.type === "demand" || id.startsWith("d-");
        })
        .map((item) => mapDemandToCard(item))
        .filter(Boolean)
        .map((card) => ({ ...card, favorite: true }));

      infoFavorites.value = items
        .filter((item) => {
          const id = (item.contentId || item.id || "").toString();
          return (
            item.type === "information" ||
            item.type === "info" ||
            id.startsWith("i-")
          );
        })
        .map((item) => mapInformationToCard(item))
        .filter(Boolean)
        .map((card) => ({ ...card, favorite: true }));
    } catch (err) {
      error.value = err instanceof Error ? err.message : "加载收藏列表失败";
    } finally {
      loading.value = false;
    }
  }

  return {
    loading,
    error,
    notLoggedIn,
    activeTab,
    keyword,
    current,
    fetchFavorites,
  };
}
