<template>
  <div class="page-container create">
    <el-card class="card">
      <template #header>
        <div class="head">
          <span><el-icon><EditPen /></el-icon> 发布新帖</span>
        </div>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-position="top">
        <el-form-item label="发布到">
          <el-radio-group v-model="targetType" @change="onTargetTypeChange">
            <el-radio-button value="plaza">广场（全局分类）</el-radio-button>
            <el-radio-button value="group">吧内（我加入的吧）</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="给帖子起个标题" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item v-if="targetType === 'plaza'" label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="选择分类" style="width: 200px">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <template v-else>
          <el-form-item label="吧" prop="groupId">
            <div class="group-pick">
              <el-select
                v-model="form.groupId"
                placeholder="选择要发到的吧"
                style="width: 220px"
                @change="onGroupChange"
              >
                <el-option v-for="g in myGroups" :key="g.id" :label="g.name" :value="g.id" />
              </el-select>
              <el-button v-if="!myGroups.length" link type="primary" @click="router.push('/groups')">
                你还没加入任何吧，去吧广场看看？
              </el-button>
            </div>
          </el-form-item>
          <el-form-item label="板块" prop="boardId">
            <el-select v-model="form.boardId" placeholder="选择板块" style="width: 200px" :disabled="!form.groupId">
              <el-option v-for="b in groupBoards" :key="b.id" :label="b.name" :value="b.id" />
            </el-select>
          </el-form-item>
        </template>
        <el-form-item label="正文" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="8" placeholder="写点有意思的内容…" />
        </el-form-item>
        <el-form-item label="配图（可选）">
          <div class="media-wrap">
            <div class="media-row">
              <el-upload :show-file-list="false" accept="image/*" :http-request="onUploadImage">
                <el-button :icon="Picture" :loading="imageUploading">上传图片</el-button>
              </el-upload>
              <el-button :icon="MagicStick" :loading="aiImageLoading" @click="openAiImage">AI 配图</el-button>
            </div>
            <span v-if="!form.imageUrl" class="media-tip">支持 jpg/png/gif/webp/bmp，不超过 5MB；也可用 AI 生成一张配图</span>
            <div v-if="form.imageUrl" class="img-preview">
              <el-image
                :src="form.imageUrl"
                fit="cover"
                class="img-thumb"
                :preview-src-list="[form.imageUrl]"
                preview-teleported
              />
              <el-button link type="danger" :icon="Delete" @click="form.imageUrl = ''">移除图片</el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="视频（可选）">
          <div class="media-wrap">
            <el-upload :show-file-list="false" accept="video/*" :http-request="onUploadVideo">
              <el-button :icon="VideoCamera" :loading="videoUploading">
                {{ videoUploading ? '上传中，大文件请稍候…' : '上传视频' }}
              </el-button>
            </el-upload>
            <span v-if="!form.videoUrl" class="media-tip">支持 mp4/webm/mov 等，不超过 100MB</span>
            <div v-if="form.videoUrl" class="video-preview">
              <video :src="form.videoUrl" controls class="video-player"></video>
              <el-button link type="danger" :icon="Delete" @click="form.videoUrl = ''">移除视频</el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="onSubmit">发布</el-button>
          <el-button @click="router.back()">取消</el-button>
          <el-button type="success" plain :loading="aiLoading" :icon="MagicStick" @click="onAssist">
            AI 帮写
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- AI 帮写对话框 -->
    <el-dialog v-model="aiDialog" title="AI 发帖助手" width="480px">
      <el-form label-position="top">
        <el-form-item label="关键词 / 想法">
          <el-input v-model="aiKeywords" type="textarea" :rows="3" placeholder="输入几个关键词，让 AI 帮你生成帖子正文" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="aiDialog = false">取消</el-button>
        <el-button type="primary" :loading="aiLoading" @click="onGenerate">生成</el-button>
      </template>
    </el-dialog>

    <!-- AI 配图对话框 -->
    <el-dialog v-model="aiImageDialog" title="AI 生成配图" width="480px">
      <el-form label-position="top">
        <el-form-item label="画面描述">
          <el-input
            v-model="aiImagePrompt"
            type="textarea"
            :rows="3"
            placeholder="描述你想要的配图，例如：一只橘猫坐在窗台，阳光，插画风"
          />
        </el-form-item>
        <div class="media-tip">通义万相生成约需 10~30 秒，请耐心等待；生成完成后会自动作为帖子配图。</div>
      </el-form>
      <template #footer>
        <el-button @click="aiImageDialog = false">取消</el-button>
        <el-button type="primary" :loading="aiImageLoading" @click="onGenImage">
          {{ aiImageLoading ? '生成中，请稍候…' : '生成' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { EditPen, MagicStick, Picture, VideoCamera, Delete } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { createPost, listCategories, uploadMedia } from '@/api/post'
import { listMyGroups, getGroup } from '@/api/group'
import { assist, genImage } from '@/api/agent'
import { useDraftStore } from '@/stores/draft'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const categories = ref([])
const submitting = ref(false)
const draftStore = useDraftStore()

// 发布目标：plaza=广场帖（全局分类），group=吧帖（吧+板块）
const targetType = ref('plaza')
const myGroups = ref([])
const groupBoards = ref([])

const form = reactive({
  title: '', content: '', categoryId: null, groupId: null, boardId: null, imageUrl: '', videoUrl: ''
})
// 动态校验：广场帖必选分类，吧帖必选吧和板块
const rules = computed(() => ({
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入正文', trigger: 'blur' }],
  categoryId: targetType.value === 'plaza'
    ? [{ required: true, message: '请选择分类', trigger: 'change' }]
    : [],
  groupId: targetType.value === 'group'
    ? [{ required: true, message: '请选择要发到的吧', trigger: 'change' }]
    : [],
  boardId: targetType.value === 'group'
    ? [{ required: true, message: '请选择板块', trigger: 'change' }]
    : []
}))

function onTargetTypeChange() {
  formRef.value?.clearValidate(['categoryId', 'groupId', 'boardId'])
}

async function onGroupChange(groupId) {
  form.boardId = null
  groupBoards.value = []
  if (!groupId) return
  const detail = await getGroup(groupId)
  groupBoards.value = detail.boards || []
}

// AI 帮写
const aiDialog = ref(false)
const aiLoading = ref(false)
const aiKeywords = ref('')

// AI 配图（通义万相生图）
const aiImageDialog = ref(false)
const aiImagePrompt = ref('')
const aiImageLoading = ref(false)

function onAssist() {
  aiDialog.value = true
}

async function onGenerate() {
  if (!aiKeywords.value.trim()) {
    ElMessage.warning('请先输入关键词')
    return
  }
  aiLoading.value = true
  try {
    const cat = categories.value.find((c) => c.id === form.categoryId)
    const text = await assist({ keywords: aiKeywords.value, categoryName: cat?.name })
    form.content = text
    ElMessage.success('已生成，可继续编辑')
    aiDialog.value = false
  } finally {
    aiLoading.value = false
  }
}

function openAiImage() {
  // 默认用标题作为画面描述，用户可改
  aiImagePrompt.value = form.title || ''
  aiImageDialog.value = true
}

async function onGenImage() {
  if (!aiImagePrompt.value.trim()) {
    ElMessage.warning('请先输入画面描述')
    return
  }
  aiImageLoading.value = true
  try {
    const res = await genImage({ prompt: aiImagePrompt.value })
    form.imageUrl = res.url
    aiImageDialog.value = false
    ElMessage.success('AI 配图已生成并设为帖子配图')
  } catch {
    // request.js 拦截器已提示错误信息
  } finally {
    aiImageLoading.value = false
  }
}

// 媒体上传
const imageUploading = ref(false)
const videoUploading = ref(false)

async function onUploadImage({ file }) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return
  }
  imageUploading.value = true
  try {
    const res = await uploadMedia(file, 'image')
    form.imageUrl = res.url
    ElMessage.success('图片上传成功')
  } catch {
    // request.js 拦截器已提示错误信息
  } finally {
    imageUploading.value = false
  }
}

