<template>
  <div class="login-page">
    <el-card class="login-card">
      <div class="logo">
        <el-icon :size="30"><ChatDotRound /></el-icon>
        <h2>吉智论坛</h2>
      </div>

      <el-tabs v-model="tab" stretch>
        <!-- 登录 -->
        <el-tab-pane label="登录" name="login">
          <el-form :model="loginForm" :rules="loginRules" ref="loginRef" @keyup.enter="onLogin">
            <el-form-item prop="account">
              <el-input v-model="loginForm.account" placeholder="学号 / 昵称" :prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="loginForm.password" type="password" show-password placeholder="密码" :prefix-icon="Lock" />
            </el-form-item>
            <el-button type="primary" class="submit" :loading="loading" @click="onLogin">登录</el-button>
            <div class="forgot-link">
              <el-button link type="primary" @click="tab = 'forgot'">忘记密码？</el-button>
            </div>
          </el-form>
        </el-tab-pane>

        <!-- 注册 -->
        <el-tab-pane label="注册" name="register">
          <el-form :model="regForm" :rules="regRules" ref="regRef">
            <el-form-item prop="studentId">
              <el-input v-model="regForm.studentId" placeholder="学号" :prefix-icon="Postcard" />
            </el-form-item>
            <el-form-item prop="nickname">
              <el-input v-model="regForm.nickname" placeholder="昵称" :prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="email">
              <el-input v-model="regForm.email" placeholder="邮箱（用于找回密码）" :prefix-icon="Message" />
            </el-form-item>
            <el-form-item prop="code">
              <div class="code-row">
                <el-input v-model="regForm.code" placeholder="邮箱验证码" :prefix-icon="Key" maxlength="6" />
                <el-button :disabled="regCd > 0" :loading="regSending" @click="onSendRegCode">
                  {{ regCd > 0 ? `${regCd}s 后重发` : '发送验证码' }}
                </el-button>
              </div>
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="regForm.password" type="password" show-password placeholder="密码（至少6位）" :prefix-icon="Lock" />
            </el-form-item>
            <el-button type="primary" class="submit" :loading="loading" @click="onRegister">注册</el-button>
          </el-form>
        </el-tab-pane>

        <!-- 找回密码 -->
        <el-tab-pane label="找回密码" name="forgot">
          <el-form :model="fpForm" :rules="fpRules" ref="fpRef">
            <el-form-item prop="account">
              <el-input v-model="fpForm.account" placeholder="要找回的账号（学号 / 昵称）" :prefix-icon="Postcard" />
            </el-form-item>
            <el-form-item prop="email">
              <el-input v-model="fpForm.email" placeholder="该账号绑定的邮箱" :prefix-icon="Message" />
            </el-form-item>
            <el-form-item prop="code">
              <div class="code-row">
                <el-input v-model="fpForm.code" placeholder="邮箱验证码" :prefix-icon="Key" maxlength="6" />
                <el-button :disabled="fpCd > 0" :loading="fpSending" @click="onSendForgotCode">
                  {{ fpCd > 0 ? `${fpCd}s 后重发` : '发送验证码' }}
                </el-button>
              </div>
            </el-form-item>
            <el-form-item prop="newPassword">
              <el-input v-model="fpForm.newPassword" type="password" show-password placeholder="新密码（至少6位）" :prefix-icon="Lock" />
            </el-form-item>
            <el-form-item prop="confirmPassword">
              <el-input v-model="fpForm.confirmPassword" type="password" show-password placeholder="确认新密码" :prefix-icon="Lock" />
            </el-form-item>
            <el-button type="primary" class="submit" :loading="loading" @click="onReset">重置密码</el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <div class="foot">
        <p class="foot-line">{{ appVersion }} · {{ versionDesc }}</p>
        <p class="foot-line">© {{ year }} {{ author }} · 保留所有权利</p>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { User, Lock, Postcard, Message, Key } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import {
  register as registerApi,
  sendRegisterCode,
  sendForgotCode,
  resetPassword
} from '@/api/user'
import { useUserStore } from '@/stores/user'
import { useIntroStore } from '@/stores/intro'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const intro = useIntroStore()

// 登录页底部版本与版权信息（以后改版/改描述只需改这里）
const appVersion = 'v1.0.0'
const versionDesc = '吉智论坛 · 校园智慧社区'
const author = '鸣川拓野'
const year = new Date().getFullYear()

