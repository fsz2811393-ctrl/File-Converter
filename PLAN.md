# 快存 TXT 修正計畫

1. **編輯**　沿用[原版](original/index.html)的文字框和「下載」按鈕，長文也能在主畫面直接編輯。  
   **實作路徑**　`activity_main.xml` → 多行 `EditText` ＋ `Button`

2. **貼上**　將長文分批插入游標所在位置，若已選取文字，先替換選取內容。每批之間讓畫面更新，實測後再依耗時與掉幀情況調整批次大小。  
   **實作路徑**　`EditText.onTextContextMenuItem()` → `ClipboardManager.getPrimaryClip()` → 首批 `Editable.replace()` → `postOnAnimation()` 逐幀呼叫 `Editable.insert()`（暫定每批 4,096 個 UTF-16 單位，避開代理對邊界）

3. **下載**　點一下即依 [檔名規則](README.md#匯出規格) 將全文存入系統「下載」資料夾，背景分段寫入 UTF-8 與檔頭 BOM。  
   **Android 10 以上**　`MediaStore.Downloads` → `ContentResolver.insert()`（`RELATIVE_PATH = Environment.DIRECTORY_DOWNLOADS`）→ `openOutputStream()` → `OutputStreamWriter`  
   **Android 6–9**　取得 `WRITE_EXTERNAL_STORAGE` 權限 → `Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)` → `FileOutputStream` → `OutputStreamWriter`