async function onUploadVideo({ file }) {
  if (file.size > 100 * 1024 * 1024) {
    ElMessage.error('视频不能超过 100MB')
    return
  }
  videoUploading.value = true
  try {
    const res = await uploadMedia(file, 'video')
    form.videoUrl = res.url
    ElMessage.success('视频上传成功')
  } catch {
    // request.js 拦截器已提示错误信息
  } finally {
    videoUploading.value = false
  }
}

async function onSubmit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    const payload = targetType.value === 'group'
      ? {
          title: form.title,
          content: form.content,
          imageUrl: form.imageUrl || undefined,
          videoUrl: form.videoUrl || undefined,
          groupId: form.groupId,
          boardId: form.boardId
        }
      : {
          title: form.title,
          content: form.content,
          imageUrl: form.imageUrl || undefined,
          videoUrl: form.videoUrl || undefined,
          categoryId: form.categoryId
        }
    const post = await createPost(payload)
    ElMessage.success('发布成功')
    router.push(`/posts/${post.id}`)
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  categories.value = await listCategories()
  myGroups.value = await listMyGroups()
  // 从吧主页「发帖」带 groupId 过来：自动切到吧内模式并选中
  const presetGroupId = Number(route.query.groupId)
  if (presetGroupId && myGroups.value.some((g) => g.id === presetGroupId)) {
    targetType.value = 'group'
    form.groupId = presetGroupId
    await onGroupChange(presetGroupId)
  }
  // 若从 AI 助手带了草稿过来：预填标题/正文，并按分类名匹配到真实 categoryId
  const d = draftStore.consume()
  if (d) {
    form.title = d.title || ''
    form.content = d.content || ''
    const matched = categories.value.find((c) => c.name === d.categoryName)
    if (matched) form.categoryId = matched.id
    ElMessage.success('已载入 AI 草稿，可继续编辑或补充配图后发布')
  }
})
</script>

<style scoped>
.create {
  max-width: 820px;
  margin: 0 auto;
}
.card {
  border-radius: 10px;
}
.head {
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 6px;
}
.media-wrap {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  width: 100%;
}
.media-row {
  display: flex;
  align-items: center;
  gap: 10px;
}
.group-pick {
  display: flex;
  align-items: center;
  gap: 12px;
}
.media-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.img-preview {
  display: flex;
  align-items: center;
  gap: 10px;
}
.img-thumb {
  width: 120px;
  height: 120px;
  border-radius: 8px;
  border: 1px solid var(--el-border-color-light);
}
.video-preview {
  width: 100%;
}
.video-player {
  width: 100%;
  max-height: 320px;
  border-radius: 8px;
  background: #000;
  margin-bottom: 4px;
}
</style>
