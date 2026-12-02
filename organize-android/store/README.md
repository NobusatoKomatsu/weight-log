# アプリ整理：Google Play への申請ガイド

Play Console に入れる文章と回答をまとめたものです。アプリ一掃（`sweep-android/store/README.md`）と同じ流れです。

| 項目 | 内容 |
|---|---|
| アプリ名 | アプリ整理（英語：App Check） |
| パッケージ名 | `blue.application.check`（公開後は変えられない） |
| 公式サイト | https://application.blue （中身は `organize-site/public/`、Cloudflare Workers の `app-check`） |
| プライバシーポリシー | https://application.blue/privacy |
| 連絡先 | `support@application.blue`（Cloudflare の Email Routing で転送） |
| AAB | `main` に入ると CI がリリース `check` に `app-check.aab` を置く |
| アイコン | `icon-512.png` |
| フィーチャー グラフィック | `feature-graphic-1024x500.png`（英語は `-en`） |
| スクリーンショット | `screenshots/` の 4 枚（1080×2156）。英語は `screenshots-en/` |

画像は `render-graphics.js` で作り直せます。AI が作った画像なので、Play Console の「AI アセットの申告」でラベルを付けます。

## 1. ストアの掲載情報

**アプリ名**（30 文字以内）
```
アプリ整理 - 入っているアプリを信号の色で点検
```

**簡単な説明**（80 文字以内）
```
入っているアプリを水色・黄・赤の 3 色で点検。覚えのないアプリ、使っていないアプリ、同じ種類の重なりがひと目でわかります。
```

**詳しい説明**
```
スマホに入っているアプリを、信号のような 3 つの色で点検するアプリです。

■ 3 つの色で見分ける
・水色「使っていい」：最近使っているアプリ、自分で「確認済み」にしたアプリ
・黄「大丈夫？」：使用記録がない、30 日以上使っていない、前回の点検のあとに増えたアプリ
・赤「アカンで！」：Google Play 以外から入っていて、使用記録もないアプリ
色の理由は、アプリごとに表示します。

■ 増えたアプリに気づける
・開くたびに、前回の点検から増えたアプリをお知らせ
・いつの間にか入ったアプリを見逃しません

■ 1 つずつ判断できる
・入った日、最後に使った日、容量の内訳、入手元を表示
・問題なければ「確認済み」に。次からは新しく増えたものだけが目立ちます
・いらないアプリは、その場で 1 個ずつ削除（Android の確認が必ず出ます）

■ 種類ごとに整理
・ゲーム、地図・乗り物、お金など 13 種類にまとめて表示
・同じ種類のアプリを見くらべて、使っていないものを減らせます
・ホーム画面の並べ方の案（1 枚目に置くアプリ、フォルダの分け方）を出します

■ 安心
・入っているアプリの一覧や使用状況は、スマホの外に送りません
・アカウント登録なし

※ 色は、入った日・最後に使った日・入手元という事実だけで決めています。アプリが安全かどうかを判定するものではありません。
※ 種類はアプリの名前などからの推測で、外れることがあります。自分で変えられます。
※ ホーム画面のアイコンは、Android の仕組み上、このアプリからは並べ替えられません。
※ 最後に使った日と正確な容量の表示には「使用状況へのアクセス」の許可が必要です。許可しなくても使えます。
※ 削除したアプリとそのデータは元に戻せません。
```

**カテゴリ**：ツール　／　**連絡先メールアドレス**：`support@application.blue`　／　**ウェブサイト**：`https://application.blue`

「ウイルス」「危険」「高速化」「メモリ解放」などの言葉は、ストアの文章に入れないでください（誤解を招く表示として審査で止まります）。

## 2. アプリのコンテンツ（ポリシーの申告）

| 項目 | 回答 |
|---|---|
| プライバシーポリシー | `https://application.blue/privacy` |
| 広告 | **含む**（画面の下にバナー広告。Google AdMob） |
| アプリのアクセス権 | すべての機能に特別なアクセス権は不要（ログインなし） |
| コンテンツのレーティング | カテゴリ「その他（ユーティリティ、生産性向上…）」→ すべて「いいえ」 |
| ターゲットユーザー | 13 歳以上（子ども向けではない） |
| ニュースアプリ / 政府機関 / 金融 / 健康 | いいえ |
| データ セーフティ | 「必要なユーザーデータを収集・共有しますか？」→ **はい**（広告のため。下の表） |

### データ セーフティの入力

入っているアプリの一覧・最後に使った日時・容量と、点検の覚え書き（確認済み・前回見たアプリ・変えた種類）は、端末の中だけで扱い、外へ送らないので申告の対象外です。申告するのは、広告の部品（Google AdMob）が送るデータだけです。

- データの収集・共有：**はい**　／　転送時に暗号化：**はい**
- データの削除をリクエストする方法：アプリではアカウントを作成できない

| データの種類 | 収集 | 共有 | 目的 | 必須 / 任意 |
|---|---|---|---|---|
| デバイスまたはその他の ID（広告 ID） | はい | はい | 広告またはマーケティング、分析、不正行為の防止 | 必須 |
| おおよその位置情報（IP アドレスから推定） | はい | はい | 広告またはマーケティング、分析 | 必須 |
| アプリのアクティビティ：アプリ インタラクション（広告の表示・タップ） | はい | はい | 広告またはマーケティング、分析 | 必須 |
| アプリの情報、パフォーマンス：診断 | はい | はい | 分析 | 必須 |

「広告 ID を使用していますか？」と聞かれたら **はい**（用途：広告またはマーケティング）。

### 審査で見られやすい点と、このアプリの対応

