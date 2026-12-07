package jp.codex.lokikisslight;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.*;
import android.util.Log;
import android.view.*;
import org.json.JSONObject;

public class Encounter extends Activity {
    private static final String TAG = "LokiKissLight";
    private static final String PREFS = "loki_kiss_light";
    private static final boolean DEBUG_OVERLAY = false; // 開発時のみ true
    private static final int PRI_LINE = 40, PRI_MOAN = 30, PRI_CRY = 20, PRI_BREATH = 10;
    private IBinder voice;
    private boolean bound;
    private long lastDirectionAt = -1000;
    private int speechPri;
    private long speechUntil;
    private Scene scene;
    private final ServiceConnection connection = new ServiceConnection() {
        public void onServiceConnected(ComponentName name, IBinder service) { voice = service; }
        public void onServiceDisconnected(ComponentName name) { voice = null; }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(5894);
        scene = new Scene();
        setContentView(scene);
        Intent assist = new Intent().setComponent(new ComponentName(
            "com.rokid.os.sprite.assistserver", "com.rokid.os.sprite.assist.MasterAssistService"));
        try { bound = bindService(assist, connection, BIND_AUTO_CREATE); }
        catch (SecurityException e) { Log.w(TAG, "Rokid voice connection failed", e); }
    }

    private void speak(String text) { speakPriority(text, PRI_LINE); }

    private void speakPriority(String text, int priority) {
        if (voice == null || text == null || text.isEmpty()) return;
        long now = SystemClock.uptimeMillis();
        // 再生中は上位優先だけ割り込み。同優先・下位は切らずに捨てる（途切れ防止）
        if (now < speechUntil && priority <= speechPri) return;
        try {
            if (speechUntil > now) {
                try { send("Sys_Msg_Tts_Stop", null); } catch (Exception ignored) {}
            }
            JSONObject speech = new JSONObject().put("content", text).put("interruptAssistant", false);
            send("Tts_SendPlayTts", speech.toString());
            speechPri = priority;
            // 日本語TTSは1文字あたり長め。余裕を見て途中カットを減らす
            speechUntil = now + Math.min(9000, 1100 + text.length() * 145L);
        } catch (Exception e) { Log.w(TAG, "Rokid voice request failed", e); }
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private void send(String key, String payload) throws Exception {
        Parcel request = Parcel.obtain(), reply = Parcel.obtain();
        try {
            request.writeInterfaceToken("com.rokid.os.sprite.assist.server.IAssistServer");
            request.writeString(getPackageName());
            JSONObject command = new JSONObject().put("cmd", "Sys").put("key", key);
            if (payload != null) command.put("data", payload);
            request.writeString(new JSONObject().put("type", "cmd_phone_gatt_send_data")
                .put("data", command.toString()).toString());
            if (voice.transact(3, request, reply, 0)) reply.readException();
        } finally { request.recycle(); reply.recycle(); }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        boolean select = key == 23 || key == 66 || key == 96 || key == 109 || key == 160;
        boolean move = key == 19 || key == 20 || key == 21 || key == 22 || key == 61;
        boolean back = key == 4 || key == 111 || key == 97;
        if (!select && !move && !back) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            if (back && !scene.cancel()) finish();
            if (select) scene.select();
            if (move && event.getEventTime() - lastDirectionAt >= 300) {
                lastDirectionAt = event.getEventTime();
                scene.move(key == 19 || key == 21 || (key == 61 && event.isShiftPressed()) ? -1 : 1);
            }
        }
        return true;
    }

    @Override protected void onPause() {
        scene.saveProgress();
        scene.cancel();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (bound) unbindService(connection);
        super.onDestroy();
    }

    private final class Scene extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Bitmap atlas, forwardKiss, closedProfile, boldClose, fromClose, takenClose, teaseClose, meltClose, startledClose, tearfulClose, idle0, idle1, idle2, idle3, idleCry, boldCloseB, takenCloseB, resistClose, resistCloseB, meltCloseB, teaseCloseB, fromCloseB, deepCloseB, insideClose, midClose, idleEcstasy, acceptClose;
        private final Bitmap sobClose, sobCloseB, aftercareClose, aftercareCloseB, rearClose, rearCloseB, seatClose, seatCloseB;
        private final Bitmap forcedThrustMid, forcedThrustDeep;
        private final Bitmap sexEndureA, sexEndureB, sexResistA, sexResistB, sexVacantA, sexVacantB, sexCryA, sexCryB, sexMeltA, sexMeltB, sexRearEndure, sexRearCry, sexRearVacant;
        private final Bitmap intensifySoft, intensifyHard;
        private Bitmap bodyUndress, bodyUndressForced, bodyUndress2, bodyUndress3, bodySpread, bodySpreadB, bodyMissionary, bodyMissionaryB, bodyMissionaryDeep1, bodyMissionaryDeep2, bodyMissionaryDeep3, bodySoft, bodyHard, bodyDoggy, bodyDoggyB, bodySeat, bodySeatThrust, bodyThrust, bodyClimaxLove, bodyClimaxForced, bodyAftercare;
        private Bitmap bodyUndress1b, bodyUndressForcedB, bodyUndressForcedC, bodyUndressOpen, bodyForcedPin, bodyForcedDeep, bodyForcedThrust, bodyForcedSpread;
        private Bitmap bodyClothed; // 脱衣前：ジャケット閉じ（「ずらす」前）
        // 表情キー間の中間フレーム（tween）— 起動ANR回避のため遅延ロード
        private Bitmap twStartledResist, twStartledResist35, twStartledResist65, twResistResistB, twResistTearful, twResistTearful35, twResistTearful65, twResistBTearful, twTearfulTaken, twTearfulTaken35, twTearfulTaken65, twTearfulMid, twTearfulAccept, twTearfulAccept35, twTearfulAccept65, twTakenTakenB, twAcceptMelt, twAcceptMelt35, twAcceptMelt65, twMeltMeltB, twMeltMeltB35, twMeltMeltB65, twMeltFrom, twAcceptFrom, twInsideMelt, twInsideMelt35, twInsideAccept, twBoldBoldB, twTeaseTeaseB, twFromFromB, twDeepBold, twIdle2Idle3, twIdle3MeltB, twMidAccept;
        private Bitmap twSobSobB, twSobSobB35, twSobSobB65, twTearfulSob, twSobAftercare, twRearRearB, twSeatSeatB;
        private volatile boolean heavyReady;
        private final Rect source = new Rect();
        private final RectF destination = new RectF();
        private final ColorMatrixColorFilter ink;
        // styles[variantId]。メニュー順は styleOrder（ホットさ昇順）
        private final String[] styles = {
            "軽いキス", "勢いのあるキス", "長いキス", "首を傾けるキス", "受け止めキス",
            "深いキス", "深いキス", "長いキス", "焦らすキス", "息を合わせるキス",
            "軽いキス", "長いキス"
        };
        // ライト版はキスだけ。体位・脱衣・挿入へは進まない
        private final int[] styleOrderAll = {0, 3, 2, 1, 4, 5, 8, 9};
        private final int[] styleOrderSweet = {0, 3, 2, 1, 4, 5, 8, 9};
        private final int[] styleOrderRough = {0, 3, 2, 1, 4, 5, 8, 9};
        private int[] styleOrder = styleOrderAll;
        private int stage, selection, variant, flutter, unlockPeak, extensions, moanStep, breathStep, cryStep;
        private int climaxMode; // 0 none, 1 inside, 2 mid, 3 outside, 4 kiss-end
        private int position; // 0 正常位, 1 後背位, 2 座位
        private int routeFilter; // 0 全部, 1 甘い, 2 激しい
        private int voicePattern; // 0こらえ 1すすり 2喘ぎ 3わめき 4泣き崩れ
        private int voiceStreak; // 同パターン連続回数（多いと切替）
        private int endure = 100; // こらえゲージ 0でイく／泣き崩れ
        private int refuse = 100; // 拒否度（抗わせる／犯し中）
        private int sweetClears, roughClears; // エンディング用
        private int aftercare; // 0未, 1なで, 2キス宥め, 3放置
        private int thrustCmd; // 挿入中コマンド
        private int roundIndex; // 二回戦以降の感度
        private int sexPrepStep; // 0上着 1肌 2挿入 3ピストン
        private int undressLevel; // 脱衣の到達度（下がらない）0上着 1はだけ 2肌／開脚 3挿入後
        private int roughLevel; // 犯しの乱暴さ 0-3
        private int lastFinishMode; // 果て方の残響
        private int endureWarnLevel; // こらえ警告段階
        private int reactionSalt; // 反応台詞のばらつき
        private int careMood; // 永続：0なし 1なで 2キス宥め 3放置
        private float pistonSpeed = 1f; // 画面上下で変更（つるはメニュー専用）
        private float touchY0 = -1;
        private boolean ecstasy;
        private boolean forcedInsert;
        private boolean lovingInsert;
        private boolean sexThisRound; // 今ラウンドで挿入〜果てまで行ったか（キス余韻と事後を混同しない）
        private boolean traumatized; // 犯された余波：平気な顔に戻さない
        private int traumaPhase; // 0なし 1泣き 2怯え 3余韻警戒
        private long traumaPhaseAt; // 次フェーズへの時刻
        private long traumaMarkedAt; // トラウマ開始時刻
        private boolean traumaHealPending; // ケア後、回復加速
        private long traumaHealAt; // 旧互換：回復可能時刻
        private long positionSettleUntil; // 体位変更直後の歪み抑制
        private boolean showTutorial;
        private boolean thrustDown;
        private boolean traumaGreetingDone;
        private boolean midPosPick; // ピストン中の体位変更
        private boolean pendingForcedAssault; // 体位選択後にいきなり犯す／レイプへ
        private int thrustCount; // 突き回数（演出・反応用）
        private int bodyDepthSlot; // 0浅 1中 2奥（ヒステリシス用）
        private long bodyDepthAt; // 体CG切替の最短間隔（点滅防止）
        private int sexMoodSticky; // 0こらえ 1拒否 2泣き 3茫然 4とろけ
        private int sexFaceAlt; // A/B差し替え
        private long sexMoodAt;
        private static final int POV_LEN = 12; // 9より増しつつAPKを300MB未満に抑える
        private Bitmap[] povSeat = new Bitmap[POV_LEN];
        private Bitmap[] povMiss = new Bitmap[POV_LEN];
        private Bitmap[] povDoggy = new Bitmap[POV_LEN];
        private Bitmap[] povForceMiss = new Bitmap[POV_LEN]; // 正常位：押さえつけ犯し
        private Bitmap[] povForceDoggy = new Bitmap[POV_LEN]; // 後背：押さえつけ
        private Bitmap[] povForceSeat = new Bitmap[POV_LEN]; // 座位：押さえつけ
        private Bitmap[] povSide = new Bitmap[POV_LEN]; // 側位
        private Bitmap[] povRide = new Bitmap[POV_LEN]; // 騎乗位
        private Bitmap[] povForceSide = new Bitmap[POV_LEN];
        private Bitmap[] povForceRide = new Bitmap[POV_LEN];
        private Bitmap[] povHug = new Bitmap[POV_LEN]; // 抱きつき＝顔いっぱい
        private Bitmap[] povBust = new Bitmap[POV_LEN]; // 少し離れ＝胸も見える
        private Bitmap[] povBustBounce = new Bitmap[POV_LEN]; // 胸の揺れ
        private Bitmap[] povBustKnead = new Bitmap[POV_LEN]; // 胸揉み
        private Bitmap[] povUndress = new Bitmap[POV_LEN]; // 甘い脱衣（ワンショット）
        private Bitmap[] povUndressForced = new Bitmap[POV_LEN]; // 無理やり脱衣
        private Bitmap[] povWait = new Bitmap[POV_LEN]; // 待機パラパラ
        private Bitmap[] povWaitCry = new Bitmap[POV_LEN]; // 待機・泣き
        private Bitmap[] povCareNade = new Bitmap[POV_LEN]; // 余韻：なでる
        private Bitmap[] povCareKiss = new Bitmap[POV_LEN]; // 余韻：宥めキス
        private Bitmap[] povCareIgnore = new Bitmap[POV_LEN]; // 余韻：放置
        private final Bitmap[] kissLips = new Bitmap[POV_LEN]; // 唇パラパラ
        private int kissLipSlot;
        private int kissLipDir = 1;
        private int kissLipBeat; // 0寄る 1触れる 2吸う 3離す
        private long kissLipAt;
        private long kissBeatAt;
        private int undressFlipSlot;
        private long undressFlipAt;
        private boolean undressAnimDone; // 脱衣ワンショット完了→息へ
        private int undressBreathAlt; // 脱衣後の荒い息
        private int idleWaitSlot;
        private long idleWaitAt;
        private long idleCryBurstUntil; // 待機中たまに泣く
        private int idleWaitDir = 1;
        private int idleWaitPattern; // 0往復呼吸 1中域ゆれ 2端ため 3片道ゆっくり
        private long idleWaitPatternUntil;
        private int povCycleDir = 1;
        private int lastPovSlot = -1;
        private long povSlowMoUntil; // 果て前スローパラパラ
        private int thrustPoseBias; // 0通常 1深め 2押さえつけ 3激しく（強制連番）
        private long kissWhileUntil;
        // 突きパラパラの動作組み合わせ（ワンパターン往復禁止）
        private int flipMotionKind; // 0全往復 1浅く 2奥すり 3ため 4短い突き 5ゆっくり全往復
        private long flipMotionUntil;
        private int flipMotionLeft; // 残り折り返し回数
        private int intimacyMode; // 0距離もの 1抱きつき 2胸揉み
        private boolean intimacyLocked; // ユーザー指定中は自動距離を止める
        private float intimacyDist; // 0=胸見え … 1=顔密着（アナログ）
        private float breastBounce; // 揺れ残留
        private float breastAsym; // 左右非対称
        private long breastBounceUntil;
        private long hugInertiaUntil; // 密着解除の慣性
        private long replayUntil; // 果て直前リプレイ
        private float breathZoomPulse;
        private float povAnimPhase; // 0=引き 1=突き込み（スムーズ補間）
        private long started, closeChoiceAt, closeDeadline, afterglowUntil, pistonPhaseAt, pistonStartedAt, prepStepAt, lastSeAt, lastCoolAt, previewAt, lastMotionTickAt, bodyFaceHoldUntil;
        private boolean leavingClose;
        private boolean ownsSpeech;
        private boolean preferBodySticky; // 全身／寄り顔の急切替防止
        private float lastThrust, previewZoom, impactFlash, hipBounce, sexHeat;
        private SoundPool sePool;
        private int seBreath, seThrust, seSob, seHeart, seFabric;
        private int seMoan1, seMoan2, seMoan3, seMoan4, seMoan5;
        // 下部UIの固定位置（ステージで上下に飛ばない）
        private static final float UI_BAND = 0.86f;
        private static final float UI_CAPTION = 0.905f;
        private static final float UI_MENU = 0.94f;
        private static final float UI_OPTIONS = 0.975f;
        private static final float UI_HINT = 0.028f;
        private static final float TXT_TINY = 0.020f;
        private static final float TXT_SMALL = 0.026f;
        private static final float TXT_MAIN = 0.032f;

