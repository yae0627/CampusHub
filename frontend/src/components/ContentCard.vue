<script setup>
import { computed } from "vue";
import { ThumbsUp, Star, PreviewOpen, Comment } from "@icon-park/vue-next";
import { toChineseDemandStatus } from "../utils/statusConverter";

const props = defineProps({
  item: {
    type: Object,
    required: true,
  },
});

const emit = defineEmits([
  "click",
  "toggleFavorite",
  "toggleLike",
  "authorClick",
]);

const isDemand = computed(
  () =>
    props.item.type === "demand" || props.item.id?.toString().startsWith("d-"),
);

const displayImage = computed(() => {
  if (props.item.image) return props.item.image;
  if (props.item.images && props.item.images.length > 0)
    return props.item.images[0];
  return null;
});

const handleCardClick = () => {
  emit("click", props.item);
};

const handleFavorite = (e) => {
  e.stopPropagation();
  emit("toggleFavorite", props.item);
};

const handleLike = (e) => {
  e.stopPropagation();
  emit("toggleLike", props.item);
};

const handleAuthor = (e) => {
  e.stopPropagation();
  emit("authorClick", props.item.authorId);
};

const authorDisplayName = computed(
  () => props.item.author || props.item.authorName || "未知",
);
</script>

<template>
  <article class="common-card" @click="handleCardClick">
    <!-- 收藏按钮 -->
    <button
      :class="['favorite-toggle', { 'favorite-toggle--active': item.favorite }]"
      type="button"
      @click="handleFavorite"
    >
      <Star
        :theme="item.favorite ? 'filled' : 'outline'"
        size="18"
        fill="currentColor"
        style="vertical-align: middle; transform: translateY(2.5px)"
      />
    </button>

    <!-- 需求状态徽章（封面左上角） -->
    <span
      v-if="isDemand && item.status"
      :class="['demand-status-badge', `demand-status--${item.status.toLowerCase()}`]"
    >
      {{ toChineseDemandStatus(item.status) }}
    </span>

    <!-- 封面图 -->
    <div class="card-cover">
      <img
        v-if="displayImage"
        :src="displayImage"
        alt="封面"
        class="cover-image"
      />
      <div v-else class="cover-empty">{{ item.title }}</div>
    </div>

    <!-- 作者行 -->
    <div class="author-row" @click="handleAuthor">
      <span class="author-avatar">{{ authorDisplayName.slice(0, 1) }}</span>
      <span class="author-name">{{ authorDisplayName }}</span>
    </div>

    <!-- 详情内容 -->
    <div class="card-detail">
      <h3 class="card-title">{{ item.title }}</h3>

      <!-- 需求特定元数据 -->
      <div v-if="isDemand" class="demand-meta">
        <div class="demand-meta-top">
          <p v-if="item.reward" class="reward">{{ item.reward }}</p>
          <span v-if="item.campus" class="campus-tag">{{ item.campus }}</span>
        </div>
        <div v-if="item.location" class="demand-location">详细地址：{{ item.location }}</div>
      </div>

      <!-- 资讯特定元数据 -->
      <div
        v-else-if="item.type === 'information' || item.type === 'info'"
        class="info-meta"
      >
        <div class="stats">
          <span><PreviewOpen size="12" style="vertical-align: middle; transform: translateY(2.5px)" /> {{ item.views || 0 }}</span>
          <span><Comment size="12" style="vertical-align: middle; transform: translateY(2.5px)" /> {{ item.comments || 0 }}</span>
        </div>
        <button
          v-if="item.likes !== undefined"
          :class="['like-toggle', { 'like-toggle--active': item.liked }]"
          type="button"
          @click="handleLike"
        >
          <ThumbsUp theme="outline" size="12" style="vertical-align: middle; transform: translateY(2.5px)" /> {{ item.likes }}
        </button>
      </div>
    </div>
  </article>
</template>

<style scoped>
.common-card {
  background: var(--bg-card);
  border: 1px solid var(--line-default);
  border-radius: 16px;
  overflow: hidden;
  transition: all 0.2s ease;
  position: relative;
  display: flex;
  flex-direction: column;
  break-inside: avoid;
  margin-bottom: 16px;
}

.common-card:hover {
  box-shadow: var(--shadow-hover);
  transform: translateY(-4px);
}

.favorite-toggle {
  position: absolute;
  top: 8px;
  right: 8px;
  z-index: 2;
  width: 30px;
  height: 30px;
  padding: 0;
  border: 0;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(4px);
  border-radius: 50%;
  cursor: pointer;
  display: grid;
  place-items: center;
  transition: all 0.2s ease;
  color: #94a3b8;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.favorite-toggle:hover {
  transform: scale(1.1);
  background: white;
  color: var(--warning);
}

.favorite-toggle--active {
  color: var(--warning);
}

.demand-status-badge {
  position: absolute;
  top: 8px;
  left: 8px;
  z-index: 2;
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 0.7rem;
  font-weight: 700;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(4px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.demand-status--open {
  color: #166534;
  background: rgba(220, 252, 231, 0.9);
}

.demand-status--in_progress {
  color: #1e40af;
  background: rgba(219, 234, 254, 0.9);
}

.demand-status--completed {
  color: #6b21a8;
  background: rgba(243, 232, 255, 0.9);
}

.demand-status--canceled {
  color: #991b1b;
  background: rgba(254, 226, 226, 0.9);
}

.demand-status--expired {
  color: #78716c;
  background: rgba(245, 245, 244, 0.9);
}

.card-cover {
  width: 100%;
  min-height: 160px;
  background: var(--bg-soft);
  display: grid;
  place-items: center;
  cursor: pointer;
  overflow: hidden;
}

.cover-image {
  width: 100%;
  height: auto;
  display: block;
}

.cover-empty {
  font-size: 1.2rem;
  font-weight: 800;
  color: var(--color-primary-hover);
  opacity: 0.5;
  padding: 16px;
  text-align: center;
  line-height: 1.35;
  display: -webkit-box;
  -webkit-line-clamp: 4;
  line-clamp: 4;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-word;
}

/* 订单样式已移回专门组件 OrderCard.vue */
.author-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px 4px;
  cursor: pointer;
}

.author-avatar {
  width: 20px;
  height: 20px;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 0.7rem;
  font-weight: 700;
}

.author-name {
  font-size: 0.75rem;
  color: var(--color-text);
  font-weight: 600;
}

.card-detail {
  padding: 4px 12px 12px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.card-title {
  margin: 0 0 8px;
  font-size: 0.95rem;
  color: var(--color-heading);
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.demand-meta {
  margin-top: auto;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.demand-meta-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.campus-tag {
  font-size: 0.7rem;
  padding: 1px 8px;
  border-radius: 999px;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  font-weight: 600;
  flex-shrink: 0;
}

.demand-location {
  font-size: 0.75rem;
  color: var(--color-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.info-meta {
  margin-top: auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  font-size: 0.8rem;
  color: var(--color-text-dim);
}

.reward {
  color: var(--warning);
  font-weight: 700;
  font-size: 1rem;
  margin: 0;
  flex-shrink: 0;
  white-space: nowrap;
}

.info-meta .stats {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.like-toggle {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  background: var(--color-primary-soft);
  color: var(--color-primary-hover);
  border: none;
  padding: 2px 8px;
  border-radius: 6px;
  font-size: 0.75rem;
  cursor: pointer;
  transition: all 0.2s;
}

.like-toggle--active {
  background: var(--color-primary);
  color: white;
}
</style>
