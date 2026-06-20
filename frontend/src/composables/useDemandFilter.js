import { ref, computed } from "vue";

const STATUS_PRIORITY = {
  OPEN: 0,
  IN_PROGRESS: 1,
  COMPLETED: 2,
  CANCELED: 3,
  EXPIRED: 4,
};

export function useDemandFilter(demandListRef, options = {}) {
  const statusFilter = ref(options.defaultFilter || "");

  const filterTabs = [
    { key: "", label: "全部" },
    { key: "OPEN", label: "接单中" },
    { key: "IN_PROGRESS", label: "进行中" },
    { key: "COMPLETED", label: "已完成" },
  ];

  const sortedDemands = computed(() => {
    let list = (demandListRef.value || []).slice();
    // Sort by status priority, then by createdDate desc
    list.sort((a, b) => {
      const aPrio = STATUS_PRIORITY[a.status] ?? 99;
      const bPrio = STATUS_PRIORITY[b.status] ?? 99;
      if (aPrio !== bPrio) return aPrio - bPrio;
      return (b.publishedAt || "").localeCompare(a.publishedAt || "");
    });
    if (statusFilter.value) {
      list = list.filter((d) => d.status === statusFilter.value);
    }
    return list;
  });

  function setStatusFilter(key) {
    statusFilter.value = key;
  }

  return {
    statusFilter,
    filterTabs,
    sortedDemands,
    setStatusFilter,
  };
}
