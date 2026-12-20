# 快存 TXT 修正計畫

1. **編輯**　沿用[原版](original/index.html)布局，在 `activity_main.xml` 放置多行 `EditText` 與儲存用的 `Button`，長文仍可直接編輯。
2. **貼上**　繼承 `EditText`，在 `onTextContextMenuItem()` 攔截貼上。用 `ClipboardManager` 取文字，首批以 `Editable.replace()` 取代選取範圍，後續用 `postOnAnimation()` 每幀以 `Editable.insert()` 接續插入，避開代理對邊界。每批暫定 4,096 個 UTF-16 單位，實測與一次貼上的耗時及掉幀後再決定。
3. **儲存**　`MainActivity.java` 用 `ACTION_CREATE_DOCUMENT` 選檔。寫入期間暫停編輯，主執行緒以 `Editable.getChars()` 分段取字，透過有界佇列交給單執行緒 `ExecutorService`，佇列滿時下一幀再送。背景以 `ContentResolver.openOutputStream()` 搭配 UTF-8 `OutputStreamWriter` 先寫一次 BOM，再依序寫入正文。
