<template>
  <transition name="splash-fade">
    <div v-if="visible" class="splash" @click="skip" aria-hidden="true">
      <!-- 拨云见日：云后的一轮红日（光晕） -->
      <div class="sun"></div>

      <!-- 两扇“云”，初始合拢铺满全屏，随后向左右滑开 -->
      <div class="cloud cloud-left"></div>
      <div class="cloud cloud-right"></div>

      <!-- 中央品牌：logo + 名称 + 口号 -->
      <div class="brand">
        <img class="logo" src="/app-icon.svg" alt="吉智论坛" />
        <h1 class="name">吉智论坛</h1>
        <div class="rule"></div>
        <p class="slogan">吉&nbsp;智&nbsp;即&nbsp;是&nbsp;极&nbsp;致</p>
      </div>

      <span class="hint">轻触任意处跳过</span>
    </div>
  </transition>
</template>

<script setup>
import { computed, watch, onBeforeUnmount } from 'vue'
import { useIntroStore } from '@/stores/intro'

const intro = useIntroStore()
const visible = computed(() => intro.active)

let autoTimer = null

// 每次被触发（active 变 true）时，按动画时间线约 2.9s 后自动收起
watch(
  () => intro.active,
  (v) => {
    clearTimeout(autoTimer)
    if (v) autoTimer = setTimeout(() => intro.finish(), 2900)
  }
)

function skip() {
  clearTimeout(autoTimer)
  intro.finish()
}

onBeforeUnmount(() => clearTimeout(autoTimer))
</script>

<style scoped>
.splash {
  position: fixed;
  inset: 0;
  z-index: 9999;
  overflow: hidden;
  cursor: pointer;
  /* 兜底背景，云滑开后短暂露出的过渡色 */
  background: transparent;
}

/* 红日：位于两云之下、应用之上，云开时晕染而出 */
.sun {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 60vmax;
  height: 60vmax;
  transform: translate(-50%, -50%) scale(0.2);
  border-radius: 50%;
  background: radial-gradient(
    circle,
    rgba(255, 255, 255, 0.95) 0%,
    rgba(255, 244, 214, 0.55) 22%,
    rgba(255, 213, 128, 0.25) 40%,
    rgba(255, 213, 128, 0) 68%
  );
  opacity: 0;
  z-index: 1;
  animation: sun-rise 1.4s cubic-bezier(0.22, 1, 0.36, 1) 1.7s forwards;
}

/* 两扇云：品牌渐变，合拢时铺满全屏 */
.cloud {
  position: absolute;
  top: 0;
  height: 100%;
  width: 50.5%;
  z-index: 2;
}
.cloud-left {
  left: 0;
  background: linear-gradient(135deg, #6a5ae0 0%, #4f74e4 60%, #12b5e5 100%);
  transform: translateX(0);
  animation: part-left 1.1s cubic-bezier(0.76, 0, 0.24, 1) 1.85s forwards;
}
.cloud-right {
  right: 0;
  background: linear-gradient(225deg, #12b5e5 0%, #4f74e4 40%, #6a5ae0 100%);
  transform: translateX(0);
  animation: part-right 1.1s cubic-bezier(0.76, 0, 0.24, 1) 1.85s forwards;
}
/* 云的内侧柔光边缘，强化“云雾”质感 */
.cloud::after {
  content: '';
  position: absolute;
  top: 0;
  width: 12vw;
  height: 100%;
  background: radial-gradient(60% 60% at 50% 50%, rgba(255, 255, 255, 0.35), transparent 70%);
  filter: blur(6px);
}
.cloud-left::after {
  right: -6vw;
}
.cloud-right::after {
  left: -6vw;
}

/* 中央品牌 */
.brand {
  position: absolute;
  inset: 0;
  z-index: 3;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  color: #fff;
  text-align: center;
  animation: brand-out 0.6s ease 1.75s forwards;
}
.logo {
  width: 108px;
  height: 108px;
  border-radius: 26px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.28);
  transform: translateY(16px) scale(0.7);
  opacity: 0;
  animation: logo-in 0.9s cubic-bezier(0.22, 1, 0.36, 1) 0.15s forwards;
}
.name {
  margin: 0;
  font-size: 34px;
  font-weight: 800;
  letter-spacing: 6px;
  text-shadow: 0 2px 18px rgba(0, 0, 0, 0.25);
  opacity: 0;
  animation: fade-up 0.7s ease 0.7s forwards;
}
.rule {
  width: 0;
  height: 2px;
  border-radius: 2px;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.9), transparent);
  animation: rule-grow 0.7s ease 1s forwards;
}
.slogan {
  margin: 0;
  font-size: 16px;
  font-weight: 500;
  letter-spacing: 4px;
  color: rgba(255, 255, 255, 0.92);
  opacity: 0;
  animation: fade-up 0.7s ease 1.15s forwards;
}

.hint {
  position: absolute;
  bottom: 32px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 3;
  font-size: 12px;
  letter-spacing: 2px;
  color: rgba(255, 255, 255, 0.6);
  opacity: 0;
  animation: hint-in 0.6s ease 1.4s forwards;
}

/* 点击跳过时整块淡出 */
.splash-fade-leave-active {
  transition: opacity 0.35s ease;
}
.splash-fade-leave-to {
  opacity: 0;
}

@keyframes logo-in {
  to {
    transform: translateY(0) scale(1);
    opacity: 1;
  }
}
@keyframes fade-up {
  from {
    transform: translateY(12px);
    opacity: 0;
  }
  to {
    transform: translateY(0);
    opacity: 1;
  }
}
@keyframes rule-grow {
  to {
    width: 120px;
  }
}
@keyframes brand-out {
  to {
    transform: translateY(-14px) scale(1.06);
    opacity: 0;
    filter: blur(4px);
  }
}
@keyframes sun-rise {
  to {
    transform: translate(-50%, -50%) scale(1);
    opacity: 1;
  }
}
@keyframes part-left {
  to {
    transform: translateX(-100%);
  }
}
@keyframes part-right {
  to {
    transform: translateX(100%);
  }
}
@keyframes hint-in {
  to {
    opacity: 1;
  }
}

/* 窄屏适配 */
@media (max-width: 480px) {
  .name {
    font-size: 26px;
    letter-spacing: 4px;
  }
  .slogan {
    font-size: 13px;
  }
  .logo {
    width: 88px;
    height: 88px;
  }
}
</style>
