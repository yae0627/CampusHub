<script setup>
import { ref, watch } from "vue";
import { Plus, CloseSmall } from "@icon-park/vue-next";
import { uploadImage } from "../services/imageApi";

const props = defineProps({
  modelValue: {
    type: Array,
    default: () => [],
  },
  max: {
    type: Number,
    default: 0, // 0 = no limit
  },
});

const emit = defineEmits(["update:modelValue"]);

const uploaded = ref([]);
const uploading = ref(false);
const fileInput = ref(null);
const previewImageUrl = ref(null);

watch(
  () => props.modelValue,
  (val) => {
    // 外部清空时同步清空；外部传回纯ID时不覆盖已有的富对象
    if (!val || val.length === 0) {
      uploaded.value = [];
    }
  },
  { immediate: true },
);

function emitChange() {
  emit("update:modelValue", uploaded.value.map((img) => img.imageId));
}

function triggerPick() {
  if (props.max > 0 && uploaded.value.length >= props.max) return;
  fileInput.value?.click();
}

async function handleFiles(e) {
  const files = Array.from(e.target.files || []);
  if (!files.length) return;
  if (props.max > 0) {
    files.splice(props.max - uploaded.value.length);
  }

  uploading.value = true;
  for (const file of files) {
    try {
      const base64 = await readAsBase64(file);
      const res = await uploadImage(file.name, file.type, file.size, base64);
      const data = res?.data;
      uploaded.value.push({
        imageId: data.imageId,
        url: data.url,
        name: file.name,
      });
      emitChange();
    } catch (err) {
      console.error("图片上传失败:", file.name, err);
    }
  }
  uploading.value = false;
  // reset input so same file can be picked again
  e.target.value = "";
}

function removeImage(index) {
  uploaded.value.splice(index, 1);
  emitChange();
}

function openImagePreview(url) {
  previewImageUrl.value = url;
}

function closeImagePreview() {
  previewImageUrl.value = null;
}

function readAsBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(reader.result.split(",")[1]);
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
}
</script>

<template>
  <div class="image-uploader">
    <div class="thumb-list">
      <div
        v-for="(img, idx) in uploaded"
        :key="idx"
        class="thumb-item"
      >
        <img :src="img.url" :alt="img.name" @click="openImagePreview(img.url)" />
        <button class="thumb-remove" @click="removeImage(idx)">
          <CloseSmall size="12" fill="#fff" />
        </button>
      </div>
      <button
        v-if="max === 0 || uploaded.length < max"
        class="thumb-add"
        :disabled="uploading"
        @click="triggerPick"
      >
        <Plus size="28" />
      </button>
    </div>
    <span v-if="uploading" class="uploading-hint">上传中...</span>
    <input
      ref="fileInput"
      type="file"
      accept="image/*"
      multiple
      hidden
      @change="handleFiles"
    />
    <Teleport to="body">
      <div v-if="previewImageUrl" class="image-overlay" @click.self="closeImagePreview">
        <button class="image-overlay-close" @click="closeImagePreview">&times;</button>
        <img :src="previewImageUrl" class="image-overlay-img" />
      </div>
    </Teleport>
  </div>
</template>

<style scoped>
.image-uploader {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.thumb-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.thumb-item {
  position: relative;
  width: 72px;
  height: 72px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid var(--line-default);
}

.thumb-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  cursor: pointer;
}

.thumb-remove {
  position: absolute;
  top: 0;
  right: 0;
  width: 18px;
  height: 18px;
  border: none;
  background: rgba(0, 0, 0, 0.55);
  border-radius: 0 0 0 6px;
  cursor: pointer;
  display: grid;
  place-items: center;
}

.thumb-add {
  width: 72px;
  height: 72px;
  border-radius: 8px;
  border: 1px dashed var(--line-default);
  background: var(--bg-soft);
  cursor: pointer;
  display: grid;
  place-items: center;
  color: var(--color-text-soft);
  transition: all 0.2s;
}

.thumb-add:hover:not(:disabled) {
  border-color: var(--color-primary);
  color: var(--color-primary);
}

.uploading-hint {
  font-size: 0.8rem;
  color: var(--color-text-soft);
}

.image-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.85);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9999;
}

.image-overlay-img {
  max-width: 90vw;
  max-height: 90vh;
  object-fit: contain;
  border-radius: 8px;
}

.image-overlay-close {
  position: absolute;
  top: 16px;
  right: 20px;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: none;
  background: rgba(255, 255, 255, 0.2);
  color: white;
  font-size: 24px;
  cursor: pointer;
  display: grid;
  place-items: center;
}

.image-overlay-close:hover {
  background: rgba(255, 255, 255, 0.3);
}
</style>
