<template>
  <div class="profile">
    <el-card class="profile-card" shadow="hover">
      <div class="head">
        <el-avatar :size="96" :src="avatarSrc">
          {{ user?.nickname?.[0] }}
        </el-avatar>
        <div class="name">{{ user?.nickname }}</div>
        <el-tag :type="user?.role === 'ADMIN' ? 'danger' : 'primary'" effect="light">
          {{ user?.role === 'ADMIN' ? '管理员' : '普通用户' }}
        </el-tag>
        <el-button class="pick-btn" :icon="Postcard" @click="triggerAvatarPick">
          更改头像
        </el-button>
      </div>

      <el-descriptions :column="1" border class="info">
        <el-descriptions-item label="昵称">
          <span class="nick-text">{{ user?.nickname }}</span>
          <el-button link type="primary" :icon="EditPen" @click="openNicknameDialog">修改</el-button>
        </el-descriptions-item>
        <el-descriptions-item label="学号">{{ user?.studentId }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">
          <span class="nick-text">{{ user?.email || '未绑定' }}</span>
          <el-button link type="primary" :icon="EditPen" @click="openEmailDialog">
            {{ user?.email ? '换绑' : '绑定' }}
          </el-button>
        </el-descriptions-item>
        <el-descriptions-item label="登录密码">
          <span class="nick-text">••••••</span>
          <el-button link type="primary" :icon="EditPen" @click="openPasswordDialog">修改</el-button>
        </el-descriptions-item>
        <el-descriptions-item label="用户 ID">{{ user?.id }}</el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ user?.createdAt }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-dialog v-model="nicknameDialogVisible" title="修改昵称" width="360px">
      <el-input
        v-model="nicknameInput"
        placeholder="请输入新昵称"
        maxlength="50"
        show-word-limit
        clearable
        @keyup.enter="onSaveNickname"
      />
      <template #footer>
        <el-button @click="nicknameDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="nicknameSaving" @click="onSaveNickname">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="passwordDialogVisible" title="修改密码" width="400px">
      <el-form label-position="top">
        <el-form-item label="当前密码">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" :prefix-icon="Lock" />
        </el-form-item>
        <el-form-item label="新密码（6-32 位）">
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="请输入新密码" maxlength="32" />
        </el-form-item>
        <el-form-item label="确认新密码">
          <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" maxlength="32" @keyup.enter="onSavePassword" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="passwordDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="passwordSaving" @click="onSavePassword">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="emailDialogVisible" :title="user?.email ? '换绑邮箱' : '绑定邮箱'" width="400px">
      <el-form label-position="top">
        <el-form-item label="邮箱地址">
          <el-input v-model="emailInput" placeholder="请输入新邮箱" :prefix-icon="Message" clearable />
        </el-form-item>
        <el-form-item label="验证码">
          <div class="code-row">
            <el-input v-model="emailCode" placeholder="邮箱验证码" :prefix-icon="Key" maxlength="6" />
            <el-button :disabled="emailCd > 0" :loading="emailSending" @click="onSendEmailCode">
              {{ emailCd > 0 ? `${emailCd}s 后重发` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="emailDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="emailSaving" @click="onSaveEmail">保存</el-button>
      </template>
    </el-dialog>

    <input
      ref="avatarInput"
      type="file"
      accept="image/jpeg,image/png,image/gif,image/webp"
      style="display: none"
      @change="onAvatarFileChange"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { Postcard, EditPen, Message, Key, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getUser, updateNickname, uploadAvatar, sendEmailCode, bindEmail, changePassword } from '@/api/user'

const userStore = useUserStore()
const user = computed(() => userStore.user)
const avatarInput = ref(null)

// 修改昵称
const nicknameDialogVisible = ref(false)
const nicknameInput = ref('')
const nicknameSaving = ref(false)

function openNicknameDialog() {
  nicknameInput.value = user.value?.nickname || ''
  nicknameDialogVisible.value = true
}

async function onSaveNickname() {
  const value = nicknameInput.value.trim()
  if (!value) {
    ElMessage.warning('昵称不能为空')
    return
  }
  if (value === user.value?.nickname) {
    nicknameDialogVisible.value = false
    return
  }
  nicknameSaving.value = true
  try {
    const updated = await updateNickname(value)
    userStore.setUser(updated)
    ElMessage.success('昵称修改成功')
    nicknameDialogVisible.value = false
  } catch {
    // request.js 拦截器已提示错误信息
  } finally {
    nicknameSaving.value = false
  }
}

// 头像地址：/uploads/xxx 走 vite 代理，直接拼给 img 即可
const avatarSrc = computed(() => user.value?.avatarUrl || undefined)

// 修改密码
const passwordDialogVisible = ref(false)
const passwordSaving = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

function openPasswordDialog() {
  pwdForm.oldPassword = ''
  pwdForm.newPassword = ''
  pwdForm.confirmPassword = ''
  passwordDialogVisible.value = true
}

async function onSavePassword() {
  if (!pwdForm.oldPassword) {
    ElMessage.warning('请输入当前密码')
    return
  }
  if (pwdForm.newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (pwdForm.newPassword !== pwdForm.confirmPassword) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  if (pwdForm.newPassword === pwdForm.oldPassword) {
    ElMessage.warning('新密码不能与当前密码相同')
    return
  }
  passwordSaving.value = true
  try {
    await changePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功')
    passwordDialogVisible.value = false
  } catch {
    // 拦截器已提示
  } finally {
    passwordSaving.value = false
  }
}

// 绑定/换绑邮箱
const emailDialogVisible = ref(false)
const emailInput = ref('')
const emailCode = ref('')
const emailSending = ref(false)
const emailSaving = ref(false)
const emailCd = ref(0)
let emailCdTimer = null

function openEmailDialog() {
  emailInput.value = ''
  emailCode.value = ''
  emailDialogVisible.value = true
}

function startEmailCountdown(seconds = 60) {
  emailCd.value = seconds
  emailCdTimer = setInterval(() => {
    emailCd.value--
    if (emailCd.value <= 0) clearInterval(emailCdTimer)
  }, 1000)
}

onUnmounted(() => clearInterval(emailCdTimer))

async function onSendEmailCode() {
  const value = emailInput.value.trim()
  if (!value) {
    ElMessage.warning('请先填写邮箱')
    return
  }
  emailSending.value = true
  try {
    await sendEmailCode(value)
    ElMessage.success('验证码已发送到新邮箱，请查收')
    startEmailCountdown()
  } catch {
    // 拦截器已提示
  } finally {
    emailSending.value = false
  }
}

async function onSaveEmail() {
  const value = emailInput.value.trim()
  if (!value) {
    ElMessage.warning('请输入邮箱')
    return
  }
  if (!/^\S+@\S+\.\S+$/.test(value)) {
    ElMessage.warning('邮箱格式不正确')
    return
  }
  if (!emailCode.value.trim()) {
    ElMessage.warning('请输入验证码')
    return
  }
  emailSaving.value = true
  try {
    const updated = await bindEmail({ email: value, code: emailCode.value.trim() })
    userStore.setUser(updated)
    ElMessage.success('邮箱绑定成功')
    emailDialogVisible.value = false
  } catch {
    // 拦截器已提示
  } finally {
    emailSaving.value = false
  }
}

onMounted(async () => {
  // 拉一次最新资料，保证信息是最新的
  if (user.value?.id) {
    try {
      const fresh = await getUser(user.value.id)
      userStore.setUser(fresh)
    } catch {
      // 网络异常时继续用本地缓存展示
    }
  }
})

function triggerAvatarPick() {
  avatarInput.value?.click()
}

async function onAvatarFileChange(e) {
  const file = e.target.files?.[0]
  e.target.value = '' // 重置，允许重复选择同一文件
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return
  }
  try {
    const updated = await uploadAvatar(file)
    userStore.setUser(updated)
    ElMessage.success('头像更新成功')
  } catch {
    // request.js 拦截器已提示错误信息
  }
}
</script>

<style scoped>
.profile {
  max-width: 560px;
  margin: 0 auto;
}
.profile-card {
  border-radius: 12px;
}
.head {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  padding: 8px 0 24px;
}
.name {
  font-size: 20px;
  font-weight: 700;
}
.pick-btn {
  margin-top: 4px;
}
.info {
  width: 100%;
}
.nick-text {
  margin-right: 8px;
}
.code-row {
  display: flex;
  gap: 8px;
  width: 100%;
}
.code-row .el-input {
  flex: 1;
}
</style>
