import promptAction from '@ohos.promptAction';
import router from '@ohos.router';
import { agentChat, AgentChatRequest } from '../common/AgentApi';

interface NavItem {
  label: string;
  url: string;
}

const NAV_ITEMS: NavItem[] = [
  { label: '主页 / Dashboard', url: 'pages/Main' },
  { label: '学习计划列表', url: 'pages/StudyPlan' },
  { label: '添加学习计划', url: 'pages/AddStudyPlan' },
  { label: '个性化计划设置', url: 'pages/PersonalizedPlanSetup' },
  { label: '学习会话', url: 'pages/StudySession' },
  { label: '学习报告', url: 'pages/Report' },
  { label: '日常任务', url: 'pages/DailyTask' },
  { label: '每日一句', url: 'pages/DailySentence' },
  { label: '对话规划', url: 'pages/ConversationPlanner' },
  { label: '考试练习', url: 'pages/ExamPractice' },
  { label: '模考', url: 'pages/MockExam' },
  { label: '真题选择', url: 'pages/RealExamSelect' },
  { label: '真题播放', url: 'pages/RealExamPlayer' },
  { label: '章节练习列表', url: 'pages/SectionPracticeList' },
  { label: '错题本', url: 'pages/WrongQuestion' },
  { label: 'DeepSeek Chat', url: 'pages/DeepSeekChat' },
  { label: '文本翻译', url: 'pages/TextTranslation' },
  { label: '拍照翻译', url: 'pages/CameraTranslation' },
  { label: '登录', url: 'pages/Login' },
  { label: '注册', url: 'pages/Register' },
  { label: '个人资料', url: 'pages/Profile' },
  { label: '编辑资料', url: 'pages/EditProfile' },
  { label: '设置', url: 'pages/Settings' },
  { label: '更多', url: 'pages/More' },
];

@Entry
@Component
struct Index {
  @State baseUrl: string = 'http://10.0.2.2:3000';
  @State input: string = '';
  @State output: string = '';
  @State sessionId: string = '';
  @State loading: boolean = false;
  @State mode: 'chat' | 'plan' | 'writing' = 'chat';
  @State writingTask: string = 'CET6: Should college students take part-time jobs?';

  private stableUserId(): string {
    return 'harmony_user';
  }

  private async send() {
    if (!this.baseUrl.trim()) {
      promptAction.showToast({ message: '请先填写后端地址' });
      return;
    }
    if (!this.input.trim()) {
      promptAction.showToast({ message: '请输入内容' });
      return;
    }

    if (this.mode === 'writing' && !this.writingTask.trim()) {
      promptAction.showToast({ message: '请填写写作题目' });
      return;
    }

    this.loading = true;
    try {
      let req: AgentChatRequest = {
        userId: this.stableUserId(),
        sessionId: this.sessionId ? this.sessionId : undefined,
        message: this.input,
        intent: this.mode,
      };

      if (this.mode === 'writing') {
        req = {
          ...req,
          message: '请批改并评分',
          writing: {
            task: this.writingTask,
            text: this.input,
          },
        };
      }

      const resp = await agentChat(this.baseUrl, req);

      if (resp.sessionId) {
        this.sessionId = resp.sessionId;
      }

      if (this.mode === 'writing') {
        const wf = resp.writingFeedback ? JSON.stringify(resp.writingFeedback) : '';
        this.output = resp.assistantMessage ?? wf ?? JSON.stringify(resp);
      } else if (this.mode === 'plan') {
        const plan = resp.plan ? JSON.stringify(resp.plan) : '';
        this.output = resp.assistantMessage ?? plan ?? JSON.stringify(resp);
      } else {
        this.output = resp.assistantMessage ?? JSON.stringify(resp);
      }
    } catch (e) {
      const msg = e instanceof Error ? e.message : String(e);
      this.output = `请求失败：${msg}`;
    } finally {
      this.loading = false;
    }
  }

  build() {
    Column({ space: 12 }) {
      Text('AI 学习助手（HarmonyOS 端最小页）')
        .fontSize(18)
        .fontWeight(FontWeight.Bold)

      Row({ space: 8 }) {
        Button('聊天').onClick(() => this.mode = 'chat')
        Button('计划').onClick(() => this.mode = 'plan')
        Button('写作批改').onClick(() => this.mode = 'writing')
      }

      TextInput({ text: this.baseUrl, placeholder: '后端地址，例如 http://10.0.2.2:3000' })
        .onChange(v => this.baseUrl = v)

      if (this.mode === 'writing') {
        TextInput({ text: this.writingTask, placeholder: '写作题目（task）' })
          .onChange(v => this.writingTask = v)
      }

      TextInput({ text: this.input, placeholder: '输入要发送的内容' })
        .onChange(v => this.input = v)

      Button(this.loading ? '发送中…' : '发送')
        .enabled(!this.loading)
        .onClick(() => this.send())

      Text('返回：')
        .fontSize(14)
        .fontWeight(FontWeight.Medium)

      Scroll() {
        Text(this.output)
          .fontSize(14)
      }
      .height('55%')
      .border({ width: 1, color: 0xFFE0E0E0 })
      .padding(8)

      Text('页面导航占位')
        .fontSize(14)
        .fontWeight(FontWeight.Medium)

      Scroll() {
        Column({ space: 8 }) {
          ForEach(NAV_ITEMS, (item: NavItem) => {
            Button(item.label)
              .type(ButtonType.Normal)
              .onClick(() => router.pushUrl({ url: item.url }))
          })
        }
      }
      .height('35%')
      .border({ width: 1, color: 0xFFD0D0D0 })
      .padding(8)
    }
    .padding(16)
    .width('100%')
    .height('100%')
  }
}