<script setup>
import { computed } from "vue";

const props = defineProps({
  as: {
    type: String,
    default: "span",
  },
  direction: {
    type: String,
    default: "right",
  },
  size: {
    type: Number,
    default: 16,
  },
  color: {
    type: String,
    default: "currentColor",
  },
  decorative: {
    type: Boolean,
    default: true,
  },
});

const validDirections = ["right", "down", "left", "up"];

const resolvedDirection = computed(() => {
  return validDirections.includes(props.direction) ? props.direction : "right";
});

const iconStyle = computed(() => {
  return {
    width: `${props.size}px`,
    height: `${props.size}px`,
    color: props.color,
  };
});
</script>

<template>
  <component
    :is="as"
    :class="['arrow-icon', `arrow-icon--${resolvedDirection}`]"
    :aria-hidden="decorative ? 'true' : undefined"
  >
    <svg
      class="arrow-icon__svg"
      viewBox="0 0 24 24"
      fill="none"
      :style="iconStyle"
    >
      <rect x="3" y="9" width="12" height="6" rx="3" fill="currentColor" />
      <path
        d="M13 6L19 12L13 18"
        stroke="currentColor"
        stroke-width="6"
        stroke-linecap="round"
        stroke-linejoin="round"
      />
    </svg>
    <span v-if="$slots.default" class="arrow-icon__label">
      <slot />
    </span>
  </component>
</template>

<style scoped>
.arrow-icon {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  line-height: 1;
}

.arrow-icon__svg {
  display: block;
  flex: none;
  transition: transform 0.2s ease;
}

.arrow-icon--down .arrow-icon__svg {
  transform: rotate(90deg);
}

.arrow-icon--left .arrow-icon__svg {
  transform: rotate(180deg);
}

.arrow-icon--up .arrow-icon__svg {
  transform: rotate(-90deg);
}

.arrow-icon__label {
  font-weight: 600;
}
</style>
