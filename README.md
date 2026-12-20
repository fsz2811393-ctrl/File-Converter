# File Converter｜快存 TXT

將剪貼簿中的長文存成 UTF-8 TXT，支援 Android 10（API 29）以上版本。

## 介面預覽

下載 [preview.html](preview.html) 後用瀏覽器開啟，可試用文字編輯與下載。下載位置由瀏覽器決定。

## 版本狀態

[下載 QuickTXT-1.1.apk](https://github.com/fsz2811393-ctrl/File-Converter/raw/refs/heads/main/apk/QuickTXT-1.1.apk)（20,873 位元組）

快存 TXT 1.1（[417b37a](https://github.com/fsz2811393-ctrl/File-Converter/commit/417b37a8c9266c203185de4f76bfa625683da373)）已用 Android SDK 工具直接編譯並簽署，簽章驗證通過。尚未驗證 Gradle 建置。

1、16、64 MiB 文字處理測試已在 JVM 模擬環境通過。尚未實機驗證安裝、貼上效能與下載行為。詳見 [實作計畫](PLAN.md)。

## 開發環境

使用 JDK 17、Gradle 8.9、Android SDK 35。根目錄是唯一的 Gradle 模組，未附 Gradle Wrapper。

## 操作

在文字框中輸入、貼上或編輯全文，點「下載」即自動命名並存入系統「下載」資料夾（`Download/`），不開啟檔案選擇器。同名時另存新檔，不覆蓋舊檔。

## 匯出規格

檔頭寫入一次 UTF-8 BOM（`EF BB BF`）。保留內文的 U+FEFF、空白、空行、換行格式及標點。僅含空白的文字也可儲存。

預設檔名為 `txt（UTF-8）摘要.txt`。以下步驟只用於產生摘要，正文維持原樣。

1. 去除全文頭尾空白後取第一行，沒有可用文字時用 `data`。
2. 將 `\`、`/`、`:`、`*`、`?`、`"`、`<`、`>`、`|` 換成底線。
3. 最多取前 10 個 UTF-16 單位。若會切斷代理對，少取一個單位。

| 輸入 | 預設檔名 |
| --- | --- |
| 會議/紀錄:草稿 | `txt（UTF-8）會議_紀錄_草稿.txt` |
| 空行後接「採購清單」 | `txt（UTF-8）採購清單.txt` |
| 1234567890ABC | `txt（UTF-8）1234567890.txt` |
| 只有空白或換行 | `txt（UTF-8）data.txt` |

開發與測試規則見 [AGENTS.md](AGENTS.md)。
