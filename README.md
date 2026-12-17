# Tama Study Club 安裝說明

這個資料夾就是整個 App。照下面四步做，大約 20 分鐘。

## 第一步：建立 Supabase 專案（存資料、登入、好友）

1. 到 https://supabase.com 按「Start your project」，用 GitHub 帳號登入最快。
2. 按「New project」：
   - Name：`tama-study`（隨意）
   - Database Password：按「Generate a password」，自己存起來（之後用不太到）
   - Region：選 Northeast Asia (Tokyo) 或 Southeast Asia (Singapore)
   - 按「Create new project」，等一兩分鐘。
3. 左邊選單點「SQL Editor」→「New query」，把資料夾裡 `supabase.sql` 整份內容貼進去，按右下角「Run」。看到 Success 就好。
4. 左邊點「Project Settings」（齒輪）→「API Keys」，找到兩串文字：
   - Project URL：像 `https://abcdxyz.supabase.co`（專案首頁就有）
   - Publishable key：`sb_publishable_` 開頭的那串
5. 用記事本打開資料夾裡的 `config.js`，把這兩串貼進引號裡，存檔：

```js
window.TAMA_CONFIG = {
  supabaseUrl: 'https://abcdxyz.supabase.co',
  supabaseAnonKey: 'sb_publishable_......'
};
```

Publishable key 本來就是公開用的，放在網站上沒關係；資料有權限規則保護，別人只看得到你給好友看的暱稱、寵物、房間和今日進度。

## 第二步：放上 GitHub Pages

1. 到 https://github.com/new 建立新的 repository：
   - Repository name：`tama-study`
   - 選 **Public**（免費帳號的 Pages 需要公開）
   - 按「Create repository」
2. 在新 repository 頁面點「uploading an existing file」，把這個資料夾裡**所有檔案**（不是資料夾本身）拖進去，按「Commit changes」。
3. 到「Settings」→ 左邊「Pages」：
   - Source 選「Deploy from a branch」
   - Branch 選 `main`，資料夾選 `/ (root)`，按「Save」
4. 等一兩分鐘重新整理，上面會出現網址，像 `https://你的帳號.github.io/tama-study/`。

## 第三步：告訴 Supabase 你的網址（註冊確認信才會連對）

回到 Supabase →「Authentication」→「URL Configuration」：
- Site URL：填你的 GitHub Pages 網址
- Redirect URLs：按「Add URL」，同一個網址再填一次

## 第四步：安裝

- **Android**：用 Chrome 打開網址 → 右上角選單 →「安裝應用程式」或「加到主畫面」。
- **Windows / Mac**：用 Chrome 或 Edge 打開網址 → 網址列右邊的「安裝」圖示。
- 打開後註冊帳號（會收到確認信，點連結後回來登入）。每台裝置登入同一個帳號就會同步。

## 把簡易版的資料搬過來

在 Claude 裡的簡易版按右上角齒輪 →「複製備份資料」，再到 App 的設定 →「貼上還原」。

## 之後怎麼更新

拿到新版檔案後，到 GitHub repository →「Add file」→「Upload files」，把新檔案拖進去覆蓋，按「Commit changes」。幾分鐘後重新打開 App 就是新版，資料不會動到。
（`config.js` 不用再上傳，除非要換 Supabase 專案。）

## 注意

- Supabase 免費專案如果連續一週沒人使用會被暫停，到 Supabase 網站按一下「Restore」就會恢復，資料還在。
- 兩台裝置同時離線各自修改，連線後會以「最後修改的那台」為準。
- 迷你視窗：電腦上用 Chrome 或 Edge，在設定按「開啟迷你視窗」，會出現一個浮在最上層的小視窗。