        Scene() {
            super(Encounter.this);
            atlas = loadBitmap("loki_expressions_v3.png", "Portrait");
            try (java.io.InputStream stream = getAssets().open("loki_kiss_faces_v665.png")) {
                Bitmap sheet = BitmapFactory.decodeStream(stream);
                if (sheet == null) throw new java.io.IOException("Kiss portrait decode failed");
                int top = sheet.getHeight() / 2;
                forwardKiss = Bitmap.createBitmap(sheet, 0, top, sheet.getWidth() / 4, sheet.getHeight() - top);
                sheet.recycle();
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            closedProfile = loadBitmap("loki-closed-profile.png", "Closed portrait");
            boldClose = loadBitmap("loki-bold-close.png", "Bold portrait");
            fromClose = loadBitmap("loki-from-close.png", "From portrait");
            takenClose = loadBitmap("loki-taken-close.png", "Taken portrait");
            teaseClose = loadBitmap("loki-tease-close.png", "Tease portrait");
            meltClose = loadBitmap("loki-melt-close.png", "Melt portrait");
            startledClose = loadBitmap("loki-startled-close.png", "Startled portrait");
            tearfulClose = loadBitmap("loki-tearful-close.png", "Tearful portrait");
            idle0 = loadBitmap("loki-idle-0.png", "Idle0");
            idle1 = loadBitmap("loki-idle-1.png", "Idle1");
            idle2 = loadBitmap("loki-idle-2.png", "Idle2");
            idle3 = loadBitmap("loki-idle-3.png", "Idle3");
            boldCloseB = loadBitmap("loki-bold-close-b.png", "Bold B");
            takenCloseB = loadBitmap("loki-taken-close-b.png", "Taken B");
            resistClose = loadBitmap("loki-resist-close.png", "Resist");
            resistCloseB = loadBitmap("loki-resist-close-b.png", "Resist B");
            meltCloseB = loadBitmap("loki-melt-close-b.png", "Melt B");
            teaseCloseB = loadBitmap("loki-tease-close-b.png", "Tease B");
            fromCloseB = loadBitmap("loki-from-close-b.png", "From B");
            deepCloseB = loadBitmap("loki-deep-close-b.png", "Deep B");
            insideClose = loadBitmap("loki-inside-close.png", "Inside");
            midClose = loadBitmap("loki-mid-close.png", "Mid");
            idleEcstasy = loadBitmap("loki-idle-ecstasy.png", "Idle ecstasy");
            acceptClose = loadBitmap("loki-accept-close.png", "Accept");
            intensifySoft = loadBitmap("loki-intensify-soft.png", "Intensify soft");
            intensifyHard = loadBitmap("loki-intensify-hard.png", "Intensify hard");
            sobClose = loadBitmap("loki-sob-close.png", "Sob");
            sobCloseB = loadBitmap("loki-sob-close-b.png", "Sob B");
            // トラウマ待機＝同一人物の sob（笑顔 idle 禁止／別人生成禁止）
            idleCry = sobClose != null ? sobClose : sobCloseB;
            aftercareClose = loadBitmap("loki-aftercare-close.png", "Aftercare");
            aftercareCloseB = loadBitmap("loki-aftercare-close-b.png", "Aftercare B");
            rearClose = loadBitmap("loki-rear-close.png", "Rear");
            rearCloseB = loadBitmap("loki-rear-close-b.png", "Rear B");
            seatClose = loadBitmap("loki-seat-close.png", "Seat");
            seatCloseB = loadBitmap("loki-seat-close-b.png", "Seat B");
            forcedThrustMid = loadBitmap("loki-forced-thrust-mid.png", "Forced mid");
            forcedThrustDeep = loadBitmap("loki-forced-thrust-deep.png", "Forced deep");
            for (int i = 0; i < POV_LEN; i++) {
                kissLips[i] = loadBitmapOptional("loki-kiss-lip-" + i + ".png");
            }
            // 足りないコマは直前で埋めて唇パラパラを途切れさせない
            for (int i = 1; i < POV_LEN; i++) {
                if (kissLips[i] == null) kissLips[i] = kissLips[i - 1];
            }
            sexEndureA = loadBitmap("loki-sex-endure-a.png", "Sex endure A");
            sexEndureB = loadBitmap("loki-sex-endure-b.png", "Sex endure B");
            sexResistA = loadBitmap("loki-sex-resist-a.png", "Sex resist A");
            sexResistB = loadBitmap("loki-sex-resist-b.png", "Sex resist B");
            sexVacantA = loadBitmap("loki-sex-vacant-a.png", "Sex vacant A");
            sexVacantB = loadBitmap("loki-sex-vacant-b.png", "Sex vacant B");
            sexCryA = loadBitmap("loki-sex-cry-a.png", "Sex cry A");
            sexCryB = loadBitmap("loki-sex-cry-b.png", "Sex cry B");
            sexMeltA = loadBitmap("loki-sex-melt-a.png", "Sex melt A");
            sexMeltB = loadBitmap("loki-sex-melt-b.png", "Sex melt B");
            sexRearEndure = loadBitmap("loki-sex-rear-endure.png", "Sex rear endure");
            sexRearCry = loadBitmap("loki-sex-rear-cry.png", "Sex rear cry");
            sexRearVacant = loadBitmap("loki-sex-rear-vacant.png", "Sex rear vacant");
            ink = new ColorMatrixColorFilter(new float[]{
                0,0,0,0,0, .25f,.65f,.10f,0,0, 0,0,0,0,0, 0,0,0,1,0
            });
            loadProgress();
            initSe();
            // 体CG・tweenはバックグラウンドで読み、UIスレッドはブロックしない
            new Thread(this::loadHeavyAssetsBg, "loki-assets").start();
        }

        private Bitmap orIdle(Bitmap b) { return b != null ? b : idle0; }

        private void loadHeavyAssetsBg() {
            if (heavyReady) return;
            long t0 = SystemClock.uptimeMillis();
            final Bitmap[] bodies = new Bitmap[30];
            bodies[0] = loadBitmap("loki-body-undress.png", "Body undress");
            bodies[1] = loadBitmap("loki-body-undress-forced.png", "Body undress forced");
            bodies[2] = loadBitmap("loki-body-undress-2.png", "Body undress 2");
            bodies[3] = loadBitmap("loki-body-undress-3.png", "Body undress 3");
            bodies[4] = loadBitmap("loki-body-undress-1b.png", "Body undress 1b");
            bodies[5] = loadBitmap("loki-body-undress-forced-b.png", "Body undress forced B");
            bodies[6] = loadBitmap("loki-body-undress-forced-c.png", "Body undress forced C");
            bodies[7] = loadBitmap("loki-body-undress-open.png", "Body undress open");
            bodies[8] = loadBitmap("loki-body-spread-insert.png", "Body spread");
            bodies[9] = loadBitmap("loki-body-spread-insert-b.png", "Body spread B");
            bodies[10] = loadBitmap("loki-body-forced-pin.png", "Body forced pin");
            bodies[11] = loadBitmap("loki-body-forced-deep.png", "Body forced deep");
            bodies[12] = loadBitmap("loki-body-forced-thrust.png", "Body forced thrust");
            bodies[13] = loadBitmap("loki-body-forced-spread.png", "Body forced spread");
            bodies[14] = loadBitmap("loki-body-missionary.png", "Body missionary");
            bodies[15] = loadBitmap("loki-body-missionary-b.png", "Body missionary B");
            bodies[16] = loadBitmap("loki-body-missionary-deep1.png", "Body missionary deep1");
            bodies[17] = loadBitmap("loki-body-missionary-deep2.png", "Body missionary deep2");
            bodies[18] = loadBitmap("loki-body-missionary-deep3.png", "Body missionary deep3");
            bodies[19] = loadBitmap("loki-body-soft.png", "Body soft");
            bodies[20] = loadBitmap("loki-body-hard.png", "Body hard");
            bodies[21] = loadBitmap("loki-body-doggy.png", "Body doggy");
            bodies[22] = loadBitmap("loki-body-doggy-b.png", "Body doggy B");
            bodies[23] = loadBitmap("loki-body-seat.png", "Body seat");
            bodies[24] = loadBitmap("loki-body-seat-thrust.png", "Body seat thrust");
            bodies[25] = loadBitmap("loki-body-thrust.png", "Body thrust");
            bodies[26] = loadBitmap("loki-body-climax-love.png", "Body climax love");
            bodies[27] = loadBitmap("loki-body-climax-forced.png", "Body climax forced");
            bodies[28] = loadBitmap("loki-body-aftercare.png", "Body aftercare");
            // 閉じたジャケット（ずらす前）。無ければ idle
            Bitmap clothed = loadBitmap("loki-body-clothed.png", "Body clothed");
            bodies[29] = clothed != null ? clothed : idle0;
            Log.i(TAG, "Bodies decoded " + (SystemClock.uptimeMillis() - t0) + "ms");
            post(() -> {
                bodyUndress = bodies[0]; bodyUndressForced = bodies[1]; bodyUndress2 = bodies[2]; bodyUndress3 = bodies[3];
                bodyUndress1b = bodies[4]; bodyUndressForcedB = bodies[5]; bodyUndressForcedC = bodies[6]; bodyUndressOpen = bodies[7];
                bodySpread = bodies[8]; bodySpreadB = bodies[9]; bodyForcedPin = bodies[10]; bodyForcedDeep = bodies[11];
                bodyForcedThrust = bodies[12]; bodyForcedSpread = bodies[13]; bodyMissionary = bodies[14]; bodyMissionaryB = bodies[15];
                bodyMissionaryDeep1 = bodies[16]; bodyMissionaryDeep2 = bodies[17]; bodyMissionaryDeep3 = bodies[18];
                bodySoft = bodies[19]; bodyHard = bodies[20]; bodyDoggy = bodies[21]; bodyDoggyB = bodies[22];
                bodySeat = bodies[23]; bodySeatThrust = bodies[24]; bodyThrust = bodies[25];
                bodyClimaxLove = bodies[26]; bodyClimaxForced = bodies[27]; bodyAftercare = bodies[28];
                bodyClothed = bodies[29];
            });
            // 主観ピストン用のパラパラ連番（体位／距離／胸揺れ）7コマ
            final Bitmap[] seatSeq = new Bitmap[POV_LEN];
            final Bitmap[] missSeq = new Bitmap[POV_LEN];
            final Bitmap[] doggySeq = new Bitmap[POV_LEN];
            final Bitmap[] hugSeq = new Bitmap[POV_LEN];
            final Bitmap[] bustSeq = new Bitmap[POV_LEN];
            final Bitmap[] bounceSeq = new Bitmap[POV_LEN];
            final Bitmap[] kneadSeq = new Bitmap[POV_LEN];
            final Bitmap[] undressSeq = new Bitmap[POV_LEN];
            final Bitmap[] undressForcedSeq = new Bitmap[POV_LEN];
            final Bitmap[] forceMissSeq = new Bitmap[POV_LEN];
            final Bitmap[] forceDoggySeq = new Bitmap[POV_LEN];
            final Bitmap[] forceSeatSeq = new Bitmap[POV_LEN];
            final Bitmap[] sideSeq = new Bitmap[POV_LEN];
            final Bitmap[] rideSeq = new Bitmap[POV_LEN];
            final Bitmap[] forceSideSeq = new Bitmap[POV_LEN];
            final Bitmap[] forceRideSeq = new Bitmap[POV_LEN];
            final Bitmap[] waitSeq = new Bitmap[POV_LEN];
            final Bitmap[] waitCrySeq = new Bitmap[POV_LEN];
            final Bitmap[] careNadeSeq = new Bitmap[POV_LEN];
            final Bitmap[] careKissSeq = new Bitmap[POV_LEN];
            final Bitmap[] careIgnoreSeq = new Bitmap[POV_LEN];
            for (int i = 0; i < POV_LEN; i++) {
                seatSeq[i] = loadBitmapOptional("loki-pov-seat-" + i + ".png");
                missSeq[i] = loadBitmapOptional("loki-pov-miss-" + i + ".png");
                doggySeq[i] = loadBitmapOptional("loki-pov-doggy-" + i + ".png");
                hugSeq[i] = loadBitmapOptional("loki-pov-hug-" + i + ".png");
                bustSeq[i] = loadBitmapOptional("loki-pov-bust-" + i + ".png");
                bounceSeq[i] = loadBitmapOptional("loki-pov-bust-bounce-" + i + ".png");
                kneadSeq[i] = loadBitmapOptional("loki-pov-bust-knead-" + i + ".png");
                undressSeq[i] = loadBitmapOptional("loki-pov-undress-" + i + ".png");
                undressForcedSeq[i] = loadBitmapOptional("loki-pov-undress-force-" + i + ".png");
                forceMissSeq[i] = loadBitmapOptional("loki-pov-force-miss-" + i + ".png");
                forceDoggySeq[i] = loadBitmapOptional("loki-pov-force-doggy-" + i + ".png");
                forceSeatSeq[i] = loadBitmapOptional("loki-pov-force-seat-" + i + ".png");
                sideSeq[i] = loadBitmapOptional("loki-pov-side-" + i + ".png");
                rideSeq[i] = loadBitmapOptional("loki-pov-ride-" + i + ".png");
                forceSideSeq[i] = loadBitmapOptional("loki-pov-force-side-" + i + ".png");
                forceRideSeq[i] = loadBitmapOptional("loki-pov-force-ride-" + i + ".png");
                waitSeq[i] = loadBitmapOptional("loki-pov-wait-" + i + ".png");
                waitCrySeq[i] = loadBitmapOptional("loki-pov-wait-cry-" + i + ".png");
                careNadeSeq[i] = loadBitmapOptional("loki-pov-care-nade-" + i + ".png");
                careKissSeq[i] = loadBitmapOptional("loki-pov-care-kiss-" + i + ".png");
                careIgnoreSeq[i] = loadBitmapOptional("loki-pov-care-ignore-" + i + ".png");
            }
            post(() -> {
                for (int i = 0; i < POV_LEN; i++) {
                    povSeat[i] = seatSeq[i];
                    povMiss[i] = missSeq[i];
                    povDoggy[i] = doggySeq[i];
                    povHug[i] = hugSeq[i];
                    povBust[i] = bustSeq[i];
                    povBustBounce[i] = bounceSeq[i];
                    povBustKnead[i] = kneadSeq[i];
                    povUndress[i] = undressSeq[i];
                    povUndressForced[i] = undressForcedSeq[i];
                    povForceMiss[i] = forceMissSeq[i];
                    povForceDoggy[i] = forceDoggySeq[i];
                    povForceSeat[i] = forceSeatSeq[i];
                    povSide[i] = sideSeq[i];
                    povRide[i] = rideSeq[i];
                    povForceSide[i] = forceSideSeq[i];
                    povForceRide[i] = forceRideSeq[i];
                    povWait[i] = waitSeq[i];
                    povWaitCry[i] = waitCrySeq[i];
                    povCareNade[i] = careNadeSeq[i];
                    povCareKiss[i] = careKissSeq[i];
                    povCareIgnore[i] = careIgnoreSeq[i];
                }
                // 欠番は直前コマで埋めてパラパラが途切れないようにする
                fillSeqGaps(povSeat);
                fillSeqGaps(povMiss);
                fillSeqGaps(povDoggy);
                fillSeqGaps(povHug);
                fillSeqGaps(povBust);
                fillSeqGaps(povBustBounce);
                fillSeqGaps(povBustKnead);
                fillSeqGaps(povUndress);
                fillSeqGaps(povUndressForced);
                fillSeqGaps(povForceMiss);
                fillSeqGaps(povForceDoggy);
                fillSeqGaps(povForceSeat);
                fillSeqGaps(povSide);
                fillSeqGaps(povRide);
                fillSeqGaps(povForceSide);
                fillSeqGaps(povForceRide);
                fillSeqGaps(povWait);
                fillSeqGaps(povWaitCry);
                fillSeqGaps(povCareNade);
                fillSeqGaps(povCareKiss);
                fillSeqGaps(povCareIgnore);
            });
            long t1 = SystemClock.uptimeMillis();
            final Bitmap[] tw = new Bitmap[41];
            tw[0] = loadBitmap("loki-tween-startled-resist-mid.png", "twSR");
            tw[1] = loadBitmap("loki-tween-startled-resist-mid35.png", "twSR35");
            tw[2] = loadBitmap("loki-tween-startled-resist-mid65.png", "twSR65");
            tw[3] = loadBitmap("loki-tween-resist-resistb-mid.png", "twRRB");
            tw[4] = loadBitmap("loki-tween-resist-tearful-mid.png", "twRT");
            tw[5] = loadBitmap("loki-tween-resist-tearful-mid35.png", "twRT35");
            tw[6] = loadBitmap("loki-tween-resist-tearful-mid65.png", "twRT65");
            tw[7] = loadBitmap("loki-tween-resistb-tearful-mid.png", "twRBT");
            tw[8] = loadBitmap("loki-tween-tearful-taken-mid.png", "twTT");
            tw[9] = loadBitmap("loki-tween-tearful-taken-mid35.png", "twTT35");
            tw[10] = loadBitmap("loki-tween-tearful-taken-mid65.png", "twTT65");
            tw[11] = loadBitmap("loki-tween-tearful-mid-mid.png", "twTM");
            tw[12] = loadBitmap("loki-tween-tearful-accept-mid.png", "twTA");
            tw[13] = loadBitmap("loki-tween-tearful-accept-mid35.png", "twTA35");
            tw[14] = loadBitmap("loki-tween-tearful-accept-mid65.png", "twTA65");
            tw[15] = loadBitmap("loki-tween-taken-takenb-mid.png", "twTk");
            tw[16] = loadBitmap("loki-tween-accept-melt-mid.png", "twAM");
            tw[17] = loadBitmap("loki-tween-accept-melt-mid35.png", "twAM35");
            tw[18] = loadBitmap("loki-tween-accept-melt-mid65.png", "twAM65");
            tw[19] = loadBitmap("loki-tween-melt-meltb-mid.png", "twMM");
            tw[20] = loadBitmap("loki-tween-melt-meltb-mid35.png", "twMM35");
            tw[21] = loadBitmap("loki-tween-melt-meltb-mid65.png", "twMM65");
            tw[22] = loadBitmap("loki-tween-melt-from-mid.png", "twMF");
            tw[23] = loadBitmap("loki-tween-accept-from-mid.png", "twAF");
            tw[24] = loadBitmap("loki-tween-inside-melt-mid.png", "twIM");
            tw[25] = loadBitmap("loki-tween-inside-melt-mid35.png", "twIM35");
            tw[26] = loadBitmap("loki-tween-inside-accept-mid.png", "twIA");
            tw[27] = loadBitmap("loki-tween-bold-boldb-mid.png", "twBB");
            tw[28] = loadBitmap("loki-tween-tease-teaseb-mid.png", "twTe");
            tw[29] = loadBitmap("loki-tween-from-fromb-mid.png", "twFF");
            tw[30] = loadBitmap("loki-tween-deep-bold-mid.png", "twDB");
            tw[31] = loadBitmap("loki-tween-idle2-idle3-mid.png", "twI23");
            tw[32] = loadBitmap("loki-tween-idle3-meltb-mid.png", "twI3M");
            tw[33] = loadBitmap("loki-tween-mid-accept-mid.png", "twMA");
            tw[34] = loadBitmap("loki-tween-sob-sobb-mid.png", "twSob");
            tw[35] = loadBitmap("loki-tween-sob-sobb-mid35.png", "twSob35");
            tw[36] = loadBitmap("loki-tween-sob-sobb-mid65.png", "twSob65");
            tw[37] = loadBitmap("loki-tween-tearful-sob-mid.png", "twTSob");
            tw[38] = loadBitmap("loki-tween-sob-aftercare-mid.png", "twSobCare");
            tw[39] = loadBitmap("loki-tween-rear-rearb-mid.png", "twRear");
            tw[40] = loadBitmap("loki-tween-seat-seatb-mid.png", "twSeat");
            Log.i(TAG, "Tweens decoded " + (SystemClock.uptimeMillis() - t1) + "ms total=" + (SystemClock.uptimeMillis() - t0) + "ms");
            post(() -> {
                twStartledResist = tw[0]; twStartledResist35 = tw[1]; twStartledResist65 = tw[2];
                twResistResistB = tw[3]; twResistTearful = tw[4]; twResistTearful35 = tw[5]; twResistTearful65 = tw[6];
                twResistBTearful = tw[7]; twTearfulTaken = tw[8]; twTearfulTaken35 = tw[9]; twTearfulTaken65 = tw[10];
                twTearfulMid = tw[11]; twTearfulAccept = tw[12]; twTearfulAccept35 = tw[13]; twTearfulAccept65 = tw[14];
                twTakenTakenB = tw[15]; twAcceptMelt = tw[16]; twAcceptMelt35 = tw[17]; twAcceptMelt65 = tw[18];
                twMeltMeltB = tw[19]; twMeltMeltB35 = tw[20]; twMeltMeltB65 = tw[21];
                twMeltFrom = tw[22]; twAcceptFrom = tw[23]; twInsideMelt = tw[24]; twInsideMelt35 = tw[25]; twInsideAccept = tw[26];
                twBoldBoldB = tw[27]; twTeaseTeaseB = tw[28]; twFromFromB = tw[29]; twDeepBold = tw[30];
                twIdle2Idle3 = tw[31]; twIdle3MeltB = tw[32]; twMidAccept = tw[33];
                twSobSobB = tw[34]; twSobSobB35 = tw[35]; twSobSobB65 = tw[36];
                twTearfulSob = tw[37]; twSobAftercare = tw[38]; twRearRearB = tw[39]; twSeatSeatB = tw[40];
                heavyReady = true;
                Log.i(TAG, "Heavy assets ready");
                invalidate();
            });
        }


        private void initSe() {
            try {
                sePool = new SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                    .build();
                seBreath = sePool.load(getContext().getAssets().openFd("se/breath.wav"), 1);
                seHeart = sePool.load(getContext().getAssets().openFd("se/heart.wav"), 1);
            } catch (Exception e) {
                Log.w(TAG, "SE load failed", e);
            }
        }

        private void playSe(int id, float vol) {
            if (sePool == null || id == 0) return;
            long now = SystemClock.uptimeMillis();
            if (now - lastSeAt < 90) return;
            lastSeAt = now;
            try { sePool.play(id, vol, vol, 1, 0, 1f); }
            catch (Exception ignored) {}
        }

        private void playMoanSe(float vol) {
            // TTS中は喘ぎを弱める／間を空ける（声とぶつかって潰さない）
            long busy = speechBusyLeft();
            if (busy > 400) return;
            if (busy > 0) vol *= 0.35f;
            int[] ids = {seMoan1, seMoan2, seMoan3, seMoan4, seMoan5, seBreath, seSob};
            int idx = Math.floorMod(thrustCount + moanStep + voicePattern + reactionSalt, ids.length);
            int id = ids[idx];
            if (id == 0) id = seBreath;
            float rate = isForcedInsert() ? 0.92f + (roughLevel * 0.03f) : 0.96f + (intensityBand() * 0.04f);
            if (roundIndex > 0) rate = Math.min(1.18f, rate + 0.04f * roundIndex);
            if (sePool == null || id == 0) return;
            long now = SystemClock.uptimeMillis();
            if (now - lastSeAt < (busy > 0 ? 220 : 120)) return;
            lastSeAt = now;
            try { sePool.play(id, vol, vol, 1, 0, Math.max(0.85f, Math.min(1.18f, rate))); }
            catch (Exception ignored) {}
        }

        /** 自動距離：ゆっくり／こらえ高＝密着、激しい＝胸見え。解除は慣性付き */
        private void updateAutoIntimacy(float dtStep) {
            if (!isPistonActive() || intimacyMode == 2) return;
            if (intimacyLocked && intimacyMode == 1) {
                intimacyDist = Math.min(1f, intimacyDist + 0.08f * dtStep);
                return;
            }
            if (intimacyLocked && intimacyMode == 0) {
                // 少し離す指定：慣性時間中は密着を残す
                if (SystemClock.uptimeMillis() < hugInertiaUntil) {
                    intimacyDist = Math.max(0.55f, intimacyDist - 0.03f * dtStep);
                } else {
                    intimacyDist = Math.max(0f, intimacyDist - 0.1f * dtStep);
                }
                return;
            }
            // 座位は常に近め
            float target;
            if (position == 2) {
                target = 0.72f + (pistonSpeed < 0.9f ? 0.18f : 0f);
            } else if (position == 1) {
                target = pistonSpeed < 1.0f && endure > 45 ? 0.55f : 0.2f;
            } else {
                target = 0.15f;
                if (pistonSpeed <= 0.95f) target += 0.35f;
                if (endure > 55) target += 0.25f;
                if (pistonSpeed >= 1.35f || roughLevel >= 2) target -= 0.35f;
                if (roundIndex > 0) target += 0.12f; // 二回戦は寄りやすい
            }
            target = Math.max(0f, Math.min(1f, target));
            intimacyDist += (target - intimacyDist) * Math.min(0.2f, 0.06f * dtStep);
            // 表示モードへ反映（ヒステリシス）
            if (intimacyDist > 0.62f) intimacyMode = 1;
            else if (intimacyDist < 0.42f) intimacyMode = 0;
        }

        private String distCaption() {
            if (intimacyMode == 2) return "……ん。";
            if (SystemClock.uptimeMillis() < hugInertiaUntil && intimacyDist > 0.5f) return "密着";
            if (intimacyDist > 0.6f || intimacyMode == 1) return "密着";
            if (breastBounce > 0.35f) return "……ん。";
            return "……ん。";
        }

        /** TTSの隙間に薄いSEを挟む（声を止めない） */
        private final Runnable seGapTick = new Runnable() {
            public void run() {
                if (!(stage == 2 || stage == 3 || stage == 5 || stage == 7)) return;
                if (kissAudioShouldStop()) return;
                if (speechBusyLeft() > 0) {
                    postDelayed(this, speechBusyLeft() + 160);
                    return;
                }
                if ((lovingInsert || forcedInsert || keepSobbing()) && climaxMode != 0 && climaxMode != 4) {
                    if (sexPrepStep < 3) playSe(seFabric, 0.28f);
                    else if (keepSobbing()) playMoanSe(0.28f);
                    else playMoanSe(isPistonActive() ? 0.32f : 0.22f);
                }
                postDelayed(this, keepSobbing() ? 1600 : isPistonActive() ? 1400 : 2400);
            }
        };

        private void loadProgress() {
            SharedPreferences p = prefs();
            // 解放進捗は残すが、起動時の顔は落ち着いた状態から（前回のとろけ引き継ぎをやめる）
            int saved = Math.max(0, Math.min(5, p.getInt("flutter", 0)));
            unlockPeak = Math.max(saved, Math.max(0, Math.min(5, p.getInt("unlock_peak", saved))));
            flutter = 0;
            ecstasy = false;
            routeFilter = Math.max(0, Math.min(2, p.getInt("route_filter", 0)));
            showTutorial = !p.getBoolean("tutorial_done", false);
            sweetClears = Math.max(0, p.getInt("sweet_clears", 0));
            roughClears = Math.max(0, p.getInt("rough_clears", 0));
            traumatized = p.getBoolean("traumatized", false);
            traumaHealPending = p.getBoolean("trauma_heal", false);
            traumaHealAt = p.getLong("trauma_heal_at", 0L);
            traumaPhase = Math.max(0, Math.min(3, p.getInt("trauma_phase", traumatized ? 1 : 0)));
            traumaPhaseAt = p.getLong("trauma_phase_at", 0L);
            traumaMarkedAt = p.getLong("trauma_marked_at", 0L);
            careMood = Math.max(0, Math.min(3, p.getInt("care_mood", 0)));
            lastFinishMode = Math.max(0, Math.min(4, p.getInt("last_finish", 0)));
            traumaGreetingDone = false;
            applyRouteFilter(false);
            if (traumatized && traumaPhase <= 0) traumaPhase = 1;
            if (traumatized) {
                postDelayed(() -> {
                    if (stage == 0 && !traumaGreetingDone) {
                        traumaGreetingDone = true;
                        say(traumaGreetingLine());
                    }
                }, 700);
            }
        }

        void saveProgress() {
            unlockPeak = Math.max(unlockPeak, flutter);
            prefs().edit()
                .putInt("flutter", flutter)
                .putInt("unlock_peak", unlockPeak)
                .putBoolean("ecstasy", false) // 起動時は必ずクールダウン
                .putInt("route_filter", routeFilter)
                .putBoolean("tutorial_done", !showTutorial)
                .putInt("sweet_clears", sweetClears)
                .putInt("rough_clears", roughClears)
                .putBoolean("traumatized", traumatized)
                .putBoolean("trauma_heal", traumaHealPending)
                .putLong("trauma_heal_at", traumaHealAt)
                .putInt("trauma_phase", traumaPhase)
                .putLong("trauma_phase_at", traumaPhaseAt)
                .putLong("trauma_marked_at", traumaMarkedAt)
                .putInt("care_mood", careMood)
                .putInt("last_finish", lastFinishMode)
                .apply();
        }

        private String traumaGreetingLine() {
            if (traumaPhase >= 3 || traumaHealPending || careMood == 1 || careMood == 2) {
                return careMood == 2
                        ? "……キスで宥めてもらった……まだ赤いけど、少し、落ち着いてきた……。"
                        : "……ん。";
            }
            if (traumaPhase == 2) {
                return "……ん。";
            }
            if (careMood == 3) {
                return "……ん。";
            }
            return "……まだ、昨日の熱が……残ってる……。平気な顔、できない……。";
        }

        private boolean traumaCared() {
            return traumaHealPending || aftercare == 1 || aftercare == 2 || careMood == 1 || careMood == 2;
        }

        /** フェーズ継続時間。ケアで短縮、放置でやや長い。時間で泣き→怯え→回復 */
        private long traumaPhaseDurationMs(int phase) {
            boolean cared = traumaCared();
            long dur;
            if (phase <= 1) dur = cared ? 9000L : 20000L;      // 泣き
            else if (phase == 2) dur = cared ? 11000L : 26000L;  // 怯え
            else dur = cared ? 7000L : 22000L;                   // 余韻警戒→回復
            if (careMood == 3 && !cared) dur = (long)(dur * 1.2f);
            if (flutter >= 3) dur = (long)(dur * 1.15f);
            return dur;
        }

        private void scheduleTraumaPhase(long now) {
            if (traumaPhase <= 0) traumaPhase = traumatized ? 1 : 0;
            traumaPhaseAt = now + traumaPhaseDurationMs(traumaPhase);
        }

        /** ケア後の回復加速（メニューに戻っても消さない） */
        private void beginTraumaHeal(long delayMs) {
            traumaHealPending = true;
            long now = SystemClock.uptimeMillis();
            long at = now + Math.max(4000L, delayMs);
            if (traumaHealAt <= 0 || at < traumaHealAt) traumaHealAt = at;
            // いまのフェーズ残りを短縮して次（怯え／回復）へ早く進める
            if (traumatized) {
                if (traumaPhase <= 0) traumaPhase = 1;
                long soon = now + Math.max(3500L, delayMs / 2);
                if (traumaPhaseAt <= 0 || traumaPhaseAt > soon) traumaPhaseAt = soon;
            }
            saveProgress();
        }

        private boolean traumaRecovering() {
            return traumatized && (traumaCared() || traumaPhase >= 2);
        }

        private String traumaMoodCaption() {
            if (!traumatized) return "";
            if (traumaPhase >= 3) return traumaCared() ? "落ち着きかけ" : "まだ目が赤い";
            if (traumaPhase == 2) return "おびえてる";
            if (traumaCared()) return "……ん。";
            return "……ん。";
        }

        /** 時間で 泣き→怯え→余韻→回復。ケアなしでも進む */
        private void tickTraumaPhases(long now) {
            if (!traumatized) {
                traumaPhase = 0;
                return;
            }
            if (traumaPhase <= 0) traumaPhase = 1;
            if (traumaMarkedAt <= 0) traumaMarkedAt = now;
            if (traumaPhaseAt <= 0) scheduleTraumaPhase(now);
            // 旧 healAt があればフェーズ期限を早めない程度に参照
            if (traumaHealPending && traumaHealAt > 0 && traumaHealAt < traumaPhaseAt) {
                traumaPhaseAt = traumaHealAt;
            }
            if (now < traumaPhaseAt) return;
            if (flutter > 3 && traumaPhase >= 3) {
                // 熱いと余韻が少し残る
                traumaPhaseAt = now + 5000L;
                return;
            }
            if (traumaPhase <= 1) {
                traumaPhase = 2;
                scheduleTraumaPhase(now);
                idleCryBurstUntil = 0;
                if (stage == 0 && speechBusyLeft() <= 0) {
                    sayPri(pickReaction(new String[]{
                        "……ん。",
                        "……はっ……涙、収まった。……なのに、びくってする……。",
                        "……ん。"
                    }), PRI_BREATH);
                }
            } else if (traumaPhase == 2) {
                traumaPhase = 3;
                scheduleTraumaPhase(now);
                if (stage == 0 && speechBusyLeft() <= 0) {
                    sayPri(pickReaction(new String[]{
                        "……びくっ……まだ、身構えてる……。少しだけ、楽……。",
                        "……ん。",
                        "……ん……警戒、してる。……時間、置けば……平気に、なる……。"
                    }), PRI_BREATH);
                }
            } else {
                traumatized = false;
                traumaPhase = 0;
                traumaHealPending = false;
                traumaHealAt = 0;
                traumaPhaseAt = 0;
                traumaMarkedAt = 0;
                if (aftercare != 3) aftercare = 0;
                if (careMood == 3) careMood = 0;
                idleCryBurstUntil = 0;
                if (stage == 0 && speechBusyLeft() <= 0) {
                    sayPri(pickReaction(new String[]{
                        "……ん。",
                        "……ふぅ……怖さ、薄れた。……普通の顔、できる……。",
                        "……ん……戻れた。……また、優しくして……ね。"
                    }), PRI_BREATH);
                }
            }
            saveProgress();
        }

        private void tryClearTrauma(long now) {
            tickTraumaPhases(now);
        }

        /** キス離脱／キス終わりで喘ぎループを止める */
        private void stopKissAudioLoops() {
            stopSpeech();
            removeCallbacks(moanTick);
            removeCallbacks(breathTick);
            removeCallbacks(cryTick);
            removeCallbacks(seGapTick);
        }

        private boolean kissAudioShouldStop() {
            if (climaxMode == 4) return true; // キスだけで離れた
            if (leavingClose && climaxMode != 1 && climaxMode != 2 && climaxMode != 3 && !keepSobbing())
                return true;
            return false;
        }

        private int progressLevel() {
            return Math.max(flutter, unlockPeak);
        }

        /** 口調：甘い寄りはマスター、犯し寄りはあんた／最低呼び */
        private String you() {
            if (forcedInsert || roughClears > sweetClears) return "あんた";
            return "マスター";
        }

        private boolean bitterTone() {
            return forcedInsert || roughClears > sweetClears + 1;
        }

        private void applyRouteFilter(boolean resetSelection) {
            if (routeFilter == 1) styleOrder = styleOrderSweet;
            else if (routeFilter == 2) styleOrder = styleOrderRough;
            else styleOrder = styleOrderAll;
            if (resetSelection) selection = 0;
            else selection = Math.max(0, Math.min(styleOrder.length - 1, selection));
        }

        private boolean isSweetVariant(int v) {
            return v == 11 || v == 9 || v == 8 || v == 5 || v <= 4;
        }

        private String routeName() {
            return "";
        }

        private String positionName() {
            return "";
        }

        private Bitmap cycle3(Bitmap a, Bitmap mid, Bitmap b, long stepMs) {
            // 短すぎる切替はフラッシュに見えるので下限を設ける
            long step = Math.max(700L, stepMs);
            int slot = (int)((SystemClock.uptimeMillis() / step) % 3);
            Bitmap pick = slot == 0 ? a : slot == 1 ? mid : b;
            if (pick == null) pick = a != null ? a : (b != null ? b : mid);
            return orIdle(pick);
        }

        private Bitmap cycle5(Bitmap a, Bitmap m35, Bitmap mid, Bitmap m65, Bitmap b, long stepMs) {
            long step = Math.max(650L, stepMs);
            int slot = (int)((SystemClock.uptimeMillis() / step) % 5);
            Bitmap pick = slot == 0 ? a : slot == 1 ? m35 : slot == 2 ? mid : slot == 3 ? m65 : b;
            if (pick == null) pick = a != null ? a : b;
            return orIdle(pick);
        }

        /** 同じ脱衣度の2コマだけを往復（服を戻さない） */
        private Bitmap pulse2(Bitmap a, Bitmap b, long stepMs) {
            if (a == null) return b != null ? b : idle0;
            if (b == null) return a;
            long step = Math.max(900L, stepMs); // 点滅防止
            return ((SystemClock.uptimeMillis() / step) % 2) == 0 ? a : b;
        }

        /** 段階内で from→to へ一方向。戻らない */
        private Bitmap progressHold(Bitmap from, Bitmap to, long since, long durMs) {
            if (to == null) return from;
            if (from == null) return to;
            long age = SystemClock.uptimeMillis() - since;
            if (age < Math.max(1L, durMs / 2)) return from;
            return to;
        }

        private void raiseUndress(int level) {
            if (level > undressLevel) {
                undressLevel = level;
                prepStepAt = SystemClock.uptimeMillis();
                // 脱衣はワンショット先頭から。完了後は息だけの微動（ループ脱衣禁止）
                // 12コマ帯：0-1閉じ / 2-6はだけ / 7-11肌・開脚
                undressFlipSlot = undressLevel <= 0 ? 0 : undressLevel == 1 ? 2 : 7;
                undressFlipAt = 0;
                undressAnimDone = false;
                undressBreathAlt = 0;
            }
        }

        private Bitmap loadBitmapOptional(String name) {
            try {
                return loadBitmap(name, name);
            } catch (RuntimeException e) {
                return null;
            }
        }

        private void fillSeqGaps(Bitmap[] s) {
            if (s == null || s.length == 0) return;
            for (int i = 1; i < s.length; i++) {
                if (s[i] == null) s[i] = s[i - 1];
            }
        }

        private boolean skippableAsset(String name) {
            return name.startsWith("loki-body-")
                    || name.startsWith("loki-pov-")
                    || name.startsWith("loki-sex-")
                    || name.startsWith("loki-forced-");
        }

        private Bitmap loadBitmap(String name, String label) {
            if (skippableAsset(name)) return null;
            try {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                try (java.io.InputStream probe = getAssets().open(name)) {
                    BitmapFactory.decodeStream(probe, null, bounds);
                }
                // 挿入POV／顔はぼやけ防止で高解像のまま。体単体のみ軽く間引き
                boolean body = name.startsWith("loki-body-");
                boolean idleFace = name.startsWith("loki-idle-");
                boolean povPack = name.startsWith("loki-pov-") || name.startsWith("loki-kiss-");
                int maxEdge = body ? 640 : (idleFace || povPack) ? 960 : 720;
                int longer = Math.max(Math.max(1, bounds.outWidth), Math.max(1, bounds.outHeight));
                int sample = 1;
                while (longer / sample > maxEdge * 2) sample *= 2;
                // POV／待機顔は間引かない（挿入中のブレ主因だった）
                if (idleFace || povPack) sample = 1;
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = sample;
                // POVは565でメモリ負荷を下げて落ちにくくする（見た目優先の顔は8888）
                opts.inPreferredConfig = (body || povPack) ? Bitmap.Config.RGB_565 : Bitmap.Config.ARGB_8888;
                try (java.io.InputStream stream = getAssets().open(name)) {
                    Bitmap bitmap = BitmapFactory.decodeStream(stream, null, opts);
                    if (bitmap == null) throw new java.io.IOException(label + " decode failed");
                    int w = bitmap.getWidth(), h = bitmap.getHeight();
                    int longEdge = Math.max(w, h);
                    // POVは原寸維持。その他の縮小はニアレスト（バイリニアで軟化しない）
                    if (!povPack && !idleFace && longEdge > maxEdge) {
                        float s = maxEdge / (float) longEdge;
                        Bitmap scaled = Bitmap.createScaledBitmap(bitmap,
                                Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s)), false);
                        if (scaled != bitmap) bitmap.recycle();
                        bitmap = scaled;
                    }
                    return bitmap;
                }
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        }

        void move(int direction) {
            if (showTutorial) return;
            // 速度は画面上下。つるはメニュー／挿入コマンド専用。
            if (stage == 0) {
                selection = Math.max(0, Math.min(styleOrder.length - 1, selection + direction));
                previewAt = SystemClock.uptimeMillis();
                previewZoom = 0f;
            } else if (stage == 1) {
                selection = direction < 0 ? 0 : 1;
            } else if (stage == 2 && (lovingInsert || forcedInsert) && climaxMode == 1 && !leavingClose) {
                String[] cmds = thrustMenu();
                thrustCmd = (thrustCmd + direction + cmds.length) % cmds.length;
            } else if (stage == 4 || stage == 5 || stage == 6 || stage == 7) {
                String[] menu = stage == 5 ? afterglowMenu() : stage == 6 ? positionMenu() : stage == 7 ? finishMenu() : closeMenu();
                if (menu.length <= 2) selection = direction < 0 ? 0 : 1;
                else selection = (selection + direction + menu.length) % menu.length;
                if (stage == 4 && closeDeadline < Long.MAX_VALUE / 8)
                    closeDeadline = SystemClock.uptimeMillis() + 15000;
            } else {
                return;
            }
            invalidate();
        }

        private String[] thrustMenu() {
            if (sexPrepStep < 3) {
                return new String[]{prepAdvanceLabel(), "……ん。", forcedInsert || variant == 10 ? "優しく戻す" : "いったん離す"};
            }
            if (forcedInsert || variant == 10)
                return new String[]{"……ん。", "もっと乱暴に", "……ん。", "キスしながら", "……ん。", "少し離す", "……ん。", "果てる"};
            return new String[]{"もっと深く", "激しくする", "ゆっくり", "キスする", "抱きしめる", "……ん。", "少し離す", "……ん。", "果てる"};
        }

        private String prepAdvanceLabel() {
            if (sexPrepStep <= 0) return forcedInsert || variant == 10 ? "……ん。" : "……ん。";
            if (sexPrepStep == 1) return forcedInsert || variant == 10 ? "……ん。" : "……ん。";
            if (sexPrepStep == 2) return forcedInsert || variant == 10 ? "……ん。" : "……ん。";
            return forcedInsert || variant == 10 ? "……ん。" : "……ん。";
        }

        private String commandPreview() {
            if (stage == 2 && (lovingInsert || forcedInsert) && climaxMode == 1 && !leavingClose) {
                String[] cmds = thrustMenu();
                return "次: " + cmds[Math.max(0, Math.min(cmds.length - 1, thrustCmd))];
            }
            if (stage == 4 || stage == 5 || stage == 6 || stage == 7) {
                String[] menu = stage == 5 ? afterglowMenu() : stage == 6 ? positionMenu() : stage == 7 ? finishMenu() : closeMenu();
                return "次: " + menu[Math.max(0, Math.min(menu.length - 1, selection))];
            }
            if (stage == 1) {
                if (variant == 10) return selection == 0 ? "……ん。" : "次: やめる";
                return selection == 0 ? "次: はじめる" : "次: また今度";
            }
            if (stage == 3) return "次: 余韻へ";
            if (stage == 8) return "次: メニューへ";
            return "";
        }

        private void applyThrustCmd() {
            String[] cmds = thrustMenu();
            String cmd = cmds[Math.max(0, Math.min(cmds.length - 1, thrustCmd))];
            if (sexPrepStep < 3) {
                if ("……ん。".equals(cmd)) {
                    advanceSexPrep(true);
                } else if ("優しく戻す".equals(cmd)) {
                    softResetToSweet();
                } else if ("いったん離す".equals(cmd)) {
                    cancel();
                } else {
                    advanceSexPrep(false);
                }
                return;
            }
            kissWhileUntil = 0;
            if ("……ん。".equals(cmd)) {
                pistonStartedAt = SystemClock.uptimeMillis();
                thrustPoseBias = forcedInsert || variant == 10 ? 2 : 0;
                lastPovSlot = -1;
                nudgePistonSpeed(0.08f);
                refuse = Math.max(0, refuse - 8);
                say(pickReaction(new String[]{
                    "……やっ……まだ、続くの……んぁあっ……！",
                    "……ん。",
                    "……やめ、て……なのに、止まらない……うぅっ……！",
                    "……ん。"
                }));
                playSe(seThrust, 0.5f);
            } else if ("もっと乱暴に".equals(cmd)) {
                escalateRough();
            } else if ("……ん。".equals(cmd)) {
                escalateRough();
                thrustPoseBias = 2;
                intimacyMode = 0;
                intimacyDist = 0.2f;
                lastPovSlot = -1;
                bodyDepthSlot = POV_LEN / 2;
                nudgePistonSpeed(0.18f);
                refuse = Math.max(0, refuse - 14);
                say(pickReaction(new String[]{
                    "……やっ……動けない……んぁあっ……！",
                    "……ん。",
                    "……ん。",
                    "……だめ……逃げられない……うぅっ……！"
                }));
                playSe(seThrust, 0.58f);
            } else if ("……ん。".equals(cmd)) {
                beginMidPositionChange();
            } else if ("もっと深く".equals(cmd)) {
                thrustPoseBias = 1;
                lockArchBand(5200L);
                lastPovSlot = -1;
                nudgePistonSpeed(0.25f);
                refuse = Math.max(0, refuse - 12);
                say(pickReaction(new String[]{
                    "……ん。",
                    "……そこ……深い……顔、しかめちゃう……っ！",
                    "……んぁ……深く、して……反っちゃう……！"
                }));
                playSe(seThrust, 0.4f);
            } else if ("激しくする".equals(cmd)) {
                thrustPoseBias = 3;
                intimacyMode = 0;
                intimacyLocked = false;
                lockArchBand(8000L);
                lastPovSlot = -1;
                bodyDepthSlot = 4;
                nudgePistonSpeed(0.55f);
                roughLevel = Math.min(3, roughLevel + 1);
                voicePattern = 4;
                say(pickReaction(new String[]{
                    "……んぁあっ……急に、激しい……のけぞっ……っ！",
                    "……そんな、強く……顔、しかめちゃう……っ！",
                    "……やっ……速い……体が、反っちゃう……っ！",
                    "……ん。"
                }));
                playSe(seThrust, 0.72f);
            } else if ("キスする".equals(cmd) || "キスしながら".equals(cmd)) {
                kissWhileUntil = SystemClock.uptimeMillis() + 8000L;
                lastPovSlot = -1;
                bodyDepthSlot = 0;
                say(pickReaction(forcedInsert || variant == 10
                        ? new String[]{
                            "……ん。",
                            "……動いてるのに……キス、なんて……んぅ……。",
                            "……ん。"
                        }
                        : new String[]{
                            "……ん。",
                            "……動いてるのに、唇……ふさがれて……ん……。",
                            "……ん。"
                        }));
            } else if ("ゆっくり".equals(cmd)) {
                thrustPoseBias = 0;
                lastPovSlot = -1;
                nudgePistonSpeed(-0.3f);
                intimacyLocked = false;
                intimacyMode = 1;
                intimacyDist = Math.max(intimacyDist, 0.75f);
                say(pickReaction(new String[]{
                    "……ん……ゆっくり、がいい……はぁ……。",
                    "……ゆっくり……感じてる……ん……。",
                    "……ん。"
                }));
            } else if ("抱きしめる".equals(cmd)) {
                intimacyLocked = true;
                intimacyMode = 1;
                intimacyDist = 1f;
                thrustPoseBias = 0;
                lastPovSlot = -1;
                nudgePistonSpeed(-0.12f);
                say(pickReaction(new String[]{
                    "……ん……抱きしめて……顔、近い……っ。",
                    "……くっつかれると……安心、なのに、熱い……んぁ……。",
                    "……視界、あなたでいっぱい……離さないで……。"
                }));
                playMoanSe(0.28f);
            } else if ("……ん。".equals(cmd)) {
                intimacyLocked = true;
                intimacyMode = 2;
                intimacyDist = 0.35f;
                thrustPoseBias = 0;
                lastPovSlot = -1;
                breastBounce = 1f;
                breastAsym = (reactionSalt % 2 == 0) ? 1f : -1f;
                breastBounceUntil = SystemClock.uptimeMillis() + 2600;
                if (forcedInsert || variant == 10) {
                    refuse = Math.max(0, refuse - (12 + roughLevel * 4));
                    sexMoodSticky = 1;
                    sexMoodAt = 0;
                    voicePattern = refuse <= 35 ? 4 : 3;
                }
                if (roundIndex > 0) {
                    endure = Math.max(0, endure - (8 + roundIndex * 4));
                    breastBounce = 1f;
                }
                say(pickReaction(forcedInsert || variant == 10
                        ? new String[]{
                            "……ん。",
                            "……ん。",
                            "……ん。"
                        }
                        : roundIndex > 0
                        ? new String[]{
                            "……ん。",
                            "……ん。",
                            "……ん。"
                        }
                        : new String[]{
                            "……ん。",
                            "……ん。",
                            "……ふふ……触って……感じてるの、ばれる……。"
                        }));
                playMoanSe(0.34f);
            } else if ("少し離す".equals(cmd)) {
                intimacyLocked = true;
                intimacyMode = 0;
                hugInertiaUntil = SystemClock.uptimeMillis() + 420;
                say(pickReaction(new String[]{
                    "……ん。",
                    "……距離、あくと……見られてる感じ……んっ……。",
                    "……ふふ……離しても、視線は近い……。"
                }));
            } else if ("優しく戻す".equals(cmd)) {
                softResetToSweet();
            } else if ("果てる".equals(cmd)) {
                enterFinishMenu();
            }
            invalidate();
        }

        /** 突き帯（しかめ→のけぞり）をしばらく固定してコマが切り替わるようにする */
        private void lockArchBand(long ms) {
            flipMotionKind = 2;
            flipMotionUntil = SystemClock.uptimeMillis() + ms;
            flipMotionLeft = 5;
        }

        private void escalateRough() {
            lockArchBand(6400L);
            roughLevel = Math.min(3, roughLevel + 1);
            nudgePistonSpeed(0.28f);
            refuse = Math.max(0, refuse - (10 + roughLevel * 6));
            endure = Math.max(0, endure - (6 + roughLevel * 4));
            voicePattern = roughLevel >= 2 ? 4 : 3;
            playSe(seThrust, 0.6f);
            say(pickReaction(roughLevel >= 3
                    ? new String[]{
                        "……ん。",
                        "……ん。",
                        "……ん。"
                    }
                    : roughLevel == 2
                    ? new String[]{
                        "……やっ……速く……深い……痛い……んぁあっ……！",
                        "……ん。",
                        "……ん。"
                    }
                    : new String[]{
                        "……んぁっ……急に、乱暴……っ！",
                        "……ん。",
                        "……ん。"
                    }));
            if (endure <= 0 && !leavingClose) {
                endure = Math.max(18, 28 - roughLevel * 3);
                endureWarnLevel = 0;
            }
            invalidate();
        }

