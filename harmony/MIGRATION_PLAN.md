# Harmony Migration Plan

This document outlines how to port the Android app in `app/` to a HarmonyOS Stage (ArkTS) project under `harmony/` and produce a runnable HAP/HPK.

## Current state (Android)
- Entry: `MainActivity` plus ~25 activities (study plan, mock/real exams, AI chat, camera OCR/translation, profile/auth, wrong questions, daily sentence/task, settings).
- Key dependencies: OkHttp + Gson (network/JSON), Room (local DB), ViewBinding, CameraX + ML Kit OCR/Translate, MPAndroidChart, audio record permissions (speech features likely custom), JNI libs for Baidu ASR.
- Backend: `doubao-proxy` Node server for AI plan/chat (`/v1/agent/chat`).

## Target output (Harmony)
- A Stage project in `harmony/YourHarmonyProject` with ArkTS pages mirroring Android features.
- Network flows preserved against the same backend endpoints.
- Local data stored via Harmony data/relational store or preferences.
- Media (camera/OCR/translation/speech) replaced with Harmony equivalents or service calls.

## Phase 0: Bootstrap project
1) In DevEco Studio create Stage project (ArkTS, Empty Ability) at `harmony/YourHarmonyProject`.
2) Copy provided drop-in files:
   - `harmony/dropin/entry/src/main/ets/pages/Index.ets`
   - `harmony/dropin/entry/src/main/ets/common/AgentApi.ets`
3) Enable network permission in `entry/src/main/module.json5`: `ohos.permission.INTERNET`.
4) Run on emulator to verify the minimal agent chat page works against `doubao-proxy`.

## Phase 1: Shared contracts
- Define TS interfaces matching Android models in `app/src/main/java/com/example/mybighomework/model` (plans, tasks, user profile, wrong questions, exam sections, AI chat DTOs).
- Keep request/response JSON identical to backend to allow dual-stack.

## Phase 2: Navigation & page skeletons
Map Android activities to ArkTS pages (one Page per Activity; combine fragments where applicable):
- Core: Main, StudyPlan, AddStudyPlan, PersonalizedPlanSetup, StudySession, StudyPlan report.
- Practice/exam: ExamPractice, MockExam, RealExamSelect/Player, SectionPracticeList, WrongQuestion.
- AI/translation: DeepSeekChat, TextTranslation, CameraTranslation.
- User: Login, Register, Profile, EditProfile, Settings, More.
- Daily: DailyTask, DailySentence, ConversationPlanner.
Create `entry/src/main/ets/pages/...` folders mirroring this list, with simple navigable placeholders first.

## Phase 3: Networking layer
- Implement a Harmony service wrapper (ArkTS) analogous to Android OkHttp calls. Use `@ohos.net.http` for REST to backend (e.g., `doubao-proxy` `/v1/agent/chat`, other endpoints you need to expose).
- Centralize base URL and auth/session handling; reuse `AgentApi.ets` patterns.

## Phase 4: Data storage replacement
- Replace Room with Harmony relational store: `@ohos.data.relationalStore` (RDB) for plans, tasks, wrong questions, exam progress.
- For lightweight preferences, use `@ohos.data.preferences`.
- Migrate entity schemas to ArkTS RDB tables; write a migration script to seed any required defaults.

## Phase 5: UI components & state
- Convert ViewBinding-driven layouts to ArkTS declarative UI. Define reusable components for cards/lists, charts, and input forms.
- MPAndroidChart equivalents: use Harmony Canvas/Chart third-party if available; fallback to custom drawing or web view-based chart if needed.
- Handle form validation, loading/error states, and pagination consistent with Android flows.

## Phase 6: Media/ML features
- CameraX + ML Kit OCR/Translate:
  - Use Harmony camera APIs (`@ohos.multimedia.camera`, `@ohos.multimedia.image`).
  - OCR/translation: Harmony does not ship ML Kit; options are (a) integrate a Harmony OCR/translate SDK, (b) call a cloud OCR/translate API, or (c) bundle a native model if available. Choose based on license/performance.
- Baidu ASR JNI libs: find Harmony-native speech SDK; JNI libs here are Android-only and cannot be reused. If speech is required, pick a Harmony speech SDK or call cloud ASR.
- Audio record: use `@ohos.multimedia.audio`.

## Phase 7: Auth/user/profile
- Port login/register/profile flows to ArkTS pages; ensure token/session persistence via preferences/RDB.
- Migrate avatar/image handling using Harmony file access (`@ohos.file.fs`/media library) and permission prompts.

## Phase 8: Testing & packaging
- Unit/integration tests: use ArkTS UT where possible; stub backend with `doubao-proxy` mock responses.
- Build HAP/HPK via DevEco build/pack; sign with debug or release certs.
- Validate on emulator: navigation, data persistence, network calls, camera/OCR (if implemented), speech (if implemented).

## Known gaps/decisions needed
- Which OCR/translation/speech provider to use on Harmony (no direct ML Kit/Baidu JNI reuse).
- Charting library choice.
- Priority order of features if we phase delivery.

## Suggested incremental delivery
1) Base project + agent chat page (already provided drop-in).
2) Auth + main dashboard skeleton; connect to backend APIs.
3) Study plan/plan management + local storage.
4) Exam/practice + wrong-question persistence.
5) Translation/camera/OCR and speech (once SDK choice is confirmed).
6) Polish (charts, animations, settings) and package to HPK.

Provide the target feature priorities (especially for camera/OCR/ASR) and we can start implementing the ArkTS pages and data stores in the Harmony project.
