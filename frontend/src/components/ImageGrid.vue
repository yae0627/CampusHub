<script setup>
import { ref, computed } from "vue";

const props = defineProps({
  images: {
    type: Array,
    default: () => [],
  },
});

const showModal = ref(false);
const previewImage = ref(null);

// 只显示前 9 张
const displayImages = computed(() => props.images.slice(0, 9));
const remainingCount = computed(() => Math.max(0, props.images.length - 9));

const openModal = () => {
  if (remainingCount.value > 0) {
    showModal.value = true;
  }
};

const openPreview = (img) => {
  previewImage.value = img;
};

const closePreview = () => {
  previewImage.value = null;
};
</script>

<template>
  <div class="image-grid-container">
    <div class="grid-layout">
      <div
        v-for="(img, index) in displayImages"
        :key="img.imageId || index"
        class="grid-item"
        @click="
          index === 8 && remainingCount > 0 ? openModal() : openPreview(img)
        "
      >
        <img :src="img.url" class="grid-img" alt="图片" />

        <!-- 第九个格子的 +X 遮罩 -->
        <div v-if="index === 8 && remainingCount > 0" class="more-overlay">
          <span class="count">+{{ remainingCount }}</span>
        </div>
      </div>
    </div>

    <!-- 所有图片预览模态框 -->
    <Teleport to="body">
      <div v-if="showModal" class="modal-mask" @click.self="showModal = false">
        <div class="modal-content glass-card">
          <div class="modal-header">
            <h3>所有图片 ({{ images.length }})</h3>
            <button class="close-btn" @click="showModal = false">
              &times;
            </button>
          </div>
          <div class="all-images-list">
            <img
              v-for="(img, idx) in images"
              :key="idx"
              :src="img.url"
              class="modal-img"
              @click="openPreview(img)"
            />
          </div>
        </div>
      </div>

      <!-- 单张图片放大预览 -->
      <div v-if="previewImage" class="preview-mask" @click="closePreview">
        <img :src="previewImage.url" class="zoomed-img" />
      </div>
    </Teleport>
  </div>
</template>

<style scoped>
.image-grid-container {
  width: 100%;
  max-width: 450px;
}

.grid-layout {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.grid-item {
  aspect-ratio: 1;
  position: relative;
  overflow: hidden;
  border-radius: 8px;
  cursor: pointer;
  background: var(--surface-card);
}

.grid-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.grid-item:hover .grid-img {
  transform: scale(1.05);
}

.more-overlay {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
}

.more-overlay .count {
  color: white;
  font-size: 1.5rem;
  font-weight: 700;
}

/* 模态框样式 */
.modal-mask,
.preview-mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.85);
  display: grid;
  place-items: center;
  z-index: 1000;
  backdrop-filter: blur(8px);
}

.modal-content {
  width: min(90vw, 600px);
  max-height: 80vh;
  padding: 24px;
  overflow-y: auto;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.close-btn {
  background: none;
  border: none;
  font-size: 2rem;
  color: var(--color-text);
  cursor: pointer;
}

.all-images-list {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.modal-img {
  width: 100%;
  aspect-ratio: 1;
  object-fit: cover;
  border-radius: 8px;
  cursor: zoom-in;
}

.zoomed-img {
  max-width: 90vw;
  max-height: 90vh;
  object-fit: contain;
  box-shadow: 0 0 40px rgba(0, 0, 0, 0.5);
}
</style>
