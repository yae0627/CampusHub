<script setup>
import { computed } from "vue";
import { ThumbsUp, Star, PreviewOpen, Comment } from "@icon-park/vue-next";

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

    <!-- 封面图 -->
    <div class="card-cover">
      <img
        v-if="displayImage"
        :src="displayImage"
        alt="封面"
        class="cover-image"
      />
      <div v-else class="cover-empty">暂无图片</div>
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
        <p v-if="item.reward" class="reward">{{ item.reward }}</p>
        <div class="meta-right">
          <span>{{ item.location }}</span>
        </div>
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
  height: 100%;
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

.card-cover {
  width: 100%;
  aspect-ratio: 1 / 1;
  background: var(--bg-soft);
  display: grid;
  place-items: center;
  cursor: pointer;
  overflow: hidden;
}

.cover-image {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.cover-empty {
  font-size: 0.8rem;
  color: var(--color-primary-hover);
  opacity: 0.6;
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

.demand-meta,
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

.meta-right {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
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
