import { toChineseCampus } from "../utils/campusConverter";

/**
 * useContentMapper - 统一内容数据映射逻辑
 */
export function useContentMapper() {
  /**
   * 将后端需求数据转换为前端卡片格式
   */
  const mapDemandToCard = (item, favoriteIds = new Set()) => {
    if (!item) return null;
    const rawId = (item.contentId || item.id || "").toString();
    return {
      id: rawId,
      rawId,
      type: "demand",
      tag: (item.tags || [])[0] || "",
      title: item.title || "",
      reward: item.reward ? `${item.reward}元` : "面议",
      campus: toChineseCampus(item.campus) || "",
      location: item.location || "",
      publishedAt: item.createdDate || "",
      deadline: item.deadline || "",
      author: item.authorName || `用户${item.authorId}`,
      authorId: item.authorId,
      image:
        item.images && item.images.length > 0
          ? item.images[0].url || item.images[0]
          : "",
      favorite:
        item.favorited !== undefined ? item.favorited : favoriteIds.has(rawId),
      status: item.demandStatus || "",
    };
  };

  /**
   * 将后端资讯数据转换为前端卡片格式
   */
  const mapInformationToCard = (item, favoriteIds = new Set()) => {
    if (!item) return null;
    const rawId = (item.contentId || item.id || "").toString();
    return {
      id: rawId,
      rawId,
      type: "information",
      tag: (item.tags || [])[0] || "",
      title: item.title || "",
      author: item.authorName || `用户${item.authorId}`,
      authorId: item.authorId,
      image:
        item.images && item.images.length > 0
          ? item.images[0].url || item.images[0]
          : "",
      views: item.viewCount || 0,
      likes: item.likeCount || 0,
      comments: item.commentCount || 0,
      liked: item.liked || false,
      favorite:
        item.favorited !== undefined ? item.favorited : favoriteIds.has(rawId),
    };
  };

  /**
   * 将后端订单数据转换为前端卡片格式
   */
  const mapOrderToCard = (item, currentUserId) => {
    if (!item) return null;
    const rawId = (item.orderId || item.id || "").toString();
    return {
      id: rawId,
      rawId,
      orderNo: item.orderId,
      title: item.demandTitle || `订单#${rawId}`,
      type: "order",
      status: item.status,
      reward: item.reward
        ? `${item.reward}元`
        : item.amount
          ? `${item.amount}元`
          : "",
      location: item.location || item.campus || "",
      publisherId: item.publisherId,
      publisherName: item.publisherName,
      takerId: item.takerId,
      takerName: item.takerName,
      author: item.publisherId === currentUserId ? "我的发布" : "我的接单",
      pendingReviewDate: item.pendingReviewDate || null,
      image: "",
      favorite: false,
    };
  };

  return {
    mapDemandToCard,
    mapInformationToCard,
    mapOrderToCard,
  };
}