        private void beginMidPositionChange() {
            midPosPick = true;
            stage = 6;
            selection = position;
            // 体位選択中は奥突き／茫然（白目）に落とさない。浅い構図で待つ
            bodyDepthSlot = Math.min(5, Math.max(0, POV_LEN / 4));
            bodyDepthAt = SystemClock.uptimeMillis();
            lastPovSlot = -1;
            povCycleDir = 1;
            lastThrust = 0f;
            hipBounce = 0f;
            impactFlash = 0f;
            sexMoodSticky = forcedInsert || variant == 10 ? 1 : 0; // 拒否／こらえ（茫然禁止）
            sexMoodAt = SystemClock.uptimeMillis();
            positionSettleUntil = SystemClock.uptimeMillis() + 1200;
            say(forcedInsert || variant == 10
                    ? pickReaction(new String[]{
                        "……やっ……体勢、変えないで……んっ……！",
                        "……ん。",
                        "……ん。"
                    })
                    : pickReaction(new String[]{
                        "……ん。",
                        "……ん。",
                        "……ん。"
                    }));
            invalidate();
        }

        private void applyMidPosition(int next) {
            int prev = position;
            position = Math.max(0, Math.min(4, next));
            midPosPick = false;
            stage = 2;
            thrustCmd = 0;
            // 脱いだ状態のまま体位だけ変える
            raiseUndress(3);
            sexPrepStep = 3;
            long now = SystemClock.uptimeMillis();
            pistonStartedAt = now;
            pistonPhaseAt = now;
            // 体位切替の歪み／白目防止：浅いコマで着地、茫然ムードを捨てる
            lastThrust = 0f;
            hipBounce = 0f;
            impactFlash = 0f;
            povAnimPhase = 0.25f;
            bodyDepthSlot = Math.min(5, Math.max(0, POV_LEN / 4));
            bodyDepthAt = now;
            lastPovSlot = -1;
            povCycleDir = 1;
            flipMotionKind = 5;
            flipMotionLeft = 2;
            flipMotionUntil = now + 1800;
            positionSettleUntil = now + 1400;
            sexMoodSticky = forcedInsert ? 1 : 0;
            sexMoodAt = now;
            intimacyLocked = false;
            if (position == 2) {
                intimacyMode = 1;
                intimacyDist = 0.65f;
            } else {
                if (intimacyMode == 2 && position == 1) intimacyMode = 0;
                intimacyDist = Math.min(intimacyDist, 0.35f);
            }
            if (forcedInsert) {
                roughLevel = Math.min(3, roughLevel + (position != prev ? 1 : 0));
                refuse = Math.max(0, refuse - 10);
                voicePattern = 3;
            }
            playSe(seFabric, 0.25f);
            playSe(seThrust, 0.45f);
            if (position == 1) {
                say(forcedInsert
                        ? pickReaction(new String[]{
                            "……ん。",
                            "……ん。",
                            "……ん。"
                        })
                        : pickReaction(new String[]{
                            "……んぁっ……後ろから……深い……っ！",
                            "……ん。",
                            "……ん……背中、感じてる……っ！"
                        }));
            } else if (position == 4) {
                say(forcedInsert
                        ? pickReaction(new String[]{
                            "……やっ……上から……動かされる……んぁっ……！",
                            "……ん。",
                            "……ん。"
                        })
                        : pickReaction(new String[]{
                            "……ん……上から……見て……っ！",
                            "……ん。",
                            "……はぁ……この角度……近い……っ！"
                        }));
            } else if (position == 3) {
                say(forcedInsert
                        ? pickReaction(new String[]{
                            "……やっ……横向き……逃げられない……んっ……！",
                            "……ん。",
                            "……ん。"
                        })
                        : pickReaction(new String[]{
                            "……ん……横から……くっついて……っ！",
                            "……ん。",
                            "……んぁ……横向き……楽なのに、深い……っ！"
                        }));
            } else if (position == 2) {
                say(forcedInsert
                        ? pickReaction(new String[]{
                            "……ん。",
                            "……対面なのに……逃げ場、ない……っ！",
                            "……ん。"
                        })
                        : pickReaction(new String[]{
                            "……ん。",
                            "……ん。",
                            "……ふふ……対面……恥ずかしい……っ！"
                        }));
            } else {
                say(forcedInsert
                        ? pickReaction(new String[]{
                            "……ん。",
                            "……ん。",
                            "……ん。"
                        })
                        : pickReaction(new String[]{
                            "……ん。",
                            "……仰向け……見て……動いて……ん……！",
                            "……んっ……いちばん、近い……好き……っ！"
                        }));
            }
            invalidate();
        }

        private void advanceSexPrep(boolean skipToInsert) {
            int before = sexPrepStep;
            if (skipToInsert) {
                sexPrepStep = 3;
                raiseUndress(3);
            } else {
                sexPrepStep = Math.min(3, sexPrepStep + 1);
                raiseUndress(sexPrepStep);
            }
            thrustCmd = 0;
            prepStepAt = SystemClock.uptimeMillis();
            playSe(sexPrepStep <= 2 ? seFabric : seThrust, 0.4f);
            if (sexPrepStep == 1) {
                say(forcedInsert
                        ? pickReaction(new String[]{
                            "……ん。",
                            "……ん。",
                            "……ん。",
                            "……ん。"
                        })
                        : pickReaction(new String[]{
                            "……ん。",
                            "……ん。",
                            "……ん。",
                            "……触られて……ほしい……かも……言えない……。"
                        }));
            } else if (sexPrepStep == 2) {
                say(forcedInsert
                        ? pickReaction(new String[]{
                            "……ん。",
                            "……ん。",
                            "……ん。",
                            "……ん。"
                        })
                        : pickReaction(new String[]{
                            "……ん。",
                            "……ん。",
                            "……ほしい……ゆっくり、なら……。",
                            "……んっ……見てて……拒むほどじゃない……でも……。"
                        }));
            } else if (sexPrepStep >= 3) {
                raiseUndress(3);
                pistonStartedAt = SystemClock.uptimeMillis();
                pistonPhaseAt = pistonStartedAt;
                say(forcedInsert
                        ? pickReaction(new String[]{
                            "……ん。",
                            "……ん。",
                            "……ん。"
                        })
                        : pickReaction(new String[]{
                            "……ん。" + positionName() + "……ん。",
                            "……ん。",
                            "……ん。"
                        }));
                postDelayed(() -> {
                    if (stage == 2 && climaxMode == 1 && !leavingClose && sexPrepStep >= 3)
                        say(forcedInsert ? forcedInsertLine() : lovingInsertLine());
                }, 1200);
                if (roundIndex > 0) {
                    postDelayed(() -> {
                        if (stage == 2 && climaxMode == 1 && !leavingClose)
                            say(roundIndex >= 2
                                    ? "……ん。"
                                    : "……ん。");
                    }, 2400);
                }
            }
            if (before != sexPrepStep) reactionSalt++;
            invalidate();
        }

        private String pickReaction(String[] lines) {
            if (lines == null || lines.length == 0) return "……んっ……。";
            int idx = Math.floorMod(reactionSalt * 3 + moanStep + cryStep + extensions + lastFinishMode + (int)(SystemClock.uptimeMillis() / 1700), lines.length);
            reactionSalt++;
            return lines[idx];
        }

        /** 激しい最中でも甘いトーンへ戻すセーフティ（脱衣状態は戻さない／無理やり導線は消さない） */
        private void softResetToSweet() {
            forcedInsert = false;
            lovingInsert = true;
            pendingForcedAssault = false;
            roughLevel = 0;
            if (variant == 10 || variant == 7 || variant == 6) variant = 11;
            // 優しく戻しても直後は余波が残るが、泣き固定せず回復へ進める
            traumatized = true;
            if (traumaPhase <= 0 || traumaPhase > 2) traumaPhase = 1;
            // undressLevel / sexPrepStep は維持：服を着直さない
            aftercare = Math.max(aftercare, 1);
            beginTraumaHeal(7000L);
            voicePattern = 1;
            voiceStreak = 0;
            pistonSpeed = Math.min(pistonSpeed, 0.9f);
            refuse = Math.min(100, refuse + 20);
            // 系統フィルタは触らない（甘い系統固定で抗わせる導線が消えるのを防ぐ）
            say("……ん。");
            playSe(seBreath, 0.45f);
            invalidate();
        }

        private int menuVariant() {
            return styleOrder[Math.max(0, Math.min(styleOrder.length - 1, selection))];
        }

        private int menuIndexOf(int variantId) {
            for (int i = 0; i < styleOrder.length; i++) if (styleOrder[i] == variantId) return i;
            return 0;
        }

        private int unlockLevelFor(int variantId) {
            switch (variantId) {
                case 5: return 2; // 深い
                case 8: return 2; // 焦らす
                case 11: return 2; // いちゃいちゃキス
                case 6: return 2; // 奪う
                case 7: return 3; // 強引＝抗わせる前段
                case 9: return 3; // 息合わせ
                case 10: return 0; // いきなり犯すは常時
                default: return 0;
            }
        }

        private int unlockLevel() {
            return unlockLevelFor(menuVariant());
        }

        private boolean isLocked() {
            int v = menuVariant();
            if (v == 9) return progressLevel() < 5 && !ecstasy; // 息合わせ：ピーク5相当で解放（起動時はクールダウン）
            if (v == 10) return false;
            return progressLevel() < unlockLevelFor(v);
        }

        private String styleLabel() {
            int v = menuVariant();
            if (isLocked()) return styles[v] + " 未解放(ドキドキ" + unlockLevelFor(v) + ")";
            return styles[v];
        }

        private String[] positionMenu() {
            if (pendingForcedAssault || forcedInsert || variant == 10)
                return new String[]{"……ん。", "……ん。", "……ん。", "……ん。", "……ん。"};
            return new String[]{"……ん。", "……ん。", "……ん。", "……ん。", "……ん。"};
        }

        /** 犯し挿入コマンド（甘い「なかに入れて」と分離） */
        private boolean isForcedInsertChoice(String choice) {
            return "……ん。".equals(choice) || "……ん。".equals(choice)
                    || "……ん。".equals(choice) || "……ん。".equals(choice)
                    || "……ん。".equals(choice) || "……ん。".equals(choice)
                    || "……ん。".equals(choice);
        }

        /** 体位選択へ進んでから beginForcedInsert */
        private void enterForcedPositionPick(String line) {
            forcedInsert = false;
            lovingInsert = false;
            pendingForcedAssault = false;
            climaxMode = 4;
            leavingClose = true;
            stage = 3;
            say(kissEndLine());
            invalidate();
        }

        private String[] finishMenu() {
            if (forcedInsert || variant == 10) return new String[]{"……ん。", "……ん。", "……ん。"};
            return new String[]{"……ん。", "……ん。", "キスで終わる"};
        }

        private String[] afterglowMenu() {
            return new String[]{"エンディング", "メニューへ"};
        }

        private String stageHint() {
            if (showTutorial) return "つるで送る / 決定で進む";
            if (stage == 0) return "つる:種類  決定:選ぶ";
            if (stage == 1) return "決定:はじめる / また今度";
            if (stage == 6 && midPosPick) return "……ん。";
            if (stage == 6 && pendingForcedAssault) return "……ん。";
            if (stage == 2 && (lovingInsert || forcedInsert) && climaxMode == 1 && !leavingClose) {
                if (sexPrepStep < 3) return "……ん。" + undressLevel + "/3  " + prepAdvanceLabel();
                return "上下=強弱(" + intensityName() + ") つる=変化 こらえ" + endure
                        + (forcedInsert || variant == 10 ? " 拒否" + refuse + " 乱暴" + roughLevel : "");
            }
            if (stage == 2 && canMidFinish()) return "決定:途中でいってしまう";
            if (stage == 4) return "上下or強く/弱く=" + intensityName()
                    + " つる=続ける(寄り直し)/離れる ※強弱はキス再開しない";
            if (stage == 5) return "つる:選ぶ  決定:実行";
            if (stage == 6) return "……ん。";
            if (stage == 7) return "果て方を選んで決定";
            if (stage == 3) return "決定:余韻へ";
            if (stage == 8) return "決定:メニューへ";
            return "";
        }

        private boolean isLovingInsert() {
            return lovingInsert || (climaxMode == 1 && !forcedInsert && variant != 10);
        }

        /** やさしい挿入の終わり。前回の泣きや重ね顔をここに引きずらない */
        private boolean gentleFinish() {
            return lovingInsert && !forcedInsert && variant != 10
                    && (climaxMode == 1 || climaxMode == 2 || climaxMode == 3);
        }

        private boolean isPistonActive() {
            // キス中（いちゃいちゃ含む）はピストン扱いにしない。挿入後のみ
            return climaxMode == 1 && sexPrepStep >= 3;
        }

        private void nudgePistonSpeed(float delta) {
            float before = pistonSpeed;
            pistonSpeed = Math.max(0.55f, Math.min(1.85f, pistonSpeed + delta));
            if (Math.abs(pistonSpeed - before) > 0.001f) onIntensityChanged(before, pistonSpeed);
            invalidate();
        }

        /**
         * キスホールド中の強弱。stage を 2 に戻さない（＝キス再開しない）。
         * 唇パラパラ速度・寄りの脈動・台詞で変化を出す。
         */
        private void applyKissIntensity(boolean stronger) {
            float before = pistonSpeed;
            nudgePistonSpeed(stronger ? 0.32f : -0.32f);
            // 帯が変わらなくても必ず反応を出す（見た目ゼロ問題の防止）
            if (intensityBand() == (before <= 0.85f ? 0 : before >= 1.35f ? 2 : 1)) {
                sayPri(stronger
                        ? pickReaction(new String[]{
                            "……んっ……強く……された……っ。",
                            "……はぁっ……勢い、増した……っ。",
                            "……ん……押しが、強い……っ。"
                        })
                        : pickReaction(new String[]{
                            "……ん……少し、ゆるめ……られた……。",
                            "……すぅ……優しく……なった……。",
                            "……んっ……弱い……のに、近い……。"
                        }), PRI_MOAN);
            }
            playSe(stronger ? seHeart : seBreath, stronger ? 0.45f : 0.35f);
            // ホールド位置は維持。started を触らない＝寄りアニメの巻き戻し禁止
            stage = 4;
            leavingClose = false;
            invalidate();
        }

        /** 0弱 1中 2強 — 画面上下／コマンドの強弱 */
        private int intensityBand() {
            if (pistonSpeed <= 0.85f) return 0;
            if (pistonSpeed >= 1.35f) return 2;
            return 1;
        }

        private String intensityName() {
            int b = intensityBand();
            return b == 0 ? "弱" : b == 2 ? "強" : "中";
        }

        private void onIntensityChanged(float before, float now) {
            int was = before <= 0.85f ? 0 : before >= 1.35f ? 2 : 1;
            int nowBand = intensityBand();
            if (was == nowBand) return;
            if (speechBusyLeft() > 0) return;
            if (nowBand == 2) {
                sayPri(pickReaction(forcedInsert || variant == 10
                        ? new String[]{"……やっ……急に、強く……んぁあっ……！", "……深すぎ……乱暴……っ！", "……ん。"}
                        : new String[]{"……んぁっ……強く……なった……っ！", "……はぁっ……速い……熱い……っ！", "……んっ……もっと、激しく……？"} ), PRI_MOAN);
            } else if (nowBand == 0) {
                sayPri(pickReaction(forcedInsert || variant == 10
                        ? new String[]{"……ん。", "……弱い……のに、まだ、中……っ。", "……ん……ゆっくり、でも……止まない……。"}
                        : new String[]{"……ん……ゆっくり……優しい……。", "……ふふ……弱めて……まだ、くっついて……。", "……すぅ……はぁ……弱いの、いい……。"} ), PRI_MOAN);
            } else {
                sayPri(pickReaction(new String[]{"……ん……ちょうど、いい……。", "……はぁ……この強さ……っ。", "……んっ……中くらい……感じてる……。"}), PRI_MOAN);
            }
        }

        /** 0..10: ドキドキ・エクスタシー・キス種・延長・絶頂・操作強弱を合成 */
        private int heat() {
            int h = flutter * 2;
            if (ecstasy) h += 3;
            if (variant == 10) h += 4;
            else if (variant == 7) h += 3;
            else if (variant == 11) h += 2;
            else if (variant >= 6) h += 3;
            else if (variant >= 5) h += 2;
            else if (variant == 1) h += 1;
            h += Math.min(3, extensions);
            if (climaxMode != 0) h += 3 + climaxMode + (forcedInsert ? 2 : 0);
            if (lovingInsert) h += 1;
            // 強弱操作を熱さに反映
            if (holdUntilCommand() || isPistonActive()) {
                if (intensityBand() == 2) h += 3;
                else if (intensityBand() == 0) h -= 1;
                else h += 1;
            }
            return Math.max(0, Math.min(10, h));
        }

        private boolean roughKiss() {
            return false;
        }

        private boolean isDeepVariant() {
            return variant == 5 || variant == 8 || variant == 9;
        }

        private boolean deepCloseMenu() {
            return isDeepVariant() || ecstasy;
        }

        private boolean canMidFinish() {
            // 決定タップ／キス中の勝手イキは廃止。果てるはコマンドメニューからだけ
            return false;
        }

        /** 長いキス／深い系／セックスはコマンドがあるまで勝手に終わらない */
        private boolean holdUntilCommand() {
            if (leavingClose) return false;
            if ((lovingInsert || forcedInsert) && climaxMode == 1) return true;
            if (climaxMode == 0 && (variant == 2 || isDeepVariant())) return true;
            return false;
        }

        private void enterHoldChoice() {
            if (stage == 4) return;
            stage = 4;
            if (variant == 10) selection = extensions >= 1 ? 1 : 0;
            else if (variant == 11 || variant == 7) selection = extensions >= 1 ? 1 : 0;
            else selection = deepCloseMenu() ? 0 : 1;
            closeChoiceAt = SystemClock.uptimeMillis();
            closeDeadline = Long.MAX_VALUE / 4; // タイムアウトなし
            Log.i(TAG, "Hold choice shown (no timeout)");
            long choice = closeChoiceAt;
            postDelayed(() -> {
                if (stage == 4 && closeChoiceAt == choice) say(closePrompt());
            }, 230);
            // 反応を回し続ける
            if (shouldAudioLoop()) startAudioLoops();
            invalidate();
        }

        /** 続ける回数に応じてラベルを変える */
        private String continueLabel() {
            if (extensions <= 0) return "もう少し";
            if (extensions == 1) return "続ける";
            if (extensions == 2) return "もっと";
            if (extensions == 3) return "深く";
            return "やめないで";
        }

        private String insertLabel() {
            return "……ん。";
        }

        private String[] closeMenu() {
            String cont = continueLabel();
            if (stage == 4 && climaxMode == 0 && (variant == 2 || isDeepVariant()))
                return new String[]{cont, "強くする", "弱くする", "離れる"};
            return new String[]{cont, "離れる"};
        }

        private boolean isContinueChoice(String choice) {
            return "もう少し".equals(choice) || "続ける".equals(choice) || "もっと".equals(choice)
                    || "深く".equals(choice) || "やめないで".equals(choice);
        }

        private boolean isInsertChoice(String choice) {
            return isForcedInsertChoice(choice)
                    || "……ん。".equals(choice) || "……ん。".equals(choice)
                    || "……ん。".equals(choice) || "……ん。".equals(choice)
                    || "……ん。".equals(choice);
        }

        private String continueLine() {
            int n = extensions; // 呼ぶ直前に ++ 済み
            if (variant == 10) {
                String[][] lines = {
                    {"……ん。", "……ん。", "……ん。"},
                    {"……ん。", "……ん。", "……聞こえてる……？　いや、だって……んっ。"},
                    {"……ん。", "……力、入らない……なのに、声だけ……んぁっ。", "……こんな顔、見せたくない……っ。"},
                    {"……ん。", "……ん。", "……もう少し、だけ……いや、だめ……なのに……っ。"},
                    {"……やめて…でも……止まらないで……矛盾、してる……っ。", "……あきらめる、まえ……まだ……んぁっ。", "……ん。"}
                };
                String[] pool = lines[Math.min(n, lines.length) - 1];
                return pool[(n + moanStep) % pool.length];
            }
            if (variant == 11) {
                String[][] lines = {
                    {"……近く……寄られて……目、見られてる……。", "……ん……されてる……このまま……。", "……唇、離されない……。"},
                    {"……ん……キス、されて……息、あたたかい……。", "……ふふ……くっついて……動かない……。", "……もっと、寄られてる……。"},
                    {"……ん……まだ離さないの……いちゃいちゃ……。", "……はぁ……側に……されてる……。", "……キスのまま……とろけてる……。"},
                    {"……ん。", "……目、逸らさないで……見られてる……。", "……ん。"},
                    {"……離さないの……このまま……。", "……んっ……癖になりそう……されて……。", "……ずっと、くっついたまま……。"}
                };
                String[] pool = lines[Math.min(n, lines.length) - 1];
                return pool[(n + breathStep) % pool.length];
            }
            if (variant == 7) {
                String[][] lines = {
                    {"……ん。", "……えっ……ま、待っ……んっ。", "……ん。"},
                    {"……ん。", "……だめ……なのに、声、出る……。", "……ん。"},
                    {"……もっと……怖い目……しないで……なのに、熱い……。", "……ん。", "……ん。"},
                    {"……深く……されそう……で、怖い……のに……。", "……ん。", "……んぁ……もう、逃げられない、顔……してる……。"},
                    {"……やめないで……って、言わされてる……気がする……。", "……ん。", "……ん。"}
                };
                String[] pool = lines[Math.min(n, lines.length) - 1];
                return pool[n % pool.length];
            }
            if (variant == 9) {
                String[][] lines = {
                    {"……ん……もっと、ゆっくり……。", "……息、合わせて……ん……。", "……離れたくない……。"},
                    {"……はぁ……溶ける……もっと……。", "……呼吸、深く……感じる……。", "……んぅ……まだ、足りない……。"},
                    {"……ずっと、このまま……。", "……キスのまま……ゆっくり……。", "……目、閉じないで……息、聞いて……。"},
                    {"……深く……溶かして……。", "……もう、頭がぼうっ……んっ……。", "……やめないで……この息のまま……。"},
                    {"……キスだけで……ぼうっ……。", "……マスターの吐息、好き……もっと……。", "……このまま、唇、離さないで……。"}
                };
                String[] pool = lines[Math.min(n, lines.length) - 1];
                return pool[n % pool.length];
            }
            if (variant == 6) {
                String[] lines = {
                    "うん……もっと、強く。",
                    "……はぁ、まだ足りない。",
                    "……ふふ、もう止まれないね。",
                    "……奪った側なのに……欲しくて……。",
                    "……やめないで……もっと、奪って……。"
                };
                return lines[Math.min(n, lines.length) - 1];
            }
            if (variant == 5) {
                String[] lines = {
                    "うん……もっと、近く。",
                    "……ふふ。欲張りですね、マスター。",
                    "……深く……まだ、足りない……。",
                    "……キスのまま……この深さ……。",
                    "……やめないで……このキス……好き……。"
                };
                return lines[Math.min(n, lines.length) - 1];
            }
            if (variant == 8) {
                String[] lines = {
                    "……うん、やっと。もっと、近く。",
                    "……ふふ、焦らした分、取り返して。",
                    "……もう、我慢、しないで……。",
                    "……ちゅっ……焦らしのあと……甘く……。",
                    "……やめないで……このまま、キス……。"
                };
                return lines[Math.min(n, lines.length) - 1];
            }
            if (ecstasy) {
                String[] lines = {
                    "……あ……もう、止まりたくない……。",
                    "……もっと……このまま……。",
                    "……好き……ずっと、このまま……。",
                    "……やめないで……溶けたまま……。",
                    "……ん……キスが、続いてる……。"
                };
                return lines[Math.min(n, lines.length) - 1];
            }
            String[] soft = {
                flutter >= 2 ? "……ふふ……寄ってこられて……うれしい……。" : "……ん……もう少し……されてる……。",
                "……まだ、離さないの……。……うん……。",
                "……もっと……寄られてる……。",
                "……深く……くる気……でしょ……。",
                "……離さないで……このまま……されて……。"
            };
            return soft[Math.min(n, soft.length) - 1];
        }

        private boolean isForcedInsert() {
            return forcedInsert || (climaxMode == 1 && variant == 10);
        }

        /**
         * 抗わせる感情アーク。
         * 0 驚き（最初だけ）→ 1 抵抗 → 2 抵抗しきれず犯される → 3 苦しむ → 4 あきらめる
         */
        private int resistArcPhase(long elapsed) {
            float approach = approachOf(variant);
            float hold = holdOf(variant);
            if (variant != 10 && !isForcedInsert()) return -1;
            if (isForcedInsert()) {
                float into = elapsed - approach - hold;
                if (into < 450) return 2;
                if (into < 1500) return 3;
                return 4;
            }
            if (climaxMode == 2) {
                float into = elapsed - approach - hold;
                return into < 700 ? 3 : 4;
            }
            if (stage == 2 && !leavingClose && extensions == 0 && elapsed < 900) return 0;
            if (extensions == 0) {
                float shift = ease((elapsed - approach) / Math.max(1f, hold));
                if (elapsed < approach || shift < .4f) return 1;
                return 2;
            }
            if (extensions == 1) return 2;
            if (extensions == 2) return 3;
            return 4;
        }

        private Bitmap arcPose(int phase, boolean frameB) {
            // コマ往復はフラッシュになるので、アーク段階ごとに1枚固定
            switch (phase) {
                case 0: // 驚き
                    return startledClose != null ? startledClose : resistClose;
                case 1: // 抵抗
                    return frameB && resistCloseB != null ? resistCloseB : resistClose;
                case 2: // 押し負け
                    return takenClose != null ? takenClose : (resistCloseB != null ? resistCloseB : resistClose);
                case 3: // 苦しむ
                    return tearfulClose != null ? tearfulClose : midClose;
                case 4: // あきらめる＝泣き崩れ
                    return sobClose != null ? sobClose : tearfulClose;
                default:
                    return resistClose;
            }
        }

        private boolean keepSobbing() {
            // キスだけの余韻では前回トラウマを事後泣きにしない
            if (!sexThisRound && (stage == 3 || stage == 5)) return false;
            // やさしく終わった回は泣き顔・泣き声にしない
            if (gentleFinish()) return false;
            // 犯し最中は泣き扱い
            if (forcedInsert && climaxMode == 1 && (stage == 2 || stage == 7)) return true;
            if (variant == 10 && climaxMode != 0 && climaxMode != 4) return true;
            // メニュー余波：泣きフェーズのみ。怯え／回復では泣きループにしない
            if (traumatized && traumaPhase <= 1) {
                return stage == 3 || stage == 5 || (forcedInsert && climaxMode != 0 && climaxMode != 4);
            }
            return false;
        }

        private void markTraumatized() {
            long now = SystemClock.uptimeMillis();
            traumatized = true;
            traumaPhase = 1;
            traumaMarkedAt = now;
            traumaHealPending = false;
            traumaHealAt = 0;
            scheduleTraumaPhase(now);
            voicePattern = 1;
            saveProgress();
        }

        /** 犯され後の顔：受容・溶けには絶対行かない（固定1枚） */
        private Bitmap sobCycle() {
            return sobClose;
        }

        private Bitmap aftercareFace() {
            // aftercareClose は口元が笑顔寄りなので、泣き継続中は使わない
            if (traumaPhase >= 2) {
                if (startledClose != null) return startledClose;
                if (resistClose != null) return resistClose;
                return tearfulClose != null ? tearfulClose : sobClose;
            }
            if (aftercare == 1 || aftercare == 2)
                return sobCloseB != null ? sobCloseB : sobClose;
            return sobClose;
        }

        /** 待機／余韻の余波顔。泣き→怯え→警戒。笑顔idleは出さない */
        private Bitmap traumatizedIdleFace() {
            if (traumaPhase >= 3) {
                if (tearfulClose != null) return tearfulClose;
                if (resistClose != null) return resistClose;
                return idle1;
            }
            if (traumaPhase == 2) {
                // 怯え：泣き顔禁止
                if (startledClose != null) return startledClose;
                if (resistCloseB != null) return resistCloseB;
                if (resistClose != null) return resistClose;
                return tearfulClose != null ? tearfulClose : idle1;
            }
            if (idleCry != null) return idleCry;
            if (sobClose != null) return sobClose;
            if (sobCloseB != null) return sobCloseB;
            return idle1;
        }

        /** 待機動作パターン切替（呼吸／中域／端ため／ゆっくり） */
        private void tickIdleWaitPattern(long now, boolean cryBurst) {
            if (now < idleWaitPatternUntil) return;
            if (cryBurst) {
                idleWaitPattern = 0;
                idleWaitPatternUntil = now + 2200;
                return;
            }
            // 同じ動作が続かないよう組み合わせる
            int next = (idleWaitPattern + 1 + ((int)(now / 1300) & 1)) % 4;
            if (next == idleWaitPattern) next = (next + 1) % 4;
            idleWaitPattern = next;
            idleWaitPatternUntil = now + (idleWaitPattern == 2 ? 3200
                    : idleWaitPattern == 3 ? 4200
                    : idleWaitPattern == 1 ? 2600 : 3000);
            if (idleWaitPattern == 1) {
                idleWaitSlot = Math.max(2, Math.min(POV_LEN - 3, idleWaitSlot));
                idleWaitDir = idleWaitDir == 0 ? 1 : idleWaitDir;
            }
        }

        private void advanceIdleWaitSlot(int lo, int hi) {
            if (hi <= lo) {
                idleWaitSlot = lo;
                return;
            }
            idleWaitSlot += idleWaitDir >= 0 ? 1 : -1;
            if (idleWaitSlot > hi) {
                idleWaitSlot = hi;
                idleWaitDir = -1;
            } else if (idleWaitSlot < lo) {
                idleWaitSlot = lo;
                idleWaitDir = 1;
            }
        }

        /** 待機パラパラ。呼吸コマ＋たまに泣き＋複数動作の組み合わせ（上下スライド禁止） */
        private Bitmap idleWaitFrame() {
            long now = SystemClock.uptimeMillis();
            tickTraumaPhases(now);
            boolean recovering = traumaRecovering();
            boolean sobPhase = traumatized && traumaPhase <= 1;
            boolean fearPhase = traumatized && traumaPhase == 2;
            // 泣きフェーズのみ泣きバースト。怯え以降は怯えた静止寄り／稀に身構え
            boolean cryBurst = sobPhase && now < idleCryBurstUntil;
            if (!cryBurst && stage == 0 && now - idleWaitAt > 80) {
                long cycle = now / 9000L;
                if (sobPhase) {
                    int period = recovering ? 5 : 3;
                    if ((cycle + flutter) % period == 0 && (now % 9000L) > 6000L) {
                        idleCryBurstUntil = now + (recovering ? 1400 : 2200);
                        cryBurst = true;
                        idleWaitSlot = 0;
                        idleWaitDir = 1;
                    }
                } else if (fearPhase && (cycle % 4) == 0 && (now % 9000L) > 7000L) {
                    // 怯えの身構えフラッシュ（泣きコマは使わない）
                    idleCryBurstUntil = now + 900;
                } else if (!traumatized && (cycle + flutter) % 5 == 0 && (now % 9000L) > 6500L) {
                    idleCryBurstUntil = now + 1600;
                    cryBurst = true;
                    idleWaitSlot = 0;
                    idleWaitDir = 1;
                }
            }
            boolean fearFlash = fearPhase && now < idleCryBurstUntil;
            tickIdleWaitPattern(now, cryBurst);
            if (fearFlash) {
                return traumatizedIdleFace();
            }
            Bitmap[] seq = cryBurst && seqReady(povWaitCry) ? povWaitCry
                    : seqReady(povWait) ? povWait : null;
            if (seq == null) {
                if (cryBurst || traumatized) return traumatizedIdleFace();
                if (ecstasy || flutter >= 4) return idle3;
                if (flutter >= 2) return idle2;
                if (flutter >= 1) return idle1;
                return idle0;
            }
            // ゆっくり見せる（速切替だとただの点滅になる）
            long hold = cryBurst ? 280L : (ecstasy ? 360L : flutter >= 2 ? 440L : 520L);
            if (idleWaitPattern == 2 && (idleWaitSlot <= 1 || idleWaitSlot >= POV_LEN - 2)) {
                hold = (long)(hold * 1.85f);
            } else if (idleWaitPattern == 3) {
                hold = (long)(hold * 1.4f);
            } else if (idleWaitPattern == 1) {
                hold = (long)(hold * 1.15f);
            }
            if (now - idleWaitAt >= hold) {
                idleWaitAt = now;
                int lo = 0, hi = POV_LEN - 1;
                if (idleWaitPattern == 1) {
                    lo = 2;
                    hi = Math.min(6, POV_LEN - 1);
                } else if (cryBurst) {
                    // 泣きは序盤〜中盤を往復（最後で止まって見えないように）
                    hi = Math.min(6, POV_LEN - 1);
                }
                if (idleWaitDir == 0) idleWaitDir = 1;
                advanceIdleWaitSlot(lo, hi);
                if (seq[Math.max(0, Math.min(POV_LEN - 1, idleWaitSlot))] == null) {
                    idleWaitSlot = lo;
                    idleWaitDir = 1;
                }
            }
            Bitmap b = seq[Math.max(0, Math.min(POV_LEN - 1, idleWaitSlot))];
            return b != null ? b : (cryBurst ? traumatizedIdleFace() : idle0);
        }

