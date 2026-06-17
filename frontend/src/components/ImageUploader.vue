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

watch(
  () => props.modelValue,
  (val) => {
    uploaded.value = [...val];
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
        <img :src="img.url" :alt="img.name" />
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
</style>