| 点 | 対応 |
|---|---|
| すべてのアプリの一覧取得（`QUERY_ALL_PACKAGES`） | **使っていません。** ホーム画面から開けるアプリだけを `<queries>` で取得するので、申告フォームは不要です |
| 使用状況へのアクセス（`PACKAGE_USAGE_STATS`） | 設定画面を開く前に、読み取る内容・目的・外部に送らないことをアプリ内で説明し、同意した場合だけ設定画面へ進みます（「目立つ開示」）。許可しなくても使えます |
| アプリの削除（`REQUEST_DELETE_PACKAGES`） | Android の削除確認画面を開くだけです。削除は必ず利用者が 1 個ずつ承認します |
| 誤解を招く表示 | 色分けは事実（入った日・使った日・入手元）だけで決め、理由を表示します。安全性の判定やウイルスの検出をうたっていません |

審査で使用状況へのアクセスの説明を求められたら、次を使ってください。
```
各アプリを最後に使った日時と使用容量を読み取り、使っていないアプリや入れた覚えのないアプリを利用者が見分けられるよう、色分けして一覧に表示するために使います。これは本アプリの中心の機能です。読み取った情報は端末内で表示するだけで、外部への送信は行わず、広告にも使用しません（通信は広告 SDK による広告配信のみ）。許可の前にアプリ内で目的を説明し、許可しない場合も本アプリは利用できます。
```

## 3. AdMob（広告）

- AdMob のアプリ「アプリ整理」と、バナーの広告ユニットを作成済み。ID は `organize-android/app/build.gradle.kts` に入っています
- 配布するビルド（APK・AAB）は本番の広告、開発用のビルドはテスト広告が出ます
- 公式サイトに `app-ads.txt`（`https://application.blue/app-ads.txt`）を置いてあります
- ストア公開後、AdMob の「すべてのアプリ」→ アプリ整理 →「アプリの設定」で、ストアのアプリとひも付けます
- **自分で広告をタップしないでください**（AdMob の規約違反で、アカウント停止の原因になります）

## 4. スクリーンショット

| ファイル | 画面 |
|---|---|
| `1-list.png` | 気になる順の一覧（赤・黄・水色）と、前回から増えたアプリのお知らせ |
| `2-detail.png` | アプリごとの詳細（入った日・最後に使った日・容量・入手元）と操作 |
| `3-groups.png` | 種類ごとの整理（同じ種類のアプリを見くらべる） |
| `4-home-plan.png` | ホーム画面の並べ方の案 |

アプリの実際の画面を、サンプルのアプリで描いたものです（他社のアプリ名やアイコン、広告が写らないようにするため）。

## 4.5 英語の掲載情報

アプリは英語に対応しています（スマホの言語が日本語以外なら英語の画面）。Play Console の「ストアの掲載情報」→「翻訳を管理」→「独自の翻訳を追加」で「英語（アメリカ合衆国）– en-US」を足し、次を入れます。

**アプリ名**
```
App Check: Apps by Colour
```

**簡単な説明**
```
Review installed apps in traffic-light colours. Spot unused or unknown ones.
```

**詳しい説明**
```
App Check reviews the apps on your phone and marks each one in a traffic-light colour.

■ Three colours
• Blue "Good to go": apps you used recently, and apps you marked as checked
• Yellow "Is this OK?": apps with no usage record, apps unused for 30 days or more, and apps added since your last check
• Red "Watch out!": apps that did not come from Google Play and have never been opened
The reason for each colour is shown next to the app.

■ Notice new arrivals
• Each time you open App Check, it tells you which apps were added since your last check
• Nothing slips in unnoticed

■ Decide one by one
• See when an app was installed and last used, its storage breakdown, and where it came from
• Mark an app as checked if it's fine. Next time, only new apps stand out
• Uninstall an app you don't need from its details screen (Android always asks you to confirm)

■ Tidy by kind
• Apps are grouped into 13 kinds such as games, maps and travel, and money
• Compare apps of the same kind and drop the ones you don't use
• Get a home screen plan: which apps to keep on the first page and how to group folders

■ Privacy
• Your app list and usage never leave your phone
• No account needed

Notes:
- Colours are decided only from facts: install date, last use and source. App Check does not judge whether an app is safe.
- Kinds are guessed from app names and can be wrong. You can change them.
- Android does not let apps rearrange your home screen, so you move the icons yourself.
- Showing the last-used date and exact size requires the "Usage access" permission. The app also works without it.
- Uninstalled apps and their data cannot be restored.
```

- フィーチャー グラフィック：`feature-graphic-1024x500-en.png`
- スクリーンショット：`screenshots-en/` の 4 枚（番号順）
- アイコンは日本語と共通
- 英語を足したら、「製品版」→「国 / 地域」で日本以外の国も追加できます

## 5. リリース

1. 内部テストで実機を確認する（APK を直接入れると「制限付き設定」で使用状況の許可が灰色になるので、必ず内部テスト経由で）
   - 一覧に最初から入っているアプリ（システムアプリ）が出ないこと
   - 「確認済み」にしたアプリが水色になり、開き直しても残ること
   - 新しいアプリを入れて開き直すと「前回の点検から 1個増えました」と出ること
   - 詳細から削除すると、Android の確認が出て、そのアプリだけが消えること
2. 1〜2 の入力が終わったら、事前登録または製品版で `app-check.aab` をアップロードして審査に送信
3. **Play アプリ署名**はそのまま有効に。GitHub の Secrets（`KEYSTORE_B64`）の鍵が「アップロード鍵」です

### 2 回目以降の更新

`main` に入れると、新しい `app-check.aab`（バージョンコードは自動で増えます）がリリース `check` に置かれるので、それをアップロードするだけです。