        /** 余韻アフターケアの選択別パラパラ */
        private Bitmap aftercareWaitFrame() {
            Bitmap[] seq = aftercare == 1 && seqReady(povCareNade) ? povCareNade
                    : aftercare == 2 && seqReady(povCareKiss) ? povCareKiss
                    : aftercare == 3 && seqReady(povCareIgnore) ? povCareIgnore
                    : null;
            if (seq == null) {
                return keepSobbing() ? aftercareFace() : (flutter >= 2 ? idle2 : idle1);
            }
            long now = SystemClock.uptimeMillis();
            tickIdleWaitPattern(now, keepSobbing());
            long hold = aftercare == 3 ? 480L : aftercare == 2 ? 400L : 360L;
            if (idleWaitPattern == 2 && (idleWaitSlot <= 1 || idleWaitSlot >= POV_LEN - 2)) {
                hold = (long)(hold * 1.6f);
            } else if (idleWaitPattern == 3) {
                hold = (long)(hold * 1.3f);
            }
            if (now - idleWaitAt >= hold) {
                idleWaitAt = now;
                int lo = idleWaitPattern == 1 ? 2 : 0;
                int hi = idleWaitPattern == 1 ? Math.min(6, POV_LEN - 1) : POV_LEN - 1;
                if (idleWaitDir == 0) idleWaitDir = 1;
                advanceIdleWaitSlot(lo, hi);
            }
            Bitmap b = seq[Math.max(0, Math.min(POV_LEN - 1, idleWaitSlot))];
            return b != null ? b : aftercareFace();
        }

        private boolean audioStageOk() {
            if (stage == 2 || stage == 4 || stage == 7) return true;
            // 犯されたあと反応・余韻でも泣き声を続ける
            return keepSobbing() && (stage == 3 || stage == 5);
        }

        private long speechBusyLeft() {
            long left = speechUntil - SystemClock.uptimeMillis();
            return left > 0 ? left : 0;
        }

        private long moanGapMs() {
            int h = heat();
            long gap = 3600 - h * 140L;
            if (variant == 10) gap -= 350;
            if (variant == 9) gap += 240;
            if (voicePattern == 0) gap += 320; // こらえてる間は間が空く
            if (voicePattern == 3) gap -= 160; // わめきは短い
            if (isForcedInsert() || keepSobbing()) gap = Math.min(gap, 1600);
            else if (climaxMode != 0) gap = Math.min(gap, 1800);
            if (stage == 3 || stage == 5) gap = Math.max(gap, 1500);
            // 強弱に同期：強いほど反応テンポが上がる
            if ((isPistonActive() && sexPrepStep >= 3) || (stage == 4 && climaxMode == 0)) {
                float spd = Math.max(0.55f, Math.min(1.85f, pistonSpeed));
                gap = Math.round(gap / (0.72f + 0.35f * spd));
            }
            return Math.max(1400, gap);
        }

        private long breathGapMs() {
            int h = heat();
            long gap = 3200 - h * 120L;
            if (variant == 10) gap -= 280;
            if (isForcedInsert() || keepSobbing()) gap = Math.min(gap, 1400);
            else if (climaxMode != 0) gap = Math.min(gap, 1500);
            if (stage == 3 || stage == 5) gap = Math.max(gap, 1300);
            if ((isPistonActive() && sexPrepStep >= 3) || (stage == 4 && climaxMode == 0)) {
                float spd = Math.max(0.55f, Math.min(1.85f, pistonSpeed));
                gap = Math.round(gap / (0.75f + 0.3f * spd));
            }
            return Math.max(1200, gap);
        }

        private long cryGapMs() {
            long gap;
            if (keepSobbing() && (stage == 3 || stage == 5)) gap = 1400 + (cryStep % 3) * 120L;
            else if (isForcedInsert()) gap = 1500 + (voicePattern == 3 ? -120 : voicePattern == 0 ? 200 : 0);
            else if (variant == 10) gap = Math.max(1400, 1800 - extensions * 80L);
            else if (climaxMode != 0) gap = 1600;
            else if (heat() >= 7) gap = 1800;
            else gap = 2200;
            if (isPistonActive() && sexPrepStep >= 3 && pistonSpeed >= 1.3f) gap = Math.max(1200, gap - 180);
            return gap;
        }

        private void checkEndureVoice(int before, int after) {
            if (after >= before) return;
            if (before > 40 && after <= 40 && endureWarnLevel < 1) {
                endureWarnLevel = 1;
                // 空きを待ってから警告（再生中の喘ぎをぶつ切りにしない）
                long delay = speechBusyLeft() + 40;
                postDelayed(() -> {
                    if (endureWarnLevel != 1 || speechBusyLeft() > 0) return;
                    sayPri(pickReaction(forcedInsert || variant == 10
                            ? new String[]{"……ん。", "……ん。", "……んぁっ……限界、近い……うぅっ……！"}
                            : new String[]{"……んっ……こらえ……やばい……っ！", "……ん。", "……ん。"}), PRI_LINE);
                }, delay);
            } else if (before > 15 && after <= 15 && endureWarnLevel < 2) {
                endureWarnLevel = 2;
                long delay = speechBusyLeft() + 40;
                postDelayed(() -> {
                    if (endureWarnLevel != 2) return;
                    sayPri(pickReaction(forcedInsert || variant == 10
                            ? new String[]{"……ん。", "……ん。", "……ん。"}
                            : new String[]{"……ん。", "……ん。", "……ん。"}), PRI_LINE);
                    playSe(seHeart, 0.55f);
                }, delay);
            }
        }

        private boolean shouldCryLoop() {
            // 脱衣前は泣きわめきループにしない（怖さは moan/breath の prep 側）
            if (climaxMode == 1 && sexPrepStep < 3) return forcedInsert || variant == 10;
            return keepSobbing() || variant == 10 || isForcedInsert() || climaxMode != 0 || heat() >= 6 || roughKiss();
        }

        /** 繰り返すとパターンを変える：こらえ→すすり→喘ぎ→わめき→泣き崩れ */
        private void advanceVoicePattern() {
            int next;
            if (keepSobbing() || isForcedInsert()) {
                // 犯され系：わめき・すすり・こらえ崩れを多めに回す
                int[] seq = {3, 1, 0, 3, 4, 2, 1, 3, 4, 0, 1, 3};
                next = seq[(moanStep + cryStep) / 2 % seq.length];
            } else if (isLovingInsert() || variant == 11) {
                int[] seq = {0, 2, 2, 1, 0, 2, 4, 2};
                next = seq[(moanStep + cryStep) / 3 % seq.length];
            } else if (roughKiss() || heat() >= 6) {
                int[] seq = {0, 2, 3, 2, 1, 0, 2, 3};
                next = seq[(moanStep + cryStep) / 3 % seq.length];
            } else {
                int[] seq = {0, 2, 0, 1, 2};
                next = seq[(moanStep + cryStep) / 4 % seq.length];
            }
            if (next == voicePattern) {
                voiceStreak++;
                if (voiceStreak >= 3) {
                    // 同じのが続くとこらえが壊れたり、わめきがすすりに落ちる
                    if (voicePattern == 0) next = keepSobbing() ? 3 : 2;
                    else if (voicePattern == 3) next = 1;
                    else if (voicePattern == 2) next = keepSobbing() ? 4 : 0;
                    else next = (voicePattern + 1) % 5;
                    voiceStreak = 0;
                }
            } else {
                voiceStreak = 0;
            }
            voicePattern = next;
        }

        private String pickLine(String[] lines, int step) {
            if (lines == null || lines.length == 0) return "……んっ……。";
            // 単純ループを避け、step で飛ばし読み
            int idx = (step * 3 + voicePattern + extensions) % lines.length;
            return lines[idx];
        }

        private final Runnable moanTick = new Runnable() {
            public void run() {
                if (!audioStageOk()) return;
                if (kissAudioShouldStop()) return;
                long busy = speechBusyLeft();
                if (busy > 0) {
                    postDelayed(this, busy + 80);
                    return;
                }
                advanceVoicePattern();
                String[] lines = moanLines();
                sayPri(pickLine(lines, moanStep), PRI_MOAN);
                moanStep++;
                boolean keep = moanStep < lines.length + 4 + heat() / 2
                        || climaxMode != 0 || variant == 10 || variant == 2 || isDeepVariant()
                        || keepSobbing() || isLovingInsert() || holdUntilCommand() || stage == 4;
                if (keep) postDelayed(this, moanGapMs());
            }
        };

        private final Runnable breathTick = new Runnable() {
            public void run() {
                if (!audioStageOk()) return;
                if (kissAudioShouldStop()) return;
                long busy = speechBusyLeft();
                if (busy > 0) {
                    if (stage == 2 || stage == 4 || stage == 7 || keepSobbing())
                        postDelayed(this, busy + 120);
                    return;
                }
                // 息は台詞の隙間だけ。他チャンネルが忙しいときは間を空ける
                if (climaxMode != 0 || variant == 10 || keepSobbing()
                        || (moanStep > 0 && breathStep <= moanStep + 1)) {
                    String[] breaths = breathLines();
                    sayPri(pickLine(breaths, breathStep), PRI_BREATH);
                    breathStep++;
                }
                if (stage == 2 || stage == 4 || stage == 7 || keepSobbing())
                    postDelayed(this, breathGapMs());
            }
        };

        private final Runnable cryTick = new Runnable() {
            public void run() {
                if (!audioStageOk()) return;
                if (kissAudioShouldStop()) return;
                if (!shouldCryLoop()) return;
                long busy = speechBusyLeft();
                if (busy > 0) {
                    postDelayed(this, busy + 100);
                    return;
                }
                advanceVoicePattern();
                String[] cries = cryLines();
                sayPri(pickLine(cries, cryStep), PRI_CRY);
                cryStep++;
                postDelayed(this, cryGapMs());
            }
        };

        private String[] pickHoldKissPool(int h) {
            int beat = (moanStep + breathStep + extensions + intensityBand() + (int)(SystemClock.uptimeMillis() / 2600)) % 4;
            int band = intensityBand();
            if (variant == 10 || roughKiss()) {
                if (band >= 2) return new String[]{"……んぁあっ……強く……っ！", "……ん。", "……やっ……乱暴なキス……なのに……っ！", "……はっ……はっ……離して……でも……！"};
                if (band == 0) return new String[]{"……ん……弱く、されても……続く……。", "……ん。", "……はぁ……唇、残ってる……っ。"};
                if (beat == 0) return new String[]{"……んっ……離さないで……。", "……やっ……まだ、続くの……っ。", "……はぁっ……唇、熱い……っ！"};
                if (beat == 1) return new String[]{"……ん。", "……だめ……息、できない……っ！", "……んぁっ……もっと、押さないで……なのに……！"};
                return new String[]{"……うぅっ……長い……っ！", "……ん。", "……んっ……強さ、変えないで……っ。"};
            }
            if (band >= 2) {
                return new String[]{"……んぁっ……強く、なって……っ！", "……はぁっ……激しい……キス……っ！", "……だめ……熱い……頭、とろける……！", "……んむっ……もっと、強くても……いい……っ！"};
            }
            if (band == 0) {
                return new String[]{"……ん……ゆっくり……甘い……。", "……ふふ……弱くて、気持ちいい……。", "……すぅ……はぁ……優しく、続いて……。", "……ちゅっ……ん……弱いまま……いい……。"};
            }
            if (variant == 2 || h <= 3) {
                if (beat == 0) return new String[]{"……ん……長い……。", "……ふふ……まだ、してる……。", "……すぅ……はぁ……ん……。"};
                if (beat == 1) return new String[]{"……ちゅっ……んむ……。", "……唇、離れない……。", "……んっ……この強さ……いい……。"};
                return new String[]{"……あ……甘い……。", "……もっと……このまま……。", "……ん……上下で、強さ……変えられる……。"};
            }
            if (beat == 0) return new String[]{"……んぅ……深い……。", "……だめ……熱い……んっ……。", "……はぁっ……溶けてく……。"};
            if (beat == 1) return new String[]{"……ちゅっ……んっ……もっと……。", "……息、合わせて……ん……。", "……離れたくない……っ。"};
            return new String[]{"……んぁ……この強さ……好き……。", "……キス、長い……頭、真っ白……。", "……すぅっ……はぁっ……んむ……！"};
        }

        private String[] moanLines() {
            int h = heat();
            // 余韻・反応でも犯され系は泣き喘ぎを続ける
            if (keepSobbing() && (stage == 3 || stage == 5)) {
                return voicePoolForcedAftermath();
            }
            // 脱衣／挿入前：なかに入っている喘ぎは出さない（拒み・怖さ・欲しさ）
            if (climaxMode == 1 && sexPrepStep < 3) {
                return voicePoolSexPrep();
            }
            if (climaxMode == 1 || (isForcedInsert() && stage == 7)) {
                if (isForcedInsert() || forcedInsert) return voicePoolForcedThrust();
                if (isLovingInsert()) return voicePoolLoving();
                return new String[]{
                    "……ん。",
                    "……熱い……出てる……っ、だめ……！",
                    "……ん。",
                    "……ん。",
                    "……んっ……こらえ、なきゃ……あっ……！"
                };
            }
            if (climaxMode == 2) {
                if (variant == 10 || forcedInsert) return voicePoolForcedClimax();
                return new String[]{
                    "……あっ……まだ、なのに……いっ……！",
                    "……んぁっ……びくって……だめ……！",
                    "……途中で……声、止まらない……っ！",
                    "……はぁっ……はぁっ……まだ、震えて……！",
                    "……んっ……こらえきれない……っ！"
                };
            }
            if (variant == 10) return voicePoolForcedKiss();
            if (variant == 9) {
                if (h >= 7) {
                    return new String[]{
                        "……すぅっ……はぁっ……んぅ……！",
                        "……呼吸、追いつかない……あっ……。",
                        "……だめ、深い……声、漏れる……！",
                        "……はぁっ……溶けてく……もっと……！",
                        "……んっ……こらえても……漏れる……！"
                    };
                }
                return new String[]{
                    "……すぅ……はぁ……ん……。",
                    "……んん……呼吸、合わせて……。",
                    "……あ……深い……。",
                    "……だめ、声、漏れる……んぅ……。",
                    "……はぁっ……溶けてく……。"
                };
            }
            // 長いキス／ホールド中は反応を回し続ける
            if (variant == 2 || (holdUntilCommand() && climaxMode == 0 && stage == 4)) {
                return pickHoldKissPool(h);
            }
            if (roughKiss() || h >= 6) return voicePoolRough(h);
            if (h >= 4) {
                return new String[]{
                    "……んっ……。",
                    "……はぁ……ん……。",
                    "……だめ……少し、熱い……。",
                    "……んん……息、荒い……。",
                    "……あ……声、出そう……。",
                    "……ん……こらえてる……のに……。"
                };
            }
            return new String[]{
                "……ん……。",
                "……すぅ……はぁ……。",
                "……んっ……。",
                "……ふぅ……。"
            };
        }

        /** 脱衣〜挿入直前の声。挿入済み喘ぎ禁止。拒む／怖い／入れてほしい等が混ざる */
        private String[] voicePoolSexPrep() {
            boolean forced = forcedInsert || variant == 10 || isForcedInsert();
            int step = sexPrepStep;
            int mood = Math.floorMod(reactionSalt + moanStep + (refuse / 20) + step, 5);
            if (forced) {
                if (step <= 0) {
                    if (mood == 0) return new String[]{"……触らないで……服、そのままで……っ。", "……ん。", "……ん。"};
                    if (mood == 1) return new String[]{"……怖い……そんな目……しないで……。", "……ん。", "……ん。"};
                    if (mood == 2) return new String[]{"……だめ……なのに、体が、熱い……っ。", "……拒みたい……のに、声、小さい……。", "……ん。"};
                    if (mood == 3) return new String[]{"……入らないで……って、言ってる……のに……。", "……まだ、キスだけで……いい……っ。", "……ん。"};
                    return new String[]{"……ん。", "……ん。", "……うぅっ……怖い……近い……っ。"};
                }
                if (step == 1) {
                    if (mood <= 1) return new String[]{"……ん。", "……ん。", "……ん。"};
                    if (mood == 2) return new String[]{"……ん。", "……拒んでる……のに、体が……っ。", "……ん。"};
                    return new String[]{"……ん。", "……怖い……次、何する気……っ。", "……ん。"};
                }
                if (mood <= 1) return new String[]{"……ん。", "……ん。", "……ん。"};
                if (mood == 2) return new String[]{"……ん。", "……拒む……力、入んない……うぅっ……。", "……待って……まだ、心の準備……っ！"};
                if (mood == 3) return new String[]{"……ん。", "……ん。", "……ん。"};
                return new String[]{"……ん。", "……うぅっ……見ないで……開かれてる……っ。", "……ん。"};
            }
            if (step <= 0) {
                if (mood == 0) return new String[]{"……ん……ジャケット……触るの……？　……恥ずかしい……。", "……服、そのままでも……いい……？", "……ん。"};
                if (mood == 1) return new String[]{"……ん。", "……怖い……ちょっとだけ……。", "……ん……拒みたい、わけじゃない……でも……。"};
                if (mood == 2) return new String[]{"……ほしい……かも……でも、恥ずかしい……。", "……ん。", "……触られて……ドキドキ、うるさい……。"};
                if (mood == 3) return new String[]{"……ん。", "……んっ……まだ、心の準備……。", "……見てる目……熱い……っ。"};
                return new String[]{"……ん。", "……ん……近い……服、邪魔……？", "……ふふ……ずるい……触るの……。"};
            }
            if (step == 1) {
                if (mood <= 1) return new String[]{"……ん。", "……ん。", "……ジャケット……戻したくなる……。"};
                if (mood == 2) return new String[]{"……ん……触って……ほしい……かも……。", "……ん。", "……ドキドキ……止まない……。"};
                return new String[]{"……ん。", "……ん。", "……拒む……ほどじゃない……でも、怖い……。"};
            }
            if (mood <= 1) return new String[]{"……ん。", "……ん。", "……ん。"};
            if (mood == 2) return new String[]{"……ほしい……ゆっくり、なら……。", "……ん。", "……待ってた……わけじゃない……のに……。"};
            if (mood == 3) return new String[]{"……ん。", "……ん。", "……んっ……拒みたい……でも、離したくない……。"};
            return new String[]{"……ん。", "……ん。", "……ふふ……変な顔……してる……でしょ……。"};
        }

        private String[] voicePoolForcedThrust() {
            switch (voicePattern) {
                case 0: // こらえ
                    return new String[]{
                        "……んっ……声、出さない……っ……。",
                        "……くぅ……っ、歯、くいしばって……。",
                        "……ん。",
                        "……んぅっ……聞こえない、ように……っ。"
                    };
                case 1: // すすり
                    return new String[]{
                        "……ん。",
                        "……うぅ……っ、涙、止まらない……。",
                        "……ん。",
                        "……ん。"
                    };
                case 3: // わめき
                    return new String[]{
                        "……ん。",
                        "……だめぇえっ……抜いて……んぁあっ……！",
                        "……ん。",
                        "……ひぃいっ……動かないでぇ……っ！"
                    };
                case 4: // 泣き崩れ
                    return new String[]{
                        "……ん。",
                        "……ん。",
                        "……ん。",
                        "……ん。"
                    };
                default: // 喘ぎ
                    return new String[]{
                        "……ん。",
                        "……はぁっ……ひぅっ……熱い……っ！",
                        "……だめ……頭、おかしく……んっ……！",
                        "……ん。"
                    };
            }
        }

        private String[] voicePoolForcedAftermath() {
            switch (voicePattern) {
                case 3:
                    return new String[]{
                        "……ん。",
                        "……ん。",
                        "……いやぁぁ……まだ、熱い……っ！"
                    };
                case 0:
                    return new String[]{
                        "……ん。",
                        "……ん。",
                        "…………っ、涙、だけ……止まらない……。"
                    };
                case 4:
                    return new String[]{
                        "……ん。",
                        "……まだ、鳴いてる……自分の声……いや……。",
                        "……ん。"
                    };
                default:
                    return new String[]{
                        "……ん。",
                        "……ひっく……まだ、震えて……うぅ……。",
                        "……ん。",
                        "……ん。",
                        "……うぅっ……中、残ってる……ひぅ……。"
                    };
            }
        }

        private String[] voicePoolForcedClimax() {
            return new String[]{
                "……あっ……いや……まだ、なのに……いっ……！",
                "……ん。",
                "……途中で……声、止まらない……ひぅっ……！",
                "……ん。",
                "……こらえ、きれない……いやぁぁっ……！"
            };
        }

        private String[] voicePoolForcedKiss() {
            int phase = resistArcPhase(SystemClock.uptimeMillis() - started);
            if (voicePattern == 3) {
                return new String[]{
                    "……やめてぇえっ……！",
                    "……離してぇ……んぁあっ……！",
                    "……いやぁぁっ……だめぇ……っ！"
                };
            }
            if (voicePattern == 0) {
                return new String[]{
                    "……んっ……声、出さない……っ。",
                    "……くぅっ……こらえてる……のに……。",
                    "……んぅ……聞こえない、で……っ。"
                };
            }
            if (phase <= 1) {
                return new String[]{
                    "……やめて……んっ……！",
                    "……ん。",
                    "……ん。",
                    "……あっ……いや……触らないで……！",
                    "……ん。"
                };
            }
            if (phase == 2) {
                return new String[]{
                    "……ん。",
                    "……離して……っ、あっ……入って……くる……！",
                    "……だめ……力、入らない……んんっ……！",
                    "……いやがってる、のに……体が……っ！"
                };
            }
            if (phase == 3) {
                return new String[]{
                    "……苦しい……んぁあっ……！",
                    "……うぅっ……頭、真っ白……ひぅっ……！",
                    "……やめて……こんなの、無理……っ！",
                    "……くぅん……っ、はぁっ……苦しい……！"
                };
            }
            return new String[]{
                "……もう……いい……好きにして……。",
                "……ん。",
                "……あきらめたから……優しく、は、しないで……っ。",
                "……んぁ……逃げない……もう……。",
                "……ん。"
            };
        }

        private String[] voicePoolLoving() {
            switch (voicePattern) {
                case 0:
                    return new String[]{
                        "……んっ……声、我慢……してる……のに……。",
                        "……くぅ……こらえ、なきゃ……あっ……。",
                        "……んぅっ……聞こえない、ように……っ。"
                    };
                case 1:
                    return new String[]{
                        "……ん……涙、出そう……はぁ……。",
                        "……ん。",
                        "……ひぅ……深い……やさしい、のに……っ。"
                    };
                case 4:
                    return new String[]{
                        "……だめ……溶けてく……んぁあっ……！",
                        "……もう、無理……一緒に……いっ……っ！",
                        "……ん。"
                    };
                default:
                    return new String[]{
                        "……ん……あ……ゆっくり、なのに……深い……っ。",
                        "……はぁ……マスターの、中……好き……んぁ……。",
                        "……ん。",
                        "……ん。",
                        "……ん。"
                    };
            }
        }

        private String[] voicePoolRough(int h) {
            if (voicePattern == 3) {
                return new String[]{
                    "……んぁあっ……！",
                    "……だめぇっ……声、大きい……っ！",
                    "……はぁんっ……もっと……っ！"
                };
            }
            if (voicePattern == 0) {
                return new String[]{
                    "……んっ……こらえて……る……。",
                    "……くぅ……っ、漏れる……っ。",
                    "……んぅっ……我慢、むり……。"
                };
            }
            if (h >= 8) {
                return new String[]{
                    "……んぁっ……はぁっ……！",
                    "……だめ……頭、真っ白……っ！",
                    "……もっと……強く……んっ……！",
                    "……あ……声、抑えられない……！",
                    "……好き……っ、無理……気持ちいい……！"
                };
            }
            return new String[]{
                "……んっ……はぁっ……。",
                "……だめ……分かってるのに……。",
                "……んんっ……もっと……。",
                "……あ……声、出ちゃう……んぁ……。",
                "……はぁ、はぁ……止まらない……。"
            };
        }

        private String[] breathLines() {
            int h = heat();
            if (keepSobbing() && (stage == 3 || stage == 5)) {
                return new String[]{
                    "……ん。",
                    "……ひっく……すぅ……っ。",
                    "……うぅ……はぁっ……。",
                    "……ん。",
                    "……すぅっ……いや……はぁ……。"
                };
            }
            // 脱衣前／挿入前：挿入中の荒い喘ぎ息にしない
            if (climaxMode == 1 && sexPrepStep < 3) {
                boolean forced = forcedInsert || variant == 10 || isForcedInsert();
                if (forced) {
                    return new String[]{
                        "……ん。",
                        "……ん。",
                        "……んっ……怖い……すぅ……。",
                        "……ひぅ……っ、離して……。",
                        "……うぅ……すぅっ……。"
                    };
                }
                return new String[]{
                    "……すぅ……ん……恥ずかしい……。",
                    "……はぁ……ドキドキ……。",
                    "……んっ……ふぅ……。",
                    "……ん。",
                    "……ふぅ……っ。"
                };
            }
            if (climaxMode != 0 || isForcedInsert()) {
                if (isForcedInsert() || forcedInsert) {
                    if (voicePattern == 0) {
                        return new String[]{"……んっ……すぅ……っ。", "……くぅ……はぁ……っ。", "……こらえて……すぅっ……。"};
                    }
                    return new String[]{
                        "……ん。",
                        "……んっ、ひぅっ……離して……！",
                        "……すぅっ……いや……はぁん……！",
                        "……くぅん……だめ……っ！",
                        "……ひっ……はぁっ……やめて……！",
                        "……ん。"
                    };
                }
                return new String[]{"……はぁっ……はぁっ……！", "……んっ、ひぅ……っ！", "……すぅっ……はぁん……！", "……くぅ……んぁっ……！"};
            }
            if (variant == 10) {
                return new String[]{
                    "……すぅ……っ、はぁ……いや……。",
                    "……んっ、ひぅっ……。",
                    "……はぁ……はぁ……やめて……。",
                    "……くぅ……んぁ……っ。",
                    "……うぅっ……離して……。",
                    "……ん。"
                };
            }
            if (h >= 8 || ecstasy) {
                return new String[]{"……はぁ……はぁっ……！", "……すぅっ……ん……はぁ……！", "……ふぅ……っ、んぁ……。", "……はぁん……っ。"};
            }
            if (h >= 5 || variant >= 5) {
                return new String[]{"……はぁ……はぁっ……。", "……すぅ……ん……はぁ……。", "……ふぅ……っ、ん……。", "……はぁん……。"};
            }
            if (h >= 2) {
                return new String[]{"……すぅ……はぁ……。", "……ん……ふぅ……。", "……はぁ……。"};
            }
            return new String[]{"……すぅ……。", "……ふぅ……。"};
        }

        /** 短い鳴き声・拒む声・わめき・こらえ漏れ */
        private String[] cryLines() {
            if (keepSobbing() && (stage == 3 || stage == 5)) {
                switch (voicePattern) {
                    case 3:
                        return new String[]{"……いやぁあっ……！", "……ひぃいっ……！", "……ん。"};
                    case 0:
                        return new String[]{"……んぅっ……。", "……くぅ……っ。", "……ん。"};
                    case 4:
                        return new String[]{"……ん。", "……ひっく……んぁ……っ！", "……ん。"};
                    default:
                        return new String[]{"……ん。", "……ひっく……うぅ……。", "……んぅ……っ。", "……ん。"};
                }
            }
            int phase = resistArcPhase(SystemClock.uptimeMillis() - started);
            if (isForcedInsert() || variant == 10 || forcedInsert) {
                if (voicePattern == 3) {
                    return new String[]{"……いやぁぁっ……！", "……だめぇえっ……！", "……ひぃいっ……！", "……やめてぇ……っ！"};
                }
                if (voicePattern == 0) {
                    return new String[]{"……んぅっ……。", "……くぅ……っ！", "……んっ……っ。", "……むぅっ……。"};
                }
                if (voicePattern == 1 || phase >= 3) {
                    return new String[]{"……ん。", "……ひっく……うぅ……！", "……ん。", "……うぅっ……っ！"};
                }
                if (phase <= 1) {
                    return new String[]{"……ひぅっ……！", "……ん。", "……離して……っ！", "……んっ、んぅっ……！"};
                }
                if (phase == 2) {
                    return new String[]{"……んぁあっ……！", "……ん。", "……ひっ……だめ……っ！", "……くぅんっ……！"};
                }
                return new String[]{"……くぅんっ……！", "……んぁあっ……苦……！", "……ひぅっ……ひぅっ……！", "……うぅっ……っ！", "……ん。"};
            }
            if (climaxMode != 0) {
                if (voicePattern == 0) return new String[]{"……んぅっ……。", "……くぅ……っ。", "……んっ……こらえて……！"};
                return new String[]{
                    "……んぁっ……！",
                    "……ひぅっ……！",
                    "……くぅ……んっ……！",
                    "……はぁんっ……！",
                    "……んぁあっ……！"
                };
            }
            return new String[]{
                "……んぁっ……。",
                "……ひぅ……。",
                "……んっ……！",
                "……くぅ……。"
            };
        }

        private void stopSpeech() {
            if (ownsSpeech && voice != null) {
                try { send("Sys_Msg_Tts_Stop", null); }
                catch (Exception e) { Log.w(TAG, "Stop request failed", e); }
            }
            ownsSpeech = false;
            speechPri = 0;
            speechUntil = 0;
        }

        private void say(String line) { sayPri(line, PRI_LINE); }

        private void sayPri(String line, int pri) {
            if (line == null || line.isEmpty()) return;
            long now = SystemClock.uptimeMillis();
            if (now < speechUntil && pri <= speechPri) return;
            ownsSpeech = voice != null;
            speakPriority(line, pri);
        }

        private boolean shouldAudioLoop() {
            return isDeepVariant() || ecstasy || flutter >= 2 || climaxMode != 0 || variant == 1 || variant == 2 || holdUntilCommand();
        }

        private void startAudioLoops() {
            moanStep = 0;
            breathStep = 0;
            cryStep = 0;
            voicePattern = isForcedInsert() || variant == 10 ? 3 : roughKiss() ? 2 : 0;
            voiceStreak = 0;
            removeCallbacks(moanTick);
            removeCallbacks(breathTick);
            removeCallbacks(cryTick);
            if (!shouldAudioLoop()) return;
            long moanDelay = variant == 10 ? 900 : Math.max(1200, 3000 - heat() * 160L);
            long breathDelay = variant == 10 ? 1600 : Math.max(1800, 2200 - heat() * 80L);
            postDelayed(moanTick, moanDelay);
            postDelayed(breathTick, breathDelay);
            if (shouldCryLoop()) postDelayed(cryTick, variant == 10 ? 2400 : 2800);
        }

