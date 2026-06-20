import { ref, computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { getUserDemands, getUserInformation } from "../services/userApi";
import { getMyOrders } from "../services/orderApi";
import { getCurrentUser } from "../services/httpClient";
import { useContentMapper } from "./useContentMapper";
import { useDemandFilter } from "./useDemandFilter";

export function useDirectory() {
  const route = useRoute();
  const router = useRouter();
  const { mapDemandToCard, mapInformationToCard, mapOrderToCard } =
    useContentMapper();

  const keyword = ref(route.query.search || "");
  const activeTab = ref(route.query.tab || "demand");
  const loading = ref(false);
  const error = ref(null);
  const notLoggedIn = ref(false);

  const demandList = ref([]);
  const infoList = ref([]);
  const orderList = ref([]);

  const { statusFilter, filterTabs, sortedDemands, setStatusFilter } = useDemandFilter(demandList);

  const current = computed(() => {
    const source =
      activeTab.value === "demand"
        ? sortedDemands.value
        : activeTab.value === "info"
          ? infoList.value
          : orderList.value;
    const kw = keyword.value.trim().toLowerCase();
    return source.filter(
      (x) =>
        (x.title || "").toLowerCase().includes(kw) ||
        (x.orderNo || "").toString().toLowerCase().includes(kw),
    );
  });

  function syncStateToUrl() {
    const query = { ...route.query };
    query.tab = activeTab.value;
    if (keyword.value.trim()) {
      query.search = keyword.value.trim();
    } else {
      delete query.search;
    }
    router.replace({ query });
  }

  async function fetchDirectoryData() {
    try {
      loading.value = true;
      error.value = null;
      notLoggedIn.value = false;
      const user = getCurrentUser();
      const userId = user?.userId ?? user?.id;

      if (!userId) {
        notLoggedIn.value = true;
        return;
      }

      const [demands, infos, orders] = await Promise.all([
        getUserDemands(userId, { pageSize: 100 }).catch(() => null),
        getUserInformation(userId, { pageSize: 100 }).catch(() => null),
        getMyOrders({ pageSize: 100 }).catch(() => null),
      ]);

      const extractItems = (response) => {
        if (!response) return [];
        if (Array.isArray(response)) return response;
        if (response.data)
          return Array.isArray(response.data)
            ? response.data
            : response.data.items || [];
        return [];
      };

      demandList.value = extractItems(demands)
        .map((d) => mapDemandToCard(d))
        .filter(Boolean);
      infoList.value = extractItems(infos)
        .map((i) => mapInformationToCard(i))
        .filter(Boolean);
      orderList.value = extractItems(orders)
        .map((o) => mapOrderToCard(o, userId))
        .filter(Boolean);
    } catch (err) {
      error.value = err.message || "获取数据失败";
    } finally {
      loading.value = false;
    }
  }

  return {
    keyword,
    activeTab,
    loading,
    error,
    notLoggedIn,
    current,
    fetchDirectoryData,
    syncStateToUrl,
    statusFilter,
    filterTabs,
    setStatusFilter,
  };
}
