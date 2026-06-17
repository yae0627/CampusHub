import { useRouter } from "vue-router";
import {
  addFavorite,
  removeFavorite,
  likeInformation,
  unlikeInformation,
} from "../services/contentApi";
import { isLoggedIn } from "../services/httpClient";

/**
 * useContentActions - 统一内容点击与交互逻辑
 *
 * 返回值约定：
 * - handleToggleFavorite / handleToggleLike: 返回布尔值
 *   - true: 操作成功
 *   - false: 需要登录或操作失败
 * - goToDetail / goToAuthorSpace: 无返回值，仅做导航
 */
export function useContentActions() {
  const router = useRouter();

  const handleToggleFavorite = async (item) => {
    if (!isLoggedIn()) {
      router.push("/auth");
      return false; // 返回 false 表示需要登录
    }

    try {
      if (item.favorite) {
        await removeFavorite(item.rawId || item.id);
        item.favorite = false;
      } else {
        await addFavorite(item.rawId || item.id);
        item.favorite = true;
      }
      return true; // 返回 true 表示操作成功
    } catch (err) {
      console.error("操作收藏失败", err);
      return false; // 返回 false 表示操作失败
    }
  };

  const handleToggleLike = async (item) => {
    if (!isLoggedIn()) {
      router.push("/auth");
      return false; // 返回 false 表示需要登录
    }

    try {
      if (item.liked) {
        await unlikeInformation(item.rawId || item.id);
        item.liked = false;
        item.likes = (item.likes || 0) - 1;
      } else {
        await likeInformation(item.rawId || item.id);
        item.liked = true;
        item.likes = (item.likes || 0) + 1;
      }
      return true; // 返回 true 表示操作成功
    } catch (err) {
      console.error("操作点赞失败", err);
      return false; // 返回 false 表示操作失败
    }
  };

  const goToDetail = (item) => {
    const type = item.type;
    const id = item.rawId || item.id;

    if (type === "demand") {
      router.push(`/demand/${id}`);
    } else if (type === "information") {
      router.push(`/information/${id}`);
    } else if (type === "order") {
      router.push(`/orders/${id}`);
    }
  };

  const goToAuthorSpace = (authorId) => {
    if (!authorId) return;
    router.push(`/personal-space/${authorId}`);
  };

  return {
    handleToggleFavorite,
    handleToggleLike,
    goToDetail,
    goToAuthorSpace,
  };
}