        private void beginClimax(int mode, String line) {
            climaxMode = mode;
            // キス終わり(4)は事後フラグにしない。中出し等だけ記録
            if (mode == 1 || mode == 2 || mode == 3) {
                lastFinishMode = mode;
                sexThisRound = true;
            } else if (mode == 4) {
                lastFinishMode = 0;
            } else {
                lastFinishMode = mode;
            }
            if (mode == 1 || mode == 2 || mode == 3) {
                sexPrepStep = 3;
                raiseUndress(3);
                impactFlash = 1f;
                hipBounce = 1f;
                sexHeat = 1f;
                // 果て方で最後の構図を分ける
                if (mode == 1) { // なか出し＝密着顔
                    intimacyMode = 1;
                    intimacyDist = 1f;
                    intimacyLocked = true;
                } else if (mode == 3) { // 外出し＝少し離れて表情
                    intimacyMode = 0;
                    intimacyDist = 0.15f;
                    intimacyLocked = true;
                    breastBounce = 0.85f;
                    breastBounceUntil = SystemClock.uptimeMillis() + 2000;
                } else { // イく＝茫然アップ
                    intimacyMode = 1;
                    intimacyDist = 0.9f;
                    sexMoodSticky = 3;
                    sexMoodAt = 0;
                }
                replayUntil = SystemClock.uptimeMillis() + 3000;
                povSlowMoUntil = SystemClock.uptimeMillis() + 2200; // 果て直前スローパラパラ
            } else {
                // キス終わり：事後エフェクトを載せない
                impactFlash = Math.min(impactFlash, 0.25f);
                hipBounce = 0f;
                sexHeat = Math.min(sexHeat, 0.2f);
                replayUntil = 0;
                povSlowMoUntil = 0;
            }
            if (mode == 1 && variant == 10) {
                forcedInsert = true;
                lovingInsert = false;
            }
            if ((mode == 1 || mode == 2 || mode == 3) && (forcedInsert || variant == 10)) markTraumatized();
            if ((mode == 1 || mode == 2 || mode == 3) && !forcedInsert && variant != 10) lovingInsert = true;
            leavingClose = true;
            removeCallbacks(moanTick);
            removeCallbacks(breathTick);
            removeCallbacks(cryTick);
            float approach = approachOf(variant);
            float hold = holdOf(variant);
            started = SystemClock.uptimeMillis() - (long)(approach + hold);
            stage = 2;
            say(line);
            moanStep = 0;
            breathStep = 0;
            cryStep = 0;
            // キス終わりはキス喘ぎを再開しない（離れたのに発声が続く不整合）
            if (mode == 4) {
                stopKissAudioLoops();
                say(line);
                Log.i(TAG, "Climax mode=4 kiss-end audio stopped");
                invalidate();
                return;
            }
            long moanDelay = isForcedInsert() ? 900 : isLovingInsert() ? 1300 : 1100;
            long breathDelay = isForcedInsert() ? 1400 : isLovingInsert() ? 1800 : 1500;
            postDelayed(moanTick, moanDelay);
            postDelayed(breathTick, breathDelay);
            if (shouldCryLoop()) postDelayed(cryTick, isForcedInsert() ? 1800 : isLovingInsert() ? 2200 : 1900);
            removeCallbacks(seGapTick);
            postDelayed(seGapTick, 700);
            Log.i(TAG, "Climax mode=" + mode + " forced=" + forcedInsert + " loving=" + lovingInsert);
            invalidate();
        }

        private void beginForcedInsert() {
            beginThrust(true, forcedInsertLine());
        }

        private void beginLovingInsert() {
            beginThrust(false, lovingInsertLine());
        }

        /** 挿入〜ピストン中。果て方は stage 7 で選ぶ。脱衣はつるで段階進行 */
        private void beginThrust(boolean forced, String line) {
            forcedInsert = false;
            lovingInsert = false;
            sexThisRound = false;
            pendingForcedAssault = false;
            climaxMode = 4;
            leavingClose = true;
            stage = 3;
            say(kissEndLine());
            invalidate();
        }

        private boolean sexBodyScene() {
            // キスだけの余韻／反応では全身事後CGを出さない
            if (!sexThisRound) return false;
            if (stage == 5) return true;
            if (!(lovingInsert || forcedInsert)) return false;
            if (stage == 3 && climaxMode != 0 && climaxMode != 4) return true;
            if (stage == 2 || stage == 7) return true;
            // 体位変更メニュー中も全身POVを維持（白目顔の正方形潰れを防ぐ）
            if (stage == 6 && midPosPick && undressLevel >= 3) return true;
            return false;
        }

        private boolean positionChanging() {
            return midPosPick || SystemClock.uptimeMillis() < positionSettleUntil;
        }

        /**
         * 帯内パラパラ（往復）。静止1枚禁止用。
         * 脱衣の「服に戻るループ」には使わず、同段階の息／揺れだけ。
         */
        private int ambientBandIndex(int lo, int hi, long holdMs) {
            if (hi < lo) hi = lo;
            long now = SystemClock.uptimeMillis();
            if (bodyDepthSlot < lo || bodyDepthSlot > hi) bodyDepthSlot = lo;
            if (bodyDepthAt <= 0) bodyDepthAt = now;
            if (now - bodyDepthAt >= Math.max(120L, holdMs)) {
                bodyDepthAt = now;
                int next = bodyDepthSlot + (povCycleDir >= 0 ? 1 : -1);
                if (next > hi) {
                    next = hi;
                    povCycleDir = -1;
                } else if (next < lo) {
                    next = lo;
                    povCycleDir = 1;
                }
                bodyDepthSlot = next;
            }
            return bodyDepthSlot;
        }

        /** 0-1脱衣段階 → 2開脚／挿入 → 3体位ピストン → 4絶頂全身 → 5事後 */
        private int sexBodyPhase(long elapsed) {
            if (!sexThisRound) return 0;
            if (stage == 5) return 5;
            if (stage == 3 || (leavingClose && climaxMode != 0 && climaxMode != 4 && stage == 2)) return 4;
            if (lovingInsert || forcedInsert) {
                if (sexPrepStep <= 0) return 0;
                if (sexPrepStep == 1) return 1;
                if (sexPrepStep == 2) return 2;
                return 3;
            }
            if (elapsed < 1800) return 0;
            if (elapsed < 3600) return 1;
            if (elapsed < 5600) return 2;
            return 3;
        }

        /** 無理やり／甘いで脱衣パックを分ける */
        private Bitmap[] undressSeqForPrep() {
            boolean forced = forcedInsert || variant == 10 || isForcedInsert();
            if (forced && seqReady(povUndressForced)) return povUndressForced;
            return povUndress;
        }

        /**
         * 脱衣は一方向ワンショット。完了後は同じ段階のまま息が荒くなるだけ。
         * 帯内ループ（服に戻る／何度も脱がされる）は禁止。
         */
        private Bitmap undressStickyFrame() {
            Bitmap[] seq = undressSeqForPrep();
            boolean forced = forcedInsert || variant == 10 || isForcedInsert();
            long now = SystemClock.uptimeMillis();
            if (undressLevel <= 0) {
                // 閉じたまま：息パラパラのみ（開けない／脱衣ループしない）
                if (seqReady(seq) && seq[0] != null) {
                    int i = ambientBandIndex(0, Math.min(2, POV_LEN - 1), forced ? 440L : 520L);
                    Bitmap b = seq[i] != null ? seq[i] : seq[0];
                    if (b != null) return b;
                }
                if (bodyClothed != null) return bodyClothed;
                return idle0;
            }
            if (seqReady(seq)) {
                // 12コマ：level1=2..6 ワンショット後息／ level2=7..11 ワンショット後息
                int lo = undressLevel == 1 ? 2 : 7;
                int end = undressLevel == 1 ? 6 : 11;
                end = Math.min(end, POV_LEN - 1);
                int breathA = end;
                if (undressFlipSlot < lo) undressFlipSlot = lo;
                if (!undressAnimDone) {
                    long step = forced ? 280L : 340L;
                    if (undressFlipAt == 0) undressFlipAt = now;
                    if (now - undressFlipAt >= step) {
                        undressFlipAt = now;
                        if (undressFlipSlot < end) undressFlipSlot++;
                        else undressAnimDone = true;
                    }
                } else {
                    // 脱がされたあと：同段階帯で息が荒いパラパラ（服に戻るループはしない）
                    long breathHold = forced ? 300L : 380L;
                    int breathLo = Math.max(lo, end - 3);
                    undressFlipSlot = ambientBandIndex(breathLo, breathA, breathHold);
                }
                Bitmap b = seq[Math.max(0, Math.min(POV_LEN - 1, undressFlipSlot))];
                if (b != null) return b;
            }
            // 連番未ロード時の一方向フォールバック（ループなし）
            long since = prepStepAt > 0 ? prepStepAt : started;
            long age = now - since;
            if (undressLevel == 1) {
                if (forced) {
                    if (age < 700) return bodyUndressForced != null ? bodyUndressForced : bodyUndress;
                    if (age < 1400) return bodyUndressForcedB != null ? bodyUndressForcedB : bodyUndress1b;
                    return bodyUndressForcedC != null ? bodyUndressForcedC : bodyUndress2;
                }
                if (age < 650) return bodyUndress;
                if (age < 1300) return bodyUndress1b;
                return bodyUndress2 != null ? bodyUndress2 : bodyUndress1b;
            }
            if (undressLevel == 2) {
                if (forced) {
                    if (age < 900) return bodyUndressForcedC != null ? bodyUndressForcedC : bodyUndressOpen;
                    if (age < 1800) return bodyForcedSpread != null ? bodyForcedSpread : bodySpread;
                    return bodySpreadB != null ? bodySpreadB : bodySpread;
                }
                if (age < 900) return bodyUndress3 != null ? bodyUndress3 : bodyUndress2;
                if (age < 1800) return bodyUndressOpen != null ? bodyUndressOpen : bodyUndress3;
                return bodyUndressOpen != null ? bodyUndressOpen : bodyUndress3;
            }
            return undressedPistonFrame();
        }

        private boolean seqReady(Bitmap[] s) {
            if (s == null || s.length < 3) return false;
            // 最低3コマ、できれば全コマ
            int ok = 0;
            for (Bitmap b : s) if (b != null) ok++;
            return ok >= 3 && s[0] != null;
        }

        private Bitmap[] povSeqForPosition() {
            long now = SystemClock.uptimeMillis();
            // 入れたままキス。挿入状態は維持し、唇連番だけに切り替える
            if (now < kissWhileUntil && climaxMode == 1 && !leavingClose && seqReady(kissLips)) return kissLips;
            boolean bouncing = breastBounce > 0.25f || now < breastBounceUntil;
            boolean hugish = intimacyMode == 1 || intimacyDist > 0.6f
                    || (now < hugInertiaUntil && intimacyDist > 0.5f);
            boolean forced = forcedInsert || variant == 10 || isForcedInsert();
            // 犯し／押さえつけ：体位ごとの強制連番を優先（甘い抱きつきへ逃がさない）
            if ((forced || thrustPoseBias >= 2) && undressLevel >= 2 && intimacyMode != 2) {
                if (position == 1 && seqReady(povForceDoggy)) return povForceDoggy;
                if (position == 2 && seqReady(povForceSeat)) return povForceSeat;
                if (position == 3 && seqReady(povForceSide)) return povForceSide;
                if (position == 4 && seqReady(povForceRide)) return povForceRide;
                if (position == 0 && seqReady(povForceMiss)) return povForceMiss;
                if (seqReady(povForceMiss)) return povForceMiss;
            }
            // 胸揉み：選択に応じた揉み連番（犯し中も顔貼りせず同系列）
            if (intimacyMode == 2 && seqReady(povBustKnead) && (position == 0 || position == 2 || position == 4)) {
                return povBustKnead;
            }
            if (position == 4) {
                if ((forced || thrustPoseBias >= 2) && seqReady(povForceRide)) return povForceRide;
                if (hugish && seqReady(povHug)) return povHug;
                return seqReady(povRide) ? povRide : povMiss;
            }
            if (position == 3) {
                if ((forced || thrustPoseBias >= 2) && seqReady(povForceSide)) return povForceSide;
                return seqReady(povSide) ? povSide : povMiss;
            }
            if (position == 1) {
                // 後背：押さえつけ強調時は force、通常は doggy 往復パラパラ
                if ((forced || thrustPoseBias >= 2) && seqReady(povForceDoggy)) return povForceDoggy;
                return povDoggy;
            }
            if (position == 2) {
                // 座位は常に近め：抱きつき優先（犯し時は上で force 済み）
                if (hugish && seqReady(povHug)) return povHug;
                if (bouncing && seqReady(povBustBounce)) return povBustBounce;
                if (seqReady(povBust)) return povBust;
                return seqReady(povSeat) ? povSeat : povMiss;
            }
            // 正常位：密着／胸見え＋感情セット寄せ（1枚貼りではなく連番ごと）
            if (hugish && seqReady(povHug)) return povHug;
            if ((bouncing || sexMoodSticky == 2) && seqReady(povBustBounce)) return povBustBounce;
            if (sexMoodSticky == 3 && seqReady(povBust)) return povBust;
            if (seqReady(povBust)) return povBust;
            return povMiss;
        }

        private boolean povSeqReady() {
            return seqReady(povSeqForPosition());
        }

        /** 突き込み位相 0(引き)〜1(奥) を滑らかに追従 */
        private void updatePovAnimPhase() {
            float target = (-lastThrust + 1f) * 0.5f;
            target = Math.max(0f, Math.min(1f, target));
            // コマ切替に合わせて追従を少し遅めに（跳ねを抑える）
            float follow = 0.045f + 0.035f * Math.min(1.2f, pistonSpeed);
            // 果て前スロー
            if (SystemClock.uptimeMillis() < povSlowMoUntil) follow *= 0.45f;
            povAnimPhase += (target - povAnimPhase) * follow;
            if (povAnimPhase < 0f) povAnimPhase = 0f;
            if (povAnimPhase > 1f) povAnimPhase = 1f;
        }

        /** 突き動作パターンを組み合わせて切替（同じ往復の連続を避ける） */
        private void pickFlipMotion(long now) {
            if (now < flipMotionUntil && flipMotionLeft > 0) return;
            int prev = flipMotionKind;
            int roll = Math.abs((int)(now / 680) + thrustCount * 3 + reactionSalt + position * 5) % 100;
            float spd = Math.max(0.55f, pistonSpeed);
            boolean forced = forcedInsert || variant == 10 || isForcedInsert() || thrustPoseBias >= 2;
            if (forced) {
                if (roll < 26) flipMotionKind = 2;      // 奥すり
                else if (roll < 46) flipMotionKind = 0; // 全往復
                else if (roll < 66) flipMotionKind = 4; // 短い突き
                else if (roll < 80) flipMotionKind = 1; // 浅く
                else if (roll < 90) flipMotionKind = 5; // ゆっくり全往復
                else flipMotionKind = 3;                // ため
            } else if (spd >= 1.35f) {
                if (roll < 32) flipMotionKind = 0;
                else if (roll < 52) flipMotionKind = 4;
                else if (roll < 70) flipMotionKind = 2;
                else if (roll < 84) flipMotionKind = 1;
                else if (roll < 94) flipMotionKind = 5;
                else flipMotionKind = 3;
            } else if (spd <= 0.85f || position == 2) {
                if (roll < 28) flipMotionKind = 5;
                else if (roll < 48) flipMotionKind = 1;
                else if (roll < 66) flipMotionKind = 0;
                else if (roll < 80) flipMotionKind = 3;
                else if (roll < 92) flipMotionKind = 2;
                else flipMotionKind = 4;
            } else {
                if (roll < 24) flipMotionKind = 0;
                else if (roll < 42) flipMotionKind = 1;
                else if (roll < 58) flipMotionKind = 5;
                else if (roll < 74) flipMotionKind = 2;
                else if (roll < 88) flipMotionKind = 4;
                else flipMotionKind = 3;
            }
            // 直前と同じ動作が続いたらずらす
            if (flipMotionKind == prev) flipMotionKind = (prev + 1 + (roll & 1)) % 6;
            flipMotionLeft = flipMotionKind == 3 ? 1
                    : flipMotionKind == 4 ? 2
                    : flipMotionKind == 5 ? 2 : 3;
            long dur = flipMotionKind == 3 ? 900
                    : flipMotionKind == 4 ? 1100
                    : flipMotionKind == 5 ? 3200
                    : flipMotionKind == 2 ? 2200 : 2000;
            if (position == 2) dur = (long)(dur * 1.2f);
            if (forced && flipMotionKind == 2) dur = (long)(dur * 1.15f);
            flipMotionUntil = now + dur;
        }

        /** 突きパラパラ。飛ばし・スライドなし。動作パターンを組み合わせてゆっくり見せる */
        private int stickyPovIndex() {
            int n = POV_LEN;
            Bitmap[] s = povSeqForPosition();
            if (s != null && s.length > 0) n = Math.min(n, s.length);
            long now = SystemClock.uptimeMillis();
            // 座位は呼吸寄りで遅め、果て前はさらにスロー。切替は速すぎないこと
            float spd = Math.max(0.55f, pistonSpeed);
            long hold = Math.max(120L, (long)(560f / spd));
            if (position == 2) hold = (long)(hold * 1.45f);
            if (now < povSlowMoUntil || endure <= 22) hold = (long)(hold * 2.1f);
            // 胸揉み：快感は0-3、こらえは4-7、静かな泣きは8-11。帯の中で手が往復する
            if (intimacyMode == 2 && n >= 8) {
                int lo;
                if (n >= 12) {
                    boolean moodForced = forcedInsert || variant == 10 || isForcedInsert() || thrustPoseBias >= 2;
                    int mood = pickSexMood();
                    if (mood == 2 || (moodForced && mood == 3)) lo = 8;
                    else if (thrustPoseBias >= 2 || mood == 0 || mood == 1 || povAnimPhase >= 0.62f) lo = 4;
                    else lo = 0;
                } else {
                    lo = povAnimPhase >= 0.62f ? 4 : 0;
                }
                int hi = Math.min(n - 1, lo + 3);
                hold = Math.max(120L, (long)(hold * 0.92f));
                if (now - bodyDepthAt >= hold) {
                    if (bodyDepthSlot < lo || bodyDepthSlot > hi) {
                        bodyDepthSlot = lo;
                        povCycleDir = 1;
                    } else {
                        int next = bodyDepthSlot + povCycleDir;
                        if (next >= hi) {
                            bodyDepthSlot = hi;
                            povCycleDir = -1;
                        } else if (next <= lo) {
                            bodyDepthSlot = lo;
                            povCycleDir = 1;
                        } else {
                            bodyDepthSlot = next;
                        }
                    }
                    bodyDepthAt = now;
                    onPovFrameAdvanced(bodyDepthSlot, n);
                }
                return Math.max(0, Math.min(n - 1, bodyDepthSlot));
            }
            // 後背の密着は終盤コマ帯、離れは序盤帯。深く／押さえつけは帯を寄せる
            int lo = 0, hi = n - 1;
            if (position == 1) {
                if (intimacyDist > 0.55f) lo = Math.min(n - 1, n / 2);
                else hi = Math.max(0, n / 2);
            }
            if (thrustPoseBias >= 1) {
                // もっと深く／押さえつけ：奥側コマを厚く使う
                lo = Math.min(n - 1, Math.max(lo, n / 3));
                if (thrustPoseBias >= 2) lo = Math.min(n - 1, Math.max(lo, n / 2));
            }
            pickFlipMotion(now);
            // 12コマは帯を混ぜない。0-3快感 4-7こらえてのけぞり 8-11静かな泣き
            if (n >= 12 && intimacyMode != 2) {
                boolean moodForced = forcedInsert || variant == 10 || isForcedInsert() || thrustPoseBias >= 2;
                boolean archLocked = now < flipMotionUntil && flipMotionLeft > 0
                        && (flipMotionKind == 2 || flipMotionKind == 4);
                if (archLocked || thrustPoseBias >= 2) {
                    lo = 4;
                    hi = 7;
                    hold = (long)(hold * (thrustPoseBias >= 2 ? 0.9f : 1.05f));
                } else {
                    int mood = pickSexMood();
                    if (mood == 2 || (moodForced && mood == 3)) {
                        lo = 8;
                        hi = 11;
                        hold = (long)(hold * 1.25f);
                    } else if (!moodForced && (mood == 4 || mood == 3)) {
                        lo = 0;
                        hi = 3;
                        hold = (long)(hold * 1.2f);
                    } else {
                        lo = 4;
                        hi = 7;
                        hold = (long)(hold * 1.05f);
                    }
                }
                if (bodyDepthSlot < lo || bodyDepthSlot > hi) {
                    bodyDepthSlot = lo;
                    povCycleDir = 1;
                }
            } else switch (flipMotionKind) {
                case 1: // 浅く往復
                    hi = Math.min(hi, Math.max(lo + 2, (lo + hi) / 2));
                    hold = (long)(hold * 1.2f);
                    break;
                case 2: // 奥すり
                    lo = Math.max(lo, (lo + hi + 1) / 2);
                    hold = (long)(hold * 1.3f);
                    break;
                case 3: // ため：完全静止禁止。浅い往復で息だけ残す
                    lo = Math.max(lo, Math.max(0, bodyDepthSlot - 1));
                    hi = Math.min(hi, Math.min(n - 1, bodyDepthSlot + 1));
                    if (hi <= lo) {
                        lo = Math.max(0, Math.min(n - 2, bodyDepthSlot));
                        hi = Math.min(n - 1, lo + 1);
                    }
                    hold = Math.max(180L, (long)(hold * 1.8f));
                    break;
                case 4: // 短い突き（中域をやや速く）
                    {
                        int mid = (lo + hi) / 2;
                        lo = Math.max(lo, mid - 1);
                        hi = Math.min(hi, mid + 2);
                        hold = Math.max(100L, (long)(hold * 0.78f));
                    }
                    break;
                case 5: // ゆっくり全往復（表情が読める）
                    hold = (long)(hold * 1.65f);
                    break;
                default: // 全往復も少し落ち着かせる
                    hold = (long)(hold * 1.12f);
                    break;
            }
            // 方向付き全コマ消化：奥へ向かう時は上昇のみ、抜きは下降のみ
            float f = lo + povAnimPhase * Math.max(1, hi - lo);
            if (povAnimPhase > 0.55f) povCycleDir = 1;
            else if (povAnimPhase < 0.45f) povCycleDir = -1;
            hold = Math.max(100L, hold);
            if (now - bodyDepthAt >= hold) {
                int next = bodyDepthSlot + povCycleDir;
                boolean turned = false;
                if (next > hi) {
                    next = hi;
                    povCycleDir = -1;
                    turned = true;
                } else if (next < lo) {
                    next = lo;
                    povCycleDir = 1;
                    turned = true;
                }
                // 目標方向と一致するときだけ進む（往復でコマを通す）
                if ((povCycleDir > 0 && f >= bodyDepthSlot + 0.2f) || (povCycleDir < 0 && f <= bodyDepthSlot - 0.2f)
                        || Math.abs(f - bodyDepthSlot) > 1.5f
                        || flipMotionKind == 3) {
                    if (bodyDepthSlot != next || flipMotionKind != 3) {
                        bodyDepthSlot = next;
                        bodyDepthAt = now;
                        onPovFrameAdvanced(bodyDepthSlot, n);
                    } else {
                        bodyDepthAt = now;
                    }
                    if (turned) {
                        flipMotionLeft = Math.max(0, flipMotionLeft - 1);
                        if (flipMotionLeft <= 0) flipMotionUntil = now; // 即次パターン
                    }
                }
            }
            return Math.max(0, Math.min(n - 1, bodyDepthSlot));
        }

        /** コマ番号に紐づくSE（TTS中は弱め／スキップは playMoanSe 側） */
        private void onPovFrameAdvanced(int slot, int n) {
            if (slot == lastPovSlot) return;
            lastPovSlot = slot;
            if (slot == n - 1) playSe(seThrust, isForcedInsert() ? 0.42f : 0.28f);
            else if (slot == 0) playSe(seBreath, 0.18f);
            else if (slot % 3 == 0) playMoanSe(0.22f);
        }

        /**
         * キス唇4拍子パラパラ。
         * 0寄る → 1触れる → 2吸う → 3離す（スマイル静止禁止／拍内往復禁止）
         */
        private Bitmap kissLipFrame(boolean deep) {
            if (kissLips[0] == null) return null;
            long now = SystemClock.uptimeMillis();
            int n = 0;
            while (n < POV_LEN && kissLips[n] != null) n++;
            if (n <= 0) return null;
            // 拍ごとのコマ帯（離すは笑顔だった旧8を避け、7→0寄りで離す）
            int releaseHi = n >= 9 ? 8 : Math.min(7, n - 1);
            int[][] beats = {
                    {0, Math.min(1, n - 1)},
                    {Math.min(2, n - 1), Math.min(3, n - 1)},
                    {Math.min(4, n - 1), Math.min(deep || extensions >= 1 ? 6 : 5, n - 1)},
                    {Math.min(7, n - 1), releaseHi}
            };
            if (variant == 10) {
                beats[0][1] = Math.min(2, n - 1);
                beats[2][1] = Math.min(5, n - 1);
            }
            // 強弱（pistonSpeed）でキス速度を変える。ホールド中の「強くする」反映用
            float spd = Math.max(0.55f, Math.min(1.85f, pistonSpeed));
            // 唇4拍はゆっくり見せる（速切替だと寄る／吸うが潰れる）
            long beatMs = variant == 11 ? 560L : variant == 2 ? 640L : variant == 10 ? 480L : 580L;
            if (deep) beatMs = (long)(beatMs * 0.88f);
            if (kissLipBeat == 2) beatMs = (long)(beatMs * (variant == 11 ? 1.3f : 1.15f));
            beatMs = Math.max(280L, (long)(beatMs / (0.72f + 0.4f * spd)));
            if (now - kissBeatAt >= beatMs) {
                kissBeatAt = now;
                kissLipBeat = (kissLipBeat + 1) % 4;
                kissLipSlot = beats[kissLipBeat][0];
                kissLipDir = 1;
            }
            int lo = beats[kissLipBeat][0];
            int hi = beats[kissLipBeat][1];
            long step = variant == 11 ? 160L : 190L;
            step = Math.max(110L, (long)(step / (0.75f + 0.35f * spd)));
            if (now - kissLipAt >= step) {
                kissLipAt = now;
                if (kissLipSlot < lo) kissLipSlot = lo;
                // 拍内は一方向のみ（往復＝ちかちか／不自然の主因）
                if (kissLipSlot < hi) kissLipSlot++;
                else kissLipSlot = hi;
            }
            Bitmap b = kissLips[Math.max(0, Math.min(n - 1, kissLipSlot))];
            return b != null ? b : kissLips[0];
        }

        /** 脱衣済みフォールバック（連番未ロード時） */
        private Bitmap undressedPistonFrame() {
            if (povSeqReady()) {
                updatePovAnimPhase();
                Bitmap[] s = povSeqForPosition();
                return s[stickyPovIndex()];
            }
            boolean forced = forcedInsert || variant == 10 || isForcedInsert();
            if (forced) {
                if (position == 1) {
                    if (-lastThrust > 0.35f) return bodyForcedThrust != null ? bodyForcedThrust : bodyDoggy;
                    return bodyDoggyB != null ? bodyDoggyB : (bodyForcedPin != null ? bodyForcedPin : bodyDoggy);
                }
                if (position == 2) {
                    if (-lastThrust > 0.25f) return bodySeatThrust != null ? bodySeatThrust : bodyForcedThrust;
                    return bodyForcedPin != null ? bodyForcedPin : bodySeat;
                }
                // 正常位押さえつけ
                if (-lastThrust > 0.45f) return bodyForcedDeep != null ? bodyForcedDeep : bodyForcedThrust;
                if (-lastThrust > 0.1f) return bodyForcedThrust != null ? bodyForcedThrust : bodyForcedPin;
                return bodyForcedPin != null ? bodyForcedPin : (bodyForcedSpread != null ? bodyForcedSpread : bodyMissionaryDeep1);
            }
            if (position == 4) return bodySeat != null ? bodySeat : bodySoft;
            if (position == 3) return bodyMissionary != null ? bodyMissionary : bodySoft;
            if (position == 2) return bodySeat != null ? bodySeat : bodySoft;
            if (position == 1) return bodyDoggy != null ? bodyDoggy : bodySoft;
            return bodyMissionaryDeep1 != null ? bodyMissionaryDeep1 : bodySoft;
        }

        private Bitmap intensityFace() {
            int band = intensityBand();
            // キスホールドの強弱は唇パラパラ（普通の笑顔アトラスに落とさない）
            if (climaxMode == 0 && (stage == 2 || stage == 4) && !leavingClose) {
                Bitmap lip = kissLipFrame(band >= 2 || variant == 11 || variant == 5 || isDeepVariant());
                if (lip != null) return lip;
                if (band >= 2) return meltCloseB != null ? meltCloseB : (takenClose != null ? takenClose : meltClose);
                if (band == 0) return midClose != null ? midClose : (acceptClose != null ? acceptClose : meltClose);
                return fromClose != null ? fromClose : meltClose;
            }
            if (forcedInsert || variant == 10 || isForcedInsert()) {
                return pistonReactionFace();
            }
            if (position == 1) {
                // 甘い後背はとろけ。振り返り泣きは犯し側へ
                if (band >= 2 || -lastThrust > 0.35f) return meltCloseB != null ? meltCloseB : meltClose;
                return meltClose;
            }
            if (position == 2) return seatClose;
            if (band >= 2) return meltCloseB != null ? meltCloseB : meltClose;
            if (band == 0) return acceptClose != null ? acceptClose : meltClose;
            return meltClose;
        }

        /** 最中の感情ムード。こらえ／拒否／泣き／茫然／とろけ */
        private int pickSexMood() {
            boolean forced = forcedInsert || variant == 10 || isForcedInsert();
            float depth = -lastThrust;
            int band = intensityBand();
            int want;
            if (forced) {
                if (refuse >= 62 && voicePattern != 4 && endure > 35) want = 1; // いやいや
                else if (voicePattern == 0 || (endure > 58 && depth < 0.35f && band < 2)) want = 0; // こらえ
                else if (endure <= 22 || (voicePattern == 4 && refuse <= 35) || thrustCount > 18 && endure <= 40)
                    want = (thrustCount + reactionSalt) % 3 == 0 ? 3 : 2; // 茫然 or 泣き
                else if (voicePattern == 1 || refuse <= 45) want = 2;
                else if (voicePattern == 3 || band >= 2 || depth > 0.45f) want = depth > 0.55f ? 3 : 2;
                else want = (thrustCount % 4 == 0) ? 0 : 2;
            } else {
                if (endure <= 28 || (voicePattern == 4 && thrustCount > 10)) want = 3; // 快感で茫然
                else if (voicePattern == 0 || (endure > 60 && band == 0)) want = depth > 0.4f ? 4 : 0;
                else if (voicePattern == 1) want = 2;
                else if (band >= 2 || depth > 0.5f) want = 4;
                else want = (moanStep + thrustCount) % 3 == 0 ? 0 : 4;
            }
            long now = SystemClock.uptimeMillis();
            // 体位変更中は茫然（白目）禁止。拒否／こらえ／泣きへ
            if (positionChanging() && want == 3) {
                want = forced ? 1 : 0;
            }
            // 点滅防止。感情は数秒動かしてから次へ（泣き・こらえ・快感が読める）
            boolean impact = impactFlash > 0.55f || endureWarnLevel >= 2;
            long hold = impact ? 380L : 2400L;
            if (positionChanging()) hold = Math.max(hold, 700L);
            if (want != sexMoodSticky && (sexMoodAt == 0 || now - sexMoodAt >= hold)) {
                sexMoodSticky = want;
                sexMoodAt = now;
                if ((thrustCount + reactionSalt) % 2 == 0) sexFaceAlt ^= 1;
            } else if (impact && !positionChanging() && now - sexMoodAt >= 160L) {
                sexMoodSticky = want;
                sexMoodAt = now;
            }
            return sexMoodSticky;
        }

        private Bitmap sexMoodFace(int mood, boolean rear) {
            boolean b = sexFaceAlt != 0;
            // 体位変更中は白目茫然を絶対に出さない
            if (positionChanging() && mood == 3) {
                mood = forcedInsert || variant == 10 || isForcedInsert() ? 1 : 0;
            }
            if (rear) {
                if (mood == 0) return sexRearEndure != null ? sexRearEndure : rearClose;
                if (mood == 1) return sexResistA != null ? (b ? sexResistB : sexResistA) : resistClose;
                if (mood == 3) return sexRearVacant != null ? sexRearVacant : (sexVacantA != null ? sexVacantA : sobClose);
                if (mood == 4) return sexMeltA != null ? (b ? sexMeltB : sexMeltA) : meltClose;
                return sexRearCry != null ? sexRearCry : (sexCryA != null ? sexCryA : sobClose);
            }
            switch (mood) {
                case 0: // こらえ
                    return b ? (sexEndureB != null ? sexEndureB : sexEndureA) : (sexEndureA != null ? sexEndureA : midClose);
                case 1: // いやいや
                    return b ? (sexResistB != null ? sexResistB : sexResistA) : (sexResistA != null ? sexResistA : resistClose);
                case 3: // 茫然
                    return b ? (sexVacantB != null ? sexVacantB : sexVacantA) : (sexVacantA != null ? sexVacantA : tearfulClose);
                case 4: // とろけ喘ぎ
                    return b ? (sexMeltB != null ? sexMeltB : sexMeltA) : (sexMeltA != null ? sexMeltA : meltClose);
                case 2: // 泣き
                default:
                    if (b && sexCryB != null) return sexCryB;
                    if (sexCryA != null) return sexCryA;
                    return sobClose;
            }
        }

        private String sexMoodCaption(int mood) {
            switch (mood) {
                case 0: return "こらえ";
                case 1: return "拒否";
                case 3: return "茫然";
                case 4: return "とろけ";
                case 2:
                default: return "……ん。";
            }
        }

