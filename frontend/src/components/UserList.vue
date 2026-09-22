<template>
  <div class="user-list">
    <el-empty v-if="!items.length" :description="empty" />
    <div v-for="u in items" :key="u.id" class="u-row">
      <el-avatar :size="42" :src="u.avatarUrl" class="pointer" @click="go(u.id)">
        {{ u.nickname?.[0] }}
      </el-avatar>
      <div class="u-info pointer" @click="go(u.id)">
        <div class="u-name">{{ u.nickname }}</div>
        <div class="u-sub">
          <span><b>{{ u.followingCount ?? 0 }}</b> 关注</span>
          <span><b>{{ u.followerCount ?? 0 }}</b> 粉丝</span>
        </div>
      </div>
      <el-button
        v-if="!isSelf(u)"
        size="small"
        :type="u.followedByMe ? 'default' : 'primary'"
        :loading="busy === u.id"
        @click="onToggle(u)"
      >
        {{ u.followedByMe ? '已关注' : '关注' }}
      </el-button>
      <el-tag v-else size="small" type="info" effect="plain">我</el-tag>
    </div>
  </div>
</template>

<script setup>


import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { toggleFollow } from '@/api/user'
import { useUserStore } from '@/stores/user'

const props = defineProps({
  items: { type: Array, default: () => [] },
  empty: { type: String, default: '暂无数据' }
})
const emit = defineEmits(['refresh'])

const router = useRouter()
const userStore = useUserStore()
const busy = ref(0)

function isSelf(u) {
  return u.id === userStore.user?.id
}
function go(id) {
  router.push(`/users/${id}`)
}

async function onToggle(u) {
  busy.value = u.id
  try {
    const { followed } = await toggleFollow(u.id)
    u.followedByMe = followed
    u.followerCount = (u.followerCount ?? 0) + (followed ? 1 : -1)
    ElMessage.success(followed ? '关注成功' : '已取消关注')
    emit('refresh')
  } finally {
    busy.value = 0
  }
}


</script>

<style scoped>


.u-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 4px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.u-row:last-child {
  border-bottom: none;
}
.pointer {
  cursor: pointer;
}
.u-info {
  flex: 1;
}
.u-name {
  font-size: 15px;
  font-weight: 600;
}
.u-sub {
  margin-top: 4px;
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.u-sub b {
  margin-right: 2px;
  color: var(--el-text-color-regular);
}


</style>
