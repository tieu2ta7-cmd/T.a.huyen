# HSK Đánh Máy (Android)

Android Kotlin & Jetpack Compose rewrite of **HSK Đánh Máy**, a Vietnamese-interface trainer for typing vocabulary and translating sentences across **HSK1 (Bài 1–15)** and **HSK2 (Bài 16–30)**.

## Features Ported
- **HSK1 & HSK2 Levels** with persistent active level and review count badges (30 lessons, 1,012 vocabulary words, 292 sentences bundled offline in `app/src/main/assets/`).
- **Kiểm tra (Quiz)** tab:
  - Lesson selector with review-lock indicators and `Ôn N` badges, plus direct lesson-number jump input.
  - **Từ vựng** mode: **Đánh máy** (type Hanzi) and **Trắc nghiệm** (4-option MCQ, **Trung - Việt** or **Việt - Trung**).
  - **Dịch câu** mode: type full Chinese sentences.
  - Deck shuffling without repeats per round, in-progress round locking, and automatic saving of wrong answers into **Ôn tập**.
  - **Bắt đầu lại** reset flow requiring selecting **Kiểm tra** before picking a new lesson.
- **Ôn tập (Review)** tab with lesson/mode filters, collapsible **Xem đáp án / Ẩn đáp án** (Hanzi + Pinyin), and **Đã thuộc** mastery unlocking.
- **Bổ sung (Add Custom Item)** & **Chỉnh sửa (Edit Existing Item)** modals:
  - Persistent local storage via `SharedPreferences` (JSON) for custom items, edits, and review bank.
  - Review bank stays synchronized when an item is edited.
  - Debounced online Vietnamese ↔ Chinese auto-translation (Google Translate GTX endpoint with MyMemory API fallback) and one-tap translate buttons in the Edit dialog.
  - Automatic offline Pinyin generation using the bundled `word_py_map.json` (900 entries), `char_py_map.json` (412 entries), and built-in HSK vocabulary index.
- **Adaptive Layout**: compact phone layout (scrollable lesson pills, single-column MCQ/review cards) and expanded tablet layout (wrapped lesson pills, 2-column MCQ options and review cards).

## Build
Open in Android Studio or build via Gradle:
```bash
./gradlew assembleDebug
```
