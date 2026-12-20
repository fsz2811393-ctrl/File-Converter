# 快存 TXT 修正計畫

1. **編輯**　沿用[原版](original/index.html)的文字框和儲存按鈕，長文也能在主畫面直接編輯。  
   **實作路徑**　`activity_main.xml` → 多行 `EditText` ＋ `Button`

2. **貼上**　將長文分批插入游標所在位置，若已選取文字，先替換選取內容。每批之間讓畫面更新，實測後再依耗時與掉幀情況調整批次大小。  
   **實作路徑**　`EditText.onTextContextMenuItem()` → `ClipboardManager.getPrimaryClip()` → 首批 `Editable.replace()` → `postOnAnimation()` 逐幀呼叫 `Editable.insert()`（暫定每批 4,096 個 UTF-16 單位，避開代理對邊界）

3. **儲存**　選好位置後暫停編輯，在背景分段寫入完整的 UTF-8 文字檔，檔頭只寫一次 BOM。  
   **實作路徑**　`MainActivity.java` → `ACTION_CREATE_DOCUMENT` → `Editable.getChars()` → 有界佇列（滿時下一幀重試）→ 單執行緒 `ExecutorService` → `ContentResolver.openOutputStream()` → `OutputStreamWriter`