        /** ピストン深さ＋感情ムード連動。犯し中は冷静顔を絶対に返さない */
        private Bitmap pistonReactionFace() {
            int mood = pickSexMood();
            boolean forced = forcedInsert || variant == 10 || isForcedInsert();
            float depth = -lastThrust;
            if (position == 1) {
                Bitmap rear = sexMoodFace(forced ? (mood == 4 ? 2 : mood) : mood, true);
                if (rear != null) return rear;
            }
            Bitmap face = sexMoodFace(mood, false);
            if (face != null) {
                // 奥突きの瞬間は同ムードの強い方へ寄せる
                if (depth > 0.55f && mood == 0 && sexEndureB != null) return sexEndureB;
                if (depth > 0.55f && mood == 2 && sexCryB != null) return sexCryB;
                // 体位変更中は白目強化をしない
                if (depth > 0.55f && mood == 3 && sexVacantB != null && !positionChanging()) return sexVacantB;
                return face;
            }
            if (forced) return sobClose;
            return meltClose != null ? meltClose : sobClose;
        }

        private Bitmap sexBodyBitmap(long elapsed) {
            int phase = sexBodyPhase(elapsed);
            if (gentleFinish() && (phase == 4 || phase == 5)) {
                // 外出しは少し引き、なか出し／イきは密着。どちらも泣き顔の重ね絵は使わない
                if (lastFinishMode == 3) return bodySoft != null ? bodySoft : bodyMissionary;
                if (phase == 5 && aftercare >= 1) return bodyAftercare != null ? bodyAftercare : bodyClimaxLove;
                return bodyClimaxLove != null ? bodyClimaxLove : bodyMissionary;
            }
            if (phase == 5) {
                // 事後も脱衣済みを維持
                if (lastFinishMode == 3) return undressLevel >= 2 ? bodyMissionaryDeep2 : bodyAftercare;
                if (lastFinishMode == 2) return (forcedInsert || traumatized) ? bodyClimaxForced : bodyClimaxLove;
                if (aftercare >= 1) return bodyAftercare;
                return (forcedInsert || traumatized) ? bodyClimaxForced : bodyAftercare;
            }
            if (phase == 4) {
                if (lastFinishMode == 3) return bodyMissionaryDeep2;
                return (forcedInsert || traumatized) ? bodyClimaxForced : bodyClimaxLove;
            }
            // 脱衣〜挿入〜ピストン：到達した脱衣度から戻さない
            if (lovingInsert || forcedInsert) {
                if (undressLevel >= 3 || phase >= 3) return undressedPistonFrame();
                return undressStickyFrame();
            }
            if (phase <= 2) return undressStickyFrame();
            return undressedPistonFrame();
        }

        private boolean preferBodyOverFace(long elapsed) {
            // 顔だけ別画像にしない。SEX中は全身／主観連番を主にする
            if (bodyUndress == null) return false;
            return sexBodyScene();
        }

        private void drawSexBody(Canvas canvas, Bitmap body, float width, float height, float shake,
                                 float motionY, float motionX, float thrust) {
            if (body == null) return;
            // ピストン中／体位変更中は主観連番（顔オーバーレイは使わない）
            if (undressLevel >= 3 && climaxMode == 1 && povSeqReady()
                    && (isPistonActive() || midPosPick)) {
                drawPovAnimBody(canvas, width, height, shake, motionY, motionX, thrust);
                return;
            }
            drawSexBodySingle(canvas, body, width, height, shake, motionY, motionX, thrust, 255);
        }

        /** 主観連番は常に1枚だけ。クロスフェードも上下スライドもしない（かぶり／ただの揺れ防止） */
        private void drawPovAnimBody(Canvas canvas, float width, float height, float shake,
                                     float motionY, float motionX, float thrust) {
            Bitmap[] seq = povSeqForPosition();
            if (!seqReady(seq)) return;
            int n = Math.min(POV_LEN, seq.length);
            int idx;
            if (positionChanging()) {
                // 体位変更中も静止禁止：浅い帯だけパラパラ（奥ズーム／白目構図は出さない）
                int hi = Math.min(5, n - 1);
                idx = ambientBandIndex(0, hi, forcedInsert || variant == 10 ? 320L : 380L);
                if (seq[idx] == null) idx = 0;
            } else {
                updatePovAnimPhase();
                idx = stickyPovIndex();
            }
            // 挿入中はキャンバスズーム禁止（拡大補間でぼやける）。動きはコマ内容のみ
            drawSexBodySingle(canvas, seq[idx], width, height, 0f, 0f, 0f, 0f, 255);
            postInvalidateOnAnimation();
        }

        private void drawSexBodySingle(Canvas canvas, Bitmap body, float width, float height, float shake,
                                       float motionY, float motionX, float thrust, int alpha) {
            if (body == null || alpha <= 0) return;
            // 体位変更時は縦を余裕持たせて「上下すんづまり」を防ぐ
            boolean settling = positionChanging();
            float maxBodyH = height * (settling ? 0.86f : 0.80f);
            float maxBodyW = width * (settling ? 0.96f : 0.94f);
            // アスペクト比を必ず維持（正方形潰し禁止）
            float aspect = body.getWidth() / (float) Math.max(1, body.getHeight());
            float bh = maxBodyH;
            float bw = bh * aspect;
            if (bw > maxBodyW) {
                bw = maxBodyW;
                bh = bw / aspect;
            }
            if (settling || (isPistonActive() && climaxMode == 1 && undressLevel >= 3)) {
                shake = 0f;
                motionY = 0f;
                motionX = 0f;
            }
            float left = (width - bw) * 0.5f + width * 0.006f * shake + width * motionX;
            // 上部に寄せすぎず、上下の余白を均等寄りに
            float top = settling
                    ? Math.max(height * 0.01f, (height * 0.82f - bh) * 0.35f)
                    : height * 0.02f + height * motionY;
            int il = Math.round(left), it = Math.round(top);
            int ir = il + Math.max(1, Math.round(bw));
            int ib = it + Math.max(1, Math.round(bh));
            destination.set(il, it, ir, ib);
            paint.setColorFilter(ink);
            paint.setAlpha(Math.max(0, Math.min(255, alpha)));
            // ニアレスト固定（FILTERバイリニア＝挿入中のブレに見える）
            paint.setFilterBitmap(false);
            paint.setAntiAlias(false);
            paint.setDither(false);
            canvas.drawBitmap(body, null, destination, paint);
            paint.setFilterBitmap(true);
            paint.setAntiAlias(true);
            paint.setColorFilter(null);
            paint.setAlpha(255);
        }

        private void drawSexAtmosphere(Canvas canvas, float width, float height) {
            // ピストン中は背景レイヤを足さない（かぶり・余計な帯に見える）
            if (isPistonActive()) return;
            if (!(lovingInsert || forcedInsert)) return;
            if (!(stage == 2 || stage == 3 || stage == 5 || stage == 7)) return;
            float heat = Math.max(sexHeat, roughLevel * 0.1f);
            int alpha = (int)(10 + heat * 18);
            paint.setColor(forcedInsert || traumatized
                    ? Color.argb(alpha, 160, 30, 50)
                    : Color.argb(alpha, 255, 90, 70));
            float edge = Math.max(4f, height * 0.02f);
            canvas.drawRect(0, 0, width, edge, paint);
            canvas.drawRect(0, height - edge, width, height, paint);
        }

        private void tickSexMotionDecay() {
            long now = SystemClock.uptimeMillis();
            long dt = lastMotionTickAt == 0 ? 16 : Math.max(8L, Math.min(50L, now - lastMotionTickAt));
            lastMotionTickAt = now;
            // フレームレートに依存しない減衰（約12fps換算でなめらか）
            float step = dt / 16f;
            if (impactFlash > 0f) impactFlash = Math.max(0f, impactFlash - 0.055f * step);
            if (hipBounce > 0f) hipBounce = Math.max(0f, hipBounce - 0.07f * step);
            if (breastBounce > 0f) breastBounce = Math.max(0f, breastBounce - 0.045f * step);
            updateAutoIntimacy(step);
            // 呼吸同期ズーム（喘ぎの山で寄る）
            float breathTarget = isPistonActive()
                    ? 0.35f + 0.4f * Math.max(0f, (float)Math.sin(now / (isForcedInsert() ? 220.0 : 320.0)))
                    : 0f;
            breathZoomPulse += (breathTarget - breathZoomPulse) * Math.min(0.25f, 0.08f * step);
            // 果て直後の短いリプレイ（揺れを残す）
            if (now < replayUntil && sexThisRound) {
                hipBounce = Math.max(hipBounce, 0.45f);
                breastBounce = Math.max(breastBounce, 0.55f);
                impactFlash = Math.max(impactFlash, 0.2f);
            }
            float targetHeat = 0f;
            if (isPistonActive() && sexPrepStep >= 3) targetHeat = 0.35f + roughLevel * 0.12f + Math.min(0.4f, pistonSpeed * 0.2f);
            else if (undressLevel >= 1 && (lovingInsert || forcedInsert)) targetHeat = 0.15f;
            sexHeat += (targetHeat - sexHeat) * Math.min(0.2f, 0.06f * step);
        }

        private void onThrustImpact() {
            impactFlash = Math.min(1f, 0.55f + roughLevel * 0.1f + (pistonSpeed > 1.4f ? 0.15f : 0f));
            hipBounce = 0.85f;
            thrustCount++;
            sexHeat = Math.min(1f, sexHeat + 0.06f);
            // 突きごとに表情バリエーションを揺さぶる
            if (thrustCount % 3 == 0) {
                sexMoodAt = 0;
                sexFaceAlt ^= 1;
            }
            if (thrustCount % 2 == 0) playMoanSe(isForcedInsert() ? 0.38f : 0.30f);
            else if (thrustCount % 5 == 0) playSe(seBreath, 0.25f);
            // 突きで胸の揺れ（密着しすぎてるときは弱め）＋左右非対称
            breastAsym = ((thrustCount & 1) == 0) ? 1f : -1f;
            float sens = 1f + roundIndex * 0.35f;
            if (intimacyDist < 0.7f || intimacyMode == 2) {
                breastBounce = Math.min(1f, (0.55f + Math.abs(lastThrust) * 0.35f + roughLevel * 0.08f) * sens);
                breastBounceUntil = SystemClock.uptimeMillis() + (long)(380 + pistonSpeed * 220);
            } else {
                breastBounce = Math.min(1f, 0.25f * sens);
            }
            if (intimacyMode == 2) {
                // 下死点寄りで揉みを強く
                float deep = Math.max(0f, -lastThrust);
                breastBounce = Math.min(1f, 0.7f + deep * 0.4f);
                breastBounceUntil = SystemClock.uptimeMillis() + 900;
                bodyDepthSlot = deep > 0.45f ? 2 : deep > 0.1f ? 1 : 0;
                bodyDepthAt = SystemClock.uptimeMillis();
            }
            // 5突きごとでも、声が空いている時だけ。短い喘ぎで途切れにくく
            if (thrustCount % 6 == 0 && speechBusyLeft() <= 0) {
                sayPri(pickReaction(forcedInsert || variant == 10
                        ? new String[]{
                            "……んぁあっ……！", "……やっ……深い……っ！", "……ん。",
                            "……ん。", "……はあっ……はあっ……！"
                        }
                        : new String[]{
                            "……んぁっ……！", "……そこ……いい……っ！", "……ん……もっと……！",
                            "……ん。", "……ん。"
                        }), PRI_MOAN);
            }
        }

        private void enterFinishMenu() {
            stage = 7;
            selection = 0;
            closeChoiceAt = SystemClock.uptimeMillis();
            say(forcedInsert || variant == 10
                    ? "……はっ……はっ……どこに、出す……つもり……？"
                    : "……ん……果て方、選んで……？");
            invalidate();
        }

        private void enterAfterglow() {
            stage = 5;
            selection = 0;
            aftercare = 0;
            afterglowUntil = SystemClock.uptimeMillis() + (keepSobbing() ? 45000 : 30000);
            // キスのみ余韻は甘いカウント。事後カウントは実際にSEXしたときだけ
            if (sexThisRound) {
                if (forcedInsert || (climaxMode != 0 && climaxMode != 4 && !lovingInsert)) roughClears++;
                else sweetClears++;
            } else if (climaxMode == 4 || climaxMode == 0) {
                sweetClears++;
            }
            saveProgress();
            say(afterglowLine());
            if (keepSobbing()) {
                voicePattern = 1;
                voiceStreak = 0;
                removeCallbacks(moanTick);
                removeCallbacks(breathTick);
                removeCallbacks(cryTick);
                postDelayed(cryTick, 500);
                postDelayed(breathTick, 900);
                postDelayed(moanTick, 1600);
                playSe(seSob, 0.55f);
            } else {
                playSe(seBreath, 0.35f);
            }
            removeCallbacks(seGapTick);
            postDelayed(seGapTick, 1000);
            invalidate();
        }

        private void enterEnding() {
            stopSpeech();
            removeCallbacks(moanTick);
            removeCallbacks(breathTick);
            removeCallbacks(cryTick);
            removeCallbacks(seGapTick);
            stage = 8;
            selection = 0;
            saveProgress();
            say(endingLine());
            invalidate();
        }

        /** 0いちゃいちゃ / 1依存 / 2傷ついたまま */
        private int endingKind() {
            if ((traumatized && aftercare == 3) || careMood == 3 || roughClears > sweetClears + 1)
                return 2;
            if (traumatized && aftercare == 0 && roughClears >= sweetClears)
                return 2;
            if (!traumatized && (sweetClears >= 2 || (routeFilter == 1 && lovingInsert)) && roughClears <= sweetClears)
                return 0;
            if (roundIndex >= 2 || flutter >= 4 || ecstasy || sweetClears + roughClears >= 3)
                return 1;
            if (forcedInsert && aftercare >= 1) return 1;
            return sweetClears >= roughClears ? 0 : 1;
        }

        private String endingLine() {
            int kind = endingKind();
            if (kind == 2) {
                return pickReaction(new String[]{
                    "……ん。" + you() + "……ん。",
                    "……ん。",
                    "……ん。"
                });
            }
            if (kind == 1) {
                if (forcedInsert && aftercare == 1)
                    return "……ん。";
                if (forcedInsert && aftercare == 2)
                    return "……キス、してくれるなら……今日は、これで……いい。……次も、最初から側にいて。";
                return pickReaction(new String[]{
                    "……ん……もう、" + you() + "無しだと……落ち着かない。……また、熱くして。……依存、してるかも。",
                    "……ふふ。終わりなのに……まだ、欲しがってる。……またすぐ、来て。",
                    "……ん……余韻が残ってる。……また、会いたい。"
                });
            }
            return pickReaction(new String[]{
                "……ん……" + you() + "と、いちゃいちゃしてると……安心する。……また、ゆっくり、して。",
                "……ふふ。今日は、やさしく終われた。……また、くっついて、キスして。",
                "……ん……好き。……怖くない。……また、いちゃいちゃしよ。"
            });
        }