const tab = ref('login')
const loading = ref(false)
const loginRef = ref()
const regRef = ref()
const fpRef = ref()

const loginForm = reactive({ account: '', password: '' })
const regForm = reactive({ studentId: '', nickname: '', email: '', code: '', password: '' })
const fpForm = reactive({ account: '', email: '', code: '', newPassword: '', confirmPassword: '' })

const loginRules = {
  account: [{ required: true, message: '请输入学号或昵称', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
const regRules = {
  studentId: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  code: [{ required: true, message: '请输入邮箱验证码', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ]
}
const fpRules = {
  account: [{ required: true, message: '请输入要找回的账号', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  code: [{ required: true, message: '请输入邮箱验证码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) =>
        value === fpForm.newPassword ? callback() : callback(new Error('两次输入的密码不一致')),
      trigger: 'blur'
    }
  ]
}

// ===== 验证码倒计时（注册 / 找回 各自独立）=====
const regCd = ref(0)
const fpCd = ref(0)
const regSending = ref(false)
const fpSending = ref(false)
const timers = []

function countdown(cdRef, seconds = 60) {
  cdRef.value = seconds
  const t = setInterval(() => {
    cdRef.value--
    if (cdRef.value <= 0) clearInterval(t)
  }, 1000)
  timers.push(t)
}

onUnmounted(() => timers.forEach(clearInterval))

async function onSendRegCode() {
  if (!regForm.email) {
    ElMessage.warning('请先填写邮箱')
    return
  }
  regSending.value = true
  try {
    await sendRegisterCode(regForm.email)
    ElMessage.success('验证码已发送，请查收邮箱')
    countdown(regCd)
  } catch {
    // 拦截器已提示
  } finally {
    regSending.value = false
  }
}

async function onSendForgotCode() {
  if (!fpForm.account) {
    ElMessage.warning('请先填写要找回的账号')
    return
  }
  if (!fpForm.email) {
    ElMessage.warning('请先填写邮箱')
    return
  }
  fpSending.value = true
  try {
    await sendForgotCode({ account: fpForm.account, email: fpForm.email })
    ElMessage.success('验证码已发送，请查收邮箱')
    countdown(fpCd)
  } catch {
    // 拦截器已提示
  } finally {
    fpSending.value = false
  }
}

function afterAuth() {
  const redirect = route.query.redirect
  // 先盖上「拨云见日」转场遮罩，再跳转到论坛页；
  // 遮罩浮于最上层，跳转完成后云层向两侧滑开、日晕露出身后已加载好的论坛。
  intro.trigger()
  router.push(redirect || '/posts')
}

async function onLogin() {
  await loginRef.value.validate()
  loading.value = true
  try {
    await userStore.login({ ...loginForm })
    ElMessage.success('登录成功')
    afterAuth()
  } finally {
    loading.value = false
  }
}

async function onRegister() {
  await regRef.value.validate()
  loading.value = true
  try {
    await registerApi({ ...regForm })
    ElMessage.success('注册成功，正在登录…')
    await userStore.login({ account: regForm.studentId, password: regForm.password })
    afterAuth()
  } finally {
    loading.value = false
  }
}

async function onReset() {
  await fpRef.value.validate()
  loading.value = true
  try {
    await resetPassword({
      account: fpForm.account,
      email: fpForm.email,
      code: fpForm.code,
      newPassword: fpForm.newPassword
    })
    ElMessage.success('密码重置成功，请用新密码登录')
    loginForm.account = ''
    loginForm.password = ''
    tab.value = 'login'
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--el-color-primary-light-9) 0%, var(--el-bg-color-page) 100%);
}
.login-card {
  width: 400px;
  border-radius: 12px;
}
.logo {
  text-align: center;
  color: var(--el-color-primary);
  margin-bottom: 8px;
}
.logo h2 {
  margin: 6px 0 0;
  font-size: 20px;
}
.submit {
  width: 100%;
  margin-top: 4px;
}
.forgot-link {
  width: 100%;
  text-align: right;
  margin-top: 8px;
}
.code-row {
  display: flex;
  gap: 8px;
  width: 100%;
}
.code-row .el-input {
  flex: 1;
}
.foot {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid var(--el-border-color-lighter);
  text-align: center;
}
.foot-line {
  margin: 2px 0;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
