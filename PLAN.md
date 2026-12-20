# 快存 TXT 修正計畫

建置與測試進度見 [README 的版本狀態](README.md#版本狀態)。後續編譯依 [AGENTS.md](AGENTS.md) 辦理。

1. **編輯**　參照 [preview.html](preview.html) 手機版。標題下方的可編輯文字框填滿剩餘空間，底部保留「下載」按鈕。桌面預覽的手機外框、模擬狀態列和手勢條不納入 APK。  
   **實作路徑**　`MainActivity.java` → `LinearLayout` → 標題列（`ImageView` ＋ `TextView`）→ `LargeTextEditText` → `Button`

2. **貼上**　從文字選單貼上時，首批取代選取內容，其餘逐幀插入。輸入法直接送入的文字可能略過分批處理，兩種途徑需分開實測。  
   **實作路徑**　`LargeTextEditText.onTextContextMenuItem()` → `ClipboardManager.getPrimaryClip()` → 首批 `Editable.replace()` → `postOnAnimation()` 逐幀呼叫 `Editable.insert()`（暫定每批 4,096 個 UTF-16 單位，避開代理對邊界）

3. **下載**　點一下即依 [檔名規則](README.md#匯出規格) 將全文存入系統「下載」資料夾，寫入期間暫停編輯，背景分段寫入 UTF-8 與檔頭 BOM。  
   **實作路徑**　`MediaStore.Downloads` → `ContentResolver.insert()`（`RELATIVE_PATH = Environment.DIRECTORY_DOWNLOADS`）→ `openOutputStream()` → `OutputStreamWriter` → 關閉串流後解除 `IS_PENDING`