        private String afterglowLine() {
            // キスだけの余韻（前回の中出し記録を引きずらない）
            if (!sexThisRound) {
                if (variant == 10) return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ん。"
                });
                if (variant <= 1) return pickReaction(new String[]{
                    "……ん……軽いキス、なのに……余韻、ある……。",
                    "……ふふ……唇、まだあたたかい……。",
                    "……ん……もっと、したくなっちゃう……。"
                });
                if (climaxMode == 4 || variant == 2) return pickReaction(new String[]{
                    "……キスだけ、なのに……こんな顔……させて。……ずるい。",
                    "……ん……長く、されて……頭、ぼーっとする……。",
                    "……唇、離したくない……まだ、くっついてたい……。"
                });
                return pickReaction(new String[]{
                    "……ん……まだ、唇もどきどきも、熱い……。",
                    "……ふふ……キスの余韻……残ってる……。",
                    "……ん……まだ、唇が熱い……。"
                });
            }
            if (forcedInsert || (variant == 10 && climaxMode != 0 && climaxMode != 4)) {
                if (lastFinishMode == 1) return pickReaction(new String[]{
                    "……ん。" + you() + "……ん。",
                    "……ん。",
                    "……ん。"
                });
                if (lastFinishMode == 3) return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ん。"
                });
                if (lastFinishMode == 2) return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ん。" + you() + "、側にいて……。"
                });
                return "……ん。" + you() + "……ん。";
            }
            if (lastFinishMode == 3) return pickReaction(new String[]{
                "……外、に……出てる……熱い……。ふふ、顔、近い……。",
                "……ん……外なのに、近い……見てて……恥ずかしい……。",
                "……ん。"
            });
            if (lastFinishMode == 1) return pickReaction(new String[]{
                "……ん。" + you() + "と、くっついてたい……。",
                "……ん。",
                "……んぁ……出されたあとなのに……幸せ……。"
            });
            if (lastFinishMode == 2) return pickReaction(new String[]{
                "……ん。",
                "……だめ……こらえ、負けた……ふふ、見て……。",
                "……ん。"
            });
            if (lovingInsert || variant == 11) return "……ん……余韻、まだある……。" + you() + "と、くっついてたい……。";
            return "……ん……まだ、熱い……。";
        }

        private void applyAftercare(int kind) {
            aftercare = kind;
            careMood = kind;
            traumatized = true;
            selection = 0;
            if (kind == 1) {
                voicePattern = 1;
                // ケアで泣きから怯え／回復へ早めに進める
                if (traumaPhase <= 1) {
                    traumaPhase = 1;
                    traumaPhaseAt = SystemClock.uptimeMillis() + 5000L;
                }
                beginTraumaHeal(8000L);
                say(pickReaction(new String[]{
                    "……ん。",
                    "……なで……て……うぅ……涙、止まる……温かい……。",
                    "……頭、なでられると……こわばりが、ほどける……もう少しで……怯えだけ……。"
                }));
                playSe(seBreath, 0.4f);
            } else if (kind == 2) {
                voicePattern = 1;
                if (traumaPhase <= 1) {
                    traumaPhase = 1;
                    traumaPhaseAt = SystemClock.uptimeMillis() + 4000L;
                }
                beginTraumaHeal(6000L);
                say(pickReaction(new String[]{
                    "……ちゅっ……ん……キス、されて……涙、残ってる……でも、少し楽……。",
                    "……ん。",
                    "……ちゅっ……宥めキス……ずるい……でも、ほしい……落ち着ける……。"
                }));
                playSe(seHeart, 0.45f);
            } else {
                voicePattern = 4;
                traumaHealPending = false;
                traumaHealAt = 0;
                // 放置：泣きを長引かせるが、永久にはしない
                if (traumaPhase <= 1) {
                    traumaPhase = 1;
                    scheduleTraumaPhase(SystemClock.uptimeMillis());
                    traumaPhaseAt = SystemClock.uptimeMillis() + traumaPhaseDurationMs(1) + 8000L;
                }
                say(pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ん。"
                }));
                playSe(seSob, 0.6f);
                postDelayed(cryTick, 300);
            }
            saveProgress();
            invalidate();
        }

        private void startRoundTwo(boolean rough) {
            say(kissEndLine());
            cancel();
        }

        private String outsideLine() {
            if (forcedInsert || variant == 10) return pickReaction(new String[]{
                "……やっ……外、に……出されて……んぁっ……！　顔、に……熱い……っ！",
                "……ん。",
                "……ん。"
            });
            return pickReaction(new String[]{
                "……ん。",
                "……ん……外……恥ずかしい……見てて……っ！",
                "……ん。"
            });
        }

        private String kissEndLine() {
            return pickReaction(new String[]{
                "……ふふ。今日は、キスだけで……おしまい。……でも、また、して。",
                "……ん……キス止め……焦らすの、上手。……また、続きして。",
                "……ちゅっ……終わり？　……まだ、足りないかも……ふふ。"
            });
        }

        void select() {
            if (showTutorial) {
                showTutorial = false;
                saveProgress();
                say("つるで種類を送って、決定ではじめてね。");
                invalidate();
                return;
            }
            if (stage == 0) {
                if (isLocked()) {
                    int v = menuVariant();
                    say(v == 9 ? "ドキドキMAXまで上げると、濃密な息合わせができるよ。解放進捗" + progressLevel() + "/5。"
                            : "ドキドキ" + unlockLevelFor(v) + "で解放。進捗" + progressLevel() + "/5（いまの熱さ" + flutter + "）。");
                    return;
                }
                variant = menuVariant();
                stage = 1;
                selection = 0;
                extensions = 0;
                climaxMode = 0;
                position = 0;
                forcedInsert = false;
                lovingInsert = false;
                sexThisRound = false; // 新しいキスは事後扱いしない
                say(inviteLine());
            } else if (stage == 1 && selection == 0) {
                stopSpeech();
                leavingClose = false;
                climaxMode = 0;
                forcedInsert = false;
                lovingInsert = false;
                sexThisRound = false;
                // variant 10＝いきなり犯す：キスを省略して体位→押さえつけへ
                if (variant == 6 || variant == 7 || variant == 10 || variant == 11) {
                    say("この版は、キスだけ。");
                    stage = 0;
                    return;
                }
                stage = 2;
                started = SystemClock.uptimeMillis();
                Log.i(TAG, "Animation started variant=" + variant + " layoutUI=" + (int)(getHeight() * .88f)
                        + " bodyMax=" + (int)(getHeight() * .76f));
                String whisper = whisper();
                if (whisper != null) postDelayed(() -> { if (stage == 2 && climaxMode == 0) say(whisper); }, variant == 2 ? 1600 : variant == 11 ? 1400 : 1100);
                if (variant == 7) {
                    postDelayed(() -> { if (stage == 2 && climaxMode == 0) say("……えっ……ま、待っ……んっ。"); }, 400);
                    postDelayed(() -> { if (stage == 2 && climaxMode == 0) say("……ん。"); }, 1800);
                    postDelayed(() -> { if (stage == 2 && climaxMode == 0) say("……ん。"); }, 3200);
                }
                if (variant == 11) {
                    postDelayed(() -> { if (stage == 2 && climaxMode == 0) say("……ん……寄られて……目、見られてる……。"); }, 900);
                    postDelayed(() -> { if (stage == 2 && climaxMode == 0) say("……ゆっくり……されてる……離されない……。"); }, 2400);
                }
                startAudioLoops();
            } else if (stage == 2 && (lovingInsert || forcedInsert) && climaxMode == 1 && !leavingClose) {
                applyThrustCmd();
            } else if (stage == 2 && canMidFinish()) {
                beginClimax(2, midFinishLine());
            } else if (stage == 4) {
                String[] menu = closeMenu();
                int index = Math.max(0, Math.min(menu.length - 1, selection));
                String choice = menu[index];
                // 強弱はキス再開禁止。stage4のまま強度だけ変える
                if ("強くする".equals(choice) || "弱くする".equals(choice)) {
                    applyKissIntensity(!"弱くする".equals(choice));
                    return;
                }
                if (isInsertChoice(choice)) {
                    leavingClose = true;
                    climaxMode = 4;
                    stopKissAudioLoops();
                    say(kissEndLine());
                    stage = 3;
                    invalidate();
                    return;
                }
                // いちゃいちゃは「続ける」で挿入に飛ばさない。挿入は明示コマンドのみ
                // 強弱は上で return 済み。未知コマンドでもキス再開させない
                if (!isContinueChoice(choice) && !"離れる".equals(choice)) {
                    Log.w(TAG, "Hold ignore unknown choice=" + choice);
                    invalidate();
                    return;
                }
                leavingClose = "離れる".equals(choice);
                if (isContinueChoice(choice)) leavingClose = false;
                else if ("離れる".equals(choice)) {
                    leavingClose = true;
                    climaxMode = 4; // キスで終わる
                    stopKissAudioLoops(); // 離れたのにキス喘ぎが続くのを止める
                }
                long closeElapsed = (long)(approachOf(variant) + holdOf(variant));
                // 続ける＝寄りの延長（再開に見える）。強弱とは別コマンド
                started = SystemClock.uptimeMillis() - (leavingClose ? closeElapsed : extendResumeOf(variant));
                stage = 2;
                if (!leavingClose) {
                    extensions++;
                    startAudioLoops();
                    say(continueLine());
                } else if (climaxMode == 4) {
                    say(kissEndLine());
                }
            } else if (stage == 6) {
                if (midPosPick || ((lovingInsert || forcedInsert) && climaxMode == 1 && sexPrepStep >= 3 && !pendingForcedAssault)) {
                    applyMidPosition(selection);
                } else if (pendingForcedAssault) {
                    position = Math.max(0, Math.min(4, selection));
                    pendingForcedAssault = false;
                    variant = 10;
                    beginForcedInsert();
                } else {
                    position = Math.max(0, Math.min(4, selection));
                    beginLovingInsert();
                }
            } else if (stage == 7) {
                String[] menu = finishMenu();
                int index = Math.max(0, Math.min(menu.length - 1, selection));
                String choice = menu[index];
                if ("……ん。".equals(choice)) beginClimax(1, isForcedInsert() || variant == 10 ? forcedInsertLine() : lovingInsertLine());
                else if ("……ん。".equals(choice)) beginClimax(3, outsideLine());
                else if ("……ん。".equals(choice)) beginClimax(2, midFinishLine());
                else beginClimax(4, kissEndLine());
            } else if (stage == 5) {
                String[] menu = afterglowMenu();
                int index = Math.max(0, Math.min(menu.length - 1, selection));
                String choice = menu[index];
                if ("なでる".equals(choice)) applyAftercare(1);
                else if ("キスで宥める".equals(choice)) applyAftercare(2);
                else if ("放置する".equals(choice)) applyAftercare(3);
                else if ("優しく戻す".equals(choice)) softResetToSweet();
                else if ("……ん。".equals(choice) || "……ん。".equals(choice)) startRoundTwo(true);
                else if ("……ん。".equals(choice) || "……ん。".equals(choice)) startRoundTwo(false);
                else if ("エンディング".equals(choice)) enterEnding();
                else cancel();
            } else if (stage == 8) {
                cancel();
            } else if (stage == 1 || stage == 3) {
                if (stage == 3) enterAfterglow();
                else cancel();
            }
            invalidate();
        }

        private long extendResumeOf(int v) {
            switch (v) {
                case 6: return 2200;
                case 7: return 2100;
                case 5: return 2500;
                case 8: return 2000;
                case 9: return 2800;
                case 10: return 2300;
                case 11: return 2600;
                default: return 950;
            }
        }

        boolean cancel() {
            boolean wasOpen = stage != 0 || showTutorial;
            if (showTutorial) {
                showTutorial = false;
                saveProgress();
                invalidate();
                return true;
            }
            stopSpeech();
            removeCallbacks(moanTick);
            removeCallbacks(breathTick);
            removeCallbacks(cryTick);
            removeCallbacks(seGapTick);
            extensions = 0;
            climaxMode = 0;
            position = 0;
            // ケア済みなら aftercare を消しても回復待ちは残す（ずっと泣き固定を防ぐ）
            boolean cared = aftercare == 1 || aftercare == 2 || traumaHealPending;
            if (cared) beginTraumaHeal(Math.max(6000L, traumaHealAt > 0
                    ? traumaHealAt - SystemClock.uptimeMillis() : 8000L));
            aftercare = 0;
            endure = 100;
            refuse = 100;
            thrustCmd = 0;
            sexPrepStep = 0;
            undressLevel = 0;
            roughLevel = 0;
            midPosPick = false;
            pendingForcedAssault = false;
            thrustPoseBias = 0;
            positionSettleUntil = 0;
            idleWaitSlot = 0;
            idleWaitDir = 1;
            idleWaitPattern = 0;
            idleWaitPatternUntil = 0;
            idleCryBurstUntil = 0;
            endureWarnLevel = 0;
            thrustCount = 0;
            bodyDepthSlot = 0;
            impactFlash = 0f;
            hipBounce = 0f;
            sexHeat = 0f;
            lastThrust = 0f;
            sexMoodSticky = 0;
            sexFaceAlt = 0;
            sexMoodAt = 0;
            intimacyMode = 0;
            intimacyLocked = false;
            intimacyDist = 0f;
            breastBounce = 0f;
            breastAsym = 1f;
            breastBounceUntil = 0;
            hugInertiaUntil = 0;
            replayUntil = 0;
            povSlowMoUntil = 0;
            breathZoomPulse = 0f;
            povCycleDir = 1;
            lastPovSlot = -1;
            flipMotionKind = 0;
            flipMotionUntil = 0;
            flipMotionLeft = 0;
            kissLipBeat = 0;
            preferBodySticky = true;
            bodyFaceHoldUntil = 0;
            lastMotionTickAt = 0;
            pistonStartedAt = 0;
            prepStepAt = 0;
            pistonSpeed = 1f;
            // roundIndex はセッション感度として残す（メニューで徐々にクール）
            forcedInsert = false;
            lovingInsert = false;
            sexThisRound = false;
            // traumatized は残す：メニューでも泣き顔のまま
            stage = 0;
            lastCoolAt = SystemClock.uptimeMillis();
            selection = wasOpen ? Math.max(0, Math.min(styleOrder.length - 1, menuIndexOf(variant))) : selection;
            saveProgress();
            invalidate();
            return wasOpen;
        }

        @Override public boolean onTouchEvent(android.view.MotionEvent event) {
            int action = event.getAction();
            // セックス中／長いキスホールド中：画面上下で強弱
            boolean intensitySwipe = !leavingClose && (
                    ((lovingInsert || forcedInsert) && climaxMode == 1 && stage == 2 && sexPrepStep >= 3)
                    || (stage == 4 && climaxMode == 0 && (variant == 2 || isDeepVariant())));
            if (intensitySwipe) {
                if (action == MotionEvent.ACTION_DOWN) {
                    touchY0 = event.getY();
                    return true;
                }
                if (action == MotionEvent.ACTION_MOVE && touchY0 >= 0) {
                    float dy = touchY0 - event.getY();
                    if (Math.abs(dy) > getHeight() * .04f) {
                        nudgePistonSpeed(dy > 0 ? 0.12f : -0.12f);
                        touchY0 = event.getY();
                    }
                    return true;
                }
                if (action == MotionEvent.ACTION_UP) {
                    if (event.getY() >= getHeight() * UI_BAND) {
                        boolean left = event.getX() < getWidth() / 2f;
                        if (left) move(1);
                        else performClick();
                    } else if (touchY0 >= 0) {
                        nudgePistonSpeed(event.getY() < getHeight() * .5f ? 0.18f : -0.18f);
                    }
                    touchY0 = -1;
                    return true;
                }
            }
            if (action == MotionEvent.ACTION_UP) {
                if (showTutorial) {
                    performClick();
                    return true;
                }
                if (stage == 2) {
                    // 挿入コマンド中のみ下部帯で決定。キス寄り中はタップ無効
                    if ((lovingInsert || forcedInsert) && climaxMode == 1 && event.getY() >= getHeight() * UI_BAND) {
                        performClick();
                        return true;
                    }
                    return true;
                }
                if (event.getY() < getHeight() * UI_BAND) return true;
                boolean left = event.getX() < getWidth() / 2f;
                if (stage == 0 && left) {
                    move(1);
                    return true;
                }
                if (stage == 1) selection = left ? 0 : 1;
                if (stage == 4 || stage == 5 || stage == 6 || stage == 7) {
                    String[] menu = stage == 5 ? afterglowMenu() : stage == 6 ? positionMenu() : stage == 7 ? finishMenu() : closeMenu();
                    if (menu.length > 2) {
                        if (left) {
                            move(-1);
                            return true;
                        }
                        performClick();
                        return true;
                    }
                    selection = left ? 0 : 1;
                    performClick();
                    return true;
                }
                performClick();
            }
            return true;
        }

        @Override public boolean performClick() { super.performClick(); select(); return true; }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.drawColor(Color.BLACK);
            float width = getWidth(), height = getHeight();
            if (width <= 0 || height <= 0) return;
            long elapsed = SystemClock.uptimeMillis() - started;
            boolean strong = variant == 1;
            float approach = approachOf(variant);
            float hold = holdOf(variant);
            if ((lovingInsert || forcedInsert) && climaxMode == 1 && !leavingClose) {
                // 脱衣中は進めず、ピストン中は長めに動かしつつ終了はコマンド待ち
                hold += sexPrepStep < 3 ? 999999f : 20000f;
            } else if (isForcedInsert()) hold += 1800f;
            else if (isLovingInsert()) hold += 1600f;
            else if (climaxMode == 1) hold += 900f;
            float retreat = retreatOf(variant);
            if (climaxMode != 0 && leavingClose)
                retreat = Math.max(retreat, isForcedInsert() ? 2400 : isLovingInsert() ? 2000 : climaxMode >= 3 ? 1500 : 1600);

            // 長いキス／深い系：ピーク到達でコマンド待ち（タイムアウトなし）
            if (climaxMode == 0 && (variant == 2 || isDeepVariant()) && stage == 2 && !leavingClose) {
                float baseHold = holdOf(variant);
                if (elapsed >= approach + baseHold) enterHoldChoice();
            }
            // 旧タイムアウト自動離脱は無効
            if (stage == 2 && elapsed >= approach + hold + retreat) {
                if (holdUntilCommand()) {
                    // ピーク姿勢のまま継続（800msに巻き戻すと shift が跳ねて動きが壊れる）
                    float sustain = approach + holdOf(variant);
                    started = SystemClock.uptimeMillis() - (long) sustain;
                    elapsed = (long) sustain;
                } else {
                    stage = 3;
                    flutter = Math.min(5, flutter + (climaxMode != 0 ? 2 : 1));
                    if (flutter >= 5) ecstasy = true;
                    unlockPeak = Math.max(unlockPeak, flutter);
                    saveProgress();
                    Log.i(TAG, "Animation completed variant=" + variant + " climax=" + climaxMode);
                    final int finishedMode = climaxMode;
                    post(() -> { if (stage == 3) say(reactionFor(finishedMode)); });
                    if (keepSobbing()) {
                        voicePattern = 1;
                        voiceStreak = 0;
                        removeCallbacks(cryTick);
                        removeCallbacks(breathTick);
                        removeCallbacks(moanTick);
                        postDelayed(cryTick, 400);
                        postDelayed(breathTick, 700);
                        postDelayed(moanTick, 1400);
                        postDelayed(() -> { if (stage == 3) enterAfterglow(); }, 4200);
                    } else if (finishedMode != 0) {
                        postDelayed(() -> { if (stage == 3) enterAfterglow(); }, 2800);
                    }
                }
            }
            // 余韻はメニュー選択待ち（自動で落とさない）

            float zoom = 1, angle = 0, closed = 0, breath = 0, flinch = 0, sway = 0, struggleX = 0, refuseShake = 0, eyeYBump = 0, pistonY = 0, pistonX = 0;
            if (stage == 2 || stage == 4 || stage == 7) {
                if (stage == 4 || stage == 7) elapsed = (long)(approach + holdOf(variant));
                float progress = ease(elapsed / approach);
                float release = ease((elapsed - approach - hold) / retreat);
                float shift = ease((elapsed - approach) / hold);
                // キスホールド中：強弱で寄り脈動（キス再開＝started巻き戻しはしない）
                if (stage == 4 && climaxMode == 0 && !leavingClose) {
                    float spd = Math.max(0.55f, Math.min(1.85f, pistonSpeed));
                    long pulseMs = Math.max(280L, (long)(720 / spd));
                    double pulseT = SystemClock.uptimeMillis() % pulseMs;
                    float pulse = (float)Math.sin(pulseT * Math.PI / (pulseMs / 2f));
                    zoom += (.018f + .028f * (spd - 0.55f)) * Math.abs(pulse);
                    angle += (0.6f + 1.4f * (spd - 0.55f)) * pulse;
                    breath += pulse * (0.35f + 0.4f * spd);
                    postInvalidateOnAnimation();
                }
                int arc = resistArcPhase(elapsed);
                // アークに沿って抵抗量を落とす（驚き→抵抗→押し負け→苦痛→あきらめ）
                float resist = 0f;
                if (variant == 10 || isForcedInsert()) {
                    if (arc <= 1) resist = .95f;
                    else if (arc == 2) resist = .7f;
                    else if (arc == 3) resist = .45f;
                    else resist = .18f;
                }
                float heatAmp = .65f + .045f * heat() + (isForcedInsert() ? .25f : 0f);
                float forwardPulse = (strong || variant == 6 || variant == 7 || variant == 10 || climaxMode != 0) ? (float)Math.sin(Math.PI * shift) : 0;
                zoom += (variant == 0 ? .85f : variant == 6 ? 1.55f : variant == 7 || variant == 10 ? 1.62f : strong ? 1.45f : variant == 5 ? 1.38f : variant == 8 ? (extensions == 0 ? 1.02f : 1.48f) : variant == 9 ? 1.42f : 1.22f) * progress * (1 - release);
                if (isDeepVariant()) zoom += (.10f + (variant == 10 ? .06f : 0f)) * Math.min(extensions, 4) * progress * (1 - release);
                zoom += (.15f + (variant == 10 ? .08f : 0f)) * forwardPulse * heatAmp;
                if (climaxMode != 0) {
                    long wavePeriod = isForcedInsert() ? 300 : isLovingInsert() ? 520 : (climaxMode == 1 ? 380 : 440);
                    double climaxWave = SystemClock.uptimeMillis() % wavePeriod;
                    float surge = (float)Math.pow(Math.max(0, Math.sin(climaxWave * Math.PI / (wavePeriod / 2f))), 2);
                    zoom += (.18f + .08f * climaxMode + .02f * heat() + (isForcedInsert() ? .14f : isLovingInsert() ? .06f : 0f)) * surge * (1 - release * .25f);
                    angle += (4.8f + heat() * .2f + (isForcedInsert() ? 3.5f : isLovingInsert() ? 1.2f : 0f)) * surge * (1 - release);
                    if (isForcedInsert()) {
                        double struggle = SystemClock.uptimeMillis() % 240;
                        float thrash = (float)Math.sin(struggle * Math.PI / 120);
                        angle += 5.5f * thrash * resist * (1 - release);
                        zoom += .045f * Math.abs(thrash) * (1 - release);
                        struggleX = thrash * resist;
                    }
                }
                // 体位別ピストン：正常位=縦、後背位=斜め深く、座位=擦る（速度は画面上下）
                if (isPistonActive() && climaxMode == 1) {
                    boolean loving = isLovingInsert();
                    float spd = Math.max(0.55f, Math.min(1.85f, pistonSpeed));
                    // 周期をやや長くし、パラパラコマが読めるテンポに合わせる
                    long base = position == 2 ? (loving ? 900 : 640)
                            : position == 1 ? (loving ? 640 : (isForcedInsert() ? 340 : 460))
                            : (loving ? 720 : (isForcedInsert() ? 380 : 540));
                    base = Math.max(240L, base - roughLevel * 22L);
                    long period = Math.max(260L, (long)(base / spd));
                    // 乱暴時の周期ブレはゆっくり（高速%変化はコマ飛び＝フラッシュ）
                    if (roughLevel >= 2) period += (int)(Math.sin(SystemClock.uptimeMillis() / 480.0) * 10);
                    // 動作パターンに合わせて周期も変える（ワンパターン感を減らす）
                    if (flipMotionKind == 3) period = (long)(period * 1.55f);
                    else if (flipMotionKind == 5) period = (long)(period * 1.35f);
                    else if (flipMotionKind == 4) period = Math.max(220L, (long)(period * 0.82f));
                    else if (flipMotionKind == 2) period = (long)(period * 1.12f);
                    else if (flipMotionKind == 1) period = (long)(period * 1.08f);
                    // 主観連番が主役。平行移動は補助（振りすぎない）
                    // 正常位=寝かされ縦揺れ強め／後背=斜め／座位=擦り
                    // 顔モード用の補助値のみ。全身描画では上下スライドに使わない
                    float amp = position == 2 ? (loving ? .02f : .03f)
                            : position == 1 ? (loving ? .025f : .04f)
                            : (loving ? .02f : .035f);
                    amp *= 0.8f + 0.1f * spd;
                    double pt = SystemClock.uptimeMillis() % period;
                    // 下死点寄りを長く感じる非対称サイン＋二次バウンス
                    float raw = (float)Math.sin(pt * Math.PI / (period / 2f));
                    float thrust = raw > 0 ? raw : raw * 1.45f;
                    float bounce = (float)Math.sin(Math.max(0, -thrust) * Math.PI) * 0.22f;
                    thrust -= bounce * (loving ? 0.35f : 0.55f);
                    float damp = (1 - release * .3f);
                    if (position == 1) {
                        pistonY = thrust * amp * .95f * damp;
                        pistonX = thrust * amp * .75f * damp;
                        angle += thrust * (loving ? 3.2f : 6.2f + roughLevel);
                        zoom += (.05f + Math.max(0f, -thrust) * .04f) * damp;
                        eyeYBump += Math.max(0f, -thrust) * .012f;
                    } else if (position == 2) {
                        pistonY = thrust * amp * .45f * damp;
                        pistonX = (float)Math.sin(pt * Math.PI / (period / 2f)) * amp * .95f * damp;
                        angle += thrust * (loving ? 1.2f : 2.4f + roughLevel * 0.4f);
                        double grind = SystemClock.uptimeMillis() % 700;
                        angle += 1.4f * (float)Math.sin(grind * Math.PI / 350) * damp;
                        zoom += (.07f + Math.abs(thrust) * .03f) * damp;
                        sway += pistonX * 0.5f;
                    } else {
                        pistonY = thrust * amp * damp;
                        pistonX = thrust * amp * (loving ? .08f : .16f + roughLevel * .04f) * damp
                                * (float)Math.sin(SystemClock.uptimeMillis() / 180.0);
                        angle += thrust * (loving ? 1.8f : 3.8f + roughLevel * 0.5f);
                        double grind = SystemClock.uptimeMillis() % (loving ? 820 : 520);
                        angle += (loving ? 1.0f : 1.6f) * (float)Math.sin(grind * Math.PI / (loving ? 410 : 260)) * damp;
                        zoom += Math.max(0f, -thrust) * .05f * damp;
                    }
                    zoom += Math.abs(thrust) * (loving ? .045f : .085f) * damp + impactFlash * .03f;
                    angle += hipBounce * (forcedInsert ? 2.2f : 1.1f);
                    // こらえゲージ：速いほど削れる。0でイってしまう
                    boolean bottom = thrust < -0.55f;
                    if (bottom && !thrustDown) {
                        thrustDown = true;
                        onThrustImpact();
                        float sens = 1f + roundIndex * 0.4f;
                        int drain = Math.round((2.2f * spd + (isForcedInsert() ? 2f : 0.8f) + (position == 1 ? 1f : 0f) + roughLevel * 0.9f) * sens);
                        int endureBefore = endure;
                        endure = Math.max(0, endure - drain);
                        checkEndureVoice(endureBefore, endure);
                        if (forcedInsert || variant == 10) {
                            refuse = Math.max(0, refuse - Math.round(3f * spd + (spd > 1.3f ? 4 : 1) + roughLevel));
                            if (refuse <= 20) voicePattern = 4;
                            else if (refuse <= 45) voicePattern = 1;
                            else if (spd > 1.35f || roughLevel >= 2) voicePattern = 3;
                        }
                        playSe(seThrust, isForcedInsert() ? 0.55f + roughLevel * 0.05f : 0.35f);
                        // こらえ切れても勝手に終わらない。反応を変えて続行（果てるはコマンド）
                        if (endure <= 28 && endure > 0) {
                            // こらえ低下＝果て前スローパラパラ
                            povSlowMoUntil = Math.max(povSlowMoUntil, SystemClock.uptimeMillis() + 900);
                        }
                        if (endure <= 0 && !leavingClose) {
                            voicePattern = 4;
                            endure = Math.max(18, 32 - roughLevel * 4);
                            endureWarnLevel = 0;
                            povSlowMoUntil = SystemClock.uptimeMillis() + 1600;
                            if (speechBusyLeft() <= 0) {
                                sayPri(pickReaction(forcedInsert || variant == 10
                                        ? new String[]{
                                            "……ん。",
                                            "……ん。",
                                            "……ん。"
                                        }
                                        : new String[]{
                                            "……ん。",
                                            "……ん。",
                                            "……んぁっ……果てるなら……コマンド、して……っ！"
                                        }), PRI_MOAN);
                            }
                        }
                    } else if (thrust > 0.2f) {
                        thrustDown = false;
                    }
                    lastThrust = thrust;
                } else if (variant == 11 && stage == 2 && !leavingClose) {
                    // いちゃいちゃキス中は腰振りなし。唇パラパラ用に位相だけ進める
                    lastThrust = 0;
                    // 疑似位相：唇コマが往復するようにゆっくり振る
                    povAnimPhase = 0.5f + 0.5f * (float)Math.sin(SystemClock.uptimeMillis() / 520.0);
                }
                // 姿勢角。ピストン中は加算（上書きすると腰振り回転が消えて動きがおかしくなる）
                float postureAng = (variant == 3 ? -5 + 10 * shift : variant == 5 ? -6 + 11 * shift : variant == 6 ? 10 - 18 * shift : variant == 7 || variant == 10 ? -12 + 20 * shift : variant == 8 ? -4 + 8 * shift : variant == 9 ? -3 + 6 * shift : (strong ? 8 - 15 * shift : -2)) * progress * (1 - release);
                if (isPistonActive() && climaxMode == 1) angle += postureAng * 0.35f;
                else angle = postureAng;
                if (variant == 2) {
                    double t = (SystemClock.uptimeMillis() % 3200) * Math.PI / 1600;
                    float motion = (float)Math.sin(t) * progress * (1 - release);
                    zoom += .30f * progress * (1 - release) + .035f * motion;
                    angle += 2.4f * motion;
                }
                // Shared sway / heartbeat variety — 激しさで振幅と周期を変える
                double swayPeriod = climaxMode != 0 ? 1400 : variant == 10 ? 1800 : 2600;
                double swayT = SystemClock.uptimeMillis() % (long)swayPeriod;
                sway = (float)Math.sin(swayT * Math.PI / (swayPeriod / 2)) * progress * (1 - release) * heatAmp;
                angle += (variant == 10 ? 2.8f : variant == 9 ? 1.8f : variant == 3 ? 2.6f : 1.2f) * sway;
                zoom += .012f * Math.abs(sway) * heatAmp;
                if (flutter >= 2 || ecstasy || climaxMode != 0 || variant == 10) {
                    long hbPeriod = climaxMode != 0 ? 520 : ecstasy || variant == 10 ? 640 : flutter >= 4 ? 780 : 980;
                    double hb = SystemClock.uptimeMillis() % hbPeriod;
                    float beat = (float)Math.pow(Math.max(0, Math.sin(hb * Math.PI / (hbPeriod / 2f))), 3);
                    zoom += (.01f + .025f * (heat() / 10f)) * beat * Math.max(progress, .2f);
                    angle += (1.1f + heat() * .08f) * beat * sway;
                }
                boolean rough = roughKiss() || (ecstasy && isDeepVariant()) || heat() >= 7;
                double breathPeriod = variant == 9 ? Math.max(1100, 3400 - 520 * extensions - flutter * 80)
                        : variant == 10 ? Math.max(900, 2400 - 280 * (1.2f - resist) - extensions * 120)
                        : rough ? Math.max(1000, 1600 - heat() * 40) : Math.max(1800, 3400 - flutter * 200);
                double breathT = SystemClock.uptimeMillis() % (long)breathPeriod;
                breath = (float)Math.sin(breathT * Math.PI / (breathPeriod / 2)) * progress * (1 - release);
                if (rough) breath = breath * Math.abs(breath) * (1.55f + heat() * .04f);
                if (variant == 10) breath *= .95f + .65f * (1.1f - resist * .5f);
                zoom += (variant == 9 ? .038f : rough ? .042f : isDeepVariant() ? .024f : .014f) * breath * heatAmp;
                angle += .75f * breath * heatAmp;
                if (isDeepVariant() || ecstasy || climaxMode != 0 || heat() >= 5) {
                    double tremorT = SystemClock.uptimeMillis() % (climaxMode != 0 ? 140 : variant == 10 ? 200 : 300);
                    float tremor = (float)Math.sin(tremorT * Math.PI / (climaxMode != 0 ? 70 : variant == 10 ? 100 : 150)) * progress * (1 - release);
                    zoom += (.005f + (climaxMode != 0 ? .016f : variant == 10 ? .01f : 0)) * tremor * heatAmp;
                    angle += (.3f + resist * 1.1f + heat() * .04f) * tremor;
                }
                if (variant == 6 || variant == 10 || climaxMode != 0) {
                    float lunge = (float)Math.sin(Math.PI * Math.min(1, shift * 1.35f));
                    zoom += (.10f + (variant == 10 ? .08f : 0f) + (climaxMode != 0 ? .12f : 0f)) * lunge * progress * (1 - release);
                }
                if (variant == 6 || variant == 7 || variant == 10 || climaxMode != 0 || (variant == 9 && ecstasy)) {
                    long dpPeriod = climaxMode != 0 ? 420 : variant == 10 ? 560 : 900;
                    double dp = SystemClock.uptimeMillis() % dpPeriod;
                    float pulse = (float)Math.pow(Math.max(0, Math.sin(dp * Math.PI / (dpPeriod / 2f))), 2);
                    float amp = .05f + .025f * Math.min(extensions, 3) + .04f * (variant == 10 ? 1.2f - resist : 1f) + .02f * (heat() / 10f);
                    if (climaxMode != 0) amp += .08f;
                    float surge = amp * pulse * progress * (1 - release) * Math.min(1, shift * 2.2f);
                    zoom += surge;
                    angle += (1.2f + (climaxMode != 0 ? 2f : 0f)) * pulse * progress * (1 - release) * Math.min(1, shift * 2);
                }
                // Soft nod / nuzzle for gentle variants
                if (variant == 0 || variant == 4 || variant == 9) {
                    double nodT = SystemClock.uptimeMillis() % 1800;
                    angle += 1.4f * (float)Math.sin(nodT * Math.PI / 900) * progress * (1 - release) * (variant == 9 ? .6f : 1f);
                }
                if ((variant == 7 || variant == 10) && stage == 2 && !leavingClose && elapsed < 1100) {
                    flinch = (float)Math.sin(Math.min(1, elapsed / 1100f) * Math.PI) * (variant == 10 ? 1.15f : 1f);
                    zoom -= .18f * flinch * (1 - release);
                    angle -= 4f * flinch * (1 - release);
                    double st = SystemClock.uptimeMillis() % 120;
                    angle += .8f * (float)Math.sin(st * Math.PI / 60) * flinch * (1 - release);
                }
                if ((variant == 7 || variant == 10) && stage == 2 && !leavingClose && elapsed >= 1000) {
                    float fade = Math.max(0, resist > 0 ? resist : 1 - shift * 1.3f);
                    if (fade > 0) {
                        double hs = SystemClock.uptimeMillis() % 380;
                        angle += 1.6f * (float)Math.sin(hs * Math.PI / 190) * fade * (1 - release);
                    }
                }
                // アーク別の動き：抵抗はいやいや、苦痛は泣きじゃくり、あきらめは力の抜け
                if (variant == 10 || isForcedInsert()) {
                    float refuseAmp = arc <= 1 ? 1.1f : arc == 2 ? .9f : arc == 3 ? .55f : .2f;
                    long shakePeriod = arc <= 2 ? 160 : arc == 3 ? 240 : 520;
                    double shakeT = SystemClock.uptimeMillis() % shakePeriod;
                    float shake = (float)Math.sin(shakeT * Math.PI / (shakePeriod / 2f));
                    long hitch = SystemClock.uptimeMillis() % 900;
                    float hitchMul = arc <= 2 && hitch < 120 ? .35f : 1f;
                    refuseShake = shake * refuseAmp * hitchMul * progress * (1 - release * .4f);
                    angle += (arc <= 2 ? 8.2f : arc == 3 ? 5f : 2.2f) * refuseShake;
                    long sobPeriod = arc >= 3 ? 260 : 360;
                    double sobT = SystemClock.uptimeMillis() % sobPeriod;
                    float sob = (float)Math.pow(Math.max(0, Math.sin(sobT * Math.PI / (sobPeriod / 2f))), 2);
                    float sobAmp = arc == 3 ? 1.2f : arc == 4 ? .5f : .7f;
                    angle += 1.8f * sob * sobAmp * refuseAmp * (1 - release);
                    zoom += .012f * sob * sobAmp;
                    eyeYBump = .008f * sob * sobAmp;
                    if (arc == 4) {
                        // あきらめて力が抜けて寄る
                        zoom += .06f * progress * (1 - release);
                        angle *= .7f;
                    }
                }
                closed = ease((elapsed - approach * .53f) / (approach * .38f)) * (1 - ease(release * 1.7f));
                // 抗わせるは寄り始めから拒否顔をしっかり出す
                if (variant == 10) {
                    float earlyRefuse = ease(elapsed / Math.max(1f, approach * .42f));
                    closed = Math.max(closed, earlyRefuse * (1 - ease(release * 1.25f)));
                }
                // 挿入〜ピストン中はキス退場で closed が落ちないように固定（冷静下地だけ残るのを防ぐ）
                if ((forcedInsert || lovingInsert || isForcedInsert()) && climaxMode == 1 && !leavingClose) {
                    closed = 1f;
                }
                postInvalidateOnAnimation();
            }

            if (stage == 0 || stage == 1 || stage == 5) {
                // メニュー放置でクールダウン
                if (stage == 0) {
                    long now = SystemClock.uptimeMillis();
                    if (lastCoolAt == 0) lastCoolAt = now;
                    if (now - lastCoolAt >= 7000) {
                        lastCoolAt = now;
                        if (flutter > 0) flutter--;
                        if (flutter < 5) ecstasy = false;
                        if (roundIndex > 0 && flutter == 0) roundIndex--;
                        // 時間で泣き→怯え→回復（ケアなしでも進む／ケアで加速）
                        tickTraumaPhases(now);
                        saveProgress();
                    }
                    // 待機はズーム／回転スライド禁止。コマ切替のみ（下で idleWaitFrame）
                    previewZoom = 0f;
                    zoom = 1f;
                    angle = 0f;
                    breath = 0f;
                    postInvalidateOnAnimation();
                } else {
                    long period = ecstasy ? 1600 : flutter >= 4 ? 2200 : flutter >= 2 ? 3400 : 4800;
                    double idleT = SystemClock.uptimeMillis() % period;
                    float idleBreath = (float)Math.sin(idleT * Math.PI * 2 / period);
                    float amp = ecstasy ? 1.35f : Math.max(.35f, flutter / 5f);
                    if (stage == 5) amp = 1.1f + (forcedInsert ? .3f : 0f);
                    zoom += (.002f + .006f * amp) * idleBreath;
                    angle += .18f * amp * idleBreath;
                    double micro = SystemClock.uptimeMillis() % 4200;
                    angle += .22f * amp * (float)Math.sin(micro * Math.PI / 2100);
                    breath = idleBreath * amp;
                    postInvalidateOnAnimation();
                }
            }

            float closeAmount = Math.min(1f, (zoom - 1f) / .85f);
            // 待機は下部UIと被らないよう一回り小さく
            float size = Math.min(width, height) * ((stage == 0 || stage == 1) ? 0.92f : (1.05f - .08f * closeAmount));
            float eyeX = width * .5f + width * .01f * sway + width * .022f * refuseShake;
            float eyeYBase = .34f;
            if ((stage == 2 || stage == 4 || stage == 7) && (lovingInsert || forcedInsert)) {
                // 体位で顔の位置を変えて画角を差別化
                if (position == 1) eyeYBase = .28f; // 後背：やや上（背中側に寄る感じ）
                else if (position == 4) eyeYBase = .32f;
                else if (position == 3) eyeYBase = .36f;
                else if (position == 2) eyeYBase = .38f; // 座位：顔が近い
            }
            float eyeY = height * ((stage == 2 || stage == 4 || stage == 7) ? eyeYBase + .06f * (zoom - 1) : .34f)
                    + height * .004f * breath + height * eyeYBump
                    + (position == 1 && (lovingInsert || forcedInsert) ? width * .0f : 0);
            canvas.save();
            if (flinch > 0) canvas.translate(-width * .012f * flinch, -height * .010f * flinch);
            if (struggleX != 0) canvas.translate(width * .018f * struggleX, height * .01f * Math.abs(struggleX));
            if (refuseShake != 0) canvas.translate(width * .03f * refuseShake, height * .006f * Math.abs(refuseShake));
            // 全身ピストン中はキャンバス上下移動しない（コマ切替のみ）
            if (!(isPistonActive() && climaxMode == 1) && (pistonY != 0 || pistonX != 0)) {
                canvas.translate(width * pistonX * 0.25f, height * pistonY * 0.25f);
            }
            if (variant == 2 && (stage == 2 || stage == 4)) {
                float tiltIn = ease((elapsed - approach * .28f) / (approach * .72f));
                float tiltOut = ease((elapsed - approach - hold) / retreat);
                float posture = tiltIn * (1 - tiltOut);
                canvas.translate(-width * .027f * posture, -height * .037f * posture);
                angle -= 5.5f * posture;
            }
            canvas.rotate(angle, eyeX, eyeY);
            canvas.scale(zoom, zoom, eyeX, eyeY);
            boolean lightAftermath = !sexThisRound && climaxMode != 1 && climaxMode != 2 && climaxMode != 3;
            tickSexMotionDecay();
            boolean showBody = preferBodyOverFace(elapsed);
            if (showBody) {
                canvas.restore(); // 顔用ズームを外して全身を描く
                // ピストン中は画像を上下に振らない（コマ切替だけで動かす）
                float bodyMotionY = 0f;
                float bodyMotionX = 0f;
                if (undressLevel < 3) {
                    float breathe = (float)Math.sin(SystemClock.uptimeMillis() / 520.0) * 0.006f;
                    bodyMotionY = breathe;
                    bodyMotionX = breathe * 0.25f;
                }
                drawSexBody(canvas, sexBodyBitmap(elapsed), width, height,
                        refuseShake * 0.2f + struggleX * .1f,
                        bodyMotionY, bodyMotionX, lastThrust);
                drawSexAtmosphere(canvas, width, height);
                int phase = sexBodyPhase(elapsed);
                // 顔インセットは出さない（全身POVと二重になる／点滅に見える）
                // キャプションはUI帯の上（メニュー文字と分離）
                String cap;
                if (phase <= 2 && undressLevel < 3) {
                    // キャプション＝いまの見た目。次アクションはメニュー側
                    if (undressLevel <= 0) cap = forcedInsert ? "……ん。" : "ジャケット閉じたまま";
                    else if (undressLevel == 1) cap = forcedInsert ? "……ん。" : "……ん。";
                    else cap = forcedInsert ? "……ん。" : "……ん。";
                } else if (phase == 4) {
                    if (!sexThisRound) cap = "キスの余韻";
                    else cap = lastFinishMode == 3 ? "……ん。" : forcedInsert ? "……ん。" : "……ん。";
                } else if (phase == 5) {
                    if (!sexThisRound) cap = "キスの余韻";
                    else cap = lastFinishMode == 1 ? "……ん。" : lastFinishMode == 3 ? "外出しの余韻" : lastFinishMode == 2 ? "……ん。" : "事後・余韻";
                } else {
                    // 短語固定（帯からはみ出さない）
                    String depth = lastThrust < -0.5f ? "……ん。" : lastThrust > 0.25f ? "抜" : "……ん。";
                    if (forcedInsert || variant == 10 || isForcedInsert()) {
                        cap = positionName() + "……ん。" + depth + " " + sexMoodCaption(pickSexMood());
                    } else {
                        cap = positionName() + " " + depth + " " + distCaption()
                                + " " + sexMoodCaption(pickSexMood());
                    }
                }
                labelSmall(canvas, cap, width / 2, height * UI_CAPTION, true);
                postInvalidateOnAnimation();
            } else {
            int expression = stage == 3
                    ? (lightAftermath ? (flutter >= 3 ? 2 : 0) : (flutter >= 4 || climaxMode != 0 ? 3 : 2))
                    : (stage <= 1 && flutter >= 4) ? 3 : (stage <= 1 && flutter >= 2) ? 2 : 0;
            if (stage == 3 && elapsed < approach + hold + retreat + 850) {
                float settle = Math.min(1, (elapsed - approach - hold - retreat) / 850f);
                float settleAmp = lightAftermath ? .004f : climaxMode != 0 ? .012f : .008f;
                canvas.translate(0, height * settleAmp * (float)Math.sin(Math.PI * settle));
                if (climaxMode != 0) canvas.translate(width * .008f * (float)Math.sin(settle * Math.PI * 4), 0);
                postInvalidateOnAnimation();
            }
            if (stage <= 1 || stage == 3 || stage == 5) {
                Bitmap idle;
                if (stage == 0 || stage == 1) {
                    // 待機パラパラ（呼吸＋たまに泣き）。二重描き／全体スライド禁止
                    idle = idleWaitFrame();
                    postInvalidateOnAnimation();
                } else if (stage == 3) {
                    // 反応画面も静止禁止：息／泣きパラパラ
                    idle = animatedAftermathFrame(lightAftermath);
                    postInvalidateOnAnimation();
                } else {
                    // stage 5 余韻：選択別パラパラ（なでる／宥め／放置）
                    idle = aftercareWaitFrame();
                    postInvalidateOnAnimation();
                }
                float idleH = size;
                float idleW = size * idle.getWidth() / (float) Math.max(1, idle.getHeight());
                if (idleW > size * 1.08f) {
                    idleW = size * 1.08f;
                    idleH = idleW * idle.getHeight() / (float) Math.max(1, idle.getWidth());
                }
                destination.set(eyeX - idleW * .50f, eyeY - idleH * .46f, eyeX + idleW * .50f, eyeY + idleH * .54f);
                // 待機はニアレストでシャープ（FILTERはぼやける）
                paint.setFilterBitmap(stage != 0 && stage != 1);
                paint.setColorFilter(ink);
                paint.setAlpha(255);
                canvas.drawBitmap(idle, null, destination, paint);
                paint.setFilterBitmap(true);
                paint.setColorFilter(null);
            }
            boolean drewPistonFace = false;
            // 体位変更中は顔だけの茫然／正方形潰れを出さない（全身POV側）
            if (!(stage <= 1 || stage == 3 || stage == 5 || (stage == 6 && midPosPick))) {
            if ((isPistonActive() || ((forcedInsert || isForcedInsert()) && climaxMode == 1 && stage == 2))
                    && !positionChanging()) {
                // 犯し／ピストン中は反応顔を下地にする（冷静アトラス禁止）
                Bitmap baseFace = pistonReactionFace();
                // アスペクト維持（正方形に潰して上下すんづまりにしない）
                float faceH = size * (1f + Math.max(0f, -lastThrust) * 0.08f);
                float faceW = faceH * baseFace.getWidth() / (float) Math.max(1, baseFace.getHeight());
                paint.setColorFilter(ink);
                paint.setAlpha(255);
                paint.setFilterBitmap(false);
                destination.set(eyeX - faceW * .50f, eyeY - faceH * .46f,
                        eyeX + faceW * .50f, eyeY + faceH * .54f);
                canvas.drawBitmap(baseFace, null, destination, paint);
                paint.setFilterBitmap(true);
                paint.setColorFilter(null);
                drewPistonFace = true;
                closed = 0; // 同じ反応顔の二重描きを避ける
                postInvalidateOnAnimation();
            } else if (!(stage == 6 && midPosPick)) {
                // 抗わせるは怯えた／困った表情を下地に
                face(canvas, variant == 10 ? 0 : expression, eyeX, eyeY, size, 255);
            }
            }
            // キス離脱時の笑顔アトラス重ねは禁止（離れたのに普通の笑顔／二重描きになる）
            // 抗わせる下地は寄り途中のみ（ホールド選択中は単一顔にするため重ねない）
            if (variant == 10 && stage == 2 && closed < .92f && closed > 0.05f
                    && !(isPistonActive() || (forcedInsert && climaxMode == 1))) {
                int under = resistArcPhase(elapsed);
                Bitmap refuse = arcPose(Math.max(0, under), false);
                paint.setColorFilter(ink);
                paint.setAlpha(Math.round((.2f + .35f * (1f - closed)) * 255));
                destination.set(eyeX - size * .50f, eyeY - size * .46f, eyeX + size * .50f, eyeY + size * .54f);
                canvas.drawBitmap(refuse, null, destination, paint);
                paint.setColorFilter(null);
                paint.setAlpha(255);
                postInvalidateOnAnimation();
            }
            boolean drewHoldFace = false;
            if (stage == 4) {
                float choiceProgress = (SystemClock.uptimeMillis() - closeChoiceAt) / 1000f;
                closed *= 1 - .80f * ease(choiceProgress / .40f);
                // ホールド中：キスは唇パラパラ／犯しは反応顔。笑顔アトラス(face 2)は使わない
                Bitmap holdFace;
                if (climaxMode == 0) {
                    holdFace = intensityFace();
                    if (holdFace == null) holdFace = closePose(elapsed, false);
                } else if (variant == 10 || isForcedInsert()) {
                    holdFace = pistonReactionFace();
                } else {
                    holdFace = intensityFace();
                }
                if (holdFace != null) {
                    paint.setColorFilter(ink);
                    paint.setAlpha(255);
                    paint.setFilterBitmap(false);
                    float w = size * holdFace.getWidth() / (float) holdFace.getHeight();
                    // ホールド中の横揺れは最小限（ぶれ／異常な動きに見えないように）
                    float jx = width * 0.002f * (float)Math.sin(SystemClock.uptimeMillis() / 1100.0);
                    destination.set(eyeX - w * .50f + jx, eyeY - size * .44f, eyeX + w * .50f + jx, eyeY + size * .56f);
                    canvas.drawBitmap(holdFace, null, destination, paint);
                    paint.setFilterBitmap(true);
                    paint.setColorFilter(null);
                    paint.setAlpha(255);
                    drewHoldFace = true;
                    closed = 0; // 閉じ顔オーバーレイを重ねない
                    if (intensityBand() >= 2) {
                        paint.setColor(Color.argb(28 + (int)(sexHeat * 20), 255, 80, 70));
                        canvas.drawRect(0, 0, width, height * 0.03f, paint);
                        canvas.drawRect(0, height * 0.97f, width, height, paint);
                    }
                    labelTiny(canvas, "強弱 " + intensityName() + " x" + String.format("%.1f", pistonSpeed), width / 2, height * UI_HINT);
                    postInvalidateOnAnimation();
                } else {
                    // フォールバックもアトラス笑顔ではなく寄り顔
                    Bitmap fb = fromClose != null ? fromClose : (meltClose != null ? meltClose : forwardKiss);
                    if (fb != null) {
                        paint.setColorFilter(ink);
                        paint.setAlpha(255);
                        destination.set(eyeX - size * .50f, eyeY - size * .46f, eyeX + size * .50f, eyeY + size * .54f);
                        canvas.drawBitmap(fb, null, destination, paint);
                        paint.setColorFilter(null);
                        drewHoldFace = true;
                        closed = 0;
                    }
                }
            }
            // 抗わせる下地＋閉じ顔の三重描き防止：ホールド／ピストン顔が出ているときはスキップ
            if (closed > 0 && !drewHoldFace && !drewPistonFace) {
                int alpha = Math.round(closed * 255);
                if (strong || variant == 2 || variant == 4 || isDeepVariant()) {
                    int arcNow = resistArcPhase(elapsed);
                    // 寄り顔の高速チラつきはフラッシュに見えるので遅めに
                    long flicker = variant == 10 || isForcedInsert()
                            ? (arcNow <= 1 ? 700 : arcNow == 2 ? 600 : arcNow == 3 ? 650 : 800)
                            : (climaxMode != 0 ? 700 : heat() >= 7 ? 750 : 900);
                    boolean frameB = (SystemClock.uptimeMillis() / flicker) % 2 == 1;
                    Bitmap pose = closePose(elapsed, frameB);
                    if (variant == 2) {
                        float w = size * pose.getWidth() / pose.getHeight();
                        destination.set(eyeX - w * .57f, eyeY - size * .29f,
                            eyeX + w * .43f, eyeY + size * .71f);
                    } else destination.set(eyeX - size * .50f, eyeY - size * .46f,
                        eyeX + size * .50f, eyeY + size * .54f);
                    paint.setColorFilter(ink);
                    paint.setAlpha(alpha);
                    canvas.drawBitmap(pose, null, destination, paint);
                    paint.setColorFilter(null);
                    paint.setAlpha(255);
                } else {
                    face(canvas, 1, eyeX, eyeY, size, alpha);
                }
            }
            canvas.restore();
            } // end !showBody
            if ((variant == 9 || climaxMode != 0) && (stage == 2 || stage == 4 || stage == 7) && !showBody) {
                paint.setColor(Color.BLACK);
                int dim = variant == 9 ? Math.min(110, 35 + 25 * extensions) : Math.min(140, 50 + 40 * climaxMode);
                if (position == 1 && (lovingInsert || forcedInsert)) dim = Math.min(160, dim + 25); // 後背は暗め
                if (position == 2 && (lovingInsert || forcedInsert)) dim = Math.max(30, dim - 20); // 座位は明るめ
                paint.setAlpha(dim);
                canvas.drawRect(0, 0, width, height, paint);
                paint.setAlpha(255);
            }
            // こらえ／拒否ゲージ（ピストン中）— 小さく上端に
            if (stage == 2 && climaxMode == 1 && !leavingClose && (lovingInsert || forcedInsert) && undressLevel >= 3) {
                float gx = width * .22f, gy = height * .035f, gw = width * .56f, gh = height * .012f;
                paint.setColor(0xff203020);
                canvas.drawRect(gx, gy, gx + gw, gy + gh, paint);
                paint.setColor(endure > 35 ? 0xff70bd70 : 0xffc07070);
                canvas.drawRect(gx, gy, gx + gw * (endure / 100f), gy + gh, paint);
                if (forcedInsert || variant == 10) {
                    float ry = gy + gh + height * .008f;
                    paint.setColor(0xff302028);
                    canvas.drawRect(gx, ry, gx + gw, ry + gh, paint);
                    paint.setColor(refuse > 40 ? 0xffc090a0 : 0xffe07070);
                    canvas.drawRect(gx, ry, gx + gw * (refuse / 100f), ry + gh, paint);
                    labelTiny(canvas, "耐" + endure + " 拒" + refuse + " " + intensityName(), width / 2, ry + gh + height * .022f);
                } else {
                    labelTiny(canvas, "耐" + endure + " " + intensityName()
                            + (roundIndex > 0 ? " +" + roundIndex : ""), width / 2, gy + gh + height * .022f);
                }
            }
            // 系統カラー帯（下部固定）
            if (stage == 0) {
                int band = routeFilter == 1 ? 0x55c87850 : routeFilter == 2 ? 0x554878a0 : 0x55487848;
                paint.setColor(band);
                canvas.drawRect(0, height * UI_BAND, width, height, paint);
            }
            // 下部UI帯（全ステージで同じ高さから）
            if (!showTutorial && stage != 0 && stage != 8) {
                paint.setColor(Color.BLACK);
                paint.setAlpha(stage == 3 ? 140 : 210);
                canvas.drawRect(0, height * UI_BAND, width, height, paint);
                paint.setAlpha(255);
            }
            if (showTutorial) {
                paint.setColor(Color.BLACK);
                paint.setAlpha(180);
                canvas.drawRect(0, 0, width, height, paint);
                paint.setAlpha(255);
                label(canvas, "ロキと、キス", width / 2, height * .40f, true);
                labelSmall(canvas, "つるで種類 / 決定ではじめる", width / 2, height * .55f, false);
                labelSmall(canvas, "キスだけの短いおはなし", width / 2, height * .62f, false);
                labelSmall(canvas, "決定ではじめる", width / 2, height * UI_MENU, true);
            } else if (stage == 0) {
                String mood = traumatized ? traumaMoodCaption()
                        : ecstasy ? "とろけてる" : flutter >= 4 ? "熱いまま" : flutter >= 2 ? "どきどき" : "";
                if (!mood.isEmpty()) labelTiny(canvas, mood, width / 2, height * 0.88f);
                labelSmall(canvas, ecstasy ? "ドキドキMAX" : "ドキドキ" + flutter + "/5", width / 2, height * UI_CAPTION, false);
                label(canvas, styleLabel(), width / 2, height * UI_MENU, true);
                options(canvas, "次へ", isLocked() ? "条件" : "決定");
            } else if (stage == 1) {
                labelSmall(canvas, inviteLine(), width / 2, height * UI_CAPTION, false);
                options(canvas, "はじめる", "また今度");
            } else if (stage == 2 && (lovingInsert || forcedInsert) && climaxMode == 1 && !leavingClose) {
                String[] cmds = thrustMenu();
                label(canvas, cmds[Math.max(0, Math.min(cmds.length - 1, thrustCmd))], width / 2, height * UI_MENU, true);
                options(canvas, "操作", "決定");
            } else if (stage == 2 && canMidFinish()) {
                labelSmall(canvas, "決定で途中でいく", width / 2, height * UI_MENU, true);
            } else if (stage == 4 || stage == 5 || stage == 6 || stage == 7) {
                String[] menu = stage == 5 ? afterglowMenu() : stage == 6 ? positionMenu() : stage == 7 ? finishMenu() : closeMenu();
                if (stage == 5) {
                    String line = aftercare == 1 ? "なでられて少し楽…でも平気な顔はできない"
                            : aftercare == 2 ? "キスのあと涙が残ってる"
                            : aftercare == 3 ? "放置されてる…"
                            : afterglowLine();
                    labelSmall(canvas, line, width / 2, height * UI_CAPTION, false);
                }
                // 2択は左右だけ。3択以上は中央に選択中＋下部に操作（文字の二重表示を避ける）
                if (menu.length > 2) {
                    label(canvas, menu[Math.max(0, Math.min(menu.length - 1, selection))], width / 2, height * UI_MENU, true);
                    options(canvas, "選択", "決定");
                } else {
                    options(canvas, menu[0], menu[1]);
                }
            } else if (stage == 3) {
                labelSmall(canvas, reactionFor(climaxMode), width / 2, height * UI_CAPTION, false);
                labelTiny(canvas, "決定で余韻へ", width / 2, height * UI_OPTIONS);
            } else if (stage == 8) {
                paint.setColor(Color.BLACK);
                paint.setAlpha(160);
                canvas.drawRect(0, height * UI_BAND, width, height, paint);
                paint.setAlpha(255);
                labelSmall(canvas, endingLine(), width / 2, height * UI_CAPTION, false);
                int ek = endingKind();
                label(canvas, ek == 2 ? "傷ついたまま" : ek == 1 ? "依存エンド" : "いちゃいちゃ", width / 2, height * UI_MENU, true);
                labelTiny(canvas, "決定でメニューへ", width / 2, height * UI_OPTIONS);
            }
            // 拒否が低いときだけ冷色の縁
            if ((forcedInsert || variant == 10) && (stage == 2 || stage == 7) && refuse < 60) {
                int alpha = Math.min(160, 40 + (60 - refuse) * 2);
                paint.setColor(Color.argb(alpha, 70, 110, 180));
                float edge = Math.max(6f, width * 0.018f);
                canvas.drawRect(0, 0, width, edge, paint);
                canvas.drawRect(0, height - edge, width, height, paint);
                canvas.drawRect(0, 0, edge, height, paint);
                canvas.drawRect(width - edge, 0, width, height, paint);
            }
            // 上部ヒントはプレビューと重ねない：プレビュー優先、なければヒント
            String preview = commandPreview();
            String hint = stageHint();
            if (!preview.isEmpty() && !showTutorial && stage != 0) {
                paint.setColor(0xffb8d8b8);
                paint.setTypeface(Typeface.DEFAULT);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(Math.max(9, height * TXT_TINY));
                canvas.drawText(preview, width / 2, height * UI_HINT, paint);
            } else if (!hint.isEmpty() && !showTutorial && stage == 0) {
                paint.setColor(0xff5a8f5a);
                paint.setTypeface(Typeface.DEFAULT);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(Math.max(9, height * TXT_TINY));
                canvas.drawText(hint, width / 2, height * UI_HINT, paint);
            }
            if (DEBUG_OVERLAY) {
                paint.setColor(0xff90ee90);
                paint.setTextAlign(Paint.Align.LEFT);
                paint.setTextSize(Math.max(10, height * .022f));
                paint.setTypeface(Typeface.MONOSPACE);
                String dbg = "s" + stage + " v" + variant + " f" + flutter
                        + (ecstasy ? "E" : "") + " c" + climaxMode
                        + " p" + position + " x" + extensions
                        + " h" + heat() + " r" + routeFilter
                        + (forcedInsert ? " F" : "") + (lovingInsert ? " L" : "");
                canvas.drawText(dbg, width * .03f, height * .08f, paint);
            }
        }

        private Bitmap closePose(long elapsed, boolean frameB) {
            // 寄り顔は状態ごとに1枚固定（コマ往復はフラッシュになる）
            if (variant == 10 || isForcedInsert() || forcedInsert) {
                // 挿入後のみピストン反応顔。脱衣中は拒み／泣き
                if (isPistonActive()) return pistonReactionFace();
                if (climaxMode == 1 && sexPrepStep < 3) {
                    if (sexPrepStep >= 2) return sobCloseB != null ? sobCloseB : sobClose;
                    if (sexPrepStep >= 1) return resistCloseB != null ? resistCloseB : resistClose;
                    return resistClose != null ? resistClose : startledClose;
                }
                if (isForcedInsert() || forcedInsert) {
                    if (position == 1) return rearCloseB != null ? rearCloseB : sobClose;
                    if (refuse <= 25 || voicePattern == 4) return sobCloseB != null ? sobCloseB : sobClose;
                    if (refuse <= 50) return sobClose;
                    return arcPose(Math.max(1, resistArcPhase(elapsed)), false);
                }
                return arcPose(resistArcPhase(elapsed), false);
            }
            if (isLovingInsert() || (climaxMode == 1 && !forcedInsert)) {
                if (isPistonActive()) return pistonReactionFace();
                // 脱衣中はとろけ挿入顔にしない
                if (climaxMode == 1 && sexPrepStep < 3) {
                    if (sexPrepStep >= 2) return tearfulClose != null ? tearfulClose : meltClose;
                    if (sexPrepStep >= 1) return acceptClose != null ? acceptClose : meltClose;
                    return midClose != null ? midClose : meltClose;
                }
                if (position == 1) return rearClose != null ? rearClose : meltClose;
                if (position == 2) return seatClose;
                return intensityFace();
            }
            if (climaxMode == 2) return variant == 10 ? tearfulClose : midClose;
            // キス中は唇パラパラ（スマイル静止画にしない）
            if (climaxMode == 0 && (stage == 2 || stage == 4) && !leavingClose) {
                Bitmap lip = kissLipFrame(variant == 11 || variant == 5 || variant == 9 || extensions >= 1 || isDeepVariant());
                if (lip != null) return lip;
            }
            if (variant == 11) {
                Bitmap lip = kissLipFrame(extensions >= 1);
                if (lip != null) return lip;
                if (extensions >= 2) return meltCloseB != null ? meltCloseB : meltClose;
                if (extensions >= 1) return meltClose;
                return acceptClose != null ? acceptClose : meltClose;
            }
            if (variant == 7) {
                if (stage == 2 && elapsed < 900 && !leavingClose) return startledClose;
                if (extensions <= 0) return resistClose;
                if (extensions == 1) return resistCloseB != null ? resistCloseB : resistClose;
                if (extensions == 2) return takenClose;
                return tearfulClose;
            }
            if (variant == 9) {
                Bitmap lip = kissLipFrame(true);
                return lip != null ? lip : meltClose;
            }
            if (variant == 8) return teaseClose;
            if (variant == 6) return boldClose;
            if (variant == 4) return fromClose;
            if (variant == 2) {
                if (stage == 4 || holdUntilCommand()) {
                    Bitmap lip = kissLipFrame(true);
                    return lip != null ? lip : intensityFace();
                }
                Bitmap lip = kissLipFrame(extensions >= 1);
                if (lip != null) return lip;
                if (extensions >= 2) return meltClose;
                if (extensions >= 1) return fromClose;
                return closedProfile;
            }
            if (variant == 5) {
                Bitmap lip = kissLipFrame(true);
                if (lip != null) return lip;
                if (stage == 4) return intensityFace();
                return extensions >= 1 ? deepCloseB : boldClose;
            }
            if (stage == 4 && climaxMode == 0 && isDeepVariant()) {
                Bitmap lip = kissLipFrame(true);
                return lip != null ? lip : intensityFace();
            }
            Bitmap lip = kissLipFrame(false);
            return lip != null ? lip : forwardKiss;
        }

        private boolean pistonFaceBoost(boolean frameB) {
            if (!isPistonActive()) return false;
            // 突き込み（負の thrust＝下死点）で苦しさ顔を出す
            return frameB && lastThrust < -0.25f;
        }

        /** キス直後の顔。軽いキスは待機寄り。犯され後は泣き→怯えへ移行（笑顔受容へ飛ばない） */
        private Bitmap aftermathIdle(boolean light) {
            if (traumatized) {
                tickTraumaPhases(SystemClock.uptimeMillis());
                if (traumaPhase <= 1 || keepSobbing()) return aftercareFace();
                return traumatizedIdleFace();
            }
            if (climaxMode == 2) return tearfulClose;
            if (lovingInsert || (climaxMode != 0 && !forcedInsert)) {
                if (position == 1) return rearClose;
                if (position == 2) return seatClose;
                return meltClose;
            }
            if (climaxMode != 0) return tearfulClose;
            if (flutter >= 4) return idle3;
            if (flutter >= 2) return idle2;
            if (flutter >= 1 || !light) return idle1;
            return idle0;
        }

        /** 反応／余韻も静止1枚にせずパラパラで息を残す */
        private Bitmap animatedAftermathFrame(boolean light) {
            long now = SystemClock.uptimeMillis();
            tickTraumaPhases(now);
            if (traumatized && traumaPhase <= 1 && seqReady(povWaitCry)) {
                int i = ambientBandIndex(0, Math.min(6, POV_LEN - 1), 300L);
                Bitmap b = povWaitCry[i];
                return b != null ? b : aftercareFace();
            }
            if (traumatized && traumaPhase >= 2) {
                // 怯え：待機息＋たまに怯えた顔（白目茫然は使わない）
                if (now % 4800L > 4000L) return traumatizedIdleFace();
                if (seqReady(povWait)) {
                    int i = ambientBandIndex(0, POV_LEN - 1, 380L);
                    Bitmap b = povWait[i];
                    if (b != null) return b;
                }
                return traumatizedIdleFace();
            }
            if (!light && sexThisRound && climaxMode != 0 && climaxMode != 4) {
                if (aftercare >= 1 && seqReady(povCareNade)) {
                    int i = ambientBandIndex(0, POV_LEN - 1, 360L);
                    Bitmap b = aftercare == 2 && seqReady(povCareKiss) ? povCareKiss[i]
                            : aftercare == 3 && seqReady(povCareIgnore) ? povCareIgnore[i]
                            : povCareNade[i];
                    if (b != null) return b;
                }
                if (seqReady(povWaitCry) && (forcedInsert || traumatized)) {
                    int i = ambientBandIndex(0, Math.min(6, POV_LEN - 1), 340L);
                    Bitmap b = povWaitCry[i];
                    if (b != null) return b;
                }
            }
            if (seqReady(povWait)) {
                int i = ambientBandIndex(0, POV_LEN - 1, flutter >= 2 ? 340L : 460L);
                Bitmap b = povWait[i];
                if (b != null) return b;
            }
            return aftermathIdle(light);
        }

        /** ホールド反応：ロキが続ける／入れるを提案しない。寄ってきた側への反応のみ */
        private String closePrompt() {
            if (variant == 10) {
                if (extensions >= 3) return "……ん。";
                if (extensions >= 2) return "……ん。";
                if (extensions >= 1) return "……ん。";
                return "……ん。";
            }
            if (variant == 11) {
                if (extensions >= 3) return "……ん……まだ、離さないの……。……されてる……。";
                if (extensions >= 2) return "……ん……くっついたまま……動かないで、って言えない……。";
                if (extensions >= 1) return "……ん……まだ、唇……残ってる……。";
                return "……いちゃいちゃ……されてる……ん……。";
            }
            if (variant == 7) {
                if (extensions >= 2) return "……ん。";
                if (extensions >= 1) return "……んっ……まだ、離さないの……。";
                return "……ん。";
            }
            if (variant == 6) {
                if (extensions >= 2) return "……奪われてる……止まらない……んっ……。";
                return "……奪いに、きたまま……離さないのね……。";
            }
            if (variant == 5) {
                if (extensions >= 2) return "……深く……されてる……離れたくても、離れられない……。";
                return "……深い……まだ、寄られてる……。";
            }
            if (variant == 8) {
                if (extensions >= 1) return "……焦らされたあと……詰められてる……んっ……。";
                return "……焦らす目のまま……近い……。";
            }
            if (variant == 9) {
                if (extensions >= 2) return "……息、合わせられて……離されない……。";
                return "……吐息、近い……まだ、されてる……。";
            }
            if (extensions >= 2) return "……まだ、離さないの……。……されてる……。";
            if (extensions >= 1) return "……ん……まだ、唇……熱い……。";
            return "……寄ってこられて……キス、されてる……。";
        }

        private String forcedInsertLine() {
            return pickReaction(new String[]{
                "……ん。",
                "……ん。",
                "……ん。",
                "……ん。"
            });
        }

        private String lovingInsertLine() {
            String pose = positionName();
            if (position == 1) {
                return forcedInsert
                        ? pickReaction(new String[]{
                            "……ん。",
                            "……ん。",
                            "……ん。"
                        })
                        : pickReaction(new String[]{
                            "……んぁっ……後ろから……" + you() + "が……深い……動いて……っ！",
                            "……ん……後ろ姿……見られてる……深い……っ！",
                            "……ん。"
                        });
            }
            if (position == 2) {
                return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ふふ……膝の上……動けない……んっ……！"
                });
            }
            if (variant == 11) return pickReaction(new String[]{
                "……ん……はい……" + pose + "……ん。",
                "……んぁ……" + pose + "……ん。",
                "……ゆっくり……" + pose + "……ん。"
            });
            if (variant == 9) return pickReaction(new String[]{
                "……ん……そのまま……" + pose + "……ん。",
                "……息、合わせて……" + pose + "……深い……っ！",
                "……んぁ……" + pose + "のまま……溶けて……！"
            });
            return pickReaction(new String[]{
                "……んぁっ……" + pose + "……ん。",
                "……ん……" + pose + "……ん。",
                "……はぁっ……" + pose + "……ん。"
            });
        }

        private String insideLine() {
            if (variant == 10) return forcedInsertLine();
            return lovingInsertLine();
        }

        private String midFinishLine() {
            if (variant == 10 || forcedInsert) return pickReaction(new String[]{
                "……あっ……待って、まだ……いって……んぁっ……！",
                "……ん。",
                "……ん。"
            });
            if (variant == 11 || variant == 9) return pickReaction(new String[]{
                "……ん。",
                "……ん。",
                "……ん。"
            });
            return pickReaction(new String[]{
                "……あっ……途中なのに……もう、いって……んっ……！",
                "……ん。",
                "……ん。"
            });
        }

        private float approachOf(int v) {
            return new float[]{460, 245, 950, 600, 420, 700, 300, 260, 800, 1600, 520, 900}[v];
        }

        private float holdOf(int v) {
            return new float[]{135, 850, 2200, 1400, 1080, 3000, 2600, 2400, 2600, 3400, 3200, 2800}[v];
        }

        private float retreatOf(int v) {
            return new float[]{380, 650, 900, 760, 700, 1000, 800, 900, 800, 1100, 1000, 1000}[v];
        }

        private int capOf(int v) {
            if (ecstasy) return 99;
            return v == 6 || v == 7 || v == 9 || v == 10 || v == 11 ? 3 : v == 5 || v == 8 ? 2 : 1;
        }

        /** 確認文：ロキが誘うのではなく、寄ってきた側への反応 */
        private String inviteLine() {
            switch (variant) {
                case 1: return "……勢いよく……寄ってくる目。……されるのね。";
                case 2: return "……長く……寄りかかられる気、でしょ。……わかった。";
                case 3: return "……首、傾けて……くるのね。……される側になる。";
                case 4: return "……寄ってこられて……受け止めるだけ。……逃げない。";
                case 5: return "……深く……される気、でしょ。……覚悟、する。";
                case 6: return "……奪いに、きた目。……逃げない。……される。";
                case 7: return "……ん。";
                case 8: return "……焦らす気、でしょ。……近づいてくるの、止まない。";
                case 9: return "……息、合わせに……きた。……近い。……される。";
                case 10: return "……ん。";
                case 11: return "……いちゃいちゃ……されに、きたのね。……わかった。";
                default: return "……近づいてくるのね。……キス、される……。";
            }
        }

        /** 最中の独り言も「される側」の反応。指示・誘い禁止 */
        private String whisper() {
            switch (variant) {
                case 2: return "……ん、近い……寄ってこられてる……。";
                case 4: return "……ん……受け止められてる、わけじゃない……されてる……。";
                case 5: return "……はぁ……匂い、近い……されて……る……。";
                case 6: return "……んっ……奪われてる……逃げられない……。";
                case 7: return "……ん。";
                case 8: return "……ん……焦らされて……息、詰まって……。";
                case 9: return "ん……吐息、近い……合わせられて……溶けそう……";
                case 10: return "……やめて……んっ……体が、言うこと、聞かない……。";
                case 11: return "……ん……見られて……離されない……。";
                default: return null;
            }
        }

        private String reactionFor(int mode) {
            if (mode == 1) {
                if (variant == 10 || forcedInsert) return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ん。",
                    "……ん。"
                });
                if (lovingInsert || variant == 11) return pickReaction(new String[]{
                    "……ん……" + positionName() + "……ん。",
                    "……ん。",
                    "……ふふ……出された……幸せ……まだ、見てて……。",
                    "……ん。"
                });
                if (variant == 9) return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……んっ……深い……まだ、離れたくない……。"
                });
                return pickReaction(new String[]{
                    "……ん。",
                    "……ん……熱い……残ってる……ふふ。",
                    "……出されて……顔、赤い……見てないで……でも見て……。"
                });
            }
            if (mode == 2) {
                if (variant == 10 || forcedInsert) return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ん。",
                    "……ん。"
                });
                if (variant == 11) return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ふふ……負けた……もっと、側にいて……。"
                });
                return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ん。"
                });
            }
            if (mode == 3) {
                if (forcedInsert || variant == 10) return pickReaction(new String[]{
                    "……ん。",
                    "……外なのに……負けた顔……してる……うぅっ……。",
                    "……ん。",
                    "……ん。"
                });
                return pickReaction(new String[]{
                    "……ん。",
                    "……んぁ……外……なのに、恥ずかしい……見てて……。",
                    "……ふふ……かけられて……まだ、ドキドキしてる……。"
                });
            }
            if (mode == 4) return kissEndLine();
            return reaction();
        }

        private String reaction() {
            if (variant == 10) {
                if (extensions >= 3 || climaxMode != 0) return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ん。"
                });
                if (extensions >= 1) return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……力、入んない……まだ、続くの……？"
                });
                return pickReaction(new String[]{
                    "……ん。",
                    "……ん。",
                    "……ん。"
                });
            }
            if (variant == 11) return extensions >= 2
                    ? pickReaction(new String[]{
                        "……ん。",
                        "……ん。",
                        "……ん。"
                    })
                    : pickReaction(new String[]{
                        "……ん。",
                        "……目、見て……いちゃいちゃ……好き……。",
                        "……んっ……優しいの、クセになる……。"
                    });
            if (variant == 7) return extensions >= 2
                    ? pickReaction(new String[]{
                        "……ん。",
                        "……ん。",
                        "……んっ……もっと強くする気でしょ……分かってる……。"
                    })
                    : pickReaction(new String[]{
                        "……ん。",
                        "……びっくりした……心臓、うるさい……。",
                        "……ん。"
                    });
            if (ecstasy) return pickReaction(new String[]{
                variant == 9 ? "……もう、離れられない……ずっと、くっついてて。" : "……ねえ、マスター。もう、限界なんて、ないよ。",
                variant == 8 ? "……ふふ、もう焦らさない。ずっと、して。" : "……とろけたまま……まだ、して……。",
                variant == 6 ? "……好き……もう、止まれない……ずっと、して。" : "……ん……エクスタシー……冷めない……側にいて。"
            });
            if (flutter >= 5) return pickReaction(new String[]{
                variant == 6 ? "……もう、我慢できないくらい、好き。" : "……ねえ、マスター。もう、止まれないかも。",
                "……ドキドキ、上限……なのに、まだほしい……。",
                "……んっ……頭、熱い……キス、足りない……。"
            });
            if (flutter == 4) return pickReaction(new String[]{
                "……心臓、うるさいって言われそう。こんなに、どきどきしてる。",
                "……ん。",
                "……ん。"
            });
            if (flutter == 3) return pickReaction(new String[]{
                variant == 5 ? "……もう、心臓の音、聞こえちゃったかな。" : "……うれしくて、ちょっと涙が出そう。",
                "……ん……温かい……まだ、唇が残ってる……。",
                "……ふふ……いい顔、してたでしょ……私も。"
            });
            if (flutter == 2) return pickReaction(new String[]{
                "……ふふ。まだ、少しどきどきしてる。",
                "……ん……余韻、甘い……。",
                "……ん。"
            });
            switch (variant) {
                case 1: return pickReaction(new String[]{"……息、止まってた。ふふ。", "……勢い、すごかった……はぁ。", "……んっ……めまい、しそう。"});
                case 2: return pickReaction(new String[]{"……まだ、唇が熱い。", "……長いキス……余韻、残る……。", "……ん……離れたくない……。"});
                case 3: return pickReaction(new String[]{"……ふふ。首、傾けるの、上手。", "……角度、ずるい……どきどきした。", "……ん……また、傾けて……。"});
                case 4: return pickReaction(new String[]{"……受け止めさせられた……。……されてた……。", "……ん。", "……ふふ……される側……だった……。"});
                case 5: return pickReaction(new String[]{"……しばらく、離れたくないな。", "……ん。", "……ん……責任、取ってね。"});
                case 6: return pickReaction(new String[]{"……ふふ、奪い返したくなっちゃった。", "……んっ……奪われた……次は私が……。", "……好き……もっと、奪って……。"});
                case 8: return pickReaction(new String[]{"我慢できなくなりました？ ……私も、もう限界でした。", "……焦らすの、成功……ふふ。", "……ん……もう、我慢しないで……。"});
                case 9: return pickReaction(new String[]{"……もう、離れられなくなった。責任、取ってくださいね……マスター。", "……息、合ってた……溶けた……。", "……ん……距離ゼロ……また、して。"});
                default: return pickReaction(new String[]{"……うれしかった。", "……ん……いいキス……。", "……ふふ……また、して。"});
            }
        }

        private void face(Canvas canvas, int expression, float x, float y, float size, int alpha) {
            int cell = atlas.getWidth() / 2, row = atlas.getHeight() / 2;
            int leftEdge = (expression % 2) * cell, top = (expression / 2) * row;
            source.set(leftEdge, top, leftEdge + cell, top + row);
            float anchorX = expression == 1 ? .55f : .53f;
            float anchorY = expression == 1 ? .47f : .44f;
            float left = x - size * anchorX, upper = y - size * anchorY;
            destination.set(left, upper, left + size, upper + size);
            paint.setColorFilter(ink);
            paint.setAlpha(alpha);
            canvas.drawBitmap(atlas, source, destination, paint);
            paint.setColorFilter(null);
            paint.setAlpha(255);
        }

        private void options(Canvas canvas, String left, String right) {
            float y = getHeight() * UI_OPTIONS;
            // 左右とも同じ文字サイズ（tiny/small混在で大きさがバラつかないように）
            if (stage == 0 || stage == 1) {
                labelSmall(canvas, left, getWidth() * .26f, y, selection == 0);
                labelSmall(canvas, right, getWidth() * .74f, y, selection == 1);
                return;
            }
            labelSmall(canvas, left, getWidth() * .26f, y, false);
            labelSmall(canvas, right, getWidth() * .74f, y, true);
        }

        private int uiColor(boolean active) {
            if (routeFilter == 1) return active ? 0xffffd0a0 : 0xffc89870; // 甘い＝暖色
            if (routeFilter == 2) return active ? 0xffa0c8ff : 0xff7090c0; // 激しい＝冷色
            return active ? 0xffadffad : 0xff70bd70;
        }

        private void labelTiny(Canvas canvas, String text, float x, float y) {
            if (text == null || text.isEmpty()) return;
            paint.setColor(0xff88aa88);
            paint.setTypeface(Typeface.DEFAULT);
            paint.setTextAlign(Paint.Align.CENTER);
            float size = Math.max(9, getHeight() * TXT_TINY);
            paint.setTextSize(size);
            String show = text;
            float maxW = getWidth() * .94f;
            while (paint.measureText(show) > maxW && show.length() > 4)
                show = show.substring(0, show.length() - 2) + "…";
            canvas.drawText(show, x, y, paint);
        }

        private void labelSmall(Canvas canvas, String text, float x, float y, boolean active) {
            if (text == null) text = "";
            paint.setColor(uiColor(active));
            paint.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            paint.setTextAlign(Paint.Align.CENTER);
            // サイズ固定（長い文言は省略。縮小してバラバラにしない）
            float size = Math.max(11, getHeight() * TXT_SMALL);
            paint.setTextSize(size);
            String show = active ? "›" + text : text;
            float maxW = getWidth() * .94f;
            while (paint.measureText(show) > maxW && show.length() > 5)
                show = show.substring(0, show.length() - 2) + "…";
            canvas.drawText(show, x, y, paint);
        }

        private void label(Canvas canvas, String text, float x, float y, boolean active) {
            if (text == null) text = "";
            paint.setColor(uiColor(active));
            paint.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            paint.setTextAlign(Paint.Align.CENTER);
            // メイン文字も固定サイズ
            float size = Math.max(12, getHeight() * TXT_MAIN);
            paint.setTextSize(size);
            String show = active ? "›" + text : text;
            float maxW = getWidth() * .94f;
            if (paint.measureText(show) <= maxW || show.length() < 14) {
                canvas.drawText(show, x, y, paint);
                return;
            }
            // 長いときだけ2行（サイズは維持）
            int split = show.length() / 2;
            for (int i = split; i < show.length() - 2; i++) {
                char c = show.charAt(i);
                if (c == '。' || c == '、' || c == '　' || c == '（' || c == '・' || c == ' ' || c == '/') {
                    split = i + 1;
                    break;
                }
            }
            String a = show.substring(0, split).trim();
            String b = show.substring(split).trim();
            if (b.length() > 18) b = b.substring(0, 17) + "…";
            paint.setTextSize(size);
            canvas.drawText(a, x, y - size * 0.42f, paint);
            canvas.drawText(b, x, y + size * 0.42f, paint);
        }

        private float ease(float value) {
            float t = Math.max(0, Math.min(1, value));
            return t * t * (3 - 2 * t);
        }
    }
}
