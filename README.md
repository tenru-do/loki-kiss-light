# ロキと、キス

Rokid Glassesで、電脳秘書ロキとキスをする短いアプリです。グラスのつるで種類を送り、決定ではじめます。

種類は、軽い、首を傾ける、長い、勢い、受け止め、深い、焦らす、息を合わせる、の8つです。ドキドキが上がると、深いキスと焦らし、息合わせが開きます。

キスのあいだは「続ける」「強くする」「弱くする」「離れる」を選べます。離れると余韻からメニューに戻ります。

## インストール

[Releases](https://github.com/tenru-do/loki-kiss-light/releases) の `loki-kiss-light.apk` を使います。

1. Rokid Glassesで開発者モードを有効にして、ADBで接続します。
2. `adb install -r loki-kiss-light.apk`
3. ランチャーの「ロキと、キス」を開きます。

台詞は、グラスとペアリングしたスマホのRokid音声で読み上げます。

## ビルド

JDK、Android SDK Platform 36、Android SDK Build-Tools 35.0.0を用意します。

```
./build.ps1 -SdkRoot <SDKのパス> -JavaHome <JDKのパス>
```

`build/loki-kiss-light.apk` ができます。
